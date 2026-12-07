package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import java.util.concurrent.ConcurrentHashMap

val OutfitFontFamily: FontFamily = FontFamily(
    Font(resId = R.font.outfit_regular, weight = FontWeight.Normal),
    Font(resId = R.font.outfit_medium, weight = FontWeight.Medium),
    Font(resId = R.font.outfit_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.outfit_bold, weight = FontWeight.Bold)
)

val EnglishFontFamily: FontFamily = OutfitFontFamily

private val mixedTypefaceCache = ConcurrentHashMap<Pair<Int, Int>, Typeface>()

private object MixedOutfitBengaliTypefaceLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface {
        val mixedFont = font as? MixedOutfitBengaliFont ?: return Typeface.DEFAULT
        return loadMixedTypeface(
            context = context,
            outfitResId = mixedFont.outfitResId,
            bengaliResId = mixedFont.bengaliResId,
            weightValue = mixedFont.weight.weight
        )
    }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface =
        loadBlocking(context, font)

    private fun loadMixedTypeface(
        context: Context,
        @FontRes outfitResId: Int,
        @FontRes bengaliResId: Int,
        weightValue: Int
    ): Typeface {
        val cacheKey = outfitResId to bengaliResId
        mixedTypefaceCache[cacheKey]?.let { return it }

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val resources = context.resources
                val outfitFont = android.graphics.fonts.Font.Builder(resources, outfitResId)
                    .setWeight(weightValue)
                    .setSlant(android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val bengaliFont = android.graphics.fonts.Font.Builder(resources, bengaliResId)
                    .setWeight(weightValue)
                    .setSlant(android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val outfitFamily = android.graphics.fonts.FontFamily.Builder(outfitFont).build()
                val bengaliFamily = android.graphics.fonts.FontFamily.Builder(bengaliFont).build()
                Typeface.CustomFallbackBuilder(outfitFamily)
                    .addCustomFallback(bengaliFamily)
                    .setSystemFallback("sans-serif")
                    .build()
            } catch (_: Throwable) {
                loadFallbackTypeface(context, bengaliResId, outfitResId, weightValue)
            }
        } else {
            loadFallbackTypeface(context, bengaliResId, outfitResId, weightValue)
        }

        mixedTypefaceCache.putIfAbsent(cacheKey, resolved)
        return resolved
    }

    private fun loadFallbackTypeface(
        context: Context,
        @FontRes primaryFallbackResId: Int,
        @FontRes secondaryFallbackResId: Int,
        weightValue: Int
    ): Typeface {
        val base = runCatching { ResourcesCompat.getFont(context, primaryFallbackResId) }.getOrNull()
            ?: runCatching { ResourcesCompat.getFont(context, secondaryFallbackResId) }.getOrNull()
            ?: Typeface.DEFAULT
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, weightValue, false)
        } else {
            val style = if (weightValue >= 600) Typeface.BOLD else Typeface.NORMAL
            Typeface.create(base, style)
        }
    }
}

@OptIn(ExperimentalTextApi::class)
private class MixedOutfitBengaliFont(
    override val weight: FontWeight,
    @FontRes val outfitResId: Int,
    @FontRes val bengaliResId: Int,
    override val style: FontStyle = FontStyle.Normal
) : AndroidFont(
    loadingStrategy = FontLoadingStrategy.Blocking,
    typefaceLoader = MixedOutfitBengaliTypefaceLoader,
    variationSettings = FontVariation.Settings()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MixedOutfitBengaliFont) return false
        return weight == other.weight &&
            style == other.style &&
            outfitResId == other.outfitResId &&
            bengaliResId == other.bengaliResId
    }

    override fun hashCode(): Int {
        var result = weight.hashCode()
        result = 31 * result + style.hashCode()
        result = 31 * result + outfitResId
        result = 31 * result + bengaliResId
        return result
    }
}

// Primary Outfit (Latin/English & ASCII numerals) with Noto Sans Bengali fallback (Bengali script, numerals, ৳)
val NotoSansBengaliFontFamily: FontFamily = FontFamily(
    MixedOutfitBengaliFont(
        weight = FontWeight.Normal,
        outfitResId = R.font.outfit_regular,
        bengaliResId = R.font.noto_sans_bengali_regular
    ),
    MixedOutfitBengaliFont(
        weight = FontWeight.Medium,
        outfitResId = R.font.outfit_medium,
        bengaliResId = R.font.noto_sans_bengali_medium
    ),
    MixedOutfitBengaliFont(
        weight = FontWeight.SemiBold,
        outfitResId = R.font.outfit_semibold,
        bengaliResId = R.font.noto_sans_bengali_semibold
    ),
    MixedOutfitBengaliFont(
        weight = FontWeight.Bold,
        outfitResId = R.font.outfit_bold,
        bengaliResId = R.font.noto_sans_bengali_bold
    )
)

val BengaliFontFamily: FontFamily = NotoSansBengaliFontFamily

private val BaseTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
)

private fun Typography.withFontFamily(fontFamily: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = fontFamily),
    displayMedium = displayMedium.copy(fontFamily = fontFamily),
    displaySmall = displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = titleLarge.copy(fontFamily = fontFamily),
    titleMedium = titleMedium.copy(fontFamily = fontFamily),
    titleSmall = titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = bodySmall.copy(fontFamily = fontFamily),
    labelLarge = labelLarge.copy(fontFamily = fontFamily),
    labelMedium = labelMedium.copy(fontFamily = fontFamily),
    labelSmall = labelSmall.copy(fontFamily = fontFamily)
)

// Complete Material 3 typography using Outfit for English & Latin UI
val Typography: Typography = BaseTypography.withFontFamily(OutfitFontFamily)

// Complete Material 3 typography using Outfit for Latin/English + Noto Sans Bengali for Bengali UI & numerals
val BengaliTypography: Typography = BaseTypography.withFontFamily(NotoSansBengaliFontFamily)

fun appTypography(language: AppLanguage): Typography =
    if (language == AppLanguage.BANGLA) BengaliTypography else Typography

fun containsBengaliScript(text: String): Boolean =
    text.any { ch ->
        (ch in '\u0980'..'\u09FF') && ch != '\u09F3' && ch != '\u09F2'
    }

fun bilingualFontFamily(
    text: String,
    fallback: FontFamily? = null
): FontFamily? = if (containsBengaliScript(text)) NotoSansBengaliFontFamily else fallback