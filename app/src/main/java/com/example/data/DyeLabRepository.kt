package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.AfterTreatmentProcess
import com.example.model.AfterTreatmentType
import com.example.model.AuxiliaryRow
import com.example.model.ComponentRecipe
import com.example.model.DyeRow
import com.example.model.RecipeTask
import com.example.model.ShadeMode
import com.example.model.StockConcentrationMode
import com.example.model.UserProfile
import com.example.model.VolumeUnit
import com.example.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class DyeLabRepository(context: Context) {

    private val storageDir = File(context.applicationContext.filesDir, "dyelab_store").apply {
        mkdirs()
    }
    private val tasksFile = File(storageDir, "tasks.json")
    private val profileFile = File(storageDir, "profile.json")
    private val ioMutex = Mutex()

    private val _tasks = MutableStateFlow<List<RecipeTask>>(loadTasksFromDisk())
    private val _profile = MutableStateFlow<UserProfile?>(loadProfileFromDisk())

    fun observeUserProfile(): Flow<UserProfile?> = _profile.asStateFlow()

    fun observeTasks(): Flow<List<RecipeTask>> = _tasks.asStateFlow()

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            ioMutex.withLock {
                val now = System.currentTimeMillis()
                val existing = _profile.value
                val sanitized = UserProfile(
                    id = "local_user",
                    userId = "local_user",
                    fullName = profile.fullName.trim().ifBlank { "Lab Researcher" }.take(100),
                    email = profile.email.trim().take(160),
                    institution = profile.institution.trim().take(120),
                    departmentCode = profile.departmentCode.trim().take(40),
                    studentId = profile.studentId.trim().take(60),
                    batch = profile.batch.trim().take(40),
                    rollNumber = profile.rollNumber.trim().take(40),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                )
                writeAtomic(profileFile, sanitized.toJson().toString())
                _profile.value = sanitized
            }
        }
    }

    suspend fun createTask(task: RecipeTask): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ioMutex.withLock {
                val now = System.currentTimeMillis()
                val newId = UUID.randomUUID().toString()
                val created = task.copy(
                    id = newId,
                    userId = "local_user",
                    taskNumber = task.taskNumber.coerceIn(1, 999999),
                    taskName = task.taskName.trim().ifBlank {
                        "Task ${task.taskNumber.toString().padStart(2, '0')}"
                    }.take(120),
                    createdAt = now,
                    updatedAt = now,
                )
                val updatedList = (_tasks.value + created)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: 0L }
                persistTasksLocked(updatedList)
                newId
            }
        }
    }

    suspend fun updateTask(task: RecipeTask): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(task.id.isNotBlank()) { "Task ID must not be blank for update." }
            ioMutex.withLock {
                val now = System.currentTimeMillis()
                val existing = _tasks.value.firstOrNull { it.id == task.id }
                val updated = task.copy(
                    taskName = task.taskName.trim().ifBlank {
                        "Task ${task.taskNumber.toString().padStart(2, '0')}"
                    }.take(120),
                    currentStep = task.currentStep.coerceIn(0, 5),
                    totalFabricWeightGrams = task.totalFabricWeightGrams.coerceIn(0.0, 1_000_000.0),
                    notes = task.notes.take(1000),
                    createdAt = existing?.createdAt ?: task.createdAt ?: now,
                    updatedAt = now,
                )
                val nextList = _tasks.value
                    .map { if (it.id == task.id) updated else it }
                    .let { list -> if (list.any { it.id == task.id }) list else list + updated }
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: 0L }
                persistTasksLocked(nextList)
            }
        }
    }

    suspend fun renameTask(taskId: String, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            val sanitized = newName.trim().take(120)
            require(sanitized.isNotEmpty()) { "Task name cannot be empty." }
            ioMutex.withLock {
                val now = System.currentTimeMillis()
                val nextList = _tasks.value
                    .map { task ->
                        if (task.id == taskId) task.copy(taskName = sanitized, updatedAt = now) else task
                    }
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: 0L }
                persistTasksLocked(nextList)
            }
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            ioMutex.withLock {
                val nextList = _tasks.value.filterNot { it.id == taskId }
                persistTasksLocked(nextList)
            }
        }
    }

    private fun persistTasksLocked(tasks: List<RecipeTask>) {
        val array = JSONArray()
        tasks.forEach { array.put(it.toJson()) }
        writeAtomic(tasksFile, array.toString())
        _tasks.value = tasks
    }

    private fun writeAtomic(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun loadProfileFromDisk(): UserProfile? {
        if (!profileFile.exists()) return null
        return try {
            val obj = JSONObject(profileFile.readText(Charsets.UTF_8))
            UserProfile(
                id = obj.optString("id", "local_user"),
                userId = obj.optString("userId", "local_user"),
                fullName = obj.optString("fullName", ""),
                email = obj.optString("email", ""),
                institution = obj.optString("institution", ""),
                departmentCode = obj.optString("departmentCode", ""),
                studentId = obj.optString("studentId", ""),
                batch = obj.optString("batch", ""),
                rollNumber = obj.optString("rollNumber", ""),
                createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
                updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L },
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read local profile", e)
            null
        }
    }

    private fun loadTasksFromDisk(): List<RecipeTask> {
        if (!tasksFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(tasksFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(parseTask(it)) }
                }
            }.sortedByDescending { it.updatedAt ?: it.createdAt ?: 0L }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read local tasks", e)
            emptyList()
        }
    }

    // --- JSON Serialization ---

    private fun UserProfile.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("fullName", fullName)
        put("email", email)
        put("institution", institution)
        put("departmentCode", departmentCode)
        put("studentId", studentId)
        put("batch", batch)
        put("rollNumber", rollNumber)
        put("createdAt", createdAt ?: 0L)
        put("updatedAt", updatedAt ?: 0L)
    }

    private fun RecipeTask.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("taskNumber", taskNumber)
        put("taskName", taskName)
        put("currentStep", currentStep)
        put("fiberId", fiberId)
        put("fiberName", fiberName)
        put("fiberCategory", fiberCategory)
        put("blended", blended)
        put("shadeMode", shadeMode.name)
        put("shadeName", shadeName)
        put("shadeHex", shadeHex)
        put("selectedColors", JSONArray(selectedColors))
        put("selectedDyeClass", selectedDyeClass)
        put("totalFabricWeightGrams", totalFabricWeightGrams)
        put("weightDisplayUnit", weightDisplayUnit.symbol)
        put("volumeDisplayUnit", volumeDisplayUnit.symbol)
        put("components", JSONArray().apply { components.forEach { put(it.toJson()) } })
        put("notes", notes)
        put("createdAt", createdAt ?: 0L)
        put("updatedAt", updatedAt ?: 0L)
    }

    private fun ComponentRecipe.toJson(): JSONObject = JSONObject().apply {
        put("componentId", componentId)
        put("fiberName", fiberName)
        put("blendPercentage", blendPercentage)
        put("recommendedDyeClass", recommendedDyeClass)
        put("liquorRatio", liquorRatio)
        put("stockConcentrationMode", stockConcentrationMode.code)
        put("manualWaterAdjustmentMl", manualWaterAdjustmentMl)
        put("selectedDyeNames", JSONArray(selectedDyeNames))
        put("dyes", JSONArray().apply { dyes.forEach { put(it.toJson()) } })
        put("auxiliaries", JSONArray().apply { auxiliaries.forEach { put(it.toJson()) } })
        put("afterTreatments", JSONArray().apply { afterTreatments.forEach { put(it.toJson()) } })
    }

    private fun DyeRow.toJson(): JSONObject = JSONObject().apply {
        put("rowId", rowId)
        put("name", name)
        put("dyeClass", dyeClass)
        put("dyePercent", dyePercent)
        put("stockPercent", stockPercent)
        put("unitPricePerKg", unitPricePerKg)
        put("supplier", supplier)
    }

    private fun AuxiliaryRow.toJson(): JSONObject = JSONObject().apply {
        put("rowId", rowId)
        put("name", name)
        put("dosageGpl", dosageGpl)
        put("stockPercent", stockPercent)
        put("solidDirectAddition", solidDirectAddition)
    }

    private fun AfterTreatmentProcess.toJson(): JSONObject = JSONObject().apply {
        put("processType", processType.code)
        put("liquorRatio", liquorRatio)
        put("manualWaterAdjustmentMl", manualWaterAdjustmentMl)
        put("chemicals", JSONArray().apply { chemicals.forEach { put(it.toJson()) } })
    }

    // --- JSON Deserialization ---

    private fun parseTask(obj: JSONObject): RecipeTask {
        val colorsArr = obj.optJSONArray("selectedColors")
        val selectedColors = buildList {
            if (colorsArr != null) {
                for (i in 0 until colorsArr.length()) {
                    val v = colorsArr.optString(i, "")
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        val compArr = obj.optJSONArray("components")
        val components = buildList {
            if (compArr != null) {
                for (i in 0 until compArr.length()) {
                    compArr.optJSONObject(i)?.let { add(parseComponent(it)) }
                }
            }
        }
        val shadeModeRaw = obj.optString("shadeMode", "SOLID")
        val shadeMode = ShadeMode.entries.firstOrNull { it.name == shadeModeRaw } ?: ShadeMode.SOLID

        return RecipeTask(
            id = obj.optString("id", UUID.randomUUID().toString()),
            userId = obj.optString("userId", "local_user"),
            taskNumber = obj.optInt("taskNumber", 1),
            taskName = obj.optString("taskName", "Task 01"),
            currentStep = obj.optInt("currentStep", 0),
            fiberId = obj.optString("fiberId", ""),
            fiberName = obj.optString("fiberName", ""),
            fiberCategory = obj.optString("fiberCategory", ""),
            blended = obj.optBoolean("blended", false),
            shadeMode = shadeMode,
            shadeName = obj.optString("shadeName", ""),
            shadeHex = obj.optString("shadeHex", "#006A4E"),
            selectedColors = selectedColors,
            selectedDyeClass = obj.optString("selectedDyeClass", ""),
            totalFabricWeightGrams = obj.optDouble("totalFabricWeightGrams", 10.0),
            weightDisplayUnit = WeightUnit.fromSymbol(obj.optString("weightDisplayUnit", "g")),
            volumeDisplayUnit = VolumeUnit.fromSymbol(obj.optString("volumeDisplayUnit", "mL")),
            components = components,
            notes = obj.optString("notes", ""),
            createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
            updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L },
        )
    }

    private fun parseComponent(obj: JSONObject): ComponentRecipe {
        val selectedNamesArr = obj.optJSONArray("selectedDyeNames")
        val selectedNames = buildList {
            if (selectedNamesArr != null) {
                for (i in 0 until selectedNamesArr.length()) {
                    val v = selectedNamesArr.optString(i, "")
                    if (v.isNotEmpty()) add(v)
                }
            }
        }
        val dyesArr = obj.optJSONArray("dyes")
        val dyes = buildList {
            if (dyesArr != null) {
                for (i in 0 until dyesArr.length()) {
                    dyesArr.optJSONObject(i)?.let { d ->
                        add(
                            DyeRow(
                                rowId = d.optString("rowId", "d$i"),
                                name = d.optString("name", ""),
                                dyeClass = d.optString("dyeClass", ""),
                                dyePercent = d.optDouble("dyePercent", 1.0),
                                stockPercent = d.optDouble("stockPercent", 1.0),
                                unitPricePerKg = d.optDouble("unitPricePerKg", 0.0),
                                supplier = d.optString("supplier", ""),
                            )
                        )
                    }
                }
            }
        }
        val auxArr = obj.optJSONArray("auxiliaries")
        val auxiliaries = buildList {
            if (auxArr != null) {
                for (i in 0 until auxArr.length()) {
                    auxArr.optJSONObject(i)?.let { add(parseAuxiliary(it)) }
                }
            }
        }
        val atArr = obj.optJSONArray("afterTreatments")
        val afterTreatments = buildList {
            if (atArr != null) {
                for (i in 0 until atArr.length()) {
                    atArr.optJSONObject(i)?.let { at ->
                        val type = AfterTreatmentType.fromCode(at.optString("processType", ""))
                            ?: return@let
                        val chemsArr = at.optJSONArray("chemicals")
                        val chems = buildList {
                            if (chemsArr != null) {
                                for (j in 0 until chemsArr.length()) {
                                    chemsArr.optJSONObject(j)?.let { add(parseAuxiliary(it)) }
                                }
                            }
                        }
                        add(
                            AfterTreatmentProcess(
                                processType = type,
                                liquorRatio = at.optDouble("liquorRatio", 10.0),
                                manualWaterAdjustmentMl = at.optDouble("manualWaterAdjustmentMl", 0.0),
                                chemicals = chems,
                            )
                        )
                    }
                }
            }
        }
        return ComponentRecipe(
            componentId = obj.optString("componentId", "c1"),
            fiberName = obj.optString("fiberName", "Cotton"),
            blendPercentage = obj.optDouble("blendPercentage", 100.0),
            recommendedDyeClass = obj.optString("recommendedDyeClass", "Reactive Dyes"),
            liquorRatio = obj.optDouble("liquorRatio", 10.0),
            stockConcentrationMode = StockConcentrationMode.fromCode(
                obj.optString("stockConcentrationMode", "PERCENT_WV")
            ),
            manualWaterAdjustmentMl = obj.optDouble("manualWaterAdjustmentMl", 0.0),
            selectedDyeNames = selectedNames,
            dyes = dyes,
            auxiliaries = auxiliaries,
            afterTreatments = afterTreatments,
        )
    }

    private fun parseAuxiliary(a: JSONObject): AuxiliaryRow = AuxiliaryRow(
        rowId = a.optString("rowId", "a"),
        name = a.optString("name", ""),
        dosageGpl = a.optDouble("dosageGpl", 1.0),
        stockPercent = a.optDouble("stockPercent", 5.0),
        solidDirectAddition = a.optBoolean("solidDirectAddition", false),
    )

    private companion object {
        const val TAG = "DyeProRepo"
    }
}
