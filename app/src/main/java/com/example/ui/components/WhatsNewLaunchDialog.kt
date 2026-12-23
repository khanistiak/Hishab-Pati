package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.data.model.AppLanguage
import com.example.data.update.CategorizedChangelog
import com.example.data.update.ChangelogCategory
import com.example.data.update.ChangelogExtractor
import com.example.data.update.ReleaseNoteEntry
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.dualScriptAnnotatedString
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.util.AppStrings

/**
 * Computes a system fontScale-aware TextUnit that preserves user accessibility scaling
 * while gently dampening extreme scale factors (>1.15f) so headings, badges, and bullets
 * remain crisp and free from clipping or cramping inside compact sheets and cards.
 */
internal fun adaptiveFontScaledSp(
    baseSp: Float,
    systemFontScale: Float,
    maxEffectiveScale: Float = 1.48f
): TextUnit {
    val safeScale = systemFontScale.coerceAtLeast(1f)
    val effectiveScale = if (safeScale <= 1.15f) {
        safeScale
    } else {
        (1.15f + (safeScale - 1.15f) * 0.52f).coerceAtMost(maxEffectiveScale)
    }
    return ((baseSp * effectiveScale) / safeScale).sp
}

@Composable
fun GroupedChangelogSections(
    entry: ReleaseNoteEntry,
    language: AppLanguage,
    isDark: Boolean,
    showSectionDividers: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isBangla = language == AppLanguage.BANGLA
    val categorized = remember(entry, isBangla) {
        val rawCategorized = entry.categorizedFor(isBangla = isBangla)
        if (rawCategorized.isEmpty) {
            CategorizedChangelog(
                generalItems = ChangelogExtractor.fallbackHighlights(isBangla = isBangla)
            )
        } else {
            rawCategorized
        }
    }

    CategorizedChangelogSections(
        categorized = categorized,
        language = language,
        isDark = isDark,
        showSectionDividers = showSectionDividers,
        modifier = modifier
    )
}

