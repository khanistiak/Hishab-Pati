package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import java.util.Stack
import kotlin.math.abs
import com.example.ui.util.AppHaptics
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.LocalHapticsEnabled
import com.example.data.model.AppLanguage
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature

/**
 * Calculator expression evaluator supporting +, -, ×, ÷, %, parentheses, and decimals.
 * Percentage logic conforms to financial calculator standards:
 * - A × B% = A * (B / 100)
 * - A ÷ B% = A / (B / 100)
 * - A + B% = A + (A * B / 100)
 * - A - B% = A - (A * B / 100)
 * - Standalone B% = B / 100
 */
object CalculatorEvaluator {

    fun evaluate(expression: String): Double {
        if (expression.isBlank()) return 0.0

        val normalized = CurrencyFormatter.convertToEnglishDigits(expression)
        val cleanExpr = normalized
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .trim()

        var expr = cleanExpr
        var changed = true
        while (changed && expr.isNotEmpty()) {
            changed = false
            if (expr.last() in "+-*/(") {
                expr = expr.dropLast(1).trim()
                changed = true
            } else if (expr.last() == '%') {
                val beforePercent = expr.dropLast(1).trimEnd()
                if (beforePercent.isEmpty() || beforePercent.last() in "+-*/(") {
                    expr = beforePercent
                    changed = true
                }
            }
        }
        if (expr.isEmpty()) return 0.0

        val openCount = expr.count { it == '(' }
        val closeCount = expr.count { it == ')' }
        if (openCount > closeCount) {
            expr += ")".repeat(openCount - closeCount)
        }

        return try {
            val tokens = tokenize(expr)
            if (tokens.isEmpty()) return 0.0
            val resolvedTokens = resolvePercentages(tokens)
            evalTokens(resolvedTokens)
        } catch (_: Exception) {
            0.0
        }
    }

    private fun tokenize(expr: String): List<String> {
        val list = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isWhitespace() -> {
                    i++
                }
                c in "+-*/()%" -> {
                    if (c == '-' && (list.isEmpty() || list.last() in "+-*/(")) {
                        var num = "-"
                        i++
                        while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                            num += expr[i]
                            i++
                        }
                        if (num != "-") {
                            list.add(num)
                        }
                    } else {
                        list.add(c.toString())
                        i++
                    }
                }
                c.isDigit() || c == '.' -> {
                    var num = ""
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        num += expr[i]
                        i++
                    }
                    list.add(num)
                }
                else -> i++
            }
        }
        return list
    }

    /**
     * Resolves postfix percentage operators (%) into concrete values based on preceding arithmetic context.
     * Conforms to financial calculator standards:
     * - A + B% = A + (A * B / 100)
     * - A - B% = A - (A * B / 100)
     * - A * B% = A * (B / 100)
     * - A / B% = A / (B / 100)
     * - Standalone B% = B / 100
     */
    private fun resolvePercentages(tokens: List<String>): List<String> {
        val resolved = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val isNumber = token.toDoubleOrNull() != null || token == ")"
            if (isNumber && i + 1 < tokens.size && tokens[i + 1] == "%") {
                val numVal = token.toDoubleOrNull() ?: 0.0
                if (resolved.size >= 2 && resolved.last() in listOf("+", "-")) {
                    // Scope check for parentheses: if inside an unclosed '(', evaluate base only within that scope
                    val openCount = resolved.count { it == "(" }
                    val closeCount = resolved.count { it == ")" }
                    val baseTokens = if (openCount > closeCount) {
                        val lastOpen = resolved.lastIndexOf("(")
                        resolved.subList(lastOpen + 1, resolved.size)
                    } else {
                        resolved
                    }
                    val baseNum = evalTokens(baseTokens.dropLast(1))
                    val percentAmount = baseNum * (numVal / 100.0)
                    resolved.add(percentAmount.toString())
                } else if (resolved.size >= 1 && resolved.last() in listOf("*", "/")) {
                    val percentAmount = numVal / 100.0
                    resolved.add(percentAmount.toString())
                } else {
                    resolved.add((numVal / 100.0).toString())
                }
                i += 2 // Skip number and '%'
            } else if (token == "%") {
                // Stray '%' with no prior number
                i++
            } else {
                resolved.add(token)
                i++
            }
        }
        return resolved
    }

    private fun evalTokens(toks: List<String>): Double {
        if (toks.isEmpty()) return 0.0

        val values = Stack<Double>()
        val ops = Stack<Char>()

        fun applyOp(): Boolean {
            if (values.size < 2 || ops.isEmpty()) return false
            val op = ops.pop()
            if (op !in "+-*/") return true
            val b = values.pop()
            val a = values.pop()
            when (op) {
                '+' -> values.push(a + b)
                '-' -> values.push(a - b)
                '*' -> values.push(a * b)
                '/' -> values.push(if (b != 0.0) a / b else 0.0)
            }
            return true
        }

        fun precedence(op: Char): Int = if (op == '*' || op == '/') 2 else 1

        for (token in toks) {
            val num = token.toDoubleOrNull()
            if (num != null) {
                values.push(num)
            } else if (token == "(") {
                ops.push('(')
            } else if (token == ")") {
                while (ops.isNotEmpty() && ops.peek() != '(') {
                    if (!applyOp()) {
                        ops.pop()
                    }
                }
                if (ops.isNotEmpty() && ops.peek() == '(') {
                    ops.pop()
                }
            } else if (token.length == 1 && token[0] in "+-*/") {
                val currentOp = token[0]
                while (ops.isNotEmpty() && ops.peek() != '(' && precedence(ops.peek()) >= precedence(currentOp)) {
                    if (!applyOp()) {
                        ops.pop()
                    }
                }
                ops.push(currentOp)
            }
        }

        while (ops.isNotEmpty()) {
            if (ops.peek() == '(') {
                ops.pop()
            } else {
                if (!applyOp()) {
                    ops.pop()
                }
            }
        }

        return if (values.isNotEmpty()) values.pop() else 0.0
    }
}

