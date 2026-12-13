package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val type: TransactionType,
    val amount: Double,
    val title: String,
    val category: String = "Miscellaneous",
    val subcategory: String = "",
    val accountId: String,
    val toAccountId: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isRecurring: Boolean = false,
    val payeeOrPayer: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val debtId: String? = null,
    val excludeFromBudgets: Boolean = false,
    val assignedBudgetIds: String = ""
) {
    fun parsedAssignedBudgetIds(): Set<String> {
        if (assignedBudgetIds.isBlank()) return emptySet()
        return assignedBudgetIds
            .split(",")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) }
            .toSet()
    }

    fun hasManualBudgetOverride(): Boolean {
        if (assignedBudgetIds.isBlank()) return false
        return assignedBudgetIds
            .split(",")
            .any { it.trim().isNotEmpty() }
    }

    fun hasExplicitNoBudgetAssignment(): Boolean {
        if (assignedBudgetIds.isBlank()) return false
        val tokens = assignedBudgetIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return tokens.isNotEmpty() && tokens.all { it.equals(UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) }
    }

    fun rawAssignedBudgetStateSet(): Set<String> {
        if (assignedBudgetIds.isBlank()) return emptySet()
        val realId = parsedAssignedBudgetIds().firstOrNull()
        if (realId != null) return setOf(realId)
        return if (hasExplicitNoBudgetAssignment()) setOf(UNASSIGNED_BUDGET_SENTINEL) else emptySet()
    }

    fun displayNotes(): String = stripInternalDebtTags(notes)

    companion object {
        const val UNASSIGNED_BUDGET_SENTINEL = "__NONE__"
    }
}

enum class SpendingNature(val tagValue: String) {
    NEEDS("NEEDS"),
    WANTS("WANTS"),
    SAVINGS_DEBT("SAVINGS_DEBT");

    companion object {
        fun fromTag(raw: String?): SpendingNature? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.tagValue.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

fun defaultSpendingNatureForCategory(
    categoryName: String,
    isSavingsTransfer: Boolean = false
): SpendingNature {
    if (isSavingsTransfer) return SpendingNature.SAVINGS_DEBT
    val lower = categoryName.trim().lowercase(java.util.Locale.US)
    if (lower.isEmpty()) return SpendingNature.WANTS

    val savingsKeywords = listOf(
        "saving", "dps", "fdr", "sanchoy", "invest", "debt repayment", "debt", "loan", "emi",
        "emergency fund", "সঞ্চয়", "ডিপিএস", "এফডিআর", "বিনিয়োগ", "ঋণ পরিশোধ", "কিস্তি"
    )
    if (savingsKeywords.any { lower.contains(it) }) {
        return SpendingNature.SAVINGS_DEBT
    }

    val needsKeywords = listOf(
        "rent", "utilit", "grocer", "transport", "fuel", "commute", "health", "medical",
        "doctor", "medicine", "hospital", "family", "parents", "child", "education", "school",
        "tuition", "bill", "electric", "gas", "water", "internet", "insurance", "essential",
        "ভাড়া", "ইউটিলিটি", "মুদি", "বাজার", "যাতায়াত", "যাতায়াত", "স্বাস্থ্য", "চিকিৎসা",
        "পরিবার", "শিক্ষা", "বিল", "বিদ্যুৎ", "গ্যাস", "ইন্টারনেট"
    )
    if (needsKeywords.any { lower.contains(it) }) {
        return SpendingNature.NEEDS
    }

    return SpendingNature.WANTS
}

private val INTERNAL_DEBT_TAG_REGEX = Regex("\\[debt:[^\\]]*\\]", RegexOption.IGNORE_CASE)
private val INTERNAL_DEBT_ID_REGEX = Regex("\\[debt:([^\\]]+)\\]", RegexOption.IGNORE_CASE)
private val INTERNAL_NATURE_TAG_REGEX = Regex("\\[nature:[^\\]]*\\]", RegexOption.IGNORE_CASE)
private val INTERNAL_NATURE_VALUE_REGEX = Regex("\\[nature:([^\\]]+)\\]", RegexOption.IGNORE_CASE)
private val HORIZONTAL_WHITESPACE_RUN_REGEX = Regex("[ \\t]{2,}")

fun stripInternalDebtTags(notes: String?): String {
    if (notes.isNullOrBlank()) return ""
    return notes
        .replace(INTERNAL_DEBT_TAG_REGEX, "")
        .replace(INTERNAL_NATURE_TAG_REGEX, "")
        .lines()
        .joinToString("\n") { line ->
            line.replace(HORIZONTAL_WHITESPACE_RUN_REGEX, " ").trim()
        }
        .trim()
}

fun extractInternalDebtId(notes: String?): String? {
    if (notes.isNullOrBlank()) return null
    return INTERNAL_DEBT_ID_REGEX
        .find(notes)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?.takeIf { it.isNotBlank() }
}

const val INTERNAL_NATURE_NONE_TAG = "NONE"

fun extractSpendingNature(notes: String?): SpendingNature? {
    if (notes.isNullOrBlank()) return null
    val raw = INTERNAL_NATURE_VALUE_REGEX
        .find(notes)
        ?.groupValues
        ?.getOrNull(1)
    return SpendingNature.fromTag(raw)
}

fun extractExplicitTransferNeutral(notes: String?): Boolean {
    if (notes.isNullOrBlank()) return false
    val raw = INTERNAL_NATURE_VALUE_REGEX
        .find(notes)
        ?.groupValues
        ?.getOrNull(1)
        ?.trim()
        ?: return false
    return raw.equals(INTERNAL_NATURE_NONE_TAG, ignoreCase = true)
}

fun withUpdatedSpendingNatureTag(notes: String?, nature: SpendingNature?): String {
    val cleaned = (notes ?: "")
        .replace(INTERNAL_NATURE_TAG_REGEX, "")
        .replace(HORIZONTAL_WHITESPACE_RUN_REGEX, " ")
        .trim()
    if (nature == null) return cleaned
    return if (cleaned.isBlank()) {
        "[nature:${nature.tagValue}]"
    } else {
        "$cleaned [nature:${nature.tagValue}]"
    }
}
