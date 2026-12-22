package com.example.data.local

import android.content.Context
import android.util.Base64
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.isSpendingEligible
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.ui.BalanceCardStyle
import com.example.ui.DEFAULT_HOME_SECTIONS
import com.example.ui.HomeCardStyle
import com.example.ui.HomeCustomization
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class StartOfWeekOption(
    val calendarDay: Int,
    val englishName: String,
    val banglaName: String,
    val shortEn: String,
    val shortBn: String,
    val singleEn: String,
    val singleBn: String
)

enum class CreditPaymentRemindMeOption(
    val storageKey: String,
    val englishLabel: String,
    val banglaLabel: String,
    val daysBefore: Int
) {
    ON_DUE_DATE("On the due date", "On the due date", "নির্ধারিত তারিখে", 0),
    ONE_DAY_BEFORE("1 day before", "1 day before", "১ দিন আগে", 1),
    THREE_DAYS_BEFORE("3 days before", "3 days before", "৩ দিন আগে", 3),
    ONE_WEEK_BEFORE("1 week before", "1 week before", "১ সপ্তাহ আগে", 7);

    companion object {
        fun fromKey(key: String?): CreditPaymentRemindMeOption {
            if (key.isNullOrBlank()) return ONE_DAY_BEFORE
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: ONE_DAY_BEFORE
        }
    }
}

enum class AppLockAutoLockOption(
    val storageKey: String,
    val timeoutMillis: Long,
    val englishLabel: String,
    val banglaLabel: String
) {
    INSTANT("instant", 0L, "Instant", "তাৎক্ষণিক"),
    ONE_MINUTE("1_min", 60_000L, "1 min", "১ মিনিট"),
    FIVE_MINUTES("5_min", 5 * 60_000L, "5 min", "৫ মিনিট"),
    FIFTEEN_MINUTES("15_min", 15 * 60_000L, "15 min", "১৫ মিনিট"),
    NEVER("never", -1L, "Never", "কখনো নয়");

    fun displayLabel(isBangla: Boolean): String = if (isBangla) banglaLabel else englishLabel

    companion object {
        fun fromKey(key: String?): AppLockAutoLockOption {
            if (key.isNullOrBlank()) return INSTANT
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: INSTANT
        }
    }
}

enum class WalletCardDesign(
    val storageKey: String,
    val englishLabel: String,
    val banglaLabel: String
) {
    FACETED_GOLD("faceted_gold", "Faceted Gold", "ফ্যাসেটেড গোল্ড"),
    SILK_RIBBON("silk_ribbon", "Silk Wave", "সিল্ক ওয়েভ"),
    ORIGAMI_PRISM("origami_prism", "Origami", "অরিগামি"),
    MINIMAL_MATTE("minimal_matte", "Minimal", "মিনিমাল"),
    DIAGONAL_CUT("diagonal_cut", "Diagonal Cut", "ডায়াগোনাল কাট"),
    CONTOUR_DASH("contour_dash", "Contour Dash", "কনট্যুর ড্যাশ"),
    ROSETTE_LINES("rosette_lines", "Rosette Lines", "রোজেট লাইন"),
    JAMDANI_HERITAGE("jamdani_heritage", "Jamdani Heritage", "জামদানি ঐতিহ্য"),
    TITANIUM_CARBON("titanium_carbon", "Titanium Carbon", "টাইটেনিয়াম কার্বন"),
    AURORA_PRISM("aurora_prism", "Aurora Prism", "অরোরা প্রিজম"),
    NEON_PRISM("neon_prism", "Neon Prism", "নিয়ন প্রিজম"),
    TERRACOTTA_WAVE("terracotta_wave", "Terracotta Wave", "টেরাকোটা ওয়েভ"),
    CARBON_WEAVE("carbon_weave", "Carbon Weave", "কার্বন ওয়েভ"),
    AURORA_MIST("aurora_mist", "Aurora Mist", "অরোরা মিস্ট"),
    BRONZE_DUNES("bronze_dunes", "Bronze Dunes", "ব্রোঞ্জ ডিউনস"),
    INDIGO_GRID("indigo_grid", "Indigo Grid", "ইন্ডিগো গ্রিড"),
    MIDNIGHT_OBSIDIAN("midnight_obsidian", "Midnight Obsidian", "মিডনাইট অবসিডিয়ান"),
    LIQUID_MERCURY("liquid_mercury", "Liquid Mercury", "লিকুইড মার্কারি"),
    EMERALD_FLUTED("emerald_fluted", "Emerald Fluted", "এমেরাল্ড ফ্লুটেড"),
    BURGUNDY_KINTSUGI("burgundy_kintsugi", "Burgundy Kintsugi", "বার্গান্ডি কিনৎসুগি"),
    NAVY_CHEVRON("navy_chevron", "Navy Chevron", "নেভি শেভরন"),
    BI_TONAL_ANGLE("bi_tonal_angle", "Bi-Tonal Angle", "বাই-টোনাল অ্যাঙ্গেল"),
    CROSSED_SPLIT("crossed_split", "Crossed Split", "ক্রসড স্প্লিট");

    fun displayLabel(isBangla: Boolean): String = if (isBangla) banglaLabel else englishLabel

    companion object {
        fun fromKey(key: String?, fallback: WalletCardDesign): WalletCardDesign {
            if (key.isNullOrBlank()) return fallback
            return entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: fallback
        }

        fun defaultFor(type: AccountType): WalletCardDesign = when (type) {
            AccountType.BANK -> SILK_RIBBON
            AccountType.CREDIT_CARD -> FACETED_GOLD
            AccountType.CASH -> MINIMAL_MATTE
            AccountType.MFS -> ORIGAMI_PRISM
            AccountType.OTHER -> SILK_RIBBON
        }
    }
}

data class CategoryCardDesigns(
    val bank: WalletCardDesign = WalletCardDesign.SILK_RIBBON,
    val creditCard: WalletCardDesign = WalletCardDesign.FACETED_GOLD,
    val cash: WalletCardDesign = WalletCardDesign.MINIMAL_MATTE,
    val mfs: WalletCardDesign = WalletCardDesign.ORIGAMI_PRISM
) {
    fun forType(type: AccountType): WalletCardDesign = when (type) {
        AccountType.BANK -> bank
        AccountType.CREDIT_CARD -> creditCard
        AccountType.CASH -> cash
        AccountType.MFS -> mfs
        AccountType.OTHER -> bank
    }
}

