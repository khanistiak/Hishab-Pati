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

fun AccountEntity.isSavingsDestination(): Boolean {
    if (isSavingsAccount()) return true
    val combined = "$name $institution ${accountSubtypeOrTier()}".lowercase(java.util.Locale.US)
    val keywords = listOf(
        "saving", "dps", "fdr", "fixed deposit", "sanchoy", "goal",
        "emergency fund", "সঞ্চয়", "ডিপিএস", "এফডিআর", "সঞ্চয়পত্র"
    )
    return keywords.any { combined.contains(it) }
}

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

fun AccountEntity.savingsTotalInstallments(): Int {
    if (savingsKind() != SavingsAccountKind.DPS) return 0
    val tenure = savingsTenureMonths()
    if (tenure > 0) return tenure
    val inst = savingsInstallmentAmount()
    val mat = savingsMaturityValue()
    if (inst > 0.0 && mat > 0.0) {
        return kotlin.math.ceil(mat / inst).toInt().coerceAtLeast(1)
    }
    return 0
}

fun AccountEntity.savingsPaidInstallments(): Int {
    if (savingsKind() != SavingsAccountKind.DPS) return 0
    val total = savingsTotalInstallments()
    val stored = noteFieldValue("PaidInstallments").toIntOrNull()
    val raw = when {
        stored != null && stored >= 0 -> stored
        savingsInstallmentAmount() > 0.0 && balance > 0.0 -> (balance / savingsInstallmentAmount()).toInt()
        else -> 0
    }.coerceAtLeast(0)
    return if (total > 0) raw.coerceAtMost(total) else raw
}

fun AccountEntity.savingsNextDueDateMillis(): Long? =
    noteFieldValue("NextDueDateMillis").toLongOrNull()?.takeIf { it > 0L }

fun AccountEntity.withUpdatedNoteFields(updates: Map<String, String>): AccountEntity {
    val existingTokens = notes.split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toMutableList()
    updates.forEach { (key, value) ->
        val prefix = "$key:"
        val idx = existingTokens.indexOfFirst { it.startsWith(prefix, ignoreCase = true) }
        val formatted = "$key: $value"
        if (idx >= 0) {
            if (value.isBlank()) {
                existingTokens.removeAt(idx)
            } else {
                existingTokens[idx] = formatted
            }
        } else if (value.isNotBlank()) {
            existingTokens.add(formatted)
        }
    }
    return copy(
        notes = existingTokens.joinToString(" | "),
        updatedAt = System.currentTimeMillis()
    )
}

