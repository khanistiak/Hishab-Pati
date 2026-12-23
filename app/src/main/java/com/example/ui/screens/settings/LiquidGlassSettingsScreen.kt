package com.example.ui.screens.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.HdrOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HighlightStyle
import com.example.data.local.LiquidGlassConfig
import com.example.data.local.LocalLiquidGlassConfig
import com.example.data.local.LocalLiquidGlassController
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.CompactSwitch
import com.example.ui.components.DebossedValuePill
import com.example.ui.components.FlatEditorialIconBadge
import com.example.ui.components.FrostedBackdropState
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.LiquidGlassBottomNavPill
import com.example.ui.components.LiquidGlassNavItem
import com.example.ui.components.LocalFrostedBackdropState
import com.example.ui.components.AppMotionSpecs
import com.example.ui.components.TactileBentoSlider
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun LiquidGlassSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val isBangla = settings?.language == AppLanguage.BANGLA
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val view = LocalView.current

    val config = LocalLiquidGlassConfig.current
    val latestConfig by rememberUpdatedState(config)
    val controller = LocalLiquidGlassController.current
    val motionEnabled = rememberMotionEnabled()
    val resetScope = rememberCoroutineScope()
    var resetJob by remember { mutableStateOf<Job?>(null) }

    val updateTransform: ((LiquidGlassConfig) -> LiquidGlassConfig) -> Unit = { transform ->
        resetJob?.cancel()
        resetJob = null
        val ctrl = controller
        if (ctrl != null) {
            ctrl.onTransform(transform)
        } else {
            // Fallback safe guard
            transform(latestConfig)
        }
    }

    val triggerSynchronizedSpringReset: () -> Unit = {
        resetJob?.cancel()
        val ctrl = controller
        if (ctrl != null) {
            if (!motionEnabled) {
                ctrl.onReset()
            } else {
                val start = latestConfig
                val target = LiquidGlassConfig()
                val progress = Animatable(0f)
                resetJob = resetScope.launch {
                    try {
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = AppMotionSpecs.SheetSettleSpring
                        ) {
                            val t = value
                            ctrl.onUpdate(
                                start.copy(
                                    frostPercent = start.frostPercent + (target.frostPercent - start.frostPercent) * t,
                                    backdropOpacity = start.backdropOpacity + (target.backdropOpacity - start.backdropOpacity) * t,
                                    refractionEdgeWidth = start.refractionEdgeWidth + (target.refractionEdgeWidth - start.refractionEdgeWidth) * t,
                                    refractionStrength = start.refractionStrength + (target.refractionStrength - start.refractionStrength) * t,
                                    saturation = start.saturation + (target.saturation - start.saturation) * t,
                                    brightness = start.brightness + (target.brightness - start.brightness) * t,
                                    contrast = start.contrast + (target.contrast - start.contrast) * t,
                                    highlightStrength = start.highlightStrength + (target.highlightStrength - start.highlightStrength) * t,
                                    highlightWidth = start.highlightWidth + (target.highlightWidth - start.highlightWidth) * t,
                                    highlightSoftness = start.highlightSoftness + (target.highlightSoftness - start.highlightSoftness) * t
                                ).clamped()
                            )
                        }
                        ctrl.onReset()
                    } finally {
                        resetJob = null
                    }
                }
            }
        }
    }

    var showHighlightStyleDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val controlsEnabled = config.enabled
    val disabledAlpha = if (controlsEnabled) 1f else 0.48f

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed Top Back Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("liquid_glass_settings_header"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("lg_settings_back_button")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isBangla) "ফিরে যান" else "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBangla) "লিকুইড গ্লাস" else "Liquid Glass",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(if (isBangla) "লিকুইড" else "Liquid", OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBangla) "টপ হেডার ও বটম পিল সিঙ্ক করা" else "Synced across top header & bottom pill",
                    fontFamily = bilingualFontFamily(if (isBangla) "টপ" else "Synced", OutfitFontFamily),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Pinned Standard-Sized Live Preview (always visible below back bar while scrolling settings)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            LiquidGlassDualPreviewCard(
                config = config,
                isDark = isDark,
                isBangla = isBangla
            )
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBangla) {
                        "অ্যান্ড্রয়েড ১১ ও নিচে সফট ট্রান্সলুসেন্ট ফলব্যাক সক্রিয়"
                    } else {
                        "Soft translucent fallback active on Android 11 and below"
                    },
                    fontFamily = bilingualFontFamily(if (isBangla) "অ" else "A", OutfitFontFamily),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Scrollable Settings Rows
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("liquid_glass_settings_list"),
            contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. General Section
            item(key = "lg_section_general") {
                LgSectionHeader(title = if (isBangla) "সাধারণ" else "GENERAL")
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        LgSwitchRow(
                            icon = Icons.Outlined.WaterDrop,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = if (isBangla) "লিকুইড গ্লাস" else "Liquid Glass",
                            subtitle = if (isBangla) "টপ হেডার ও বটম পিলে প্রযোজ্য" else "Applies to top header & bottom pill",
                            checked = config.enabled,
                            enabled = true,
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                updateTransform { it.copy(enabled = checked) }
                            },
                            testTag = "lg_switch_enabled"
                        )

                        LgRowDivider(isDark = isDark)

                        Box(modifier = Modifier.alpha(disabledAlpha)) {
                            LgSwitchRow(
                                icon = Icons.Outlined.ViewAgenda,
                                iconColor = Color(0xFF0EA5E9),
                                title = if (isBangla) "হেডার গ্লাস" else "Header glass",
                                subtitle = if (isBangla) "স্ক্রল করা টপ হেডারে গ্লাস ইফেক্ট" else "Frosted glass on scrolled top headers",
                                checked = config.headerEnabled,
                                enabled = controlsEnabled,
                                onCheckedChange = { checked ->
                                    AppHaptics.performToggle(view, hapticsEnabled)
                                    updateTransform { it.copy(headerEnabled = checked) }
                                },
                                testTag = "lg_switch_header_enabled"
                            )
                        }

                        LgRowDivider(isDark = isDark)

                        Box(modifier = Modifier.alpha(disabledAlpha)) {
                            LgSwitchRow(
                                icon = Icons.Outlined.HdrOn,
                                iconColor = Color(0xFF8B5CF6),
                                title = if (isBangla) "HDR মোড" else "HDR mode",
                                subtitle = if (isBangla) "উজ্জ্বল স্পেকুলার হাইলাইট বুস্ট" else "Boosts bright specular rim highlights",
                                checked = config.hdrModeEnabled,
                                enabled = controlsEnabled,
                                onCheckedChange = { checked ->
                                    AppHaptics.performToggle(view, hapticsEnabled)
                                    updateTransform { it.copy(hdrModeEnabled = checked) }
                                },
                                testTag = "lg_switch_hdr_mode"
                            )
                        }
                    }
                }
            }

            // 2. Glass Material Section
            item(key = "lg_section_material") {
                LgSectionHeader(title = if (isBangla) "গ্লাস ম্যাটেরিয়াল" else "GLASS MATERIAL")
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                        .alpha(disabledAlpha)
                ) {
                    val pctTicksZeroToTwoHundred = remember(isBangla) {
                        if (isBangla) listOf("০%", "১০০%", "২০০%") else listOf("0%", "100%", "200%")
                    }
                    val pctTicksZeroToHundred = remember(isBangla) {
                        if (isBangla) listOf("০%", "৫০%", "১০০%") else listOf("0%", "50%", "100%")
                    }
                    val frostLabel = "${(config.frostPercent * 100f).roundToInt()}%".let {
                        if (isBangla) CurrencyFormatter.convertToBanglaDigits(it) else it
                    }
                    val opacityLabel = "${(config.backdropOpacity * 100f).roundToInt()}%".let {
                        if (isBangla) CurrencyFormatter.convertToBanglaDigits(it) else it
                    }
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        LgSliderRow(
                            icon = Icons.Outlined.BlurOn,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = if (isBangla) "ফ্রস্ট (ব্লার)" else "Frost",
                            value = config.frostPercent,
                            valueRange = 0f..2f,
                            valueLabel = frostLabel,
                            tickLabels = pctTicksZeroToTwoHundred,
                            enabled = controlsEnabled,
                            onValueChange = { next ->
                                updateTransform { it.copy(frostPercent = next) }
                            },
                            testTag = "lg_slider_frost"
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(color = if (isDark) Color(0x14FFFFFF) else Color(0x0B000000))
                        Spacer(modifier = Modifier.height(6.dp))

                        LgSliderRow(
                            icon = Icons.Outlined.Opacity,
                            iconColor = Color(0xFF0EA5E9),
                            title = if (isBangla) "ব্যাকড্রপ ওপাসিটি" else "Backdrop opacity",
                            value = config.backdropOpacity,
                            valueRange = 0f..1f,
                            valueLabel = opacityLabel,
                            tickLabels = pctTicksZeroToHundred,
                            enabled = controlsEnabled,
                            onValueChange = { next ->
                                updateTransform { it.copy(backdropOpacity = next) }
                            },
                            testTag = "lg_slider_backdrop_opacity"
                        )
                    }
                }
            }

            // 3. Optics Section
            item(key = "lg_section_optics") {
                LgSectionHeader(title = if (isBangla) "অপটিক্স" else "OPTICS")
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                        .alpha(disabledAlpha)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        val factorTicks = remember(isBangla) {
                            if (isBangla) listOf("০.০x", "১.০x", "২.০x") else listOf("0.0x", "1.0x", "2.0x")
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            LgSliderRow(
                                icon = Icons.Outlined.Straighten,
                                iconColor = Color(0xFF0D9488),
                                title = if (isBangla) "রিফ্রাকশন এজ উইডথ" else "Refraction edge width",
                                value = config.refractionEdgeWidth,
                                valueRange = 0f..2f,
                                valueLabel = formatFactor(config.refractionEdgeWidth, isBangla),
                                tickLabels = factorTicks,
                                enabled = controlsEnabled,
                                onValueChange = { next ->
                                    updateTransform { it.copy(refractionEdgeWidth = next) }
                                },
                                testTag = "lg_slider_refraction_edge_width"
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = if (isDark) Color(0x14FFFFFF) else Color(0x0B000000))
                            Spacer(modifier = Modifier.height(6.dp))

                            LgSliderRow(
                                icon = Icons.Outlined.Tune,
                                iconColor = Color(0xFF6366F1),
                                title = if (isBangla) "রিফ্রাকশন স্ট্রেংথ" else "Refraction strength",
                                value = config.refractionStrength,
                                valueRange = 0f..2f,
                                valueLabel = formatFactor(config.refractionStrength, isBangla),
                                tickLabels = factorTicks,
                                enabled = controlsEnabled,
                                onValueChange = { next ->
                                    updateTransform { it.copy(refractionStrength = next) }
                                },
                                testTag = "lg_slider_refraction_strength"
                            )
                        }

                        LgRowDivider(isDark = isDark)

                        LgSwitchRow(
                            icon = Icons.Outlined.Layers,
                            iconColor = Color(0xFF8B5CF6),
                            title = if (isBangla) "ডেপথ ইফেক্ট" else "Depth effect",
                            subtitle = if (isBangla) "ভাসমান গ্লাসের নিচে গভীর ছায়া" else "Deeper shadow under floating glass",
                            checked = config.depthEffect,
                            enabled = controlsEnabled,
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                updateTransform { it.copy(depthEffect = checked) }
                            },
                            testTag = "lg_switch_depth_effect"
                        )

                        LgRowDivider(isDark = isDark)

                        LgSwitchRow(
                            icon = Icons.Outlined.AutoAwesome,
                            iconColor = Color(0xFFEC4899),
                            title = if (isBangla) "ক্রোমাটিক অ্যাবারেশন" else "Chromatic aberration",
                            subtitle = if (isBangla) "বাঁকানো প্রান্তে সূক্ষ্ম প্রিজম আভা" else "Prism color split along curved edges",
                            checked = config.chromaticAberration,
                            enabled = controlsEnabled,
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                updateTransform { it.copy(chromaticAberration = checked) }
                            },
                            testTag = "lg_switch_chromatic_aberration"
                        )
                    }
                }
            }

            // 4. Highlights Section
            item(key = "lg_section_highlights") {
                LgSectionHeader(title = if (isBangla) "হাইলাইটস" else "HIGHLIGHTS")
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                        .alpha(disabledAlpha)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(enabled = controlsEnabled) {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    showHighlightStyleDialog = true
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("lg_row_highlight_style"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlatEditorialIconBadge(
                                icon = Icons.Outlined.Flare,
                                tint = Color(0xFFF59E0B),
                                size = 36.dp,
                                iconSize = 18.dp,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "হাইলাইট স্টাইল" else "Highlight style",
                                    fontFamily = bilingualFontFamily(if (isBangla) "হাইলাইট" else "Highlight", OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = config.highlightStyle.displayName(isBangla),
                                    fontFamily = bilingualFontFamily(config.highlightStyle.displayName(isBangla), OutfitFontFamily),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        LgRowDivider(isDark = isDark)

                        val highlightFactorTicks = remember(isBangla) {
                            if (isBangla) listOf("০.০x", "১.০x", "২.০x") else listOf("0.0x", "1.0x", "2.0x")
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            LgSliderRow(
                                icon = Icons.Outlined.Bolt,
                                iconColor = Color(0xFFF59E0B),
                                title = if (isBangla) "স্ট্রেংথ" else "Strength",
                                value = config.highlightStrength,
                                valueRange = 0f..2f,
                                valueLabel = formatFactor(config.highlightStrength, isBangla),
                                tickLabels = highlightFactorTicks,
                                enabled = controlsEnabled,
                                onValueChange = { next ->
                                    updateTransform { it.copy(highlightStrength = next) }
                                },
                                testTag = "lg_slider_highlight_strength"
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = if (isDark) Color(0x14FFFFFF) else Color(0x0B000000))
                            Spacer(modifier = Modifier.height(6.dp))

                            LgSliderRow(
                                icon = Icons.Outlined.LinearScale,
                                iconColor = Color(0xFF0EA5E9),
                                title = if (isBangla) "উইডথ" else "Width",
                                value = config.highlightWidth,
                                valueRange = 0f..2f,
                                valueLabel = formatFactor(config.highlightWidth, isBangla),
                                tickLabels = highlightFactorTicks,
                                enabled = controlsEnabled,
                                onValueChange = { next ->
                                    updateTransform { it.copy(highlightWidth = next) }
                                },
                                testTag = "lg_slider_highlight_width"
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            HorizontalDivider(color = if (isDark) Color(0x14FFFFFF) else Color(0x0B000000))
                            Spacer(modifier = Modifier.height(6.dp))

                            LgSliderRow(
                                icon = Icons.Outlined.Grain,
                                iconColor = Color(0xFF8B5CF6),
                                title = if (isBangla) "সফটনেস" else "Softness",
                                value = config.highlightSoftness,
                                valueRange = 0f..2f,
                                valueLabel = formatFactor(config.highlightSoftness, isBangla),
                                tickLabels = highlightFactorTicks,
                                enabled = controlsEnabled,
                                onValueChange = { next ->
                                    updateTransform { it.copy(highlightSoftness = next) }
                                },
                                testTag = "lg_slider_highlight_softness"
                            )
                        }
                    }
                }
            }

            // 5. Reset to default button
            item(key = "lg_reset_button") {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        triggerSynchronizedSpringReset()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .heightIn(min = 48.dp)
                        .navigationBarsPadding()
                        .testTag("lg_reset_default_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBangla) "ডিফল্টে রিসেট করুন" else "Reset to default",
                        fontFamily = bilingualFontFamily(if (isBangla) "ডিফল্টে" else "Reset", OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showHighlightStyleDialog) {
        AlertDialog(
            onDismissRequest = { showHighlightStyleDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = if (isBangla) "হাইলাইট স্টাইল নির্বাচন" else "Highlight style",
                    fontFamily = bilingualFontFamily(if (isBangla) "হাইলাইট" else "Highlight", OutfitFontFamily),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HighlightStyle.entries.forEach { style ->
                        val selected = style == config.highlightStyle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    updateTransform { it.copy(highlightStyle = style) }
                                    showHighlightStyleDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("lg_highlight_option_${style.key}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.displayName(isBangla),
                                    fontFamily = bilingualFontFamily(style.displayName(isBangla), OutfitFontFamily),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = style.description(isBangla),
                                    fontFamily = bilingualFontFamily(style.description(isBangla), OutfitFontFamily),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHighlightStyleDialog = false }) {
                    Text(
                        text = if (isBangla) "বন্ধ করুন" else "Close",
                        fontFamily = bilingualFontFamily(if (isBangla) "বন্ধ" else "Close", OutfitFontFamily)
                    )
                }
            }
        )
    }
}

@Composable
private fun LiquidGlassDualPreviewCard(
    config: LiquidGlassConfig,
    isDark: Boolean,
    isBangla: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val previewContentLayer = rememberGraphicsLayer()
    val previewBgLayer = rememberGraphicsLayer()
    val previewBackdropState = remember(previewContentLayer, previewBgLayer) {
        FrostedBackdropState(
            graphicsLayer = previewContentLayer,
            backgroundGraphicsLayer = previewBgLayer
        )
    }
    var selectedPreviewTab by remember { mutableIntStateOf(0) }
    val previewItems = remember(isBangla) {
        listOf(
            LiquidGlassNavItem("home", if (isBangla) "হোম" else "Home", Icons.Default.Home, "preview_tab_home"),
            LiquidGlassNavItem("activity", if (isBangla) "লেনদেন" else "Activity", Icons.AutoMirrored.Filled.ReceiptLong, "preview_tab_activity"),
            LiquidGlassNavItem("plan", if (isBangla) "প্ল্যান" else "Plan", Icons.Default.AccountBalanceWallet, "preview_tab_plan"),
            LiquidGlassNavItem("insights", if (isBangla) "বিশ্লেষণ" else "Insights", Icons.Default.PieChart, "preview_tab_insights")
        )
    }

    val headerGlassOn = config.enabled && config.headerEnabled
    val opacityScale = config.backdropOpacity.coerceIn(0f, 1f)
    val previewHeaderOverlay = remember(isDark, supportsRenderEffectBlur, headerGlassOn, opacityScale) {
        if (!headerGlassOn) {
            val flatBase = if (isDark) Color(0xFF1E293B) else Color.White
            Brush.verticalGradient(
                listOf(flatBase.copy(alpha = 0.94f), flatBase.copy(alpha = 0.92f))
            )
        } else if (isDark) {
            val a = if (supportsRenderEffectBlur) (0.20f * opacityScale).coerceIn(0f, 0.48f) else (0.20f + 0.50f * opacityScale)
            Brush.verticalGradient(listOf(Color(0xFF131D2E).copy(alpha = a), Color(0xFF131D2E).copy(alpha = a)))
        } else {
            val a = if (supportsRenderEffectBlur) (0.22f * opacityScale).coerceIn(0f, 0.48f) else (0.20f + 0.50f * opacityScale)
            Brush.verticalGradient(listOf(Color(0xFFFDFEFE).copy(alpha = a), Color(0xFFFDFEFE).copy(alpha = a)))
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.14f) else primary.copy(alpha = 0.18f)
        ),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(RoundedCornerShape(24.dp))
            .testTag("lg_dual_live_preview")
    ) {
        CompositionLocalProvider(LocalFrostedBackdropState provides previewBackdropState) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Rich recorded backdrop with colorful chips & Bento pills extending behind both top header & bottom pill
                // so Frost, Backdrop Opacity, Refraction, Chromatic Aberration, Depth & Highlights react visibly.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .recordFrostedBackdrop(previewBackdropState, null, previewContentLayer, true)
                        .background(
                            brush = Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF0B1120), Color(0xFF1E1B4B), Color(0xFF0F172A))
                                } else {
                                    listOf(Color(0xFFE0E7FF), Color(0xFFF8FAFC), Color(0xFFBAE6FD))
                                }
                            )
                        )
                ) {
                    // Glowing ambient color orbs
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .align(Alignment.TopStart)
                            .offset(x = (-18).dp, y = (-20).dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(primary.copy(alpha = if (isDark) 0.70f else 0.52f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 24.dp, y = 24.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF10B981).copy(alpha = if (isDark) 0.62f else 0.45f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(125.dp)
                            .align(Alignment.BottomStart)
                            .offset(x = 12.dp, y = 20.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFFEF4444).copy(alpha = if (isDark) 0.54f else 0.40f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )

                    // Top wallet strip peeking under the Live Top Header's ~6.5% feathered edge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(primary, Color(0xFF38BDF8))
                                    )
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "City Bank · ৳ 48,500",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFEC4899), Color(0xFFF59E0B))
                                    )
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "bKash · ৳ 12,400",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Spacious Income (Green) & Expense (Red) Bento cards: labels sit cleanly above the 58.dp Bottom Pill
                    // while their lower gradient edges pass behind the pill so Frost, Opacity, Refraction & Chromatic Aberration pop.
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF059669), Color(0xFF10B981))
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isBangla) "আয়" else "Income",
                                    fontFamily = bilingualFontFamily(if (isBangla) "আয়" else "Income", OutfitFontFamily),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1
                                )
                                Text(
                                    text = "৳ 48,500",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFEF4444), Color(0xFFF97316))
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isBangla) "ব্যয়" else "Expense",
                                    fontFamily = bilingualFontFamily(if (isBangla) "ব্যয়" else "Expense", OutfitFontFamily),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1
                                )
                                Text(
                                    text = "৳ 16,200",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Live Preview Top Header (unified blur/tint & ~6.5% smooth bottom feather, zero shadow/reflection)
                FrostedGlassSurface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(0.dp),
                    baseBackgroundColor = if (headerGlassOn) {
                        (if (isDark) Color(0xFF1E293B) else Color.White).copy(
                            alpha = ((if (isDark) 0.34f else 0.38f) * opacityScale).coerceIn(0f, 0.85f)
                        )
                    } else {
                        (if (isDark) Color(0xFF1E293B) else Color.White).copy(alpha = 0.94f)
                    },
                    overlayBrush = previewHeaderOverlay,
                    restingTintBrush = null,
                    blurRadius = 4.5.dp,
                    glassProgressOverride = 1f,
                    featherBottomEdge = true,
                    allowGlass = headerGlassOn,
                    enableRefraction = false,
                    useConfigFrost = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isBangla) "লাইভ টপ হেডার" else "Live Top Header",
                            fontFamily = bilingualFontFamily(if (isBangla) "লাইভ" else "Live", OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val hdrActive = config.enabled && config.headerEnabled && config.hdrModeEnabled
                        Surface(
                            shape = CircleShape,
                            color = (if (config.enabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant)
                                .copy(alpha = if (hdrActive) 0.22f else 0.16f)
                        ) {
                            Text(
                                text = when {
                                    !config.enabled -> if (isBangla) "বন্ধ" else "Off"
                                    hdrActive -> if (isBangla) "সিঙ্কড · HDR" else "Synced · HDR"
                                    else -> if (isBangla) "সিঙ্কড" else "Synced"
                                },
                                fontFamily = bilingualFontFamily(if (isBangla) "সিঙ্কড" else "Synced", OutfitFontFamily),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (config.enabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Live Preview Bottom Nav Pill (standard 58.dp height)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    LiquidGlassBottomNavPill(
                        items = previewItems,
                        selectedIndex = selectedPreviewTab,
                        onItemSelected = { selectedPreviewTab = it },
                        showBottomEdgeScrim = false,
                        applySystemInsetsAndPadding = false,
                        pillHeight = 58.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun LgSectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = bilingualFontFamily(title, OutfitFontFamily),
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 3.dp)
    )
}

@Composable
private fun LgRowDivider(isDark: Boolean) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = if (isDark) Color(0x16FFFFFF) else Color(0x0D000000)
    )
}

@Composable
private fun LgSwitchRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FlatEditorialIconBadge(
            icon = icon,
            tint = iconColor,
            size = 36.dp,
            iconSize = 18.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        CompactSwitch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            checkedThumbColor = Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun LgSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    testTag: String,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.primary,
    tickLabels: List<String> = emptyList()
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                FlatEditorialIconBadge(
                    icon = icon,
                    tint = iconColor,
                    size = 32.dp,
                    iconSize = 16.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = title,
                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            DebossedValuePill(
                text = valueLabel,
                enabled = enabled,
                minWidth = 52.dp
            )
        }
        TactileBentoSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            tickMarks = 3,
            tickLabels = tickLabels,
            hapticStepCount = 10,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

private fun formatFactor(value: Float, isBangla: Boolean = false): String {
    val raw = String.format(Locale.US, "%.2fx", value)
    return if (isBangla) CurrencyFormatter.convertToBanglaDigits(raw) else raw
}
