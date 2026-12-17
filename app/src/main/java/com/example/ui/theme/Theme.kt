package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.local.CategoryCardDesigns
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundTextureOption
import com.example.data.model.ThemeColorOption
import com.example.data.model.ThemeMode
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.FrostedBackdropState
import com.example.ui.components.LocalFrostedBackdropState
import com.example.ui.components.recordFrostedBackground

val LocalPrimaryCtaGradient = compositionLocalOf<Brush> {
    Brush.linearGradient(colors = RoyalIndigoGradientColors)
}

val LocalIsDarkTheme = staticCompositionLocalOf<Boolean?> { null }

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

val LocalThemeColorOption = compositionLocalOf { ThemeColorOption.ROYAL_INDIGO }

val LocalCategoryCardDesigns = compositionLocalOf { CategoryCardDesigns() }

fun ThemeColorOption.isRoyalIndigoSignature(): Boolean =
    this == ThemeColorOption.ROYAL_INDIGO || this == ThemeColorOption.INDIGO_NIGHT

/**
 * Curated ambient background and surface palette for each theme option.
 * Royal Indigo & Indigo Night keep their exact signature colors untouched;
 * every other theme gets a smooth, luminous multi-stop pastel aurora in Light Mode
 * and a rich, theme-tinted atmospheric depth in Dark Mode with zero leftover indigo cast.
 */
data class ThemeAmbientPalette(
    val lightAuroraStops: List<Color>,
    val lightWaveStops: List<Color>,
    val lightTopLeftBloom: List<Color>,
    val lightTopRightBloom: List<Color>,
    val lightCanvas: Color,
    val lightSurfaceVariant: Color,
    val darkGradientStops: List<Color>,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceVariant: Color
)

