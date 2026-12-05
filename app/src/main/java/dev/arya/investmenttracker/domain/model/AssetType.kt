package dev.arya.investmenttracker.domain.model

enum class AssetType(
    val displayName: String,
    val shortCode: String,
    val defaultExpectedReturnPercent: Double,
    val supportsUnits: Boolean,
    val supportsSipAmount: Boolean,
    val supportsMaturityDate: Boolean
) {
    STOCK(
        displayName = "Stocks",
        shortCode = "EQ",
        defaultExpectedReturnPercent = 12.0,
        supportsUnits = true,
        supportsSipAmount = false,
        supportsMaturityDate = false
    ),
    MUTUAL_FUND(
        displayName = "Mutual Funds",
        shortCode = "MF",
        defaultExpectedReturnPercent = 12.0,
        supportsUnits = true,
        supportsSipAmount = false,
        supportsMaturityDate = false
    ),
    SIP(
        displayName = "SIP",
        shortCode = "SIP",
        defaultExpectedReturnPercent = 12.5,
        supportsUnits = true,
        supportsSipAmount = true,
        supportsMaturityDate = false
    ),
    FIXED_DEPOSIT(
        displayName = "Fixed Deposit",
        shortCode = "FD",
        defaultExpectedReturnPercent = 7.0,
        supportsUnits = false,
        supportsSipAmount = false,
        supportsMaturityDate = true
    ),
    ETF(
        displayName = "ETF",
        shortCode = "ETF",
        defaultExpectedReturnPercent = 11.0,
        supportsUnits = true,
        supportsSipAmount = false,
        supportsMaturityDate = false
    ),
    GOLD(
        displayName = "Gold",
        shortCode = "AU",
        defaultExpectedReturnPercent = 8.5,
        supportsUnits = true,
        supportsSipAmount = false,
        supportsMaturityDate = false
    ),
    BONDS(
        displayName = "Bonds",
        shortCode = "BOND",
        defaultExpectedReturnPercent = 7.5,
        supportsUnits = false,
        supportsSipAmount = false,
        supportsMaturityDate = true
    ),
    OTHER(
        displayName = "Other",
        shortCode = "OTH",
        defaultExpectedReturnPercent = 8.0,
        supportsUnits = false,
        supportsSipAmount = false,
        supportsMaturityDate = false
    )
}
