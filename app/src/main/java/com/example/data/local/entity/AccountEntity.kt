package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AccountType

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: AccountType,
    val institution: String = "",
    val balance: Double = 0.0,
    val openingBalance: Double = 0.0,
    val accountNumberLast4: String = "",
    val colorHex: String = "#4F46E5",
    val iconName: String = "account_balance",
    val isHidden: Boolean = false,
    val sortOrder: Int = 0,
    val creditLimit: Double = 0.0,
    val billingDate: String = "",
    val paymentDueDate: String = "",
    val minPayment: Double = 0.0,
    val notes: String = "",
    val includeInTotal: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class SavingsAccountKind {
    NONE,
    DPS,
    FDR,
    SANCHOYPOTRO
}

fun AccountEntity.noteFieldValue(key: String): String {
    if (notes.isBlank()) return ""
    val prefix = "$key:"
    return notes.split("|", "\n")
        .firstOrNull { it.trim().startsWith(prefix, ignoreCase = true) }
        ?.trim()
        ?.substringAfter(":")
        ?.trim()
        .orEmpty()
}

fun AccountEntity.accountSubtypeOrTier(): String {
    return noteFieldValue("Subtype").ifBlank { noteFieldValue("Tier") }
}

fun AccountEntity.savingsKind(): SavingsAccountKind {
    val subtype = noteFieldValue("Subtype")
    val tier = noteFieldValue("Tier")
    return when {
        subtype.contains("Sanchoypotro", ignoreCase = true) ||
            tier.contains("Sanchoypotro", ignoreCase = true) -> SavingsAccountKind.SANCHOYPOTRO
        subtype.contains("FDR", ignoreCase = true) ||
            subtype.contains("Fixed Deposit", ignoreCase = true) ||
            tier.equals("FDR", ignoreCase = true) ||
            tier.contains("FDR", ignoreCase = true) -> SavingsAccountKind.FDR
        subtype.contains("DPS", ignoreCase = true) ||
            tier.equals("DPS", ignoreCase = true) ||
            tier.contains("DPS", ignoreCase = true) -> SavingsAccountKind.DPS
        else -> SavingsAccountKind.NONE
    }
}

fun AccountEntity.isSavingsAccount(): Boolean = savingsKind() != SavingsAccountKind.NONE

fun AccountEntity.isSpendingEligible(): Boolean = !isHidden && !isSavingsAccount()

fun AccountEntity.savingsInstallmentAmount(): Double =
    noteFieldValue("Installment").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

fun AccountEntity.savingsMaturityValue(): Double =
    noteFieldValue("MaturityValue").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

fun AccountEntity.savingsMaturityDate(): String = noteFieldValue("MaturityDate")

fun AccountEntity.savingsProfitRate(): Double =
    noteFieldValue("ProfitRate").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

fun AccountEntity.savingsTenureMonths(): Int =
    noteFieldValue("TenureMonths").toIntOrNull()?.coerceAtLeast(0) ?: 0

