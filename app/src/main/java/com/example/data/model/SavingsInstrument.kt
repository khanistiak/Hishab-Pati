package com.example.data.model

import kotlin.math.ceil

enum class SavingsInstrumentType(val label: String, val labelBn: String) {
    DPS("DPS", "ডিপিএস"),
    FDR("FDR", "এফডিআর");

    fun getDisplayName(language: AppLanguage): String =
        if (language == AppLanguage.BANGLA) labelBn else label
}

enum class SavingsProviderType(val label: String, val labelBn: String) {
    BANK("Bank", "ব্যাংক"),
    MFS("MFS", "এমএফএস");

    fun getDisplayName(language: AppLanguage): String =
        if (language == AppLanguage.BANGLA) labelBn else label
}

data class SavingsInstrumentEntry(
    val id: String,
    val instrumentId: String,
    val amount: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val walletId: String = "",
    val walletName: String = ""
)

data class SavingsInstrument(
    val id: String,
    val title: String,
    val instrumentType: SavingsInstrumentType = SavingsInstrumentType.DPS,
    val providerType: SavingsProviderType = SavingsProviderType.BANK,
    val providerName: String = "",
    val accountNumberLast4: String = "",
    val installmentAmount: Double = 0.0,
    val depositedAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val tenureMonths: Int = 0,
    val paidInstallments: Int = 0,
    val nextDueDateMillis: Long? = null,
    val interestRate: Double = 0.0,
    val maturityDateMillis: Long? = null,
    val maturityDateStr: String = "",
    val colorHex: String = "",
    val notes: String = "",
    val includeInTotal: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun effectiveTotalAmount(): Double {
        if (totalAmount > 0.0) return totalAmount
        if (instrumentType == SavingsInstrumentType.DPS && installmentAmount > 0.0 && tenureMonths > 0) {
            return installmentAmount * tenureMonths
        }
        return depositedAmount.coerceAtLeast(0.0)
    }

    fun remainingAmount(): Double {
        return (effectiveTotalAmount() - depositedAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0)
    }

    fun progressFraction(): Float {
        val total = effectiveTotalAmount()
        if (total > 0.0) {
            return (depositedAmount.coerceAtLeast(0.0) / total).toFloat().coerceIn(0f, 1f)
        }
        val totalInst = effectiveTotalInstallments()
        if (totalInst > 0) {
            return (effectivePaidInstallments().toFloat() / totalInst.toFloat()).coerceIn(0f, 1f)
        }
        return 0f
    }

    fun effectiveTotalInstallments(): Int {
        if (instrumentType != SavingsInstrumentType.DPS) return 0
        if (tenureMonths > 0) return tenureMonths
        if (installmentAmount > 0.0 && totalAmount > 0.0) {
            return ceil(totalAmount / installmentAmount).toInt().coerceAtLeast(1)
        }
        return 0
    }

    fun effectivePaidInstallments(): Int {
        if (instrumentType != SavingsInstrumentType.DPS) return 0
        val total = effectiveTotalInstallments()
        val raw = when {
            paidInstallments > 0 -> paidInstallments
            installmentAmount > 0.0 && depositedAmount > 0.0 -> (depositedAmount / installmentAmount).toInt()
            else -> 0
        }.coerceAtLeast(0)
        return if (total > 0) raw.coerceAtMost(total) else raw
    }

    fun remainingInstallments(): Int? {
        if (instrumentType != SavingsInstrumentType.DPS) return null
        val total = effectiveTotalInstallments()
        if (total > 0) {
            return (total - effectivePaidInstallments()).coerceAtLeast(0)
        }
        if (installmentAmount <= 0.0) return null
        val rem = remainingAmount()
        if (rem <= 0.001) return 0
        return ceil(rem / installmentAmount).toInt().coerceAtLeast(1)
    }

    fun resolvedColorHex(): String {
        if (colorHex.isNotBlank()) return colorHex
        if (providerType == SavingsProviderType.MFS) {
            return when {
                providerName.contains("bkash", ignoreCase = true) -> "#E2136E"
                providerName.contains("nagad", ignoreCase = true) -> "#F26522"
                providerName.contains("rocket", ignoreCase = true) -> "#8C3494"
                providerName.contains("upay", ignoreCase = true) -> "#F9D800"
                providerName.contains("gpay", ignoreCase = true) -> "#2E3583"
                providerName.contains("ipay", ignoreCase = true) -> "#009886"
                providerName.contains("d money", ignoreCase = true) || providerName.contains("dmoney", ignoreCase = true) -> "#F38E1D"
                providerName.contains("pathao", ignoreCase = true) -> "#3A7FD5"
                else -> "#4F46E5"
            }
        }
        return if (instrumentType == SavingsInstrumentType.FDR) "#059669" else "#4F46E5"
    }
}
