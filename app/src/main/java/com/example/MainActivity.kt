package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VardiyaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            VardiyaTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.snackbarMessage) {
                    val msg = state.snackbarMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearSnackbar()
                    }
                }

                when (state.screen) {
                    is AppScreen.Import -> {
                        Scaffold(
                            containerColor = ObsidianBg,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                        ) { innerPadding ->
                            ImportScreen(
                                state = state,
                                onFilePicked = viewModel::importFromUri,
                                onClearFile = viewModel::clearFile,
                                onSelectMyName = viewModel::selectMyName,
                                onSelectEmployerName = viewModel::selectEmployerName,
                                onToggleCustomDate = viewModel::setUseCustomDateRange,
                                onStartDateSelected = viewModel::setStartDate,
                                onEndDateSelected = viewModel::setEndDate,
                                onApiKeyChanged = viewModel::setApiKey,
                                onRememberKeyChanged = viewModel::setRememberApiKey,
                                onDeleteApiKey = viewModel::deleteSavedApiKey,
                                onModelChanged = viewModel::setModelName,
                                onThinkingLevelChanged = viewModel::setThinkingLevel,
                                onStartAnalysis = viewModel::startAnalysis,
                                onOpenSavedReport = viewModel::openReport,
                                onDeleteSavedReport = viewModel::deleteSavedReport,
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                    }

                    is AppScreen.Analyzing -> {
                        BackHandler {
                            if (state.isAnalyzing) viewModel.cancelAnalysis()
                            else viewModel.goBackToImport()
                        }
                        Scaffold(
                            containerColor = ObsidianBg,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                        ) { innerPadding ->
                            AnalyzingScreen(
                                state = state,
                                onCancel = viewModel::cancelAnalysis,
                                onRetry = viewModel::startAnalysis,
                                onBack = viewModel::goBackToImport,
                                modifier = Modifier.padding(innerPadding),
                            )
                        }
                    }

                    is AppScreen.Report -> {
                        BackHandler {
                            viewModel.goBackToImport()
                        }
                        val report = state.activeReport
                        if (report != null) {
                            ReportShell(
                                report = report,
                                activeTab = state.activeTab,
                                snackbarHostState = snackbarHostState,
                                onSelectTab = viewModel::selectTab,
                                onBackToImport = viewModel::goBackToImport,
                                onOverrideStatus = viewModel::overrideShiftByItem,
                                onUpdateShiftDetails = viewModel::updateShiftDetails,
                                onShowMessage = viewModel::showMessage,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                } ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        if (uri != null) {
            viewModel.importFromUri(uri)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportShell(
    report: AnalysisReport,
    activeTab: ReportTab,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (ReportTab) -> Unit,
    onBackToImport: () -> Unit,
    onOverrideStatus: (ShiftItem, ShiftStatus) -> Unit,
    onUpdateShiftDetails: (ShiftItem, ShiftStatus, String, String, String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val tabItems = remember {
        listOf(
            Triple(ReportTab.STORY, Icons.Default.AutoAwesome, "Hikâye"),
            Triple(ReportTab.CALENDAR, Icons.Default.CalendarMonth, "Takvim"),
            Triple(ReportTab.CHARTS, Icons.Default.BarChart, "Grafikler"),
            Triple(ReportTab.LOG, Icons.AutoMirrored.Filled.ListAlt, "Kayıtlar"),
            Triple(ReportTab.BONUS, Icons.Default.FactCheck, "Liste"),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = report.employerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackToImport,
                            modifier = Modifier.testTag("back_to_import_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Yeni Analiz / Geri",
                                tint = TextPrimary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = ObsidianSurface.copy(alpha = 0.92f),
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabItems.forEach { (tab, icon, label) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("tab_${tab.name}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = AuroraEmerald,
                                    indicatorColor = AuroraEmerald,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        tabItems.forEach { (tab, icon, label) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = AuroraEmerald,
                                    indicatorColor = AuroraEmerald,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        ReportTab.STORY -> WrappedStoryScreen(
                            report = report,
                            onShowMessage = onShowMessage,
                        )
                        ReportTab.CALENDAR -> CalendarHeatmapScreen(
                            report = report,
                            onOverrideStatus = onOverrideStatus,
                            onUpdateShiftDetails = onUpdateShiftDetails,
                        )
                        ReportTab.CHARTS -> ChartsScreen(report = report)
                        ReportTab.LOG -> ShiftLogScreen(
                            report = report,
                            onUpdateShiftDetails = onUpdateShiftDetails,
                            onOpenBonusList = { onSelectTab(ReportTab.BONUS) },
                            onShowMessage = onShowMessage,
                        )
                        ReportTab.BONUS -> BonusExportScreen(
                            report = report,
                            onUpdateShiftDetails = onUpdateShiftDetails,
                            onShowMessage = onShowMessage,
                        )
                    }
                }
            }
        }
    }
}
