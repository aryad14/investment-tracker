package dev.arya.investmenttracker.di

import android.content.Context
import dev.arya.investmenttracker.data.local.InvestmentDatabaseHelper
import dev.arya.investmenttracker.data.repository.AssetRepository
import dev.arya.investmenttracker.data.repository.AssetRepositoryImpl
import dev.arya.investmenttracker.data.repository.SqlitePortfolioLocalStore
import dev.arya.investmenttracker.data.security.AndroidKeystoreCryptoService
import dev.arya.investmenttracker.data.security.CryptoService
import dev.arya.investmenttracker.domain.service.AnalyticsService
import dev.arya.investmenttracker.domain.service.ProjectionService
import dev.arya.investmenttracker.domain.service.ReportService

class AppContainer(context: Context) {

    val cryptoService: CryptoService by lazy {
        AndroidKeystoreCryptoService()
    }

    private val databaseHelper: InvestmentDatabaseHelper by lazy {
        InvestmentDatabaseHelper(context.applicationContext, cryptoService)
    }

    val assetRepository: AssetRepository by lazy {
        AssetRepositoryImpl(SqlitePortfolioLocalStore(databaseHelper))
    }

    val analyticsService: AnalyticsService by lazy {
        AnalyticsService()
    }

    val projectionService: ProjectionService by lazy {
        ProjectionService()
    }

    val reportService: ReportService by lazy {
        ReportService()
    }
}
