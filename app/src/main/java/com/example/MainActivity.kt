package com.example

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.LanguageMode
import com.example.data.model.pick
import com.example.data.repository.ProductionRepository
import com.example.data.rollover.MidnightRolloverScheduler
import com.example.ui.components.PalmMetricTopBar
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.ProduceScreen
import com.example.ui.theme.PalmMetricTheme
import com.example.ui.viewmodel.PalmMetricViewModel
import com.example.ui.viewmodel.PalmUiEvent

const val ROUTE_PRODUCE = "produce"
const val ROUTE_INSIGHTS = "insights"
const val ROUTE_HISTORY = "history"

private data class NavDestinationItem(
    val route: String,
    val labelEn: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PalmDestinations = listOf(
    NavDestinationItem(
        route = ROUTE_PRODUCE,
        labelEn = "Produce",
        labelAr = "الإنتاج",
        selectedIcon = Icons.Filled.LocalCafe,
        unselectedIcon = Icons.Outlined.LocalCafe,
        testTag = "nav_produce"
    ),
    NavDestinationItem(
        route = ROUTE_INSIGHTS,
        labelEn = "Insights",
        labelAr = "التقارير",
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_insights"
    ),
    NavDestinationItem(
        route = ROUTE_HISTORY,
        labelEn = "History",
        labelAr = "السجل",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MidnightRolloverScheduler.scheduleNextMidnight(applicationContext)

        val db = AppDatabase.getInstance(applicationContext)
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val repository = ProductionRepository(db.palmMetricDao(), prefsRepo)

        setContent {
            val viewModel: PalmMetricViewModel = viewModel(
                factory = PalmMetricViewModel.Factory(repository)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val layoutDir = if (uiState.preferences.languageMode == LanguageMode.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                PalmMetricTheme(themeMode = uiState.preferences.themeMode) {
                    PalmMetricApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun PalmMetricApp(viewModel: PalmMetricViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lang = uiState.preferences.languageMode

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkMidnightRollover()
                MidnightRolloverScheduler.scheduleNextMidnight(context.applicationContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PalmUiEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = if (event.undoType != null) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.undoType != null) {
                        viewModel.performUndo(event.undoType)
                    }
                }

                is PalmUiEvent.OpenWhatsApp -> {
                    launchWhatsAppOrShare(context, event.reportText)
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        PalmDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = uiState.history.size,
                                        activeSkuCount = uiState.activeSkuCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = lang.pick(dest.labelEn, dest.labelAr),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.15f))
                        PalmDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        historyCount = uiState.history.size,
                                        activeSkuCount = uiState.activeSkuCount
                                    )
                                },
                                label = {
                                    Text(text = lang.pick(dest.labelEn, dest.labelAr))
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    PalmMetricTopBar(
                        languageMode = lang,
                        themeMode = uiState.preferences.themeMode,
                        onSelectLanguage = viewModel::setLanguageMode,
                        onToggleTheme = viewModel::toggleThemeMode
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_PRODUCE
                        ) {
                            composable(ROUTE_PRODUCE) {
                                ProduceScreen(
                                    state = uiState,
                                    onSelectDate = viewModel::selectDate,
                                    onUpdateStaffName = viewModel::updateStaffName,
                                    onSelectShift = viewModel::selectShift,
                                    onSelectCategory = viewModel::selectCategory,
                                    onAdjustQty = viewModel::adjustBeverageQty,
                                    onSetExactQty = viewModel::setBeverageQty,
                                    onAddBeverage = viewModel::addBeverage,
                                    onDeleteBeverage = viewModel::deleteBeverage,
                                    onUpdateNotes = viewModel::updateShiftNotes,
                                    onLoadLastShift = viewModel::loadLastShiftIntoCounter,
                                    onSaveShift = viewModel::saveCurrentShift,
                                    onSendWhatsApp = viewModel::sendCurrentToWhatsApp,
                                    onResetAll = viewModel::resetProduction
                                )
                            }

                            composable(ROUTE_INSIGHTS) {
                                val reportText = remember(
                                    uiState.selectedDate,
                                    uiState.preferences,
                                    uiState.beverages
                                ) {
                                    viewModel.buildCurrentReportText()
                                }
                                InsightsScreen(
                                    state = uiState,
                                    reportText = reportText,
                                    onSaveShift = viewModel::saveCurrentShift,
                                    onSendWhatsApp = viewModel::sendCurrentToWhatsApp,
                                    onShareGeneric = { text -> sharePlainText(context, text, "Palm Metric Production Report") },
                                    onCopiedReport = viewModel::performCopyFeedback
                                )
                            }

                            composable(ROUTE_HISTORY) {
                                HistoryScreen(
                                    state = uiState,
                                    onSearchQueryChange = viewModel::setHistorySearchQuery,
                                    onShiftFilterChange = viewModel::setHistoryShiftFilter,
                                    onDuplicateLog = { log ->
                                        viewModel.duplicateLogToCounter(log)
                                        navigateTo(ROUTE_PRODUCE)
                                    },
                                    onSendLogWhatsApp = viewModel::sendHistoryLogToWhatsApp,
                                    onDeleteLog = viewModel::deleteHistoryLog,
                                    onClearAllHistory = viewModel::clearAllHistory,
                                    onExportCsv = {
                                        val csv = viewModel.buildCsvExportText()
                                        sharePlainText(context, csv, "Palm Metric Production History (CSV)")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: NavDestinationItem,
    selected: Boolean,
    historyCount: Int,
    activeSkuCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    val badgeCount = when (dest.route) {
        ROUTE_PRODUCE -> activeSkuCount
        ROUTE_HISTORY -> historyCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = dest.labelEn)
        }
    } else {
        Icon(imageVector = icon, contentDescription = dest.labelEn)
    }
}

private fun launchWhatsAppOrShare(context: Context, message: String) {
    val waUri = Uri.parse("https://wa.me/?text=${Uri.encode(message)}")
    val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        sharePlainText(context, message, "Palm Metric Production Report")
    }
}

private fun sharePlainText(context: Context, text: String, subject: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}
