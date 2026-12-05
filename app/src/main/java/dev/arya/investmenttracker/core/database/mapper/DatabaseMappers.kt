package dev.arya.investmenttracker.core.database.mapper

import dev.arya.investmenttracker.core.database.entity.DailyInvestmentSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.DailyPortfolioSnapshotEntity
import dev.arya.investmenttracker.core.database.entity.FinancialGoalEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentCategoryEntity
import dev.arya.investmenttracker.core.database.entity.InvestmentEntity
import dev.arya.investmenttracker.core.database.entity.PortfolioEntity
import dev.arya.investmenttracker.core.database.entity.TransactionEntity
import dev.arya.investmenttracker.core.database.entity.UserNoteEntity
import dev.arya.investmenttracker.domain.model.CompoundingFrequency
import dev.arya.investmenttracker.domain.model.DailyInvestmentSnapshot
import dev.arya.investmenttracker.domain.model.DailyPortfolioSnapshot
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.Portfolio
import dev.arya.investmenttracker.domain.model.TrackingKind
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import dev.arya.investmenttracker.domain.model.UserNote
import java.time.LocalDate

fun PortfolioEntity.toDomain() = Portfolio(
    id = id,
    name = name,
    description = description,
    colorHex = colorHex,
    isArchived = isArchived,
    isDemoData = isDemoData,
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay),
    sortOrder = sortOrder
)

fun Portfolio.toEntity() = PortfolioEntity(
    id = id,
    name = name,
    description = description,
    colorHex = colorHex,
    isArchived = isArchived,
    isDemoData = isDemoData,
    createdAtEpochDay = createdAt.toEpochDay(),
    sortOrder = sortOrder
)

fun InvestmentCategoryEntity.toDomain() = InvestmentCategory(
    id = id,
    name = name,
    code = code,
    assetClassGroup = assetClassGroup,
    trackingKind = runCatching { TrackingKind.valueOf(trackingKind) }.getOrDefault(TrackingKind.VALUE_BASED),
    colorHex = colorHex,
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder
)

fun InvestmentCategory.toEntity() = InvestmentCategoryEntity(
    id = id,
    name = name,
    code = code,
    assetClassGroup = assetClassGroup,
    trackingKind = trackingKind.name,
    colorHex = colorHex,
    isSystemDefault = isSystemDefault,
    sortOrder = sortOrder
)

fun InvestmentEntity.toDomain() = Investment(
    id = id,
    portfolioId = portfolioId,
    categoryId = categoryId,
    name = name,
    symbol = symbol,
    investmentDate = LocalDate.ofEpochDay(investmentDateEpochDay),
    initialInvestedPaise = initialInvestedPaise,
    currentValuePaise = currentValuePaise,
    quantityMicros = quantityMicros,
    purchasePricePaise = purchasePricePaise,
    currentUnitPricePaise = currentUnitPricePaise,
    principalPaise = principalPaise,
    interestRateBps = interestRateBps,
    maturityDate = maturityDateEpochDay?.let { LocalDate.ofEpochDay(it) },
    compoundingFrequency = compoundingFrequency?.let { runCatching { CompoundingFrequency.valueOf(it) }.getOrNull() },
    tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    notes = notes,
    isArchived = isArchived,
    isDemoData = isDemoData,
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay),
    updatedAt = LocalDate.ofEpochDay(updatedAtEpochDay)
)

fun Investment.toEntity() = InvestmentEntity(
    id = id,
    portfolioId = portfolioId,
    categoryId = categoryId,
    name = name,
    symbol = symbol,
    investmentDateEpochDay = investmentDate.toEpochDay(),
    initialInvestedPaise = initialInvestedPaise,
    currentValuePaise = currentValuePaise,
    quantityMicros = quantityMicros,
    purchasePricePaise = purchasePricePaise,
    currentUnitPricePaise = currentUnitPricePaise,
    principalPaise = principalPaise,
    interestRateBps = interestRateBps,
    maturityDateEpochDay = maturityDate?.toEpochDay(),
    compoundingFrequency = compoundingFrequency?.name,
    tagsCsv = tags.joinToString(","),
    notes = notes,
    isArchived = isArchived,
    isDemoData = isDemoData,
    createdAtEpochDay = createdAt.toEpochDay(),
    updatedAtEpochDay = updatedAt.toEpochDay()
)

fun TransactionEntity.toDomain() = Transaction(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.CUSTOM),
    date = LocalDate.ofEpochDay(dateEpochDay),
    quantityMicros = quantityMicros,
    pricePaise = pricePaise,
    amountPaise = amountPaise,
    chargesPaise = chargesPaise,
    notes = notes,
    createdAtMillis = createdAtMillis
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    type = type.name,
    dateEpochDay = date.toEpochDay(),
    quantityMicros = quantityMicros,
    pricePaise = pricePaise,
    amountPaise = amountPaise,
    chargesPaise = chargesPaise,
    notes = notes,
    createdAtMillis = createdAtMillis
)

fun DailyPortfolioSnapshotEntity.toDomain() = DailyPortfolioSnapshot(
    id = id,
    portfolioId = portfolioId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    dailyPnlPaise = dailyPnlPaise,
    closingValuePaise = closingValuePaise,
    isIndependentEntry = isIndependentEntry,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun DailyPortfolioSnapshot.toEntity() = DailyPortfolioSnapshotEntity(
    id = id,
    portfolioId = portfolioId,
    dateEpochDay = date.toEpochDay(),
    dailyPnlPaise = dailyPnlPaise,
    closingValuePaise = closingValuePaise,
    isIndependentEntry = isIndependentEntry,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun DailyInvestmentSnapshotEntity.toDomain() = DailyInvestmentSnapshot(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    date = LocalDate.ofEpochDay(dateEpochDay),
    dailyPnlPaise = dailyPnlPaise,
    closingValuePaise = closingValuePaise,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun DailyInvestmentSnapshot.toEntity() = DailyInvestmentSnapshotEntity(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    dateEpochDay = date.toEpochDay(),
    dailyPnlPaise = dailyPnlPaise,
    closingValuePaise = closingValuePaise,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun FinancialGoalEntity.toDomain() = FinancialGoal(
    id = id,
    portfolioId = portfolioId,
    name = name,
    categoryLabel = categoryLabel,
    targetAmountPaise = targetAmountPaise,
    currentAmountPaise = currentAmountPaise,
    targetDate = LocalDate.ofEpochDay(targetDateEpochDay),
    expectedAnnualReturnBps = expectedAnnualReturnBps,
    notes = notes,
    isCompleted = isCompleted,
    createdAt = LocalDate.ofEpochDay(createdAtEpochDay)
)

fun FinancialGoal.toEntity() = FinancialGoalEntity(
    id = id,
    portfolioId = portfolioId,
    name = name,
    categoryLabel = categoryLabel,
    targetAmountPaise = targetAmountPaise,
    currentAmountPaise = currentAmountPaise,
    targetDateEpochDay = targetDate.toEpochDay(),
    expectedAnnualReturnBps = expectedAnnualReturnBps,
    notes = notes,
    isCompleted = isCompleted,
    createdAtEpochDay = createdAt.toEpochDay()
)

fun UserNoteEntity.toDomain() = UserNote(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    title = title,
    content = content,
    date = LocalDate.ofEpochDay(dateEpochDay),
    updatedAtMillis = updatedAtMillis
)

fun UserNote.toEntity() = UserNoteEntity(
    id = id,
    portfolioId = portfolioId,
    investmentId = investmentId,
    title = title,
    content = content,
    dateEpochDay = date.toEpochDay(),
    updatedAtMillis = updatedAtMillis
)
