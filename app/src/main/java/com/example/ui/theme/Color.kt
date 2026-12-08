package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.ThemeColorOption

val RoyalIndigo = Color(0xFF4F46E5)
val ElectricViolet = Color(0xFF6366F1)
val RoyalIndigoDark = Color(0xFF4338CA)
val RoyalIndigoLight = Color(0xFFE0E7FF)
val RoyalIndigoGradientColors = listOf(RoyalIndigo, ElectricViolet)

val IncomeGreen = Color(0xFF10B981)
val IncomeGreenLight = Color(0xFFD1FAE5)
val ExpenseRed = Color(0xFFEF4444)
val ExpenseRedLight = Color(0xFFFEE2E2)
val TransferBlue = Color(0xFF3B82F6)
val TransferBlueLight = Color(0xFFDBEAFE)

// Global Light/Dark adaptive semantic colors: Expense = Red, Income = Green, Transfer = Blue
fun semanticIncomeColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF34D399) else Color(0xFF059669)

fun semanticIncomeEndColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF6EE7B7) else Color(0xFF10B981)

fun semanticIncomeGradient(isDark: Boolean): Brush =
    Brush.linearGradient(listOf(semanticIncomeColor(isDark), semanticIncomeEndColor(isDark)))

fun semanticIncomeHorizontalGradient(isDark: Boolean): Brush =
    Brush.horizontalGradient(listOf(semanticIncomeColor(isDark), semanticIncomeEndColor(isDark)))

fun semanticExpenseColor(isDark: Boolean): Color =
    if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)

fun semanticExpenseEndColor(isDark: Boolean): Color =
    if (isDark) Color(0xFFFB7185) else Color(0xFFEF4444)

fun semanticExpenseGradient(isDark: Boolean): Brush =
    Brush.linearGradient(listOf(semanticExpenseColor(isDark), semanticExpenseEndColor(isDark)))

fun semanticExpenseHorizontalGradient(isDark: Boolean): Brush =
    Brush.horizontalGradient(listOf(semanticExpenseColor(isDark), semanticExpenseEndColor(isDark)))

fun semanticTransferColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

fun semanticTransferEndColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF93C5FD) else Color(0xFF3B82F6)

fun semanticExpenseButtonColor(isDark: Boolean): Color =
    if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)

fun semanticExpenseButtonGradient(isDark: Boolean): Brush = Brush.linearGradient(
    if (isDark) listOf(Color(0xFFEF4444), Color(0xFFF43F5E))
    else listOf(Color(0xFFDC2626), Color(0xFFEF4444))
)

fun semanticIncomeButtonColor(isDark: Boolean): Color =
    if (isDark) Color(0xFF10B981) else Color(0xFF059669)

fun semanticIncomeButtonGradient(isDark: Boolean): Brush = Brush.linearGradient(
    if (isDark) listOf(Color(0xFF10B981), Color(0xFF059669))
    else listOf(Color(0xFF059669), Color(0xFF10B981))
)

val CardBorderLight = Color(0x1F6366F1)
val CardBackgroundLight = Color(0xFFFFFFFF)
val CardBackgroundDark = Color(0xFF1E1E2E)

// Crystal Liquid Bottom Navigation Tokens (Sky Cyan / Aqua)
val CrystalSkyCyan = Color(0xFF0284C7)
val CrystalSkyCyanDeep = Color(0xFF0369A1)
val CrystalSkyCyanBright = Color(0xFF38BDF8)
val CrystalAquaDeep = Color(0xFF0EA5E9)
val CrystalSkyCyanLightText = Color(0xFF7DD3FC)

fun getPrimaryColor(option: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO): Color = Color(option.primaryHex)
fun getSecondaryColor(option: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO): Color = Color(option.secondaryHex)
fun getPrimaryCtaGradientColors(option: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO): List<Color> =
    option.gradientHexes.map { Color(it) }
fun getPrimaryCtaGradientBrush(option: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO): Brush =
    Brush.linearGradient(colors = getPrimaryCtaGradientColors(option))

val AppGradients = object {
    val PrimaryCtaGradient = RoyalIndigoGradientColors
    val AuroraLight = listOf(
        Color(0xFFE0E7FF),
        Color(0xFFF3E8FF),
        Color(0xFFE0F2FE),
        Color(0xFFFDF4FF)
    )
    val AuroraDark = listOf(
        Color(0xFF0F172A),
        Color(0xFF1E1B4B),
        Color(0xFF1E293B),
        Color(0xFF0F172A)
    )
    val OceanWavesLight = listOf(
        Color(0xFFE0F2FE),
        Color(0xFFBAE6FD),
        Color(0xFFE0E7FF)
    )
    val SunsetMeshLight = listOf(
        Color(0xFFFFEDD5),
        Color(0xFFFEE2E2),
        Color(0xFFEDE9FE)
    )
    val EmeraldGlowLight = listOf(
        Color(0xFFD1FAE5),
        Color(0xFFA7F3D0),
        Color(0xFFE0F2FE)
    )
    val VioletAuroraLight = listOf(
        Color(0xFFEDE9FE),
        Color(0xFFDDD6FE),
        Color(0xFFFCE7F3)
    )
}
