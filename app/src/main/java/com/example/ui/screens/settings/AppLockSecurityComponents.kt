package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLockCryptoStore
import com.example.data.local.AppLockSecurityQuestion
import com.example.data.model.AppLanguage
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.bentoCardDepth
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.ambientPalette
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Matches the active dynamic theme ambient background (Royal Indigo or custom themes)
 * across Light and Dark modes for the App Lock overlay and its sheets.
 */
@Composable
internal fun rememberAppLockThemeBackground(isDark: Boolean): Pair<Color, Brush> {
    val themeOption = LocalThemeColorOption.current
    val palette = remember(themeOption) { themeOption.ambientPalette() }
    return remember(themeOption, isDark, palette) {
        if (isDark) {
            val top = lerp(palette.darkSurface, palette.darkGradientStops.first(), 0.65f)
            val mid = palette.darkGradientStops.getOrElse(1) { palette.darkBackground }
            val bottom = palette.darkGradientStops.last()
            top to Brush.verticalGradient(colors = listOf(top, mid, bottom))
        } else {
            val canvas = palette.lightCanvas
            val stop0 = lerp(canvas, palette.lightAuroraStops.first(), 0.58f)
            val stop1 = lerp(canvas, palette.lightAuroraStops.getOrElse(1) { canvas }, 0.36f)
            val stop2 = lerp(canvas, palette.lightAuroraStops.getOrElse(2) { canvas }, 0.28f)
            stop0 to Brush.verticalGradient(colors = listOf(stop0, stop1, stop2, canvas))
        }
    }
}

/**
 * Clean dot-only 4-digit PIN indicator (no surrounding boxes, borders, or dash placeholders).
 * Shows subtle unfilled rings when empty, solid accent dots when entered, or revealed digits
 * when "Show digits" is enabled, keeping a fixed row height so toggling never jumps layout.
 */
