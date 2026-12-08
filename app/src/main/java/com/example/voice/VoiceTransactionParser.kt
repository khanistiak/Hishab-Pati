package com.example.voice

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.model.TransactionType
import java.util.Calendar
import java.util.Locale

data class ParsedVoiceTransaction(
    val rawText: String,
    val amount: Double,
    val type: TransactionType,
    val categoryName: String,
    val subcategoryName: String = "",
    val matchedAccountId: String?,
    val matchedToAccountId: String? = null,
    val description: String,
    val dateMillis: Long? = null,
    val hasConfidentAmount: Boolean = false,
    val hasConfidentCategory: Boolean = false,
    val hasConfidentAccount: Boolean = false,
    val hasConfidentDescription: Boolean = false,
    val hasConfidentDate: Boolean = false
)

/**
 * Bilingual (Bangla, English & Banglish) offline speech-to-transaction parser.
 * Never guesses or fabricates missing fields; sets confidence flags only when explicitly detected.
 */
object VoiceTransactionParser {

    private val banglaDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    // Spoken Bangla & Banglish number words -> numeric values (longer phrases first)
    private val banglaNumberWords = listOf(
        "এক লক্ষ" to "100000", "এক লাখ" to "100000",
        "পঞ্চাশ হাজার" to "50000",
        "বিশ হাজার" to "20000",
        "দশ হাজার" to "10000",
        "পাঁচ হাজার" to "5000",
        "আড়াই হাজার" to "2500", "আড়াই হাজার" to "2500",
        "দুই হাজার" to "2000",
        "দেড় হাজার" to "1500", "দেড় হাজার" to "1500",
        "এক হাজার" to "1000",
        "হাজার" to "1000",
        "নয়শো" to "900", "নয়শো" to "900", "নয়শ" to "900",
        "আটশো" to "800", "আটশ" to "800",
        "সাতশো" to "700", "সাতশ" to "700",
        "ছয়শো" to "600", "ছয়শো" to "600", "ছয়শ" to "600",
        "পাঁচশো" to "500", "পাঁচশ" to "500",
        "চারশো" to "400", "চারশ" to "400",
        "তিনশো" to "300", "তিনশ" to "300",
        "আড়াইশো" to "250", "আড়াইশো" to "250", "আড়াইশ" to "250",
        "দুইশো" to "200", "দুইশ" to "200", "দুশো" to "200",
        "দেড়শো" to "150", "দেড়শ" to "150", "দেড়শো" to "150",
        "একশো" to "100", "একশ" to "100", "শো" to "100",
        "নব্বই" to "90",
        "আশি" to "80",
        "সত্তর" to "70",
        "ষাট" to "60",
        "পঞ্চাশ" to "50",
        "চল্লিশ" to "40",
        "ত্রিশ" to "30", "তিরিশ" to "30",
        "পঁচিশ" to "25",
        "বিশ" to "20", "কুড়ি" to "20", "কুড়ি" to "20",
        "পনেরো" to "15", "পনের" to "15",
        "দশ" to "10",
        "নয়" to "9", "নয়" to "9",
        "আট" to "8",
        "সাত" to "7",
        "ছয়" to "6", "ছয়" to "6",
        "পাঁচ" to "5",
        "চার" to "4",
        "তিন" to "3",
        "দুই" to "2",
        "এক" to "1"
    )

    private val banglishNumberWords = listOf(
        "ek lakh" to "100000", "ek lac" to "100000",
        "ponchash hajar" to "50000", "bish hajar" to "20000",
        "dosh hajar" to "10000", "dos hajar" to "10000",
        "pach hajar" to "5000", "panch hajar" to "5000",
        "arai hajar" to "2500", "dui hajar" to "2000",
        "der hajar" to "1500", "ek hajar" to "1000",
        "noysho" to "900", "atsho" to "800", "satsho" to "700", "choysho" to "600",
        "pachsho" to "500", "pasho" to "500", "panchsho" to "500",
        "charsho" to "400", "tinsho" to "300", "araisho" to "250",
        "duisho" to "200", "dusho" to "200", "dersho" to "150", "eksho" to "100",
        "nobboi" to "90", "ashi" to "80", "shottor" to "70", "shat" to "60",
        "ponchash" to "50", "chollish" to "40", "trish" to "30", "tirish" to "30",
        "pochish" to "25", "bish" to "20", "kuri" to "20", "ponero" to "15", "dosh" to "10", "dos" to "10"
    )

    private val englishCompoundNumbers = listOf(
        "fifty thousand" to "50000",
        "twenty thousand" to "20000",
        "ten thousand" to "10000",
        "five thousand" to "5000",
        "two thousand" to "2000",
        "one thousand" to "1000",
        "nine hundred" to "900",
        "eight hundred" to "800",
        "seven hundred" to "700",
        "six hundred" to "600",
        "five hundred" to "500",
        "four hundred" to "400",
        "three hundred" to "300",
        "two hundred" to "200",
        "one hundred fifty" to "150",
        "one hundred" to "100"
    )

    private val englishNumberWords = mapOf(
        "thousand" to "1000",
        "hundred" to "100",
        "ninety" to "90",
        "eighty" to "80",
        "seventy" to "70",
        "sixty" to "60",
        "fifty" to "50",
        "forty" to "40",
        "thirty" to "30",
        "twenty" to "20",
        "nineteen" to "19",
        "eighteen" to "18",
        "seventeen" to "17",
        "sixteen" to "16",
        "fifteen" to "15",
        "fourteen" to "14",
        "thirteen" to "13",
        "twelve" to "12",
        "eleven" to "11",
        "ten" to "10",
        "nine" to "9",
        "eight" to "8",
        "seven" to "7",
        "six" to "6",
        "five" to "5",
        "four" to "4",
        "three" to "3",
        "two" to "2",
        "one" to "1"
    )

    private data class DateExtractionResult(
        val dateMillis: Long?,
        val hasConfidentDate: Boolean,
        val cleanedText: String
    )

    private data class CategoryMappingRule(
        val keywords: List<String>,
        val candidateCategoryNames: List<String>,
        val defaultSubcategory: String,
        val preferredType: TransactionType? = null
    )

    private data class AccountMatch(
        val account: AccountEntity,
        val matchIndex: Int,
        val matchedAliases: List<String>
    )

    private fun convertBanglaDigits(input: String): String =
        input.map { banglaDigits[it] ?: it }.joinToString("")

    fun normalizeDigits(input: String): String {
        var text = convertBanglaDigits(input)
        // Convert shorthand like "5k" or "2.5k" (strictly word-boundary so "tk" is untouched)
        text = Regex("""\b(\d+(?:\.\d+)?)k\b""", RegexOption.IGNORE_CASE).replace(text) { match ->
            val value = match.groupValues[1].toDoubleOrNull()
            if (value != null && value > 0) {
                val expanded = (value * 1000.0).toLong()
                expanded.toString()
            } else {
                match.value
            }
        }
        // Convert "5 lakh" / "5 লাখ" / "5 লক্ষ"
        text = Regex("""\b(\d+(?:\.\d+)?)\s*(?:lakh|lac|লাখ|লক্ষ)\b""", RegexOption.IGNORE_CASE).replace(text) { match ->
            val value = match.groupValues[1].toDoubleOrNull()
            if (value != null && value > 0) {
                (value * 100_000.0).toLong().toString()
            } else {
                match.value
            }
        }
        for ((word, num) in banglaNumberWords) {
            if (text.contains(word)) {
                text = text.replace(word, " $num ")
            }
        }
        for ((phrase, num) in banglishNumberWords) {
            text = Regex("\\b${Regex.escape(phrase)}\\b", RegexOption.IGNORE_CASE).replace(text, num)
        }
        for ((phrase, num) in englishCompoundNumbers) {
            text = Regex("\\b${Regex.escape(phrase)}\\b", RegexOption.IGNORE_CASE).replace(text, num)
        }
        for ((word, num) in englishNumberWords) {
            text = Regex("\\b$word\\b", RegexOption.IGNORE_CASE).replace(text, num)
        }
        text = text.replace(Regex("\\s+"), " ").trim()
        return combineAdjacentCompoundNumbers(text)
    }