fun ThemeColorOption.ambientPalette(): ThemeAmbientPalette = when (this) {
    ThemeColorOption.ROYAL_INDIGO,
    ThemeColorOption.INDIGO_NIGHT -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFE0E7FF),
            Color(0xFFFCE7F3),
            Color(0xFFEFF6FF),
            Color(0xFFF8FAFC)
        ),
        lightWaveStops = listOf(
            Color(0xFFE0F2FE),
            Color(0xFFEDE9FE),
            Color(0xFFF0FDF4)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF4F46E5),
            Color(0xFF6366F1),
            Color(0xFFE0E7FF)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFF43F5E),
            Color(0xFFFB7185),
            Color(0xFFFBCFE8)
        ),
        lightCanvas = Color(0xFFF8FAFC),
        lightSurfaceVariant = Color(0xFFF1F5F9),
        darkGradientStops = listOf(
            Color(0xFF090D16),
            Color(0xFF111827),
            Color(0xFF0B132B)
        ),
        darkBackground = Color(0xFF0B132B),
        darkSurface = Color(0xFF1E293B),
        darkSurfaceVariant = Color(0xFF334155)
    )

    // Bangla Green: refined emerald-sage to fresh mint pastel aurora
    ThemeColorOption.EMERALD_GREEN -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD6F5E3),
            Color(0xFFE3F9EC),
            Color(0xFFEEFBF3),
            Color(0xFFF7FBF9)
        ),
        lightWaveStops = listOf(
            Color(0xFFD1FAE5),
            Color(0xFFE0F7EC),
            Color(0xFFF2FBF6)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF059669),
            Color(0xFF10B981),
            Color(0xFFD1FAE5)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF0D9488),
            Color(0xFF34D399),
            Color(0xFFCCFBF1)
        ),
        lightCanvas = Color(0xFFF7FBF9),
        lightSurfaceVariant = Color(0xFFEBF5F0),
        darkGradientStops = listOf(
            Color(0xFF07130E),
            Color(0xFF0C1E17),
            Color(0xFF091712)
        ),
        darkBackground = Color(0xFF091712),
        darkSurface = Color(0xFF13261F),
        darkSurfaceVariant = Color(0xFF1F3B31)
    )

    // Teal Aurora: luminous deep teal to crystalline cyan-aqua mist
    ThemeColorOption.TEAL_AURORA -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD2F4F4),
            Color(0xFFE0F7FA),
            Color(0xFFEDFBFD),
            Color(0xFFF7FCFC)
        ),
        lightWaveStops = listOf(
            Color(0xFFCCFBF1),
            Color(0xFFCFFAFE),
            Color(0xFFF0FDFA)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF0F766E),
            Color(0xFF14B8A6),
            Color(0xFFCCFBF1)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF06B6D4),
            Color(0xFF22D3EE),
            Color(0xFFCFFAFE)
        ),
        lightCanvas = Color(0xFFF7FCFC),
        lightSurfaceVariant = Color(0xFFEAF6F6),
        darkGradientStops = listOf(
            Color(0xFF061214),
            Color(0xFF0B1F22),
            Color(0xFF08181B)
        ),
        darkBackground = Color(0xFF08181B),
        darkSurface = Color(0xFF12272B),
        darkSurfaceVariant = Color(0xFF1E3C42)
    )

    // Midnight Rose: soft velvet rose-berry to warm blush silk
    ThemeColorOption.MIDNIGHT_ROSE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFADCE5),
            Color(0xFFFDE8EF),
            Color(0xFFFEF2F6),
            Color(0xFFFCF8F9)
        ),
        lightWaveStops = listOf(
            Color(0xFFFECDD3),
            Color(0xFFFCE7F3),
            Color(0xFFFFF1F2)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF9F1239),
            Color(0xFFE11D48),
            Color(0xFFFECDD3)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFF43F5E),
            Color(0xFFFB7185),
            Color(0xFFFCE7F3)
        ),
        lightCanvas = Color(0xFFFCF8F9),
        lightSurfaceVariant = Color(0xFFF7EDF0),
        darkGradientStops = listOf(
            Color(0xFF15080C),
            Color(0xFF220D15),
            Color(0xFF1A0A10)
        ),
        darkBackground = Color(0xFF1A0A10),
        darkSurface = Color(0xFF2B141D),
        darkSurfaceVariant = Color(0xFF42212E)
    )

    // Warm Terracotta: sun-baked apricot clay to soft sandstone cream
    ThemeColorOption.WARM_TERRACOTTA -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFCE3D2),
            Color(0xFFFEEFE2),
            Color(0xFFFFF6EE),
            Color(0xFFFCF9F6)
        ),
        lightWaveStops = listOf(
            Color(0xFFFED7AA),
            Color(0xFFFEF3C7),
            Color(0xFFFFF7ED)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFC2410C),
            Color(0xFFEA580C),
            Color(0xFFFED7AA)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFD97706),
            Color(0xFFF59E0B),
            Color(0xFFFEF3C7)
        ),
        lightCanvas = Color(0xFFFCF9F6),
        lightSurfaceVariant = Color(0xFFF7EFE9),
        darkGradientStops = listOf(
            Color(0xFF150B06),
            Color(0xFF23130A),
            Color(0xFF1B0E08)
        ),
        darkBackground = Color(0xFF1B0E08),
        darkSurface = Color(0xFF2C1910),
        darkSurfaceVariant = Color(0xFF43281B)
    )

    // Nordic Slate: crisp Scandinavian fjord blue to misty arctic slate
    ThemeColorOption.NORDIC_SLATE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFDCE7F5),
            Color(0xFFE7EFF9),
            Color(0xFFF1F6FB),
            Color(0xFFF8FAFC)
        ),
        lightWaveStops = listOf(
            Color(0xFFDBEAFE),
            Color(0xFFE2E8F0),
            Color(0xFFF1F5F9)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF2B4C7E),
            Color(0xFF4A6FA5),
            Color(0xFFDBEAFE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF3B82F6),
            Color(0xFF60A5FA),
            Color(0xFFE0F2FE)
        ),
        lightCanvas = Color(0xFFF8FAFC),
        lightSurfaceVariant = Color(0xFFEDF2F7),
        darkGradientStops = listOf(
            Color(0xFF0A1017),
            Color(0xFF111A26),
            Color(0xFF0D151F)
        ),
        darkBackground = Color(0xFF0D151F),
        darkSurface = Color(0xFF172332),
        darkSurfaceVariant = Color(0xFF26384E)
    )

    // Ocean (SKY_CYAN): breezy sky cyan to glacial azure mist
    ThemeColorOption.SKY_CYAN -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD6F0FE),
            Color(0xFFE4F6FF),
            Color(0xFFF0FAFF),
            Color(0xFFF7FBFE)
        ),
        lightWaveStops = listOf(
            Color(0xFFE0F2FE),
            Color(0xFFCFFAFE),
            Color(0xFFF0F9FF)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF0284C7),
            Color(0xFF0EA5E9),
            Color(0xFFE0F2FE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF06B6D4),
            Color(0xFF38BDF8),
            Color(0xFFCFFAFE)
        ),
        lightCanvas = Color(0xFFF7FBFE),
        lightSurfaceVariant = Color(0xFFEAF4FA),
        darkGradientStops = listOf(
            Color(0xFF061118),
            Color(0xFF0B1D28),
            Color(0xFF081620)
        ),
        darkBackground = Color(0xFF081620),
        darkSurface = Color(0xFF122534),
        darkSurfaceVariant = Color(0xFF1E3B50)
    )

    // Sunset (SUNSET_ORANGE): warm tangerine glow to golden peach mist
    ThemeColorOption.SUNSET_ORANGE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFEE5D3),
            Color(0xFFFEF0E1),
            Color(0xFFFFF7EE),
            Color(0xFFFCF9F6)
        ),
        lightWaveStops = listOf(
            Color(0xFFFED7AA),
            Color(0xFFFDE68A),
            Color(0xFFFFFBEB)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFEA580C),
            Color(0xFFF97316),
            Color(0xFFFED7AA)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFF59E0B),
            Color(0xFFFBBF24),
            Color(0xFFFEF3C7)
        ),
        lightCanvas = Color(0xFFFCF9F6),
        lightSurfaceVariant = Color(0xFFF8EFE8),
        darkGradientStops = listOf(
            Color(0xFF160B06),
            Color(0xFF24130A),
            Color(0xFF1C0E07)
        ),
        darkBackground = Color(0xFF1C0E07),
        darkSurface = Color(0xFF2D190F),
        darkSurfaceVariant = Color(0xFF452819)
    )

    // Rose (ROSE_PINK): vibrant petal pink to soft blossom mist
    ThemeColorOption.ROSE_PINK -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFCDCE7),
            Color(0xFFFEE8F0),
            Color(0xFFFFF2F7),
            Color(0xFFFCF8FA)
        ),
        lightWaveStops = listOf(
            Color(0xFFFECDD3),
            Color(0xFFFBCFE8),
            Color(0xFFFFF1F2)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFE11D48),
            Color(0xFFF43F5E),
            Color(0xFFFECDD3)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFEC4899),
            Color(0xFFF472B6),
            Color(0xFFFCE7F3)
        ),
        lightCanvas = Color(0xFFFCF8FA),
        lightSurfaceVariant = Color(0xFFF7ECF1),
        darkGradientStops = listOf(
            Color(0xFF16080E),
            Color(0xFF240D17),
            Color(0xFF1B0A12)
        ),
        darkBackground = Color(0xFF1B0A12),
        darkSurface = Color(0xFF2C141F),
        darkSurfaceVariant = Color(0xFF442031)
    )

    // Aurora Velvet (CRIMSON_RED): magenta-orchid to soft plum-lavender silk
    ThemeColorOption.CRIMSON_RED -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFF9DDF0),
            Color(0xFFF3E6FB),
            Color(0xFFFAF1FC),
            Color(0xFFFCF8FB)
        ),
        lightWaveStops = listOf(
            Color(0xFFFBCFE8),
            Color(0xFFF3E8FF),
            Color(0xFFFDF2F8)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFDB2777),
            Color(0xFFEC4899),
            Color(0xFFFBCFE8)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF9333EA),
            Color(0xFFA855F7),
            Color(0xFFF3E8FF)
        ),
        lightCanvas = Color(0xFFFCF8FB),
        lightSurfaceVariant = Color(0xFFF6ECF5),
        darkGradientStops = listOf(
            Color(0xFF150814),
            Color(0xFF220E22),
            Color(0xFF190A1A)
        ),
        darkBackground = Color(0xFF190A1A),
        darkSurface = Color(0xFF29142B),
        darkSurfaceVariant = Color(0xFF3F2042)
    )

    // Royal Amethyst (ROYAL_VIOLET): amethyst orchid to soft lilac mist
    ThemeColorOption.ROYAL_VIOLET -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFE9DFFE),
            Color(0xFFF1EAFE),
            Color(0xFFF7F3FF),
            Color(0xFFFAF8FC)
        ),
        lightWaveStops = listOf(
            Color(0xFFEDE9FE),
            Color(0xFFF3E8FF),
            Color(0xFFFAF5FF)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF6D28D9),
            Color(0xFF8B5CF6),
            Color(0xFFEDE9FE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF9333EA),
            Color(0xFFA855F7),
            Color(0xFFF3E8FF)
        ),
        lightCanvas = Color(0xFFFAF8FC),
        lightSurfaceVariant = Color(0xFFF1ECF9),
        darkGradientStops = listOf(
            Color(0xFF10091A),
            Color(0xFF1A0F2A),
            Color(0xFF140C21)
        ),
        darkBackground = Color(0xFF140C21),
        darkSurface = Color(0xFF211634),
        darkSurfaceVariant = Color(0xFF33234E)
    )

    // Midnight Iris (OCEAN_BLUE): cobalt sapphire to clear sky-blue mist
    ThemeColorOption.OCEAN_BLUE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD9E8FE),
            Color(0xFFE6F0FF),
            Color(0xFFF1F6FF),
            Color(0xFFF8FAFD)
        ),
        lightWaveStops = listOf(
            Color(0xFFDBEAFE),
            Color(0xFFE0F2FE),
            Color(0xFFEFF6FF)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF1D4ED8),
            Color(0xFF3B82F6),
            Color(0xFFDBEAFE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF0284C7),
            Color(0xFF60A5FA),
            Color(0xFFE0F2FE)
        ),
        lightCanvas = Color(0xFFF8FAFD),
        lightSurfaceVariant = Color(0xFFECF2FA),
        darkGradientStops = listOf(
            Color(0xFF070F1C),
            Color(0xFF0D1A2E),
            Color(0xFF0A1424)
        ),
        darkBackground = Color(0xFF0A1424),
        darkSurface = Color(0xFF14233A),
        darkSurfaceVariant = Color(0xFF213757)
    )

    // Emerald Mint (AQUA_TEAL): seafoam jade to cool mint-aqua mist
    ThemeColorOption.AQUA_TEAL -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD3F6EE),
            Color(0xFFE2F9F4),
            Color(0xFFEEFCF8),
            Color(0xFFF7FCFA)
        ),
        lightWaveStops = listOf(
            Color(0xFFCCFBF1),
            Color(0xFFD1FAE5),
            Color(0xFFF0FDFA)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF0D9488),
            Color(0xFF14B8A6),
            Color(0xFFCCFBF1)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF10B981),
            Color(0xFF2DD4BF),
            Color(0xFFD1FAE5)
        ),
        lightCanvas = Color(0xFFF7FCFA),
        lightSurfaceVariant = Color(0xFFEAF6F3),
        darkGradientStops = listOf(
            Color(0xFF061311),
            Color(0xFF0B201D),
            Color(0xFF081917)
        ),
        darkBackground = Color(0xFF081917),
        darkSurface = Color(0xFF122825),
        darkSurfaceVariant = Color(0xFF1E3E3A)
    )

    // Solar Amber (GOLDEN_AMBER): warm honey gold to sunlit champagne cream
    ThemeColorOption.GOLDEN_AMBER -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFDECC8),
            Color(0xFFFEF3DC),
            Color(0xFFFFF8EB),
            Color(0xFFFCFAF6)
        ),
        lightWaveStops = listOf(
            Color(0xFFFEF3C7),
            Color(0xFFFDE68A),
            Color(0xFFFFFBEB)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFD97706),
            Color(0xFFF59E0B),
            Color(0xFFFEF3C7)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFEA580C),
            Color(0xFFFBBF24),
            Color(0xFFFDE68A)
        ),
        lightCanvas = Color(0xFFFCFAF6),
        lightSurfaceVariant = Color(0xFFF7F1E6),
        darkGradientStops = listOf(
            Color(0xFF150F06),
            Color(0xFF23190A),
            Color(0xFF1A1308)
        ),
        darkBackground = Color(0xFF1A1308),
        darkSurface = Color(0xFF2B200F),
        darkSurfaceVariant = Color(0xFF423219)
    )

    // Coral Dusk (CORAL_PEACH): warm coral-rose to soft peach sorbet
    ThemeColorOption.CORAL_PEACH -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFFDDDE0),
            Color(0xFFFEEBE3),
            Color(0xFFFFF4F0),
            Color(0xFFFCF8F7)
        ),
        lightWaveStops = listOf(
            Color(0xFFFECDD3),
            Color(0xFFFED7AA),
            Color(0xFFFFF1F2)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFFF43F5E),
            Color(0xFFFB7185),
            Color(0xFFFECDD3)
        ),
        lightTopRightBloom = listOf(
            Color(0xFFFB923C),
            Color(0xFFFDBA74),
            Color(0xFFFED7AA)
        ),
        lightCanvas = Color(0xFFFCF8F7),
        lightSurfaceVariant = Color(0xFFF7ECEA),
        darkGradientStops = listOf(
            Color(0xFF16090A),
            Color(0xFF241010),
            Color(0xFF1C0C0C)
        ),
        darkBackground = Color(0xFF1C0C0C),
        darkSurface = Color(0xFF2D1616),
        darkSurfaceVariant = Color(0xFF452323)
    )

    // Graphite (GRAPHITE): refined architectural silver-slate to clean alabaster
    ThemeColorOption.GRAPHITE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFE2E8F0),
            Color(0xFFECF0F5),
            Color(0xFFF4F6F9),
            Color(0xFFF8FAFC)
        ),
        lightWaveStops = listOf(
            Color(0xFFE2E8F0),
            Color(0xFFF1F5F9),
            Color(0xFFF8FAFC)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF334155),
            Color(0xFF64748B),
            Color(0xFFE2E8F0)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF475569),
            Color(0xFF94A3B8),
            Color(0xFFF1F5F9)
        ),
        lightCanvas = Color(0xFFF8FAFC),
        lightSurfaceVariant = Color(0xFFEEF2F6),
        darkGradientStops = listOf(
            Color(0xFF0B0E12),
            Color(0xFF13181F),
            Color(0xFF0E1318)
        ),
        darkBackground = Color(0xFF0E1318),
        darkSurface = Color(0xFF182028),
        darkSurfaceVariant = Color(0xFF27323E)
    )

    // Lime Fresh (LIME_FRESH): crisp botanical leaf green to morning dew mist
    ThemeColorOption.LIME_FRESH -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD9F7E0),
            Color(0xFFE6FAEA),
            Color(0xFFF1FCF3),
            Color(0xFFF7FCF8)
        ),
        lightWaveStops = listOf(
            Color(0xFFDCFCE7),
            Color(0xFFD1FAE5),
            Color(0xFFF0FDF4)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF16A34A),
            Color(0xFF22C55E),
            Color(0xFFDCFCE7)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF10B981),
            Color(0xFF4ADE80),
            Color(0xFFD1FAE5)
        ),
        lightCanvas = Color(0xFFF7FCF8),
        lightSurfaceVariant = Color(0xFFEBF6EE),
        darkGradientStops = listOf(
            Color(0xFF07130A),
            Color(0xFF0C1F12),
            Color(0xFF09180D)
        ),
        darkBackground = Color(0xFF09180D),
        darkSurface = Color(0xFF132718),
        darkSurfaceVariant = Color(0xFF1F3D27)
    )

    // Royal Plum: deep velvet aubergine to soft orchid-plum mist
    ThemeColorOption.ROYAL_PLUM -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFF3DCF5),
            Color(0xFFF8E8FA),
            Color(0xFFFCF2FD),
            Color(0xFFFAF8FB)
        ),
        lightWaveStops = listOf(
            Color(0xFFF5D0FE),
            Color(0xFFFAE8FF),
            Color(0xFFFDF4FF)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF701A75),
            Color(0xFFA21CAF),
            Color(0xFFF5D0FE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF86198F),
            Color(0xFFC026D3),
            Color(0xFFFAE8FF)
        ),
        lightCanvas = Color(0xFFFAF8FB),
        lightSurfaceVariant = Color(0xFFF4ECF6),
        darkGradientStops = listOf(
            Color(0xFF140716),
            Color(0xFF210C24),
            Color(0xFF19091B)
        ),
        darkBackground = Color(0xFF19091B),
        darkSurface = Color(0xFF27122B),
        darkSurfaceVariant = Color(0xFF3D1E42)
    )

    // Copper Bronze: burnished metallic bronze to warm parchment sandstone
    ThemeColorOption.COPPER_BRONZE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFF5E2D0),
            Color(0xFFFAEDE0),
            Color(0xFFFDF5EE),
            Color(0xFFFCF9F6)
        ),
        lightWaveStops = listOf(
            Color(0xFFF4D9BE),
            Color(0xFFFBE9D7),
            Color(0xFFFEF7F0)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF9A5523),
            Color(0xFFC97D3E),
            Color(0xFFF4D9BE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF78350F),
            Color(0xFFB46930),
            Color(0xFFFBE9D7)
        ),
        lightCanvas = Color(0xFFFCF9F6),
        lightSurfaceVariant = Color(0xFFF5EEE7),
        darkGradientStops = listOf(
            Color(0xFF140D08),
            Color(0xFF21150D),
            Color(0xFF1A110A)
        ),
        darkBackground = Color(0xFF1A110A),
        darkSurface = Color(0xFF2A1C12),
        darkSurfaceVariant = Color(0xFF402C1E)
    )

    // Cobalt Blue: crisp electric sapphire to clear glacial azure mist
    ThemeColorOption.COBALT_BLUE -> ThemeAmbientPalette(
        lightAuroraStops = listOf(
            Color(0xFFD6E6FE),
            Color(0xFFE4F0FF),
            Color(0xFFF0F6FF),
            Color(0xFFF7FAFE)
        ),
        lightWaveStops = listOf(
            Color(0xFFBFDBFE),
            Color(0xFFDBEAFE),
            Color(0xFFEFF6FF)
        ),
        lightTopLeftBloom = listOf(
            Color(0xFF1D4ED8),
            Color(0xFF2563EB),
            Color(0xFFBFDBFE)
        ),
        lightTopRightBloom = listOf(
            Color(0xFF2563EB),
            Color(0xFF60A5FA),
            Color(0xFFDBEAFE)
        ),
        lightCanvas = Color(0xFFF7FAFE),
        lightSurfaceVariant = Color(0xFFEAEEF8),
        darkGradientStops = listOf(
            Color(0xFF07101E),
            Color(0xFF0D1B33),
            Color(0xFF0A1528)
        ),
        darkBackground = Color(0xFF0A1528),
        darkSurface = Color(0xFF142542),
        darkSurfaceVariant = Color(0xFF223A61)
    )
}

