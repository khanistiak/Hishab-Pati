package com.example.ui.screens.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.DisableSheetForceDark
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.components.selectionScaleFeedback
import com.example.ui.components.sheetSpringSettle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import java.util.Locale

private data class GoalIconCategoryGroup(
    val titleEn: String,
    val titleBn: String,
    val iconNames: List<String>
)

private val GoalIconGroups: List<GoalIconCategoryGroup> = listOf(
    GoalIconCategoryGroup(
        titleEn = "Essentials",
        titleBn = "প্রয়োজনীয়",
        iconNames = listOf("savings", "security", "home", "school", "hospital", "family", "category", "trending")
    ),
    GoalIconCategoryGroup(
        titleEn = "Lifestyle & Travel",
        titleBn = "ভ্রমণ ও লাইফস্টাইল",
        iconNames = listOf("flight", "beach", "car", "bike", "apartment", "restaurant", "fitness", "pets")
    ),
    GoalIconCategoryGroup(
        titleEn = "Tech, Gifts & Gear",
        titleBn = "প্রযুক্তি ও শখ",
        iconNames = listOf("laptop", "phone", "camera", "music", "diamond", "gift", "cart", "build")
    )
)

/**
 * Merged compact bottom sheet combining Theme Color swatches and Goal Icon grid
 * with a live preview header.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalCustomizeIconColorSheet(
    themeColors: List<GoalColorOption>,
    goalIcons: List<GoalIconItem>,
    selectedColorIndex: Int,
    selectedIconIndex: Int,
    onSelectColor: (Int) -> Unit,
    onSelectIcon: (Int) -> Unit,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val sheetBg = if (isDark) Color(0xFF131826) else Color(0xFFF8FAFC)
    val cardBg = if (isDark) Color(0xFF1C2233).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x1A6366F1)

    val safeColorIdx = selectedColorIndex.coerceIn(0, (themeColors.size - 1).coerceAtLeast(0))
    val safeIconIdx = selectedIconIndex.coerceIn(0, (goalIcons.size - 1).coerceAtLeast(0))
    val activeColorOpt = themeColors[safeColorIdx]
    val activeIconOpt = goalIcons[safeIconIdx]

    val swatchRowState = rememberLazyListState()
    LaunchedEffect(safeColorIdx) {
        swatchRowState.animateScrollToItem((safeColorIdx - 2).coerceAtLeast(0))
    }

    val iconIndexByName = remember(goalIcons) {
        goalIcons.mapIndexed { idx, item -> item.name.lowercase(Locale.US) to idx }.toMap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1))
            )
        }
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetSpringSettle(triggerKey = "goal_picker_sheet")
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 2.dp, bottom = 18.dp)
                .testTag("customize_icon_color_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = activeColorOpt.color.copy(alpha = if (isDark) 0.20f else 0.14f),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("customize_sheet_live_preview")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = activeIconOpt.icon,
                            contentDescription = "${activeIconOpt.label} ${activeColorOpt.name}",
                            tint = activeColorOpt.color,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val title = if (isBn) "আইকন ও রঙ কাস্টমাইজ" else "Customize Icon & Color"
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = "${activeIconOpt.label} · ${activeColorOpt.name}"
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                            color = activeColorOpt.color,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SheetHeaderCircleActionButton(
                    icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                    contentDescription = AppStrings.t("close", language),
                    isDark = isDark,
                    onClick = onDismiss,
                    testTag = "close_customize_icon_color_sheet"
                )
            }

            // Theme Color Swatch Row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val colorHeader = if (isBn) "থিম রঙ" else "Theme Color"
                        Text(
                            text = colorHeader,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(colorHeader, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                            )
                        )
                        Text(
                            text = activeColorOpt.name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(activeColorOpt.name, OutfitFontFamily),
                                color = activeColorOpt.color,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    LazyRow(
                        state = swatchRowState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_color_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(themeColors) { index, colorOption ->
                            val isSelected = safeColorIdx == index
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectColor(index) }
                                    .testTag("theme_color_option_${colorOption.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .selectionScaleFeedback(isSelected = isSelected, selectedScale = 1.12f)
                                        .clip(CircleShape)
                                        .background(colorOption.color)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.5.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                                                    shape = CircleShape
                                                )
                                            }
                                        )
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected color ${colorOption.name}",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Categorized Scrollable Goal Icon Grid
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val iconHeader = if (isBn) "গোল আইকন" else "Goal Icon"
                    Text(
                        text = iconHeader,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(iconHeader, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        ),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 264.dp)
                            .testTag("all_icons_grid")
                    ) {
                        GoalIconGroups.forEach { group ->
                            val groupItems = group.iconNames.mapNotNull { name ->
                                val idx = iconIndexByName[name] ?: return@mapNotNull null
                                idx to goalIcons[idx]
                            }
                            if (groupItems.isNotEmpty()) {
                                item(
                                    key = "group_${group.titleEn}",
                                    span = { GridItemSpan(4) }
                                ) {
                                    val groupTitle = if (isBn) group.titleBn else group.titleEn
                                    Text(
                                        text = groupTitle.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(groupTitle, OutfitFontFamily),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                                        ),
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp, start = 2.dp)
                                    )
                                }
                                items(
                                    items = groupItems,
                                    key = { (_, item) -> item.name }
                                ) { (index, iconItem) ->
                                    val isSelected = safeIconIdx == index
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectIcon(index) }
                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                            .testTag("all_icons_item_${iconItem.name}")
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) {
                                                activeColorOpt.color.copy(alpha = if (isDark) 0.24f else 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.55f)
                                            },
                                            border = if (isSelected) {
                                                BorderStroke(1.4.dp, activeColorOpt.color.copy(alpha = 0.7f))
                                            } else {
                                                null
                                            },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .selectionScaleFeedback(isSelected = isSelected, selectedScale = 1.08f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = iconItem.icon,
                                                    contentDescription = iconItem.label,
                                                    tint = if (isSelected) {
                                                        activeColorOpt.color
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                                    },
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = iconItem.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(iconItem.label, OutfitFontFamily),
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f)
                                                }
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Done Action
            val doneLabel = if (isBn) "সম্পন্ন" else "Done"
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customize_icon_color_done_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = doneLabel,
                    fontFamily = bilingualFontFamily(doneLabel, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
