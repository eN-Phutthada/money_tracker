package com.phutthada.moneytracker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.phutthada.moneytracker.core.designsystem.components.DotMatrixBackground
import com.phutthada.moneytracker.core.designsystem.components.NothingBottomNavDock
import com.phutthada.moneytracker.core.designsystem.components.NothingNavItem
import com.phutthada.moneytracker.core.designsystem.theme.NothingTheme
import com.phutthada.moneytracker.core.navigation.AppRoute
import com.phutthada.moneytracker.core.navigation.MoneyTrackerNavHost
import com.phutthada.moneytracker.domain.model.AppLanguage
import com.phutthada.moneytracker.domain.model.AppThemeMode
import com.phutthada.moneytracker.domain.model.UserSettings
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.feature.security.PinLockOverlay
import com.phutthada.moneytracker.feature.security.SecurityViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by settingsRepository.observeSettings()
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            val securityViewModel: SecurityViewModel = hiltViewModel()
            val securityState by securityViewModel.securityState.collectAsStateWithLifecycle()

            LaunchedEffect(settings.language) {
                val desired = when (settings.language) {
                    AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                    AppLanguage.THAI -> LocaleListCompat.forLanguageTags("th")
                    AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
                }
                if (AppCompatDelegate.getApplicationLocales() != desired) {
                    AppCompatDelegate.setApplicationLocales(desired)
                }
            }

            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            NothingTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = backStackEntry?.destination

                val showBottomDock = currentDestination?.let { dest ->
                    dest.hasRoute<AppRoute.DashboardRoute>() ||
                        dest.hasRoute<AppRoute.TransactionsRoute>() ||
                        dest.hasRoute<AppRoute.BudgetRoute>() ||
                        dest.hasRoute<AppRoute.SystemRoute>()
                } ?: true

                fun navigateTopLevel(route: AppRoute) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    DotMatrixBackground {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = Color.Transparent,
                            bottomBar = {
                                if (showBottomDock) {
                                    NothingBottomNavDock(
                                        items = listOf(
                                            NothingNavItem(
                                                labelResId = R.string.nav_dashboard,
                                                icon = Icons.Rounded.AccountBalanceWallet,
                                                isSelected = currentDestination?.hasRoute<AppRoute.DashboardRoute>() == true,
                                                onClick = { navigateTopLevel(AppRoute.DashboardRoute) },
                                            ),
                                            NothingNavItem(
                                                labelResId = R.string.nav_transactions,
                                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                                isSelected = currentDestination?.hasRoute<AppRoute.TransactionsRoute>() == true,
                                                onClick = { navigateTopLevel(AppRoute.TransactionsRoute) },
                                            ),
                                            NothingNavItem(
                                                labelResId = R.string.nav_budget,
                                                icon = Icons.Rounded.PieChart,
                                                isSelected = currentDestination?.hasRoute<AppRoute.BudgetRoute>() == true,
                                                onClick = { navigateTopLevel(AppRoute.BudgetRoute) },
                                            ),
                                            NothingNavItem(
                                                labelResId = R.string.nav_system,
                                                icon = Icons.Rounded.Settings,
                                                isSelected = currentDestination?.hasRoute<AppRoute.SystemRoute>() == true,
                                                onClick = { navigateTopLevel(AppRoute.SystemRoute) },
                                            ),
                                        ),
                                    )
                                }
                            },
                        ) { innerPadding ->
                            MoneyTrackerNavHost(
                                navController = navController,
                                contentPadding = innerPadding,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    if (securityState.isLocked) {
                        PinLockOverlay(viewModel = securityViewModel)
                    }
                }
            }
        }
    }
}
