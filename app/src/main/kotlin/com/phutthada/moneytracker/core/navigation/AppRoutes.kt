package com.phutthada.moneytracker.core.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object DashboardRoute : AppRoute

    @Serializable
    data object TransactionsRoute : AppRoute

    @Serializable
    data object BudgetRoute : AppRoute

    @Serializable
    data object SystemRoute : AppRoute

    @Serializable
    data object DataManagementRoute : AppRoute

    @Serializable
    data object PinSettingsRoute : AppRoute
}
