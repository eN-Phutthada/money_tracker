package com.phutthada.moneytracker.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.phutthada.moneytracker.domain.model.Transaction
import com.phutthada.moneytracker.feature.budget.BudgetScreen
import com.phutthada.moneytracker.feature.dashboard.DashboardScreen
import com.phutthada.moneytracker.feature.datamanagement.DataManagementScreen
import com.phutthada.moneytracker.feature.quickadd.QuickAddSheet
import com.phutthada.moneytracker.feature.scheduled.ScheduledPaymentsSheet
import com.phutthada.moneytracker.feature.security.PinSettingsScreen
import com.phutthada.moneytracker.feature.slipscanner.SlipScannerSheet
import com.phutthada.moneytracker.feature.system.SystemScreen
import com.phutthada.moneytracker.feature.transactions.TransactionsScreen

@Composable
fun MoneyTrackerNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var showQuickAdd by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showSlipScanner by remember { mutableStateOf(false) }
    var showScheduledPayments by remember { mutableStateOf(false) }

    fun openQuickAdd(tx: Transaction?) {
        editingTransaction = tx
        showQuickAdd = true
    }

    NavHost(
        navController = navController,
        startDestination = AppRoute.DashboardRoute,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) },
        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
        popExitTransition = { fadeOut(animationSpec = tween(180)) },
    ) {
        composable<AppRoute.DashboardRoute> {
            DashboardScreen(
                contentPadding = contentPadding,
                onOpenQuickAdd = ::openQuickAdd,
                onOpenSlipScanner = { showSlipScanner = true },
                onOpenScheduledPayments = { showScheduledPayments = true },
                onNavigateToTransactions = {
                    navController.navigate(AppRoute.TransactionsRoute) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
        composable<AppRoute.TransactionsRoute> {
            TransactionsScreen(
                contentPadding = contentPadding,
                onEditTransaction = ::openQuickAdd,
            )
        }
        composable<AppRoute.BudgetRoute> {
            BudgetScreen(contentPadding = contentPadding)
        }
        composable<AppRoute.SystemRoute> {
            SystemScreen(
                contentPadding = contentPadding,
                onOpenDataManagement = { navController.navigate(AppRoute.DataManagementRoute) },
                onOpenPinSettings = { navController.navigate(AppRoute.PinSettingsRoute) },
            )
        }
        composable<AppRoute.DataManagementRoute> {
            DataManagementScreen(
                contentPadding = contentPadding,
                onBack = { navController.popBackStack() },
            )
        }
        composable<AppRoute.PinSettingsRoute> {
            PinSettingsScreen(
                contentPadding = contentPadding,
                onBack = { navController.popBackStack() },
            )
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            editingTransaction = editingTransaction,
            onDismiss = {
                showQuickAdd = false
                editingTransaction = null
            },
        )
    }

    if (showSlipScanner) {
        SlipScannerSheet(
            onDismiss = { showSlipScanner = false },
        )
    }

    if (showScheduledPayments) {
        ScheduledPaymentsSheet(
            onDismiss = { showScheduledPayments = false },
        )
    }
}
