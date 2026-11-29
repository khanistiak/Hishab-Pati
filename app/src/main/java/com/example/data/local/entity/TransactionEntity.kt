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
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun displayNotes(): String = stripInternalDebtTags(notes)
}

private val INTERNAL_DEBT_TAG_REGEX = Regex("\\[debt:[^\\]]*\\]", RegexOption.IGNORE_CASE)
private val INTERNAL_DEBT_ID_REGEX = Regex("\\[debt:([^\\]]+)\\]", RegexOption.IGNORE_CASE)
private val HORIZONTAL_WHITESPACE_RUN_REGEX = Regex("[ \\t]{2,}")

fun stripInternalDebtTags(notes: String?): String {
    if (notes.isNullOrBlank()) return ""
    return notes
        .replace(INTERNAL_DEBT_TAG_REGEX, "")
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
