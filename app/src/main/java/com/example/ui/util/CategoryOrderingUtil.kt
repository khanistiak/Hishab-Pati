package com.example.ui.util

import com.example.data.local.CategorySortType
import com.example.data.local.InitialData
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import java.util.Locale

/**
 * Single source of truth for category filtering and ordering across
 * Settings -> Categories, Select Category (Expense / Income / Transfer),
 * Budgets, Voice/Receipt review, and Activity filter pickers.
 */
object CategoryOrderingUtil {

    const val TAB_EXPENSE = 0
    const val TAB_INCOME = 1
    const val TAB_TRANSFER = 2

    private val defaultRankById: Map<String, Int> by lazy {
        InitialData.getDefaultCategories().first.associate { it.id to it.sortOrder }
    }

    private val defaultRankByName: Map<String, Int> by lazy {
        InitialData.getDefaultCategories().first.associate {
            it.name.trim().lowercase(Locale.ENGLISH) to it.sortOrder
        }
    }

    fun tabIndexFor(type: TransactionType): Int = when (type) {
        TransactionType.INCOME -> TAB_INCOME
        TransactionType.TRANSFER -> TAB_TRANSFER
        else -> TAB_EXPENSE
    }

    fun tabIndexFor(category: CategoryEntity): Int = when {
        category.isTransfer -> TAB_TRANSFER
        category.isIncome -> TAB_INCOME
        else -> TAB_EXPENSE
    }

    fun sortOrderBandOffset(tabIndex: Int): Int = when (tabIndex) {
        TAB_INCOME -> 1000
        TAB_TRANSFER -> 2000
        else -> 0
    }

    fun filterForTab(
        categories: List<CategoryEntity>,
        tabIndex: Int,
        activeOnly: Boolean = false
    ): List<CategoryEntity> {
        return categories.filter { cat ->
            val matchesType = when (tabIndex) {
                TAB_INCOME -> cat.isIncome && !cat.isTransfer
                TAB_TRANSFER -> cat.isTransfer
                else -> !cat.isIncome && !cat.isTransfer
            }
            matchesType && (!activeOnly || cat.isActive)
        }
    }

    /**
     * Filters categories for [tabIndex] and orders them according to the active [sortType]
     * saved in Settings -> Categories, matching its exact order everywhere in the app.
     */
    fun sortCategories(
        categories: List<CategoryEntity>,
        tabIndex: Int,
        sortType: CategorySortType,
        transactions: List<TransactionEntity> = emptyList(),
        activeOnly: Boolean = false
    ): List<CategoryEntity> {
        val filtered = filterForTab(categories, tabIndex, activeOnly = activeOnly)
        if (filtered.size <= 1) return filtered

        return when (sortType) {
            CategorySortType.DEFAULT -> {
                filtered.sortedWith(
                    compareBy<CategoryEntity> { cat ->
                        defaultRankById[cat.id]
                            ?: defaultRankByName[cat.name.trim().lowercase(Locale.ENGLISH)]
                            ?: (100_000 + cat.sortOrder)
                    }.thenBy { it.sortOrder }
                        .thenBy { it.name.lowercase(Locale.ENGLISH) }
                )
            }

            CategorySortType.CUSTOM -> {
                filtered.sortedWith(
                    compareBy<CategoryEntity> { it.sortOrder }
                        .thenBy { it.name.lowercase(Locale.ENGLISH) }
                )
            }

            CategorySortType.MOST_USED -> {
                val targetTxType = when (tabIndex) {
                    TAB_INCOME -> TransactionType.INCOME
                    TAB_TRANSFER -> TransactionType.TRANSFER
                    else -> TransactionType.EXPENSE
                }
                val usageMap = transactions
                    .asSequence()
                    .filter { it.type == targetTxType }
                    .groupingBy { it.category.trim().lowercase(Locale.ENGLISH) }
                    .eachCount()

                filtered.sortedWith(
                    compareByDescending<CategoryEntity> { cat ->
                        usageMap[cat.name.trim().lowercase(Locale.ENGLISH)] ?: 0
                    }.thenBy { it.sortOrder }
                        .thenBy { it.name.lowercase(Locale.ENGLISH) }
                )
            }
        }
    }

    fun sortCategoriesForType(
        categories: List<CategoryEntity>,
        type: TransactionType,
        sortTypes: Map<Int, CategorySortType>,
        transactions: List<TransactionEntity> = emptyList(),
        activeOnly: Boolean = false
    ): List<CategoryEntity> {
        val tabIndex = tabIndexFor(type)
        val sortType = sortTypes[tabIndex] ?: CategorySortType.DEFAULT
        return sortCategories(
            categories = categories,
            tabIndex = tabIndex,
            sortType = sortType,
            transactions = transactions,
            activeOnly = activeOnly
        )
    }

    fun sortAllCategories(
        categories: List<CategoryEntity>,
        sortTypes: Map<Int, CategorySortType>,
        transactions: List<TransactionEntity> = emptyList(),
        activeOnly: Boolean = false
    ): List<CategoryEntity> {
        return sortCategories(
            categories = categories,
            tabIndex = TAB_EXPENSE,
            sortType = sortTypes[TAB_EXPENSE] ?: CategorySortType.DEFAULT,
            transactions = transactions,
            activeOnly = activeOnly
        ) + sortCategories(
            categories = categories,
            tabIndex = TAB_INCOME,
            sortType = sortTypes[TAB_INCOME] ?: CategorySortType.DEFAULT,
            transactions = transactions,
            activeOnly = activeOnly
        ) + sortCategories(
            categories = categories,
            tabIndex = TAB_TRANSFER,
            sortType = sortTypes[TAB_TRANSFER] ?: CategorySortType.DEFAULT,
            transactions = transactions,
            activeOnly = activeOnly
        )
    }
}
