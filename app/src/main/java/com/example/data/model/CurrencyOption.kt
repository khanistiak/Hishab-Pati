package com.example.data.model

import java.util.Locale

data class CurrencyOption(
    val code: String,
    val name: String,
    val nameBn: String,
    val symbol: String,
    val flag: String = "",
    val decimalPlaces: Int = 2
)

object SupportedCurrencies {
    private val rawCurrencies = listOf(
        // Core & Existing Currencies
        CurrencyOption("BDT", "Bangladeshi Taka", "বাংলাদেশী টাকা", "৳", "🇧🇩", decimalPlaces = 2),
        CurrencyOption("USD", "US Dollar", "মার্কিন ডলার", "$", "🇺🇸", decimalPlaces = 2),
        CurrencyOption("EUR", "Euro", "ইউরো", "€", "🇪🇺", decimalPlaces = 2),
        CurrencyOption("GBP", "British Pound", "ব্রিটিশ পাউন্ড", "£", "🇬🇧", decimalPlaces = 2),
        CurrencyOption("INR", "Indian Rupee", "ভারতীয় রুপি", "₹", "🇮🇳", decimalPlaces = 2),
        CurrencyOption("SAR", "Saudi Riyal", "সৌদি রিয়াল", "ر.س", "🇸🇦", decimalPlaces = 2),
        CurrencyOption("AED", "UAE Dirham", "সংযুক্ত আরব আমিরাত দিরহাম", "د.إ", "🇦🇪", decimalPlaces = 2),
        CurrencyOption("OMR", "Omani Rial", "ওমানি রিয়াল", "ر.ع.", "🇴🇲", decimalPlaces = 3),
        CurrencyOption("QAR", "Qatari Riyal", "কাতারি রিয়াল", "ر.ق", "🇶🇦", decimalPlaces = 2),
        CurrencyOption("KWD", "Kuwaiti Dinar", "কুয়েতি দিনার", "د.ك", "🇰🇼", decimalPlaces = 3),
        CurrencyOption("BHD", "Bahraini Dinar", "বাহরাইনি দিনার", "د.ب", "🇧🇭", decimalPlaces = 3),
        CurrencyOption("MYR", "Malaysian Ringgit", "মালয়েশিয়ান রিঙ্গিত", "RM", "🇲🇾", decimalPlaces = 2),
        CurrencyOption("SGD", "Singapore Dollar", "সিঙ্গাপুর ডলার", "S$", "🇸🇬", decimalPlaces = 2),
        CurrencyOption("JPY", "Japanese Yen", "জাপানি ইয়েন", "¥", "🇯🇵", decimalPlaces = 2),
        CurrencyOption("CNY", "Chinese Yuan", "চীনা ইউয়ান", "¥", "🇨🇳", decimalPlaces = 2),
        CurrencyOption("AUD", "Australian Dollar", "অস্ট্রেলিয়ান ডলার", "A$", "🇦🇺", decimalPlaces = 2),
        CurrencyOption("CAD", "Canadian Dollar", "কানাডিয়ান ডলার", "C$", "🇨🇦", decimalPlaces = 2),

        // Expanded Global, Asian, European & Middle East Currencies
        CurrencyOption("CHF", "Swiss Franc", "সুইস ফ্রাঁ", "CHF", "🇨🇭", decimalPlaces = 2),
        CurrencyOption("THB", "Thai Baht", "থাই বাথ", "฿", "🇹🇭", decimalPlaces = 2),
        CurrencyOption("KRW", "South Korean Won", "দক্ষিণ কোরিয়ান ওন", "₩", "🇰🇷", decimalPlaces = 2),
        CurrencyOption("IDR", "Indonesian Rupiah", "ইন্দোনেশিয়ান রুপিয়াহ", "Rp", "🇮🇩", decimalPlaces = 2),
        CurrencyOption("PHP", "Philippine Peso", "ফিলিপাইন পেসো", "₱", "🇵🇭", decimalPlaces = 2),
        CurrencyOption("VND", "Vietnamese Dong", "ভিয়েতনামী ডং", "₫", "🇻🇳", decimalPlaces = 2),
        CurrencyOption("TRY", "Turkish Lira", "তুর্কি লিরা", "₺", "🇹🇷", decimalPlaces = 2),
        CurrencyOption("EGP", "Egyptian Pound", "মিশরীয় পাউন্ড", "E£", "🇪🇬", decimalPlaces = 2),
        CurrencyOption("JOD", "Jordanian Dinar", "জর্ডানিয়ান দিনার", "د.ا", "🇯🇴", decimalPlaces = 3),
        CurrencyOption("PKR", "Pakistani Rupee", "পাকিস্তানি রুপি", "₨", "🇵🇰", decimalPlaces = 2),
        CurrencyOption("LKR", "Sri Lankan Rupee", "শ্রীলঙ্কান রুপি", "Rs", "🇱🇰", decimalPlaces = 2),
        CurrencyOption("NPR", "Nepalese Rupee", "নেপালি রুপি", "रू", "🇳🇵", decimalPlaces = 2),
        CurrencyOption("MVR", "Maldivian Rufiyaa", "মালদ্বীপ রুফিয়া", "Rf", "🇲🇻", decimalPlaces = 2),
        CurrencyOption("HKD", "Hong Kong Dollar", "হংকং ডলার", "HK$", "🇭🇰", decimalPlaces = 2),
        CurrencyOption("TWD", "New Taiwan Dollar", "তাইওয়ান ডলার", "NT$", "🇹🇼", decimalPlaces = 2),
        CurrencyOption("NZD", "New Zealand Dollar", "নিউজিল্যান্ড ডলার", "NZ$", "🇳🇿", decimalPlaces = 2),
        CurrencyOption("SEK", "Swedish Krona", "সুইডিশ ক্রোনা", "kr", "🇸🇪", decimalPlaces = 2),
        CurrencyOption("NOK", "Norwegian Krone", "নরওয়েজিয়ান ক্রোন", "kr", "🇳🇴", decimalPlaces = 2),
        CurrencyOption("DKK", "Danish Krone", "ড্যানিশ ক্রোন", "kr", "🇩🇰", decimalPlaces = 2),
        CurrencyOption("PLN", "Polish Zloty", "পোলিশ জ্লোটি", "zł", "🇵🇱", decimalPlaces = 2),
        CurrencyOption("ZAR", "South African Rand", "দক্ষিণ আফ্রিকান র্যান্ড", "R", "🇿🇦", decimalPlaces = 2),
        CurrencyOption("BRL", "Brazilian Real", "ব্রাজিলিয়ান রিয়াল", "R$", "🇧🇷", decimalPlaces = 2),
        CurrencyOption("MXN", "Mexican Peso", "মেক্সিকান পেসো", "Mex$", "🇲🇽", decimalPlaces = 2),
        CurrencyOption("RUB", "Russian Ruble", "রাশিয়ান রুবল", "₽", "🇷🇺", decimalPlaces = 2),
        CurrencyOption("NGN", "Nigerian Naira", "নাইজেরিয়ান নাইরা", "₦", "🇳🇬", decimalPlaces = 2),
        CurrencyOption("KES", "Kenyan Shilling", "কেনিয়ান শিলিং", "KSh", "🇰🇪", decimalPlaces = 2)
    )

    /**
     * Strictly deduplicated by uppercase currency code so no currency ever appears twice.
     */
    val allCurrencies: List<CurrencyOption> = rawCurrencies.distinctBy { it.code.trim().uppercase(Locale.US) }

    private val threeDecimalTokens = setOf(
        "OMR", "ر.ع.", "ر.ع",
        "KWD", "د.ك", "د.ك.", "KD",
        "BHD", "د.ب", "د.ب.", "BD",
        "JOD", "د.ا", "د.ا.", "JD"
    )

    fun isThreeDecimalCurrency(codeOrSymbol: String): Boolean {
        val token = codeOrSymbol.trim()
        if (token.isEmpty()) return false
        if (token in threeDecimalTokens || token.uppercase(Locale.US) in threeDecimalTokens) return true
        return allCurrencies.any {
            (it.code.equals(token, ignoreCase = true) || it.symbol == token) && it.decimalPlaces == 3
        }
    }

    fun decimalPlacesFor(codeOrSymbol: String): Int =
        if (isThreeDecimalCurrency(codeOrSymbol)) 3 else 2
}