data class ExtendedSettingsState(
    // Notification Manager (calm, high-value defaults; Daily Expense Reminder opt-in OFF by default)
    val notificationsEnabled: Boolean = true,
    val dailyLoggingReminderEnabled: Boolean = false,
    val dailyLoggingReminderHour: Int = 20, // 8:00 PM
    val dailyLoggingReminderMinute: Int = 0,
    val creditPaymentDueReminderEnabled: Boolean = true,
    val creditPaymentRemindMeOption: String = CreditPaymentRemindMeOption.ONE_DAY_BEFORE.storageKey,
    val billReminderHour: Int = 9, // 9:00 AM
    val billReminderMinute: Int = 0,
    val overdueAlertsEnabled: Boolean = true,
    val goalMilestoneAlertsEnabled: Boolean = true,
    val borrowLendingAlertsEnabled: Boolean = true,
    val creditStatementClosingReminderEnabled: Boolean = true,
    val plannedPaymentsSummaryEnabled: Boolean = true,
    val plannedPaymentsReminderHour: Int = 9, // 9:00 AM
    val plannedPaymentsReminderMinute: Int = 0,
    val savedDailyLoggingReminderEnabled: Boolean = false,
    val savedCreditPaymentDueReminderEnabled: Boolean = true,
    val savedOverdueAlertsEnabled: Boolean = true,
    val savedGoalMilestoneAlertsEnabled: Boolean = true,
    val savedBorrowLendingAlertsEnabled: Boolean = true,
    val savedCreditStatementClosingReminderEnabled: Boolean = true,
    val savedPlannedPaymentsSummaryEnabled: Boolean = true,

    // General & Transaction behavior
    val enableSubcategories: Boolean = true,
    val autoOpenAmountKeypad: Boolean = false,
    val defaultWalletId: String = "",

    // Date & Time
    val startOfWeek: Int = Calendar.SATURDAY,
    val useCustomBillingCycle: Boolean = false,
    val billingCycleStartDay: Int = 1,
    /** 0 = 1 Month (default), >0 = fixed length in days (e.g., 7, 14, 15). */
    val billingCycleDurationDays: Int = 0,
    /** 1..31 = explicit end day when user chooses Custom end day; 0 = unset. */
    val billingCycleEndDay: Int = 0,

    // Security & System
    val useScreenLock: Boolean = false,
    val appLockAutoLockOption: String = AppLockAutoLockOption.INSTANT.storageKey,
    val hasAppLockPin: Boolean = false,
    val hasSecurityQuestions: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,

    // Appearance: Text scale & per-category wallet card designs
    val textScale: Float = 1.0f,
    val bankCardDesign: String = WalletCardDesign.SILK_RIBBON.storageKey,
    val creditCardDesign: String = WalletCardDesign.FACETED_GOLD.storageKey,
    val cashCardDesign: String = WalletCardDesign.MINIMAL_MATTE.storageKey,
    val mfsCardDesign: String = WalletCardDesign.ORIGAMI_PRISM.storageKey
) {
    val effectiveBillingCycleStartDay: Int
        get() = if (useCustomBillingCycle) billingCycleStartDay.coerceIn(1, 31) else 1
    val effectiveBillingCycleDurationDays: Int
        get() = if (useCustomBillingCycle && billingCycleEndDay !in 1..31) billingCycleDurationDays.coerceIn(0, 31) else 0
    val effectiveBillingCycleEndDay: Int
        get() = if (useCustomBillingCycle) billingCycleEndDay.coerceIn(0, 31) else 0

    fun categoryCardDesigns(): CategoryCardDesigns = CategoryCardDesigns(
        bank = WalletCardDesign.fromKey(bankCardDesign, WalletCardDesign.SILK_RIBBON),
        creditCard = WalletCardDesign.fromKey(creditCardDesign, WalletCardDesign.FACETED_GOLD),
        cash = WalletCardDesign.fromKey(cashCardDesign, WalletCardDesign.MINIMAL_MATTE),
        mfs = WalletCardDesign.fromKey(mfsCardDesign, WalletCardDesign.ORIGAMI_PRISM)
    )

    fun withMasterNotificationsToggled(enabled: Boolean): ExtendedSettingsState {
        return if (!enabled) {
            val snapDaily = if (this.notificationsEnabled) this.dailyLoggingReminderEnabled else this.savedDailyLoggingReminderEnabled
            val snapCreditDue = if (this.notificationsEnabled) this.creditPaymentDueReminderEnabled else this.savedCreditPaymentDueReminderEnabled
            val snapOverdue = if (this.notificationsEnabled) this.overdueAlertsEnabled else this.savedOverdueAlertsEnabled
            val snapGoals = if (this.notificationsEnabled) this.goalMilestoneAlertsEnabled else this.savedGoalMilestoneAlertsEnabled
            val snapBorrow = if (this.notificationsEnabled) this.borrowLendingAlertsEnabled else this.savedBorrowLendingAlertsEnabled
            val snapStatement = if (this.notificationsEnabled) this.creditStatementClosingReminderEnabled else this.savedCreditStatementClosingReminderEnabled
            val snapPlanned = if (this.notificationsEnabled) this.plannedPaymentsSummaryEnabled else this.savedPlannedPaymentsSummaryEnabled
            copy(
                notificationsEnabled = false,
                dailyLoggingReminderEnabled = false,
                creditPaymentDueReminderEnabled = false,
                overdueAlertsEnabled = false,
                goalMilestoneAlertsEnabled = false,
                borrowLendingAlertsEnabled = false,
                creditStatementClosingReminderEnabled = false,
                plannedPaymentsSummaryEnabled = false,
                savedDailyLoggingReminderEnabled = snapDaily,
                savedCreditPaymentDueReminderEnabled = snapCreditDue,
                savedOverdueAlertsEnabled = snapOverdue,
                savedGoalMilestoneAlertsEnabled = snapGoals,
                savedBorrowLendingAlertsEnabled = snapBorrow,
                savedCreditStatementClosingReminderEnabled = snapStatement,
                savedPlannedPaymentsSummaryEnabled = snapPlanned
            )
        } else {
            copy(
                notificationsEnabled = true,
                dailyLoggingReminderEnabled = this.savedDailyLoggingReminderEnabled,
                creditPaymentDueReminderEnabled = this.savedCreditPaymentDueReminderEnabled,
                overdueAlertsEnabled = this.savedOverdueAlertsEnabled,
                goalMilestoneAlertsEnabled = this.savedGoalMilestoneAlertsEnabled,
                borrowLendingAlertsEnabled = this.savedBorrowLendingAlertsEnabled,
                creditStatementClosingReminderEnabled = this.savedCreditStatementClosingReminderEnabled,
                plannedPaymentsSummaryEnabled = this.savedPlannedPaymentsSummaryEnabled
            )
        }
    }

    fun withDailyLoggingReminder(
        enabled: Boolean = this.dailyLoggingReminderEnabled,
        hour: Int = this.dailyLoggingReminderHour,
        minute: Int = this.dailyLoggingReminderMinute
    ): ExtendedSettingsState {
        return copy(
            dailyLoggingReminderEnabled = if (this.notificationsEnabled) enabled else false,
            savedDailyLoggingReminderEnabled = enabled,
            dailyLoggingReminderHour = hour.coerceIn(0, 23),
            dailyLoggingReminderMinute = minute.coerceIn(0, 59)
        )
    }

    fun withCreditPaymentDueReminder(
        enabled: Boolean = this.creditPaymentDueReminderEnabled,
        remindMeOption: String = this.creditPaymentRemindMeOption,
        hour: Int = this.billReminderHour,
        minute: Int = this.billReminderMinute
    ): ExtendedSettingsState {
        val normalizedOption = CreditPaymentRemindMeOption.fromKey(remindMeOption).storageKey
        return copy(
            creditPaymentDueReminderEnabled = if (this.notificationsEnabled) enabled else false,
            savedCreditPaymentDueReminderEnabled = enabled,
            creditPaymentRemindMeOption = normalizedOption,
            billReminderHour = hour.coerceIn(0, 23),
            billReminderMinute = minute.coerceIn(0, 59)
        )
    }

    fun withOverdueAlerts(
        enabled: Boolean = this.overdueAlertsEnabled
    ): ExtendedSettingsState {
        return copy(
            overdueAlertsEnabled = if (this.notificationsEnabled) enabled else false,
            savedOverdueAlertsEnabled = enabled
        )
    }

    fun withGoalMilestoneAlerts(
        enabled: Boolean = this.goalMilestoneAlertsEnabled
    ): ExtendedSettingsState {
        return copy(
            goalMilestoneAlertsEnabled = if (this.notificationsEnabled) enabled else false,
            savedGoalMilestoneAlertsEnabled = enabled
        )
    }

    fun withBorrowLendingAlerts(
        enabled: Boolean = this.borrowLendingAlertsEnabled
    ): ExtendedSettingsState {
        return copy(
            borrowLendingAlertsEnabled = if (this.notificationsEnabled) enabled else false,
            savedBorrowLendingAlertsEnabled = enabled
        )
    }

    fun withCreditStatementClosingReminder(
        enabled: Boolean = this.creditStatementClosingReminderEnabled
    ): ExtendedSettingsState {
        return copy(
            creditStatementClosingReminderEnabled = if (this.notificationsEnabled) enabled else false,
            savedCreditStatementClosingReminderEnabled = enabled
        )
    }

    fun withPlannedPaymentsSummary(
        enabled: Boolean = this.plannedPaymentsSummaryEnabled,
        hour: Int = this.plannedPaymentsReminderHour,
        minute: Int = this.plannedPaymentsReminderMinute
    ): ExtendedSettingsState {
        return copy(
            plannedPaymentsSummaryEnabled = if (this.notificationsEnabled) enabled else false,
            savedPlannedPaymentsSummaryEnabled = enabled,
            plannedPaymentsReminderHour = hour.coerceIn(0, 23),
            plannedPaymentsReminderMinute = minute.coerceIn(0, 59)
        )
    }
}

object UserSettingsPreferences {
    private const val PREFS_NAME = "hishab_pati_extended_settings"

    val allWeekDays: List<StartOfWeekOption> = listOf(
        StartOfWeekOption(Calendar.SATURDAY, "Saturday", "শনিবার", "Sa", "শনি", "S", "শ"),
        StartOfWeekOption(Calendar.SUNDAY, "Sunday", "রবিবার", "Su", "রবি", "S", "র"),
        StartOfWeekOption(Calendar.MONDAY, "Monday", "সোমবার", "Mo", "সোম", "M", "সো"),
        StartOfWeekOption(Calendar.TUESDAY, "Tuesday", "মঙ্গলবার", "Tu", "মঙ্গল", "T", "ম"),
        StartOfWeekOption(Calendar.WEDNESDAY, "Wednesday", "বুধবার", "We", "বুধ", "W", "বু"),
        StartOfWeekOption(Calendar.THURSDAY, "Thursday", "বৃহস্পতিবার", "Th", "বৃহঃ", "T", "বৃ"),
        StartOfWeekOption(Calendar.FRIDAY, "Friday", "শুক্রবার", "Fr", "শুক্র", "F", "শু")
    )

    fun dayName(calendarDay: Int, language: AppLanguage = AppLanguage.ENGLISH): String {
        val option = allWeekDays.firstOrNull { it.calendarDay == calendarDay }
            ?: (allWeekDays.firstOrNull { it.calendarDay == Calendar.SATURDAY } ?: allWeekDays.first())
        return if (language == AppLanguage.BANGLA) option.banglaName else option.englishName
    }

    /**
     * Returns the 7 days of the week rotated so that [startOfWeek] (`Calendar.SUNDAY`..`Calendar.SATURDAY`) is first.
     */
    fun orderedWeekDays(startOfWeek: Int): List<StartOfWeekOption> {
        val normalizedStart = if (startOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) startOfWeek else Calendar.SATURDAY
        val startIndex = allWeekDays.indexOfFirst { it.calendarDay == normalizedStart }.coerceAtLeast(0)
        return List(7) { offset ->
            allWeekDays[(startIndex + offset) % 7]
        }
    }

    /**
     * Computes the number of leading empty day slots (0..6) in a month grid when the 1st of the month
     * falls on [firstDayOfMonthDayOfWeek] (`Calendar.SUNDAY`..`Calendar.SATURDAY`) and the week starts on [startOfWeek].
     */
    fun computeLeadingEmptyDays(firstDayOfMonthDayOfWeek: Int, startOfWeek: Int): Int {
        val validStart = if (startOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) startOfWeek else Calendar.SATURDAY
        return (firstDayOfMonthDayOfWeek - validStart + 7) % 7
    }

