package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.ocr.ParsedReceiptData
import com.example.ocr.ReceiptParser
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ConfirmedReceiptDraft(
    val amount: Double,
    val title: String,
    val categoryName: String,
    val subcategoryName: String,
    val accountId: String,
    val dateMillis: Long?,
    val notes: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptReviewDialog(
    parsedReceipt: ParsedReceiptData,
    receiptBitmap: Bitmap?,
    isProcessingOcr: Boolean,
    isBangla: Boolean,
    currencySymbol: String,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    defaultAccountId: String,
    onRotateReceipt: () -> Unit,
    onRescanReceipt: () -> Unit,
    onApplyToForm: (ConfirmedReceiptDraft) -> Unit,
    onConfirmAndSave: (ConfirmedReceiptDraft) -> Unit,
    onDismiss: () -> Unit,
    onRetakeReceipt: (() -> Unit)? = null,
    onCopyExtractedText: (() -> Unit)? = null,
    enableSubcategories: Boolean = true
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryIndigo = MaterialTheme.colorScheme.primary
    val sheetBackground = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF4F6F9)
    val cardSurface = BentoCardDefaults.containerColor(isDark)
    val cardBorder = BentoCardDefaults.borderStroke(isDark)
    val amberAccent = Color(0xFFD97706)

    var amountText by remember(parsedReceipt) {
        mutableStateOf(
            parsedReceipt.totalAmount?.let { amt ->
                formatReceiptAmount(amt)
            } ?: ""
        )
    }
    var titleText by remember(parsedReceipt) {
        mutableStateOf(parsedReceipt.merchantName.orEmpty())
    }
    var selectedCategory by remember(parsedReceipt) {
        mutableStateOf(parsedReceipt.suggestedCategory.orEmpty())
    }
    var selectedSubcategory by remember(parsedReceipt, enableSubcategories) {
        mutableStateOf(if (enableSubcategories) parsedReceipt.suggestedSubcategory.orEmpty() else "")
    }
    var selectedAccountId by remember(parsedReceipt, defaultAccountId) {
        mutableStateOf(
            parsedReceipt.suggestedAccountId
                ?: defaultAccountId.ifBlank { accounts.firstOrNull()?.id.orEmpty() }
        )
    }
    var showRawText by remember { mutableStateOf(false) }
    var showCategoryPickerModal by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Preserve exact saved Settings -> Categories order passed in by caller
    val expenseCategories = remember(categories) {
        categories.filter { !it.isIncome && !it.isTransfer }
    }

    val safeImageBitmap = remember(receiptBitmap) {
        try {
            if (receiptBitmap != null && !receiptBitmap.isRecycled && receiptBitmap.width > 0 && receiptBitmap.height > 0) {
                receiptBitmap.asImageBitmap()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    val amountDouble = ReceiptParser.parseAmountText(amountText)
    val dateDisplay = remember(parsedReceipt.dateMillis) {
        parsedReceipt.dateMillis?.let { millis ->
            try {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
            } catch (_: Exception) {
                null
            }
        }
    }

    fun buildConfirmedDraft(): ConfirmedReceiptDraft {
        val resolvedCat = selectedCategory.ifBlank {
            expenseCategories.firstOrNull()?.name ?: "Food & Dining"
        }
        val resolvedSub = if (enableSubcategories) selectedSubcategory.ifBlank { "General" } else ""
        val resolvedTitle = titleText.trim().ifBlank { resolvedCat }
        val resolvedAcc = selectedAccountId.ifBlank { accounts.firstOrNull()?.id.orEmpty() }
        return ConfirmedReceiptDraft(
            amount = amountDouble,
            title = resolvedTitle,
            categoryName = resolvedCat,
            subcategoryName = resolvedSub,
            accountId = resolvedAcc,
            dateMillis = parsedReceipt.dateMillis,
            notes = if (parsedReceipt.rawText.isNotBlank()) {
                "Scanned Receipt:\n${parsedReceipt.rawText.take(220)}"
            } else {
                ""
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp)
                .padding(vertical = 12.dp)
                .testTag("receipt_review_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = sheetBackground,
            border = BentoCardDefaults.borderStroke(isDark),
            shadowElevation = if (isDark) 4.dp else 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = primaryIndigo.copy(alpha = if (isDark) 0.22f else 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = primaryIndigo,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isBangla) "রসিদ যাচাই করুন" else "Review Receipt",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("receipt_review_title")
                            )
                            Text(
                                text = if (isBangla) "তথ্য যাচাই করে সংরক্ষণ বা সম্পাদনা করুন"
                                else "Confirm details before saving expense",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = cardSurface,
                        border = cardBorder,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("receipt_review_close_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Scrollable Bento Stack
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // =================================================================
                    // 1. TOP RECEIPT PREVIEW BENTO CARD
                    // =================================================================
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_preview_bento"),
                        shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
                        colors = CardDefaults.cardColors(containerColor = cardSurface),
                        border = cardBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Crisp Receipt Thumbnail
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) Color(0xFF1F2536) else Color(0xFFF1F5F9),
                                    border = cardBorder,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    if (safeImageBitmap != null) {
                                        Image(
                                            bitmap = safeImageBitmap,
                                            contentDescription = if (isBangla) "রসিদের ছবি" else "Captured Receipt",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.clip(RoundedCornerShape(14.dp))
                                        )
                                    } else {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = primaryIndigo.copy(alpha = 0.7f),
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    // Status Badge
                                    val statusColor = when {
                                        isProcessingOcr -> primaryIndigo
                                        parsedReceipt.totalAmount != null && !parsedReceipt.isAmountAmbiguous -> IncomeGreen
                                        else -> amberAccent
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = statusColor.copy(alpha = if (isDark) 0.18f else 0.11f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isProcessingOcr) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(11.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = statusColor
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (parsedReceipt.totalAmount != null && !parsedReceipt.isAmountAmbiguous) {
                                                        Icons.Default.CheckCircle
                                                    } else {
                                                        Icons.Default.Info
                                                    },
                                                    contentDescription = null,
                                                    tint = statusColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            Text(
                                                text = when {
                                                    isProcessingOcr -> if (isBangla) "রসিদ স্ক্যান হচ্ছে..." else "Scanning receipt..."
                                                    parsedReceipt.matchedTotalLabel != null -> parsedReceipt.matchedTotalLabel
                                                    parsedReceipt.candidateAmounts.isNotEmpty() -> {
                                                        if (isBangla) "${parsedReceipt.candidateAmounts.size}টি পরিমাণ পাওয়া গেছে"
                                                        else "${parsedReceipt.candidateAmounts.size} amounts found"
                                                    }
                                                    else -> if (isBangla) "রসিদ স্ক্যান সম্পন্ন" else "Receipt scanned"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp
                                                ),
                                                color = statusColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = when {
                                            dateDisplay != null -> {
                                                if (isBangla) "তারিখ: $dateDisplay" else "Date: $dateDisplay"
                                            }
                                            parsedReceipt.hasText -> {
                                                if (isBangla) "টেক্সট শনাক্ত হয়েছে — নিচে যাচাই করুন"
                                                else "Text extracted — review details below"
                                            }
                                            else -> {
                                                if (isBangla) "রসিদ প্রস্তুত" else "Ready to edit"
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (safeImageBitmap != null) {
                                    Surface(
                                        onClick = { if (!isProcessingOcr) onRotateReceipt() },
                                        enabled = !isProcessingOcr,
                                        shape = CircleShape,
                                        color = primaryIndigo.copy(alpha = if (isDark) 0.16f else 0.08f),
                                        modifier = Modifier
                                            .size(40.dp)
                                            .testTag("receipt_rotate_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.RotateRight,
                                                contentDescription = if (isBangla) "ছবি ঘোরান" else "Rotate 90°",
                                                tint = if (isProcessingOcr) {
                                                    primaryIndigo.copy(alpha = 0.4f)
                                                } else {
                                                    primaryIndigo
                                                },
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Clean Retake / Re-scan Bento Action Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        if (!isProcessingOcr) {
                                            (onRetakeReceipt ?: onRescanReceipt).invoke()
                                        }
                                    },
                                    enabled = !isProcessingOcr,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF1F2536) else Color(0xFFF4F6F9),
                                    border = cardBorder,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .testTag("receipt_retake_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = primaryIndigo,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBangla) "পুনরায় তুলুন" else "Retake",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { if (!isProcessingOcr) onRescanReceipt() },
                                    enabled = !isProcessingOcr,
                                    shape = RoundedCornerShape(12.dp),
                                    color = primaryIndigo.copy(alpha = if (isDark) 0.16f else 0.08f),
                                    border = BorderStroke(1.dp, primaryIndigo.copy(alpha = 0.24f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .testTag("receipt_rescan_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (isProcessingOcr) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = primaryIndigo
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = primaryIndigo,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isBangla) "রি-স্ক্যান" else "Re-scan",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = primaryIndigo
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =================================================================
                    // 2. AMOUNT & MERCHANT BENTO CARD
                    // =================================================================
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receipt_amount_merchant_bento"),
                        shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
                        colors = CardDefaults.cardColors(containerColor = cardSurface),
                        border = cardBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Prominent Total Amount Input
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = {
                                    amountText = it
                                    validationError = null
                                },
                                label = {
                                    Text(
                                        text = if (isBangla) "মোট পরিমাণ ($currencySymbol)" else "Total Amount ($currencySymbol)",
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                placeholder = {
                                    Text(if (isBangla) "যেমন: 450" else "e.g., 450")
                                },
                                prefix = {
                                    Text(
                                        text = "$currencySymbol ",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = primaryIndigo
                                        )
                                    )
                                },
                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryIndigo,
                                    unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFDCE3EE),
                                    focusedLabelColor = primaryIndigo
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_review_amount_input"),
                                shape = RoundedCornerShape(14.dp)
                            )

                            // Tappable Candidate Amount Chips right below Total Amount
                            if (parsedReceipt.candidateAmounts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isBangla) "রসিদে পাওয়া পরিমাণ (ট্যাপ করে বসান)"
                                        else "Detected amounts — tap to fill",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("receipt_candidate_amounts_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        parsedReceipt.candidateAmounts.forEachIndexed { index, candidate ->
                                            val formattedCandidate = formatReceiptAmount(candidate.amount)
                                            val isSelected = amountDouble > 0.0 &&
                                                kotlin.math.abs(amountDouble - candidate.amount) < 0.005
                                            val chipLabel = if (candidate.label.equals("Amount", ignoreCase = true)) {
                                                "$currencySymbol$formattedCandidate"
                                            } else {
                                                "${candidate.label} · $currencySymbol$formattedCandidate"
                                            }
                                            Surface(
                                                onClick = {
                                                    amountText = formattedCandidate
                                                    validationError = null
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isSelected) {
                                                    primaryIndigo
                                                } else if (isDark) {
                                                    primaryIndigo.copy(alpha = 0.14f)
                                                } else {
                                                    primaryIndigo.copy(alpha = 0.07f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) primaryIndigo else primaryIndigo.copy(alpha = 0.25f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .testTag("receipt_candidate_chip_$index")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = chipLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (isSelected || candidate.isPrimaryTotal) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.SemiBold
                                                            },
                                                            fontSize = 12.5.sp
                                                        ),
                                                        color = if (isSelected) Color.White else primaryIndigo,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Calm Helper Notice when total wasn't uniquely labeled
                            if (parsedReceipt.totalAmount == null || parsedReceipt.isAmountAmbiguous) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("receipt_ambiguity_banner"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = amberAccent.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.24f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = amberAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (parsedReceipt.totalAmount == null) {
                                                if (parsedReceipt.candidateAmounts.isNotEmpty()) {
                                                    if (isBangla) {
                                                        "উপরের সম্ভাব্য পরিমাণ থেকে ট্যাপ করুন বা সঠিক মোট লিখুন।"
                                                    } else {
                                                        "Tap a detected amount above or type the final total."
                                                    }
                                                } else {
                                                    if (isBangla) {
                                                        "মোট পরিমাণ স্পষ্ট পাওয়া যায়নি। নিজে পরিমাণ লিখুন বা রি-স্ক্যান করুন।"
                                                    } else {
                                                        "No clear total found. Type the amount above or try Re-scan."
                                                    }
                                                }
                                            } else {
                                                if (isBangla) {
                                                    "একাধিক পরিমাণ পাওয়া গেছে — সঠিক মোটটি নিশ্চিত করুন।"
                                                } else {
                                                    "Multiple amounts detected — confirm the right total above."
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            ),
                                            color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                                        )
                                    }
                                }
                            }

                            // Clean Merchant / Transaction Name Field
                            OutlinedTextField(
                                value = titleText,
                                onValueChange = {
                                    titleText = it
                                    validationError = null
                                },
                                label = {
                                    Text(if (isBangla) "দোকান / লেনদেনের নাম" else "Merchant / Transaction Name")
                                },
                                placeholder = {
                                    Text(if (isBangla) "যেমন: Shwapno" else "e.g., Shwapno, Kacchi Bhai")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryIndigo,
                                    unfocusedBorderColor = if (isDark) Color(0xFF334155) else Color(0xFFDCE3EE),
                                    focusedLabelColor = primaryIndigo
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipt_review_title_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    // =================================================================
                    // 3. CATEGORY & WALLET BENTO CARD (EXACT SETTINGS CATEGORY ORDER)
                    // =================================================================
                    if (expenseCategories.isNotEmpty() || accounts.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipt_category_wallet_bento"),
                            shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = cardSurface),
                            border = cardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (expenseCategories.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isBangla) "ক্যাটাগরি" else "Category",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            onClick = { showCategoryPickerModal = true },
                                            shape = RoundedCornerShape(999.dp),
                                            color = primaryIndigo.copy(alpha = if (isDark) 0.18f else 0.08f),
                                            modifier = Modifier.testTag("receipt_select_category_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val displaySelectedCat = remember(selectedCategory, expenseCategories, isBangla) {
                                                    val matched = expenseCategories.firstOrNull {
                                                        it.name.equals(selectedCategory, ignoreCase = true)
                                                    }
                                                    when {
                                                        matched != null && isBangla && matched.nameBn.isNotBlank() -> matched.nameBn
                                                        matched != null -> matched.name
                                                        selectedCategory.isNotBlank() -> selectedCategory
                                                        else -> if (isBangla) "নির্বাচন করুন" else "Select category"
                                                    }
                                                }
                                                Text(
                                                    text = displaySelectedCat,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 11.5.sp
                                                    ),
                                                    color = primaryIndigo,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = primaryIndigo,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("receipt_categories_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        expenseCategories.forEach { cat ->
                                            val isSelected = selectedCategory.equals(cat.name, ignoreCase = true)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedCategory = cat.name
                                                    selectedSubcategory = if (enableSubcategories) "General" else ""
                                                },
                                                label = {
                                                    Text(
                                                        text = if (isBangla && cat.nameBn.isNotBlank()) cat.nameBn else cat.name,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 12.5.sp
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = primaryIndigo.copy(alpha = if (isDark) 0.25f else 0.12f),
                                                    selectedLabelColor = primaryIndigo
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = if (isDark) Color(0xFF334155) else Color(0xFFDCE3EE),
                                                    selectedBorderColor = primaryIndigo
                                                ),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                        }
                                    }
                                }

                                if (expenseCategories.isNotEmpty() && accounts.isNotEmpty()) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = if (isDark) Color(0x18FFFFFF) else Color(0x0F0F172A)
                                    )
                                }

                                if (accounts.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isBangla) "ওয়ালেট" else "Wallet",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val accName = accounts.firstOrNull { it.id == selectedAccountId }?.name.orEmpty()
                                        if (accName.isNotBlank()) {
                                            Text(
                                                text = accName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp
                                                ),
                                                color = primaryIndigo
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("receipt_wallets_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        accounts.forEach { acc ->
                                            val isSelected = selectedAccountId == acc.id
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedAccountId = acc.id },
                                                label = {
                                                    Text(
                                                        text = acc.name,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 12.5.sp
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = primaryIndigo.copy(alpha = if (isDark) 0.25f else 0.12f),
                                                    selectedLabelColor = primaryIndigo
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = if (isDark) Color(0xFF334155) else Color(0xFFDCE3EE),
                                                    selectedBorderColor = primaryIndigo
                                                ),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // =================================================================
                    // 4. EXPANDABLE "SHOW EXTRACTED TEXT" BENTO CARD
                    // =================================================================
                    if (parsedReceipt.rawText.isNotBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
                            colors = CardDefaults.cardColors(containerColor = cardSurface),
                            border = cardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { showRawText = !showRawText }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("receipt_raw_text_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (showRawText) {
                                            if (isBangla) "শনাক্তকৃত টেক্সট লুকান" else "Hide Extracted Text"
                                        } else {
                                            if (isBangla) "শনাক্তকৃত টেক্সট দেখুন" else "Show Extracted Text"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        ),
                                        color = primaryIndigo
                                    )
                                    Icon(
                                        imageVector = if (showRawText) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = primaryIndigo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                AnimatedVisibility(visible = showRawText) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isDark) Color(0xFF1A2030) else Color(0xFFF8FAFC),
                                            border = cardBorder
                                        ) {
                                            Text(
                                                text = parsedReceipt.rawText.take(900),
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 16.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Surface(
                                                onClick = {
                                                    try {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cm?.setPrimaryClip(
                                                            ClipData.newPlainText("Receipt OCR", parsedReceipt.rawText)
                                                        )
                                                        onCopyExtractedText?.invoke()
                                                    } catch (_: Exception) {
                                                    }
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = primaryIndigo.copy(alpha = if (isDark) 0.18f else 0.09f),
                                                modifier = Modifier.testTag("receipt_copy_raw_text_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = null,
                                                        tint = primaryIndigo,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (isBangla) "টেক্সট কপি করুন" else "Copy Text",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = primaryIndigo
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ExpenseRed,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                // =================================================================
                // 5. PINNED BOTTOM ACTION BAR
                // =================================================================
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (isDark) Color(0x1EFFFFFF) else Color(0x140F172A)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onApplyToForm(buildConfirmedDraft()) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("receipt_apply_to_form_button"),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.2.dp, primaryIndigo.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = primaryIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "ফর্মে বসান" else "Edit in Form",
                            fontWeight = FontWeight.SemiBold,
                            color = primaryIndigo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            if (amountDouble <= 0.0) {
                                validationError = if (isBangla) {
                                    "অনুগ্রহ করে সঠিক মোট টাকার পরিমাণ দিন।"
                                } else {
                                    "Please enter or select a valid total amount greater than 0."
                                }
                                return@Button
                            }
                            onConfirmAndSave(buildConfirmedDraft())
                        },
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("receipt_confirm_save_button"),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryIndigo,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "নিশ্চিত ও সেভ" else "Confirm & Save",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Full Category Selector Dialog preserving exact Settings -> Categories order
    if (showCategoryPickerModal && expenseCategories.isNotEmpty()) {
        Dialog(onDismissRequest = { showCategoryPickerModal = false }) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .testTag("receipt_category_picker_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = cardSurface,
                border = cardBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBangla) "ক্যাটাগরি নির্বাচন করুন" else "Select Category",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = { showCategoryPickerModal = false },
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF1F2536) else Color(0xFFF4F6F9),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(expenseCategories, key = { it.id }) { cat ->
                            val isSelected = selectedCategory.equals(cat.name, ignoreCase = true)
                            Surface(
                                onClick = {
                                    selectedCategory = cat.name
                                    selectedSubcategory = "General"
                                    showCategoryPickerModal = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    primaryIndigo.copy(alpha = if (isDark) 0.22f else 0.10f)
                                } else if (isDark) {
                                    Color(0xFF1E2434)
                                } else {
                                    Color(0xFFF8FAFC)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) primaryIndigo else if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isBangla && cat.nameBn.isNotBlank()) cat.nameBn else cat.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) primaryIndigo else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = primaryIndigo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatReceiptAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}
