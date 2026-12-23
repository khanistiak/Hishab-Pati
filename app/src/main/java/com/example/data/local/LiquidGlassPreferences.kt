package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.liquidGlassDataStore by preferencesDataStore(name = "hishab_pati_liquid_glass")

enum class HighlightStyle(val key: String) {
    COMPONENT_DEFAULT("component_default"),
    SPECULAR_RIM("specular_rim"),
    TOP_SHEEN("top_sheen"),
    MINIMAL("minimal");

    fun displayName(isBangla: Boolean): String = when (this) {
        COMPONENT_DEFAULT -> if (isBangla) "কম্পোনেন্ট ডিফল্ট" else "Component default"
        SPECULAR_RIM -> if (isBangla) "স্পেকুলার রিম" else "Specular rim"
        TOP_SHEEN -> if (isBangla) "টপ শিন" else "Top sheen"
        MINIMAL -> if (isBangla) "মিনিমাল" else "Minimal"
    }

    fun description(isBangla: Boolean): String = when (this) {
        COMPONENT_DEFAULT -> if (isBangla) {
            "সুষম মেনিস্কাস আভা, কার্ভড ক্যাচলাইট ও নিচের বাউন্স রিম"
        } else {
            "Balanced meniscus sheen, curved catchlights & subtle bounce rim"
        }
        SPECULAR_RIM -> if (isBangla) {
            "চারপাশে স্পষ্ট ও উজ্জ্বল অপটিক্যাল প্রান্তরেখা"
        } else {
            "Crisp high-contrast optical rim wrapping the full glass edge"
        }
        TOP_SHEEN -> if (isBangla) {
            "উপরের দিকে মসৃণ স্টুডিও আলোর প্রতিফলন"
        } else {
            "Clean top studio light sweep fading smoothly downward"
        }
        MINIMAL -> if (isBangla) {
            "সূক্ষ্ম ও পরিচ্ছন্ন সিঙ্গেল-লাইন এজ হাইলাইট"
        } else {
            "Delicate razor-thin edge hairline for a quiet look"
        }
    }

    companion object {
        fun fromKey(raw: String?): HighlightStyle =
            entries.firstOrNull { it.key == raw } ?: COMPONENT_DEFAULT
    }
}

@Immutable
data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val headerEnabled: Boolean = true,
    val hdrModeEnabled: Boolean = true,
    val frostPercent: Float = 0.20f,
    val backdropOpacity: Float = 1.00f,
    val refractionEdgeWidth: Float = 1.00f,
    val refractionStrength: Float = 1.00f,
    val depthEffect: Boolean = false,
    val chromaticAberration: Boolean = true,
    val vibrancyEnabled: Boolean = false,
    val saturation: Float = 1.00f,
    val brightness: Float = 0.00f,
    val contrast: Float = 1.00f,
    val highlightStyle: HighlightStyle = HighlightStyle.COMPONENT_DEFAULT,
    val highlightStrength: Float = 1.00f,
    val highlightWidth: Float = 1.00f,
    val highlightSoftness: Float = 1.00f
) {
    fun clamped(): LiquidGlassConfig = copy(
        frostPercent = frostPercent.coerceIn(0f, 2f),
        backdropOpacity = backdropOpacity.coerceIn(0f, 1f),
        refractionEdgeWidth = refractionEdgeWidth.coerceIn(0f, 2f),
        refractionStrength = refractionStrength.coerceIn(0f, 2f),
        saturation = saturation.coerceIn(0f, 2f),
        brightness = brightness.coerceIn(-0.50f, 0.50f),
        contrast = contrast.coerceIn(0.50f, 1.50f),
        highlightStrength = highlightStrength.coerceIn(0f, 2f),
        highlightWidth = highlightWidth.coerceIn(0f, 2f),
        highlightSoftness = highlightSoftness.coerceIn(0f, 2f)
    )
}

@Immutable
class LiquidGlassController(
    val onUpdate: (LiquidGlassConfig) -> Unit,
    val onReset: () -> Unit,
    val onTransform: ((LiquidGlassConfig) -> LiquidGlassConfig) -> Unit = { transform ->
        onUpdate(transform(LiquidGlassConfig()))
    }
)

val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }
val LocalLiquidGlassController = staticCompositionLocalOf<LiquidGlassController?> { null }

class LiquidGlassPreferences(private val context: Context) {

