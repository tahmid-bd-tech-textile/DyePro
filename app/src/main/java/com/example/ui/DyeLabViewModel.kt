package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DyeLabRepository
import com.example.domain.CalculatedTaskSummary
import com.example.domain.RecipeCalculator
import com.example.domain.TextileDatabase
import com.example.model.AfterTreatmentProcess
import com.example.model.AfterTreatmentType
import com.example.model.AuxiliaryRow
import com.example.model.ComponentRecipe
import com.example.model.DyeRow
import com.example.model.FiberOption
import com.example.model.RecipeTask
import com.example.model.ShadeMode
import com.example.model.StockConcentrationMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VolumeUnit
import com.example.model.WeightUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class DyeLabViewModel(
    private val repository: DyeLabRepository,
) : ViewModel() {

    val tasksState: StateFlow<UiState<List<RecipeTask>>> = repository.observeTasks()
        .map<List<RecipeTask>, UiState<List<RecipeTask>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing tasks", error)
            emit(UiState.Error(error.localizedMessage ?: "Failed to load laboratory tasks."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _activeTask = MutableStateFlow<RecipeTask?>(null)
    val activeTask: StateFlow<RecipeTask?> = _activeTask.asStateFlow()

    val calculatedSummary: StateFlow<CalculatedTaskSummary?> = _activeTask
        .map { task -> task?.let { RecipeCalculator.calculateTask(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var autoSaveJob: Job? = null

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    // --- Profile Management ---

    fun saveAcademicProfile(
        fullName: String,
        email: String,
    ) {
        viewModelScope.launch {
            val profile = UserProfile(
                fullName = fullName.ifBlank { "DyePro User" },
                email = email,
            )
            repository.saveUserProfile(profile)
                .onSuccess { _snackbarMessage.value = "Profile saved." }
                .onFailure { _snackbarMessage.value = "Could not save profile: ${it.localizedMessage}" }
        }
    }

    // --- Task Dashboard Management ---

    fun createNewTask(onCreated: (RecipeTask) -> Unit) {
        viewModelScope.launch {
            val existingTasks = (tasksState.value as? UiState.Success)?.data ?: emptyList()
            val nextNumber = (existingTasks.maxOfOrNull { it.taskNumber } ?: 0) + 1
            val defaultName = "Task ${nextNumber.toString().padStart(2, '0')}"
            val draft = RecipeTask(
                taskNumber = nextNumber,
                taskName = defaultName,
                currentStep = 0,
                totalFabricWeightGrams = 10.0,
                components = emptyList(),
            )
            repository.createTask(draft)
                .onSuccess { newId ->
                    val created = draft.copy(id = newId)
                    _activeTask.value = created
                    onCreated(created)
                }
                .onFailure { err ->
                    _snackbarMessage.value = "Failed to create task: ${err.localizedMessage}"
                }
        }
    }

    fun openTask(task: RecipeTask) {
        _activeTask.value = task
        _saveStatus.value = "Saved"
    }

    fun renameTask(taskId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) {
            _snackbarMessage.value = "Task name cannot be empty."
            return
        }
        viewModelScope.launch {
            repository.renameTask(taskId, clean)
                .onSuccess {
                    if (_activeTask.value?.id == taskId) {
                        _activeTask.value = _activeTask.value?.copy(taskName = clean)
                    }
                    _snackbarMessage.value = "Task renamed to \"$clean\"."
                }
                .onFailure { _snackbarMessage.value = "Rename failed: ${it.localizedMessage}" }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onSuccess {
                    if (_activeTask.value?.id == taskId) {
                        _activeTask.value = null
                    }
                    _snackbarMessage.value = "Task deleted."
                }
                .onFailure { _snackbarMessage.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun updateActiveTaskStep(step: Int) {
        mutateActiveTask(immediateSave = true) { it.copy(currentStep = step.coerceIn(0, 5)) }
    }

    fun updateActiveTaskName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            mutateActiveTask { it.copy(taskName = trimmed.take(120)) }
        }
    }

    // --- PAGE 01: Fiber & Fabric Selection ---

    fun selectFiber(fiber: FiberOption) {
        mutateActiveTask(immediateSave = true) { current ->
            val isSameFiber = current.fiberId == fiber.id && current.components.isNotEmpty()
            val newComponents = if (isSameFiber) {
                current.components
            } else {
                fiber.defaultComponents.mapIndexed { idx, spec ->
                    val defaultAux = TextileDatabase.defaultAuxiliariesForDyeClass(spec.defaultDyeClass)
                        .map { (name, dosage) ->
                            val suggestion = TextileDatabase.auxiliaries.firstOrNull { it.name == name }
                            AuxiliaryRow(
                                name = name,
                                dosageGpl = dosage,
                                stockPercent = suggestion?.defaultStockPercent ?: 5.0,
                                solidDirectAddition = false,
                            )
                        }
                    ComponentRecipe(
                        componentId = "comp_${idx + 1}_${UUID.randomUUID().toString().take(4)}",
                        fiberName = spec.fiberName,
                        blendPercentage = spec.defaultPercent,
                        recommendedDyeClass = spec.defaultDyeClass,
                        liquorRatio = spec.defaultLiquorRatio,
                        stockConcentrationMode = StockConcentrationMode.PERCENT_WV,
                        dyes = listOf(
                            DyeRow(
                                name = "",
                                dyeClass = spec.defaultDyeClass,
                                dyePercent = 1.0,
                                stockPercent = 1.0,
                            )
                        ),
                        auxiliaries = defaultAux,
                        afterTreatments = emptyList(),
                    )
                }
            }
            val primaryDyeClass = fiber.defaultComponents.joinToString(" + ") { it.defaultDyeClass }
            current.copy(
                fiberId = fiber.id,
                fiberName = fiber.name,
                fiberCategory = fiber.category.name,
                blended = fiber.defaultComponents.size > 1,
                selectedDyeClass = primaryDyeClass,
                components = newComponents,
            )
        }
    }

    // --- PAGE 02: Color & Shade Selection ---

    fun selectSolidShade(name: String, hex: String) {
        mutateActiveTask { current ->
            current.copy(
                shadeMode = ShadeMode.SOLID,
                shadeName = name,
                shadeHex = hex,
                selectedColors = listOf(name),
            )
        }
    }

    fun selectCombinedShadePreset(name: String, colors: List<String>, hex: String) {
        mutateActiveTask { current ->
            current.copy(
                shadeMode = ShadeMode.COMBINED,
                shadeName = name,
                shadeHex = hex,
                selectedColors = colors,
            )
        }
    }

    fun toggleCombinedColor(colorName: String, swatchHex: String) {
        mutateActiveTask { current ->
            val updated = if (current.selectedColors.contains(colorName)) {
                current.selectedColors - colorName
            } else {
                (current.selectedColors + colorName).take(5)
            }
            val combinedName = if (updated.isEmpty()) "" else updated.joinToString(" + ")
            current.copy(
                shadeMode = ShadeMode.COMBINED,
                selectedColors = updated,
                shadeName = combinedName,
                shadeHex = if (updated.isEmpty()) current.shadeHex else swatchHex,
            )
        }
    }

    fun setCustomShade(name: String, hex: String) {
        val cleanHex = if (hex.startsWith("#")) hex.uppercase() else "#${hex.uppercase()}"
        mutateActiveTask { current ->
            current.copy(
                shadeMode = ShadeMode.CUSTOM,
                shadeName = name.take(100),
                shadeHex = cleanHex.take(16),
                selectedColors = if (name.isBlank()) emptyList() else listOf(name.take(40)),
            )
        }
    }

    // --- PAGE 03: Dye Selection & Suggestions ---

    fun toggleDyeSelection(
        componentIndex: Int,
        dyeName: String,
        dyeClass: String,
        supplier: String,
        manualPricePerKg: Double = 0.0,
    ) {
        mutateActiveTask { current ->
            val updatedComponents = current.components.mapIndexed { idx, comp ->
                if (idx != componentIndex) return@mapIndexed comp
                val alreadySelected = comp.selectedDyeNames.contains(dyeName)
                val newSelectedNames = if (alreadySelected) {
                    comp.selectedDyeNames - dyeName
                } else {
                    comp.selectedDyeNames + dyeName
                }
                val cleanedExisting = comp.dyes.filter { it.name.isNotBlank() }
                val updatedDyes = if (alreadySelected) {
                    cleanedExisting.filterNot { it.name == dyeName }
                } else {
                    if (cleanedExisting.any { it.name == dyeName }) cleanedExisting
                    else cleanedExisting + DyeRow(
                        name = dyeName,
                        dyeClass = dyeClass,
                        dyePercent = 1.0,
                        stockPercent = 1.0,
                        unitPricePerKg = manualPricePerKg,
                        supplier = supplier,
                    )
                }
                val finalDyes = updatedDyes.ifEmpty {
                    listOf(DyeRow(name = "", dyeClass = comp.recommendedDyeClass, dyePercent = 1.0, stockPercent = 1.0))
                }
                val resolvedClass = finalDyes.firstOrNull { it.dyeClass.isNotBlank() }?.dyeClass
                    ?: comp.recommendedDyeClass
                comp.copy(
                    selectedDyeNames = newSelectedNames,
                    recommendedDyeClass = resolvedClass,
                    dyes = finalDyes,
                )
            }
            val summaryDyeClass = updatedComponents.joinToString(" + ") { it.recommendedDyeClass }
            current.copy(
                components = updatedComponents,
                selectedDyeClass = summaryDyeClass,
            )
        }
    }

    fun updateDyePrice(componentIndex: Int, dyeName: String, pricePerKg: Double) {
        mutateActiveTask { current ->
            val updatedComponents = current.components.mapIndexed { idx, comp ->
                if (idx != componentIndex) comp
                else comp.copy(
                    dyes = comp.dyes.map { d ->
                        if (d.name == dyeName) d.copy(unitPricePerKg = pricePerKg.coerceAtLeast(0.0)) else d
                    }
                )
            }
            current.copy(components = updatedComponents)
        }
    }

    // --- PAGE 04: Main Recipe Calculations ---

    fun updateTotalFabricWeight(weightInDisplayUnit: Double) {
        val current = _activeTask.value ?: return
        val grams = RecipeCalculator.weightFromUnitToGrams(
            weightInDisplayUnit.coerceAtLeast(0.0),
            current.weightDisplayUnit
        )
        mutateActiveTask { it.copy(totalFabricWeightGrams = grams) }
    }

    fun setWeightDisplayUnit(unit: WeightUnit) {
        mutateActiveTask { it.copy(weightDisplayUnit = unit) }
    }

    fun setVolumeDisplayUnit(unit: VolumeUnit) {
        mutateActiveTask { it.copy(volumeDisplayUnit = unit) }
    }

    fun updateBlendPercentage(componentIndex: Int, percentage: Double) {
        mutateActiveTask { current ->
            val updated = current.components.mapIndexed { idx, comp ->
                if (idx == componentIndex) comp.copy(blendPercentage = percentage.coerceIn(0.0, 100.0))
                else comp
            }
            current.copy(components = updated)
        }
    }

    fun addBlendComponent(fiberName: String, dyeClass: String) {
        mutateActiveTask { current ->
            if (current.components.size >= 6) return@mutateActiveTask current
            val newComp = ComponentRecipe(
                fiberName = fiberName.ifBlank { "Additional Fiber" },
                blendPercentage = 0.0,
                recommendedDyeClass = dyeClass.ifBlank { "Reactive Dyes" },
                liquorRatio = 10.0,
                dyes = listOf(DyeRow(name = "", dyeClass = dyeClass.ifBlank { "Reactive Dyes" })),
                auxiliaries = listOf(AuxiliaryRow(name = "Wetting Agent", dosageGpl = 1.0, stockPercent = 5.0)),
            )
            current.copy(
                blended = true,
                components = current.components + newComp,
            )
        }
    }

    fun removeBlendComponent(componentIndex: Int) {
        mutateActiveTask { current ->
            if (current.components.size <= 1) return@mutateActiveTask current
            val updated = current.components.filterIndexed { idx, _ -> idx != componentIndex }
            current.copy(
                blended = updated.size > 1,
                components = updated,
            )
        }
    }

    fun updateComponentLiquorRatio(componentIndex: Int, ratio: Double) {
        mutateComponent(componentIndex) { it.copy(liquorRatio = ratio.coerceAtLeast(0.0)) }
    }

    fun updateComponentStockMode(componentIndex: Int, mode: StockConcentrationMode) {
        mutateComponent(componentIndex) { it.copy(stockConcentrationMode = mode) }
    }

    fun updateComponentWaterAdjustment(componentIndex: Int, adjustmentMl: Double) {
        mutateComponent(componentIndex) { it.copy(manualWaterAdjustmentMl = adjustmentMl) }
    }

    fun addDyeRow(componentIndex: Int) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(
                dyes = comp.dyes + DyeRow(
                    name = "",
                    dyeClass = comp.recommendedDyeClass,
                    dyePercent = 1.0,
                    stockPercent = if (comp.stockConcentrationMode == StockConcentrationMode.PERCENT_WV) 1.0 else 10.0,
                )
            )
        }
    }

    fun removeDyeRow(componentIndex: Int, rowId: String) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(dyes = comp.dyes.filterNot { it.rowId == rowId })
        }
    }

    fun updateDyeRow(componentIndex: Int, updatedRow: DyeRow) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(dyes = comp.dyes.map { if (it.rowId == updatedRow.rowId) updatedRow else it })
        }
    }

    fun reorderDyes(componentIndex: Int, fromIndex: Int, toIndex: Int) {
        mutateComponent(componentIndex) { comp ->
            if (fromIndex !in comp.dyes.indices || toIndex !in comp.dyes.indices || fromIndex == toIndex) {
                return@mutateComponent comp
            }
            val reordered = comp.dyes.toMutableList().apply {
                val moved = removeAt(fromIndex)
                add(toIndex, moved)
            }
            comp.copy(dyes = reordered)
        }
    }

    fun addAuxiliaryRow(componentIndex: Int) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(
                auxiliaries = comp.auxiliaries + AuxiliaryRow(
                    name = "",
                    dosageGpl = 1.0,
                    stockPercent = if (comp.stockConcentrationMode == StockConcentrationMode.PERCENT_WV) 5.0 else 50.0,
                    solidDirectAddition = false,
                )
            )
        }
    }

    fun removeAuxiliaryRow(componentIndex: Int, rowId: String) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(auxiliaries = comp.auxiliaries.filterNot { it.rowId == rowId })
        }
    }

    fun updateAuxiliaryRow(componentIndex: Int, updatedRow: AuxiliaryRow) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(auxiliaries = comp.auxiliaries.map { if (it.rowId == updatedRow.rowId) updatedRow else it })
        }
    }

    fun reorderAuxiliaries(componentIndex: Int, fromIndex: Int, toIndex: Int) {
        mutateComponent(componentIndex) { comp ->
            if (fromIndex !in comp.auxiliaries.indices || toIndex !in comp.auxiliaries.indices || fromIndex == toIndex) {
                return@mutateComponent comp
            }
            val reordered = comp.auxiliaries.toMutableList().apply {
                val moved = removeAt(fromIndex)
                add(toIndex, moved)
            }
            comp.copy(auxiliaries = reordered)
        }
    }

    fun resetComponentDefaults(componentIndex: Int) {
        mutateComponent(componentIndex) { comp ->
            val defaults = TextileDatabase.defaultAuxiliariesForDyeClass(comp.recommendedDyeClass)
                .map { (name, dosage) ->
                    val s = TextileDatabase.auxiliaries.firstOrNull { it.name == name }
                    AuxiliaryRow(name = name, dosageGpl = dosage, stockPercent = s?.defaultStockPercent ?: 5.0)
                }
            comp.copy(
                liquorRatio = 10.0,
                manualWaterAdjustmentMl = 0.0,
                auxiliaries = defaults,
            )
        }
    }

    // --- PAGE 05: Multi-Select After-Treatment Processes ---

    fun toggleAfterTreatmentProcess(componentIndex: Int, type: AfterTreatmentType, enable: Boolean) {
        mutateComponent(componentIndex) { comp ->
            val exists = comp.afterTreatments.any { it.processType == type }
            val updated = if (enable && !exists) {
                val suggestedChems = TextileDatabase.afterTreatmentSuggestionsFor(type)
                    .take(2)
                    .map { s ->
                        AuxiliaryRow(
                            name = s.name,
                            dosageGpl = 1.0,
                            stockPercent = s.defaultStockPercent,
                            solidDirectAddition = false,
                        )
                    }
                comp.afterTreatments + AfterTreatmentProcess(
                    processType = type,
                    liquorRatio = comp.liquorRatio.coerceAtLeast(10.0),
                    chemicals = suggestedChems,
                )
            } else if (!enable && exists) {
                comp.afterTreatments.filterNot { it.processType == type }
            } else {
                comp.afterTreatments
            }
            comp.copy(afterTreatments = updated.sortedBy { it.processType.ordinal })
        }
    }

    fun updateAfterTreatmentLiquorRatio(componentIndex: Int, type: AfterTreatmentType, ratio: Double) {
        mutateAfterTreatment(componentIndex, type) { it.copy(liquorRatio = ratio.coerceAtLeast(0.0)) }
    }

    fun updateAfterTreatmentWaterAdjustment(componentIndex: Int, type: AfterTreatmentType, adjustmentMl: Double) {
        mutateAfterTreatment(componentIndex, type) { it.copy(manualWaterAdjustmentMl = adjustmentMl) }
    }

    fun addAfterTreatmentChemical(componentIndex: Int, type: AfterTreatmentType) {
        mutateAfterTreatment(componentIndex, type) { proc ->
            proc.copy(
                chemicals = proc.chemicals + AuxiliaryRow(
                    name = "",
                    dosageGpl = 1.0,
                    stockPercent = 5.0,
                    solidDirectAddition = false,
                )
            )
        }
    }

    fun removeAfterTreatmentChemical(componentIndex: Int, type: AfterTreatmentType, rowId: String) {
        mutateAfterTreatment(componentIndex, type) { proc ->
            proc.copy(chemicals = proc.chemicals.filterNot { it.rowId == rowId })
        }
    }

    fun updateAfterTreatmentChemical(componentIndex: Int, type: AfterTreatmentType, updatedRow: AuxiliaryRow) {
        mutateAfterTreatment(componentIndex, type) { proc ->
            proc.copy(chemicals = proc.chemicals.map { if (it.rowId == updatedRow.rowId) updatedRow else it })
        }
    }

    fun reorderAfterTreatmentChemicals(
        componentIndex: Int,
        type: AfterTreatmentType,
        fromIndex: Int,
        toIndex: Int,
    ) {
        mutateAfterTreatment(componentIndex, type) { proc ->
            if (fromIndex !in proc.chemicals.indices || toIndex !in proc.chemicals.indices || fromIndex == toIndex) {
                return@mutateAfterTreatment proc
            }
            val reordered = proc.chemicals.toMutableList().apply {
                val moved = removeAt(fromIndex)
                add(toIndex, moved)
            }
            proc.copy(chemicals = reordered)
        }
    }

    // --- PAGE 06: Lab Notes ---

    fun updateTaskNotes(notes: String) {
        mutateActiveTask { it.copy(notes = notes.take(1000)) }
    }

    fun forceSaveNow() {
        val current = _activeTask.value ?: return
        if (current.id.isBlank()) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            _saveStatus.value = "Saving…"
            repository.updateTask(current)
                .onSuccess { _saveStatus.value = "Saved" }
                .onFailure { _saveStatus.value = "Save failed" }
        }
    }

    // --- Internal Mutation & Debounced Auto-Save ---

    private fun mutateComponent(componentIndex: Int, transform: (ComponentRecipe) -> ComponentRecipe) {
        mutateActiveTask { current ->
            val updated = current.components.mapIndexed { idx, comp ->
                if (idx == componentIndex) transform(comp) else comp
            }
            current.copy(components = updated)
        }
    }

    private fun mutateAfterTreatment(
        componentIndex: Int,
        type: AfterTreatmentType,
        transform: (AfterTreatmentProcess) -> AfterTreatmentProcess,
    ) {
        mutateComponent(componentIndex) { comp ->
            comp.copy(
                afterTreatments = comp.afterTreatments.map { proc ->
                    if (proc.processType == type) transform(proc) else proc
                }
            )
        }
    }

    private fun mutateActiveTask(
        immediateSave: Boolean = false,
        transform: (RecipeTask) -> RecipeTask,
    ) {
        val current = _activeTask.value ?: return
        val updated = transform(current)
        _activeTask.value = updated
        if (updated.id.isBlank()) return

        autoSaveJob?.cancel()
        _saveStatus.value = "Saving…"
        autoSaveJob = viewModelScope.launch {
            if (!immediateSave) delay(600L)
            repository.updateTask(updated)
                .onSuccess { _saveStatus.value = "Saved" }
                .onFailure { err ->
                    _saveStatus.value = "Retry Save"
                    Log.w(TAG, "Auto-save failed: ${err.message}")
                }
        }
    }

    private companion object {
        const val TAG = "DyeProVM"
    }
}
