package dev.arya.investmenttracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.AndroidEntryPoint
import dev.arya.investmenttracker.core.designsystem.ExpressiveMotion
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.LocalReducedMotion
import dev.arya.investmenttracker.core.designsystem.PersonalWealthTheme
import dev.arya.investmenttracker.core.security.BiometricAuthManager
import dev.arya.investmenttracker.feature.daily_pnl.DailyPnlScreen
import dev.arya.investmenttracker.feature.dashboard.DashboardScreen
import dev.arya.investmenttracker.feature.goals.GoalsScreen
import dev.arya.investmenttracker.feature.insights.InsightsScreen
import dev.arya.investmenttracker.feature.investment.AddEditInvestmentScreen
import dev.arya.investmenttracker.feature.investment.InvestmentDetailScreen
import dev.arya.investmenttracker.feature.onboarding.OnboardingScreen
import dev.arya.investmenttracker.feature.portfolio.CategoriesScreen
import dev.arya.investmenttracker.feature.portfolio.PortfolioScreen
import dev.arya.investmenttracker.feature.reports.ReportsScreen
import dev.arya.investmenttracker.feature.settings.SettingsScreen
import dev.arya.investmenttracker.feature.transactions.TransactionLedgerScreen
import dev.arya.investmenttracker.navigation.AppRoute
import javax.inject.Inject

private enum class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD(AppRoute.Dashboard.route, "Dashboard", Icons.Rounded.SpaceDashboard),
    PORTFOLIO(AppRoute.Portfolio.route, "Portfolio", Icons.Rounded.AccountBalanceWallet),
    DAILY_PNL(AppRoute.DailyPnl.route, "Daily P&L", Icons.Rounded.CalendarMonth),
    INSIGHTS(AppRoute.Insights.route, "Insights", Icons.Rounded.Insights),
    SETTINGS(AppRoute.Settings.route, "Settings", Icons.Rounded.Settings)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val shellState by mainViewModel.uiState.collectAsStateWithLifecycle()

            PersonalWealthTheme(
                themePreference = shellState.preferences.themePreference,
                dynamicColor = shellState.preferences.dynamicColor,
                reducedMotionPreference = shellState.preferences.reducedMotion,
                hapticsEnabled = shellState.preferences.hapticsEnabled
            ) {
                when {
                    !shellState.isReady -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    !shellState.isBiometricUnlocked -> {
                        BiometricLockGate(
                            onUnlockRequest = { onError ->
                                biometricAuthManager.authenticate(
                                    activity = this,
                                    onSuccess = { mainViewModel.markUnlocked() },
                                    onError = onError
                                )
                            }
                        )
                    }

                    !shellState.preferences.onboardingCompleted -> {
                        OnboardingScreen()
                    }

                    else -> {
                        PersonalWealthNavShell()
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricLockGate(
    onUnlockRequest: (onError: (String) -> Unit) -> Unit
) {
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onUnlockRequest { errorMsg = it }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(16.dp))
            Text("Personal Wealth Locked", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Authenticate with your device biometric or PIN to access your local financial portfolio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            errorMsg?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { errorMsg = null; onUnlockRequest { errorMsg = it } },
                shape = CircleShape
            ) {
                Text("Unlock")
            }
        }
    }
}