    val configFlow: Flow<LiquidGlassConfig> = context.liquidGlassDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toLiquidGlassConfig() }

    suspend fun save(config: LiquidGlassConfig) {
        val safe = config.clamped()
        context.liquidGlassDataStore.edit { prefs ->
            prefs.writeLiquidGlassConfig(safe)
        }
    }

    suspend fun update(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
        context.liquidGlassDataStore.edit { prefs ->
            val updated = transform(prefs.toLiquidGlassConfig()).clamped()
            prefs.writeLiquidGlassConfig(updated)
        }
    }

    suspend fun resetToDefault() {
        context.liquidGlassDataStore.edit { prefs ->
            prefs.writeLiquidGlassConfig(LiquidGlassConfig())
        }
    }

    private fun Preferences.toLiquidGlassConfig(): LiquidGlassConfig = LiquidGlassConfig(
        enabled = this[KEY_ENABLED] ?: true,
        headerEnabled = this[KEY_HEADER_ENABLED] ?: true,
        hdrModeEnabled = this[KEY_HDR_MODE_ENABLED] ?: true,
        frostPercent = (this[KEY_FROST_PERCENT] ?: 0.20f).coerceIn(0f, 2f),
        backdropOpacity = (this[KEY_BACKDROP_OPACITY] ?: 1.00f).coerceIn(0f, 1f),
        refractionEdgeWidth = (this[KEY_REFRACTION_EDGE_WIDTH] ?: 1.00f).coerceIn(0f, 2f),
        refractionStrength = (this[KEY_REFRACTION_STRENGTH] ?: 1.00f).coerceIn(0f, 2f),
        depthEffect = this[KEY_DEPTH_EFFECT] ?: false,
        chromaticAberration = this[KEY_CHROMATIC_ABERRATION] ?: true,
        vibrancyEnabled = this[KEY_VIBRANCY_ENABLED] ?: false,
        saturation = (this[KEY_SATURATION] ?: 1.00f).coerceIn(0f, 2f),
        brightness = (this[KEY_BRIGHTNESS] ?: 0.00f).coerceIn(-0.50f, 0.50f),
        contrast = (this[KEY_CONTRAST] ?: 1.00f).coerceIn(0.50f, 1.50f),
        highlightStyle = HighlightStyle.fromKey(this[KEY_HIGHLIGHT_STYLE]),
        highlightStrength = (this[KEY_HIGHLIGHT_STRENGTH] ?: 1.00f).coerceIn(0f, 2f),
        highlightWidth = (this[KEY_HIGHLIGHT_WIDTH] ?: 1.00f).coerceIn(0f, 2f),
        highlightSoftness = (this[KEY_HIGHLIGHT_SOFTNESS] ?: 1.00f).coerceIn(0f, 2f)
    )

    private fun MutablePreferences.writeLiquidGlassConfig(config: LiquidGlassConfig) {
        this[KEY_ENABLED] = config.enabled
        this[KEY_HEADER_ENABLED] = config.headerEnabled
        this[KEY_HDR_MODE_ENABLED] = config.hdrModeEnabled
        this[KEY_FROST_PERCENT] = config.frostPercent
        this[KEY_BACKDROP_OPACITY] = config.backdropOpacity
        this[KEY_REFRACTION_EDGE_WIDTH] = config.refractionEdgeWidth
        this[KEY_REFRACTION_STRENGTH] = config.refractionStrength
        this[KEY_DEPTH_EFFECT] = config.depthEffect
        this[KEY_CHROMATIC_ABERRATION] = config.chromaticAberration
        this[KEY_VIBRANCY_ENABLED] = config.vibrancyEnabled
        this[KEY_SATURATION] = config.saturation
        this[KEY_BRIGHTNESS] = config.brightness
        this[KEY_CONTRAST] = config.contrast
        this[KEY_HIGHLIGHT_STYLE] = config.highlightStyle.key
        this[KEY_HIGHLIGHT_STRENGTH] = config.highlightStrength
        this[KEY_HIGHLIGHT_WIDTH] = config.highlightWidth
        this[KEY_HIGHLIGHT_SOFTNESS] = config.highlightSoftness
    }

    companion object {
        val KEY_ENABLED = booleanPreferencesKey("lg_enabled")
        val KEY_HEADER_ENABLED = booleanPreferencesKey("lg_header_enabled")
        val KEY_HDR_MODE_ENABLED = booleanPreferencesKey("lg_hdr_mode_enabled")
        val KEY_FROST_PERCENT = floatPreferencesKey("lg_frost_percent")
        val KEY_BACKDROP_OPACITY = floatPreferencesKey("lg_backdrop_opacity")
        val KEY_REFRACTION_EDGE_WIDTH = floatPreferencesKey("lg_refraction_edge_width")
        val KEY_REFRACTION_STRENGTH = floatPreferencesKey("lg_refraction_strength")
        val KEY_DEPTH_EFFECT = booleanPreferencesKey("lg_depth_effect")
        val KEY_CHROMATIC_ABERRATION = booleanPreferencesKey("lg_chromatic_aberration")
        val KEY_VIBRANCY_ENABLED = booleanPreferencesKey("lg_vibrancy_enabled")
        val KEY_SATURATION = floatPreferencesKey("lg_saturation")
        val KEY_BRIGHTNESS = floatPreferencesKey("lg_brightness")
        val KEY_CONTRAST = floatPreferencesKey("lg_contrast")
        val KEY_HIGHLIGHT_STYLE = stringPreferencesKey("lg_highlight_style")
        val KEY_HIGHLIGHT_STRENGTH = floatPreferencesKey("lg_highlight_strength")
        val KEY_HIGHLIGHT_WIDTH = floatPreferencesKey("lg_highlight_width")
        val KEY_HIGHLIGHT_SOFTNESS = floatPreferencesKey("lg_highlight_softness")
    }
}
