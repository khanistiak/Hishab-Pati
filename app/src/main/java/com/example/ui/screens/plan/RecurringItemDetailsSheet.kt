package com.example.ui.screens.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CategoryEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryIcon
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringItemDetailsSheet(
    item: RecurringRadarItem,
    pendingLog: PendingRecurringLogState?,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onQuickLog: () -> Unit,
    onUndoPendingLog: () -> Unit,
    onEdit: () -> Unit,
    onDeleteCustomRule: (() -> Unit)?
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()

    var confirmDeletePending by remember(item.id) { mutableStateOf(false) }

    val isLogged = item.status == RecurringDueStatus.LOGGED_THIS_MONTH
    val isIncome = item.type == TransactionType.INCOME

    val localizedCategory = remember(item.category, categories, language) {
        val matched = categories.firstOrNull { it.name.equals(item.category, ignoreCase = true) }
        val baseName = matched?.getDisplayName(language) ?: item.category
        if (item.subcategory.isNotBlank()) "$baseName · ${item.subcategory}" else baseName
    }

    val statusColor = when {
        pendingLog != null -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        item.status == RecurringDueStatus.LOGGED_THIS_MONTH -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        item.status == RecurringDueStatus.DUE_TODAY -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        item.status == RecurringDueStatus.OVERDUE -> ExpenseRed
        else -> MaterialTheme.colorScheme.primary
    }

    val statusDescription = when {
        pendingLog != null -> {
            val secStr = if (isBn) {
                CurrencyFormatter.convertToBanglaDigits(pendingLog.remainingSeconds.toString())
            } else {
                pendingLog.remainingSeconds.toString()
            }
            if (isBn) "${secStr} সেকেন্ডে লগ সম্পন্ন হবে" else "Finalizing log in ${secStr}s"
        }
        item.status == RecurringDueStatus.LOGGED_THIS_MONTH -> AppStrings.t("recurring_logged_this_month", language)
        item.status == RecurringDueStatus.DUE_TODAY -> if (isBn) "আজ পরিশোধের তারিখ" else "Due today"
        item.status == RecurringDueStatus.OVERDUE -> {
            val d = abs(item.daysDelta)
            if (isBn) "${CurrencyFormatter.convertToBanglaDigits(d.toString())} দিন বিলম্বিত" else "Overdue by $d day${if (d == 1) "" else "s"}"
        }
        else -> {
            val d = item.daysDelta
            if (isBn) "${CurrencyFormatter.convertToBanglaDigits(d.toString())} দিন পর বাকি" else "Due in $d day${if (d == 1) "" else "s"}"
        }
    }

    val lastLoggedText = remember(item.lastLoggedTimestamp, item.lastLoggedAmount, item.amount, currencySymbol, language) {
        val ts = item.lastLoggedTimestamp
        if (ts == null) {
            AppStrings.t("recurring_not_logged_yet", language)
        } else {
            val formattedDate = DateFormatter.formatFull(ts, language)
            val loggedAmt = item.lastLoggedAmount
            if (loggedAmt != null && abs(loggedAmt - item.amount) > 0.01) {
                val amtStr = CurrencyFormatter.format(loggedAmt, currencySymbol, language = language)
                "$formattedDate ($amtStr)"
            } else {
                formattedDate
            }
        }
    }

    val typeLabel = if (isIncome) AppStrings.t("income", language) else AppStrings.t("expenses", language)
    val typeAccent = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.primary
    val billingDayLabel = RecurringRadarCalculator.formatOrdinalDay(item.dayOfMonth, language)
    val walletDisplayName = item.accountName.ifBlank {
        if (isBn) "ডিফল্ট ওয়ালেট" else "Default wallet"
    }
    val sourceDisplayText = if (item.isCustomRule) {
        AppStrings.t("recurring_source_custom", language)
    } else {
        AppStrings.t("recurring_source_auto", language)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("recurring_item_details_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIcon(
                    iconName = item.iconName,
                    colorHex = item.colorHex,
                    size = 46.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = typeAccent.copy(alpha = if (isDark) 0.18f else 0.11f)
                        ) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = typeAccent,
                                    fontSize = 10.5.sp
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = statusColor.copy(alpha = if (isDark) 0.20f else 0.12f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            ) {
                                if (isLogged && pendingLog == null) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = statusDescription,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        fontSize = 10.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("recurring_details_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Monthly Amount Hero Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.36f else 0.45f),
                border = BorderStroke(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.32f else 0.48f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "মাসিক পরিমাণ" else "Monthly amount",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = (if (isIncome) "+" else "") + CurrencyFormatter.format(
                                item.amount,
                                currencySymbol,
                                language = language
                            ),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp,
                                color = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = AppStrings.t("per_month_short", language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }

            // Structured Metadata Details Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.25f else 0.32f),
                border = BorderStroke(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                val billingDayTint = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
                val categoryTint = if (isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                val walletTint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                val lastLoggedTint = if (isDark) Color(0xFF93A3F8) else Color(0xFF5468D4)
                val sourceTint = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
                val notesTint = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
                val badgeAlpha = if (isDark) 0.18f else 0.12f

                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    RecurringDetailRow(
                        icon = Icons.Default.Schedule,
                        iconTint = billingDayTint,
                        iconContainerColor = billingDayTint.copy(alpha = badgeAlpha),
                        label = AppStrings.t("recurring_billing_day", language),
                        value = billingDayLabel
                    )
                    DetailHairlineDivider()
                    RecurringDetailRow(
                        icon = Icons.Default.Category,
                        iconTint = categoryTint,
                        iconContainerColor = categoryTint.copy(alpha = badgeAlpha),
                        label = if (isBn) "ক্যাটাগরি" else "Category",
                        value = localizedCategory
                    )
                    DetailHairlineDivider()
                    RecurringDetailRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = walletTint,
                        iconContainerColor = walletTint.copy(alpha = badgeAlpha),
                        label = if (isBn) "ওয়ালেট" else "Wallet",
                        value = walletDisplayName
                    )
                    DetailHairlineDivider()
                    RecurringDetailRow(
                        icon = Icons.Default.CheckCircle,
                        iconTint = statusColor,
                        iconContainerColor = statusColor.copy(alpha = badgeAlpha),
                        label = AppStrings.t("recurring_status_label", language),
                        value = statusDescription,
                        valueColor = statusColor
                    )
                    DetailHairlineDivider()
                    RecurringDetailRow(
                        icon = Icons.Default.History,
                        iconTint = lastLoggedTint,
                        iconContainerColor = lastLoggedTint.copy(alpha = badgeAlpha),
                        label = AppStrings.t("recurring_last_logged", language),
                        value = lastLoggedText,
                        valueColor = if (item.lastLoggedTimestamp != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    DetailHairlineDivider()
                    RecurringDetailRow(
                        icon = Icons.Default.Info,
                        iconTint = sourceTint,
                        iconContainerColor = sourceTint.copy(alpha = badgeAlpha),
                        label = AppStrings.t("recurring_source_label", language),
                        value = sourceDisplayText
                    )
                    if (item.notes.isNotBlank()) {
                        DetailHairlineDivider()
                        RecurringDetailRow(
                            icon = Icons.Default.Notes,
                            iconTint = notesTint,
                            iconContainerColor = notesTint.copy(alpha = badgeAlpha),
                            label = if (isBn) "নোট" else "Notes",
                            value = item.notes,
                            maxLines = 3
                        )
                    }
                }
            }

            // Primary Action Area: Undo Countdown / Log Now (for non-logged items)
            if (pendingLog != null || !isLogged) {
                AnimatedContent(
                    targetState = pendingLog != null,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                    label = "recurring_details_log_undo"
                ) { isCountingDown ->
                    if (isCountingDown && pendingLog != null) {
                        val progressAnim = remember(pendingLog.startedAtMillis) {
                            val elapsed = (System.currentTimeMillis() - pendingLog.startedAtMillis)
                                .coerceIn(0L, pendingLog.totalDurationMillis)
                            val initialFraction = (1f - elapsed.toFloat() / pendingLog.totalDurationMillis.toFloat())
                                .coerceIn(0f, 1f)
                            Animatable(initialFraction)
                        }
                        LaunchedEffect(pendingLog.startedAtMillis, reducedMotion) {
                            if (!reducedMotion) {
                                val elapsed = (System.currentTimeMillis() - pendingLog.startedAtMillis)
                                    .coerceIn(0L, pendingLog.totalDurationMillis)
                                val remainingMs = (pendingLog.totalDurationMillis - elapsed).coerceAtLeast(50L)
                                progressAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = remainingMs.toInt(),
                                        easing = LinearEasing
                                    )
                                )
                            }
                        }

                        val secStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(pendingLog.remainingSeconds.toString())}সে"
                        } else {
                            "${pendingLog.remainingSeconds}s"
                        }
                        val undoAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUndoPendingLog()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = undoAccent.copy(alpha = if (isDark) 0.16f else 0.11f),
                            border = BorderStroke(1.2.dp, undoAccent.copy(alpha = if (isDark) 0.42f else 0.34f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("recurring_details_undo_btn")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(
                                            fraction = if (reducedMotion) {
                                                (pendingLog.remainingSeconds / 5f).coerceIn(0f, 1f)
                                            } else {
                                                progressAnim.value.coerceIn(0f, 1f)
                                            }
                                        )
                                        .background(undoAccent.copy(alpha = if (isDark) 0.22f else 0.16f))
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Undo,
                                        contentDescription = AppStrings.t("undo", language),
                                        tint = undoAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${AppStrings.t("undo", language)} ($secStr)",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = undoAccent,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickLog()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("recurring_details_log_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.t("recurring_log_this_month", language),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Manage Actions Row: Edit & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.45f else 0.35f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("recurring_details_edit_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "সম্পাদনা" else "Edit",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onDeleteCustomRule != null) {
                    OutlinedButton(
                        onClick = {
                            if (confirmDeletePending) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteCustomRule()
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                confirmDeletePending = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (confirmDeletePending) {
                                ExpenseRed.copy(alpha = if (isDark) 0.22f else 0.12f)
                            } else {
                                Color.Transparent
                            },
                            contentColor = ExpenseRed
                        ),
                        border = BorderStroke(
                            1.dp,
                            ExpenseRed.copy(alpha = if (confirmDeletePending) 0.7f else 0.38f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("recurring_details_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = ExpenseRed,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (confirmDeletePending) {
                                AppStrings.t("recurring_delete_confirm_prompt", language)
                            } else {
                                if (isBn) "মুছুন" else "Delete"
                            },
                            color = ExpenseRed,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RecurringDetailRow(
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 2
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconContainerColor,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp
            ),
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = valueColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            textAlign = TextAlign.End,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1.35f)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun DetailHairlineDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
        thickness = 0.6.dp
    )
}