@Composable
private fun PersonalWealthNavShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val haptics = LocalAppHaptics.current
    val reducedMotion = LocalReducedMotion.current

    var triggerDailyRecordSheet by remember { mutableStateOf(false) }

    val topLevelRoutes = remember { TopDestination.entries.map { it.route }.toSet() }
    val currentRoute = currentDestination?.route
    val isTopLevel = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        haptics.tick()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (isTopLevel && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevel) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            fadeIn(ExpressiveMotion.metricTween(reducedMotion))
                                .togetherWith(fadeOut(ExpressiveMotion.metricTween(reducedMotion, 120)))
                        },
                        label = "contextualFab"
                    ) { route ->
                        when (route) {
                            AppRoute.Dashboard.route, AppRoute.Portfolio.route -> {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        haptics.tick()
                                        navController.navigate(AppRoute.AddEditInvestment.create())
                                    },
                                    shape = CircleShape,
                                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    text = { Text("Add Investment") }
                                )
                            }
                            AppRoute.DailyPnl.route -> {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        haptics.tick()
                                        triggerDailyRecordSheet = true
                                    },
                                    shape = CircleShape,
                                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                                    text = { Text("Record P&L") }
                                )
                            }
                            AppRoute.Insights.route -> {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        haptics.tick()
                                        navController.navigate(AppRoute.Reports.route)
                                    },
                                    shape = CircleShape,
                                    icon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                                    text = { Text("Reports") }
                                )
                            }
                            else -> Unit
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
                if (isTopLevel && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Spacer(Modifier.height(12.dp))
                        TopDestination.entries.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Dashboard.route,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        slideInHorizontally(ExpressiveMotion.offsetSpring(reducedMotion)) { it / 8 } +
                            fadeIn(ExpressiveMotion.metricTween(reducedMotion))
                    },
                    exitTransition = {
                        fadeOut(ExpressiveMotion.metricTween(reducedMotion, 160))
                    },
                    popEnterTransition = {
                        fadeIn(ExpressiveMotion.metricTween(reducedMotion))
                    },
                    popExitTransition = {
                        slideOutHorizontally(ExpressiveMotion.offsetSpring(reducedMotion)) { it / 8 } +
                            fadeOut(ExpressiveMotion.metricTween(reducedMotion, 160))
                    }
                ) {
                    composable(AppRoute.Dashboard.route) {
                        DashboardScreen(
                            onAddInvestment = { navController.navigate(AppRoute.AddEditInvestment.create()) },
                            onRecordDailyPnl = {
                                triggerDailyRecordSheet = true
                                navigateTopLevel(AppRoute.DailyPnl.route)
                            },
                            onAddTransaction = { navController.navigate(AppRoute.Transactions.create()) },
                            onViewReports = { navController.navigate(AppRoute.Reports.route) },
                            onOpenInvestment = { id -> navController.navigate(AppRoute.InvestmentDetail.create(id)) },
                            onOpenGoals = { navController.navigate(AppRoute.Goals.route) }
                        )
                    }

                    composable(AppRoute.Portfolio.route) {
                        PortfolioScreen(
                            onOpenInvestment = { id -> navController.navigate(AppRoute.InvestmentDetail.create(id)) },
                            onAddInvestment = { navController.navigate(AppRoute.AddEditInvestment.create()) },
                            onManageCategories = { navController.navigate(AppRoute.Categories.route) }
                        )
                    }

                    composable(AppRoute.DailyPnl.route) {
                        DailyPnlScreen(
                            showRecordDialogTrigger = triggerDailyRecordSheet,
                            onConsumeRecordTrigger = { triggerDailyRecordSheet = false }
                        )
                    }

                    composable(AppRoute.Insights.route) {
                        InsightsScreen(
                            onOpenGoals = { navController.navigate(AppRoute.Goals.route) },
                            onOpenReports = { navController.navigate(AppRoute.Reports.route) },
                            onOpenInvestment = { id -> navController.navigate(AppRoute.InvestmentDetail.create(id)) }
                        )
                    }

                    composable(AppRoute.Settings.route) {
                        SettingsScreen(
                            onOpenReports = { navController.navigate(AppRoute.Reports.route) },
                            onOpenCategories = { navController.navigate(AppRoute.Categories.route) }
                        )
                    }

                    composable(
                        route = AppRoute.InvestmentDetail.route,
                        arguments = listOf(navArgument("investmentId") { type = NavType.StringType })
                    ) {
                        InvestmentDetailScreen(
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> navController.navigate(AppRoute.AddEditInvestment.create(id)) },
                            onOpenLedger = { id -> navController.navigate(AppRoute.Transactions.create(id)) }
                        )
                    }

                    composable(
                        route = AppRoute.AddEditInvestment.route,
                        arguments = listOf(
                            navArgument("investmentId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) {
                        AddEditInvestmentScreen(onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = AppRoute.Transactions.route,
                        arguments = listOf(
                            navArgument("investmentId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) {
                        TransactionLedgerScreen(onBack = { navController.popBackStack() })
                    }

                    composable(AppRoute.Goals.route) {
                        GoalsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(AppRoute.Reports.route) {
                        ReportsScreen(onBack = { navController.popBackStack() })
                    }

                    composable(AppRoute.Categories.route) {
                        CategoriesScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
