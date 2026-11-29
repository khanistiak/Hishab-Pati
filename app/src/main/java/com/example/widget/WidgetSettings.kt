package com.example.widget

import android.content.Context
import com.example.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class WidgetBalanceSource(val storageKey: String) {
    TOTAL_BALANCE("TOTAL_BALANCE"),
    SELECTED_WALLET("SELECTED_WALLET");

    companion object {
        fun fromKey(key: String?): WidgetBalanceSource {
            if (key.isNullOrBlank()) return TOTAL_BALANCE
            return entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) }
                ?: TOTAL_BALANCE
        }
    }
}

enum class WidgetExpandedSection(val storageKey: String) {
    LATEST_TRANSACTIONS("LATEST_TRANSACTIONS"),
    BUDGET("BUDGET"),
    LOAN("LOAN"),
    BILLS("BILLS"),
    SAVINGS_GOALS("SAVINGS_GOALS");

    companion object {
        fun fromKey(key: String?): WidgetExpandedSection {
            if (key.isNullOrBlank()) return LATEST_TRANSACTIONS
            return entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) }
                ?: LATEST_TRANSACTIONS
        }
    }
}

data class WidgetSettingsState(
    val balanceSource: WidgetBalanceSource = WidgetBalanceSource.TOTAL_BALANCE,
    val selectedWalletId: String = "",
    val hideBalance: Boolean = false,
    val expandedSection: WidgetExpandedSection = WidgetExpandedSection.LATEST_TRANSACTIONS
)

object WidgetSettingsStore {
    private const val PREFS_NAME = "hishab_pati_widget_settings"
    private const val KEY_BALANCE_SOURCE = "widget_balance_source"
    private const val KEY_SELECTED_WALLET_ID = "widget_selected_wallet_id"
    private const val KEY_HIDE_BALANCE = "widget_hide_balance"
    private const val KEY_EXPANDED_SECTION = "widget_expanded_section"

    private val lock = Any()
    private val _stateFlow = MutableStateFlow(WidgetSettingsState())
    @Volatile
    private var initialized = false

    fun stateFlow(context: Context): StateFlow<WidgetSettingsState> {
        if (!initialized) {
            load(context)
        }
        return _stateFlow.asStateFlow()
    }

    fun load(context: Context): WidgetSettingsState {
        synchronized(lock) {
            val loaded = runCatching {
                val appContext = context.applicationContext ?: context
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val source = WidgetBalanceSource.fromKey(prefs.getString(KEY_BALANCE_SOURCE, null))
                val walletId = prefs.getString(KEY_SELECTED_WALLET_ID, "").orEmpty().trim()
                val hide = prefs.getBoolean(KEY_HIDE_BALANCE, false)
                val section = WidgetExpandedSection.fromKey(prefs.getString(KEY_EXPANDED_SECTION, null))
                WidgetSettingsState(
                    balanceSource = source,
                    selectedWalletId = walletId,
                    hideBalance = hide,
                    expandedSection = section
                )
            }.getOrElse { WidgetSettingsState() }

            _stateFlow.value = loaded
            initialized = true
            return loaded
        }
    }

    fun save(
        context: Context,
        state: WidgetSettingsState,
        commitSync: Boolean = false
    ): WidgetSettingsState {
        synchronized(lock) {
            val sanitized = state.copy(
                selectedWalletId = state.selectedWalletId.trim()
            )
            runCatching {
                val appContext = context.applicationContext ?: context
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val editor = prefs.edit()
                    .putString(KEY_BALANCE_SOURCE, sanitized.balanceSource.storageKey)
                    .putString(KEY_SELECTED_WALLET_ID, sanitized.selectedWalletId)
                    .putBoolean(KEY_HIDE_BALANCE, sanitized.hideBalance)
                    .putString(KEY_EXPANDED_SECTION, sanitized.expandedSection.storageKey)
                if (commitSync) {
                    editor.commit()
                } else {
                    editor.apply()
                }
            }
            _stateFlow.value = sanitized
            initialized = true
            return sanitized
        }
    }

    fun update(
        context: Context,
        commitSync: Boolean = false,
        transform: (WidgetSettingsState) -> WidgetSettingsState
    ): WidgetSettingsState {
        synchronized(lock) {
            val current = if (initialized) _stateFlow.value else load(context)
            val next = transform(current)
            return save(context, next, commitSync = commitSync)
        }
    }

    fun toggleHideBalance(context: Context): WidgetSettingsState {
        return update(context, commitSync = true) { current ->
            current.copy(hideBalance = !current.hideBalance)
        }
    }

    fun resolveSelectedWallet(
        accounts: List<AccountEntity>?,
        settings: WidgetSettingsState
    ): AccountEntity? {
        if (settings.balanceSource != WidgetBalanceSource.SELECTED_WALLET) return null
        val targetId = settings.selectedWalletId.trim()
        if (targetId.isEmpty()) return null
        val safeAccounts = accounts.orEmpty()
        return safeAccounts.firstOrNull { !it.isHidden && it.id == targetId }
    }
}
