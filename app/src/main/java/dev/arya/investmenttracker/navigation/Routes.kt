package dev.arya.investmenttracker.navigation

sealed class AppRoute(val route: String) {
    data object Onboarding : AppRoute("onboarding")
    data object Dashboard : AppRoute("dashboard")
    data object Portfolio : AppRoute("portfolio")
    data object DailyPnl : AppRoute("daily_pnl")
    data object Insights : AppRoute("insights")
    data object Settings : AppRoute("settings")

    data object InvestmentDetail : AppRoute("investment_detail/{investmentId}") {
        fun create(investmentId: String) = "investment_detail/$investmentId"
    }

    data object AddEditInvestment : AppRoute("add_edit_investment?investmentId={investmentId}") {
        fun create(investmentId: String? = null): String =
            if (investmentId == null) "add_edit_investment" else "add_edit_investment?investmentId=$investmentId"
    }

    data object Transactions : AppRoute("transactions?investmentId={investmentId}") {
        fun create(investmentId: String? = null): String =
            if (investmentId == null) "transactions" else "transactions?investmentId=$investmentId"
    }

    data object Goals : AppRoute("goals")
    data object Reports : AppRoute("reports")
    data object Categories : AppRoute("categories")
}