    fun billingCycleSummaryLabel(
        useCustom: Boolean,
        startDay: Int,
        language: AppLanguage,
        durationDays: Int = 0,
        endDay: Int = 0
    ): String {
        val isBangla = language == AppLanguage.BANGLA
        val clampedDay = startDay.coerceIn(1, 31)
        val clampedDuration = durationDays.coerceIn(0, 31)
        val clampedEndDay = endDay.coerceIn(0, 31)
        if (!useCustom) {
            return if (isBangla) "ক্যালেন্ডার মাস" else "Calendar Month"
        }
        fun toBnDigits(value: Int): String = value.toString().map { ch ->
            when (ch) {
                '0' -> '০'; '1' -> '১'; '2' -> '২'; '3' -> '৩'; '4' -> '৪'
                '5' -> '৫'; '6' -> '৬'; '7' -> '৭'; '8' -> '৮'; '9' -> '৯'
                else -> ch
            }
        }.joinToString("")

        return when {
            clampedEndDay in 1..31 -> {
                if (isBangla) "কাস্টম (${toBnDigits(clampedDay)}–${toBnDigits(clampedEndDay)})"
                else "Custom (Day $clampedDay–$clampedEndDay)"
            }
            clampedDuration > 0 -> {
                if (isBangla) "কাস্টম (${toBnDigits(clampedDay)} · ${toBnDigits(clampedDuration)} দিন)"
                else "Custom (Day $clampedDay · ${clampedDuration}d)"
            }
            isBangla -> "কাস্টম (${toBnDigits(clampedDay)} তারিখ)"
            else -> "Custom (Day $clampedDay)"
        }
    }

    /**
     * Resolves the active default wallet from [accounts] using [savedDefaultWalletId].
     * Falls back safely to the first non-hidden wallet if the saved default is empty, hidden, or deleted.
     */
    fun resolveDefaultWallet(
        accounts: List<AccountEntity>,
        savedDefaultWalletId: String
    ): AccountEntity? {
        val activeAccounts = accounts.filter { it.isSpendingEligible() }
        if (activeAccounts.isEmpty()) return null
        return activeAccounts.firstOrNull { it.id == savedDefaultWalletId } ?: activeAccounts.first()
    }

