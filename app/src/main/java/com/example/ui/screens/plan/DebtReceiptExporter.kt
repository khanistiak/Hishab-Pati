package com.example.ui.screens.plan

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.DisableSheetForceDark
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DebtReceiptLine(
    val label: String,
    val value: String,
    val isSensitiveAccount: Boolean = false,
    val isSensitiveNote: Boolean = false,
    val valueColorHex: String? = null
)

data class DebtReceiptDateItem(
    val label: String,
    val value: String
)

data class DebtReceiptData(
    val filePrefix: String,
    val badgeLabel: String,
    val title: String,
    val counterparty: String,
    val amountDisplay: String,
    val amountCaption: String,
    val isPositiveAccent: Boolean, // true = IncomeGreen / Lent, false = ExpenseRed / Borrowed
    val isNeutralAccent: Boolean = false,
    val statusLabel: String,
    val lines: List<DebtReceiptLine>,
    val progressRatio: Float? = null, // optional 0f..1f settlement progress bar
    val progressLabel: String? = null,
    val subtitle: String? = null, // optional clearer subtitle shown beneath the hero counterparty name
    val eyebrowLabel: String? = null, // optional subtle label shown above the hero counterparty name
    val dateItems: List<DebtReceiptDateItem> = emptyList() // optional compact date summary boxes
) {
    val hasAccountInfo: Boolean get() = lines.any { it.isSensitiveAccount && it.value.isNotBlank() }
    val hasNoteInfo: Boolean get() = lines.any { it.isSensitiveNote && it.value.isNotBlank() }
}

object DebtReceiptExporter {

    private const val WIDTH_PX = 1040
    private const val CARD_CORNER_RADIUS = 52f
    private const val CARD_PADDING = 60f

    private fun containsBengali(text: String): Boolean {
        return text.any { it in '\u0980'..'\u09FF' }
    }

    private fun loadTypeface(
        context: Context,
        useBengali: Boolean,
        bold: Boolean = false,
        medium: Boolean = false
    ): Typeface {
        val fontRes = if (useBengali) {
            when {
                bold -> R.font.noto_sans_bengali_bold
                medium -> R.font.noto_sans_bengali_semibold
                else -> R.font.noto_sans_bengali_regular
            }
        } else {
            when {
                bold -> R.font.outfit_bold
                medium -> R.font.outfit_semibold
                else -> R.font.outfit_regular
            }
        }
        return runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
            ?: if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    fun renderReceiptBitmap(
        context: Context,
        data: DebtReceiptData,
        language: AppLanguage,
        maskAccount: Boolean,
        maskNote: Boolean
    ): Bitmap {
        val isBn = language == AppLanguage.BANGLA

        // Load both bundled fonts strictly: primary typeface ALWAYS follows the active app language.
        val tfEnRegular = loadTypeface(context, useBengali = false, bold = false, medium = false)
        val tfEnMedium = loadTypeface(context, useBengali = false, bold = false, medium = true)
        val tfEnBold = loadTypeface(context, useBengali = false, bold = true, medium = false)
        val tfBnRegular = loadTypeface(context, useBengali = true, bold = false, medium = false)
        val tfBnMedium = loadTypeface(context, useBengali = true, bold = false, medium = true)
        val tfBnBold = loadTypeface(context, useBengali = true, bold = true, medium = false)

        val tfRegular = if (isBn) tfBnRegular else tfEnRegular
        val tfMedium = if (isBn) tfBnMedium else tfEnMedium
        val tfBold = if (isBn) tfBnBold else tfEnBold

        fun tfForText(text: String, bold: Boolean = false, medium: Boolean = false): Typeface {
            val useBnForSpan = isBn || containsBengali(text)
            return when {
                useBnForSpan && bold -> tfBnBold
                useBnForSpan && medium -> tfBnMedium
                useBnForSpan -> tfBnRegular
                bold -> tfEnBold
                medium -> tfEnMedium
                else -> tfEnRegular
            }
        }

        val visibleLines = data.lines.filter { line ->
            when {
                maskAccount && line.isSensitiveAccount -> false
                maskNote && line.isSensitiveNote -> false
                else -> line.value.isNotBlank()
            }
        }.let { list ->
            val extras = mutableListOf<DebtReceiptLine>()
            if (maskAccount && data.hasAccountInfo) {
                extras.add(
                    DebtReceiptLine(
                        label = if (isBn) "ওয়ালেট" else "Wallet",
                        value = if (isBn) "গোপন রাখা হয়েছে" else "Hidden"
                    )
                )
            }
            if (maskNote && data.hasNoteInfo) {
                extras.add(
                    DebtReceiptLine(
                        label = if (isBn) "নোট" else "Note",
                        value = if (isBn) "গোপন রাখা হয়েছে" else "Hidden"
                    )
                )
            }
            list + extras
        }

        val visibleDateItems = data.dateItems.filter { it.value.isNotBlank() }.take(2)
        val innerWidth = (WIDTH_PX - CARD_PADDING * 2).toInt()

        val heroNameText = data.counterparty.trim().ifBlank { data.title }
        val eyebrowText = data.eyebrowLabel?.takeIf { it.isNotBlank() } ?: data.title
        val subtitleText = data.subtitle?.takeIf { it.isNotBlank() }

        // Measure dynamic hero header height so long names never clip
        val heroNameSize = when {
            heroNameText.length > 26 -> 44f
            heroNameText.length > 18 -> 50f
            else -> 56f
        }
        val heroNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfForText(heroNameText, bold = true)
            textSize = heroNameSize
            color = AndroidColor.WHITE
        }
        val heroNameLayout = StaticLayout.Builder.obtain(
            heroNameText, 0, heroNameText.length, heroNamePaint, innerWidth
        ).setMaxLines(2).setIncludePad(false).build()

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (subtitleText != null) tfForText(subtitleText, medium = false) else tfRegular
            textSize = 27f
            color = AndroidColor.parseColor("#DBEAFE")
        }
        val subtitleLayout = subtitleText?.let { sub ->
            StaticLayout.Builder.obtain(
                sub, 0, sub.length, subtitlePaint, innerWidth
            ).setMaxLines(2).setIncludePad(false).build()
        }