    /**
     * Combines adjacent round spoken number parts like "1000 500" -> "1500" or "300 50" -> "350"
     * (from phrases such as "এক হাজার পাঁচশো", "তিনশো পঞ্চাশ", "five hundred fifty")
     * without altering unrelated numbers separated by words.
     */
    private fun combineAdjacentCompoundNumbers(input: String): String {
        val tokens = input.split(" ").filter { it.isNotBlank() }
        if (tokens.size < 2) return input
        val out = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val currentVal = tokens[i].toLongOrNull()
            if (currentVal != null && currentVal >= 100 && i + 1 < tokens.size) {
                var sum = currentVal
                var consumed = 1
                var nextIdx = i + 1
                // Skip optional connector word ("and" / "এবং") between compound number parts
                while (nextIdx < tokens.size) {
                    val connector = tokens[nextIdx].equals("and", ignoreCase = true) ||
                        tokens[nextIdx] == "এবং"
                    val candidateIdx = if (connector && nextIdx + 1 < tokens.size) nextIdx + 1 else nextIdx
                    val nextVal = tokens[candidateIdx].toLongOrNull()
                    val canCombine = nextVal != null && nextVal > 0 && (
                        (sum % 1000L == 0L && nextVal < 1000L) ||
                            (sum % 100L == 0L && nextVal < 100L)
                        )
                    if (canCombine) {
                        sum += nextVal!!
                        consumed = (candidateIdx - i) + 1
                        nextIdx = candidateIdx + 1
                    } else {
                        break
                    }
                }
                out.add(sum.toString())
                i += consumed
            } else {
                out.add(tokens[i])
                i++
            }
        }
        return out.joinToString(" ")
    }

    /**
     * Safely parses user-edited amount text containing either Western or Bangla digits.
     */
    fun parseAmountText(amountText: String): Double {
        return try {
            val normalized = amountText.trim()
                .map { banglaDigits[it] ?: it }
                .joinToString("")
                .replace(",", "")
            normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        } catch (_: Exception) {
            0.0
        }
    }

    fun parse(
        spokenText: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        subcategories: List<SubcategoryEntity> = emptyList()
    ): ParsedVoiceTransaction {
        return try {
            parseInternal(spokenText, accounts, categories, referenceTimeMillis, subcategories)
        } catch (_: Exception) {
            ParsedVoiceTransaction(
                rawText = spokenText,
                amount = 0.0,
                type = TransactionType.EXPENSE,
                categoryName = "",
                subcategoryName = "",
                matchedAccountId = null,
                description = spokenText.trim(),
                dateMillis = null,
                hasConfidentAmount = false,
                hasConfidentCategory = false,
                hasConfidentAccount = false,
                hasConfidentDescription = spokenText.trim().length >= 2,
                hasConfidentDate = false
            )
        }
    }

    private fun extractSpokenDate(
        digitNormalizedInput: String,
        referenceTimeMillis: Long
    ): DateExtractionResult {
        var working = digitNormalizedInput
        val baseCal = Calendar.getInstance().apply { timeInMillis = referenceTimeMillis }

        fun millisWithDaysOffset(daysOffset: Int): Long {
            return (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, daysOffset)
            }.timeInMillis
        }

        fun millisForMonthDay(day: Int, monthZeroBased: Int, explicitYear: Int?): Long? {
            val maxDayInMonth = (baseCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                if (explicitYear != null) set(Calendar.YEAR, explicitYear)
                set(Calendar.MONTH, monthZeroBased)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
            if (day !in 1..maxDayInMonth) return null
            val target = (baseCal.clone() as Calendar).apply {
                if (explicitYear != null) {
                    set(Calendar.YEAR, explicitYear)
                }
                set(Calendar.MONTH, monthZeroBased)
                set(Calendar.DAY_OF_MONTH, day)
            }
            // If user spoke a month/day without a year and it's more than 1 day in the future,
            // assume the most recent past occurrence (previous year).
            if (explicitYear == null && target.timeInMillis > referenceTimeMillis + 86_400_000L) {
                target.add(Calendar.YEAR, -1)
            }
            return target.timeInMillis
        }

        val monthAliasMap = mapOf(
            "jan" to Calendar.JANUARY, "january" to Calendar.JANUARY,
            "জানু" to Calendar.JANUARY, "জানুয়ারি" to Calendar.JANUARY, "জানুয়ারি" to Calendar.JANUARY,
            "feb" to Calendar.FEBRUARY, "february" to Calendar.FEBRUARY,
            "ফেব্রু" to Calendar.FEBRUARY, "ফেব্রুয়ারি" to Calendar.FEBRUARY, "ফেব্রুয়ারি" to Calendar.FEBRUARY,
            "mar" to Calendar.MARCH, "march" to Calendar.MARCH, "মার্চ" to Calendar.MARCH,
            "apr" to Calendar.APRIL, "april" to Calendar.APRIL, "এপ্রিল" to Calendar.APRIL,
            "may" to Calendar.MAY, "মে" to Calendar.MAY,
            "jun" to Calendar.JUNE, "june" to Calendar.JUNE, "জুন" to Calendar.JUNE,
            "jul" to Calendar.JULY, "july" to Calendar.JULY, "জুলাই" to Calendar.JULY,
            "aug" to Calendar.AUGUST, "august" to Calendar.AUGUST, "আগস্ট" to Calendar.AUGUST, "অগাস্ট" to Calendar.AUGUST,
            "sep" to Calendar.SEPTEMBER, "sept" to Calendar.SEPTEMBER, "september" to Calendar.SEPTEMBER,
            "সেপ্টেম্বর" to Calendar.SEPTEMBER,
            "oct" to Calendar.OCTOBER, "october" to Calendar.OCTOBER, "অক্টোবর" to Calendar.OCTOBER,
            "nov" to Calendar.NOVEMBER, "november" to Calendar.NOVEMBER, "নভেম্বর" to Calendar.NOVEMBER,
            "dec" to Calendar.DECEMBER, "december" to Calendar.DECEMBER, "ডিসেম্বর" to Calendar.DECEMBER
        )
        val monthPatternPart = monthAliasMap.keys
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }

        // 1. ISO date: yyyy-MM-dd or yyyy/MM/dd
        val isoRegex = Regex("""\b(\d{4})[-/](\d{1,2})[-/](\d{1,2})\b""")
        isoRegex.find(working)?.let { match ->
            val year = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val day = match.groupValues[3].toIntOrNull()
            if (year != null && month != null && month in 1..12 && day != null) {
                val millis = millisForMonthDay(day, month - 1, year)
                if (millis != null) {
                    working = working.replaceRange(match.range, " ")
                    return DateExtractionResult(millis, true, working)
                }
            }
        }

        // 2. Numeric dd/MM/yyyy or dd-MM-yyyy
        val dmyRegex = Regex("""\b(\d{1,2})[-/](\d{1,2})[-/](\d{2,4})\b""")
        dmyRegex.find(working)?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val month = match.groupValues[2].toIntOrNull()
            val rawYear = match.groupValues[3].toIntOrNull()
            val year = if (rawYear != null && rawYear < 100) 2000 + rawYear else rawYear
            if (day != null && month != null && month in 1..12 && year != null) {
                val millis = millisForMonthDay(day, month - 1, year)
                if (millis != null) {
                    working = working.replaceRange(match.range, " ")
                    return DateExtractionResult(millis, true, working)
                }
            }
        }

        // 3. Day + Month (e.g. "12 dec", "on 5th of May 2026", "১৫ ডিসেম্বর")
        val dayMonthRegex = Regex(
            """(?:\bon\s+)?(?<!\d)(\d{1,2})(?:st|nd|rd|th)?(?:\s+of)?\s+($monthPatternPart)(?:\s*,?\s*(\d{4}))?(?=\s|$|,)""",
            RegexOption.IGNORE_CASE
        )
        dayMonthRegex.find(working)?.let { match ->
            val day = match.groupValues[1].toIntOrNull()
            val monthKey = match.groupValues[2].lowercase(Locale.getDefault())
            val monthIdx = monthAliasMap[monthKey]
            val year = match.groupValues[3].toIntOrNull()
            if (day != null && monthIdx != null) {
                val millis = millisForMonthDay(day, monthIdx, year)
                if (millis != null) {
                    working = working.replaceRange(match.range, " ")
                    return DateExtractionResult(millis, true, working)
                }
            }
        }

        // 4. Month + Day (e.g. "dec 12", "May 5th, 2026")
        val monthDayRegex = Regex(
            """(?:\bon\s+)?(?<!\S)($monthPatternPart)\s+(\d{1,2})(?:st|nd|rd|th)?(?!\d)(?:\s*,?\s*(\d{4}))?(?=\s|$|,)""",
            RegexOption.IGNORE_CASE
        )
        monthDayRegex.find(working)?.let { match ->
            val monthKey = match.groupValues[1].lowercase(Locale.getDefault())
            val monthIdx = monthAliasMap[monthKey]
            val day = match.groupValues[2].toIntOrNull()
            val year = match.groupValues[3].toIntOrNull()
            if (day != null && monthIdx != null) {
                val millis = millisForMonthDay(day, monthIdx, year)
                if (millis != null) {
                    working = working.replaceRange(match.range, " ")
                    return DateExtractionResult(millis, true, working)
                }
            }
        }

        // 5. Relative "N days ago" / "N দিন আগে" / "N din age"
        val smallWordToInt = mapOf(
            "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
            "six" to 6, "seven" to 7, "ten" to 10,
            "এক" to 1, "দুই" to 2, "তিন" to 3, "চার" to 4, "পাঁচ" to 5, "সাত" to 7,
            "ek" to 1, "dui" to 2, "tin" to 3, "char" to 4, "pach" to 5, "sat" to 7
        )
        val daysAgoRegex = Regex(
            """(?<!\S)(\d{1,3}|one|two|three|four|five|six|seven|ten|এক|দুই|তিন|চার|পাঁচ|সাত|ek|dui|tin|char|pach|sat)\s*(?:days?\s+ago|দিন\s+আগে|din\s+age)(?!\S)""",
            RegexOption.IGNORE_CASE
        )
        daysAgoRegex.find(working)?.let { match ->
            val rawNum = match.groupValues[1].lowercase(Locale.getDefault())
            val days = rawNum.toIntOrNull() ?: smallWordToInt[rawNum]
            if (days != null && days in 1..365) {
                working = working.replaceRange(match.range, " ")
                return DateExtractionResult(millisWithDaysOffset(-days), true, working)
            }
        }

        // 6. Day before yesterday
        val dayBeforeRegex = Regex(
            """(?<!\S)(?:day\s+before\s+yesterday|গতপরশু|গত\s+পরশু|পরশুদিন|পরশু|gotoporshu|goto\s+porshu|porshu)(?!\S)""",
            RegexOption.IGNORE_CASE
        )
        dayBeforeRegex.find(working)?.let { match ->
            working = working.replaceRange(match.range, " ")
            return DateExtractionResult(millisWithDaysOffset(-2), true, working)
        }

        // 7. Yesterday
        val yesterdayRegex = Regex(
            """(?<!\S)(?:yesterday's|yesterday|last\s+night|গতকালকের|গতকালকে|গতকাল|গত\s+কাল|gotokalke|gotokal|goto\s+kal)(?!\S)""",
            RegexOption.IGNORE_CASE
        )
        yesterdayRegex.find(working)?.let { match ->
            working = working.replaceRange(match.range, " ")
            return DateExtractionResult(millisWithDaysOffset(-1), true, working)
        }

        // 8. Day-of-month with "তারিখ" / "tarik" / "tarikh" or "on the 5th"
        val tarikRegex = Regex(
            """(?:(?:\bon\s+(?:the\s+)?(?<!\d)(\d{1,2})(?:st|nd|rd|th)(?!\S))|(?<!\d)(\d{1,2})\s*(?:তারিখের|তারিখে|তারিখ|tarikhe|tarikh|tarik)(?!\S))""",
            RegexOption.IGNORE_CASE
        )
        tarikRegex.find(working)?.let { match ->
            val day = (match.groupValues[1].ifEmpty { match.groupValues[2] }).toIntOrNull()
            if (day != null && day in 1..31) {
                val target = (baseCal.clone() as Calendar).apply {
                    val maxD = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxD))
                    if (timeInMillis > referenceTimeMillis + 86_400_000L) {
                        add(Calendar.MONTH, -1)
                    }
                }
                working = working.replaceRange(match.range, " ")
                return DateExtractionResult(target.timeInMillis, true, working)
            }
        }

        // 9. Today (strict token boundaries so "আজ" never matches inside "বাজার")
        val todayRegex = Regex(
            """(?<!\S)(?:today's|today|tonight|this\s+morning|this\s+evening|this\s+afternoon|আজকের|আজকে|আজ|আজি|ajker|ajke|ajk|aj)(?!\S)""",
            RegexOption.IGNORE_CASE
        )
        todayRegex.find(working)?.let { match ->
            working = working.replaceRange(match.range, " ")
            return DateExtractionResult(referenceTimeMillis, true, working)
        }

        return DateExtractionResult(null, false, working)
    }

    private fun parseInternal(
        spokenText: String,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        referenceTimeMillis: Long,
        subcategories: List<SubcategoryEntity> = emptyList()
    ): ParsedVoiceTransaction {
        val trimmedInput = spokenText.trim()
        if (trimmedInput.isBlank()) {
            return ParsedVoiceTransaction(
                rawText = spokenText,
                amount = 0.0,
                type = TransactionType.EXPENSE,
                categoryName = "",
                subcategoryName = "",
                matchedAccountId = null,
                description = "",
                dateMillis = null,
                hasConfidentAmount = false,
                hasConfidentCategory = false,
                hasConfidentAccount = false,
                hasConfidentDescription = false,
                hasConfidentDate = false
            )
        }

        // 0. Convert Bangla digits first, extract any spoken/numeric Date BEFORE amount extraction
        val digitConverted = convertBanglaDigits(trimmedInput)
        val dateExtraction = extractSpokenDate(digitConverted, referenceTimeMillis)
        val normalized = normalizeDigits(dateExtraction.cleanedText)
        val lower = normalized.lowercase(Locale.getDefault())

        // 1. Extract Amount (Supports comma-formatted numbers, decimals, and currency-adjacent preference)
        val currencyAdjacentRegex = Regex(
            """(?:(?:৳|\$|bdt|tk|taka|টাকা)\s*(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)|(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)\s*(?:৳|\$|bdt|tk|taka|টাকার|টাকা))""",
            RegexOption.IGNORE_CASE
        )
        val currencyAdjacentAmount = currencyAdjacentRegex.find(normalized)?.let { match ->
            val rawNum = match.groupValues[1].ifBlank { match.groupValues[2] }
            rawNum.replace(",", "").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        }

        val amountRegex = Regex("""(\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
        val matchedAmounts = amountRegex.findAll(normalized)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .filter { it.isFinite() && it > 0.0 }
            .toList()

        val amount = currencyAdjacentAmount ?: matchedAmounts.firstOrNull() ?: 0.0
        val hasConfidentAmount = amount > 0.0

        // 2. Match Account / Wallet ONLY when explicitly mentioned in speech (sorted by appearance order)
        val accountAliases = linkedMapOf(
            "bkash" to listOf("বিকাশের", "বিকাশে", "বিকাশ", "bikashe", "bkash e", "bkash er", "bikash", "bkash", "bikas"),
            "nagad" to listOf("নগদের", "নগদে", "নগদ", "nagade", "nogode", "nagad e", "nogod e", "nagad er", "nagad", "nogod"),
            "rocket" to listOf("রকেটের", "রকেটে", "রকেট", "rockete", "rocket e", "rocket", "roket"),
            "upay" to listOf("উপায়ে", "উপায়ে", "উপায়", "উপায়", "upaye", "upay e", "upay"),
            "cash" to listOf("নগদ টাকা", "নগদ ক্যাশ", "nagad taka", "ক্যাশের", "ক্যাশে", "ক্যাশ", "হাতে", "cashe", "cash e", "cash er", "cash", "pocket", "wallet"),
            "city" to listOf("সিটি ব্যাংক", "সিটি", "city bank", "city"),
            "brac" to listOf("ব্র্যাক ব্যাংক", "ব্র্যাক", "brac bank", "brac"),
            "dbbl" to listOf("ডাচ বাংলা", "dutch bangla", "dbbl"),
            "islami" to listOf("ইসলামী ব্যাংক", "islami bank"),
            "ebl" to listOf("ইস্টার্ন ব্যাংক", "eastern bank", "ebl"),
            "bank" to listOf("ব্যাংকের", "ব্যাংকে", "ব্যাংক", "banke", "bank e", "bank er", "bank"),
            "card" to listOf("ক্রেডিট কার্ড", "ডেবিট কার্ড", "কার্ডে", "কার্ড", "credit card", "debit card", "card e", "card")
        )

        // Mask "নগদ টাকা" / "নগদ ক্যাশ" / "nagad taka" before Nagad MFS lookup so physical cash isn't misread as Nagad wallet
        val lowerForNagadCheck = lower
            .replace("নগদ টাকা", "     ")
            .replace("নগদ ক্যাশ", "     ")
            .replace("nagad taka", "     ")

        fun findAliasMatchIndex(haystack: String, alias: String): Int {
            return if (alias.all { it.code < 128 }) {
                Regex("\\b${Regex.escape(alias)}\\b", RegexOption.IGNORE_CASE).find(haystack)?.range?.first ?: -1
            } else {
                Regex("(?<!\\S)${Regex.escape(alias)}(?!\\S)").find(haystack)?.range?.first
                    ?: haystack.indexOf(alias)
            }
        }

        val rawAccountMatches = mutableListOf<AccountMatch>()
        for (acc in accounts) {
            val accLower = acc.name.lowercase(Locale.getDefault()).trim()
            val matchedAliases = mutableListOf<String>()
            var earliestIdx = Int.MAX_VALUE

            if (accLower.isNotBlank()) {
                val directIdx = findAliasMatchIndex(lower, accLower)
                if (directIdx >= 0) {
                    earliestIdx = minOf(earliestIdx, directIdx)
                    matchedAliases.add(accLower)
                }
            }

            for ((key, aliases) in accountAliases) {
                if (accLower.contains(key)) {
                    val searchTarget = if (key == "nagad") lowerForNagadCheck else lower
                    for (alias in aliases) {
                        val idx = findAliasMatchIndex(searchTarget, alias)
                        if (idx >= 0) {
                            earliestIdx = minOf(earliestIdx, idx)
                            matchedAliases.add(alias)
                        }
                    }
                }
            }

            if (earliestIdx != Int.MAX_VALUE) {
                rawAccountMatches.add(
                    AccountMatch(
                        account = acc,
                        matchIndex = earliestIdx,
                        matchedAliases = matchedAliases.distinct()
                    )
                )
            }
        }

        // Sort by appearance index in speech; if two accounts matched the same token (e.g. generic "bank"),
        // prefer the one whose full name appeared explicitly in speech.
        val matchedAccountEntries = rawAccountMatches.sortedWith(
            compareBy<AccountMatch> { it.matchIndex }
                .thenByDescending { lower.contains(it.account.name.lowercase(Locale.getDefault())) }
        )
        val matchedAccounts = matchedAccountEntries.map { it.account }

        // 3. Detect Transaction Type (Transfer, Income, Expense)
        val hasTransferWord = lower.contains("transfer") ||
            lower.contains("ট্রান্সফার") ||
            lower.contains("স্থানান্তর")
        val hasBanglaTransferPrep = lower.contains("থেকে") &&
            (Regex("(?<!\\S)(?:তে|এ)(?!\\S)").containsMatchIn(lower) || lower.contains("ে "))
        val hasBanglishTransferPrep = Regex("""\btheke\b.*\b(e|te|to)\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower)
        val hasEnglishTransferPrep = Regex("""\bfrom\b.*\bto\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower) ||
            (matchedAccounts.size >= 2 && Regex("""\bto\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower))
        val hasSendWord = Regex("""\b(send|sent|move|moved)\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower) ||
            lower.contains("পাঠালাম") || lower.contains("পাঠিয়েছি") || lower.contains("পাঠিয়েছি")

        val isTransfer = hasTransferWord ||
            (matchedAccounts.size >= 2 && (hasBanglaTransferPrep || hasBanglishTransferPrep || hasEnglishTransferPrep || hasSendWord))

        val incomeAsciiKeywords = listOf(
            "income", "salary", "wage", "paycheck", "earned", "received", "credited",
            "bonus", "freelance", "dividend", "refund", "cashback", "commission",
            "profit", "interest", "gift received", "rental income",
            "beton", "peyechi", "peyesi", "pelam", "kamai", "lav", "munafa"
        )
        val incomeBanglaKeywords = listOf(
            "আয়", "আয়", "বেতন", "পেয়েছি", "পেয়েছি", "পেলাম", "বোনাস",
            "ইনকাম", "উপার্জন", "কমিশন", "ফ্রিল্যান্স", "ক্যাশব্যাক", "রিফান্ড", "মুনাফা", "উপহার পেলাম"
        )
        val isIncome = !isTransfer && (
            incomeAsciiKeywords.any { kw ->
                Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
            } || incomeBanglaKeywords.any { lower.contains(it) }
        )

        val type = when {
            isTransfer -> TransactionType.TRANSFER
            isIncome -> TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }

        val hasConfidentAccount = matchedAccountEntries.isNotEmpty()
        var primaryAccount = matchedAccountEntries.firstOrNull()?.account?.id
        var secondaryAccount = if (isTransfer && matchedAccountEntries.size >= 2) {
            matchedAccountEntries[1].account.id
        } else null

        // If user said "to <Dest> from <Src>", ensure From=Src and To=Dest
        if (isTransfer && matchedAccountEntries.size >= 2) {
            val fromIdx = Regex("""\bfrom\b""", RegexOption.IGNORE_CASE).find(lower)?.range?.first
                ?: lower.indexOf("থেকে").takeIf { it >= 0 }
                ?: Regex("""\btheke\b""", RegexOption.IGNORE_CASE).find(lower)?.range?.first
            val toIdx = Regex("""\bto\b""", RegexOption.IGNORE_CASE).find(lower)?.range?.first
            if (fromIdx != null && toIdx != null && toIdx < fromIdx) {
                val firstAcc = matchedAccountEntries[0]
                val secondAcc = matchedAccountEntries[1]
                if (firstAcc.matchIndex in toIdx until fromIdx && secondAcc.matchIndex > fromIdx) {
                    primaryAccount = secondAcc.account.id
                    secondaryAccount = firstAcc.account.id
                }
            }
        }

        // 4. Match Category & Subcategory ONLY when confidently identified
        var matchedCat = ""
        var matchedSub = ""
        var hasConfidentCategory = false

        val keywordToCategoryMap = listOf(
            // Food & Dining
            CategoryMappingRule(
                keywords = listOf(
                    "lunch", "dinner", "breakfast", "food", "meal", "restaurant", "burger", "pizza", "biriyani",
                    "biryani", "kacchi", "tehari", "khichuri", "coffee", "tea", "cha", "snacks", "snack", "bakery",
                    "cafe", "fast food", "dining", "iftaar", "iftar", "sehri", "nasta", "khabar", "hotel",
                    "খাবার", "দুপুরের খাবার", "রাতের খাবার", "সকালের নাস্তা", "লাঞ্চ", "ডিনার", "নাস্তা", "চা নাস্তা",
                    "রেস্টুরেন্ট", "বিরিয়ানি", "বিরিয়ানি", "চা", "কফি", "হোটেল", "ইফতার", "বিস্কুট", "মিষ্টি", "চিপস"
                ),
                candidateCategoryNames = listOf("Food & Dining", "Food", "Dining"),
                defaultSubcategory = "Restaurant",
                preferredType = TransactionType.EXPENSE
            ),
            // Groceries / Bazar
            CategoryMappingRule(
                keywords = listOf(
                    "grocery", "groceries", "supermarket", "vegetables", "fish", "meat", "milk", "eggs", "fruits", "rice",
                    "bazar", "bazaar", "kacha bazar", "mudir", "shobji", "sobji", "mach", "mangsho", "chal", "dal", "dim", "dudh",
                    "বাজার", "মুদি", "সবজি", "মাছ", "মাংস", "চাল", "ডাল", "তেল", "দুধ", "ডিম", "ফল", "ফলমূল", "কাঁচাবাজার"
                ),
                candidateCategoryNames = listOf("Groceries", "Grocery"),
                defaultSubcategory = "Market",
                preferredType = TransactionType.EXPENSE
            ),
            // Transport / Transportation
            CategoryMappingRule(
                keywords = listOf(
                    "uber", "pathao", "rickshaw", "riksha", "bus", "cng", "auto", "taxi", "train", "metro", "fuel", "octane",
                    "petrol", "fare", "transport", "transportation", "ride", "commute", "parking", "toll", "bhara", "vara",
                    "ভাড়া", "ভাড়া", "রিকশা", "অটো", "বাস", "সিএনজি", "উবার", "পাঠাও", "ট্রেন", "মেট্রো", "অকটেন", "পেট্রোল", "বাইক", "যাতায়াত", "যাতায়াত"
                ),
                candidateCategoryNames = listOf("Transportation", "Transport"),
                defaultSubcategory = "Commute",
                preferredType = TransactionType.EXPENSE
            ),
            // Health & Medical
            CategoryMappingRule(
                keywords = listOf(
                    "medicine", "medicines", "doctor", "hospital", "pharmacy", "medical", "clinic", "health", "checkup", "vitamin",
                    "oshudh", "osudh", "daktar", "oushodh", "oushod",
                    "ওষুধ", "ঔষধ", "ডাক্তার", "হাসপাতাল", "ফার্মেসি", "ফার্মেসী", "চিকিৎসা", "স্বাস্থ্য"
                ),
                candidateCategoryNames = listOf("Health & Medical", "Health", "Medical"),
                defaultSubcategory = "Medicines",
                preferredType = TransactionType.EXPENSE
            ),
            // Rent, Bills & Utilities
            CategoryMappingRule(
                keywords = listOf(
                    "rent", "house rent", "apartment", "maintenance", "service charge", "basha bhara", "basa vara", "mess bhara",
                    "electricity", "electric", "water", "gas", "internet", "wifi", "broadband", "mobile bill", "recharge",
                    "flexiload", "utility", "utilities", "bill", "bidyut", "current bill", "pani",
                    "বাসা ভাড়া", "বাসা ভাড়া", "বাড়ি ভাড়া", "বাড়ি ভাড়া", "সার্ভিস চার্জ",
                    "বিল", "বিদ্যুৎ", "কারেন্ট", "গ্যাস", "পানি", "ইন্টারনেট", "ওয়াইফাই", "ওয়াইফাই", "রিচার্জ", "মোবাইল বিল"
                ),
                candidateCategoryNames = listOf("Rent & Utilities", "Bills & Utilities", "Housing", "Utilities"),
                defaultSubcategory = "Utility",
                preferredType = TransactionType.EXPENSE
            ),
            // Shopping
            CategoryMappingRule(
                keywords = listOf(
                    "shopping", "clothes", "shirt", "pant", "shoes", "dress", "saree", "panjabi", "electronics", "gadget",
                    "accessories", "jama", "kapoor", "kapor", "juta",
                    "শপিং", "কেনাকাটা", "জামা", "কাপড়", "কাপড়", "জুতা", "পোশাক", "শাড়ি", "পাঞ্জাবি"
                ),
                candidateCategoryNames = listOf("Shopping"),
                defaultSubcategory = "Clothing",
                preferredType = TransactionType.EXPENSE
            ),
            // Personal Care
            CategoryMappingRule(
                keywords = listOf(
                    "salon", "haircut", "parlour", "cosmetics", "skincare", "spa", "grooming",
                    "সেলুন", "চুল কাটা", "প্রসাধন", "পার্লার"
                ),
                candidateCategoryNames = listOf("Personal Care", "Shopping"),
                defaultSubcategory = "Salon & Grooming",
                preferredType = TransactionType.EXPENSE
            ),
            // Education
            CategoryMappingRule(
                keywords = listOf(
                    "book", "books", "tuition", "course", "school", "college", "university", "coaching", "stationery", "exam",
                    "boi", "khata",
                    "বই", "টিউশন", "কোর্স", "স্কুল", "কলেজ", "ভার্সিটি", "কোচিং", "খাতা", "কলম", "পরীক্ষা"
                ),
                candidateCategoryNames = listOf("Education", "Other Expenses"),
                defaultSubcategory = "Tuition",
                preferredType = TransactionType.EXPENSE
            ),
            // Entertainment
            CategoryMappingRule(
                keywords = listOf(
                    "movie", "netflix", "spotify", "game", "concert", "cinema", "ticket", "subscription", "outing",
                    "মুভি", "সিনেমা", "নেটফ্লিক্স", "গেম", "টিকিট", "বিনোদন"
                ),
                candidateCategoryNames = listOf("Entertainment"),
                defaultSubcategory = "Subscriptions",
                preferredType = TransactionType.EXPENSE
            ),
            // Travel
            CategoryMappingRule(
                keywords = listOf(
                    "flight", "hotel", "resort", "tour", "trip", "travel", "air ticket", "bus ticket",
                    "ভ্রমণ", "ট্যুর", "রিসোর্ট"
                ),
                candidateCategoryNames = listOf("Travel"),
                defaultSubcategory = "Travel",
                preferredType = TransactionType.EXPENSE
            ),
            // Family
            CategoryMappingRule(
                keywords = listOf(
                    "family", "parents", "mother", "father", "baby", "child", "diaper",
                    "পরিবার", "বাবা", "মা", "সন্তান"
                ),
                candidateCategoryNames = listOf("Family"),
                defaultSubcategory = "Family Support",
                preferredType = TransactionType.EXPENSE
            ),
            // Debt Repayment
            CategoryMappingRule(
                keywords = listOf(
                    "emi", "installment", "loan", "debt repayment", "credit card bill",
                    "কিস্তি", "ঋণ পরিশোধ", "লোন"
                ),
                candidateCategoryNames = listOf("Debt Repayment"),
                defaultSubcategory = "Installment (EMI)",
                preferredType = TransactionType.EXPENSE
            ),
            // Salary / Bonus / Income
            CategoryMappingRule(
                keywords = listOf("salary", "wage", "paycheck", "beton", "বেতন", "মাসিক বেতন"),
                candidateCategoryNames = listOf("Salary"),
                defaultSubcategory = "Monthly Salary",
                preferredType = TransactionType.INCOME
            ),
            CategoryMappingRule(
                keywords = listOf("bonus", "বোনাস", "উৎসব বোনাস"),
                candidateCategoryNames = listOf("Bonus", "Salary"),
                defaultSubcategory = "Festival Bonus",
                preferredType = TransactionType.INCOME
            ),
            CategoryMappingRule(
                keywords = listOf("freelance", "project", "client", "upwork", "fiverr", "business", "consulting", "ফ্রিল্যান্স", "প্রজেক্ট", "ব্যবসা"),
                candidateCategoryNames = listOf("Business", "Freelance", "Other Income"),
                defaultSubcategory = "Client Projects",
                preferredType = TransactionType.INCOME
            ),
            CategoryMappingRule(
                keywords = listOf("gift received", "cashback", "refund", "dividend", "interest", "rental income", "ক্যাশব্যাক", "রিফান্ড", "উপহার পেলাম"),
                candidateCategoryNames = listOf("Other Income", "Gifts Received"),
                defaultSubcategory = "Miscellaneous",
                preferredType = TransactionType.INCOME
            )
        )

        val categoriesForType = categories.filter { cat ->
            when (type) {
                TransactionType.TRANSFER -> cat.isTransfer
                TransactionType.INCOME -> cat.isIncome && !cat.isTransfer
                else -> !cat.isIncome && !cat.isTransfer
            }
        }.ifEmpty { categories }

        fun findUserCategory(candidates: List<String>, pool: List<CategoryEntity>): CategoryEntity? {
            for (candidate in candidates) {
                val exact = pool.firstOrNull { it.name.equals(candidate, ignoreCase = true) }
                if (exact != null) return exact
            }
            for (candidate in candidates) {
                val firstWord = candidate.split(" ").first()
                val partial = pool.firstOrNull {
                    it.name.contains(candidate, ignoreCase = true) ||
                        (firstWord.length >= 4 && it.name.contains(firstWord, ignoreCase = true))
                }
                if (partial != null) return partial
            }
            return null
        }

        // First check rules matching detected type, then cross-type fallback if needed
        var matchedCatEntity: CategoryEntity? = null
        val orderedRules = keywordToCategoryMap.sortedByDescending { it.preferredType == type }
        for (rule in orderedRules) {
            if (type == TransactionType.TRANSFER) break
            val matchedKeyword = rule.keywords.firstOrNull { kw ->
                if (kw.all { it.code < 128 }) {
                    Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
                } else {
                    lower.contains(kw)
                }
            }
            if (matchedKeyword != null) {
                val userCat = findUserCategory(rule.candidateCategoryNames, categoriesForType)
                    ?: findUserCategory(rule.candidateCategoryNames, categories)
                matchedCatEntity = userCat
                matchedCat = userCat?.name ?: rule.candidateCategoryNames.first()
                matchedSub = resolveSmartSubcategory(
                    lowerText = lower,
                    categoryEntity = userCat,
                    categoryName = matchedCat,
                    defaultSubcategory = rule.defaultSubcategory,
                    allSubcategories = subcategories
                )
                hasConfidentCategory = true
                break
            }
        }

        if (!hasConfidentCategory) {
            for (cat in categoriesForType) {
                val catNameLower = cat.name.lowercase(Locale.getDefault())
                val catBn = cat.nameBn
                if ((catNameLower.isNotBlank() && lower.contains(catNameLower)) ||
                    (catBn.isNotBlank() && lower.contains(catBn))
                ) {
                    matchedCatEntity = cat
                    matchedCat = cat.name
                    matchedSub = resolveSmartSubcategory(
                        lowerText = lower,
                        categoryEntity = cat,
                        categoryName = cat.name,
                        defaultSubcategory = "General",
                        allSubcategories = subcategories
                    )
                    hasConfidentCategory = true
                    break
                }
            }
        }

        // Also check if user spoke an exact subcategory name even when category wasn't explicitly named
        if (!hasConfidentCategory && subcategories.isNotEmpty() && type != TransactionType.TRANSFER) {
            for (sub in subcategories) {
                val subLower = sub.name.lowercase(Locale.getDefault())
                val subBn = sub.nameBn
                val matched = (subLower.length >= 3 && Regex("\\b${Regex.escape(subLower)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)) ||
                    (subBn.isNotBlank() && lower.contains(subBn))
                if (matched) {
                    val parentCat = categoriesForType.firstOrNull { it.id == sub.categoryId }
                        ?: categories.firstOrNull { it.id == sub.categoryId }
                    if (parentCat != null) {
                        matchedCatEntity = parentCat
                        matchedCat = parentCat.name
                        matchedSub = sub.name
                        hasConfidentCategory = true
                        break
                    }
                }
            }
        }

        // 5. Build clean Title / Description without inventing text when empty
        val noisePatterns = listOf(
            Regex("""\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?"""),
            Regex("""(?<!\S)(?:টাকার|টাকা|৳|\$)(?!\S)"""),
            Regex("""\b(taka|tk|bd|bdt)\b""", RegexOption.IGNORE_CASE),
            Regex("""(?<!\S)(?:থেকে|দিয়ে|দিয়ে|তে|এ|জন্য|বাবদ|করেছি|করলাম|কিনেছি|কিনলাম|খরচ|হয়েছে|হয়েছে|দিলাম|দিয়েছি|দিয়েছি|পেলাম|পেয়েছি|পেয়েছি|পাঠালাম|পাঠিয়েছি|পাঠিয়েছি|ট্রান্সফার|স্থানান্তর)(?!\S)"""),
            Regex("""\b(from|to|with|using|for|in|by|via|at|on|of|the|spent|paid|bought|got|received|credited|transfer|transferred|send|sent|e|te|er|theke|thake|diye|dia|jonno|jonyo|babod|korsi|korlam|kineshi|kinlam|khoroch|dilam|diyesi|pelam|peyesi|peyechi|hoise|hoyeche)\b""", RegexOption.IGNORE_CASE)
        )

        var cleanedDesc = normalized

        // Strip matched account names & aliases longest-first so "nagad e" / "বিকাশে" never leaves fragments
        val allMatchedAccountTokens = matchedAccountEntries
            .flatMap { entry ->
                val list = mutableListOf(entry.account.name)
                list.addAll(entry.matchedAliases)
                list
            }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedByDescending { it.length }

        for (token in allMatchedAccountTokens) {
            cleanedDesc = if (token.all { it.code < 128 }) {
                cleanedDesc.replace(Regex("""\b${Regex.escape(token)}\b""", RegexOption.IGNORE_CASE), " ")
            } else {
                cleanedDesc.replace(Regex("""(?<!\S)${Regex.escape(token)}(?!\S)"""), " ")
                    .replace(Regex(Regex.escape(token), RegexOption.IGNORE_CASE), " ")
            }
        }

        for (pattern in noisePatterns) {
            cleanedDesc = pattern.replace(cleanedDesc, " ")
        }

        cleanedDesc = cleanedDesc
            .replace(Regex("""[^\p{L}\p{M}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val hasConfidentDescription = cleanedDesc.length >= 2
        val finalDescription = when {
            hasConfidentDescription -> cleanedDesc.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
            hasConfidentCategory -> matchedCat
            else -> ""
        }

        return ParsedVoiceTransaction(
            rawText = spokenText,
            amount = amount,
            type = type,
            categoryName = matchedCat,
            subcategoryName = matchedSub,
            matchedAccountId = primaryAccount,
            matchedToAccountId = secondaryAccount,
            description = finalDescription,
            dateMillis = dateExtraction.dateMillis,
            hasConfidentAmount = hasConfidentAmount,
            hasConfidentCategory = hasConfidentCategory,
            hasConfidentAccount = hasConfidentAccount,
            hasConfidentDescription = hasConfidentDescription || hasConfidentCategory,
            hasConfidentDate = dateExtraction.hasConfidentDate
        )
    }

    /**
     * Smartly matches the best subcategory for a given category based on spoken text
     * (Bangla, English, and Banglish keywords) and the user's configured SubcategoryEntity list.
     */
    fun resolveSmartSubcategory(
        lowerText: String,
        categoryEntity: CategoryEntity?,
        categoryName: String,
        defaultSubcategory: String,
        allSubcategories: List<SubcategoryEntity>
    ): String {
        val catSubs = if (categoryEntity != null) {
            allSubcategories
                .filter { it.categoryId == categoryEntity.id }
                .sortedBy { it.sortOrder }
        } else {
            emptyList()
        }

        fun matchesAnyKeyword(keywords: List<String>): Boolean {
            return keywords.any { kw ->
                if (kw.all { it.code < 128 }) {
                    Regex("\\b${Regex.escape(kw)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(lowerText)
                } else {
                    lowerText.contains(kw)
                }
            }
        }

        // 1. Check direct match against the user's actual subcategories for this category
        for (sub in catSubs) {
            val subLower = sub.name.lowercase(Locale.getDefault()).trim()
            val subBn = sub.nameBn.trim()
            val directMatch = (subLower.isNotBlank() && lowerText.contains(subLower)) ||
                (subBn.isNotBlank() && lowerText.contains(subBn))
            if (directMatch) return sub.name
        }

        // 2. Smart contextual keyword mapping across Bangla, English, and Banglish
        val contextualCandidates: List<Pair<List<String>, List<String>>> = listOf(
            // Health & Medical
            listOf("medicine", "medicines", "pharmacy", "vitamin", "tablet", "capsule", "syrup", "oshudh", "osudh", "oushodh", "oushod", "ওষুধ", "ঔষধ", "ফার্মেসি", "ফার্মেসী") to
                listOf("Medicines", "Medicine", "Pharmacy"),
            listOf("doctor", "clinic", "chamber", "visit", "consultation", "daktar", "ডাক্তার", "চেম্বার") to
                listOf("Doctor & Visits", "Doctor"),
            listOf("test", "diagnostic", "pathology", "xray", "x-ray", "blood test", "checkup", "টেস্ট", "পরীক্ষা", "ডায়াগনস্টিক") to
                listOf("Diagnostic & Tests", "Diagnostic", "Tests"),
            listOf("hospital", "admission", "surgery", "হাসপাতাল") to
                listOf("Hospital"),

            // Food & Dining
            listOf("coffee", "cafe", "tea", "cha", "latte", "espresso", "চা", "কফি", "ক্যাফে") to
                listOf("Cafes & Coffee", "Cafe", "Coffee"),
            listOf("burger", "pizza", "fries", "fast food", "sandwich", "shawarma", "ফাস্ট ফুড", "বার্গার", "পিজ্জা") to
                listOf("Fast Food"),
            listOf("fuchka", "chotpoti", "singara", "samosa", "jhalmuri", "street food", "ফুচকা", "চটপটি", "সিঙ্গারা", "স্ট্রিট ফুড") to
                listOf("Street Food"),
            listOf("lunch", "dinner", "breakfast", "restaurant", "biriyani", "biryani", "kacchi", "tehari", "khichuri", "meal", "hotel", "khabar", "nasta", "লাঞ্চ", "ডিনার", "নাস্তা", "রেস্টুরেন্ট", "রেস্তোরাঁ", "বিরিয়ানি", "বিরিয়ানি", "খাবার") to
                listOf("Restaurant"),

            // Groceries
            listOf("fish", "meat", "chicken", "beef", "mutton", "mach", "mangsho", "murgi", "গরু", "মুরগি", "মাছ", "মাংস") to
                listOf("Fish & Meat"),
            listOf("milk", "egg", "eggs", "butter", "cheese", "yogurt", "curd", "dudh", "dim", "দুধ", "ডিম", "দই", "মাখন") to
                listOf("Dairy & Eggs"),
            listOf("rice", "lentil", "dal", "oil", "flour", "sugar", "salt", "chal", "tel", "ata", "chini", "চাল", "ডাল", "তেল", "আটা", "চিনি", "লবণ") to
                listOf("Pantry Staples"),
            listOf("vegetable", "vegetables", "fruit", "fruits", "potato", "onion", "tomato", "shobji", "sobji", "fol", "alu", "peyaj", "সবজি", "শাকসবজি", "ফল", "ফলমূল", "আলু", "পেঁয়াজ") to
                listOf("Produce & Vegetables"),

            // Transportation
            listOf("fuel", "octane", "petrol", "diesel", "cng gas", "অকটেন", "পেট্রোল", "ডিজেল", "জ্বালানি", "জ্বালানী") to
                listOf("Fuel"),
            listOf("uber", "pathao", "ride", "taxi", "cab", "উবার", "পাঠাও", "রাইড") to
                listOf("Ride Sharing"),
            listOf("toll", "parking", "টোল", "পার্কিং") to
                listOf("Tolls & Parking"),
            listOf("bus", "train", "metro", "rickshaw", "riksha", "cng", "auto", "fare", "bhara", "vara", "বাস", "ট্রেন", "মেট্রো", "রিকশা", "সিএনজি", "অটো", "ভাড়া", "ভাড়া") to
                listOf("Public Transit", "Commute"),

            // Rent & Utilities
            listOf("rent", "house rent", "apartment", "basha bhara", "basa vara", "mess bhara", "বাসা ভাড়া", "বাসা ভাড়া", "বাড়ি ভাড়া", "বাড়ি ভাড়া") to
                listOf("House Rent"),
            listOf("electricity", "electric", "current bill", "bidyut", "desco", "dpdc", "palli bidyut", "বিদ্যুৎ", "কারেন্ট") to
                listOf("Electricity"),
            listOf("gas", "titas", "cylinder", "lpg", "গ্যাস") to
                listOf("Gas"),
            listOf("water", "wasa", "pani", "পানি", "ওয়াসা") to
                listOf("Water"),
            listOf("internet", "wifi", "broadband", "mb", "data pack", "ইন্টারনেট", "ওয়াইফাই", "ওয়াইফাই") to
                listOf("Internet"),

            // Shopping
            listOf("electronics", "gadget", "phone", "laptop", "charger", "headphone", "earbuds", "ইলেকট্রনিক্স", "ফোন", "চার্জার") to
                listOf("Electronics"),
            listOf("shoe", "shoes", "sandal", "sneakers", "footwear", "juta", "জুতা", "স্যান্ডেল") to
                listOf("Footwear"),
            listOf("kitchen", "home", "utensil", "furniture", "গৃহস্থালী", "ফার্নিচার") to
                listOf("Home & Kitchen"),
            listOf("shirt", "pant", "dress", "saree", "panjabi", "clothes", "clothing", "jama", "kapor", "kapoor", "জামা", "কাপড়", "কাপড়", "পোশাক", "শাড়ি", "পাঞ্জাবি") to
                listOf("Clothing"),

            // Personal Care
            listOf("salon", "haircut", "grooming", "shave", "parlour", "সেলুন", "চুল কাটা", "পার্লার") to
                listOf("Salon & Grooming"),
            listOf("cosmetics", "skincare", "soap", "shampoo", "facewash", "प्रसाधन", "প্রসাধন", "শ্যাম্পু", "সাবান") to
                listOf("Cosmetics & Toiletries"),
            listOf("spa", "massage", "wellness", "স্পা") to
                listOf("Spa & Wellness"),

            // Entertainment
            listOf("game", "gaming", "pubg", "steam", "গেম", "গেমিং") to
                listOf("Games & Gaming"),
            listOf("netflix", "spotify", "youtube", "prime", "streaming", "subscription", "নেটফ্লিক্স", "সাবস্ক্রিপশন") to
                listOf("Streaming Services", "Subscriptions"),
            listOf("concert", "event", "show", "ticket", "কনসার্ট", "ইভেন্ট", "টিকিট") to
                listOf("Concerts & Events"),
            listOf("movie", "cinema", "film", "মুভি", "সিনেমা") to
                listOf("Movies & Shows"),

            // Travel
            listOf("flight", "air ticket", "plane", "বিমান", "ফ্লাইট") to
                listOf("Flights & Long Distance"),
            listOf("hotel", "resort", "room", "হোটেল", "রিসোর্ট") to
                listOf("Hotel & Lodging"),
            listOf("tour", "sightseeing", "trip", "ট্যুর", "ভ্রমণ") to
                listOf("Sightseeing & Tours"),

            // Family
            listOf("parents", "mother", "father", "abbu", "ammu", "baba", "ma", "বাবা", "মা", "আব্বু", "আম্মু") to
                listOf("Parents Support"),
            listOf("child", "baby", "kid", "diaper", "school fee", "সন্তান", "বাচ্চা") to
                listOf("Children & Childcare"),

            // Debt Repayment
            listOf("credit card", "card bill", "ক্রেডিট কার্ড") to
                listOf("Credit Card Payment"),
            listOf("emi", "installment", "কিস্তি", "ইএমআই") to
                listOf("Installment (EMI)"),
            listOf("loan", "debt", "ঋণ", "লোন") to
                listOf("Loan Principal"),

            // Income
            listOf("overtime", "ওভারটাইম") to listOf("Overtime"),
            listOf("allowance", "ভাতা") to listOf("Allowances"),
            listOf("salary", "beton", "বেতন") to listOf("Monthly Salary"),
            listOf("bonus", "বোনাস") to listOf("Festival Bonus"),
            listOf("client", "project", "freelance", "upwork", "fiverr", "ফ্রিল্যান্স", "প্রজেক্ট") to listOf("Client Projects"),
            listOf("consulting", "পরামর্শ") to listOf("Consulting"),
            listOf("refund", "cashback", "রিফান্ড", "ক্যাশব্যাক") to listOf("Refunds & Cashbacks"),
            listOf("interest", "profit", "dividend", "মুনাফা", "সুদ") to listOf("Interest & Profit")
        )

        for ((kws, candidateSubNames) in contextualCandidates) {
            if (matchesAnyKeyword(kws)) {
                if (catSubs.isNotEmpty()) {
                    for (cand in candidateSubNames) {
                        val exact = catSubs.firstOrNull { it.name.equals(cand, ignoreCase = true) }
                        if (exact != null) return exact.name
                        val partial = catSubs.firstOrNull {
                            it.name.contains(cand, ignoreCase = true) || cand.contains(it.name, ignoreCase = true)
                        }
                        if (partial != null) return partial.name
                    }
                } else {
                    return candidateSubNames.first()
                }
            }
        }

        // 3. Fallback to matching defaultSubcategory against user's subcategories for this category
        if (catSubs.isNotEmpty()) {
            val exactDefault = catSubs.firstOrNull { it.name.equals(defaultSubcategory, ignoreCase = true) }
            if (exactDefault != null) return exactDefault.name
            val partialDefault = catSubs.firstOrNull {
                it.name.contains(defaultSubcategory, ignoreCase = true) ||
                    defaultSubcategory.contains(it.name, ignoreCase = true)
            }
            if (partialDefault != null) return partialDefault.name
            return catSubs.first().name
        }

        return defaultSubcategory
    }
}