    fun formatReminderTime(hour24: Int, minute: Int): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val isPm = h >= 12
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val amPm = if (isPm) "PM" else "AM"
        return String.format(Locale.US, "%d:%02d %s", hour12, m, amPm)
    }

    fun to12HourComponents(hour24: Int, minute: Int): Triple<Int, Int, Boolean> {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val isPm = h >= 12
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return Triple(hour12, m, isPm)
    }

    fun to24Hour(hour12: Int, isPm: Boolean): Int {
        val clamped = hour12.coerceIn(1, 12)
        return when {
            isPm && clamped < 12 -> clamped + 12
            !isPm && clamped == 12 -> 0
            else -> clamped
        }
    }

    fun load(context: Context): ExtendedSettingsState {
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawStartOfWeek = prefs.getInt("startOfWeek", Calendar.SATURDAY)
            val validStartOfWeek = if (rawStartOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) rawStartOfWeek else Calendar.SATURDAY

            val notificationsEnabled = prefs.getBoolean("notificationsEnabled", true)
            val rawDaily = prefs.getBoolean("dailyLoggingReminderEnabled", false)
            val rawCreditDue = prefs.getBoolean("creditPaymentDueReminderEnabled", true)
            val rawOverdue = prefs.getBoolean("overdueAlertsEnabled", true)
            val rawGoals = prefs.getBoolean("goalMilestoneAlertsEnabled", true)
            val rawBorrow = prefs.getBoolean("borrowLendingAlertsEnabled", true)
            val rawStatement = prefs.getBoolean("creditStatementClosingReminderEnabled", true)
            val rawPlanned = prefs.getBoolean("plannedPaymentsSummaryEnabled", true)

            val savedDaily = prefs.getBoolean("savedDailyLoggingReminderEnabled", rawDaily)
            val savedCreditDue = prefs.getBoolean("savedCreditPaymentDueReminderEnabled", rawCreditDue)
            val savedOverdue = prefs.getBoolean("savedOverdueAlertsEnabled", rawOverdue)
            val savedGoals = prefs.getBoolean("savedGoalMilestoneAlertsEnabled", rawGoals)
            val savedBorrow = prefs.getBoolean("savedBorrowLendingAlertsEnabled", rawBorrow)
            val savedStatement = prefs.getBoolean("savedCreditStatementClosingReminderEnabled", rawStatement)
            val savedPlanned = prefs.getBoolean("savedPlannedPaymentsSummaryEnabled", rawPlanned)

            ExtendedSettingsState(
                notificationsEnabled = notificationsEnabled,
                dailyLoggingReminderEnabled = if (notificationsEnabled) rawDaily else false,
                dailyLoggingReminderHour = prefs.getInt("dailyLoggingReminderHour", 20).coerceIn(0, 23),
                dailyLoggingReminderMinute = prefs.getInt("dailyLoggingReminderMinute", 0).coerceIn(0, 59),
                creditPaymentDueReminderEnabled = if (notificationsEnabled) rawCreditDue else false,
                creditPaymentRemindMeOption = CreditPaymentRemindMeOption.fromKey(
                    prefs.getString("creditPaymentRemindMeOption", CreditPaymentRemindMeOption.ONE_DAY_BEFORE.storageKey)
                ).storageKey,
                billReminderHour = prefs.getInt("billReminderHour", 9).coerceIn(0, 23),
                billReminderMinute = prefs.getInt("billReminderMinute", 0).coerceIn(0, 59),
                overdueAlertsEnabled = if (notificationsEnabled) rawOverdue else false,
                goalMilestoneAlertsEnabled = if (notificationsEnabled) rawGoals else false,
                borrowLendingAlertsEnabled = if (notificationsEnabled) rawBorrow else false,
                creditStatementClosingReminderEnabled = if (notificationsEnabled) rawStatement else false,
                plannedPaymentsSummaryEnabled = if (notificationsEnabled) rawPlanned else false,
                plannedPaymentsReminderHour = prefs.getInt("plannedPaymentsReminderHour", 9).coerceIn(0, 23),
                plannedPaymentsReminderMinute = prefs.getInt("plannedPaymentsReminderMinute", 0).coerceIn(0, 59),
                savedDailyLoggingReminderEnabled = savedDaily,
                savedCreditPaymentDueReminderEnabled = savedCreditDue,
                savedOverdueAlertsEnabled = savedOverdue,
                savedGoalMilestoneAlertsEnabled = savedGoals,
                savedBorrowLendingAlertsEnabled = savedBorrow,
                savedCreditStatementClosingReminderEnabled = savedStatement,
                savedPlannedPaymentsSummaryEnabled = savedPlanned,
                enableSubcategories = prefs.getBoolean("enableSubcategories", true),
                autoOpenAmountKeypad = prefs.getBoolean("autoOpenAmountKeypad", false),
                defaultWalletId = prefs.getString("defaultWalletId", "") ?: "",
                startOfWeek = validStartOfWeek,
                useCustomBillingCycle = prefs.getBoolean("useCustomBillingCycle", false),
                billingCycleStartDay = prefs.getInt("billingCycleStartDay", 1).coerceIn(1, 31),
                billingCycleDurationDays = prefs.getInt("billingCycleDurationDays", 0).coerceIn(0, 31),
                billingCycleEndDay = prefs.getInt("billingCycleEndDay", 0).coerceIn(0, 31),
                useScreenLock = prefs.getBoolean("useScreenLock", false),
                appLockAutoLockOption = AppLockAutoLockOption.fromKey(
                    prefs.getString("appLockAutoLockOption", AppLockAutoLockOption.INSTANT.storageKey)
                ).storageKey,
                hasAppLockPin = hasAppLockPin(context),
                hasSecurityQuestions = hasSecurityQuestions(context),
                hapticFeedbackEnabled = prefs.getBoolean("hapticFeedbackEnabled", true),
                textScale = prefs.getFloat("appTextScale", 1.0f).coerceIn(0.85f, 1.20f),
                bankCardDesign = WalletCardDesign.fromKey(
                    prefs.getString("bankCardDesign", WalletCardDesign.SILK_RIBBON.storageKey),
                    WalletCardDesign.SILK_RIBBON
                ).storageKey,
                creditCardDesign = WalletCardDesign.fromKey(
                    prefs.getString("creditCardDesign", WalletCardDesign.FACETED_GOLD.storageKey),
                    WalletCardDesign.FACETED_GOLD
                ).storageKey,
                cashCardDesign = WalletCardDesign.fromKey(
                    prefs.getString("cashCardDesign", WalletCardDesign.MINIMAL_MATTE.storageKey),
                    WalletCardDesign.MINIMAL_MATTE
                ).storageKey,
                mfsCardDesign = WalletCardDesign.fromKey(
                    prefs.getString("mfsCardDesign", WalletCardDesign.ORIGAMI_PRISM.storageKey),
                    WalletCardDesign.ORIGAMI_PRISM
                ).storageKey
            )
        } catch (_: Exception) {
            ExtendedSettingsState()
        }
    }

    fun save(context: Context, state: ExtendedSettingsState) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean("notificationsEnabled", state.notificationsEnabled)
                .putBoolean("dailyLoggingReminderEnabled", state.dailyLoggingReminderEnabled)
                .putInt("dailyLoggingReminderHour", state.dailyLoggingReminderHour.coerceIn(0, 23))
                .putInt("dailyLoggingReminderMinute", state.dailyLoggingReminderMinute.coerceIn(0, 59))
                .putBoolean("creditPaymentDueReminderEnabled", state.creditPaymentDueReminderEnabled)
                .putString("creditPaymentRemindMeOption", state.creditPaymentRemindMeOption)
                .putInt("billReminderHour", state.billReminderHour.coerceIn(0, 23))
                .putInt("billReminderMinute", state.billReminderMinute.coerceIn(0, 59))
                .putBoolean("overdueAlertsEnabled", state.overdueAlertsEnabled)
                .putBoolean("goalMilestoneAlertsEnabled", state.goalMilestoneAlertsEnabled)
                .putBoolean("borrowLendingAlertsEnabled", state.borrowLendingAlertsEnabled)
                .putBoolean("creditStatementClosingReminderEnabled", state.creditStatementClosingReminderEnabled)
                .putBoolean("plannedPaymentsSummaryEnabled", state.plannedPaymentsSummaryEnabled)
                .putInt("plannedPaymentsReminderHour", state.plannedPaymentsReminderHour.coerceIn(0, 23))
                .putInt("plannedPaymentsReminderMinute", state.plannedPaymentsReminderMinute.coerceIn(0, 59))
                .putBoolean("savedDailyLoggingReminderEnabled", state.savedDailyLoggingReminderEnabled)
                .putBoolean("savedCreditPaymentDueReminderEnabled", state.savedCreditPaymentDueReminderEnabled)
                .putBoolean("savedOverdueAlertsEnabled", state.savedOverdueAlertsEnabled)
                .putBoolean("savedGoalMilestoneAlertsEnabled", state.savedGoalMilestoneAlertsEnabled)
                .putBoolean("savedBorrowLendingAlertsEnabled", state.savedBorrowLendingAlertsEnabled)
                .putBoolean("savedCreditStatementClosingReminderEnabled", state.savedCreditStatementClosingReminderEnabled)
                .putBoolean("savedPlannedPaymentsSummaryEnabled", state.savedPlannedPaymentsSummaryEnabled)
                .putBoolean("enableSubcategories", state.enableSubcategories)
                .putBoolean("autoOpenAmountKeypad", state.autoOpenAmountKeypad)
                .putString("defaultWalletId", state.defaultWalletId)
                .putInt("startOfWeek", state.startOfWeek)
                .putBoolean("useCustomBillingCycle", state.useCustomBillingCycle)
                .putInt("billingCycleStartDay", state.billingCycleStartDay.coerceIn(1, 31))
                .putInt("billingCycleDurationDays", state.billingCycleDurationDays.coerceIn(0, 31))
                .putInt("billingCycleEndDay", state.billingCycleEndDay.coerceIn(0, 31))
                .putBoolean("useScreenLock", state.useScreenLock)
                .putString("appLockAutoLockOption", AppLockAutoLockOption.fromKey(state.appLockAutoLockOption).storageKey)
                .putBoolean("hapticFeedbackEnabled", state.hapticFeedbackEnabled)
                .putFloat("appTextScale", state.textScale.coerceIn(0.85f, 1.20f))
                .putString("bankCardDesign", WalletCardDesign.fromKey(state.bankCardDesign, WalletCardDesign.SILK_RIBBON).storageKey)
                .putString("creditCardDesign", WalletCardDesign.fromKey(state.creditCardDesign, WalletCardDesign.FACETED_GOLD).storageKey)
                .putString("cashCardDesign", WalletCardDesign.fromKey(state.cashCardDesign, WalletCardDesign.MINIMAL_MATTE).storageKey)
                .putString("mfsCardDesign", WalletCardDesign.fromKey(state.mfsCardDesign, WalletCardDesign.ORIGAMI_PRISM).storageKey)
                .apply()
        } catch (_: Exception) {
            // Safely ignore storage errors so notification toggles never crash
        }
    }

    fun hasAppLockPin(context: Context): Boolean = AppLockCryptoStore.hasAppLockPin(context)

    fun saveAppLockPin(context: Context, pin: String): Boolean = AppLockCryptoStore.saveAppLockPin(context, pin)

    fun verifyAppLockPin(context: Context, pin: String): Boolean = AppLockCryptoStore.verifyAppLockPin(context, pin)

    fun clearAppLockPin(context: Context) = AppLockCryptoStore.clearAppLockPin(context)

    fun hasSecurityQuestions(context: Context): Boolean = AppLockCryptoStore.hasSecurityQuestions(context)

    fun getSecurityQuestionIds(context: Context): List<String> = AppLockCryptoStore.getSecurityQuestionIds(context)

    fun saveSecurityQuestions(context: Context, questionAnswerPairs: List<Pair<String, String>>): Boolean =
        AppLockCryptoStore.saveSecurityQuestions(context, questionAnswerPairs)

    fun verifySecurityAnswers(context: Context, answersByQuestionId: Map<String, String>): Boolean =
        AppLockCryptoStore.verifySecurityAnswers(context, answersByQuestionId)

    fun clearSecurityQuestions(context: Context) = AppLockCryptoStore.clearSecurityQuestions(context)

    private const val KEY_LAST_UPDATE_CHECK_MS = "lastUpdateCheckTimestamp"
    private const val KEY_SKIPPED_UPDATE_VERSION = "skippedUpdateVersion"
    private const val KEY_LAST_UPDATE_POPUP_MS = "lastUpdatePopupTimestamp"
    private const val KEY_LAST_UPDATE_POPUP_VERSION = "lastUpdatePopupVersion"
    private const val KEY_LAST_NOTIFIED_UPDATE_VERSION = "lastNotifiedUpdateVersion"
    private const val KEY_CACHED_AVAILABLE_UPDATE_JSON = "cachedAvailableUpdateJson"
    private const val KEY_LAST_SEEN_WHATS_NEW_VERSION = "lastSeenWhatsNewVersion"
    private const val KEY_LAST_SEEN_WHATS_NEW_VERSION_CODE = "lastSeenWhatsNewVersionCode"
    const val UPDATE_CHECK_THROTTLE_MS = 60L * 1000L
    const val DAILY_UPDATE_POPUP_INTERVAL_MS = 24L * 60L * 60L * 1000L

    fun getLastUpdateCheckTimestamp(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)
    }

    fun setLastUpdateCheckTimestamp(context: Context, timestampMillis: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, timestampMillis).apply()
    }

    fun getSkippedUpdateVersion(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SKIPPED_UPDATE_VERSION, null)?.takeIf { it.isNotBlank() }
    }

    fun setSkippedUpdateVersion(context: Context, version: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (version.isNullOrBlank()) {
                remove(KEY_SKIPPED_UPDATE_VERSION)
            } else {
                putString(KEY_SKIPPED_UPDATE_VERSION, version.trim())
            }
        }.apply()
    }

    fun isVersionSkipped(context: Context, candidateVersionOrTag: String): Boolean {
        val skipped = getSkippedUpdateVersion(context) ?: return false
        val normalizedSkipped = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(skipped)
        val normalizedCandidate = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(candidateVersionOrTag)
        if (normalizedCandidate.isNotBlank() && normalizedSkipped.isNotBlank()) {
            // If the candidate release is strictly newer than the skipped version, never block it
            if (com.example.data.update.GitHubUpdateManager.isNewerVersion(normalizedCandidate, normalizedSkipped)) {
                return false
            }
            return normalizedSkipped == normalizedCandidate
        }
        return skipped.equals(candidateVersionOrTag.trim(), ignoreCase = true)
    }

    fun shouldRunAutoUpdateCheck(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        throttleMs: Long = UPDATE_CHECK_THROTTLE_MS
    ): Boolean {
        val lastChecked = getLastUpdateCheckTimestamp(context)
        if (lastChecked <= 0L) return true
        if (nowMillis < lastChecked) return true
        return (nowMillis - lastChecked) >= throttleMs
    }

    fun getLastUpdatePopupTimestamp(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_UPDATE_POPUP_MS, 0L)
    }

    fun setLastUpdatePopupTimestamp(context: Context, timestampMillis: Long, version: String? = null) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putLong(KEY_LAST_UPDATE_POPUP_MS, timestampMillis)
            if (version != null) {
                val normalized = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(version)
                    .ifBlank { version.trim() }
                if (normalized.isBlank()) {
                    remove(KEY_LAST_UPDATE_POPUP_VERSION)
                } else {
                    putString(KEY_LAST_UPDATE_POPUP_VERSION, normalized)
                }
            }
        }.apply()
    }

    fun getLastUpdatePopupVersion(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_UPDATE_POPUP_VERSION, null)?.takeIf { it.isNotBlank() }
    }

    fun shouldShowDailyUpdatePopup(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        intervalMs: Long = DAILY_UPDATE_POPUP_INTERVAL_MS,
        candidateVersion: String? = null
    ): Boolean {
        if (!candidateVersion.isNullOrBlank()) {
            val normalizedCandidate = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(candidateVersion)
                .ifBlank { candidateVersion.trim() }
            val lastPopupVersion = getLastUpdatePopupVersion(context)
            if (lastPopupVersion.isNullOrBlank() ||
                (!lastPopupVersion.equals(normalizedCandidate, ignoreCase = true) &&
                    com.example.data.update.GitHubUpdateManager.isNewerVersion(normalizedCandidate, lastPopupVersion))
            ) {
                return true
            }
        }
        val lastPopup = getLastUpdatePopupTimestamp(context)
        if (lastPopup <= 0L) return true
        if (nowMillis < lastPopup) return true
        return (nowMillis - lastPopup) >= intervalMs
    }

    fun getLastNotifiedUpdateVersion(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VERSION, null)?.takeIf { it.isNotBlank() }
    }

    fun setLastNotifiedUpdateVersion(context: Context, version: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (version.isNullOrBlank()) {
                remove(KEY_LAST_NOTIFIED_UPDATE_VERSION)
            } else {
                putString(KEY_LAST_NOTIFIED_UPDATE_VERSION, version.trim())
            }
        }.apply()
    }

    fun getCachedAvailableUpdate(context: Context): com.example.data.update.GitHubReleaseInfo? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CACHED_AVAILABLE_UPDATE_JSON, null)?.takeIf { it.isNotBlank() } ?: return null
        return try {
            com.example.data.update.GitHubUpdateManager.parseLatestRelease(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun setCachedAvailableUpdate(context: Context, rawJson: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (rawJson.isNullOrBlank()) {
                remove(KEY_CACHED_AVAILABLE_UPDATE_JSON)
            } else {
                putString(KEY_CACHED_AVAILABLE_UPDATE_JSON, rawJson)
            }
        }.apply()
    }

    fun clearCachedAvailableUpdate(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_CACHED_AVAILABLE_UPDATE_JSON).apply()
    }

    fun getLastSeenWhatsNewVersion(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_SEEN_WHATS_NEW_VERSION, null)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun getLastSeenWhatsNewVersionCode(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_LAST_SEEN_WHATS_NEW_VERSION_CODE, -1)
    }

    fun setLastSeenWhatsNewVersion(
        context: Context,
        version: String,
        versionCode: Int = com.example.BuildConfig.VERSION_CODE
    ) {
        val normalized = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(version)
            .ifBlank { version.trim().trimStart('v', 'V') }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (normalized.isNotBlank()) {
                putString(KEY_LAST_SEEN_WHATS_NEW_VERSION, normalized)
            }
            if (versionCode > 0) {
                putInt(KEY_LAST_SEEN_WHATS_NEW_VERSION_CODE, versionCode)
            }
        }.apply()
    }

    /**
     * Compares [currentVersionCode] and normalized [currentVersion] against previously seen state
     * in SharedPreferences.
     * - Fresh install or prior build without seen versionCode: returns true so the What's New
     *   popup reliably displays once when Home is ready.
     * - Upgrade where stored versionCode < [currentVersionCode] or normalized version differs:
     *   returns true (caller persists both versionName and versionCode on dismissal).
     * - Already seen for this exact [currentVersionCode] and normalized [currentVersion]: returns false.
     */
    fun evaluateLaunchWhatsNewStatus(
        context: Context,
        currentVersion: String = com.example.BuildConfig.VERSION_NAME,
        currentVersionCode: Int = com.example.BuildConfig.VERSION_CODE
    ): Boolean {
        val normalizedCurrent = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(currentVersion)
            .ifBlank { currentVersion.trim().trimStart('v', 'V') }
        if (normalizedCurrent.isBlank() && currentVersionCode <= 0) return false

        val storedCode = getLastSeenWhatsNewVersionCode(context)
        val storedVersion = getLastSeenWhatsNewVersion(context)

        // Unseen if versionCode was never recorded or is older than the installed build
        if (storedCode < currentVersionCode) {
            return true
        }

        if (storedVersion == null) {
            return true
        }

        val normalizedStored = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(storedVersion)
            .ifBlank { storedVersion.trim().trimStart('v', 'V') }
        return !normalizedStored.equals(normalizedCurrent, ignoreCase = true)
    }

    private const val HOME_CUSTOMIZATION_PREFS_NAME = "hishab_pati_home_customization"
    private const val KEY_HOME_CARD_STYLE = "card_style"
    private const val KEY_HOME_BALANCE_CARD_STYLE = "balance_card_style"
    private const val KEY_HOME_SHOW_BUDGET = "show_budget_progress"
    private const val KEY_HOME_SHOW_BILLS = "show_upcoming_bills"
    private const val KEY_HOME_SHOW_RECENT = "show_recent_activity"
    private const val KEY_HOME_SHOW_SAVINGS = "show_savings_goals"
    private const val KEY_HOME_SHOW_HEALTH = "show_financial_health"
    private const val KEY_HOME_SHOW_INSIGHTS = "show_smart_insights"
    private const val KEY_HOME_SHOW_TOP_SPENDING = "show_top_spending"
    private const val KEY_HOME_SHOW_SPENDING_BY_DAY = "show_spending_by_day"
    private const val KEY_HOME_SHOW_SPENDING_STREAK = "show_spending_streak"
    private const val KEY_HOME_SHOW_SHORTCUTS = "show_quick_shortcuts"
    private const val KEY_HOME_SECTION_ORDER = "section_order"

    fun normalizeHomeSectionKey(rawKey: String): String? {
        return when (rawKey.trim().lowercase(Locale.US)) {
            "budget", "budget_progress", "monthly_budget" -> "budget"
            "bills", "upcoming_bills" -> "bills"
            "recent_activity" -> "recent_activity"
            "savings", "savings_goals" -> "savings"
            "financial_health" -> "financial_health"
            "smart_insights", "smart_insight" -> "smart_insights"
            "top_spending" -> "top_spending"
            "spending_by_day" -> "spending_by_day"
            "spending_streak" -> "spending_streak"
            "shortcuts", "quick_shortcuts" -> "shortcuts"
            else -> null
        }
    }

    fun normalizeHomeSectionOrder(rawOrder: List<String>): List<String> {
        val normalized = LinkedHashSet<String>()
        rawOrder.forEach { raw ->
            normalizeHomeSectionKey(raw)?.let { normalized.add(it) }
        }
        DEFAULT_HOME_SECTIONS.forEach { defaultKey ->
            normalizeHomeSectionKey(defaultKey)?.let { normalized.add(it) }
        }
        return normalized.toList()
    }

    fun loadHomeCustomization(context: Context): HomeCustomization {
        val prefs = context.getSharedPreferences(HOME_CUSTOMIZATION_PREFS_NAME, Context.MODE_PRIVATE)
        val cardStyle = prefs.getString(KEY_HOME_CARD_STYLE, HomeCardStyle.STACK.name)
            ?.let { raw -> HomeCardStyle.entries.firstOrNull { it.name == raw } }
            ?: HomeCardStyle.STACK
        val balanceCardStyle = prefs.getString(KEY_HOME_BALANCE_CARD_STYLE, BalanceCardStyle.STANDARD.name)
            ?.let { raw -> BalanceCardStyle.entries.firstOrNull { it.name == raw } }
            ?: BalanceCardStyle.STANDARD
        val rawOrder = prefs.getString(KEY_HOME_SECTION_ORDER, null)
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: DEFAULT_HOME_SECTIONS

        return HomeCustomization(
            cardStyle = cardStyle,
            balanceCardStyle = balanceCardStyle,
            showBudgetProgress = prefs.getBoolean(KEY_HOME_SHOW_BUDGET, true),
            showUpcomingBills = prefs.getBoolean(KEY_HOME_SHOW_BILLS, true),
            showRecentActivity = prefs.getBoolean(KEY_HOME_SHOW_RECENT, true),
            showSavingsGoals = prefs.getBoolean(KEY_HOME_SHOW_SAVINGS, true),
            showFinancialHealth = prefs.getBoolean(KEY_HOME_SHOW_HEALTH, true),
            showSmartInsights = prefs.getBoolean(KEY_HOME_SHOW_INSIGHTS, true),
            showTopSpending = prefs.getBoolean(KEY_HOME_SHOW_TOP_SPENDING, true),
            showSpendingByDay = prefs.getBoolean(KEY_HOME_SHOW_SPENDING_BY_DAY, true),
            showSpendingStreak = prefs.getBoolean(KEY_HOME_SHOW_SPENDING_STREAK, true),
            showQuickShortcuts = prefs.getBoolean(KEY_HOME_SHOW_SHORTCUTS, true),
            sectionOrder = normalizeHomeSectionOrder(rawOrder)
        )
    }

    fun saveHomeCustomization(context: Context, customization: HomeCustomization) {
        val prefs = context.getSharedPreferences(HOME_CUSTOMIZATION_PREFS_NAME, Context.MODE_PRIVATE)
        val normalizedOrder = normalizeHomeSectionOrder(customization.sectionOrder)
        prefs.edit()
            .putString(KEY_HOME_CARD_STYLE, customization.cardStyle.name)
            .putString(KEY_HOME_BALANCE_CARD_STYLE, customization.balanceCardStyle.name)
            .putBoolean(KEY_HOME_SHOW_BUDGET, customization.showBudgetProgress)
            .putBoolean(KEY_HOME_SHOW_BILLS, customization.showUpcomingBills)
            .putBoolean(KEY_HOME_SHOW_RECENT, customization.showRecentActivity)
            .putBoolean(KEY_HOME_SHOW_SAVINGS, customization.showSavingsGoals)
            .putBoolean(KEY_HOME_SHOW_HEALTH, customization.showFinancialHealth)
            .putBoolean(KEY_HOME_SHOW_INSIGHTS, customization.showSmartInsights)
            .putBoolean(KEY_HOME_SHOW_TOP_SPENDING, customization.showTopSpending)
            .putBoolean(KEY_HOME_SHOW_SPENDING_BY_DAY, customization.showSpendingByDay)
            .putBoolean(KEY_HOME_SHOW_SPENDING_STREAK, customization.showSpendingStreak)
            .putBoolean(KEY_HOME_SHOW_SHORTCUTS, customization.showQuickShortcuts)
            .putString(KEY_HOME_SECTION_ORDER, normalizedOrder.joinToString(","))
            .apply()
    }

    private const val KEY_PINNED_BUDGET_KEYS = "pinned_budget_keys"
    private const val KEY_LAST_LOCAL_BACKUP_TS = "last_local_json_backup_timestamp"
    private const val KEY_HOME_ONBOARDING_COMPLETED = "has_completed_home_onboarding_v1"

    fun hasCompletedHomeOnboarding(context: Context): Boolean {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getBoolean(KEY_HOME_ONBOARDING_COMPLETED, false)
        }.getOrDefault(false)
    }

    fun setHomeOnboardingCompleted(context: Context, completed: Boolean) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_HOME_ONBOARDING_COMPLETED, completed).apply()
        }
    }

    fun loadPinnedBudgetKeys(context: Context): Set<String> {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getStringSet(KEY_PINNED_BUDGET_KEYS, emptySet())?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun savePinnedBudgetKeys(context: Context, keys: Set<String>) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putStringSet(KEY_PINNED_BUDGET_KEYS, keys).apply()
        }
    }

    fun loadLastLocalBackupTimestamp(context: Context): Long {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getLong(KEY_LAST_LOCAL_BACKUP_TS, 0L)
        }.getOrDefault(0L)
    }

    fun saveLastLocalBackupTimestamp(context: Context, timestamp: Long) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putLong(KEY_LAST_LOCAL_BACKUP_TS, timestamp.coerceAtLeast(0L)).apply()
        }
    }

    fun extendedSettingsToJson(state: ExtendedSettingsState): org.json.JSONObject {
        return org.json.JSONObject().apply {
            put("notificationsEnabled", state.notificationsEnabled)
            put("dailyLoggingReminderEnabled", state.dailyLoggingReminderEnabled)
            put("dailyLoggingReminderHour", state.dailyLoggingReminderHour.coerceIn(0, 23))
            put("dailyLoggingReminderMinute", state.dailyLoggingReminderMinute.coerceIn(0, 59))
            put("creditPaymentDueReminderEnabled", state.creditPaymentDueReminderEnabled)
            put("creditPaymentRemindMeOption", state.creditPaymentRemindMeOption)
            put("billReminderHour", state.billReminderHour.coerceIn(0, 23))
            put("billReminderMinute", state.billReminderMinute.coerceIn(0, 59))
            put("overdueAlertsEnabled", state.overdueAlertsEnabled)
            put("goalMilestoneAlertsEnabled", state.goalMilestoneAlertsEnabled)
            put("borrowLendingAlertsEnabled", state.borrowLendingAlertsEnabled)
            put("creditStatementClosingReminderEnabled", state.creditStatementClosingReminderEnabled)
            put("plannedPaymentsSummaryEnabled", state.plannedPaymentsSummaryEnabled)
            put("plannedPaymentsReminderHour", state.plannedPaymentsReminderHour.coerceIn(0, 23))
            put("plannedPaymentsReminderMinute", state.plannedPaymentsReminderMinute.coerceIn(0, 59))
            put("savedDailyLoggingReminderEnabled", state.savedDailyLoggingReminderEnabled)
            put("savedCreditPaymentDueReminderEnabled", state.savedCreditPaymentDueReminderEnabled)
            put("savedOverdueAlertsEnabled", state.savedOverdueAlertsEnabled)
            put("savedGoalMilestoneAlertsEnabled", state.savedGoalMilestoneAlertsEnabled)
            put("savedBorrowLendingAlertsEnabled", state.savedBorrowLendingAlertsEnabled)
            put("savedCreditStatementClosingReminderEnabled", state.savedCreditStatementClosingReminderEnabled)
            put("savedPlannedPaymentsSummaryEnabled", state.savedPlannedPaymentsSummaryEnabled)
            put("enableSubcategories", state.enableSubcategories)
            put("autoOpenAmountKeypad", state.autoOpenAmountKeypad)
            put("defaultWalletId", state.defaultWalletId)
            put("startOfWeek", state.startOfWeek)
            put("useCustomBillingCycle", state.useCustomBillingCycle)
            put("billingCycleStartDay", state.billingCycleStartDay.coerceIn(1, 31))
            put("billingCycleDurationDays", state.billingCycleDurationDays.coerceIn(0, 31))
            put("billingCycleEndDay", state.billingCycleEndDay.coerceIn(0, 31))
            put("useScreenLock", state.useScreenLock)
            put("appLockAutoLockOption", AppLockAutoLockOption.fromKey(state.appLockAutoLockOption).storageKey)
            put("hapticFeedbackEnabled", state.hapticFeedbackEnabled)
            put("appTextScale", state.textScale.coerceIn(0.85f, 1.20f).toDouble())
            put("bankCardDesign", WalletCardDesign.fromKey(state.bankCardDesign, WalletCardDesign.SILK_RIBBON).storageKey)
            put("creditCardDesign", WalletCardDesign.fromKey(state.creditCardDesign, WalletCardDesign.FACETED_GOLD).storageKey)
            put("cashCardDesign", WalletCardDesign.fromKey(state.cashCardDesign, WalletCardDesign.MINIMAL_MATTE).storageKey)
            put("mfsCardDesign", WalletCardDesign.fromKey(state.mfsCardDesign, WalletCardDesign.ORIGAMI_PRISM).storageKey)
        }
    }

    fun extendedSettingsFromJson(
        obj: org.json.JSONObject?,
        fallback: ExtendedSettingsState = ExtendedSettingsState()
    ): ExtendedSettingsState {
        if (obj == null) return fallback
        return runCatching {
            val rawStartOfWeek = obj.optInt("startOfWeek", fallback.startOfWeek)
            val validStartOfWeek = if (rawStartOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) rawStartOfWeek else fallback.startOfWeek
            val notificationsEnabled = obj.optBoolean("notificationsEnabled", fallback.notificationsEnabled)
            val rawDaily = obj.optBoolean("dailyLoggingReminderEnabled", fallback.dailyLoggingReminderEnabled)
            val rawCreditDue = obj.optBoolean("creditPaymentDueReminderEnabled", fallback.creditPaymentDueReminderEnabled)
            val rawOverdue = obj.optBoolean("overdueAlertsEnabled", fallback.overdueAlertsEnabled)
            val rawGoals = obj.optBoolean("goalMilestoneAlertsEnabled", fallback.goalMilestoneAlertsEnabled)
            val rawBorrow = obj.optBoolean("borrowLendingAlertsEnabled", fallback.borrowLendingAlertsEnabled)
            val rawStatement = obj.optBoolean("creditStatementClosingReminderEnabled", fallback.creditStatementClosingReminderEnabled)
            val rawPlanned = obj.optBoolean("plannedPaymentsSummaryEnabled", fallback.plannedPaymentsSummaryEnabled)

            val savedDaily = obj.optBoolean("savedDailyLoggingReminderEnabled", rawDaily)
            val savedCreditDue = obj.optBoolean("savedCreditPaymentDueReminderEnabled", rawCreditDue)
            val savedOverdue = obj.optBoolean("savedOverdueAlertsEnabled", rawOverdue)
            val savedGoals = obj.optBoolean("savedGoalMilestoneAlertsEnabled", rawGoals)
            val savedBorrow = obj.optBoolean("savedBorrowLendingAlertsEnabled", rawBorrow)
            val savedStatement = obj.optBoolean("savedCreditStatementClosingReminderEnabled", rawStatement)
            val savedPlanned = obj.optBoolean("savedPlannedPaymentsSummaryEnabled", rawPlanned)

            ExtendedSettingsState(
                notificationsEnabled = notificationsEnabled,
                dailyLoggingReminderEnabled = if (notificationsEnabled) rawDaily else false,
                dailyLoggingReminderHour = obj.optInt("dailyLoggingReminderHour", fallback.dailyLoggingReminderHour).coerceIn(0, 23),
                dailyLoggingReminderMinute = obj.optInt("dailyLoggingReminderMinute", fallback.dailyLoggingReminderMinute).coerceIn(0, 59),
                creditPaymentDueReminderEnabled = if (notificationsEnabled) rawCreditDue else false,
                creditPaymentRemindMeOption = CreditPaymentRemindMeOption.fromKey(
                    if (obj.has("creditPaymentRemindMeOption") && !obj.isNull("creditPaymentRemindMeOption")) {
                        obj.optString("creditPaymentRemindMeOption", fallback.creditPaymentRemindMeOption)
                    } else {
                        fallback.creditPaymentRemindMeOption
                    }
                ).storageKey,
                billReminderHour = obj.optInt("billReminderHour", fallback.billReminderHour).coerceIn(0, 23),
                billReminderMinute = obj.optInt("billReminderMinute", fallback.billReminderMinute).coerceIn(0, 59),
                overdueAlertsEnabled = if (notificationsEnabled) rawOverdue else false,
                goalMilestoneAlertsEnabled = if (notificationsEnabled) rawGoals else false,
                borrowLendingAlertsEnabled = if (notificationsEnabled) rawBorrow else false,
                creditStatementClosingReminderEnabled = if (notificationsEnabled) rawStatement else false,
                plannedPaymentsSummaryEnabled = if (notificationsEnabled) rawPlanned else false,
                plannedPaymentsReminderHour = obj.optInt("plannedPaymentsReminderHour", fallback.plannedPaymentsReminderHour).coerceIn(0, 23),
                plannedPaymentsReminderMinute = obj.optInt("plannedPaymentsReminderMinute", fallback.plannedPaymentsReminderMinute).coerceIn(0, 59),
                savedDailyLoggingReminderEnabled = savedDaily,
                savedCreditPaymentDueReminderEnabled = savedCreditDue,
                savedOverdueAlertsEnabled = savedOverdue,
                savedGoalMilestoneAlertsEnabled = savedGoals,
                savedBorrowLendingAlertsEnabled = savedBorrow,
                savedCreditStatementClosingReminderEnabled = savedStatement,
                savedPlannedPaymentsSummaryEnabled = savedPlanned,
                enableSubcategories = obj.optBoolean("enableSubcategories", fallback.enableSubcategories),
                autoOpenAmountKeypad = obj.optBoolean("autoOpenAmountKeypad", fallback.autoOpenAmountKeypad),
                defaultWalletId = if (obj.has("defaultWalletId") && !obj.isNull("defaultWalletId")) {
                    obj.optString("defaultWalletId", fallback.defaultWalletId).trim()
                } else {
                    fallback.defaultWalletId
                },
                startOfWeek = validStartOfWeek,
                useCustomBillingCycle = obj.optBoolean("useCustomBillingCycle", fallback.useCustomBillingCycle),
                billingCycleStartDay = obj.optInt("billingCycleStartDay", fallback.billingCycleStartDay).coerceIn(1, 31),
                billingCycleDurationDays = obj.optInt("billingCycleDurationDays", fallback.billingCycleDurationDays).coerceIn(0, 31),
                billingCycleEndDay = obj.optInt("billingCycleEndDay", fallback.billingCycleEndDay).coerceIn(0, 31),
                useScreenLock = obj.optBoolean("useScreenLock", fallback.useScreenLock),
                appLockAutoLockOption = AppLockAutoLockOption.fromKey(
                    if (obj.has("appLockAutoLockOption") && !obj.isNull("appLockAutoLockOption")) {
                        obj.optString("appLockAutoLockOption", fallback.appLockAutoLockOption)
                    } else {
                        fallback.appLockAutoLockOption
                    }
                ).storageKey,
                hasAppLockPin = fallback.hasAppLockPin,
                hasSecurityQuestions = fallback.hasSecurityQuestions,
                hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", fallback.hapticFeedbackEnabled),
                textScale = obj.optDouble("appTextScale", fallback.textScale.toDouble()).toFloat().coerceIn(0.85f, 1.20f),
                bankCardDesign = WalletCardDesign.fromKey(
                    if (obj.has("bankCardDesign") && !obj.isNull("bankCardDesign")) {
                        obj.optString("bankCardDesign", fallback.bankCardDesign)
                    } else {
                        fallback.bankCardDesign
                    },
                    WalletCardDesign.SILK_RIBBON
                ).storageKey,
                creditCardDesign = WalletCardDesign.fromKey(
                    if (obj.has("creditCardDesign") && !obj.isNull("creditCardDesign")) {
                        obj.optString("creditCardDesign", fallback.creditCardDesign)
                    } else {
                        fallback.creditCardDesign
                    },
                    WalletCardDesign.FACETED_GOLD
                ).storageKey,
                cashCardDesign = WalletCardDesign.fromKey(
                    if (obj.has("cashCardDesign") && !obj.isNull("cashCardDesign")) {
                        obj.optString("cashCardDesign", fallback.cashCardDesign)
                    } else {
                        fallback.cashCardDesign
                    },
                    WalletCardDesign.MINIMAL_MATTE
                ).storageKey,
                mfsCardDesign = WalletCardDesign.fromKey(
                    if (obj.has("mfsCardDesign") && !obj.isNull("mfsCardDesign")) {
                        obj.optString("mfsCardDesign", fallback.mfsCardDesign)
                    } else {
                        fallback.mfsCardDesign
                    },
                    WalletCardDesign.ORIGAMI_PRISM
                ).storageKey
            )
        }.getOrDefault(fallback)
    }

    fun homeCustomizationToJson(customization: HomeCustomization): org.json.JSONObject {
        val normalizedOrder = normalizeHomeSectionOrder(customization.sectionOrder)
        return org.json.JSONObject().apply {
            put("cardStyle", customization.cardStyle.name)
            put("balanceCardStyle", customization.balanceCardStyle.name)
            put("showBudgetProgress", customization.showBudgetProgress)
            put("showUpcomingBills", customization.showUpcomingBills)
            put("showRecentActivity", customization.showRecentActivity)
            put("showSavingsGoals", customization.showSavingsGoals)
            put("showFinancialHealth", customization.showFinancialHealth)
            put("showSmartInsights", customization.showSmartInsights)
            put("showTopSpending", customization.showTopSpending)
            put("showSpendingByDay", customization.showSpendingByDay)
            put("showSpendingStreak", customization.showSpendingStreak)
            put("showQuickShortcuts", customization.showQuickShortcuts)
            put("sectionOrder", org.json.JSONArray(normalizedOrder))
        }
    }

    fun homeCustomizationFromJson(
        obj: org.json.JSONObject?,
        fallback: HomeCustomization = HomeCustomization()
    ): HomeCustomization {
        if (obj == null) return fallback
        return runCatching {
            val cardStyle = obj.optString("cardStyle", fallback.cardStyle.name)
                .let { raw -> HomeCardStyle.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } }
                ?: fallback.cardStyle
            val balanceCardStyle = obj.optString("balanceCardStyle", fallback.balanceCardStyle.name)
                .let { raw -> BalanceCardStyle.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } }
                ?: fallback.balanceCardStyle
            val orderArr = obj.optJSONArray("sectionOrder")
            val parsedOrder = if (orderArr != null && orderArr.length() > 0) {
                buildList {
                    for (i in 0 until orderArr.length()) {
                        val entry = orderArr.optString(i, "").trim()
                        if (entry.isNotEmpty()) add(entry)
                    }
                }
            } else {
                val csv = obj.optString("sectionOrder", "").trim()
                if (csv.isNotEmpty()) csv.split(",").map { it.trim() }.filter { it.isNotEmpty() } else fallback.sectionOrder
            }
            HomeCustomization(
                cardStyle = cardStyle,
                balanceCardStyle = balanceCardStyle,
                showBudgetProgress = obj.optBoolean("showBudgetProgress", fallback.showBudgetProgress),
                showUpcomingBills = obj.optBoolean("showUpcomingBills", fallback.showUpcomingBills),
                showRecentActivity = obj.optBoolean("showRecentActivity", fallback.showRecentActivity),
                showSavingsGoals = obj.optBoolean("showSavingsGoals", fallback.showSavingsGoals),
                showFinancialHealth = obj.optBoolean("showFinancialHealth", fallback.showFinancialHealth),
                showSmartInsights = obj.optBoolean("showSmartInsights", fallback.showSmartInsights),
                showTopSpending = obj.optBoolean("showTopSpending", fallback.showTopSpending),
                showSpendingByDay = obj.optBoolean("showSpendingByDay", fallback.showSpendingByDay),
                showSpendingStreak = obj.optBoolean("showSpendingStreak", fallback.showSpendingStreak),
                showQuickShortcuts = obj.optBoolean("showQuickShortcuts", fallback.showQuickShortcuts),
                sectionOrder = normalizeHomeSectionOrder(parsedOrder)
            )
        }.getOrDefault(fallback)
    }

    private const val KEY_SAVINGS_GOAL_CONTRIBUTIONS = "savings_goal_contributions_json"

    fun loadSavingsGoalContributions(context: Context): List<com.example.data.local.entity.SavingsGoalContribution> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SAVINGS_GOAL_CONTRIBUTIONS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            val result = mutableListOf<com.example.data.local.entity.SavingsGoalContribution>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val goalId = obj.optString("goalId", "").trim()
                val amount = obj.optDouble("amount", 0.0)
                if (id.isNotEmpty() && goalId.isNotEmpty() && amount > 0.0) {
                    result.add(
                        com.example.data.local.entity.SavingsGoalContribution(
                            id = id,
                            goalId = goalId,
                            amount = amount,
                            isWithdrawal = obj.optBoolean("isWithdrawal", false),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            note = obj.optString("note", ""),
                            walletId = obj.optString("walletId", ""),
                            walletName = obj.optString("walletName", "")
                        )
                    )
                }
            }
            result.sortedByDescending { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSavingsGoalContributions(
        context: Context,
        entries: List<com.example.data.local.entity.SavingsGoalContribution>
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = org.json.JSONArray()
        entries.forEach { entry ->
            val obj = org.json.JSONObject().apply {
                put("id", entry.id)
                put("goalId", entry.goalId)
                put("amount", entry.amount)
                put("isWithdrawal", entry.isWithdrawal)
                put("timestamp", entry.timestamp)
                put("note", entry.note)
                put("walletId", entry.walletId)
                put("walletName", entry.walletName)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SAVINGS_GOAL_CONTRIBUTIONS, array.toString()).apply()
    }

    private const val KEY_RECURRING_COMMITMENT_RULES = "recurring_commitment_rules_json"

    fun loadRecurringRules(context: Context): List<com.example.ui.screens.plan.RecurringCommitmentRule> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECURRING_COMMITMENT_RULES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            val result = mutableListOf<com.example.ui.screens.plan.RecurringCommitmentRule>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val title = obj.optString("title", "").trim()
                val amount = obj.optDouble("amount", 0.0)
                if (id.isNotEmpty() && title.isNotEmpty() && amount > 0.0) {
                    val type = runCatching {
                        com.example.data.model.TransactionType.valueOf(obj.optString("type", "EXPENSE"))
                    }.getOrDefault(com.example.data.model.TransactionType.EXPENSE)
                    result.add(
                        com.example.ui.screens.plan.RecurringCommitmentRule(
                            id = id,
                            title = title,
                            amount = amount,
                            type = type,
                            category = obj.optString("category", "Rent & Utilities"),
                            subcategory = obj.optString("subcategory", ""),
                            accountId = obj.optString("accountId", ""),
                            dayOfMonth = obj.optInt("dayOfMonth", 1).coerceIn(1, 31),
                            notes = obj.optString("notes", ""),
                            linkedDpsAccountId = obj.optString("linkedDpsAccountId", ""),
                            linkedDpsInstrumentId = obj.optString("linkedDpsInstrumentId", "")
                        )
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecurringRules(
        context: Context,
        rules: List<com.example.ui.screens.plan.RecurringCommitmentRule>
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = org.json.JSONArray()
        rules.forEach { rule ->
            val obj = org.json.JSONObject().apply {
                put("id", rule.id)
                put("title", rule.title)
                put("amount", rule.amount)
                put("type", rule.type.name)
                put("category", rule.category)
                put("subcategory", rule.subcategory)
                put("accountId", rule.accountId)
                put("dayOfMonth", rule.dayOfMonth)
                put("notes", rule.notes)
                put("linkedDpsAccountId", rule.linkedDpsAccountId)
                put("linkedDpsInstrumentId", rule.linkedDpsInstrumentId)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_RECURRING_COMMITMENT_RULES, array.toString()).apply()
    }

    private const val KEY_SAVINGS_INSTRUMENTS = "savings_instruments_json"
    private const val KEY_SAVINGS_INSTRUMENT_ENTRIES = "savings_instrument_entries_json"

    fun loadSavingsInstruments(context: Context): List<com.example.data.model.SavingsInstrument> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SAVINGS_INSTRUMENTS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            val result = mutableListOf<com.example.data.model.SavingsInstrument>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val title = obj.optString("title", "").trim()
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    val instrumentType = runCatching {
                        com.example.data.model.SavingsInstrumentType.valueOf(obj.optString("instrumentType", "DPS"))
                    }.getOrDefault(com.example.data.model.SavingsInstrumentType.DPS)
                    val providerType = runCatching {
                        com.example.data.model.SavingsProviderType.valueOf(obj.optString("providerType", "BANK"))
                    }.getOrDefault(com.example.data.model.SavingsProviderType.BANK)
                    val rawMaturityMillis = obj.optLong("maturityDateMillis", 0L)
                    val rawNextDueMillis = obj.optLong("nextDueDateMillis", 0L)
                    result.add(
                        com.example.data.model.SavingsInstrument(
                            id = id,
                            title = title,
                            instrumentType = instrumentType,
                            providerType = providerType,
                            providerName = obj.optString("providerName", ""),
                            accountNumberLast4 = obj.optString("accountNumberLast4", ""),
                            installmentAmount = obj.optDouble("installmentAmount", 0.0).coerceAtLeast(0.0),
                            depositedAmount = obj.optDouble("depositedAmount", 0.0).coerceAtLeast(0.0),
                            totalAmount = obj.optDouble("totalAmount", 0.0).coerceAtLeast(0.0),
                            tenureMonths = obj.optInt("tenureMonths", 0).coerceAtLeast(0),
                            paidInstallments = obj.optInt("paidInstallments", 0).coerceAtLeast(0),
                            nextDueDateMillis = rawNextDueMillis.takeIf { it > 0L },
                            interestRate = obj.optDouble("interestRate", 0.0).coerceAtLeast(0.0),
                            maturityDateMillis = rawMaturityMillis.takeIf { it > 0L },
                            maturityDateStr = obj.optString("maturityDateStr", ""),
                            colorHex = obj.optString("colorHex", ""),
                            notes = obj.optString("notes", ""),
                            includeInTotal = obj.optBoolean("includeInTotal", true),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            result.sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSavingsInstruments(
        context: Context,
        items: List<com.example.data.model.SavingsInstrument>
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = org.json.JSONArray()
        items.forEach { item ->
            val obj = org.json.JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("instrumentType", item.instrumentType.name)
                put("providerType", item.providerType.name)
                put("providerName", item.providerName)
                put("accountNumberLast4", item.accountNumberLast4)
                put("installmentAmount", item.installmentAmount)
                put("depositedAmount", item.depositedAmount)
                put("totalAmount", item.totalAmount)
                put("tenureMonths", item.tenureMonths)
                put("paidInstallments", item.paidInstallments)
                put("nextDueDateMillis", item.nextDueDateMillis ?: 0L)
                put("interestRate", item.interestRate)
                put("maturityDateMillis", item.maturityDateMillis ?: 0L)
                put("maturityDateStr", item.maturityDateStr)
                put("colorHex", item.colorHex)
                put("notes", item.notes)
                put("includeInTotal", item.includeInTotal)
                put("createdAt", item.createdAt)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SAVINGS_INSTRUMENTS, array.toString()).apply()
    }

    fun loadSavingsInstrumentEntries(context: Context): List<com.example.data.model.SavingsInstrumentEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SAVINGS_INSTRUMENT_ENTRIES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(raw)
            val result = mutableListOf<com.example.data.model.SavingsInstrumentEntry>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val instrumentId = obj.optString("instrumentId", "").trim()
                val amount = obj.optDouble("amount", 0.0)
                if (id.isNotEmpty() && instrumentId.isNotEmpty() && amount > 0.0) {
                    result.add(
                        com.example.data.model.SavingsInstrumentEntry(
                            id = id,
                            instrumentId = instrumentId,
                            amount = amount,
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            note = obj.optString("note", ""),
                            walletId = obj.optString("walletId", ""),
                            walletName = obj.optString("walletName", "")
                        )
                    )
                }
            }
            result.sortedByDescending { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSavingsInstrumentEntries(
        context: Context,
        entries: List<com.example.data.model.SavingsInstrumentEntry>
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = org.json.JSONArray()
        entries.forEach { entry ->
            val obj = org.json.JSONObject().apply {
                put("id", entry.id)
                put("instrumentId", entry.instrumentId)
                put("amount", entry.amount)
                put("timestamp", entry.timestamp)
                put("note", entry.note)
                put("walletId", entry.walletId)
                put("walletName", entry.walletName)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_SAVINGS_INSTRUMENT_ENTRIES, array.toString()).apply()
    }
}

enum class CategorySortType {
    DEFAULT,
    CUSTOM,
    MOST_USED
}

fun UserSettingsPreferences.loadCategorySortType(context: Context, tabIndex: Int): CategorySortType {
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    val raw = prefs.getString("category_sort_type_tab_$tabIndex", CategorySortType.DEFAULT.name)
    return try {
        CategorySortType.valueOf(raw ?: CategorySortType.DEFAULT.name)
    } catch (_: Exception) {
        CategorySortType.DEFAULT
    }
}

fun UserSettingsPreferences.saveCategorySortType(context: Context, tabIndex: Int, sortType: CategorySortType) {
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    prefs.edit().putString("category_sort_type_tab_$tabIndex", sortType.name).apply()
}

fun UserSettingsPreferences.loadRulePlannerBucketOverrides(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    val raw = prefs.getString("rule_planner_bucket_overrides", null) ?: return emptyMap()
    return try {
        val obj = org.json.JSONObject(raw)
        val map = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k, "").trim()
            if (k.isNotBlank() && v.isNotBlank()) {
                map[k] = v
            }
        }
        map
    } catch (_: Exception) {
        emptyMap()
    }
}

fun UserSettingsPreferences.saveRulePlannerBucketOverrides(context: Context, overrides: Map<String, String>) {
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    val obj = org.json.JSONObject()
    overrides.forEach { (k, v) ->
        if (k.isNotBlank() && v.isNotBlank()) {
            obj.put(k, v)
        }
    }
    prefs.edit().putString("rule_planner_bucket_overrides", obj.toString()).apply()
}

fun UserSettingsPreferences.loadRulePlannerRatio(context: Context): Triple<Int, Int, Int> {
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    val needs = prefs.getInt("rule_planner_needs_pct", 50)
    val wants = prefs.getInt("rule_planner_wants_pct", 30)
    val savings = prefs.getInt("rule_planner_savings_pct", 20)
    return if (needs >= 0 && wants >= 0 && savings >= 0 && needs + wants + savings == 100) {
        Triple(needs, wants, savings)
    } else {
        Triple(50, 30, 20)
    }
}

fun UserSettingsPreferences.saveRulePlannerRatio(context: Context, needs: Int, wants: Int, savings: Int) {
    if (needs < 0 || wants < 0 || savings < 0 || needs + wants + savings != 100) return
    val prefs = context.getSharedPreferences("hishab_pati_extended_settings", Context.MODE_PRIVATE)
    prefs.edit()
        .putInt("rule_planner_needs_pct", needs)
        .putInt("rule_planner_wants_pct", wants)
        .putInt("rule_planner_savings_pct", savings)
        .apply()
}