private class SyncExpressionHolder(var current: String) {
    val dispatchedQueue = ArrayDeque<String>()

    fun syncFromExternal(externalValue: String) {
        val matchIdx = dispatchedQueue.indexOfFirst { it == externalValue }
        if (matchIdx >= 0) {
            repeat(matchIdx + 1) { dispatchedQueue.removeFirst() }
        } else if (externalValue != current) {
            dispatchedQueue.clear()
            current = externalValue
        }
    }

    fun update(next: String, onEmit: (String) -> Unit) {
        current = next
        dispatchedQueue.addLast(next)
        if (dispatchedQueue.size > 32) {
            dispatchedQueue.removeFirst()
        }
        onEmit(next)
    }
}

internal fun formatEvaluatedNumber(value: Double): String {
    if (value <= 0.0) return ""
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
    }
}

internal fun formatCalculatorDisplayExpression(
    rawExpression: String,
    language: AppLanguage
): String {
    if (rawExpression.isBlank()) {
        return if (language == AppLanguage.BANGLA) CurrencyFormatter.convertToBanglaDigits("0") else "0"
    }
    val hasOperator = rawExpression.contains("+") || rawExpression.contains("-") ||
        rawExpression.contains("×") || rawExpression.contains("÷") ||
        rawExpression.contains("%") || rawExpression.contains("(") || rawExpression.contains(")")
    if (!hasOperator) {
        val trimmed = rawExpression.trim()
        val hasTrailingDot = trimmed.endsWith(".")
        val parts = trimmed.split(".")
        val intDigits = parts[0].toLongOrNull()
        val formatted = if (intDigits != null) {
            val groupedInt = CurrencyFormatter.format(intDigits.toDouble(), "", language = AppLanguage.ENGLISH)
            when {
                hasTrailingDot -> "$groupedInt."
                parts.size > 1 -> "$groupedInt.${parts[1]}"
                else -> groupedInt
            }
        } else {
            trimmed
        }
        return if (language == AppLanguage.BANGLA) CurrencyFormatter.convertToBanglaDigits(formatted) else formatted
    }
    return if (language == AppLanguage.BANGLA) CurrencyFormatter.convertToBanglaDigits(rawExpression) else rawExpression
}

