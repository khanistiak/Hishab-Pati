package com.example.data.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class ChangelogSource {
    GITHUB,
    LOCAL_FALLBACK
}

enum class ChangelogCategory {
    NEW,
    IMPROVED,
    FIXED,
    GENERAL
}

data class CategorizedChangelog(
    val newItems: List<String> = emptyList(),
    val improvedItems: List<String> = emptyList(),
    val fixedItems: List<String> = emptyList(),
    val generalItems: List<String> = emptyList()
) {
    val isEmpty: Boolean
        get() = newItems.isEmpty() && improvedItems.isEmpty() && fixedItems.isEmpty() && generalItems.isEmpty()

    fun flattened(): List<String> = newItems + improvedItems + fixedItems + generalItems
}

data class ReleaseNoteEntry(
    val version: String,
    val titleEn: String,
    val titleBn: String,
    val dateEn: String,
    val dateBn: String,
    val isLatest: Boolean = false,
    val isCurrentInstalled: Boolean = false,
    val highlightsEn: List<String> = emptyList(),
    val highlightsBn: List<String> = emptyList(),
    val newEn: List<String> = emptyList(),
    val improvedEn: List<String> = emptyList(),
    val fixedEn: List<String> = emptyList(),
    val generalEn: List<String> = emptyList(),
    val newBn: List<String> = emptyList(),
    val improvedBn: List<String> = emptyList(),
    val fixedBn: List<String> = emptyList(),
    val generalBn: List<String> = emptyList(),
    val source: ChangelogSource = ChangelogSource.LOCAL_FALLBACK
) {
    fun titleFor(isBangla: Boolean): String {
        val candidate = (if (isBangla) titleBn else titleEn).trim()
        val matches = if (isBangla) {
            ChangelogExtractor.containsBengaliScript(candidate)
        } else {
            candidate.isNotBlank() && !ChangelogExtractor.containsBengaliScript(candidate)
        }
        return if (matches) candidate else ChangelogExtractor.defaultReleaseTitle(version, isBangla)
    }

    fun isFallbackOnly(isBangla: Boolean): Boolean {
        val categorized = categorizedFor(isBangla)
        val flattened = categorized.flattened()
        if (flattened.isEmpty()) return true
        val fallback = ChangelogExtractor.fallbackHighlights(isBangla)
        return flattened.size == fallback.size &&
            flattened.zip(fallback).all { (a, b) -> a.equals(b, ignoreCase = true) }
    }

    fun categorizedFor(isBangla: Boolean): CategorizedChangelog {
        val newList = if (isBangla) newBn else newEn
        val improvedList = if (isBangla) improvedBn else improvedEn
        val fixedList = if (isBangla) fixedBn else fixedEn
        val generalList = if (isBangla) generalBn else generalEn
        val raw = if (newList.isNotEmpty() || improvedList.isNotEmpty() || fixedList.isNotEmpty() || generalList.isNotEmpty()) {
            CategorizedChangelog(
                newItems = newList,
                improvedItems = improvedList,
                fixedItems = fixedList,
                generalItems = generalList
            )
        } else {
            val rawHighlights = if (isBangla) highlightsBn else highlightsEn
            ChangelogExtractor.categorizeBullets(rawHighlights)
        }
        return ChangelogExtractor.filterForLanguage(raw, isBangla = isBangla)
    }
}

data class WhatsNewUiState(
    val releases: List<ReleaseNoteEntry> = LocalBundledChangelog.entries(BuildConfig.VERSION_NAME),
    val source: ChangelogSource = ChangelogSource.LOCAL_FALLBACK,
    val isLoading: Boolean = false,
    val hasLoadedRemote: Boolean = false,
    val loadedForVersion: String = WhatsNewRepository.resolveEffectiveInstalledVersion(BuildConfig.VERSION_NAME)
)

object LocalBundledChangelog {

    fun entries(installedVersion: String = BuildConfig.VERSION_NAME): List<ReleaseNoteEntry> {
        val normalizedInstalled = WhatsNewRepository.resolveEffectiveInstalledVersion(installedVersion)
        val base = rawEntries().toMutableList()
        val hasInstalled = base.any {
            GitHubUpdateManager.normalizeVersionTag(it.version)
                .equals(normalizedInstalled, ignoreCase = true)
        }
        if (!hasInstalled && GitHubUpdateManager.parseVersionComponents(normalizedInstalled) != null) {
            base.add(0, synthesizeCurrentBuildEntry(normalizedInstalled))
        }
        return WhatsNewRepository.sortAndMarkReleases(base, normalizedInstalled)
    }

    fun synthesizeCurrentBuildEntry(version: String): ReleaseNoteEntry {
        val normalized = GitHubUpdateManager.normalizeVersionTag(version)
            .ifBlank { BuildConfig.VERSION_NAME }
        val summaryEn = "You are running v$normalized with the latest polish, UI refinements, and stability improvements."
        val summaryBn = "আপনি সর্বশেষ ডিজাইন উন্নতি ও স্থিতিশীলতাসহ v$normalized সংস্করণ ব্যবহার করছেন।"
        return ReleaseNoteEntry(
            version = normalized,
            titleEn = "Current Build",
            titleBn = "বর্তমান সংস্করণ",
            dateEn = "Current Release",
            dateBn = "বর্তমান সংস্করণ",
            isLatest = true,
            isCurrentInstalled = true,
            highlightsEn = listOf(summaryEn),
            highlightsBn = listOf(summaryBn),
            generalEn = listOf(summaryEn),
            generalBn = listOf(summaryBn),
            source = ChangelogSource.LOCAL_FALLBACK
        )
    }

    fun findByVersion(version: String): ReleaseNoteEntry? {
        val target = GitHubUpdateManager.normalizeVersionTag(version)
        if (target.isBlank()) return null
        return rawEntries().firstOrNull {
            GitHubUpdateManager.normalizeVersionTag(it.version).equals(target, ignoreCase = true)
        }
    }

    private fun bundledEntry(
        version: String,
        titleEn: String,
        titleBn: String,
        dateEn: String,
        dateBn: String,
        isLatest: Boolean = false,
        newEn: List<String> = emptyList(),
        improvedEn: List<String> = emptyList(),
        fixedEn: List<String> = emptyList(),
        newBn: List<String> = emptyList(),
        improvedBn: List<String> = emptyList(),
        fixedBn: List<String> = emptyList()
    ): ReleaseNoteEntry = ReleaseNoteEntry(
        version = version,
        titleEn = titleEn,
        titleBn = titleBn,
        dateEn = dateEn,
        dateBn = dateBn,
        isLatest = isLatest,
        highlightsEn = newEn + improvedEn + fixedEn,
        highlightsBn = newBn + improvedBn + fixedBn,
        newEn = newEn,
        improvedEn = improvedEn,
        fixedEn = fixedEn,
        newBn = newBn,
        improvedBn = improvedBn,
        fixedBn = fixedBn,
        source = ChangelogSource.LOCAL_FALLBACK
    )