@Composable
fun CategorizedChangelogSections(
    categorized: CategorizedChangelog,
    language: AppLanguage,
    isDark: Boolean,
    showSectionDividers: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isBangla = language == AppLanguage.BANGLA
    if (categorized.isEmpty) return

    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val hasTaggedSections = remember(categorized) {
        categorized.newItems.isNotEmpty() ||
            categorized.improvedItems.isNotEmpty() ||
            categorized.fixedItems.isNotEmpty()
    }

    val sectionGroups = remember(categorized) {
        buildList {
            fun cleaned(items: List<String>) = items.mapNotNull { raw ->
                val clean = ChangelogExtractor.sanitizeDisplayBullet(raw)
                if (clean.isNotBlank()) dualScriptAnnotatedString(clean) else null
            }

            if (categorized.newItems.isNotEmpty()) {
                val items = cleaned(categorized.newItems)
                if (items.isNotEmpty()) add(ChangelogCategory.NEW to items)
            }
            if (categorized.improvedItems.isNotEmpty()) {
                val items = cleaned(categorized.improvedItems)
                if (items.isNotEmpty()) add(ChangelogCategory.IMPROVED to items)
            }
            if (categorized.fixedItems.isNotEmpty()) {
                val items = cleaned(categorized.fixedItems)
                if (items.isNotEmpty()) add(ChangelogCategory.FIXED to items)
            }
            if (categorized.generalItems.isNotEmpty()) {
                val items = cleaned(categorized.generalItems)
                if (items.isNotEmpty()) add(ChangelogCategory.GENERAL to items)
            }
        }
    }

    val badgeFontSize = adaptiveFontScaledSp(11f, fontScale, maxEffectiveScale = 1.38f)
    val badgeLineHeight = adaptiveFontScaledSp(14f, fontScale, maxEffectiveScale = 1.38f)
    val bodyFontSize = adaptiveFontScaledSp(13.2f, fontScale, maxEffectiveScale = 1.45f)
    val bodyLineHeight = adaptiveFontScaledSp(if (isBangla) 19.5f else 18.5f, fontScale, maxEffectiveScale = 1.45f)
    val dotTopPadding = if (fontScale > 1.3f) 8.dp else 7.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        sectionGroups.forEachIndexed { groupIndex, (category, items) ->
            val sectionTitle: String?
            val pillBgColor: Color
            val pillBorderColor: Color
            val pillTextColor: Color
            val dotColor: Color
            val itemTextColor: Color

            when (category) {
                ChangelogCategory.NEW -> {
                    sectionTitle = AppStrings.t("whats_new_section_new", language)
                    pillBgColor = primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                    pillBorderColor = primaryColor.copy(alpha = if (isDark) 0.36f else 0.22f)
                    pillTextColor = primaryColor
                    dotColor = primaryColor
                    itemTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                }

                ChangelogCategory.IMPROVED -> {
                    sectionTitle = AppStrings.t("whats_new_section_improved", language)
                    pillBgColor = secondaryColor.copy(alpha = if (isDark) 0.20f else 0.11f)
                    pillBorderColor = secondaryColor.copy(alpha = if (isDark) 0.32f else 0.20f)
                    pillTextColor = secondaryColor
                    dotColor = secondaryColor
                    itemTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                }

                ChangelogCategory.FIXED -> {
                    sectionTitle = AppStrings.t("whats_new_section_fixed", language)
                    pillBgColor = if (isDark) {
                        Color(0xFF064E3B).copy(alpha = 0.72f)
                    } else {
                        Color(0xFFDCFCE7)
                    }
                    pillBorderColor = if (isDark) {
                        Color(0xFF34D399).copy(alpha = 0.42f)
                    } else {
                        Color(0xFF16A34A).copy(alpha = 0.28f)
                    }
                    pillTextColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                    dotColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                    itemTextColor = if (isDark) Color(0xFFBBF7D0) else Color(0xFF14532D)
                }

                ChangelogCategory.GENERAL -> {
                    sectionTitle = if (hasTaggedSections) {
                        if (isBangla) "অন্যান্য" else "Other"
                    } else {
                        null
                    }
                    pillBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.75f)
                    pillBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    pillTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    dotColor = primaryColor.copy(alpha = 0.85f)
                    itemTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (sectionTitle != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBgColor,
                        border = BorderStroke(0.75.dp, pillBorderColor)
                    ) {
                        val baseLabelStyle = MaterialTheme.typography.labelSmall
                        Text(
                            text = dualScriptAnnotatedString(sectionTitle),
                            style = baseLabelStyle.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = badgeFontSize,
                                lineHeight = badgeLineHeight,
                                color = pillTextColor
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items.forEach { styledItem ->
                        val baseBodyStyle = MaterialTheme.typography.bodySmall
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = dotTopPadding)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = styledItem,
                                style = baseBodyStyle.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontSize = bodyFontSize,
                                    lineHeight = bodyLineHeight,
                                    color = itemTextColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (showSectionDividers && groupIndex < sectionGroups.lastIndex) {
                HorizontalDivider(
                    color = if (isDark) Color(0x14FFFFFF) else Color(0x0D000000)
                )
            }
        }
    }
}

@Composable
fun ChangelogBulletList(
    bullets: List<String>,
    isDark: Boolean,
    showDividers: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val bodyFontSize = adaptiveFontScaledSp(13.2f, fontScale, maxEffectiveScale = 1.45f)
    val bodyLineHeight = adaptiveFontScaledSp(19f, fontScale, maxEffectiveScale = 1.45f)
    val dotColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (showDividers) 9.dp else 8.dp)
    ) {
        bullets.forEachIndexed { index, bullet ->
            val bodyText = ChangelogExtractor.sanitizeDisplayBullet(bullet)
            if (bodyText.isNotBlank()) {
                val baseBodyStyle = MaterialTheme.typography.bodySmall
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = dualScriptAnnotatedString(bodyText),
                        style = baseBodyStyle.copy(
                            fontFamily = OutfitFontFamily,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showDividers && index < bullets.lastIndex) {
                    HorizontalDivider(
                        color = if (isDark) Color(0x12FFFFFF) else Color(0x0A000000)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsNewLaunchDialog(
    entry: ReleaseNoteEntry?,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    if (entry == null) return

    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val ctaGradient = LocalPrimaryCtaGradient.current
    val themeOption = LocalThemeColorOption.current
    val systemFontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    val categorized = entry.categorizedFor(isBangla = isBangla)
    if (categorized.isEmpty && entry.categorizedFor(isBangla = !isBangla).isEmpty) return

    val cleanTitleRaw = ChangelogExtractor.sanitizeDisplayBullet(
        entry.titleFor(isBangla)
    )
    val title = cleanTitleRaw.trim()
    val dateLabel = if (isBangla) entry.dateBn else entry.dateEn

    val dialogShape = RoundedCornerShape(28.dp)
    val glassBaseColor = when {
        themeOption.isRoyalIndigoSignature() && isDark -> Color(0xFF151A2B).copy(alpha = 0.96f)
        themeOption.isRoyalIndigoSignature() -> Color(0xFFFDFEFF).copy(alpha = 0.96f)
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val glassSheenBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.08f),
                primaryColor.copy(alpha = 0.08f),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.72f),
                primaryColor.copy(alpha = 0.06f),
                if (themeOption.isRoyalIndigoSignature()) {
                    Color(0xFFFCE7F3).copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.14f)
                }
            )
        )
    }
    val glassBorderBrush = Brush.linearGradient(
        if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.08f),
                primaryColor.copy(alpha = 0.30f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                primaryColor.copy(alpha = 0.24f)
            )
        }
    )
    val innerPanelColor = if (isDark) {
        Color.White.copy(alpha = 0.045f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
    val innerPanelBorder = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
    }

    val headerTitleSize = adaptiveFontScaledSp(19f, systemFontScale, maxEffectiveScale = 1.42f)
    val headerTitleLine = adaptiveFontScaledSp(24f, systemFontScale, maxEffectiveScale = 1.42f)
    val badgeTextSize = adaptiveFontScaledSp(11f, systemFontScale, maxEffectiveScale = 1.38f)
    val subtitleSize = adaptiveFontScaledSp(12f, systemFontScale, maxEffectiveScale = 1.40f)
    val subtitleLine = adaptiveFontScaledSp(16.5f, systemFontScale, maxEffectiveScale = 1.40f)
    val releaseTitleSize = adaptiveFontScaledSp(15f, systemFontScale, maxEffectiveScale = 1.42f)
    val releaseTitleLine = adaptiveFontScaledSp(20.5f, systemFontScale, maxEffectiveScale = 1.42f)
    val ctaTextSize = adaptiveFontScaledSp(15f, systemFontScale, maxEffectiveScale = 1.38f)

    val dialogPop = rememberDialogPopState(onDismiss = onDismiss)
    Dialog(
        onDismissRequest = dialogPop.dismissWithAnimation,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        SideEffect {
            dialogWindowProvider?.window?.setDimAmount(if (isDark) 0.46f else 0.26f)
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val isTightLayout = maxWidth < 360.dp || systemFontScale > 1.25f
            val dialogPadding = if (isTightLayout) 18.dp else 22.dp
            val maxDialogHeight = (maxHeight * 0.88f).coerceAtLeast(280.dp)
            val maxDialogWidth = if (maxWidth >= 520.dp) 440.dp else 404.dp

            Surface(
                modifier = Modifier
                    .fillMaxWidth(if (isTightLayout) 0.96f else 0.92f)
                    .widthIn(max = maxDialogWidth)
                    .heightIn(max = maxDialogHeight)
                    .then(dialogPop.modifier)
                    .testTag("whats_new_launch_dialog"),
                shape = dialogShape,
                color = glassBaseColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(glassSheenBrush)
                        .border(BorderStroke(1.dp, glassBorderBrush), dialogShape)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = dialogPadding, vertical = dialogPadding)
                    ) {
                        // Scrollable header + grouped changelog content so all text remains accessible
                        // and legible on compact screens or large system display/font sizes.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .testTag("whats_new_launch_scroll_content")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isTightLayout) 40.dp else 44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f))
                                        .border(
                                            width = 1.dp,
                                            color = primaryColor.copy(alpha = if (isDark) 0.34f else 0.22f),
                                            shape = RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(if (isTightLayout) 20.dp else 22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    val whatsNewLabel = AppStrings.t("whats_new", language)
                                    val baseTitleStyle = MaterialTheme.typography.titleLarge
                                    val baseBadgeStyle = MaterialTheme.typography.labelSmall

                                    FlowRow(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = dualScriptAnnotatedString(whatsNewLabel),
                                            style = baseTitleStyle.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = headerTitleSize,
                                                lineHeight = headerTitleLine,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        ) {
                                            val versionText = "v${entry.version}"
                                            Text(
                                                text = dualScriptAnnotatedString(versionText),
                                                style = baseBadgeStyle.copy(
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = badgeTextSize,
                                                    color = primaryColor
                                                ),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    val subtitleText = buildString {
                                        append(AppStrings.t("whats_new_updated_subtitle", language))
                                        if (dateLabel.isNotBlank()) {
                                            append(" · ")
                                            append(dateLabel)
                                        }
                                    }
                                    val baseSubtitleStyle = MaterialTheme.typography.bodySmall
                                    Text(
                                        text = dualScriptAnnotatedString(subtitleText),
                                        style = baseSubtitleStyle.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontSize = subtitleSize,
                                            lineHeight = subtitleLine,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }

                            if (title.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                val baseReleaseTitleStyle = MaterialTheme.typography.titleMedium
                                Text(
                                    text = dualScriptAnnotatedString(title),
                                    style = baseReleaseTitleStyle.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = releaseTitleSize,
                                        lineHeight = releaseTitleLine,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(innerPanelColor)
                                    .border(
                                        width = 1.dp,
                                        color = innerPanelBorder,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                GroupedChangelogSections(
                                    entry = entry,
                                    language = language,
                                    isDark = isDark,
                                    showSectionDividers = true
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val buttonShape = RoundedCornerShape(50)
                        val gotItText = AppStrings.t("whats_new_got_it", language)
                        val baseCtaStyle = MaterialTheme.typography.labelLarge
                        Button(
                            onClick = dialogPop.dismissWithAnimation,
                            shape = buttonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(buttonShape)
                                .background(ctaGradient)
                                .testTag("whats_new_launch_got_it_button")
                        ) {
                            Text(
                                text = dualScriptAnnotatedString(gotItText),
                                style = baseCtaStyle.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = ctaTextSize,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