@Composable
internal fun PinCodeSlotsIndicator(
    pinInput: String,
    isError: Boolean,
    showDigits: Boolean,
    isBangla: Boolean,
    isDark: Boolean,
    accentColor: Color,
    errorColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.testTag("pin_code_slots_row"),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(4) { index ->
            val isFilled = index < pinInput.length

            val dotFillColor by animateColorAsState(
                targetValue = when {
                    isError && isFilled -> errorColor
                    isError -> errorColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                    isFilled && isDark -> lerp(accentColor, Color.White, 0.30f)
                    isFilled -> accentColor
                    isDark -> Color.White.copy(alpha = 0.08f)
                    else -> accentColor.copy(alpha = 0.06f)
                },
                animationSpec = tween(130),
                label = "pin_dot_fill_$index"
            )
            val emptyRingColor by animateColorAsState(
                targetValue = when {
                    isError -> errorColor.copy(alpha = 0.72f)
                    isDark -> Color.White.copy(alpha = 0.30f)
                    else -> Color(0xFF64748B).copy(alpha = 0.40f)
                },
                animationSpec = tween(130),
                label = "pin_dot_ring_$index"
            )
            val dotScale by animateFloatAsState(
                targetValue = if (isFilled) 1.08f else 1f,
                animationSpec = tween(130),
                label = "pin_dot_scale_$index"
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .testTag("pin_slot_$index"),
                contentAlignment = Alignment.Center
            ) {
                if (isFilled && showDigits) {
                    val rawDigit = pinInput[index].toString()
                    val shownDigit = if (isBangla) CurrencyFormatter.convertToBanglaDigits(rawDigit) else rawDigit
                    Text(
                        text = shownDigit,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = bilingualFontFamily(shownDigit, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                            color = if (isError) errorColor else MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(dotFillColor, CircleShape)
                            .then(
                                if (!isFilled) {
                                    Modifier.border(
                                        width = 1.35.dp,
                                        color = emptyRingColor,
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }
        }
    }
}

/**
 * Minimal capsule toggle to reveal or mask typed PIN digits.
 */
@Composable
internal fun PinShowDigitsTogglePill(
    showDigits: Boolean,
    isBangla: Boolean,
    isDark: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val label = if (showDigits) {
        if (isBangla) "সংখ্যা লুকান" else "Hide digits"
    } else {
        if (isBangla) "সংখ্যা দেখুন" else "Show digits"
    }
    val containerColor = if (showDigits) {
        accentColor.copy(alpha = if (isDark) 0.18f else 0.10f)
    } else {
        BentoCardDefaults.containerColor(isDark, accentColor, isRoyalIndigo)
    }
    val borderColor = if (showDigits) {
        accentColor.copy(alpha = if (isDark) 0.44f else 0.34f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF94A3B8).copy(alpha = 0.28f)
    }
    val contentColor = if (showDigits) {
        if (isDark) lerp(accentColor, Color.White, 0.35f) else accentColor
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(0.85.dp, borderColor),
        modifier = modifier
            .heightIn(min = 34.dp)
            .testTag("pin_show_digits_toggle")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (showDigits) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = contentColor
                )
            )
        }
    }
}

/**
 * Clean, minimal round-key keypad for App Lock unlock, PIN setup, and PIN recovery.
 */
@Composable
internal fun StructuredAppLockKeypad(
    language: AppLanguage,
    isDark: Boolean,
    accentColor: Color,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    leadingAction: (@Composable () -> Unit)? = null
) {
    val isBangla = language == AppLanguage.BANGLA
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    val keySize = 66.dp
    val actionSurface = BentoCardDefaults.containerColor(isDark, accentColor, isRoyalIndigo)
    val actionBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF94A3B8).copy(alpha = 0.28f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 264.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit ->
                    StructuredPinKeyButton(
                        digit = digit,
                        displayLabel = if (isBangla) CurrencyFormatter.convertToBanglaDigits(digit) else digit,
                        isDark = isDark,
                        accentColor = accentColor,
                        onClick = { onDigit(digit) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(keySize),
                contentAlignment = Alignment.Center
            ) {
                leadingAction?.invoke()
            }

            StructuredPinKeyButton(
                digit = "0",
                displayLabel = if (isBangla) CurrencyFormatter.convertToBanglaDigits("0") else "0",
                isDark = isDark,
                accentColor = accentColor,
                onClick = { onDigit("0") }
            )

            val backspaceInteraction = remember { MutableInteractionSource() }
            val backspacePressed by backspaceInteraction.collectIsPressedAsState()
            val backspaceScale by animateFloatAsState(
                targetValue = if (backspacePressed) 0.93f else 1f,
                animationSpec = tween(90),
                label = "pin_backspace_scale"
            )
            Surface(
                onClick = onBackspace,
                interactionSource = backspaceInteraction,
                shape = CircleShape,
                color = if (backspacePressed) {
                    lerp(actionSurface, accentColor, if (isDark) 0.18f else 0.09f)
                } else {
                    actionSurface
                },
                border = BorderStroke(
                    width = if (backspacePressed) 1.1.dp else 0.85.dp,
                    color = if (backspacePressed) accentColor.copy(alpha = 0.55f) else actionBorder
                ),
                modifier = Modifier
                    .size(keySize)
                    .graphicsLayer {
                        scaleX = backspaceScale
                        scaleY = backspaceScale
                    }
                    .bentoCardDepth(
                        shape = CircleShape,
                        isDarkTheme = isDark,
                        elevation = 2.0.dp,
                        accentColor = accentColor,
                        isRoyalIndigo = isRoyalIndigo
                    )
                    .testTag("pin_key_backspace")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = if (isBangla) "মুছুন" else "Delete",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StructuredPinKeyButton(
    digit: String,
    displayLabel: String,
    isDark: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(90),
        label = "pin_key_scale_$digit"
    )
    val baseColor = BentoCardDefaults.containerColor(isDark, accentColor, isRoyalIndigo)
    val containerColor = if (isPressed) {
        lerp(baseColor, accentColor, if (isDark) 0.20f else 0.10f)
    } else {
        baseColor
    }
    val borderColor = if (isPressed) {
        accentColor.copy(alpha = 0.55f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.28f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(width = if (isPressed) 1.1.dp else 0.85.dp, color = borderColor),
        modifier = modifier
            .size(66.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .bentoCardDepth(
                shape = CircleShape,
                isDarkTheme = isDark,
                elevation = 2.0.dp,
                accentColor = accentColor,
                isRoyalIndigo = isRoyalIndigo
            )
            .testTag("pin_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = bilingualFontFamily(displayLabel, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

/**
 * Sheet to configure or update 2 Security Questions for PIN recovery (stored via AES-256 GCM).
 */
@Composable
internal fun SecurityQuestionsSetupSheet(
    existingQuestionIds: List<String>,
    isBangla: Boolean,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    showSkipAction: Boolean = false,
    onSave: (List<Pair<String, String>>) -> Boolean,
    onSkip: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val expenseColor = semanticExpenseColor(isDark)
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val (sheetBgColor, sheetBgBrush) = rememberAppLockThemeBackground(isDark)

    val allQuestions = remember { AppLockSecurityQuestion.entries }
    var question1 by remember(existingQuestionIds) {
        mutableStateOf(
            existingQuestionIds.getOrNull(0)?.let { AppLockSecurityQuestion.fromId(it) }
                ?: allQuestions[0]
        )
    }
    var question2 by remember(existingQuestionIds) {
        mutableStateOf(
            existingQuestionIds.getOrNull(1)?.let { AppLockSecurityQuestion.fromId(it) }
                ?.takeIf { it != question1 }
                ?: allQuestions.first { it != question1 }
        )
    }
    var answer1 by remember { mutableStateOf("") }
    var answer2 by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = true) { onDismiss() }

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = sheetBgColor,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .testTag("security_questions_setup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBgBrush)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val title = if (isBangla) "নিরাপত্তা প্রশ্ন সেট করুন" else "Security Questions"
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val helper = if (isBangla) {
                "পিন ভুলে গেলে পুনরুদ্ধার করতে ২টি প্রশ্ন ও উত্তর সেট করুন। উত্তরগুলো AES-256 GCM এনক্রিপশনে সংরক্ষিত থাকবে।"
            } else {
                "Choose 2 questions to safely recover your PIN if forgotten. Answers are encrypted with AES-256 GCM & Android Keystore."
            }
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = bilingualFontFamily(helper, OutfitFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            )

            SecurityQuestionPickerField(
                indexLabel = if (isBangla) "প্রশ্ন ১" else "Question 1",
                selected = question1,
                options = allQuestions.filter { it != question2 },
                answer = answer1,
                onSelectQuestion = {
                    question1 = it
                    errorMessage = null
                },
                onAnswerChange = {
                    answer1 = it
                    errorMessage = null
                },
                isBangla = isBangla,
                isDark = isDark,
                accentColor = primaryColor,
                isRoyalIndigo = isRoyalIndigo,
                imeAction = ImeAction.Next,
                tagPrefix = "secq_1"
            )

            SecurityQuestionPickerField(
                indexLabel = if (isBangla) "প্রশ্ন ২" else "Question 2",
                selected = question2,
                options = allQuestions.filter { it != question1 },
                answer = answer2,
                onSelectQuestion = {
                    question2 = it
                    errorMessage = null
                },
                onAnswerChange = {
                    answer2 = it
                    errorMessage = null
                },
                isBangla = isBangla,
                isDark = isDark,
                accentColor = primaryColor,
                isRoyalIndigo = isRoyalIndigo,
                imeAction = ImeAction.Done,
                tagPrefix = "secq_2"
            )

            val err = errorMessage
            if (err != null) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(err, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = expenseColor
                    )
                )
            }

            val ctaGradient = LocalPrimaryCtaGradient.current
            Button(
                onClick = {
                    AppHaptics.performTap(view, hapticsEnabled)
                    val a1 = answer1.trim()
                    val a2 = answer2.trim()
                    when {
                        question1 == question2 -> {
                            errorMessage = if (isBangla) {
                                "দুটি আলাদা নিরাপত্তা প্রশ্ন বেছে নিন"
                            } else {
                                "Please choose two different questions"
                            }
                        }
                        a1.length < AppLockCryptoStore.MIN_ANSWER_LENGTH ||
                            a2.length < AppLockCryptoStore.MIN_ANSWER_LENGTH -> {
                            errorMessage = if (isBangla) {
                                "প্রতিটি প্রশ্নের অন্তত ২ অক্ষরের উত্তর দিন"
                            } else {
                                "Please enter at least 2 characters for each answer"
                            }
                        }
                        else -> {
                            val ok = onSave(listOf(question1.id to a1, question2.id to a2))
                            if (!ok) {
                                errorMessage = if (isBangla) {
                                    "সংরক্ষণ করা যায়নি, আবার চেষ্টা করুন"
                                } else {
                                    "Could not save security questions. Try again."
                                }
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ctaGradient)
                    .testTag("save_security_questions_button")
            ) {
                val saveLabel = if (isBangla) "প্রশ্ন সংরক্ষণ করুন" else "Save Security Questions"
                Text(
                    text = saveLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                )
            }

            if (showSkipAction && onSkip != null) {
                val skipLabel = if (isBangla) "এখন এড়িয়ে যান" else "Skip for now"
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skip_security_questions_button")
                ) {
                    Text(
                        text = skipLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(skipLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityQuestionPickerField(
    indexLabel: String,
    selected: AppLockSecurityQuestion,
    options: List<AppLockSecurityQuestion>,
    answer: String,
    onSelectQuestion: (AppLockSecurityQuestion) -> Unit,
    onAnswerChange: (String) -> Unit,
    isBangla: Boolean,
    isDark: Boolean,
    accentColor: Color,
    isRoyalIndigo: Boolean,
    imeAction: ImeAction,
    tagPrefix: String
) {
    var expanded by remember { mutableStateOf(false) }
    val cardBg = BentoCardDefaults.containerColor(isDark, accentColor, isRoyalIndigo)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.20f) else Color(0xFFCBD5E1)
    val selectedText = selected.label(isBangla)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = indexLabel,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = bilingualFontFamily(indexLabel, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        )

        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.1.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${tagPrefix}_dropdown")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = bilingualFontFamily(selectedText, OutfitFontFamily),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                options.forEach { option ->
                    val label = option.label(isBangla)
                    val isCurrent = option == selected
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) accentColor else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        },
                        trailingIcon = if (isCurrent) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectQuestion(option)
                            expanded = false
                        }
                    )
                }
            }
        }

        val answerPlaceholder = if (isBangla) "আপনার উত্তর লিখুন" else "Type your answer"
        OutlinedTextField(
            value = answer,
            onValueChange = onAnswerChange,
            placeholder = {
                Text(
                    text = answerPlaceholder,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(answerPlaceholder, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = bilingualFontFamily(answer, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = imeAction
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cardBg,
                unfocusedContainerColor = cardBg,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = borderCol
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_answer_input")
        )
    }
}

private enum class ForgotPinStep {
    VERIFY_QUESTIONS,
    ENTER_NEW_PIN,
    CONFIRM_NEW_PIN
}

/**
 * Recovery sheet shown from the App Lock overlay when tapping "Forgot PIN?".
 * Verifies the user's saved security questions, then lets them safely set a new 4-digit PIN.
 */
@Composable
internal fun ForgotPinRecoverySheet(
    questionIds: List<String>,
    language: AppLanguage,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    accentColor: Color,
    onVerifyAnswers: (Map<String, String>) -> Boolean,
    onResetPin: (Map<String, String>, String) -> Boolean,
    onRecoverySuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBangla = language == AppLanguage.BANGLA
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val expenseColor = semanticExpenseColor(isDark)
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val (sheetBgColor, sheetBgBrush) = rememberAppLockThemeBackground(isDark)
    val cardBg = BentoCardDefaults.containerColor(isDark, accentColor, isRoyalIndigo)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1)

    val questions = remember(questionIds) {
        questionIds.mapNotNull { AppLockSecurityQuestion.fromId(it) }
    }
    val answers = remember { mutableStateMapOf<String, String>() }
    var step by remember { mutableStateOf(ForgotPinStep.VERIFY_QUESTIONS) }
    var verifiedAnswersSnapshot by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var newPinFirst by remember { mutableStateOf("") }
    var currentPinInput by remember { mutableStateOf("") }
    var showDigits by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerPinError(msg: String) {
        errorMessage = msg
        currentPinInput = ""
        coroutineScope.launch {
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun handlePinDigit(digit: String) {
        if (currentPinInput.length >= 4) return
        AppHaptics.performTap(view, hapticsEnabled)
        errorMessage = null
        val updated = currentPinInput + digit
        currentPinInput = updated
        if (updated.length == 4) {
            coroutineScope.launch {
                delay(110)
                when (step) {
                    ForgotPinStep.ENTER_NEW_PIN -> {
                        newPinFirst = updated
                        currentPinInput = ""
                        step = ForgotPinStep.CONFIRM_NEW_PIN
                    }
                    ForgotPinStep.CONFIRM_NEW_PIN -> {
                        if (updated == newPinFirst) {
                            val resetOk = onResetPin(verifiedAnswersSnapshot, updated)
                            if (resetOk) {
                                onRecoverySuccess()
                            } else {
                                triggerPinError(
                                    if (isBangla) "পিন রিসেট ব্যর্থ হয়েছে" else "PIN reset failed. Try again"
                                )
                            }
                        } else {
                            triggerPinError(
                                if (isBangla) "পিন মিলেনি, আবার চেষ্টা করুন" else "PINs don't match. Try again"
                            )
                        }
                    }
                    ForgotPinStep.VERIFY_QUESTIONS -> Unit
                }
            }
        }
    }

    BackHandler(enabled = true) {
        when (step) {
            ForgotPinStep.CONFIRM_NEW_PIN -> {
                step = ForgotPinStep.ENTER_NEW_PIN
                newPinFirst = ""
                currentPinInput = ""
                errorMessage = null
            }
            ForgotPinStep.ENTER_NEW_PIN -> {
                step = ForgotPinStep.VERIFY_QUESTIONS
                currentPinInput = ""
                errorMessage = null
            }
            ForgotPinStep.VERIFY_QUESTIONS -> onDismiss()
        }
    }

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = sheetBgColor,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .testTag("forgot_pin_recovery_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBgBrush)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sheetTitle = when (step) {
                    ForgotPinStep.VERIFY_QUESTIONS -> if (isBangla) "পিন পুনরুদ্ধার করুন" else "Reset PIN"
                    ForgotPinStep.ENTER_NEW_PIN -> if (isBangla) "নতুন ৪-ডিজিট পিন দিন" else "Set new 4-digit PIN"
                    ForgotPinStep.CONFIRM_NEW_PIN -> if (isBangla) "নতুন পিন নিশ্চিত করুন" else "Confirm new PIN"
                }
                AnimatedContent(
                    targetState = sheetTitle,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "forgot_pin_title"
                ) { titleText ->
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (step == ForgotPinStep.VERIFY_QUESTIONS) {
                val subtitle = if (isBangla) {
                    "নতুন পিন সেট করতে আপনার নিরাপত্তা প্রশ্নগুলোর সঠিক উত্তর দিন।"
                } else {
                    "Answer your saved security questions to verify your identity and set a new PIN."
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                questions.forEachIndexed { idx, question ->
                    val qLabel = question.label(isBangla)
                    val ansVal = answers[question.id].orEmpty()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = qLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = bilingualFontFamily(qLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        val placeholderText = if (isBangla) "উত্তর লিখুন" else "Your answer"
                        OutlinedTextField(
                            value = ansVal,
                            onValueChange = {
                                answers[question.id] = it
                                errorMessage = null
                            },
                            placeholder = {
                                Text(
                                    text = placeholderText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(placeholderText, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = bilingualFontFamily(ansVal, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = if (idx == questions.lastIndex) ImeAction.Done else ImeAction.Next
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = cardBg,
                                unfocusedContainerColor = cardBg,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = borderCol
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_pin_answer_$idx")
                        )
                    }
                }

                val err = errorMessage
                if (err != null) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(err, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = expenseColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val ctaGradient = LocalPrimaryCtaGradient.current
                Button(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        val snapshot = questions.associate { it.id to answers[it.id].orEmpty() }
                        if (snapshot.values.any { it.trim().length < AppLockCryptoStore.MIN_ANSWER_LENGTH }) {
                            errorMessage = if (isBangla) {
                                "সবগুলো নিরাপত্তা প্রশ্নের উত্তর দিন"
                            } else {
                                "Please answer all security questions"
                            }
                        } else if (onVerifyAnswers(snapshot)) {
                            verifiedAnswersSnapshot = snapshot
                            errorMessage = null
                            currentPinInput = ""
                            newPinFirst = ""
                            step = ForgotPinStep.ENTER_NEW_PIN
                        } else {
                            errorMessage = if (isBangla) {
                                "উত্তরগুলো মেলেনি, আবার চেষ্টা করুন"
                            } else {
                                "Incorrect answers. Please try again."
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ctaGradient)
                        .testTag("forgot_pin_verify_button")
                ) {
                    val verifyLabel = if (isBangla) "উত্তর যাচাই করুন" else "Verify Answers"
                    Text(
                        text = verifyLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(verifyLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                PinCodeSlotsIndicator(
                    pinInput = currentPinInput,
                    isError = errorMessage != null,
                    showDigits = showDigits,
                    isBangla = isBangla,
                    isDark = isDark,
                    accentColor = accentColor,
                    errorColor = expenseColor,
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                )

                Spacer(modifier = Modifier.height(6.dp))

                PinShowDigitsTogglePill(
                    showDigits = showDigits,
                    isBangla = isBangla,
                    isDark = isDark,
                    accentColor = accentColor,
                    onToggle = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        showDigits = !showDigits
                    }
                )

                Box(
                    modifier = Modifier.height(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val err = errorMessage
                    if (err != null) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(err, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = expenseColor
                            )
                        )
                    } else {
                        val stepText = when (step) {
                            ForgotPinStep.ENTER_NEW_PIN -> if (isBangla) "ধাপ ১/২" else "Step 1 of 2"
                            ForgotPinStep.CONFIRM_NEW_PIN -> if (isBangla) "ধাপ ২/২" else "Step 2 of 2"
                            ForgotPinStep.VERIFY_QUESTIONS -> ""
                        }
                        Text(
                            text = stepText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(stepText, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                StructuredAppLockKeypad(
                    language = language,
                    isDark = isDark,
                    accentColor = accentColor,
                    onDigit = ::handlePinDigit,
                    onBackspace = {
                        if (currentPinInput.isNotEmpty()) {
                            AppHaptics.performTap(view, hapticsEnabled)
                            currentPinInput = currentPinInput.dropLast(1)
                            errorMessage = null
                        }
                    },
                    leadingAction = if (step == ForgotPinStep.CONFIRM_NEW_PIN) {
                        {
                            Surface(
                                onClick = {
                                    step = ForgotPinStep.ENTER_NEW_PIN
                                    newPinFirst = ""
                                    currentPinInput = ""
                                    errorMessage = null
                                },
                                shape = CircleShape,
                                color = cardBg,
                                border = BorderStroke(
                                    0.85.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF94A3B8).copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .size(66.dp)
                                    .bentoCardDepth(
                                        shape = CircleShape,
                                        isDarkTheme = isDark,
                                        elevation = 2.0.dp,
                                        accentColor = accentColor,
                                        isRoyalIndigo = isRoyalIndigo
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = if (isBangla) "পিছনে" else "Back",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else null
                )
            }
        }
    }
}

/**
 * Compact security trust badge displayed inside App Lock settings & overlay.
 */
@Composable
internal fun EncryptionTrustBadge(
    isBangla: Boolean,
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val label = if (isBangla) {
        "AES-256 GCM ও Android Keystore দ্বারা সুরক্ষিত"
    } else {
        "Protected with AES-256 GCM & Android Keystore"
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = accentColor.copy(alpha = if (isDark) 0.88f else 0.78f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            textAlign = TextAlign.Center
        )
    }
}