/**
 * Modern tactile calculator keypad with raised opaque keys, live Amount Display Card,
 * synchronous zero-digit-drop expression state, full % percentage calculations,
 * and theme-reactive operator and Done styling (preserving Royal Indigo's signature look).
 */
@Composable
fun CalculatorKeypad(
    expression: String,
    onExpressionChange: (String) -> Unit,
    onDone: (Double) -> Unit,
    onDismiss: () -> Unit,
    language: AppLanguage = AppLanguage.ENGLISH,
    currencySymbol: String = "৳",
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    applyNavigationBarsPadding: Boolean = true,
    compactMode: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    val currentOnExpressionChange by rememberUpdatedState(onExpressionChange)
    val currentOnDone by rememberUpdatedState(onDone)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val exprHolder = remember { SyncExpressionHolder(expression) }
    SideEffect {
        exprHolder.syncFromExternal(expression)
    }

    val emitExpression: (String) -> Unit = remember {
        { next -> exprHolder.update(next) { currentOnExpressionChange(it) } }
    }

    val d = { digit: String ->
        if (language == AppLanguage.BANGLA) CurrencyFormatter.convertToBanglaDigits(digit) else digit
    }

    val themeOption = LocalThemeColorOption.current
    val isRoyalIndigo = themeOption.isRoyalIndigoSignature()
    val themePrimary = MaterialTheme.colorScheme.primary
    val isBn = language == AppLanguage.BANGLA

    // Palette preserves Royal Indigo's signature appearance and adapts dynamically to all other themes
    val sheetBg = if (isRoyalIndigo) {
        if (isDark) Color(0xFF131A2A) else Color(0xFFEFF2F8)
    } else {
        if (isDark) {
            lerp(MaterialTheme.colorScheme.background, themePrimary, 0.08f)
        } else {
            lerp(MaterialTheme.colorScheme.surfaceVariant, themePrimary, 0.05f)
        }
    }
    val sheetBorderColor = if (isRoyalIndigo) {
        if (isDark) Color(0xFF28324E) else Color(0xFFDCE3F0)
    } else {
        if (isDark) {
            lerp(MaterialTheme.colorScheme.surfaceVariant, themePrimary, 0.24f)
        } else {
            lerp(MaterialTheme.colorScheme.outlineVariant, themePrimary, 0.22f)
        }
    }
    val liveDisplayBg = if (isRoyalIndigo) {
        if (isDark) Color(0xFF1B2336) else Color.White
    } else {
        if (isDark) lerp(MaterialTheme.colorScheme.surface, Color.White, 0.04f) else Color.White
    }

    val numberBtnBg = if (isRoyalIndigo) {
        if (isDark) Color(0xFF1E2638) else Color.White
    } else {
        if (isDark) lerp(MaterialTheme.colorScheme.surface, Color.White, 0.04f) else Color.White
    }
    val numberBtnBorder = BorderStroke(
        width = 0.9.dp,
        color = if (isRoyalIndigo) {
            if (isDark) Color(0xFF2D3852) else Color(0xFFE2E8F0)
        } else {
            if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        }
    )
    val numberTextColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    // Opaque blended operator surfaces prevent muddy shadow bleed in Light and Dark mode
    val operatorBtnBg = if (isRoyalIndigo) {
        if (isDark) Color(0xFF283050) else Color(0xFFE8EEFF)
    } else {
        if (isDark) {
            lerp(MaterialTheme.colorScheme.surfaceVariant, themePrimary, 0.28f)
        } else {
            lerp(Color.White, themePrimary, 0.14f)
        }
    }
    val operatorBtnBorder = BorderStroke(
        width = 1.dp,
        color = if (isRoyalIndigo) {
            if (isDark) Color(0xFF818CF8).copy(alpha = 0.28f) else Color(0xFF4F46E5).copy(alpha = 0.18f)
        } else {
            themePrimary.copy(alpha = if (isDark) 0.36f else 0.24f)
        }
    )
    val operatorTextColor = if (isRoyalIndigo) {
        if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
    } else {
        if (isDark) {
            lerp(themePrimary, Color.White, 0.40f)
        } else if (themePrimary.luminance() > 0.35f) {
            lerp(themePrimary, Color.Black, 0.22f)
        } else {
            themePrimary
        }
    }

    val funcBtnBg = if (isRoyalIndigo) {
        if (isDark) Color(0xFF22293C) else Color(0xFFF1F5F9)
    } else {
        if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            lerp(MaterialTheme.colorScheme.surfaceVariant, sheetBg, 0.45f)
        }
    }
    val funcBtnBorder = BorderStroke(
        width = 0.9.dp,
        color = if (isRoyalIndigo) {
            if (isDark) Color(0xFF334155).copy(alpha = 0.72f) else Color(0xFFCBD5E1).copy(alpha = 0.72f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        }
    )
    val funcTextColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF1E293B)
    val clearTextColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)

    val doneGradient = if (isRoyalIndigo) {
        Brush.horizontalGradient(
            listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))
        )
    } else {
        LocalPrimaryCtaGradient.current
    }
    val liveResultBadgeBg = if (isDark) {
        lerp(liveDisplayBg, themePrimary, 0.24f)
    } else {
        lerp(Color.White, themePrimary, 0.11f)
    }

    val configuration = LocalConfiguration.current
    val isCompactHeight = compactMode || configuration.screenHeightDp < 620
    val buttonElevation = if (isDark) 0.dp else 1.dp
    val buttonShape = RoundedCornerShape(if (isCompactHeight) 14.dp else 16.dp)
    val buttonHeight = when {
        compactMode && configuration.screenHeightDp >= 680 -> 48.dp
        isCompactHeight -> 48.dp
        else -> 52.dp
    }
    val buttonSpacing = if (isCompactHeight) 7.dp else 9.dp

    val liveValue = remember(expression) { CalculatorEvaluator.evaluate(expression) }
    val hasCalcOp = expression.contains("+") || expression.contains("-") ||
        expression.contains("×") || expression.contains("÷") ||
        expression.contains("%") || expression.contains("(") || expression.contains(")")
    val formattedLiveDisplay = remember(expression, language) {
        formatCalculatorDisplayExpression(expression, language)
    }

    val topRimBrush = remember(isDark, sheetBorderColor) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.24f else 0.90f),
                0.16f to sheetBorderColor.copy(alpha = if (isDark) 0.55f else 0.65f),
                0.55f to sheetBorderColor.copy(alpha = if (isDark) 0.20f else 0.24f),
                1.0f to Color.Transparent
            )
        )
    }
    val topInnerHighlightBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.06f else 0.40f),
                Color.Transparent
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .crystalOuterShadow(
                shape = shape,
                color = Color.Black.copy(alpha = if (isDark) 0.44f else 0.16f),
                blurSpread = 22.dp,
                offsetY = (-4).dp
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
            .testTag("calculator_keypad_sheet"),
        shape = shape,
        color = sheetBg,
        border = BorderStroke(
            width = 1.dp,
            brush = topRimBrush
        ),
        shadowElevation = if (isDark) 12.dp else 8.dp,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle top-edge inner specular sheen along the sheet lip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(topInnerHighlightBrush)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = if (compactMode) 12.dp else 14.dp
                    )
            ) {
                // Drag handle (36.dp × 4.dp) & Dismiss Chevron
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isRoyalIndigo) {
                                    if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1)
                                } else {
                                    if (isDark) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                }
                            )
                            .align(Alignment.Center)
                    )

                    Surface(
                        onClick = { currentOnDismiss() },
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.CenterEnd)
                            .testTag("calculator_dismiss_button"),
                        shape = CircleShape,
                        color = numberBtnBg,
                        border = numberBtnBorder,
                        shadowElevation = if (isDark) 0.dp else 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isBn) "কী-প্যাড লুকান" else "Collapse Keypad",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Dedicated Live Amount Display Card showing active math expression + evaluated result
                val motionEnabled = rememberMotionEnabled()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = liveDisplayBg,
                    border = BorderStroke(
                        width = 1.25.dp,
                        color = if (isDark) themePrimary.copy(alpha = 0.42f) else themePrimary.copy(alpha = 0.24f)
                    ),
                    shadowElevation = if (isDark) 0.dp else 1.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isCompactHeight) 8.dp else 10.dp)
                        .testTag("calculator_live_amount_display")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = if (motionEnabled) {
                                    tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                } else {
                                    snap()
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 9.dp else 11.dp)
                    ) {
                        AnimatedVisibility(
                            visible = hasCalcOp,
                            enter = if (motionEnabled) {
                                expandVertically(tween(160, easing = FastOutSlowInEasing)) + fadeIn(tween(150))
                            } else {
                                androidx.compose.animation.EnterTransition.None
                            },
                            exit = if (motionEnabled) {
                                shrinkVertically(tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
                            } else {
                                androidx.compose.animation.ExitTransition.None
                            }
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AnimatedAmountText(
                                        text = formattedLiveDisplay,
                                        motionEnabled = motionEnabled,
                                        durationMillis = 140,
                                        modifier = Modifier.weight(1f)
                                    ) { animatedExpr ->
                                        Text(
                                            text = animatedExpr,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(animatedExpr, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = operatorTextColor.copy(alpha = 0.92f),
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = liveResultBadgeBg
                                    ) {
                                        Text(
                                            text = "=",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = operatorTextColor,
                                                fontSize = 11.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = operatorTextColor,
                                    fontSize = 22.sp
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val mainDisplayText = if (hasCalcOp) {
                                val absFormatted = CurrencyFormatter.format(abs(liveValue), "", language = language).trim()
                                if (liveValue < 0.0) "-$absFormatted" else absFormatted
                            } else {
                                formattedLiveDisplay
                            }
                            AnimatedAmountText(
                                text = mainDisplayText,
                                motionEnabled = motionEnabled,
                                durationMillis = 150,
                                modifier = Modifier.weight(1f, fill = false)
                            ) { animatedMain ->
                                Text(
                                    text = animatedMain,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = bilingualFontFamily(animatedMain, OutfitFontFamily),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (animatedMain.length > 13) 20.sp else 26.sp,
                                        color = if (expression.isBlank()) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                        } else {
                                            numberTextColor
                                        },
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

            // Row 1: C, ( ), %, ÷
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
            ) {
                CalcButton(
                    text = "C",
                    textColor = clearTextColor,
                    backgroundColor = funcBtnBg,
                    border = funcBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_clear",
                    onClick = { emitExpression("") }
                )

                CalcButton(
                    text = "( )",
                    textColor = funcTextColor,
                    backgroundColor = funcBtnBg,
                    border = funcBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_paren",
                    onClick = {
                        val curr = exprHolder.current
                        val openCount = curr.count { it == '(' }
                        val closeCount = curr.count { it == ')' }
                        val lastChar = curr.trimEnd().lastOrNull()

                        val nextParen = if (openCount > closeCount && lastChar != null && (lastChar.isDigit() || lastChar == ')' || lastChar == '%')) {
                            ")"
                        } else {
                            if (lastChar != null && (lastChar.isDigit() || lastChar == ')' || lastChar == '%')) " × (" else "("
                        }
                        emitExpression(curr + nextParen)
                    }
                )

                // % Percentage Key
                CalcButton(
                    text = "%",
                    textColor = operatorTextColor,
                    backgroundColor = operatorBtnBg,
                    border = operatorBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_percent",
                    onClick = {
                        val trimmed = exprHolder.current.trimEnd()
                        if (trimmed.isNotEmpty() && (trimmed.last().isDigit() || trimmed.last() == ')')) {
                            emitExpression(trimmed + "%")
                        }
                    }
                )

                // ÷ (Divide)
                CalcButton(
                    text = "÷",
                    textColor = operatorTextColor,
                    backgroundColor = operatorBtnBg,
                    border = operatorBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_div",
                    onClick = { appendOperator(exprHolder.current, " ÷ ", emitExpression) }
                )
            }

            Spacer(modifier = Modifier.height(buttonSpacing))

            // Row 2: 7, 8, 9, ×
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
            ) {
                CalcButton(
                    text = d("7"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_7",
                    onClick = { appendDigit(exprHolder.current, "7", emitExpression) }
                )
                CalcButton(
                    text = d("8"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_8",
                    onClick = { appendDigit(exprHolder.current, "8", emitExpression) }
                )
                CalcButton(
                    text = d("9"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_9",
                    onClick = { appendDigit(exprHolder.current, "9", emitExpression) }
                )
                CalcButton(
                    text = "×",
                    textColor = operatorTextColor,
                    backgroundColor = operatorBtnBg,
                    border = operatorBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_mul",
                    onClick = { appendOperator(exprHolder.current, " × ", emitExpression) }
                )
            }

            Spacer(modifier = Modifier.height(buttonSpacing))

            // Row 3: 4, 5, 6, −
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
            ) {
                CalcButton(
                    text = d("4"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_4",
                    onClick = { appendDigit(exprHolder.current, "4", emitExpression) }
                )
                CalcButton(
                    text = d("5"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_5",
                    onClick = { appendDigit(exprHolder.current, "5", emitExpression) }
                )
                CalcButton(
                    text = d("6"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_6",
                    onClick = { appendDigit(exprHolder.current, "6", emitExpression) }
                )
                CalcButton(
                    text = "−",
                    textColor = operatorTextColor,
                    backgroundColor = operatorBtnBg,
                    border = operatorBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_sub",
                    onClick = { appendOperator(exprHolder.current, " - ", emitExpression) }
                )
            }

            Spacer(modifier = Modifier.height(buttonSpacing))

            // Row 4: 1, 2, 3, +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
            ) {
                CalcButton(
                    text = d("1"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_1",
                    onClick = { appendDigit(exprHolder.current, "1", emitExpression) }
                )
                CalcButton(
                    text = d("2"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_2",
                    onClick = { appendDigit(exprHolder.current, "2", emitExpression) }
                )
                CalcButton(
                    text = d("3"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_3",
                    onClick = { appendDigit(exprHolder.current, "3", emitExpression) }
                )
                CalcButton(
                    text = "+",
                    textColor = operatorTextColor,
                    backgroundColor = operatorBtnBg,
                    border = operatorBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_add",
                    onClick = { appendOperator(exprHolder.current, " + ", emitExpression) }
                )
            }

            Spacer(modifier = Modifier.height(buttonSpacing))

            // Row 5: ., 0, ⌫, ✓ Done (strictly matched height & corner radius parity with upper rows)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(buttonHeight),
                horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // .
                CalcButton(
                    text = ".",
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_dot",
                    onClick = {
                        val curr = exprHolder.current
                        val trimmed = curr.trimEnd()
                        if (trimmed.isEmpty() || trimmed.last() in "+-×÷(") {
                            emitExpression(curr + "0.")
                        } else if (trimmed.endsWith("%") || trimmed.endsWith(")")) {
                            emitExpression("$trimmed × 0.")
                        } else {
                            val lastToken = trimmed.split(' ', '+', '-', '×', '÷', '(', ')', '%').lastOrNull() ?: ""
                            if (!lastToken.contains('.')) {
                                emitExpression(curr + ".")
                            }
                        }
                    }
                )

                // 0
                CalcButton(
                    text = d("0"),
                    textColor = numberTextColor,
                    backgroundColor = numberBtnBg,
                    border = numberBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    fontSize = 21.sp,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_0",
                    onClick = { appendDigit(exprHolder.current, "0", emitExpression) }
                )

                // ⌫ Backspace
                CalcIconButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = if (isBn) "মুছুন" else "Backspace",
                    tint = funcTextColor,
                    backgroundColor = funcBtnBg,
                    border = funcBtnBorder,
                    elevation = buttonElevation,
                    shape = buttonShape,
                    height = buttonHeight,
                    modifier = Modifier.weight(1f),
                    testTag = "calc_btn_backspace",
                    onClick = {
                        val curr = exprHolder.current
                        if (curr.isNotEmpty()) {
                            val trimmed = curr.trimEnd()
                            if (trimmed.length > 1 && trimmed.last() in "+-×÷") {
                                emitExpression(trimmed.dropLast(1).trimEnd())
                            } else {
                                emitExpression(curr.dropLast(1))
                            }
                        }
                    }
                )

                // ✓ Done (Locked height, corner radius, and elevation parity with adjacent keys)
                val doneLabel = AppStrings.t("done", language)
                Surface(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        val latestExpr = exprHolder.current
                        val result = CalculatorEvaluator.evaluate(latestExpr)
                        val committedStr = formatEvaluatedNumber(result)
                        emitExpression(committedStr)
                        currentOnDone(result)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                        .testTag("calc_btn_done"),
                    shape = buttonShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.20f else 0.28f)
                    ),
                    shadowElevation = buttonElevation
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(doneGradient)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = doneLabel,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = doneLabel,
                                color = Color.White,
                                fontFamily = bilingualFontFamily(doneLabel, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isBn) 12.5.sp else 14.5.sp,
                                letterSpacing = 0.2.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

private fun appendDigit(curr: String, digit: String, onUpdate: (String) -> Unit) {
    val trimmed = curr.trimEnd()
    if (curr == "0" && digit != ".") {
        onUpdate(digit)
    } else if (trimmed.endsWith("%") || trimmed.endsWith(")")) {
        onUpdate("$trimmed × $digit")
    } else {
        onUpdate(curr + digit)
    }
}

private fun appendOperator(curr: String, op: String, onUpdate: (String) -> Unit) {
    if (curr.isBlank()) return
    val trimmed = curr.trimEnd()
    if (trimmed.endsWith("+") || trimmed.endsWith("-") || trimmed.endsWith("×") || trimmed.endsWith("÷")) {
        val base = trimmed.dropLast(1).trimEnd()
        onUpdate(base + op)
    } else {
        onUpdate(trimmed + op)
    }
}

@Composable
private fun CalcButton(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color,
    backgroundColor: Color,
    border: BorderStroke? = null,
    elevation: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    height: Dp = 52.dp,
    fontSize: TextUnit = 21.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    testTag: String = "",
    onClick: () -> Unit
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Surface(
        onClick = {
            AppHaptics.performTap(view, hapticsEnabled)
            onClick()
        },
        modifier = modifier
            .height(height)
            .testTag(testTag),
        shape = shape,
        color = backgroundColor,
        border = border,
        shadowElevation = elevation
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = bilingualFontFamily(text, OutfitFontFamily),
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    lineHeight = fontSize,
                    letterSpacing = letterSpacing,
                    color = textColor,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CalcIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color,
    backgroundColor: Color,
    border: BorderStroke? = null,
    elevation: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    height: Dp = 52.dp,
    testTag: String = "",
    onClick: () -> Unit
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Surface(
        onClick = {
            AppHaptics.performTap(view, hapticsEnabled)
            onClick()
        },
        modifier = modifier
            .height(height)
            .testTag(testTag),
        shape = shape,
        color = backgroundColor,
        border = border,
        shadowElevation = elevation
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
