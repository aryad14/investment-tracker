package dev.arya.investmenttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import dev.arya.investmenttracker.di.AppContainer
import dev.arya.investmenttracker.ui.components.AddEditAssetSheet
import dev.arya.investmenttracker.ui.screens.assets.AssetsScreen
import dev.arya.investmenttracker.ui.screens.assets.AssetsViewModel
import dev.arya.investmenttracker.ui.screens.dashboard.DashboardScreen
import dev.arya.investmenttracker.ui.screens.dashboard.DashboardViewModel
import dev.arya.investmenttracker.ui.screens.detail.AssetDetailScreen
import dev.arya.investmenttracker.ui.screens.detail.AssetDetailViewModel
import dev.arya.investmenttracker.ui.screens.reports.ReportsScreen
import dev.arya.investmenttracker.ui.screens.reports.ReportsViewModel
import dev.arya.investmenttracker.ui.theme.AppIcons
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion
import dev.arya.investmenttracker.ui.theme.InvestmentTrackerTheme
import kotlinx.coroutines.launch

private enum class TopTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", AppIcons.Dashboard),
    ASSETS("Assets", AppIcons.Assets),
    REPORTS("Reports", AppIcons.Reports)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as InvestmentTrackerApp).container

        val dashboardViewModel = ViewModelProvider(
            this,
            DashboardViewModel.Factory(container.assetRepository, container.analyticsService)
        )[DashboardViewModel::class.java]

        val assetsViewModel = ViewModelProvider(
            this,
            AssetsViewModel.Factory(container.assetRepository, container.analyticsService)
        )[AssetsViewModel::class.java]

        val reportsViewModel = ViewModelProvider(
            this,
            ReportsViewModel.Factory(container.assetRepository, container.reportService)
        )[ReportsViewModel::class.java]

        setContent {
            InvestmentTrackerTheme {
                InvestmentTrackerRoot(
                    container = container,
                    dashboardViewModel = dashboardViewModel,
                    assetsViewModel = assetsViewModel,
                    reportsViewModel = reportsViewModel
                )
            }
        }
    }
}

@Composable
private fun InvestmentTrackerRoot(
    container: AppContainer,
    dashboardViewModel: DashboardViewModel,
    assetsViewModel: AssetsViewModel,
    reportsViewModel: ReportsViewModel
) {
    var selectedTab by remember { mutableStateOf(TopTab.DASHBOARD) }
    var selectedAssetId by remember { mutableStateOf<String?>(null) }
    var showAddAssetSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (showAddAssetSheet) {
        AddEditAssetSheet(
            onDismiss = { showAddAssetSheet = false },
            onSave = { asset, initialCurrentValue ->
                coroutineScope.launch {
                    container.assetRepository.addOrUpdateAsset(asset, initialCurrentValue)
                }
                showAddAssetSheet = false
            }
        )
    }

    AnimatedContent(
        targetState = selectedAssetId,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(ExpressiveMotion.offsetSpring()) { it / 3 } +
                    fadeIn(ExpressiveMotion.effectsTween()) +
                    scaleIn(initialScale = 0.96f, animationSpec = ExpressiveMotion.spatialSpring()))
                    .togetherWith(fadeOut(ExpressiveMotion.effectsTween(200)))
            } else {
                fadeIn(ExpressiveMotion.effectsTween())
                    .togetherWith(
                        slideOutHorizontally(ExpressiveMotion.offsetSpring()) { it / 3 } +
                            fadeOut(ExpressiveMotion.effectsTween(200))
                    )
            }
        },
        label = "detailTransition"
    ) { activeAssetId ->
        if (activeAssetId != null) {
            BackHandler { selectedAssetId = null }
            val detailViewModel = remember(activeAssetId) {
                AssetDetailViewModel.Factory(
                    assetId = activeAssetId,
                    repository = container.assetRepository,
                    analyticsService = container.analyticsService,
                    projectionService = container.projectionService
                ).create(AssetDetailViewModel::class.java, CreationExtras.Empty)
            }
            AssetDetailScreen(
                viewModel = detailViewModel,
                onBack = { selectedAssetId = null }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        TopTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (selectedTab == TopTab.DASHBOARD || selectedTab == TopTab.ASSETS) {
                        ExtendedFloatingActionButton(
                            onClick = { showAddAssetSheet = true },
                            shape = CircleShape,
                            icon = { Icon(imageVector = AppIcons.Add, contentDescription = null) },
                            text = { Text("Add Asset") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (slideInHorizontally(ExpressiveMotion.offsetSpring()) { direction * it / 6 } +
                                fadeIn(ExpressiveMotion.effectsTween()) +
                                scaleIn(initialScale = 0.98f, animationSpec = ExpressiveMotion.gentleSpring()))
                                .togetherWith(
                                    slideOutHorizontally(ExpressiveMotion.offsetSpring()) { -direction * it / 8 } +
                                        fadeOut(ExpressiveMotion.effectsTween(180))
                                )
                        },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            TopTab.DASHBOARD -> DashboardScreen(
                                viewModel = dashboardViewModel,
                                onAssetClick = { selectedAssetId = it }
                            )
                            TopTab.ASSETS -> AssetsScreen(
                                viewModel = assetsViewModel,
                                onAssetClick = { selectedAssetId = it }
                            )
                            TopTab.REPORTS -> ReportsScreen(
                                viewModel = reportsViewModel,
                                onAssetClick = { selectedAssetId = it }
                            )
                        }
                    }
                }
            }
        }
    }
}
