package com.example.data.model

enum class AccountType(val displayName: String, val displayNameBn: String) {
    BANK("Accounts", "অ্যাকাউন্ট"),
    CREDIT_CARD("Credit Card", "ক্রেডিট কার্ড"),
    CASH("Cash", "নগদ টাকা"),
    MFS("MFS", "মোবাইল ওয়ালেট"),
    OTHER("Others", "অন্যান্য")
}

enum class TransactionType(val displayName: String, val displayNameBn: String) {
    EXPENSE("Expense", "খরচ"),
    INCOME("Income", "আয়"),
    TRANSFER("Transfer", "স্থানান্তর"),
    LEND("Lend Money", "ধার দেওয়া"),
    BORROW("Borrow Money", "ধার নেওয়া"),
    CC_PAYMENT("Credit Card Payment", "ক্রেডিট কার্ড পরিশোধ")
}

enum class DebtType(val displayName: String, val displayNameBn: String) {
    LENT("You Lent", "আপনি ধার দিয়েছেন"),
    BORROWED("You Borrowed", "আপনি ধার নিয়েছেন")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা")
}

enum class ThemeMode(val displayName: String, val displayNameBn: String) {
    AUTO("Auto", "স্বয়ংক্রিয়"),
    LIGHT("Light", "লাইট"),
    DARK("Dark", "ডার্ক")
}

enum class ThemeColorOption(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val gradientHexes: List<Long> = listOf(primaryHex, secondaryHex)
) {
    ROYAL_INDIGO("Royal Indigo", 0xFF4F46E5, 0xFF6366F1),
    INDIGO_NIGHT("Indigo Night", 0xFF4F46E5, 0xFF6366F1),
    ROYAL_VIOLET("Royal Amethyst", 0xFF7C3AED, 0xFFA855F7, listOf(0xFF4C1D95, 0xFF7C3AED, 0xFFA855F7)),
    EMERALD_GREEN("Bangla Green", 0xFF059669, 0xFF10B981, listOf(0xFF047857, 0xFF059669, 0xFF10B981)),
    OCEAN_BLUE("Navy", 0xFF1E3A8A, 0xFF2563EB, listOf(0xFF0F2557, 0xFF1E3A8A, 0xFF2563EB)),
    SUNSET_ORANGE("Sunset", 0xFFEA580C, 0xFFF97316, listOf(0xFFC2410C, 0xFFEA580C, 0xFFF97316)),
    ROSE_PINK("Rose", 0xFFE11D48, 0xFF9333EA, listOf(0xFFBE123C, 0xFFE11D48, 0xFF9333EA)),
    AQUA_TEAL("Emerald Mint", 0xFF0D9488, 0xFF10B981, listOf(0xFF0F766E, 0xFF0D9488, 0xFF34D399)),
    GOLDEN_AMBER("Solar Amber", 0xFFD97706, 0xFFF59E0B, listOf(0xFFB45309, 0xFFD97706, 0xFFF59E0B)),
    CRIMSON_RED("Aurora Velvet", 0xFF9333EA, 0xFFDB2777, listOf(0xFF581C87, 0xFF9333EA, 0xFFDB2777)),
    LIME_FRESH("Botanical", 0xFF4D7C0F, 0xFF65A30D, listOf(0xFF365314, 0xFF4D7C0F, 0xFF65A30D)),
    SKY_CYAN("Ocean", 0xFF0284C7, 0xFF0D9488, listOf(0xFF0369A1, 0xFF0284C7, 0xFF0D9488)),
    CORAL_PEACH("Coral Dusk", 0xFFF43F5E, 0xFFFB923C, listOf(0xFFBE123C, 0xFFF43F5E, 0xFFFB923C)),
    GRAPHITE("Graphite", 0xFF334155, 0xFF475569, listOf(0xFF1E293B, 0xFF334155, 0xFF475569)),
    MIDNIGHT_ROSE("Midnight Rose", 0xFF9F1239, 0xFFDB2777, listOf(0xFF4C0519, 0xFF9F1239, 0xFFDB2777)),
    TEAL_AURORA("Teal Aurora", 0xFF0891B2, 0xFF2DD4BF, listOf(0xFF0F766E, 0xFF0891B2, 0xFF22D3EE)),
    WARM_TERRACOTTA("Warm Terracotta", 0xFFC2410C, 0xFFD97706, listOf(0xFF7C2D12, 0xFFC2410C, 0xFFD97706)),
    NORDIC_SLATE("Nordic Slate", 0xFF2B4C7E, 0xFF607D9E, listOf(0xFF1E3A5F, 0xFF2B4C7E, 0xFF64748B)),
    ROYAL_PLUM("Royal Plum", 0xFF701A75, 0xFFA21CAF, listOf(0xFF4A044E, 0xFF701A75, 0xFFA21CAF)),
    COPPER_BRONZE("Copper Bronze", 0xFF9A5523, 0xFFC97D3E, listOf(0xFF6B3410, 0xFF9A5523, 0xFFC97D3E)),
    COBALT_BLUE("Cobalt Blue", 0xFF2563EB, 0xFF3B82F6, listOf(0xFF1D4ED8, 0xFF2563EB, 0xFF60A5FA))
}

enum class BackgroundTextureOption(val displayName: String) {
    AURORA("Aurora"),
    WAVES("Waves"),
    DOTS("Dots"),
    GRID("Grid"),
    SILK_LINES("Silk lines"),
    PLAIN("Plain"),
    COLOUR_MESH("Colour mesh")
}

enum class AccountSortOption(
    val displayName: String,
    val subtitle: String,
    val displayNameBn: String,
    val subtitleBn: String
) {
    CUSTOM("Custom Order", "Manual user arrangement", "কাস্টম ক্রম", "ব্যবহারকারীর নিজস্ব সাজানো ক্রম"),
    BALANCE_DESC("Highest Balance", "Largest balance first", "সর্বোচ্চ ব্যালেন্স", "বড় ব্যালেন্স প্রথমে"),
    BALANCE_ASC("Lowest Balance", "Smallest balance first", "সর্বনিম্ন ব্যালেন্স", "ছোট ব্যালেন্স প্রথমে"),
    NAME_ASC("Name (A to Z)", "Alphabetical ascending", "নাম (A থেকে Z)", "বর্ণানুক্রমিক আরোহী"),
    NAME_DESC("Name (Z to A)", "Alphabetical descending", "নাম (Z থেকে A)", "বর্ণানুক্রমিক অবরোহী"),
    TYPE("Account Type", "Bank, Wallet, Cash, Credit Card", "অ্যাকাউন্টের ধরণ", "ব্যাংক, ওয়ালেট, ক্যাশ, ক্রেডিট কার্ড");

    fun getDisplayName(language: AppLanguage): String =
        if (language == AppLanguage.BANGLA) displayNameBn else displayName

    fun getSubtitle(language: AppLanguage): String =
        if (language == AppLanguage.BANGLA) subtitleBn else subtitle
}

fun AccountType.getDisplayName(language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) displayNameBn else displayName

fun TransactionType.getDisplayName(language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) displayNameBn else displayName

fun DebtType.getDisplayName(language: AppLanguage): String =
    if (language == AppLanguage.BANGLA) displayNameBn else displayName