/**
 * Resolves the user's avatar background color so that when the avatar is still using the app's
 * default Indigo hex (#4F46E5) or is unset, it seamlessly follows the active theme primary color
 * (which remains #4F46E5 on Royal Indigo), while respecting any other custom avatar color the user picked.
 */
fun resolveThemeAwareAvatarColor(colorHex: String?, themePrimary: Color): Color {
    val trimmed = colorHex?.trim()
    if (trimmed.isNullOrEmpty() || trimmed.equals("#4F46E5", ignoreCase = true)) {
        return themePrimary
    }
    return try {
        Color(android.graphics.Color.parseColor(trimmed))
    } catch (_: Exception) {
        themePrimary
    }
}

@Composable
fun MyWalletTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    themeColor: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO,
    language: AppLanguage = AppLanguage.ENGLISH,
    textScale: Float = 1.0f,
    categoryCardDesigns: CategoryCardDesigns = CategoryCardDesigns(),
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Keep BentoCardDefaults synchronized with the active theme before child composables read it
    BentoCardDefaults.activeThemeColor = themeColor

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val window = activity.window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            val insetsController = WindowInsetsControllerCompat(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val rawPrimary = Color(themeColor.primaryHex)
    val rawSecondary = Color(themeColor.secondaryHex)
    val ambientPalette = remember(themeColor) { themeColor.ambientPalette() }

    // Keep Royal Indigo exact; for darker palettes in Dark Mode, lift accent luminance subtly
    // so active tabs, icons, progress indicators, and focus states stay crisp on dark cards.
    val primary = if (isDark && !isRoyalIndigo && rawPrimary.luminance() < 0.13f) {
        lerp(rawPrimary, Color.White, 0.24f)
    } else {
        rawPrimary
    }
    val secondary = if (isDark && !isRoyalIndigo && rawSecondary.luminance() < 0.14f) {
        lerp(rawSecondary, Color.White, 0.22f)
    } else {
        rawSecondary
    }
    val primaryCtaGradient = remember(themeColor) {
        Brush.linearGradient(
            colors = themeColor.gradientHexes.map { Color(it) }
        )
    }

    val colorScheme = if (isDark) {
        val darkBackground = if (isRoyalIndigo) {
            Color(0xFF0B132B)
        } else {
            ambientPalette.darkBackground
        }
        val darkSurface = if (isRoyalIndigo) {
            Color(0xFF1E293B)
        } else {
            ambientPalette.darkSurface
        }
        val darkSurfaceVariant = if (isRoyalIndigo) {
            Color(0xFF334155)
        } else {
            ambientPalette.darkSurfaceVariant
        }
        darkColorScheme(
            primary = primary,
            primaryContainer = primary.copy(alpha = 0.28f),
            onPrimaryContainer = Color.White,
            secondary = secondary,
            tertiary = IncomeGreen,
            background = darkBackground,
            surface = darkSurface,
            surfaceVariant = darkSurfaceVariant,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF475569),
            outlineVariant = if (isRoyalIndigo) Color(0xFF334155) else ambientPalette.darkSurfaceVariant
        )
    } else {
        val lightBackground = if (isRoyalIndigo) {
            Color(0xFFF8FAFC)
        } else {
            ambientPalette.lightCanvas
        }
        val lightSurfaceVariant = if (isRoyalIndigo) {
            Color(0xFFF1F5F9)
        } else {
            ambientPalette.lightSurfaceVariant
        }
        lightColorScheme(
            primary = primary,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = secondary,
            tertiary = IncomeGreen,
            background = lightBackground,
            surface = Color.White,
            surfaceVariant = lightSurfaceVariant,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = Color(0xFF0F172A),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0)
        )
    }

    val baseDensity = LocalDensity.current
    val clampedUserScale = textScale.coerceIn(0.85f, 1.20f)
    val effectiveFontScale = (baseDensity.fontScale * clampedUserScale).coerceIn(0.80f, 1.45f)
    val scaledDensity = remember(baseDensity.density, effectiveFontScale) {
        Density(density = baseDensity.density, fontScale = effectiveFontScale)
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(language)
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides colorScheme.onBackground,
                LocalPrimaryCtaGradient provides primaryCtaGradient,
                LocalIsDarkTheme provides isDark,
                LocalAppLanguage provides language,
                LocalThemeColorOption provides themeColor,
                LocalCategoryCardDesigns provides categoryCardDesigns
            ) {
                content()
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun MyWalletBackground(
    modifier: Modifier = Modifier,
    texture: BackgroundTextureOption = BackgroundTextureOption.AURORA,
    themeColor: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO,
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primary = Color(themeColor.primaryHex)
    val secondary = Color(themeColor.secondaryHex)
    val palette = remember(themeColor) { themeColor.ambientPalette() }

    val bgGradient = if (isDark) {
        if (isRoyalIndigo) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF090D16),
                    Color(0xFF111827),
                    Color(0xFF0B132B)
                )
            )
        } else {
            Brush.verticalGradient(palette.darkGradientStops)
        }
    } else if (isRoyalIndigo) {
        when (texture) {
            BackgroundTextureOption.AURORA -> Brush.verticalGradient(
                listOf(
                    Color(0xFFE0E7FF), // soft indigo
                    Color(0xFFFCE7F3), // soft rose-pink
                    Color(0xFFEFF6FF), // soft sky
                    Color(0xFFF8FAFC)  // clean off-white canvas
                )
            )
            BackgroundTextureOption.WAVES -> Brush.linearGradient(
                listOf(
                    Color(0xFFE0F2FE),
                    Color(0xFFEDE9FE),
                    Color(0xFFF0FDF4)
                )
            )
            BackgroundTextureOption.COLOUR_MESH -> Brush.radialGradient(
                colors = listOf(
                    secondary.copy(alpha = 0.25f),
                    Color(0xFFF8FAFC)
                ),
                radius = 1200f
            )
            BackgroundTextureOption.PLAIN -> Brush.verticalGradient(
                listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9))
            )
            else -> Brush.verticalGradient(
                listOf(
                    primary.copy(alpha = 0.12f),
                    secondary.copy(alpha = 0.08f),
                    Color(0xFFF8FAFC)
                )
            )
        }
    } else {
        when (texture) {
            BackgroundTextureOption.AURORA -> Brush.verticalGradient(palette.lightAuroraStops)
            BackgroundTextureOption.WAVES -> Brush.linearGradient(palette.lightWaveStops)
            BackgroundTextureOption.COLOUR_MESH -> Brush.radialGradient(
                colors = listOf(
                    palette.lightAuroraStops.first(),
                    palette.lightAuroraStops.getOrElse(1) { palette.lightCanvas },
                    palette.lightCanvas
                ),
                radius = 1250f
            )
            BackgroundTextureOption.PLAIN -> Brush.verticalGradient(
                listOf(
                    palette.lightCanvas,
                    palette.lightSurfaceVariant
                )
            )
            else -> Brush.verticalGradient(
                listOf(
                    palette.lightAuroraStops.first(),
                    palette.lightAuroraStops.getOrElse(2) { palette.lightCanvas },
                    palette.lightCanvas
                )
            )
        }
    }

    val existingBackdropState = LocalFrostedBackdropState.current
    val contentGraphicsLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val backgroundGraphicsLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val backdropState = existingBackdropState ?: androidx.compose.runtime.remember(
        contentGraphicsLayer,
        backgroundGraphicsLayer
    ) {
        FrostedBackdropState(
            graphicsLayer = contentGraphicsLayer,
            backgroundGraphicsLayer = backgroundGraphicsLayer
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalFrostedBackdropState provides backdropState
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            androidx.compose.runtime.key(themeColor, isDark, texture) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .recordFrostedBackground(
                            backdropState = backdropState,
                            stateKey = Triple(themeColor, isDark, texture)
                        )
                ) {
                    drawRect(brush = bgGradient)

                    // Draw subtle decorative ambient glows matching the theme accent
                    if (!isDark) {
                        if (isRoyalIndigo) {
                            // Top-right soft pastel Reddish / Rose-Pink glow (#F43F5E / #FB7185 / #FBCFE8 at very low alpha), smoothly fading into off-white canvas
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFF43F5E).copy(alpha = 0.12f),
                                        Color(0xFFFB7185).copy(alpha = 0.07f),
                                        Color(0xFFFBCFE8).copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.9f, size.height * 0.05f),
                                    radius = size.width * 0.65f
                                ),
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.9f, size.height * 0.05f)
                            )
                            // Top-left soft pastel Royal Indigo glow (#4F46E5 / #6366F1 at very low alpha), smoothly fading into off-white canvas
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF4F46E5).copy(alpha = 0.12f),
                                        Color(0xFF6366F1).copy(alpha = 0.07f),
                                        Color(0xFFE0E7FF).copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.1f, size.height * 0.08f),
                                    radius = size.width * 0.75f
                                ),
                                radius = size.width * 0.75f,
                                center = Offset(size.width * 0.1f, size.height * 0.08f)
                            )
                        } else {
                            // Soft theme-harmonized ambient blooms for non-indigo themes
                            val rightBloom = palette.lightTopRightBloom
                            val leftBloom = palette.lightTopLeftBloom
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        rightBloom[0].copy(alpha = 0.12f),
                                        rightBloom[1].copy(alpha = 0.07f),
                                        rightBloom[2].copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.9f, size.height * 0.05f),
                                    radius = size.width * 0.65f
                                ),
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.9f, size.height * 0.05f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        leftBloom[0].copy(alpha = 0.12f),
                                        leftBloom[1].copy(alpha = 0.07f),
                                        leftBloom[2].copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.1f, size.height * 0.08f),
                                    radius = size.width * 0.75f
                                ),
                                radius = size.width * 0.75f,
                                center = Offset(size.width * 0.1f, size.height * 0.08f)
                            )
                        }

                        val dotTint = if (isRoyalIndigo) Color(0x106366F1) else primary.copy(alpha = 0.07f)
                        val gridTint = if (isRoyalIndigo) Color(0x0C6366F1) else primary.copy(alpha = 0.05f)

                        // Optional subtle pattern overlays
                        if (texture == BackgroundTextureOption.DOTS) {
                            val spacing = 28f
                            val dotRadius = 1.5f
                            var x = 0f
                            while (x < size.width) {
                                var y = 0f
                                while (y < size.height) {
                                    drawCircle(
                                        color = dotTint,
                                        radius = dotRadius,
                                        center = Offset(x, y)
                                    )
                                    y += spacing
                                }
                                x += spacing
                            }
                        } else if (texture == BackgroundTextureOption.GRID) {
                            val gridSpacing = 40f
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = gridTint,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                                x += gridSpacing
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = gridTint,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += gridSpacing
                            }
                        }
                    } else {
                        // Subtle dark ambient accent
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.2f), Color.Transparent),
                                center = Offset(size.width * 0.8f, size.height * 0.1f),
                                radius = size.width * 0.8f
                            ),
                            radius = size.width * 0.8f,
                            center = Offset(size.width * 0.8f, size.height * 0.1f)
                        )
                        if (!isRoyalIndigo) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(secondary.copy(alpha = 0.11f), Color.Transparent),
                                    center = Offset(size.width * 0.15f, size.height * 0.82f),
                                    radius = size.width * 0.72f
                                ),
                                radius = size.width * 0.72f,
                                center = Offset(size.width * 0.15f, size.height * 0.82f)
                            )
                        }
                    }
                }
            }
            content()
        }
    }
}