        val headerTopContentY = 128f
        val heroNameTopY = headerTopContentY + 38f
        val subtitleTopY = heroNameTopY + heroNameLayout.height + 10f
        val headerHeight = if (subtitleLayout != null) {
            subtitleTopY + subtitleLayout.height + 46f
        } else {
            heroNameTopY + heroNameLayout.height + 48f
        }

        // Measure rows
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfMedium
            textSize = 29f
            color = AndroidColor.parseColor("#64748B")
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfBold
            textSize = 29f
            color = AndroidColor.parseColor("#0F172A")
        }
        val measuredRowHeights = visibleLines.map { line ->
            val maxValueWidth = (innerWidth * 0.56f).toInt().coerceAtLeast(220)
            val rowValPaint = TextPaint(valuePaint).apply {
                typeface = tfForText(line.value, bold = true)
            }
            val valueLayout = StaticLayout.Builder.obtain(
                line.value, 0, line.value.length, rowValPaint, maxValueWidth
            ).setAlignment(Layout.Alignment.ALIGN_OPPOSITE).setIncludePad(true).build()
            val labelLayout = StaticLayout.Builder.obtain(
                line.label, 0, line.label.length, labelPaint, (innerWidth * 0.42f).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).build()
            maxOf(valueLayout.height, labelLayout.height).toFloat() + 40f
        }

        val heroBlockHeight = 200f
        val progressBlockHeight = if (data.progressRatio != null) 98f else 0f
        val dateBoxesHeight = if (visibleDateItems.isNotEmpty()) 136f else 0f
        val rowsTotalHeight = measuredRowHeights.sum() + 30f
        val footerHeight = 114f
        val totalHeight = (headerHeight + heroBlockHeight + progressBlockHeight + dateBoxesHeight + rowsTotalHeight + footerHeight)
            .toInt()
            .coerceAtLeast(760)

        // True transparent ARGB_8888 bitmap — ZERO outer background, ZERO outer shadow halo.
        val bitmap = Bitmap.createBitmap(WIDTH_PX, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val cardRect = RectF(0f, 0f, WIDTH_PX.toFloat(), totalHeight.toFloat())
        val outerClipPath = Path().apply {
            addRoundRect(
                cardRect,
                CARD_CORNER_RADIUS,
                CARD_CORNER_RADIUS,
                Path.Direction.CW
            )
        }

        // Clip EVERYTHING strictly inside the rounded card edges before painting any surface.
        canvas.save()
        canvas.clipPath(outerClipPath)

        // Pure crisp white card fill
        canvas.drawRect(cardRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE })

        // Royal Indigo -> Deep Teal-Blue header banner
        val headerRect = RectF(0f, 0f, WIDTH_PX.toFloat(), headerHeight)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH_PX.toFloat(), headerHeight,
                AndroidColor.parseColor("#1E3A8A"),
                AndroidColor.parseColor("#0D9488"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(headerRect, headerPaint)

        // Subtle soft architectural highlight arcs inside header for refined depth
        canvas.save()
        canvas.clipRect(headerRect)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#16FFFFFF")
        }
        canvas.drawCircle(WIDTH_PX * 0.94f, headerHeight * 0.12f, 220f, glowPaint)
        canvas.drawCircle(WIDTH_PX * 0.12f, headerHeight * 1.15f, 180f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0FFFFFFF")
        })
        canvas.restore()

        val leftX = CARD_PADDING
        val rightX = WIDTH_PX - CARD_PADDING

        // Top Row: Brand Wordmark + Translucent Pill Badge
        val brandText = if (isBn) "হিসাব পাতি" else "Hishab Pati"
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfBold
            textSize = 32f
            color = AndroidColor.WHITE
        }
        canvas.drawText(brandText, leftX, 82f, brandPaint)

        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfMedium
            textSize = 22f
            color = AndroidColor.WHITE
            if (!isBn) letterSpacing = 0.04f
        }
        val badgeW = badgeTextPaint.measureText(data.badgeLabel) + 40f
        val badgeRect = RectF(rightX - badgeW, 47f, rightX, 93f)
        canvas.drawRoundRect(
            badgeRect,
            23f,
            23f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#2BFFFFFF") }
        )
        canvas.drawRoundRect(
            badgeRect,
            23f,
            23f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = AndroidColor.parseColor("#44FFFFFF")
            }
        )
        canvas.drawText(
            data.badgeLabel,
            badgeRect.left + 20f,
            badgeRect.centerY() + 8f,
            badgeTextPaint
        )

        // Subtle demoted eyebrow label (e.g. Counterparty Split Summary)
        val eyebrowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfMedium
            textSize = 24f
            color = AndroidColor.parseColor("#BFDBFE")
        }
        canvas.drawText(eyebrowText, leftX, headerTopContentY + 22f, eyebrowPaint)

        // Prominent large hero Counterparty Name
        canvas.save()
        canvas.translate(leftX, heroNameTopY)
        heroNameLayout.draw(canvas)
        canvas.restore()

        // Clear human-friendly subtitle beneath hero name (e.g., Shared balance with <Name>)
        if (subtitleLayout != null) {
            canvas.save()
            canvas.translate(leftX, subtitleTopY)
            subtitleLayout.draw(canvas)
            canvas.restore()
        }

        // Semantic Accent Colors (Expense Red / Income Green / Royal Indigo Neutral)
        val accentInt = when {
            data.isNeutralAccent -> AndroidColor.parseColor("#1E3A8A")
            data.isPositiveAccent -> AndroidColor.parseColor("#059669")
            else -> AndroidColor.parseColor("#DC2626")
        }
        val accentBgInt = when {
            data.isNeutralAccent -> AndroidColor.parseColor("#E0E7FF")
            data.isPositiveAccent -> AndroidColor.parseColor("#D1FAE5")
            else -> AndroidColor.parseColor("#FEE2E2")
        }

        // Hero Amount Block
        var cursorY = headerHeight + 52f
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfMedium
            textSize = 26f
            color = AndroidColor.parseColor("#64748B")
        }
        canvas.drawText(data.amountCaption, leftX, cursorY, captionPaint)

        val statusTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfForText(data.statusLabel, bold = true)
            textSize = 23f
            color = accentInt
        }
        val statusW = statusTextPaint.measureText(data.statusLabel) + 36f
        val statusRect = RectF(rightX - statusW, cursorY - 30f, rightX, cursorY + 14f)
        canvas.drawRoundRect(
            statusRect,
            22f,
            22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentBgInt }
        )
        canvas.drawText(
            data.statusLabel,
            statusRect.left + 18f,
            statusRect.centerY() + 8f,
            statusTextPaint
        )

        cursorY += 86f
        val amountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfForText(data.amountDisplay, bold = true)
            textSize = 74f
            color = accentInt
            fontFeatureSettings = "tnum"
        }
        canvas.drawText(data.amountDisplay, leftX, cursorY, amountPaint)
        cursorY += 48f

        // Optional Progress Bar (used by individual debt summary receipts)
        if (data.progressRatio != null) {
            val pct = data.progressRatio.coerceIn(0f, 1f)
            val trackRect = RectF(leftX, cursorY, rightX, cursorY + 18f)
            canvas.drawRoundRect(
                trackRect, 9f, 9f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#E2E8F0") }
            )
            if (pct > 0f) {
                val fillRight = leftX + (rightX - leftX) * pct
                val fillRect = RectF(leftX, cursorY, fillRight.coerceAtLeast(leftX + 18f), cursorY + 18f)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                        AndroidColor.parseColor("#1E3A8A"),
                        AndroidColor.parseColor("#0D9488"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(fillRect, 9f, 9f, fillPaint)
            }
            cursorY += 50f
            if (!data.progressLabel.isNullOrBlank()) {
                val progTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = tfForText(data.progressLabel, medium = true)
                    textSize = 24f
                    color = AndroidColor.parseColor("#475569")
                }
                canvas.drawText(data.progressLabel, leftX, cursorY, progTextPaint)
            }
            cursorY += 34f
        }

        // Compact Borrowed / Lent Date & Due / Return Date Boxes
        if (visibleDateItems.isNotEmpty()) {
            val boxGap = 20f
            val boxCount = visibleDateItems.size
            val boxWidth = (innerWidth - boxGap * (boxCount - 1)) / boxCount
            val boxHeight = 104f
            val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#F8FAFC")
            }
            val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = AndroidColor.parseColor("#E2E8F0")
            }
            val dateLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tfMedium
                textSize = 22f
                color = AndroidColor.parseColor("#64748B")
            }
            val dateValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tfBold
                textSize = 28f
                color = AndroidColor.parseColor("#0F172A")
                fontFeatureSettings = "tnum"
            }

            visibleDateItems.forEachIndexed { idx, item ->
                val bxLeft = leftX + idx * (boxWidth + boxGap)
                val bxRect = RectF(bxLeft, cursorY, bxLeft + boxWidth, cursorY + boxHeight)
                canvas.drawRoundRect(bxRect, 22f, 22f, boxBgPaint)
                canvas.drawRoundRect(bxRect, 22f, 22f, boxBorderPaint)

                canvas.drawText(item.label, bxRect.left + 24f, bxRect.top + 38f, dateLabelPaint)
                dateValuePaint.typeface = tfForText(item.value, bold = true)
                val dateValMaxWidth = (boxWidth - 48f).toInt().coerceAtLeast(120)
                val valLayout = StaticLayout.Builder.obtain(
                    item.value, 0, item.value.length, dateValuePaint, dateValMaxWidth
                ).setMaxLines(1).setIncludePad(false).build()
                canvas.save()
                canvas.translate(bxRect.left + 24f, bxRect.top + 52f)
                valLayout.draw(canvas)
                canvas.restore()
            }
            cursorY += boxHeight + 28f
        }

        // Divider before key-value rows
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E2E8F0")
            strokeWidth = 1.8f
        }
        canvas.drawLine(leftX, cursorY, rightX, cursorY, dividerPaint)
        cursorY += 18f

        // Detail Breakdown Rows
        visibleLines.forEachIndexed { idx, line ->
            val maxValueWidth = (innerWidth * 0.56f).toInt().coerceAtLeast(220)
            val rowValuePaint = TextPaint(valuePaint).apply {
                typeface = tfForText(line.value, bold = true)
                if (!line.valueColorHex.isNullOrBlank()) {
                    runCatching { color = AndroidColor.parseColor(line.valueColorHex) }
                }
            }
            val labelLayout = StaticLayout.Builder.obtain(
                line.label, 0, line.label.length, labelPaint, (innerWidth * 0.42f).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).build()
            val valueLayout = StaticLayout.Builder.obtain(
                line.value, 0, line.value.length, rowValuePaint, maxValueWidth
            ).setAlignment(Layout.Alignment.ALIGN_OPPOSITE).setIncludePad(true).build()

            canvas.save()
            canvas.translate(leftX, cursorY + 10f)
            labelLayout.draw(canvas)
            canvas.restore()

            canvas.save()
            canvas.translate(rightX - maxValueWidth, cursorY + 10f)
            valueLayout.draw(canvas)
            canvas.restore()

            cursorY += measuredRowHeights[idx]
            if (idx < visibleLines.lastIndex) {
                val subtleDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.parseColor("#F1F5F9")
                    strokeWidth = 1.4f
                }
                canvas.drawLine(leftX, cursorY - 8f, rightX, cursorY - 8f, subtleDivider)
            }
        }

        // Strict single-language Footer
        val footerTop = cardRect.bottom - footerHeight
        canvas.drawLine(leftX, footerTop, rightX, footerTop, dividerPaint)
        val rawGeneratedDate = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US).format(Date())
        val footerTime = DateFormatter.localizeText(rawGeneratedDate, language)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tfRegular
            textSize = 23f
            color = AndroidColor.parseColor("#94A3B8")
        }
        canvas.drawText(
            if (isBn) "হিসাব পাতি রসিদ • $footerTime" else "Generated by Hishab Pati • $footerTime",
            leftX,
            footerTop + 62f,
            footerPaint
        )

        // Subtle inner hairline border stroked INSIDE the clip so zero bleed leaks onto transparent corners
        val innerBorderRect = RectF(1.25f, 1.25f, WIDTH_PX - 1.25f, totalHeight - 1.25f)
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = AndroidColor.parseColor("#181E3A8A")
        }
        canvas.drawRoundRect(
            innerBorderRect,
            CARD_CORNER_RADIUS - 1.25f,
            CARD_CORNER_RADIUS - 1.25f,
            innerBorderPaint
        )

        canvas.restore()
        return bitmap
    }

    suspend fun exportAndSharePng(
        context: Context,
        data: DebtReceiptData,
        language: AppLanguage,
        maskAccount: Boolean,
        maskNote: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderReceiptBitmap(
                context = context,
                data = data,
                language = language,
                maskAccount = maskAccount,
                maskNote = maskNote
            )
            val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safePrefix = data.filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
            val outFile = File(receiptsDir, "${safePrefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, data.title)
                putExtra(Intent.EXTRA_TEXT, "${data.title} — ${data.counterparty} (${data.amountDisplay})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                if (language == AppLanguage.BANGLA) "রসিদ শেয়ার করুন" else "Share Receipt"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtReceiptShareSheet(
    receiptData: DebtReceiptData,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var maskAccount by remember { mutableStateOf(false) }
    var maskNote by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }

    val sheetBg = if (isDark) Color(0xFF141824) else Color(0xFFF8FAFC)
    val bentoCardBg = if (isDark) Color(0xFF1E2433).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f)
    val bentoBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x186366F1)
    val accentColor = when {
        receiptData.isNeutralAccent -> MaterialTheme.colorScheme.primary
        receiptData.isPositiveAccent -> IncomeGreen
        else -> ExpenseRed
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 22.dp)
                .testTag("debt_receipt_share_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "PNG রসিদ শেয়ার করুন" else "Share PNG Receipt",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = receiptData.subtitle?.takeIf { it.isNotBlank() } ?: receiptData.title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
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
                    testTag = "debt_receipt_sheet_close"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Preview Summary Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bentoCardBg,
                border = BorderStroke(1.dp, bentoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = receiptData.counterparty,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = receiptData.statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = receiptData.amountDisplay,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            // Optional privacy masking switches
            if (receiptData.hasAccountInfo || receiptData.hasNoteInfo) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bentoCardBg,
                    border = BorderStroke(1.dp, bentoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        if (receiptData.hasAccountInfo) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "ওয়ালেট / অ্যাকাউন্ট লুকান" else "Hide wallet / account",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Switch(
                                    checked = maskAccount,
                                    onCheckedChange = { maskAccount = it },
                                    modifier = Modifier.testTag("receipt_mask_account_switch")
                                )
                            }
                        }
                        if (receiptData.hasAccountInfo && receiptData.hasNoteInfo) {
                            HorizontalDivider(
                                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0),
                                thickness = 0.75.dp
                            )
                        }
                        if (receiptData.hasNoteInfo) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "নোট / বিস্তারিত লুকান" else "Hide notes / details",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Switch(
                                    checked = maskNote,
                                    onCheckedChange = { maskNote = it },
                                    modifier = Modifier.testTag("receipt_mask_note_switch")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (isSharing) return@Button
                    isSharing = true
                    scope.launch {
                        val res = DebtReceiptExporter.exportAndSharePng(
                            context = context,
                            data = receiptData,
                            language = language,
                            maskAccount = maskAccount,
                            maskNote = maskNote
                        )
                        isSharing = false
                        if (res.isFailure) {
                            Toast.makeText(
                                context,
                                if (isBn) "রসিদ তৈরি করা যায়নি" else "Failed to export receipt",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            onDismiss()
                        }
                    }
                },
                enabled = !isSharing,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("debt_receipt_share_confirm_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSharing) {
                        if (isBn) "তৈরি হচ্ছে..." else "Preparing..."
                    } else {
                        if (isBn) "রসিদ শেয়ার করুন (PNG)" else "Share Receipt (PNG)"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