    private fun rawEntries(): List<ReleaseNoteEntry> = listOf(
        bundledEntry(
            version = "3.1.5",
            titleEn = "Visual Polish, Pinned Card Preview & Split Receipts",
            titleBn = "ভিজ্যুয়াল পলিশ, পিনড কার্ড প্রিভিউ ও স্প্লিট রসিদ",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            newEn = listOf(
                "Redesigned Counterparty Split Summary PNG receipt with active-language rendering and clean rounded clipping"
            ),
            improvedEn = listOf(
                "Unified flat circular pastel icon badges across Settings, Liquid Glass, Notification Manager, Customise home, and App lock",
                "Refined Edit account with a full-size pinned live card preview, compact color swatches, and cleaner segmented controls",
                "Enriched New savings goal, Add Savings, and Withdraw Funds sheets with circular icon badges and live balance impact previews",
                "Unified slider tracks and centered drag thumbs across all Liquid Glass controls"
            ),
            fixedEn = listOf(
                "Ensured What's new always ranks the highest semantic version as Latest Release, even before remote release notes are published"
            ),
            newBn = listOf(
                "সক্রিয় ভাষা রেন্ডারিং ও ক্লিন রাউন্ডেড ক্লিপিংসহ নতুন করে সাজানো Counterparty Split Summary PNG রসিদ"
            ),
            improvedBn = listOf(
                "Settings, Liquid Glass, Notification Manager, Customise home ও App lock জুড়ে অভিন্ন ফ্ল্যাট বৃত্তাকার প্যাস্টেল আইকন ব্যাজ",
                "পূর্ণ-আকারের পিনড লাইভ কার্ড প্রিভিউ, কমপ্যাক্ট কালার সোয়াচ ও পরিচ্ছন্ন সেগমেন্ট কন্ট্রোলসহ Edit account উন্নতি",
                "বৃত্তাকার আইকন ব্যাজ ও লাইভ ব্যালেন্স প্রিভিউসহ New savings goal, Add Savings ও Withdraw Funds শিট",
                "সকল Liquid Glass কন্ট্রোলে অভিন্ন স্লাইডার ট্র্যাক ও সেন্টারড ড্র্যাগ থাম্ব"
            ),
            fixedBn = listOf(
                "রিমোট রিলিজ নোট প্রকাশের আগেও What's new-তে সর্বদা সর্বোচ্চ সংস্করণকে Latest Release হিসেবে দেখানো নিশ্চিত করা হয়েছে"
            )
        ),
        bundledEntry(
            version = "3.1.3",
            titleEn = "New Card Designs, Colors & Cleaner Layout",
            titleBn = "নতুন কার্ড ডিজাইন, রঙ ও পরিচ্ছন্ন লেআউট",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            newEn = listOf(
                "Added 6 new card designs: Neon Prism, Terracotta Wave, Carbon Weave, Aurora Mist, Bronze Dunes, and Indigo Grid",
                "Added 7 Wallet Color swatches: Imperial Gold, Amber Bronze, Obsidian Charcoal, Tangerine Blaze, Sapphire Cobalt, Pearl Silver, and Bronze Copper"
            ),
            improvedEn = listOf(
                "Single-page responsive Card design screen with live preview, 4 visible designs, and horizontal scrolling",
                "Moved the card chip to right-middle on large wallet cards while keeping the NFC icon in the top-right corner",
                "Simplified Add/Edit Budget (monthly by default, removed Recurrence & optional Description) with circular category and supporting icon badges"
            ),
            fixedEn = listOf(
                "Balanced MFS provider logo sizing (including bKash) with clean fit and no white border or extra backing",
                "Removed extra logos from mini card thumbnails, left-aligned all marks, and removed circle/square backdrops and shadows behind ৳ and MFS marks",
                "Removed the duplicate All Providers chip next to Pathao Pay on the Edit account screen",
                "Removed legacy card designs: Rickshaw Folk Art, Royal Bengal, Kantaji Terracotta, Twin Arc, Aurora, and Soft Linen"
            ),
            newBn = listOf(
                "৬টি নতুন কার্ড ডিজাইন যোগ হয়েছে: Neon Prism, Terracotta Wave, Carbon Weave, Aurora Mist, Bronze Dunes ও Indigo Grid",
                "৭টি নতুন Wallet Color রঙ যোগ হয়েছে: Imperial Gold, Amber Bronze, Obsidian Charcoal, Tangerine Blaze, Sapphire Cobalt, Pearl Silver ও Bronze Copper"
            ),
            improvedBn = listOf(
                "লাইভ প্রিভিউ, একসাথে ৪টি ডিজাইন ও অনুভূমিক স্ক্রলসহ সিঙ্গেল-পেজ রেসপনসিভ কার্ড ডিজাইন স্ক্রিন",
                "বড় ওয়ালেট কার্ডে NFC আইকন ওপরের ডান কোণায় রেখে চিপ আইকন ডান-মাঝখানে সরানো হয়েছে",
                "মাসিক ডিফল্টসহ Add/Edit Budget সহজ করা হয়েছে (Recurrence ও ঐচ্ছিক Description সরিয়ে বৃত্তাকার ক্যাটাগরি আইকন ব্যাজ)"
            ),
            fixedBn = listOf(
                "সাদা বর্ডার বা বাড়তি ব্যাকিং ছাড়াই bKash সহ সব MFS প্রোভাইডার লোগোর সমান আকার ও ক্লিন ফিট",
                "মিনি কার্ড থাম্বনেইল থেকে বাড়তি লোগো সরিয়ে সব মার্ক বাঁ-পাশে এবং ৳ ও MFS মার্কের পেছনের বৃত্ত/বর্গ ব্যাকগ্রাউন্ড ও শ্যাডো সরানো হয়েছে",
                "Edit account স্ক্রিনে Pathao Pay-এর পাশে ডুপ্লিকেট All Providers চিপ সরানো হয়েছে",
                "পুরোনো কার্ড ডিজাইনগুলো সরানো হয়েছে: Rickshaw Folk Art, Royal Bengal, Kantaji Terracotta, Twin Arc, Aurora ও Soft Linen"
            )
        ),
        bundledEntry(
            version = "3.1.2",
            titleEn = "Maintenance & Polish",
            titleBn = "রক্ষণাবেক্ষণ ও উন্নতি",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            improvedEn = listOf(
                "Minor stability and interface refinements"
            ),
            improvedBn = listOf(
                "ক্ষুদ্র স্থিতিশীলতা ও ইন্টারফেস উন্নতি"
            )
        ),
        bundledEntry(
            version = "3.1.1",
            titleEn = "App Lock Security, Bento UI & Widgets",
            titleBn = "অ্যাপ লক সুরক্ষা, বেন্টো ইউআই ও উইজেট",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            newEn = listOf(
                "AES-256 GCM Keystore encryption for PINs and security questions with Forgot PIN recovery",
                "Omani Rial (OMR) currency support and FCM app_updates routing"
            ),
            improvedEn = listOf(
                "Automatic fingerprint prompt on lock screen with minimal dot indicators and round keypad keys",
                "Simplified Expense, Income, and Transfer forms with unified slide-up sheets and tightened 3D card depth",
                "Unified soft tint strip and left-aligned dotted row separators across 4×2 and 2×2 Home widgets"
            ),
            fixedEn = listOf(
                "Preserved /releases fallback and semantic version checks for reliable in-app updates",
                "Removed leading icons from Total Balance and Spent Today cards for cleaner display"
            ),
            newBn = listOf(
                "পিন ও নিরাপত্তা প্রশ্নের জন্য Android Keystore ভিত্তিক AES-256 GCM এনক্রিপশন ও Forgot PIN রিকভারি",
                "ওমানি রিয়াল (OMR) মুদ্রা সাপোর্ট এবং FCM app_updates রাউটিং"
            ),
            improvedBn = listOf(
                "মিনিমাল ডট ইন্ডিকেটর ও গোলাকার কিপ্যাডসহ লক স্ক্রিনে স্বয়ংক্রিয় ফিঙ্গারপ্রিন্ট প্রম্পট",
                "একীভূত স্লাইড-আপ শিট ও পরিমিত 3D কার্ড ডেপথসহ সহজ Expense, Income ও Transfer ফর্ম",
                "৪×২ ও ২×২ হোম উইজেটে অভিন্ন সফট টিন্ট স্ট্রিপ এবং বাঁ-পাশে তারিখসহ ডটেড বিভাজক"
            ),
            fixedBn = listOf(
                "নির্ভরযোগ্য ইন-অ্যাপ আপডেটের জন্য /releases ফলব্যাক ও সেমান্টিক ভার্সন যাচাই সংরক্ষণ",
                "পরিচ্ছন্ন লেআউটের জন্য Total Balance ও Spent Today কার্ড থেকে অতিরিক্ত আইকন সরানো হয়েছে"
            )
        ),
        bundledEntry(
            version = "3.0.6",
            titleEn = "Smoother Onboarding & Smarter Review",
            titleBn = "মসৃণ অনবোর্ডিং ও স্মার্ট রিভিউ",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            newEn = listOf(
                "Inline subcategory pills on category tap in Review Transaction",
                "Slide-up calculator bottom sheet when editing Review amounts"
            ),
            improvedEn = listOf(
                "Top-to-bottom Home onboarding tour with solid, readable callouts",
                "Silky lag-free tutorial transitions without mid-scroll jumps"
            ),
            fixedEn = listOf(
                "Removed white card shadow around the app icon on the splash screen",
                "Full onboarding callout descriptions wrap cleanly without truncation"
            ),
            newBn = listOf(
                "লেনদেন যাচাইয়ে ক্যাটাগরিতে ট্যাপ করলেই ইনলাইন সাবক্যাটাগরি পিল",
                "রিভিউ পরিমাণ সম্পাদনায় নিচ থেকে স্লাইড-আপ ক্যালকুলেটর শিট"
            ),
            improvedBn = listOf(
                "স্পষ্ট ও সলিড কলআউটসহ ওপর থেকে নিচে সাজানো হোম অনবোর্ডিং ট্যুর",
                "কোনো ঝাঁকুনি ছাড়াই মসৃণ ও দ্রুত টিউটোরিয়াল ধাপ পরিবর্তন"
            ),
            fixedBn = listOf(
                "স্প্ল্যাশ স্ক্রিনে অ্যাপ আইকনের পেছনের সাদা কার্ড শ্যাডো সরানো হয়েছে",
                "অনবোর্ডিং বিবরণ কেটে না গিয়ে সম্পূর্ণ লেখা স্পষ্টভাবে দেখা যাবে"
            )
        ),
        bundledEntry(
            version = "3.0.5",
            titleEn = "Cash Flow Analytics & Insights Polish",
            titleBn = "ক্যাশ ফ্লো অ্যানালিটিক্স ও ইনসাইটস উন্নতি",
            dateEn = "December 2026",
            dateBn = "ডিসেম্বর ২০২৬",
            isLatest = false,
            newEn = listOf(
                "Dedicated Cash Flow Report sheet for period analytics",
                "3M, 6M, and Yearly timeline filters in Insights"
            ),
            improvedEn = listOf(
                "Dynamic theme accents across Insights and What's New",
                "Scrollable What's New dialog with adaptive font scaling"
            ),
            fixedEn = listOf(
                "Auto-scroll keeps Cash Flow actions above the bottom bar",
                "Prevented text clipping on large display and font sizes"
            ),
            newBn = listOf(
                "সময়ভিত্তিক বিশ্লেষণের জন্য ডেডিকেটেড ক্যাশ ফ্লো রিপোর্ট শিট",
                "ইনসাইটসে ৩ মাস, ৬ মাস ও বাৎসরিক টাইমলাইন ফিল্টার"
            ),
            improvedBn = listOf(
                "ইনসাইটস ও নতুন কী আছে স্ক্রিনে ডাইনামিক থিমের রঙ",
                "বড় ফন্ট সাইজেও স্ক্রলযোগ্য নতুন কী আছে ডায়ালগ"
            ),
            fixedBn = listOf(
                "ক্যাশ ফ্লো খুললে বাটন বটম বারের ওপরে রাখতে অটো-স্ক্রল",
                "বড় সিস্টেম ডিসপ্লে ও ফন্ট সাইজে লেখা কেটে যাওয়া সমাধান"
            )
        ),
        bundledEntry(
            version = "3.0.2",
            titleEn = "Home Widget & Smart Updates",
            titleBn = "হোম উইজেট ও স্মার্ট আপডেট",
            dateEn = "November 2026",
            dateBn = "নভেম্বর ২০২৬",
            newEn = listOf(
                "Configurable Home widget with quick entry shortcuts",
                "In-app GitHub update checker with one-tap install"
            ),
            improvedEn = listOf(
                "Widget settings for wallet balance and recent feed"
            ),
            fixedEn = listOf(
                "Widget refresh sync after saving transactions"
            ),
            newBn = listOf(
                "দ্রুত এন্ট্রি শর্টকাটসহ কাস্টমাইজযোগ্য হোম স্ক্রিন উইজেট",
                "অ্যাপের ভেতরেই গিটহাব আপডেট যাচাই ও ইনস্টল সুবিধা"
            ),
            improvedBn = listOf(
                "উইজেটের ওয়ালেট ব্যালেন্স ও লেনদেন নির্বাচনের সেটিংস"
            ),
            fixedBn = listOf(
                "লেনদেন সেভ করার পর উইজেট রিফ্রেশের স্থায়িত্ব উন্নত"
            )
        ),
        bundledEntry(
            version = "3.0.0",
            titleEn = "Liquid Glass UI & Cloud Backup",
            titleBn = "লিকুইড গ্লাস ইউআই ও ক্লাউড ব্যাকআপ",
            dateEn = "October 2026",
            dateBn = "অক্টোবর ২০২৬",
            newEn = listOf(
                "Google Cloud backup with JSON and CSV export",
                "Monthly Recap and built-in Currency Converter"
            ),
            improvedEn = listOf(
                "Frosted glass headers and adaptive theme accents"
            ),
            fixedEn = listOf(
                "Smoother scroll rendering across frosted headers"
            ),
            newBn = listOf(
                "গুগল ক্লাউড ব্যাকআপ এবং JSON ও CSV এক্সপোর্ট",
                "মাসিক রিক্যাপ ও বিল্ট-ইন কারেন্সি কনভার্টার"
            ),
            improvedBn = listOf(
                "ফ্রস্টেড গ্লাস হেডার ও অ্যাডাপ্টিভ থিমের রঙ"
            ),
            fixedBn = listOf(
                "ফ্রস্টেড হেডারের স্ক্রল রেন্ডারিং আরও মসৃণ হয়েছে"
            )
        ),
        bundledEntry(
            version = "2.8.0",
            titleEn = "Budgets, Debts & Voice Entry",
            titleBn = "বাজেট, ঋণ ও ভয়েস এন্ট্রি",
            dateEn = "August 2026",
            dateBn = "আগস্ট ২০২৬",
            newEn = listOf(
                "Category budgets, debt tracking, and savings goals",
                "Bangla-English voice entry and smart bill reminders"
            ),
            improvedEn = listOf(
                "Custom category icons and faster entry sheets"
            ),
            fixedEn = listOf(
                "Stronger screen lock check before viewing balances"
            ),
            newBn = listOf(
                "ক্যাটাগরি বাজেট, দেনা-পাওনা হিসাব ও সঞ্চয় লক্ষ্য",
                "বাংলা-ইংরেজি ভয়েস এন্ট্রি ও স্মার্ট বিল রিমাইন্ডার"
            ),
            improvedBn = listOf(
                "কাস্টম ক্যাটাগরি আইকন ও দ্রুততর এন্ট্রি শিট"
            ),
            fixedBn = listOf(
                "ব্যালেন্স দেখার আগে স্ক্রিন লক সুরক্ষা আরও জোরদার হয়েছে"
            )
        )
    )
}

