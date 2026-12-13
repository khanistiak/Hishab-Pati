package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.backup.BackupDiagnosticError
import com.example.data.backup.BackupPreview
import com.example.data.backup.RestoreMode
import com.example.data.backup.RestoreProgress
import com.example.data.backup.RestoreResultSummary
import com.example.data.backup.RestoreUiState
import com.example.data.model.AppLanguage
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.CurrencyFormatter
import java.util.Locale

@Composable
fun BackupRestoreModal(
    state: RestoreUiState,
    isBangla: Boolean,
    currencySymbol: String,
    onSelectMode: (RestoreMode) -> Unit,
    onProceedToConfirm: () -> Unit,
    onBackToPreview: () -> Unit,
    onExecuteRestore: (RestoreMode) -> Unit,
    onExportFreshBackup: () -> Unit,
    onPickAnotherFile: () -> Unit,
    onGoToDashboard: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is RestoreUiState.Idle) return

    val isRestoring = state is RestoreUiState.Step3Restoring
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val language = if (isBangla) AppLanguage.BANGLA else AppLanguage.ENGLISH
    val cardBg = MaterialTheme.colorScheme.surface

    Dialog(
        onDismissRequest = {
            if (!isRestoring) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isRestoring,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("backup_restore_modal"),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp
        ) {
            when (state) {
                is RestoreUiState.Step1Preview -> {
                    Step1BackupPreviewContent(
                        preview = state.preview,
                        selectedMode = state.selectedMode,
                        isBangla = isBangla,
                        language = language,
                        isDark = isDark,
                        onSelectMode = onSelectMode,
                        onProceedToConfirm = onProceedToConfirm,
                        onPickAnotherFile = onPickAnotherFile,
                        onDismiss = onDismiss
                    )
                }
                is RestoreUiState.Step2Confirm -> {
                    Step2ConfirmationContent(
                        preview = state.preview,
                        mode = state.mode,
                        isBangla = isBangla,
                        language = language,
                        isDark = isDark,
                        onBack = onBackToPreview,
                        onExportFreshBackup = onExportFreshBackup,
                        onConfirmRestore = { onExecuteRestore(state.mode) }
                    )
                }
                is RestoreUiState.Step3Restoring -> {
                    Step3RestoringProgressContent(
                        progress = state.progress,
                        isBangla = isBangla,
                        language = language,
                        isDark = isDark
                    )
                }
                is RestoreUiState.Step4Success -> {
                    Step4RestoreSuccessContent(
                        summary = state.summary,
                        isBangla = isBangla,
                        language = language,
                        currencySymbol = currencySymbol,
                        isDark = isDark,
                        onGoToDashboard = onGoToDashboard
                    )
                }
                is RestoreUiState.Step4Error -> {
                    Step4RestoreErrorContent(
                        error = state.error,
                        fileName = state.fileName,
                        isBangla = isBangla,
                        isDark = isDark,
                        onPickAnotherFile = onPickAnotherFile,
                        onDismiss = onDismiss
                    )
                }
                RestoreUiState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun Step1BackupPreviewContent(
    preview: BackupPreview,
    selectedMode: RestoreMode,
    isBangla: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onSelectMode: (RestoreMode) -> Unit,
    onProceedToConfirm: () -> Unit,
    onPickAnotherFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val incomeColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val tileBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = if (isBangla) "ব্যাকআপ রিস্টোর" else "Restore Backup",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    val titleText = if (isBangla) "ব্যাকআপ সারাংশ" else "Backup Summary"
                    val subText = if (isBangla) "ফাইল যাচাইকৃত" else "File verified"
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(subText, OutfitFontFamily),
                            fontWeight = FontWeight.Medium
                        ),
                        color = incomeColor
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("restore_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Compact File Metadata Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tileBg,
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = preview.fileName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = bilingualFontFamily(preview.fileName, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val sizeText = formatFileSize(preview.fileSizeBytes)
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(sizeText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val dateShort = preview.backupDate.take(10)
                val formatLabel = if (isBangla) preview.formatType.displayNameBn else preview.formatType.displayName
                val metaLine = "$formatLabel • $dateShort"
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(metaLine, OutfitFontFamily),
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Concise Migration / Deduplication Notice if applicable
        if (preview.requiresMigration || preview.detectedDuplicatesCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            val dupCountStr = CurrencyFormatter.formatNumber(preview.detectedDuplicatesCount, language)
            val noticeText = buildString {
                if (preview.requiresMigration) {
                    append(if (isBangla) "লিগ্যাসি ফরম্যাট কনভার্ট" else "Legacy format converted")
                }
                if (preview.detectedDuplicatesCount > 0) {
                    if (isNotEmpty()) append(" • ")
                    append(
                        if (isBangla) "${dupCountStr}টি ডুপ্লিকেট বাদ"
                        else "$dupCountStr duplicates skipped"
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = noticeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(noticeText, OutfitFontFamily)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Key Record Counts Grid
        val recordsHeading = if (isBangla) "রেকর্ডসমূহ" else "Records"
        Text(
            text = recordsHeading,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = bilingualFontFamily(recordsHeading, OutfitFontFamily),
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackupMetricChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.AccountBalance,
                    label = if (isBangla) "অ্যাকাউন্ট" else "Accounts",
                    count = preview.accountsCount,
                    accent = MaterialTheme.colorScheme.primary,
                    language = language,
                    isDark = isDark
                )
                BackupMetricChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.ReceiptLong,
                    label = if (isBangla) "লেনদেন" else "Transactions",
                    count = preview.transactionsCount,
                    accent = incomeColor,
                    language = language,
                    isDark = isDark
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackupMetricChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Category,
                    label = if (isBangla) "ক্যাটাগরি" else "Categories",
                    count = preview.categoriesCount,
                    accent = Color(0xFF8B5CF6),
                    language = language,
                    isDark = isDark
                )
                BackupMetricChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.PieChart,
                    label = if (isBangla) "বাজেট" else "Budgets",
                    count = preview.budgetsCount,
                    accent = Color(0xFFF59E0B),
                    language = language,
                    isDark = isDark
                )
            }
            if (preview.debtsCount > 0 || preview.subcategoriesCount > 0 || preview.savingsGoalsCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupMetricChip(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.SwapHoriz,
                        label = if (isBangla) "ঋণ ও ধার" else "Debts & Loans",
                        count = preview.debtsCount,
                        accent = expenseColor,
                        language = language,
                        isDark = isDark
                    )
                    if (preview.savingsGoalsCount > 0) {
                        BackupMetricChip(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Savings,
                            label = if (isBangla) "সঞ্চয় লক্ষ্য" else "Goals",
                            count = preview.savingsGoalsCount,
                            accent = incomeColor,
                            language = language,
                            isDark = isDark
                        )
                    } else {
                        BackupMetricChip(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Category,
                            label = if (isBangla) "সাবক্যাটাগরি" else "Subcategories",
                            count = preview.subcategoriesCount,
                            accent = Color(0xFFEC4899),
                            language = language,
                            isDark = isDark
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Restore Mode Selection (Clean & Concise, no secondary badge clutter)
        val modeHeading = if (isBangla) "রিস্টোর মোড" else "Restore Mode"
        Text(
            text = modeHeading,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = bilingualFontFamily(modeHeading, OutfitFontFamily),
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        RestoreModeOptionCard(
            selected = selectedMode == RestoreMode.REPLACE_ALL,
            title = if (isBangla) "সব প্রতিস্থাপন" else "Replace All",
            description = if (isBangla) "বর্তমান ডাটা মুছে ব্যাকআপ বসবে" else "Overwrites existing data",
            accentColor = expenseColor,
            isDark = isDark,
            testTag = "mode_replace_all_card",
            onClick = { onSelectMode(RestoreMode.REPLACE_ALL) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        RestoreModeOptionCard(
            selected = selectedMode == RestoreMode.MERGE,
            title = if (isBangla) "ডাটা মার্জ" else "Merge Data",
            description = if (isBangla) "বর্তমান ডাটা রেখে নতুন রেকর্ড যোগ হবে" else "Keeps current data, adds new",
            accentColor = MaterialTheme.colorScheme.primary,
            isDark = isDark,
            testTag = "mode_merge_card",
            onClick = { onSelectMode(RestoreMode.MERGE) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Action Buttons (Generous contentPadding + dynamic heightIn to prevent any cropping)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val changeFileLabel = if (isBangla) "অন্য ফাইল" else "Change File"
            OutlinedButton(
                onClick = onPickAnotherFile,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .heightIn(min = 48.dp)
                    .testTag("pick_another_file_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = changeFileLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(changeFileLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }

            val continueLabel = if (isBangla) "পরবর্তী" else "Continue"
            Button(
                onClick = onProceedToConfirm,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("proceed_to_confirm_btn")
            ) {
                Text(
                    text = continueLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(continueLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun Step2ConfirmationContent(
    preview: BackupPreview,
    mode: RestoreMode,
    isBangla: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onBack: () -> Unit,
    onExportFreshBackup: () -> Unit,
    onConfirmRestore: () -> Unit
) {
    val isReplaceAll = mode == RestoreMode.REPLACE_ALL
    val expenseColor = semanticExpenseColor(isDark)
    val accentColor = if (isReplaceAll) expenseColor else MaterialTheme.colorScheme.primary
    val countStr = CurrencyFormatter.formatNumber(preview.totalRecordsCount, language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isReplaceAll) Icons.Default.WarningAmber else Icons.Default.MergeType,
                        contentDescription = if (isBangla) "নিশ্চিতকরণ" else "Confirmation",
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            val confirmTitle = if (isReplaceAll) {
                if (isBangla) "বর্তমান ডাটা প্রতিস্থাপন করবেন?" else "Replace Existing Data?"
            } else {
                if (isBangla) "ডাটা মার্জ নিশ্চিত করুন" else "Confirm Data Merge"
            }
            Text(
                text = confirmTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = bilingualFontFamily(confirmTitle, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Concise Impact Summary Box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = if (isDark) 0.14f else 0.08f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val summaryText = if (isReplaceAll) {
                if (isBangla)
                    "বর্তমান ডাটা মুছে ব্যাকআপের ${countStr}টি রেকর্ড দিয়ে প্রতিস্থাপিত হবে।"
                else
                    "Current data will be replaced with $countStr backup records."
            } else {
                if (isBangla)
                    "বর্তমান ডাটার সাথে ${countStr}টি নতুন রেকর্ড যোগ হবে।"
                else
                    "$countStr records will be merged. Duplicates are skipped."
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = bilingualFontFamily(summaryText, OutfitFontFamily),
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact Optional Safety Backup Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val backupPrompt = if (isBangla) "আগে বর্তমান ব্যাকআপ রাখবেন?" else "Backup current wallet first?"
                Text(
                    text = backupPrompt,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(backupPrompt, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                val backupBtnLabel = if (isBangla) "ব্যাকআপ" else "Backup"
                OutlinedButton(
                    onClick = onExportFreshBackup,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("export_fresh_backup_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = backupBtnLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(backupBtnLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Action Buttons (Zero horizontal/vertical cropping on Replace & Restore / Back)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val backLabel = if (isBangla) "পেছনে" else "Back"
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(0.75f)
                    .heightIn(min = 48.dp)
                    .testTag("confirm_back_btn")
            ) {
                Text(
                    text = backLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(backLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }

            val confirmBtnLabel = if (isReplaceAll) {
                if (isBangla) "প্রতিস্থাপন করুন" else "Replace & Restore"
            } else {
                if (isBangla) "মার্জ করুন" else "Merge Data"
            }
            Button(
                onClick = onConfirmRestore,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor
                ),
                modifier = Modifier
                    .weight(1.45f)
                    .heightIn(min = 48.dp)
                    .testTag("confirm_start_restore_btn")
            ) {
                Text(
                    text = confirmBtnLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(confirmBtnLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun Step3RestoringProgressContent(
    progress: RestoreProgress,
    isBangla: Boolean,
    language: AppLanguage,
    isDark: Boolean
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (progress.percentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250, easing = LinearEasing),
        label = "restore_progress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(76.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(76.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                strokeWidth = 6.dp,
                strokeCap = StrokeCap.Round
            )
            val pctText = CurrencyFormatter.formatPercent(progress.percentage, language)
            Text(
                text = pctText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val titleText = if (isBangla) "ওয়ালেট পুনরুদ্ধার হচ্ছে" else "Restoring Wallet"
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        val stageText = if (isBangla) progress.stage.titleBn else progress.stage.titleEn
        Text(
            text = stageText,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bilingualFontFamily(stageText, OutfitFontFamily),
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (progress.isIndeterminate) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        } else {
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        }

        if (progress.totalRecords > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            val processedStr = CurrencyFormatter.formatNumber(progress.processedRecords, language)
            val totalStr = CurrencyFormatter.formatNumber(progress.totalRecords, language)
            val progressCountText = if (isBangla) {
                "$processedStr / $totalStr রেকর্ড"
            } else {
                "$processedStr / $totalStr records"
            }
            Text(
                text = progressCountText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(progressCountText, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Step4RestoreSuccessContent(
    summary: RestoreResultSummary,
    isBangla: Boolean,
    language: AppLanguage,
    currencySymbol: String,
    isDark: Boolean,
    onGoToDashboard: () -> Unit
) {
    val incomeColor = semanticIncomeColor(isDark)
    val totalRestoredStr = CurrencyFormatter.formatNumber(summary.totalRestoredRecords, language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = incomeColor.copy(alpha = 0.15f),
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = if (isBangla) "সফল" else "Success",
                    tint = incomeColor,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val successTitle = if (isBangla) "ওয়ালেট পুনরুদ্ধার সম্পন্ন!" else "Wallet Restored Successfully!"
        Text(
            text = successTitle,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = bilingualFontFamily(successTitle, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        val restoredSub = if (isBangla) {
            "${totalRestoredStr}টি রেকর্ড পুনরুদ্ধার ও যাচাইকৃত"
        } else {
            "$totalRestoredStr records restored & verified"
        }
        Text(
            text = restoredSub,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(restoredSub, OutfitFontFamily),
                fontWeight = FontWeight.SemiBold
            ),
            color = incomeColor,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Compact Breakdown Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatRow(
                    label = if (isBangla) "মোড" else "Mode",
                    value = if (isBangla) summary.mode.titleBn else summary.mode.titleEn
                )
                SummaryStatRow(
                    label = if (isBangla) "লেনদেন" else "Transactions",
                    value = CurrencyFormatter.formatNumber(summary.transactionsRestored, language)
                )
                SummaryStatRow(
                    label = if (isBangla) "অ্যাকাউন্ট" else "Accounts",
                    value = CurrencyFormatter.formatNumber(summary.accountsRestored, language)
                )
                val catStr = CurrencyFormatter.formatNumber(summary.categoriesRestored, language)
                val subStr = CurrencyFormatter.formatNumber(summary.subcategoriesRestored, language)
                SummaryStatRow(
                    label = if (isBangla) "ক্যাটাগরি" else "Categories",
                    value = if (summary.subcategoriesRestored > 0) "$catStr / $subStr" else catStr
                )
                if (summary.budgetsRestored > 0 || summary.debtsRestored > 0) {
                    val bStr = CurrencyFormatter.formatNumber(summary.budgetsRestored, language)
                    val dStr = CurrencyFormatter.formatNumber(summary.debtsRestored, language)
                    SummaryStatRow(
                        label = if (isBangla) "বাজেট ও ঋণ" else "Budgets & Debts",
                        value = "$bStr / $dStr"
                    )
                }
                if (summary.skippedDuplicatesCount > 0) {
                    SummaryStatRow(
                        label = if (isBangla) "ডুপ্লিকেট বাদ" else "Duplicates Skipped",
                        value = CurrencyFormatter.formatNumber(summary.skippedDuplicatesCount, language),
                        valueColor = Color(0xFFF59E0B)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = incomeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        val netWorthLabel = if (isBangla) "যাচাইকৃত নিট সম্পদ" else "Verified Net Worth"
                        Text(
                            text = netWorthLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(netWorthLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val netWorthValue = CurrencyFormatter.format(
                        summary.verifiedNetWorth,
                        currencySymbol,
                        language = language
                    )
                    Text(
                        text = netWorthValue,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = bilingualFontFamily(netWorthValue, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val dashLabel = if (isBangla) "ড্যাশবোর্ডে যান" else "Go to Dashboard"
        Button(
            onClick = onGoToDashboard,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("go_to_dashboard_btn")
        ) {
            Text(
                text = dashLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = bilingualFontFamily(dashLabel, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Step4RestoreErrorContent(
    error: BackupDiagnosticError,
    fileName: String,
    isBangla: Boolean,
    isDark: Boolean,
    onPickAnotherFile: () -> Unit,
    onDismiss: () -> Unit
) {
    var showTechDetails by remember { mutableStateOf(false) }
    val expenseColor = semanticExpenseColor(isDark)
    val incomeColor = semanticIncomeColor(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = expenseColor.copy(alpha = 0.14f),
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = if (isBangla) "রিস্টোর ত্রুটি" else "Restore Error",
                    tint = expenseColor,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val errTitle = if (isBangla) error.userTitleBn else error.userTitleEn
        Text(
            text = errTitle,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = bilingualFontFamily(errTitle, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        val errMsg = if (isBangla) error.userMessageBn else error.userMessageEn
        Text(
            text = errMsg,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bilingualFontFamily(errMsg, OutfitFontFamily),
                lineHeight = 20.sp
            ),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (error.existingDataPreserved) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = incomeColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, incomeColor.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = incomeColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val safeMsg = if (isBangla) {
                        "বর্তমান ডাটা অপরিবর্তিত রয়েছে।"
                    } else {
                        "Your existing data was not changed."
                    }
                    Text(
                        text = safeMsg,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(safeMsg, OutfitFontFamily),
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Expandable Technical Diagnostics
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showTechDetails = !showTechDetails }
                .testTag("toggle_technical_details_btn")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val techLabel = if (isBangla) "টেকনিক্যাল বিবরণ" else "Technical Details"
                    Text(
                        text = techLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(techLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showTechDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showTechDetails) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Code: ${error.errorCode.code}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = expenseColor
                        )
                        Text(
                            text = "Stage: ${error.failedStage.stepNumber}/${error.failedStage.totalSteps} (${error.failedStage.titleEn})",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (fileName.isNotBlank()) {
                            Text(
                                text = "File: $fileName",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Diagnostic: ${error.technicalDetails}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val closeLabel = if (isBangla) "বন্ধ" else "Close"
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .heightIn(min = 48.dp)
                    .testTag("error_close_btn")
            ) {
                Text(
                    text = closeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(closeLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }

            val anotherFileLabel = if (isBangla) "অন্য ফাইল" else "Change File"
            Button(
                onClick = onPickAnotherFile,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 48.dp)
                    .testTag("error_try_another_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = anotherFileLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(anotherFileLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    ),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BackupMetricChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    count: Int,
    accent: Color,
    language: AppLanguage,
    isDark: Boolean
) {
    val countText = CurrencyFormatter.formatNumber(count, language)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = countText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(countText, OutfitFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RestoreModeOptionCard(
    selected: Boolean,
    title: String,
    description: String,
    accentColor: Color,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val borderColor = if (selected) {
        accentColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val containerColor = if (selected) {
        accentColor.copy(alpha = if (isDark) 0.16f else 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.6.dp else 0.9.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = accentColor
                ),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(description, OutfitFontFamily)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SummaryStatRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily)
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
