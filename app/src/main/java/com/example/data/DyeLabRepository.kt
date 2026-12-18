package com.example.data

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DyeLabRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    // --- User Academic Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = profile.fullName.trim().ifBlank {
                auth.currentUser?.displayName?.trim()?.ifBlank { "Textile Student" } ?: "Textile Student"
            }.take(100)
            val cleanEmail = profile.email.trim().ifBlank { auth.currentUser?.email.orEmpty() }.take(160)
            val cleanInstitution = profile.institution.trim().take(120)
            val cleanDept = profile.departmentCode.trim().take(40)
            val cleanStudentId = profile.studentId.trim().take(60)
            val cleanBatch = profile.batch.trim().take(40)
            val cleanRoll = profile.rollNumber.trim().take(40)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "email" to cleanEmail,
                        "institution" to cleanInstitution,
                        "departmentCode" to cleanDept,
                        "studentId" to cleanStudentId,
                        "batch" to cleanBatch,
                        "rollNumber" to cleanRoll,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to cleanName,
                        "email" to cleanEmail,
                        "institution" to cleanInstitution,
                        "departmentCode" to cleanDept,
                        "studentId" to cleanStudentId,
                        "batch" to cleanBatch,
                        "rollNumber" to cleanRoll,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Recipe Tasks ---

    fun observeTasks(userId: String): Flow<List<RecipeTask>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents
                        .mapNotNull { doc -> doc.toRecipeTask() }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createTask(task: RecipeTask): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = task.toCreatePayload(uid)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(task: RecipeTask): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank()) { "Task ID must not be blank for update." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(task.id)
            docPath = docRef.path
            docRef.update(task.toUpdatePayload()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameTask(taskId: String, newName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            val sanitized = newName.trim().take(120)
            require(sanitized.isNotEmpty()) { "Task name cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "taskName" to sanitized,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 1:1 Serialization Matching firestore.rules (no "id" field, native Maps & Lists) ---

    private fun RecipeTask.toCreatePayload(uid: String): Map<String, Any> =
        toCommonFields() + mapOf(
            "userId" to uid,
            "taskNumber" to taskNumber.coerceIn(1, 999999),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

    private fun RecipeTask.toUpdatePayload(): Map<String, Any> =
        toCommonFields() + mapOf(
            "updatedAt" to FieldValue.serverTimestamp(),
        )

    private fun RecipeTask.toCommonFields(): Map<String, Any> {
        val validCategory = when (fiberCategory) {
            "NATURAL", "SYNTHETIC", "BLENDED", "REGENERATED" -> fiberCategory
            else -> ""
        }
        return mapOf(
            "taskName" to taskName.trim().ifBlank { "Task ${taskNumber.toString().padStart(2, '0')}" }.take(120),
            "currentStep" to currentStep.coerceIn(0, 5),
            "fiberId" to fiberId.take(80),
            "fiberName" to fiberName.take(100),
            "fiberCategory" to validCategory,
            "blended" to blended,
            "shadeMode" to shadeMode.name,
            "shadeName" to shadeName.take(100),
            "shadeHex" to shadeHex.take(16),
            "selectedColors" to selectedColors.take(10),
            "selectedDyeClass" to selectedDyeClass.take(100),
            "totalFabricWeightGrams" to totalFabricWeightGrams.coerceIn(0.0, 1_000_000.0),
            "weightDisplayUnit" to weightDisplayUnit.symbol,
            "volumeDisplayUnit" to volumeDisplayUnit.symbol,
            "components" to components.take(6).map { it.toMap() },
            "notes" to notes.take(1000),
        )
    }

    private fun ComponentRecipe.toMap(): Map<String, Any> = mapOf(
        "componentId" to componentId,
        "fiberName" to fiberName,
        "blendPercentage" to blendPercentage,
        "recommendedDyeClass" to recommendedDyeClass,
        "liquorRatio" to liquorRatio,
        "stockConcentrationMode" to stockConcentrationMode.code,
        "manualWaterAdjustmentMl" to manualWaterAdjustmentMl,
        "selectedDyeNames" to selectedDyeNames,
        "dyes" to dyes.map { it.toMap() },
        "auxiliaries" to auxiliaries.map { it.toMap() },
        "afterTreatments" to afterTreatments.map { it.toMap() },
    )

    private fun DyeRow.toMap(): Map<String, Any> = mapOf(
        "rowId" to rowId,
        "name" to name,
        "dyeClass" to dyeClass,
        "dyePercent" to dyePercent,
        "stockPercent" to stockPercent,
        "unitPricePerKg" to unitPricePerKg,
        "supplier" to supplier,
    )

    private fun AuxiliaryRow.toMap(): Map<String, Any> = mapOf(
        "rowId" to rowId,
        "name" to name,
        "dosageGpl" to dosageGpl,
        "stockPercent" to stockPercent,
        "solidDirectAddition" to solidDirectAddition,
    )

    private fun AfterTreatmentProcess.toMap(): Map<String, Any> = mapOf(
        "processType" to processType.code,
        "liquorRatio" to liquorRatio,
        "manualWaterAdjustmentMl" to manualWaterAdjustmentMl,
        "chemicals" to chemicals.map { it.toMap() },
    )

    // --- Safe Deserialization with Number Coercion & ESTIMATE Server Timestamps ---

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toRecipeTask(): RecipeTask? {
        val data = data ?: return null
        val createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        val selectedColors = (data["selectedColors"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?: emptyList()

        val rawComponents = (data["components"] as? List<*>)
            ?.mapNotNull { it as? Map<String, Any?> }
            ?: emptyList()

        val components = rawComponents.map { map -> parseComponent(map) }

        val shadeModeRaw = data["shadeMode"] as? String ?: "SOLID"
        val shadeMode = ShadeMode.entries.firstOrNull { it.name == shadeModeRaw } ?: ShadeMode.SOLID

        return RecipeTask(
            id = id,
            userId = data["userId"] as? String ?: "",
            taskNumber = (data["taskNumber"] as? Number)?.toInt() ?: 1,
            taskName = data["taskName"] as? String ?: "Task 01",
            currentStep = (data["currentStep"] as? Number)?.toInt() ?: 0,
            fiberId = data["fiberId"] as? String ?: "",
            fiberName = data["fiberName"] as? String ?: "",
            fiberCategory = data["fiberCategory"] as? String ?: "",
            blended = data["blended"] as? Boolean ?: false,
            shadeMode = shadeMode,
            shadeName = data["shadeName"] as? String ?: "",
            shadeHex = data["shadeHex"] as? String ?: "#006A4E",
            selectedColors = selectedColors,
            selectedDyeClass = data["selectedDyeClass"] as? String ?: "",
            totalFabricWeightGrams = (data["totalFabricWeightGrams"] as? Number)?.toDouble() ?: 10.0,
            weightDisplayUnit = WeightUnit.fromSymbol(data["weightDisplayUnit"] as? String ?: "g"),
            volumeDisplayUnit = VolumeUnit.fromSymbol(data["volumeDisplayUnit"] as? String ?: "mL"),
            components = components,
            notes = data["notes"] as? String ?: "",
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseComponent(map: Map<String, Any?>): ComponentRecipe {
        val dyes = (map["dyes"] as? List<*>)
            ?.mapNotNull { it as? Map<String, Any?> }
            ?.map { d ->
                DyeRow(
                    rowId = d["rowId"] as? String ?: "d",
                    name = d["name"] as? String ?: "",
                    dyeClass = d["dyeClass"] as? String ?: "",
                    dyePercent = (d["dyePercent"] as? Number)?.toDouble() ?: 1.0,
                    stockPercent = (d["stockPercent"] as? Number)?.toDouble() ?: 1.0,
                    unitPricePerKg = (d["unitPricePerKg"] as? Number)?.toDouble() ?: 0.0,
                    supplier = d["supplier"] as? String ?: "",
                )
            } ?: emptyList()

        val auxiliaries = (map["auxiliaries"] as? List<*>)
            ?.mapNotNull { it as? Map<String, Any?> }
            ?.map { a -> parseAuxiliary(a) }
            ?: emptyList()

        val afterTreatments = (map["afterTreatments"] as? List<*>)
            ?.mapNotNull { it as? Map<String, Any?> }
            ?.mapNotNull { at ->
                val type = AfterTreatmentType.fromCode(at["processType"] as? String ?: "")
                    ?: return@mapNotNull null
                val chems = (at["chemicals"] as? List<*>)
                    ?.mapNotNull { it as? Map<String, Any?> }
                    ?.map { parseAuxiliary(it) }
                    ?: emptyList()
                AfterTreatmentProcess(
                    processType = type,
                    liquorRatio = (at["liquorRatio"] as? Number)?.toDouble() ?: 10.0,
                    manualWaterAdjustmentMl = (at["manualWaterAdjustmentMl"] as? Number)?.toDouble() ?: 0.0,
                    chemicals = chems,
                )
            } ?: emptyList()

        val selectedDyes = (map["selectedDyeNames"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?: emptyList()

        return ComponentRecipe(
            componentId = map["componentId"] as? String ?: "c1",
            fiberName = map["fiberName"] as? String ?: "Cotton",
            blendPercentage = (map["blendPercentage"] as? Number)?.toDouble() ?: 100.0,
            recommendedDyeClass = map["recommendedDyeClass"] as? String ?: "Reactive Dyes",
            liquorRatio = (map["liquorRatio"] as? Number)?.toDouble() ?: 10.0,
            stockConcentrationMode = StockConcentrationMode.fromCode(
                map["stockConcentrationMode"] as? String ?: "PERCENT_WV"
            ),
            manualWaterAdjustmentMl = (map["manualWaterAdjustmentMl"] as? Number)?.toDouble() ?: 0.0,
            selectedDyeNames = selectedDyes,
            dyes = dyes,
            auxiliaries = auxiliaries,
            afterTreatments = afterTreatments,
        )
    }

    private fun parseAuxiliary(a: Map<String, Any?>): AuxiliaryRow = AuxiliaryRow(
        rowId = a["rowId"] as? String ?: "a",
        name = a["name"] as? String ?: "",
        dosageGpl = (a["dosageGpl"] as? Number)?.toDouble() ?: 1.0,
        stockPercent = (a["stockPercent"] as? Number)?.toDouble() ?: 5.0,
        solidDirectAddition = a["solidDirectAddition"] as? Boolean ?: false,
    )
}