object ChangelogExtractor {

    private const val MAX_BULLET_CHARS = 96
    private const val MAX_BULLETS_PER_RELEASE = 12
    private const val MAX_BULLETS_PER_SECTION = 5

    private enum class SectionMode {
        NONE,
        CHANGES,
        IGNORED
    }

    private enum class SectionHint {
        GENERAL,
        ADDED,
        IMPROVED,
        FIXED,
        UPDATED,
        SECURITY,
        REMOVED
    }

    private val HTML_COMMENT_REGEX = Regex("<!--.*?-->", setOf(RegexOption.DOT_MATCHES_ALL))
    private val FENCED_CODE_BLOCK_REGEX = Regex("(?s)(```|~~~).*?\\1")
    private val DETAILS_BLOCK_REGEX = Regex("(?is)<details\\b[^>]*>.*?</details>")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val ATX_HEADING_REGEX = Regex("^#{1,6}\\s+(.+)$")
    private val BOLD_HEADING_REGEX = Regex("^(\\*\\*|__)([^*_]+?)\\1:?\\s*$")
    private val COLON_HEADING_REGEX = Regex("^([\\p{L}\\p{N}\\s'’/&+-]{2,42}):\\s*$")
    private val BULLET_PREFIX_REGEX = Regex("^\\s*(?:[-*+•●▪‣]|\\d+[.)])\\s+(?:\\[[xX\\s]]\\s+)?(.+)$")
    private val BLOCKQUOTE_PREFIX_REGEX = Regex("^(?:>\\s*)+")
    private val TABLE_SEPARATOR_REGEX = Regex("^\\|?\\s*:?-{2,}:?(?:\\s*\\|\\s*:?-{2,}:?)+\\s*\\|?$")
    private val HORIZONTAL_RULE_REGEX = Regex("^\\s*(?:[-*_—–]\\s*){3,}$")
    private val MARKDOWN_IMAGE_REGEX = Regex("!\\[[^\\]]*]\\([^)]*\\)")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    private val BARE_URL_REGEX = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
    private val PR_AUTHOR_SUFFIX_REGEX = Regex(
        "(?i)\\s+by\\s+@[\\w-]+(?:\\s+in\\s*(?:https?://\\S+|#\\d+)?)?\\s*$"
    )
    private val INLINE_PR_COMMIT_REGEX = Regex(
        "(?i)\\s*(?:\\((?:\\s*#\\d+|\\s*[0-9a-f]{7,40}\\s*)\\)|\\[\\s*#\\d+\\s*]|(?:^|\\s)#\\d+\\b)"
    )
    private val TRAILING_PR_COMMIT_REGEX = Regex(
        "(?i)\\s*(?:\\((?:#\\d+|[0-9a-f]{7,40})\\)|\\[#\\d+]|#\\d+)\\s*$"
    )
    private val LONG_HEX_HASH_REGEX = Regex("\\b[0-9a-fA-F]{32,128}\\b")
    private val PAREN_SOURCE_FILE_REGEX = Regex(
        "\\([^)]*\\.(?:kt|java|xml|kts|json|md|gradle|properties|pro|yml|yaml)[^)]*\\)",
        RegexOption.IGNORE_CASE
    )
    private val SOURCE_FILE_PHRASE_REGEX = Regex(
        "(?i)\\b(?:in|across|inside|via|from|on|within|touching|updating|files?)\\s+(?:[A-Za-z0-9_.-]+/)*[A-Za-z0-9_$]+\\.(?:kt|java|xml|kts|json|md|gradle|properties|pro|yml|yaml)(?:\\s*(?:,|/|&|\\band\\b|\\bor\\b)\\s*(?:[A-Za-z0-9_.-]+/)*[A-Za-z0-9_$]+\\.(?:kt|java|xml|kts|json|md|gradle|properties|pro|yml|yaml))*\\s*[,;:]?\\s*"
    )
    private val SOURCE_FILE_PATH_REGEX = Regex(
        "(?<![A-Za-z0-9_])(?:[A-Za-z0-9_.-]+/)*[A-Za-z0-9_$]+\\.(?:kt|java|xml|kts|json|md|gradle|properties|pro|yml|yaml|png|jpg|jpeg|webp)\\b",
        RegexOption.IGNORE_CASE
    )
    private val CODE_SYMBOL_CALL_REGEX = Regex("\\b[A-Za-z_][A-Za-z0-9_]*\\(\\)")
    private val LEADING_GENERIC_TAG_REGEX = Regex(
        "(?i)^(?:feat|feature|new|add|added|improve|improved|improvement|perf|polish|update|updated|fix|fixed|bugfix|resolved|refactor|chore|ui|ux)\\s*(?:\\([^)]*\\))?\\s*[:\\-–—]\\s*"
    )
    private val CHAINED_CLAUSE_SPLIT_REGEX = Regex(
        "(?i)(?:,\\s+(?:and|plus|while|which|where|so|ensuring|allowing|keeping|making|including)|\\s+(?:plus|along\\s+with|as\\s+well\\s+as|instead\\s+of|rather\\s+than|so\\s+that|in\\s+order\\s+to|tailored\\s+to|without\\s+losing))\\s+"
    )
    private val SECONDARY_MODIFIER_REGEX = Regex(
        "(?i)\\s+(?:with|featuring|showing|displaying|including|across|inside|while|when|via)\\s+"
    )
    private val LONG_CLAUSE_FALLBACK_REGEX = Regex(
        "(?i)\\s+(?:that|so|to|for|from|before|after|without|instead)\\s+"
    )
    private val TRAILING_DANGLING_CONNECTOR_REGEX = Regex(
        "(?i)(?:\\s+(?:in|on|at|to|for|of|with|via|from|across|inside|into|between|through|using|and|or|plus|&)|[,;:\\-–—/])+$"
    )
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?।])\\s+")
    private val VERSION_ONLY_REGEX = Regex("(?i)^(?:hishab\\s*pati\\s*)?(?:release\\s*)?v?\\d+(?:\\.\\d+){0,2}$")
    private val LEADING_VERSION_PREFIX_REGEX = Regex(
        "(?i)^(?:hishab\\s*pati\\s*[-—:·]?\\s*)?(?:release\\s+)?v?\\d+(?:\\.\\d+){0,2}\\s*[-–—:|·]+\\s*"
    )

    private val CHANGE_HEADING_PATTERNS = listOf(
        "what's changed",
        "whats changed",
        "what’s changed",
        "what's new",
        "whats new",
        "what’s new",
        "changelog",
        "change log",
        "changes",
        "release notes",
        "release highlights",
        "highlights",
        "summary of changes",
        "new features",
        "features",
        "added",
        "additions",
        "new",
        "improved",
        "improvements",
        "enhanced",
        "enhancements",
        "refinements",
        "updated",
        "updates",
        "changed",
        "fixed",
        "fixes",
        "bug fixes",
        "bugfixes",
        "resolved",
        "removed",
        "deprecated",
        "breaking changes",
        "security",
        "performance",
        "ui/ux",
        "ui & ux",
        "নতুন কী আছে",
        "পরিবর্তন",
        "নতুন ফিচার",
        "নতুন",
        "উন্নতি",
        "উন্নত",
        "হালনাগাদ",
        "সংশোধন",
        "সমাধান",
        "বাগ ফিক্স",
        "ফিক্স",
        "অন্যান্য",
        "other",
        "others",
        "misc"
    )

    private val IGNORED_HEADING_PATTERNS = listOf(
        "download",
        "downloads",
        "apk",
        "assets",
        "files",
        "artifacts",
        "installation",
        "install",
        "how to install",
        "setup",
        "upgrade",
        "upgrading",
        "getting started",
        "requirements",
        "system requirements",
        "compatibility",
        "checksum",
        "checksums",
        "sha256",
        "sha-256",
        "sha1",
        "sha-1",
        "md5",
        "hash",
        "hashes",
        "verification",
        "verify",
        "signature",
        "signing",
        "disclaimer",
        "disclaimers",
        "important notice",
        "notice",
        "warning",
        "known issues",
        "legal",
        "license",
        "credits",
        "contributors",
        "new contributors",
        "thanks",
        "acknowledgements",
        "support",
        "feedback",
        "contact",
        "links",
        "resources",
        "screenshots",
        "preview",
        "demo",
        "sponsors",
        "donate",
        "build info",
        "build details",
        "release info",
        "release details",
        "release metadata",
        "release summary",
        "app info",
        "metadata",
        "guardrails",
        "guards",
        "constraints",
        "scope",
        "strict scope",
        "preserved",
        "do not change",
        "full changelog",
        "virustotal"
    )

    private val TABLE_HEADER_CELLS = setOf(
        "category", "type", "area", "section", "module", "screen", "component",
        "change", "changes", "details", "detail", "description", "summary",
        "item", "status", "notes", "note", "file", "files", "scope", "tag",
        "বিভাগ", "ধরন", "পরিবর্তন", "বিবরণ", "সারাংশ", "এলাকা"
    )

    private val METADATA_PREFIXES = listOf(
        "release type:",
        "release channel:",
        "release date:",
        "release tag:",
        "app version:",
        "version:",
        "version code:",
        "versioncode:",
        "version name:",
        "versionname:",
        "build:",
        "build type:",
        "build number:",
        "branch:",
        "commit:",
        "tag:",
        "date:",
        "published:",
        "platform:",
        "scope:",
        "guard:",
        "guardrail:",
        "constraint:",
        "strictly scoped",
        "do not ",
        "avoid touching",
        "package name:",
        "application id:",
        "applicationid:",
        "min sdk:",
        "target sdk:",
        "compile sdk:",
        "apk:",
        "apk asset:",
        "apk size:",
        "release asset:",
        "file size:",
        "sha256:",
        "sha-256:",
        "sha1:",
        "md5:",
        "checksum:",
        "download:",
        "compare:",
        "note:",
        "important:",
        "warning:",
        "disclaimer:"
    )

    private val BOILERPLATE_SUBSTRINGS = listOf(
        "full changelog",
        "made their first contribution",
        "made his first contribution",
        "made her first contribution",
        ".apk",
        ".aab",
        ".sha256",
        "sha-256",
        "sha256",
        "sha-1",
        "sha1",
        "md5:",
        "checksum",
        "unknown sources",
        "play protect",
        "virustotal",
        "direct download",
        "download the apk",
        "download apk",
        "download the latest",
        "download below",
        "download from assets",
        "install the apk",
        "tap to install",
        "how to install",
        "signing key",
        "signed with",
        "disclaimer:",
        "all rights reserved",
        "thank you for using",
        "thanks for using",
        "if you encounter any issues",
        "if you face any issues",
        "report issues",
        "file size:",
        "apk size:",
        "version code:",
        "versioncode",
        "versionname",
        "release type",
        "min sdk:",
        "min android:",
        "target sdk:",
        "package name:",
        "application id:",
        "applicationid",
        "androidmanifest",
        "build.gradle",
        "google-services.json",
        "ic_net_unionpay",
        "run manual gradle",
        "preview auto-compile",
        "avoid touching",
        "do not change",
        "strictly scoped",
        "build number:",
        "backup your data before",
        "back up your data before"
    )

    fun fallbackHighlights(isBangla: Boolean): List<String> =
        if (isBangla) {
            listOf("স্থায়িত্ব ও পারফরম্যান্স সংক্রান্ত উন্নতি")
        } else {
            listOf("Stability and performance improvements")
        }

    fun containsBengaliScript(text: String): Boolean {
        return text.any { ch -> ch in '\u0980'..'\u09FF' }
    }

    private fun containsLatinLetter(text: String): Boolean {
        return text.any { ch -> ch in 'a'..'z' || ch in 'A'..'Z' }
    }

    private val BILINGUAL_PAREN_REGEX = Regex("^(.+?)\\s*\\(([^()]{4,})\\)\\s*$")
    private val BILINGUAL_SPLIT_REGEX = Regex("\\s+(?:\\||/|—|–)\\s+")

    /**
     * Splits a single cleaned bullet into optional English and Bengali parts so bilingual
     * markdown lines (e.g. "Added OMR (নতুন কারেন্সি: OMR)" or "Added OMR / নতুন কারেন্সি")
     * never leak mixed scripts into the opposite language.
     */
    private fun splitBilingualBullet(text: String): Pair<String?, String?> {
        val hasBn = containsBengaliScript(text)
        val hasLatin = containsLatinLetter(text)
        if (!hasBn) {
            return if (hasLatin) text to null else null to null
        }

        // Case 1: "English text (বাংলা টেক্সট)" or "বাংলা টেক্সট (English explanation)"
        val parenMatch = BILINGUAL_PAREN_REGEX.matchEntire(text)
        if (parenMatch != null) {
            val outside = parenMatch.groupValues[1].trim()
            val inside = parenMatch.groupValues[2].trim()
            val outHasBn = containsBengaliScript(outside)
            val inHasBn = containsBengaliScript(inside)
            if (!outHasBn && containsLatinLetter(outside) && inHasBn) {
                return outside to inside
            }
            if (outHasBn && !inHasBn && containsLatinLetter(inside)) {
                val isLongTranslation = inside.length >= 22 && inside.contains(' ')
                return if (isLongTranslation) inside to outside else null to text
            }
        }

        // Case 2: "English half | বাংলা half" or "English half / বাংলা half"
        val parts = BILINGUAL_SPLIT_REGEX.split(text).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size == 2) {
            val p0Bn = containsBengaliScript(parts[0])
            val p1Bn = containsBengaliScript(parts[1])
            if (!p0Bn && containsLatinLetter(parts[0]) && p1Bn) {
                return parts[0] to parts[1]
            }
            if (p0Bn && !p1Bn && containsLatinLetter(parts[1])) {
                return parts[1] to parts[0]
            }
        }

        // Pure Bengali (may naturally include brand/currency tokens like OMR, QAR, bKash, PNG)
        return null to text
    }

    /**
     * Strictly filters a [CategorizedChangelog] to the active app language so English mode
     * never renders Bengali bullets and Bangla mode never renders English-only bullets.
     */
    fun filterForLanguage(
        categorized: CategorizedChangelog,
        isBangla: Boolean
    ): CategorizedChangelog {
        fun filterList(items: List<String>): List<String> {
            return items.mapNotNull { raw ->
                val cleaned = sanitizeDisplayBullet(raw)
                if (cleaned.length < 4) return@mapNotNull null
                val (enPart, bnPart) = splitBilingualBullet(cleaned)
                val chosen = if (isBangla) bnPart else enPart
                chosen?.trim()?.takeIf { it.length >= 4 }
            }.distinctBy { it.lowercase(Locale.ROOT) }
        }
        return CategorizedChangelog(
            newItems = filterList(categorized.newItems),
            improvedItems = filterList(categorized.improvedItems),
            fixedItems = filterList(categorized.fixedItems),
            generalItems = filterList(categorized.generalItems)
        )
    }

    fun extractChanges(rawBody: String, isBangla: Boolean = false): List<String> =
        extractCategorizedChanges(rawBody, isBangla = isBangla).flattened()

    fun extractCategorizedChanges(rawBody: String, isBangla: Boolean = false): CategorizedChangelog {
        val (en, bn) = extractCategorizedChangesByLanguage(rawBody)
        return if (isBangla) bn else en
    }

    /**
     * Builds a clean 1–2 line summary for push / system update notifications,
     * e.g. "New: ... · Improved: ... · Fixed: ..." with zero raw Markdown.
     */
    fun formatNotificationSummary(
        rawBody: String,
        isBangla: Boolean,
        maxChars: Int = 150
    ): String {
        val (en, bn) = extractCategorizedChangesByLanguage(rawBody)
        val preferred = if (isBangla) bn else en
        val fallback = if (isBangla) en else bn
        val chosen = if (!preferred.isEmpty) preferred else fallback
        if (chosen.isEmpty) return ""

        val newLabel = if (isBangla) "নতুন" else "New"
        val improvedLabel = if (isBangla) "উন্নত" else "Improved"
        val fixedLabel = if (isBangla) "সংশোধিত" else "Fixed"

        val parts = ArrayList<String>(3)
        chosen.newItems.firstOrNull()?.let { item ->
            val shortItem = condenseText(sanitizeDisplayBullet(item), maxChars = 48)
            if (shortItem.isNotBlank()) parts.add("$newLabel: $shortItem")
        }
        chosen.improvedItems.firstOrNull()?.let { item ->
            val shortItem = condenseText(sanitizeDisplayBullet(item), maxChars = 48)
            if (shortItem.isNotBlank()) parts.add("$improvedLabel: $shortItem")
        }
        chosen.fixedItems.firstOrNull()?.let { item ->
            val shortItem = condenseText(sanitizeDisplayBullet(item), maxChars = 48)
            if (shortItem.isNotBlank()) parts.add("$fixedLabel: $shortItem")
        }

        if (parts.isEmpty()) {
            chosen.generalItems.take(2).forEach { item ->
                val shortItem = condenseText(sanitizeDisplayBullet(item), maxChars = 56)
                if (shortItem.isNotBlank()) parts.add(shortItem)
            }
        }

        if (parts.isEmpty()) return ""
        val joined = parts.joinToString(" · ")
        if (joined.length <= maxChars) return joined

        val trimmed = joined.take(maxChars)
        val lastBreak = trimmed.lastIndexOfAny(charArrayOf('·', ',', ' '))
        val cleanEnd = if (lastBreak > maxChars / 2) trimmed.substring(0, lastBreak) else trimmed
        return cleanTrailingPunctuation(cleanEnd.trimEnd('·', ' '))
    }

    /**
     * Parses raw GitHub release markdown into separate, script-clean English and Bengali
     * [CategorizedChangelog] buckets so bilingual releases never mix languages and raw
     * Markdown (headings, rules, blockquotes, tables, backticks, bold markers) never leaks.
     */
    fun extractCategorizedChangesByLanguage(rawBody: String): Pair<CategorizedChangelog, CategorizedChangelog> {
        if (rawBody.isBlank()) return CategorizedChangelog() to CategorizedChangelog()

        val normalized = rawBody
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(HTML_COMMENT_REGEX, "")
            .replace(FENCED_CODE_BLOCK_REGEX, "")
            .replace(DETAILS_BLOCK_REGEX, "")

        val enBullets = ArrayList<Pair<ChangelogCategory, String>>()
        val bnBullets = ArrayList<Pair<ChangelogCategory, String>>()
        val enFallbackLines = ArrayList<Pair<ChangelogCategory, String>>()
        val bnFallbackLines = ArrayList<Pair<ChangelogCategory, String>>()

        var sectionMode = SectionMode.NONE
        var sectionHint = SectionHint.GENERAL
        val lines = normalized.lines()

        fun addEntry(rawItem: String, effectiveHint: SectionHint, isFallbackPlain: Boolean) {
            val extracted = formatConciseBulletEntry(rawItem, effectiveHint) ?: return
            val (classifiedCategory, body) = extracted
            val resolvedCategory = if (classifiedCategory == ChangelogCategory.GENERAL) {
                ChangelogCategory.IMPROVED
            } else {
                classifiedCategory
            }
            val (enPart, bnPart) = splitBilingualBullet(body)
            if (!enPart.isNullOrBlank() && enPart.length >= 4) {
                val cleanEn = cleanTrailingPunctuation(enPart)
                if (cleanEn.length >= 4 && !containsBengaliScript(cleanEn)) {
                    val target = if (isFallbackPlain) enFallbackLines else enBullets
                    target.add(resolvedCategory to cleanEn)
                }
            }
            if (!bnPart.isNullOrBlank() && bnPart.length >= 4) {
                val cleanBn = cleanTrailingPunctuation(bnPart)
                if (cleanBn.length >= 4 && containsBengaliScript(cleanBn)) {
                    val target = if (isFallbackPlain) bnFallbackLines else bnBullets
                    target.add(resolvedCategory to cleanBn)
                }
            }
        }

        for (rawLine in lines) {
            val initialTrimmed = rawLine.trim()
            if (initialTrimmed.isEmpty()) continue
            val isBlockquoteLine = initialTrimmed.startsWith(">")
            val trimmed = if (isBlockquoteLine) {
                BLOCKQUOTE_PREFIX_REGEX.replace(initialTrimmed, "").trim()
            } else {
                initialTrimmed
            }
            if (trimmed.isEmpty()) continue
            if (HORIZONTAL_RULE_REGEX.matches(trimmed)) continue
            if (TABLE_SEPARATOR_REGEX.matches(trimmed)) continue

            // Skip metadata/guardrail blockquotes (e.g., "> **Release Type:** ...")
            if (isBlockquoteLine && isMetadataOrGuardLine(trimmed)) continue

            // Handle Markdown table rows cleanly without leaking pipes or header rows
            if (trimmed.contains('|')) {
                if (sectionMode == SectionMode.IGNORED) continue
                val tableEntry = extractTableRowChange(trimmed, sectionHint)
                if (tableEntry != null) {
                    addEntry(tableEntry.second, tableEntry.first, isFallbackPlain = false)
                }
                continue
            }

            val headingText = extractHeadingText(trimmed)
            if (headingText != null) {
                val (classification, hint) = classifyHeading(headingText, isH1 = trimmed.startsWith("# "))
                if (classification != null) {
                    sectionMode = classification
                    sectionHint = hint
                } else if (trimmed.startsWith("#")) {
                    if (sectionMode == SectionMode.IGNORED) {
                        sectionMode = SectionMode.NONE
                        sectionHint = SectionHint.GENERAL
                    }
                }
                continue
            }

            if (sectionMode == SectionMode.IGNORED) continue
            if (isMetadataOrGuardLine(trimmed)) continue

            val bulletMatch = BULLET_PREFIX_REGEX.matchEntire(trimmed)
            if (bulletMatch != null) {
                addEntry(bulletMatch.groupValues[1], sectionHint, isFallbackPlain = false)
            } else if (!isBlockquoteLine && sectionMode == SectionMode.CHANGES) {
                // Clean prose lines directly under a change heading
                addEntry(trimmed, sectionHint, isFallbackPlain = false)
            } else if (!isBlockquoteLine && sectionMode == SectionMode.NONE) {
                // Keep short plain-text summaries (e.g. FCM push body) as fallback only when no structured bullets exist
                addEntry(trimmed, sectionHint, isFallbackPlain = true)
            }
        }

        val finalEn = if (enBullets.isNotEmpty()) enBullets else enFallbackLines
        val finalBn = if (bnBullets.isNotEmpty()) bnBullets else bnFallbackLines
        return buildCategorizedChangelog(finalEn) to buildCategorizedChangelog(finalBn)
    }

    private fun isMetadataOrGuardLine(rawLine: String): Boolean {
        val cleaned = stripMarkdownNoise(rawLine).trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return true
        if (METADATA_PREFIXES.any { cleaned.startsWith(it) }) return true
        if (isBoilerplateLine(cleaned)) return true
        return false
    }

    private fun extractTableRowChange(
        rowLine: String,
        defaultHint: SectionHint
    ): Pair<SectionHint, String>? {
        val trimmed = rowLine.trim().trim('|').trim()
        if (trimmed.isEmpty()) return null
        val cells = trimmed.split('|')
            .map { stripMarkdownNoise(it).trim() }
            .filter { it.isNotEmpty() }
        if (cells.isEmpty()) return null

        // Skip Markdown table header rows like "| Category | Change |"
        if (cells.size >= 2 && cells.all { it.lowercase(Locale.ROOT) in TABLE_HEADER_CELLS }) {
            return null
        }

        val firstCellLower = cells[0].lowercase(Locale.ROOT).trimEnd(':')
        if (METADATA_PREFIXES.any { prefix ->
                val cleanPrefix = prefix.trimEnd(':')
                firstCellLower == cleanPrefix || firstCellLower.startsWith("$cleanPrefix ")
            }
        ) {
            return null
        }

        if (cells.size >= 2) {
            val hintFromFirstCell = hintFromCategoryCell(firstCellLower)
            val bodyCell = if (hintFromFirstCell != null) {
                cells.drop(1).joinToString(" — ")
            } else {
                // e.g. "| Manage Debts | Fixed pill sizing jump |"
                val combined = cells.drop(1).joinToString(" — ")
                if (combined.length >= 10) "${cells[0]}: $combined" else cells.joinToString(": ")
            }
            if (isMetadataOrGuardLine(bodyCell)) return null
            return (hintFromFirstCell ?: defaultHint) to bodyCell
        }

        val single = cells[0]
        if (single.lowercase(Locale.ROOT) in TABLE_HEADER_CELLS || isMetadataOrGuardLine(single)) {
            return null
        }
        return defaultHint to single
    }

    private fun hintFromCategoryCell(lowerCell: String): SectionHint? {
        return when {
            lowerCell in setOf("fix", "fixed", "fixes", "bug fix", "bug fixes", "bugfix", "resolved", "regression", "সংশোধন", "সংশোধিত", "ফিক্স", "বাগ ফিক্স") -> SectionHint.FIXED
            lowerCell in setOf("improve", "improved", "improvement", "improvements", "polish", "ui", "ux", "ui/ux", "layout", "design polish", "refinement", "refinements", "animation", "motion", "perf", "performance", "enhanced", "updated", "উন্নত", "উন্নতি", "হালনাগাদ") -> SectionHint.IMPROVED
            lowerCell in setOf("new", "add", "added", "feature", "features", "new feature", "new features", "addition", "additions", "নতুন", "যোগ") -> SectionHint.ADDED
            lowerCell.contains("fix") || lowerCell.contains("bug") || lowerCell.contains("regress") || lowerCell.contains("revert") -> SectionHint.FIXED
            lowerCell.contains("improv") || lowerCell.contains("polish") || lowerCell.contains("refin") || lowerCell.contains("perf") -> SectionHint.IMPROVED
            lowerCell.contains("new") || lowerCell.contains("feat") || lowerCell.contains("add") -> SectionHint.ADDED
            else -> null
        }
    }

    fun categorizeBullets(bullets: List<String>): CategorizedChangelog {
        if (bullets.isEmpty()) return CategorizedChangelog()
        val tagged = bullets.mapNotNull { raw ->
            val clean = sanitizeDisplayBullet(raw)
            if (clean.length < 4) null
            else classifyBulletCategory(clean, SectionHint.GENERAL) to condenseText(clean, MAX_BULLET_CHARS)
        }
        return buildCategorizedChangelog(tagged)
    }

    fun sanitizeDisplayBullet(raw: String): String {
        if (raw.isBlank()) return ""
        return stripMarkdownNoise(raw)
            .let { stripCodeAndEmojiArtifacts(it) }
            .trim()
    }

    /**
     * Kept for backward compatibility; strips any emojis and returns empty emoji + clean body text.
     */
    fun splitLeadingEmoji(bullet: String): Pair<String, String> {
        return "" to stripAllEmojis(bullet).trim()
    }

    fun cleanReleaseTitle(rawName: String, version: String): String {
        val cleaned = stripCodeAndEmojiArtifacts(
            rawName
                .replace(HTML_TAG_REGEX, "")
                .replace("**", "")
                .replace("__", "")
                .replace("`", "")
        ).trim()
        if (cleaned.isBlank() || VERSION_ONLY_REGEX.matches(cleaned)) {
            return ""
        }
        val strippedPrefix = LEADING_VERSION_PREFIX_REGEX.replace(cleaned, "").trim()
        val conciseTitle = condenseText(strippedPrefix.ifBlank { cleaned }, maxChars = 64)
        return conciseTitle.trim()
    }

    fun defaultReleaseTitle(version: String, isBangla: Boolean): String {
        return if (isBangla) {
            "সংস্করণ v$version আপডেট"
        } else {
            "Release v$version Highlights"
        }
    }

    fun formatIsoDate(publishedAt: String): Pair<String, String> {
        val datePart = publishedAt.trim().take(10)
        val parts = datePart.split('-')
        if (parts.size != 3) return "" to ""
        val year = parts[0].toIntOrNull() ?: return "" to ""
        val month = parts[1].toIntOrNull() ?: return "" to ""
        val day = parts[2].toIntOrNull() ?: return "" to ""
        if (month !in 1..12 || day !in 1..31) return "" to ""

        val monthsEn = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val monthsBn = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val dayPadded = String.format(Locale.US, "%02d", day)
        val en = "$dayPadded ${monthsEn[month - 1]} $year"
        val bn = "${toBengaliDigits(dayPadded)} ${monthsBn[month - 1]} ${toBengaliDigits(year.toString())}"
        return en to bn
    }

    private fun toBengaliDigits(input: String): String {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(bnDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun extractHeadingText(trimmedLine: String): String? {
        ATX_HEADING_REGEX.matchEntire(trimmedLine)?.let { return it.groupValues[1].trim() }
        BOLD_HEADING_REGEX.matchEntire(trimmedLine)?.let { return it.groupValues[2].trim() }
        COLON_HEADING_REGEX.matchEntire(trimmedLine)?.let { return it.groupValues[1].trim() }
        return null
    }

    private fun classifyHeading(rawHeading: String, isH1: Boolean): Pair<SectionMode?, SectionHint> {
        val clean = rawHeading
            .replace(HTML_TAG_REGEX, "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .trim()
            .trimEnd(':')
            .replace(Regex("^[^\\p{L}\\p{N}]+"), "")
            .replace(Regex("[^\\p{L}\\p{N}\\s'’/&+-]+$"), "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .lowercase(Locale.ROOT)

        if (clean.isEmpty()) return null to SectionHint.GENERAL

        if (IGNORED_HEADING_PATTERNS.any { pattern ->
                clean == pattern || clean.startsWith("$pattern ") || clean.endsWith(" $pattern") || clean.contains(pattern)
            }
        ) {
            return SectionMode.IGNORED to SectionHint.GENERAL
        }

        if (CHANGE_HEADING_PATTERNS.any { pattern ->
                clean == pattern || clean.startsWith("$pattern ") || clean.endsWith(" $pattern") || clean.contains(pattern)
            }
        ) {
            val hint = when {
                clean.contains("fix") || clean.contains("bug") || clean.contains("resolved") || clean.contains("সংশোধন") || clean.contains("সমাধান") || clean.contains("ফিক্স") -> SectionHint.FIXED
                clean.contains("security") -> SectionHint.SECURITY
                clean.contains("removed") || clean.contains("deprecated") -> SectionHint.REMOVED
                clean.contains("improv") || clean.contains("enhanc") || clean.contains("refin") || clean.contains("perf") || clean.contains("ui") || clean.contains("উন্নতি") || clean.contains("উন্নত") -> SectionHint.IMPROVED
                clean.contains("updat") || clean.contains("হালনাগাদ") -> SectionHint.UPDATED
                clean.contains("add") || clean.contains("new") || clean.contains("feature") || clean.contains("নতুন") -> SectionHint.ADDED
                else -> SectionHint.GENERAL
            }
            return SectionMode.CHANGES to hint
        }

        if (isH1) return SectionMode.NONE to SectionHint.GENERAL
        return null to SectionHint.GENERAL
    }

    private fun isBoilerplateLine(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT).trim()
        if (lower.isEmpty()) return true
        if (LONG_HEX_HASH_REGEX.containsMatchIn(lower)) return true
        if (BOILERPLATE_SUBSTRINGS.any { lower.contains(it) }) return true
        if (lower.startsWith("note:") || lower.startsWith("warning:") || lower.startsWith("disclaimer:")) {
            return true
        }
        if (lower.startsWith("compare:") || lower.startsWith("sha256:") || lower.startsWith("sha-256:")) {
            return true
        }
        return false
    }

    private fun stripMarkdownNoise(rawText: String): String {
        var text = rawText
            .trim()
            .let { BLOCKQUOTE_PREFIX_REGEX.replace(it, "") }
            .replace(Regex("^#{1,6}\\s*"), "")
            .trim()
            .replace(HTML_TAG_REGEX, " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(MARKDOWN_IMAGE_REGEX, "")

        text = MARKDOWN_LINK_REGEX.replace(text) { match ->
            val label = match.groupValues[1].trim()
            val lowerLabel = label.lowercase(Locale.ROOT)
            when {
                label.isEmpty() -> ""
                lowerLabel.startsWith("http://") || lowerLabel.startsWith("https://") -> ""
                lowerLabel in setOf("here", "link", "download", "download apk", "apk", "compare") -> ""
                lowerLabel.startsWith("#") && lowerLabel.drop(1).all(Char::isDigit) -> ""
                else -> label
            }
        }

        text = PR_AUTHOR_SUFFIX_REGEX.replace(text, "")
        text = BARE_URL_REGEX.replace(text, "")
        text = INLINE_PR_COMMIT_REGEX.replace(text, " ")
        text = TRAILING_PR_COMMIT_REGEX.replace(text, "")

        return text
            .replace(Regex("(?m)^\\s*(?:[-*_]\\s*){3,}$"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .replace("`", "")
            .replace("*", "")
            .replace("#", "")
            .replace("|", " ")
            .replace(">", " ")
            .replace(Regex("---+"), " ")
            .replace(Regex("(?<=^|\\s)_|_(?=$|\\s|[.,!?;:])"), "")
            .replace(Regex("\\[\\s*]"), "")
            .replace(Regex("\\(\\s*\\)"), "")
    }

    private fun formatConciseBulletEntry(
        rawText: String,
        sectionHint: SectionHint
    ): Pair<ChangelogCategory, String>? {
        if (rawText.isBlank()) return null
        if (isBoilerplateLine(rawText)) return null

        val text = stripCodeAndEmojiArtifacts(stripMarkdownNoise(rawText))

        if (text.length < 4) return null
        if (!text.any { it.isLetterOrDigit() }) return null
        if (isBoilerplateLine(text)) return null

        val category = classifyBulletCategory(text, sectionHint)
        val body = condenseText(text, maxChars = MAX_BULLET_CHARS)
        return if (body.length < 4) null else category to body
    }

    private fun stripCodeAndEmojiArtifacts(input: String): String {
        var text = stripAllEmojis(input)
        text = PAREN_SOURCE_FILE_REGEX.replace(text, " ")
        text = SOURCE_FILE_PHRASE_REGEX.replace(text, " ")
        text = SOURCE_FILE_PATH_REGEX.replace(text, " ")
        text = CODE_SYMBOL_CALL_REGEX.replace(text) { match ->
            match.value.removeSuffix("()")
        }
        // Clean orphaned connectors left behind after stripping file names
        text = text
            .replace(Regex("\\(\\s*\\)"), "")
            .replace(Regex("\\s+[/&]\\s+(?=[,;.]|$)"), "")
            .replace(Regex(",\\s*,+"), ",")
            .replace(Regex("(?i)\\b(?:in|on|at|across|inside|via)\\s+(?:and|or|/|&)\\b"), " ")
            .replace(Regex("(?i)^(?:updated|modified|refactored|edited)\\s+(?:and|or|/|&|,|\\s)*to\\s+"), "")
            .replace(Regex("(?i)\\b(?:and|or)\\s+(?=[.;]|$)"), "")
            .replace(Regex("\\s+,"), ",")
        text = WHITESPACE_REGEX.replace(text, " ")
            .trim()
            .trimStart('-', '–', '—', '•', ':', '|', ',', '/', '[', ']')
            .trim()
        text = TRAILING_DANGLING_CONNECTOR_REGEX.replace(text, "").trim()
        return text
    }

    /**
     * Distills long release prose into a crisp, single-point 1-2 line summary without
     * ever chopping words mid-thought or appending ellipses ("…" / "...").
     */
    private fun condenseText(input: String, maxChars: Int): String {
        var text = WHITESPACE_REGEX.replace(input, " ")
            .trim()
            .trimEnd('…')
        if (text.endsWith("...")) {
            text = text.removeSuffix("...").trimEnd()
        }

        // Strip generic redundant prefixes like "Fixed: " or "New - " after category classification
        val withoutTag = LEADING_GENERIC_TAG_REGEX.replace(text, "").trim()
        if (withoutTag.length >= 6) {
            text = withoutTag
        }
        text = text.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }

        if (text.length <= maxChars) {
            return cleanTrailingPunctuation(text)
        }

        // 1. Keep only the primary complete sentence
        val sentences = SENTENCE_SPLIT_REGEX.split(text)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (sentences.size > 1) {
            val first = cleanTrailingPunctuation(sentences.first())
            if (first.length >= 16) {
                text = first
            }
        }

        // 2. Keep only the first semicolon clause
        if (text.length > maxChars && text.contains(';')) {
            val firstSemi = text.substringBefore(';').trim()
            if (firstSemi.length >= 18) {
                text = firstSemi
            }
        }

        // 3. Remove secondary parenthetical notes
        if (text.length > maxChars) {
            val withoutParens = text.replace(Regex("\\s*\\([^)]{8,}\\)"), "").trim()
            if (withoutParens.length >= 16) {
                text = withoutParens
            }
        }

        // 4. Handle "Label: detailed explanation..." or dash-separated secondary clauses
        if (text.length > maxChars) {
            val colonIdx = text.indexOf(": ")
            if (colonIdx in 26..maxChars) {
                text = text.substring(0, colonIdx).trim()
            } else {
                val dashSplit = text.split(Regex("\\s+[—–-]\\s+"), limit = 2)
                if (dashSplit.size == 2 && dashSplit[0].trim().length >= 18) {
                    text = dashSplit[0].trim()
                }
            }
        }

        // 5. Split chained clauses (", and ...", " plus ...", " along with ...", etc.)
        if (text.length > maxChars) {
            val match = CHAINED_CLAUSE_SPLIT_REGEX.find(text, startIndex = 20.coerceAtMost(text.length))
            if (match != null && match.range.first >= 20) {
                text = text.substring(0, match.range.first).trim()
            }
        }

        // 6. Drop trailing modifier phrases ("with ...", "across ...", "showing ...") if still > maxChars
        if (text.length > maxChars) {
            val matches = SECONDARY_MODIFIER_REGEX.findAll(text).filter { it.range.first >= 24 }.toList()
            val bestBoundary = matches.lastOrNull { it.range.first <= maxChars }?.range?.first
                ?: matches.firstOrNull()?.range?.first
            if (bestBoundary != null) {
                text = text.substring(0, bestBoundary).trim()
            }
        }

        // 7. Trim overly long comma enumerations cleanly to the core items
        if (text.length > maxChars && text.contains(", ")) {
            val commaSplit = text.split(", ")
            if (commaSplit.size >= 3) {
                val paired = "${commaSplit[0]}, ${commaSplit[1]}"
                text = if (paired.length <= maxChars) paired else commaSplit[0]
            }
        }

        // 8. Final clause boundary trim if a single clause still exceeds 84 chars
        if (text.length > 84) {
            val matches = LONG_CLAUSE_FALLBACK_REGEX.findAll(text).filter { it.range.first >= 28 }.toList()
            val bestBoundary = matches.lastOrNull { it.range.first <= 84 }?.range?.first
                ?: matches.firstOrNull()?.range?.first
            if (bestBoundary != null) {
                text = text.substring(0, bestBoundary).trim()
            }
        }

        return cleanTrailingPunctuation(text)
    }

    private fun cleanTrailingPunctuation(text: String): String {
        var cleaned = text.trim()
        cleaned = TRAILING_DANGLING_CONNECTOR_REGEX.replace(cleaned, "").trim()
        return cleaned.trimEnd('.', ';', ',', ':', '…', '/').trim()
    }

    private fun stripAllEmojis(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmojiOrModifier = isEmojiCodePoint(cp) ||
                cp == 0xFE0F ||
                cp == 0xFE0E ||
                cp == 0x200D ||
                cp == 0x20E3 ||
                (cp in 0x1F3FB..0x1F3FF)
            if (!isEmojiOrModifier) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return WHITESPACE_REGEX.replace(sb.toString(), " ").trim()
    }

    private fun isEmojiCodePoint(cp: Int): Boolean {
        return (cp in 0x1F300..0x1FAFF) ||
            (cp in 0x2600..0x27BF) ||
            (cp in 0x2300..0x23FF) ||
            (cp in 0x2B00..0x2BFF) ||
            (cp in 0x1F1E6..0x1F1FF)
    }

    private fun classifyBulletCategory(text: String, sectionHint: SectionHint): ChangelogCategory {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            sectionHint == SectionHint.FIXED ||
                lower.startsWith("fix") ||
                lower.contains("fixed ") ||
                lower.contains("bug") ||
                lower.contains("crash") ||
                lower.contains("resolv") ||
                lower.contains("patch") ||
                lower.contains("repair") ||
                lower.contains("regress") ||
                lower.contains("revert") ||
                lower.contains("restore") ||
                lower.contains("rollback") ||
                lower.contains("wiring") ||
                lower.contains("wired ") ||
                lower.contains("re-wire") ||
                lower.contains("slider") ||
                lower.contains("prevented ") ||
                lower.contains("clipping") ||
                lower.contains("overlap") ||
                lower.contains("overflow") ||
                lower.contains("flicker") ||
                lower.contains("mismatch") ||
                lower.contains("broken") ||
                lower.contains("সংশোধন") ||
                lower.contains("সংশোধিত") ||
                lower.contains("সমাধান") ||
                lower.contains("ফিক্স") -> ChangelogCategory.FIXED

            sectionHint == SectionHint.IMPROVED ||
                sectionHint == SectionHint.UPDATED ||
                sectionHint == SectionHint.SECURITY ||
                sectionHint == SectionHint.REMOVED ||
                lower.startsWith("improv") ||
                lower.contains("improved ") ||
                lower.startsWith("perf") ||
                lower.contains("performance") ||
                lower.startsWith("enhanc") ||
                lower.startsWith("updat") ||
                lower.contains("updated ") ||
                lower.startsWith("polish") ||
                lower.contains("polish") ||
                lower.startsWith("refin") ||
                lower.contains("refinement") ||
                lower.startsWith("tighten") ||
                lower.contains("spacing") ||
                lower.contains("padding") ||
                lower.contains("layout") ||
                lower.contains("align") ||
                lower.contains("compact") ||
                lower.contains("animat") ||
                lower.contains("transition") ||
                lower.contains("motion") ||
                lower.contains("spring") ||
                lower.contains("haptic") ||
                lower.contains("coloriz") ||
                lower.contains("typography") ||
                lower.contains("contrast") ||
                lower.startsWith("optimiz") ||
                lower.startsWith("faster") ||
                lower.startsWith("smoother") ||
                lower.startsWith("clean") ||
                lower.startsWith("streamlin") ||
                lower.startsWith("reorgan") ||
                lower.startsWith("simplif") ||
                lower.contains("উন্নত") ||
                lower.contains("উন্নতি") ||
                lower.contains("মসৃণ") ||
                lower.contains("হালনাগাদ") -> ChangelogCategory.IMPROVED

            sectionHint == SectionHint.ADDED ||
                lower.startsWith("feat") ||
                lower.startsWith("new") ||
                lower.startsWith("add") ||
                lower.contains("added ") ||
                lower.contains("support") ||
                lower.startsWith("introduc") ||
                lower.startsWith("launch") ||
                lower.startsWith("enabl") ||
                lower.startsWith("redesign") ||
                lower.contains("new setting") ||
                lower.contains("new design") ||
                lower.contains("new toggle") ||
                lower.contains("নতুন") ||
                lower.contains("যোগ") -> ChangelogCategory.NEW

            else -> ChangelogCategory.GENERAL
        }
    }

    private fun buildCategorizedChangelog(
        tagged: List<Pair<ChangelogCategory, String>>
    ): CategorizedChangelog {
        val seen = LinkedHashSet<String>(tagged.size)
        val newItems = ArrayList<String>()
        val improvedItems = ArrayList<String>()
        val fixedItems = ArrayList<String>()
        val generalItems = ArrayList<String>()
        var total = 0

        for ((category, text) in tagged) {
            if (total >= MAX_BULLETS_PER_RELEASE) break
            val key = text.lowercase(Locale.ROOT).trim()
            if (key.isEmpty() || !seen.add(key)) continue
            when (category) {
                ChangelogCategory.NEW -> if (newItems.size < MAX_BULLETS_PER_SECTION) {
                    newItems.add(text)
                    total++
                }
                ChangelogCategory.IMPROVED -> if (improvedItems.size < MAX_BULLETS_PER_SECTION) {
                    improvedItems.add(text)
                    total++
                }
                ChangelogCategory.FIXED -> if (fixedItems.size < MAX_BULLETS_PER_SECTION) {
                    fixedItems.add(text)
                    total++
                }
                ChangelogCategory.GENERAL -> if (generalItems.size < MAX_BULLETS_PER_SECTION) {
                    generalItems.add(text)
                    total++
                }
            }
        }

        return CategorizedChangelog(
            newItems = newItems,
            improvedItems = improvedItems,
            fixedItems = fixedItems,
            generalItems = generalItems
        )
    }
}

class WhatsNewRepository {

    suspend fun loadHybridReleases(
        installedVersion: String = BuildConfig.VERSION_NAME
    ): Pair<List<ReleaseNoteEntry>, ChangelogSource> = withContext(Dispatchers.IO) {
        val normalizedInstalled = resolveEffectiveInstalledVersion(installedVersion)
        val localFallback = LocalBundledChangelog.entries(normalizedInstalled)

        val remoteReleases = runCatching {
            fetchAndParseGitHubReleases(normalizedInstalled)
        }.getOrNull()

        if (!remoteReleases.isNullOrEmpty()) {
            val merged = mergeWithLocalFallback(
                remoteReleases = remoteReleases,
                installedVersion = normalizedInstalled
            )
            merged to ChangelogSource.GITHUB
        } else {
            localFallback to ChangelogSource.LOCAL_FALLBACK
        }
    }

    /**
     * Resolves ONLY the current installed version's release entry using smart change extraction
     * from GitHub Releases when online/available, seamlessly falling back to the local bundled
     * entry for the current version when offline, unavailable, or empty after filtering.
     */
    suspend fun loadCurrentVersionRelease(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Pair<ReleaseNoteEntry?, Pair<List<ReleaseNoteEntry>, ChangelogSource>?> = withContext(Dispatchers.IO) {
        val normalizedCurrent = resolveEffectiveInstalledVersion(currentVersion)
        val localMatch = LocalBundledChangelog.findByVersion(normalizedCurrent)
            ?.copy(isLatest = true, isCurrentInstalled = true, source = ChangelogSource.LOCAL_FALLBACK)

        val remoteReleases = runCatching {
            fetchAndParseGitHubReleases(normalizedCurrent)
        }.getOrNull()

        val remoteCurrentMatch = remoteReleases
            ?.firstOrNull { entry ->
                GitHubUpdateManager.normalizeVersionTag(entry.version)
                    .equals(normalizedCurrent, ignoreCase = true) &&
                    entry.highlightsEn.isNotEmpty()
            }
            ?.copy(isLatest = true, isCurrentInstalled = true)

        val fullHybridCache = if (!remoteReleases.isNullOrEmpty()) {
            remoteReleases to ChangelogSource.GITHUB
        } else {
            null
        }

        val resolved = remoteCurrentMatch ?: localMatch
        resolved to fullHybridCache
    }

    @Suppress("UNCHECKED_CAST")
    internal fun parseGitHubReleasesJson(
        jsonString: String,
        installedVersion: String = BuildConfig.VERSION_NAME
    ): List<ReleaseNoteEntry> {
        if (jsonString.isBlank()) return emptyList()
        val rawList = runCatching { SimpleJsonParser.parse(jsonString) as? List<Any?> }
            .getOrNull() ?: return emptyList()

        val normalizedInstalled = GitHubUpdateManager.normalizeVersionTag(installedVersion)
            .ifBlank { BuildConfig.VERSION_NAME }

        val stableMaps = ArrayList<Map<String, Any?>>()
        val prereleaseMaps = ArrayList<Map<String, Any?>>()

        for (item in rawList) {
            val map = item as? Map<String, Any?> ?: continue
            if ((map["draft"] as? Boolean) == true) continue
            if ((map["prerelease"] as? Boolean) == true) {
                prereleaseMaps.add(map)
            } else {
                stableMaps.add(map)
            }
        }

        val targetMaps = if (stableMaps.isNotEmpty()) stableMaps else prereleaseMaps
        val seenVersions = HashSet<String>()
        val built = ArrayList<ReleaseNoteEntry>()

        for (map in targetMaps) {
            val rawTag = (map["tag_name"] as? String)?.trim().orEmpty()
            val rawName = (map["name"] as? String)?.trim().orEmpty()
            val rawBody = (map["body"] as? String).orEmpty()
            val publishedAt = (map["published_at"] as? String)?.trim().orEmpty()

            val tagCandidate = rawTag.ifBlank { rawName }
            if (tagCandidate.isBlank()) continue

            val normalizedFromTag = GitHubUpdateManager.normalizeVersionTag(rawTag)
            val normalizedFromName = GitHubUpdateManager.normalizeVersionTag(rawName)
            val version = when {
                GitHubUpdateManager.parseVersionComponents(normalizedFromTag) != null -> normalizedFromTag
                GitHubUpdateManager.parseVersionComponents(normalizedFromName) != null -> normalizedFromName
                else -> normalizedFromTag.ifBlank { tagCandidate.trimStart('v', 'V') }
            }
            if (version.isBlank()) continue
            val dedupeKey = version.lowercase(Locale.ROOT)
            if (!seenVersions.add(dedupeKey)) continue

            val (remoteEn, remoteBn) = ChangelogExtractor.extractCategorizedChangesByLanguage(rawBody)
            val bundledMatch = LocalBundledChangelog.findByVersion(version)

            val (dateEnFormatted, dateBnFormatted) = ChangelogExtractor.formatIsoDate(publishedAt)
            val dateEn = dateEnFormatted.ifBlank { bundledMatch?.dateEn.orEmpty() }
            val dateBn = dateBnFormatted.ifBlank { bundledMatch?.dateBn.orEmpty() }

            val cleanedTitle = ChangelogExtractor.cleanReleaseTitle(rawName, version)
            val titleIsBengali = ChangelogExtractor.containsBengaliScript(cleanedTitle)
            val titleEn = when {
                cleanedTitle.isNotBlank() && !titleIsBengali -> cleanedTitle
                bundledMatch != null && bundledMatch.titleEn.isNotBlank() &&
                    !ChangelogExtractor.containsBengaliScript(bundledMatch.titleEn) -> bundledMatch.titleEn
                else -> ChangelogExtractor.defaultReleaseTitle(version, isBangla = false)
            }
            val titleBn = when {
                bundledMatch != null && bundledMatch.titleBn.isNotBlank() &&
                    ChangelogExtractor.containsBengaliScript(bundledMatch.titleBn) -> bundledMatch.titleBn
                cleanedTitle.isNotBlank() && titleIsBengali -> cleanedTitle
                else -> ChangelogExtractor.defaultReleaseTitle(version, isBangla = true)
            }

            val bundledEn = bundledMatch?.categorizedFor(isBangla = false) ?: CategorizedChangelog()
            val bundledBn = bundledMatch?.categorizedFor(isBangla = true) ?: CategorizedChangelog()

            val hasRemoteContent = !remoteEn.isEmpty || !remoteBn.isEmpty
            if (hasRemoteContent) {
                val finalEn = when {
                    !remoteEn.isEmpty -> remoteEn
                    !bundledEn.isEmpty -> bundledEn
                    else -> CategorizedChangelog(generalItems = ChangelogExtractor.fallbackHighlights(isBangla = false))
                }
                val finalBn = when {
                    !remoteBn.isEmpty -> remoteBn
                    !bundledBn.isEmpty -> bundledBn
                    else -> CategorizedChangelog(generalItems = ChangelogExtractor.fallbackHighlights(isBangla = true))
                }
                built.add(
                    ReleaseNoteEntry(
                        version = version,
                        titleEn = titleEn,
                        titleBn = titleBn,
                        dateEn = dateEn,
                        dateBn = dateBn,
                        highlightsEn = finalEn.flattened(),
                        highlightsBn = finalBn.flattened(),
                        newEn = finalEn.newItems,
                        improvedEn = finalEn.improvedItems,
                        fixedEn = finalEn.fixedItems,
                        generalEn = finalEn.generalItems,
                        newBn = finalBn.newItems,
                        improvedBn = finalBn.improvedItems,
                        fixedBn = finalBn.fixedItems,
                        generalBn = finalBn.generalItems,
                        source = ChangelogSource.GITHUB
                    )
                )
            } else if (bundledMatch != null && (!bundledEn.isEmpty || !bundledBn.isEmpty)) {
                built.add(
                    bundledMatch.copy(
                        version = version,
                        titleEn = titleEn,
                        titleBn = titleBn,
                        dateEn = dateEn.ifBlank { bundledMatch.dateEn },
                        dateBn = dateBn.ifBlank { bundledMatch.dateBn },
                        highlightsEn = bundledEn.flattened(),
                        highlightsBn = bundledBn.flattened(),
                        newEn = bundledEn.newItems,
                        improvedEn = bundledEn.improvedItems,
                        fixedEn = bundledEn.fixedItems,
                        generalEn = bundledEn.generalItems,
                        newBn = bundledBn.newItems,
                        improvedBn = bundledBn.improvedItems,
                        fixedBn = bundledBn.fixedItems,
                        generalBn = bundledBn.generalItems,
                        source = ChangelogSource.LOCAL_FALLBACK
                    )
                )
            } else {
                val fallbackEn = ChangelogExtractor.fallbackHighlights(isBangla = false)
                val fallbackBn = ChangelogExtractor.fallbackHighlights(isBangla = true)
                built.add(
                    ReleaseNoteEntry(
                        version = version,
                        titleEn = titleEn,
                        titleBn = titleBn,
                        dateEn = dateEn,
                        dateBn = dateBn,
                        highlightsEn = fallbackEn,
                        highlightsBn = fallbackBn,
                        generalEn = fallbackEn,
                        generalBn = fallbackBn,
                        source = ChangelogSource.GITHUB
                    )
                )
            }
        }

        if (built.isEmpty()) return emptyList()

        return sortAndMarkReleases(built, normalizedInstalled)
    }

    private fun fetchAndParseGitHubReleases(installedVersion: String): List<ReleaseNoteEntry> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("${GitHubUpdateManager.GITHUB_RELEASES_URL}?per_page=$MAX_RELEASES_FETCH")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "HishabPati-Android/${BuildConfig.VERSION_NAME}")
                setRequestProperty("Cache-Control", "no-cache")
            }

            if (connection.responseCode in 200..299) {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseGitHubReleasesJson(body, installedVersion)
            } else {
                emptyList()
            }
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    companion object {
        private const val MAX_RELEASES_FETCH = 15
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 10_000

        /**
         * Returns the highest valid semver between the provided installed version string and
         * BuildConfig.VERSION_NAME so stale package strings or defaults can never downgrade
         * the detected current build.
         */
        fun resolveEffectiveInstalledVersion(installedVersion: String? = null): String {
            val candidateA = installedVersion?.let { GitHubUpdateManager.normalizeVersionTag(it) }.orEmpty()
            val candidateB = runCatching {
                GitHubUpdateManager.normalizeVersionTag(BuildConfig.VERSION_NAME)
            }.getOrDefault("")
            return when {
                candidateA.isBlank() && candidateB.isBlank() -> BuildConfig.VERSION_NAME
                candidateA.isBlank() -> candidateB
                candidateB.isBlank() -> candidateA
                compareVersionsDescending(candidateA, candidateB) <= 0 -> candidateA
                else -> candidateB
            }
        }

        /**
         * Total-order descending semver comparator (returns negative when [a] > [b]).
         */
        internal fun compareVersionsDescending(a: String, b: String): Int {
            val aParts = GitHubUpdateManager.parseVersionComponents(a)
            val bParts = GitHubUpdateManager.parseVersionComponents(b)
            return when {
                aParts != null && bParts != null -> {
                    val maxLen = maxOf(aParts.size, bParts.size, 3)
                    var cmp = 0
                    for (i in 0 until maxLen) {
                        val av = aParts.getOrElse(i) { 0 }
                        val bv = bParts.getOrElse(i) { 0 }
                        if (av != bv) {
                            cmp = bv.compareTo(av)
                            break
                        }
                    }
                    cmp
                }
                aParts != null -> -1
                bParts != null -> 1
                else -> b.compareTo(a, ignoreCase = true)
            }
        }

        /**
         * Merges remote GitHub Releases with bundled local entries (and synthesizes the
         * currently installed build if missing from both) so remote releases can never
         * override a newer local build as Latest.
         */
        fun mergeWithLocalFallback(
            remoteReleases: List<ReleaseNoteEntry>,
            installedVersion: String = BuildConfig.VERSION_NAME
        ): List<ReleaseNoteEntry> {
            val normalizedInstalled = resolveEffectiveInstalledVersion(installedVersion)
            val byVersion = LinkedHashMap<String, ReleaseNoteEntry>()
            for (local in LocalBundledChangelog.entries(normalizedInstalled)) {
                val key = GitHubUpdateManager.normalizeVersionTag(local.version).lowercase(Locale.ROOT)
                if (key.isNotBlank()) byVersion[key] = local
            }
            for (remote in remoteReleases) {
                val key = GitHubUpdateManager.normalizeVersionTag(remote.version).lowercase(Locale.ROOT)
                if (key.isBlank()) continue
                val existing = byVersion[key]
                if (existing == null) {
                    byVersion[key] = remote
                } else {
                    val useRemoteEn = !remote.isFallbackOnly(isBangla = false) || existing.isFallbackOnly(isBangla = false)
                    val useRemoteBn = !remote.isFallbackOnly(isBangla = true) || existing.isFallbackOnly(isBangla = true)
                    val mergedEn = (if (useRemoteEn) remote else existing).categorizedFor(isBangla = false)
                    val mergedBn = (if (useRemoteBn) remote else existing).categorizedFor(isBangla = true)
                    byVersion[key] = existing.copy(
                        titleEn = (if (useRemoteEn) remote else existing).titleFor(isBangla = false),
                        titleBn = (if (useRemoteBn) remote else existing).titleFor(isBangla = true),
                        dateEn = remote.dateEn.ifBlank { existing.dateEn },
                        dateBn = remote.dateBn.ifBlank { existing.dateBn },
                        highlightsEn = mergedEn.flattened(),
                        highlightsBn = mergedBn.flattened(),
                        newEn = mergedEn.newItems,
                        improvedEn = mergedEn.improvedItems,
                        fixedEn = mergedEn.fixedItems,
                        generalEn = mergedEn.generalItems,
                        newBn = mergedBn.newItems,
                        improvedBn = mergedBn.improvedItems,
                        fixedBn = mergedBn.fixedItems,
                        generalBn = mergedBn.generalItems,
                        source = if (useRemoteEn || useRemoteBn) remote.source else existing.source
                    )
                }
            }
            val installedKey = normalizedInstalled.lowercase(Locale.ROOT)
            if (installedKey.isNotBlank() &&
                !byVersion.containsKey(installedKey) &&
                GitHubUpdateManager.parseVersionComponents(normalizedInstalled) != null
            ) {
                byVersion[installedKey] = LocalBundledChangelog.synthesizeCurrentBuildEntry(normalizedInstalled)
            }
            return sortAndMarkReleases(byVersion.values.toList(), normalizedInstalled)
        }

        internal fun sortAndMarkReleases(
            entries: List<ReleaseNoteEntry>,
            installedVersion: String
        ): List<ReleaseNoteEntry> {
            val normalizedInstalled = resolveEffectiveInstalledVersion(installedVersion)
            val sorted = entries.sortedWith { a, b ->
                compareVersionsDescending(a.version, b.version)
            }
            return sorted.mapIndexed { index, entry ->
                val normalizedEntry = GitHubUpdateManager.normalizeVersionTag(entry.version)
                entry.copy(
                    isLatest = index == 0,
                    isCurrentInstalled = normalizedEntry.equals(normalizedInstalled, ignoreCase = true)
                )
            }
        }
    }
}
