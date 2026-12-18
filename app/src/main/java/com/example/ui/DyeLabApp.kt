package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.DyeLabRepository
import com.example.data.ThemePreferencesRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.domain.RecipeCalculator
import com.example.ui.components.WorkflowStepperBar
import com.example.ui.screens.AcademicProfileDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.Page01FiberSelectionScreen
import com.example.ui.screens.Page02ShadeSelectionScreen
import com.example.ui.screens.Page03DyeSelectionScreen
import com.example.ui.screens.Page04RecipeCalculationScreen
import com.example.ui.screens.Page05AfterTreatmentScreen
import com.example.ui.screens.Page06ReportSummaryScreen
import com.example.ui.theme.DyeLabTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_WORKFLOW = "recipe_workflow"

@Composable
fun DyeLabApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeRepo = remember(context) { ThemePreferencesRepository(context.applicationContext) }
    val savedDarkPref by themeRepo.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = savedDarkPref ?: systemDark

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    DyeLabTheme(darkTheme = isDarkTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedDyeLabShell(
                    currentUserId = uid,
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = {
                        scope.launch { themeRepo.setDarkMode(!isDarkTheme) }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedDyeLabShell(
    currentUserId: String,
    displayName: String,
    email: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Parameterized ViewModel keyed by currentUserId with custom Firestore database ID
    val viewModel: DyeLabViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DyeLabViewModel(
                    repository = DyeLabRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                )
            }
        }
    )

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeTask by viewModel.activeTask.collectAsStateWithLifecycle()
    val summary by viewModel.calculatedSummary.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var showProfileDialog by remember { mutableStateOf(false) }
    var showRenameActiveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_DASHBOARD,
        ) {
            composable(ROUTE_DASHBOARD) {
                DashboardScreen(
                    tasksState = tasksState,
                    profile = profile,
                    fallbackDisplayName = displayName,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenProfile = { showProfileDialog = true },
                    onSignOut = {
                        viewModel.forceSaveNow()
                        signOutUser(credentialManager, scope)
                    },
                    onCreateNewTask = {
                        viewModel.createNewTask {
                            navController.navigate(ROUTE_WORKFLOW)
                        }
                    },
                    onOpenTask = { task ->
                        viewModel.openTask(task)
                        navController.navigate(ROUTE_WORKFLOW)
                    },
                    onRenameTask = { taskId, newName ->
                        viewModel.renameTask(taskId, newName)
                    },
                    onDeleteTask = { taskId ->
                        viewModel.deleteTask(taskId)
                    },
                )
            }

            composable(ROUTE_WORKFLOW) {
                val task = activeTask
                val calcSummary = summary ?: task?.let { RecipeCalculator.calculateTask(it) }

                BackHandler {
                    if (task != null && task.currentStep > 0) {
                        viewModel.updateActiveTaskStep(task.currentStep - 1)
                    } else {
                        viewModel.forceSaveNow()
                        navController.popBackStack()
                    }
                }

                if (task == null || calcSummary == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column {
                            TopAppBar(
                                navigationIcon = {
                                    IconButton(
                                        onClick = {
                                            viewModel.forceSaveNow()
                                            navController.popBackStack()
                                        },
                                        modifier = Modifier.testTag("workflow_back_to_dashboard")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back to Dashboard",
                                        )
                                    }
                                },
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = task.taskName,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        IconButton(
                                            onClick = { showRenameActiveDialog = true },
                                            modifier = Modifier.testTag("workflow_edit_task_name")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit task name",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                            )
                            WorkflowStepperBar(
                                currentStep = task.currentStep,
                                onStepSelected = { step ->
                                    if (step == 0 || task.fiberId.isNotBlank()) {
                                        viewModel.updateActiveTaskStep(step)
                                    } else {
                                        viewModel.showMessage("Please select a fiber on Page 01 first.")
                                    }
                                },
                                saveStatus = saveStatus,
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxSize()
                        ) {
                            when (task.currentStep) {
                                0 -> Page01FiberSelectionScreen(
                                    selectedFiberId = task.fiberId,
                                    onSelectFiber = { fiber -> viewModel.selectFiber(fiber) },
                                    onProceedNext = { viewModel.updateActiveTaskStep(1) },
                                )
                                1 -> Page02ShadeSelectionScreen(
                                    task = task,
                                    onSelectSolid = { name, hex -> viewModel.selectSolidShade(name, hex) },
                                    onSelectCombinedPreset = { name, colors, hex ->
                                        viewModel.selectCombinedShadePreset(name, colors, hex)
                                    },
                                    onToggleCombinedColor = { color, hex ->
                                        viewModel.toggleCombinedColor(color, hex)
                                    },
                                    onSetCustomShade = { name, hex -> viewModel.setCustomShade(name, hex) },
                                    onBack = { viewModel.updateActiveTaskStep(0) },
                                    onProceedNext = { viewModel.updateActiveTaskStep(2) },
                                )
                                2 -> Page03DyeSelectionScreen(
                                    task = task,
                                    onToggleDye = { compIdx, dye, price ->
                                        viewModel.toggleDyeSelection(
                                            componentIndex = compIdx,
                                            dyeName = dye.name,
                                            dyeClass = dye.dyeClass,
                                            supplier = dye.supplier,
                                            manualPricePerKg = price,
                                        )
                                    },
                                    onUpdateDyePrice = { compIdx, name, price ->
                                        viewModel.updateDyePrice(compIdx, name, price)
                                    },
                                    onBack = { viewModel.updateActiveTaskStep(1) },
                                    onProceedNext = { viewModel.updateActiveTaskStep(3) },
                                )
                                3 -> Page04RecipeCalculationScreen(
                                    task = task,
                                    summary = calcSummary,
                                    onUpdateTotalWeight = { viewModel.updateTotalFabricWeight(it) },
                                    onChangeWeightUnit = { viewModel.setWeightDisplayUnit(it) },
                                    onChangeVolumeUnit = { viewModel.setVolumeDisplayUnit(it) },
                                    onUpdateBlendPercent = { i, p -> viewModel.updateBlendPercentage(i, p) },
                                    onAddBlendComponent = { n, c -> viewModel.addBlendComponent(n, c) },
                                    onRemoveBlendComponent = { viewModel.removeBlendComponent(it) },
                                    onUpdateLiquorRatio = { i, r -> viewModel.updateComponentLiquorRatio(i, r) },
                                    onUpdateStockMode = { i, m -> viewModel.updateComponentStockMode(i, m) },
                                    onUpdateWaterAdjustment = { i, a -> viewModel.updateComponentWaterAdjustment(i, a) },
                                    onAddDyeRow = { viewModel.addDyeRow(it) },
                                    onRemoveDyeRow = { i, id -> viewModel.removeDyeRow(i, id) },
                                    onUpdateDyeRow = { i, r -> viewModel.updateDyeRow(i, r) },
                                    onAddAuxiliaryRow = { viewModel.addAuxiliaryRow(it) },
                                    onRemoveAuxiliaryRow = { i, id -> viewModel.removeAuxiliaryRow(i, id) },
                                    onUpdateAuxiliaryRow = { i, r -> viewModel.updateAuxiliaryRow(i, r) },
                                    onResetComponent = { viewModel.resetComponentDefaults(it) },
                                    onBack = { viewModel.updateActiveTaskStep(2) },
                                    onProceedNext = { viewModel.updateActiveTaskStep(4) },
                                )
                                4 -> Page05AfterTreatmentScreen(
                                    task = task,
                                    summary = calcSummary,
                                    onToggleProcess = { i, t, e -> viewModel.toggleAfterTreatmentProcess(i, t, e) },
                                    onUpdateLiquorRatio = { i, t, r -> viewModel.updateAfterTreatmentLiquorRatio(i, t, r) },
                                    onUpdateWaterAdjustment = { i, t, a -> viewModel.updateAfterTreatmentWaterAdjustment(i, t, a) },
                                    onAddChemical = { i, t -> viewModel.addAfterTreatmentChemical(i, t) },
                                    onRemoveChemical = { i, t, id -> viewModel.removeAfterTreatmentChemical(i, t, id) },
                                    onUpdateChemical = { i, t, row -> viewModel.updateAfterTreatmentChemical(i, t, row) },
                                    onBack = { viewModel.updateActiveTaskStep(3) },
                                    onProceedNext = { viewModel.updateActiveTaskStep(5) },
                                )
                                else -> Page06ReportSummaryScreen(
                                    task = task,
                                    summary = calcSummary,
                                    profile = profile,
                                    onUpdateNotes = { viewModel.updateTaskNotes(it) },
                                    onNotify = { viewModel.showMessage(it) },
                                    onBack = { viewModel.updateActiveTaskStep(4) },
                                    onDoneToDashboard = {
                                        viewModel.forceSaveNow()
                                        navController.popBackStack()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global SnackbarHost for dashboard notifications
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }

    if (showProfileDialog) {
        AcademicProfileDialog(
            currentProfile = profile,
            defaultName = displayName,
            defaultEmail = email,
            onDismiss = { showProfileDialog = false },
            onSave = { fullName, inst, dept, sid, batch, roll ->
                viewModel.saveAcademicProfile(fullName, inst, dept, sid, batch, roll)
            }
        )
    }

    if (showRenameActiveDialog && activeTask != null) {
        var editedName by remember(activeTask!!.taskName) { mutableStateOf(activeTask!!.taskName) }
        AlertDialog(
            onDismissRequest = { showRenameActiveDialog = false },
            title = { Text("Edit Task Name") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Task Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateActiveTaskName(editedName)
                        showRenameActiveDialog = false
                    },
                    enabled = editedName.trim().isNotEmpty(),
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameActiveDialog = false }) { Text("Cancel") }
            }
        )
    }
}
