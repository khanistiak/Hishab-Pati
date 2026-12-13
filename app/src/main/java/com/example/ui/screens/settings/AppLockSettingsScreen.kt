package com.example.ui.screens.settings

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.AppLockAutoLockOption
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CompactSwitch
import com.example.ui.components.CompactSwitchAnimationDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.rememberScrollAwareGlassLayout
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class PinSetupStep {
    ENTER_NEW,
    CONFIRM_NEW
}

@Composable
fun AppLockSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val primaryColor = MaterialTheme.colorScheme.primary
    val incomeColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val reducedMotion = rememberReducedMotionEnabled()

    val keyguardManager = remember(context) {
        runCatching { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }.getOrNull()
    }
    val isDeviceSecure = remember(keyguardManager) {
        runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
    }

    var showPinSheet by remember { mutableStateOf(false) }
    var enableLockAfterPinSet by remember { mutableStateOf(false) }
    var showAutoLockSheet by remember { mutableStateOf(false) }
    var showSecurityQuestionsSheet by remember { mutableStateOf(false) }
    var promptQuestionsAfterPin by remember { mutableStateOf(false) }

    val confirmDeviceLockEnableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.setUseScreenLock(true)
            viewModel.userNotificationMessage.value = if (isBangla) {
                "অ্যাপ লক চালু করা হয়েছে"
            } else {
                "App lock enabled"
            }
        }
    }

    val handleSmartBack: () -> Unit = {
        when {
            showSecurityQuestionsSheet -> {
                showSecurityQuestionsSheet = false
                promptQuestionsAfterPin = false
            }
            showPinSheet -> {
                showPinSheet = false
                enableLockAfterPinSet = false
            }
            showAutoLockSheet -> showAutoLockSheet = false
            else -> onBack()
        }
    }

    BackHandler(enabled = true) {
        handleSmartBack()
    }

    val isLockEnabled = extendedSettings.useScreenLock
    val hasPin = extendedSettings.hasAppLockPin
    val hasSecurityQuestions = extendedSettings.hasSecurityQuestions
    val savedQuestionIds = remember(hasSecurityQuestions, showSecurityQuestionsSheet) {
        viewModel.getSecurityQuestionIds()
    }
    val selectedAutoLock = remember(extendedSettings.appLockAutoLockOption) {
        AppLockAutoLockOption.fromKey(extendedSettings.appLockAutoLockOption)
    }

    val listState = rememberLazyListState()
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 64.dp,
        extraTopGap = 6.dp
    )

    val handleMasterLockToggle: (Boolean) -> Unit = { requestedEnabled ->
        AppHaptics.performToggle(view, hapticsEnabled)
        if (!requestedEnabled) {
            viewModel.setUseScreenLock(false)
        } else if (hasPin) {
            viewModel.setUseScreenLock(true)
        } else if (isDeviceSecure) {
            @Suppress("DEPRECATION")
            val confirmIntent = runCatching {
                keyguardManager?.createConfirmDeviceCredentialIntent(
                    if (isBangla) "অ্যাপ লক চালু করুন" else "Enable App Lock",
                    if (isBangla) "অ্যাপ লক চালু করতে ডিভাইস লক যাচাই করুন" else "Verify your device lock to enable app protection"
                )
            }.getOrNull()
            if (confirmIntent != null) {
                val launched = runCatching {
                    confirmDeviceLockEnableLauncher.launch(confirmIntent)
                }.isSuccess
                if (!launched) {
                    viewModel.setUseScreenLock(true)
                }
            } else {
                viewModel.setUseScreenLock(true)
            }
        } else {
            // Guide directly into 4-digit PIN setup so App Lock works even without a device lock
            enableLockAfterPinSet = true
            showPinSheet = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("app_lock_settings_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                ),
            contentPadding = scrollLayout.contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Master App Lock Toggle Card
            item(key = "app_lock_master_card") {
                val masterInteractionSource = remember { MutableInteractionSource() }
                val badgeTint by animateColorAsState(
                    targetValue = if (isLockEnabled) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = CompactSwitchAnimationDefaults.colorSpec(reducedMotion),
                    label = "app_lock_badge_tint"
                )
                val statusPillColor by animateColorAsState(
                    targetValue = if (isLockEnabled) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = CompactSwitchAnimationDefaults.colorSpec(reducedMotion),
                    label = "app_lock_status_pill_color"
                )

                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp)
                            .toggleable(
                                value = isLockEnabled,
                                role = Role.Switch,
                                interactionSource = masterInteractionSource,
                                indication = ripple(),
                                onValueChange = handleMasterLockToggle
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("app_lock_master_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = badgeTint.copy(alpha = if (isDark) 0.20f else 0.12f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isLockEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = badgeTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val titleText = if (isBangla) "অ্যাপ লক" else "App lock"
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusLabel = if (isLockEnabled) {
                                    if (isBangla) "চালু" else "On"
                                } else {
                                    if (isBangla) "বন্ধ" else "Off"
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = statusPillColor.copy(alpha = if (isDark) 0.20f else 0.12f)
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(statusLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp,
                                            color = statusPillColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            val methodText = when {
                                isLockEnabled && hasPin && isDeviceSecure -> {
                                    if (isBangla) "৪-ডিজিট পিন ও ডিভাইস লক" else "4-digit PIN & Device lock"
                                }
                                isLockEnabled && hasPin -> {
                                    if (isBangla) "৪-ডিজিট পিন সক্রিয়" else "4-digit PIN active"
                                }
                                isLockEnabled -> {
                                    if (isBangla) "ডিভাইস লক সক্রিয়" else "Device lock active"
                                }
                                else -> {
                                    if (isBangla) "সুরক্ষা বন্ধ আছে" else "Protection disabled"
                                }
                            }
                            Text(
                                text = methodText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(methodText, OutfitFontFamily),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        CompactSwitch(
                            checked = isLockEnabled,
                            onCheckedChange = null,
                            interactionSource = masterInteractionSource,
                            checkedTrackColor = primaryColor
                        )
                    }
                }
            }

            // 2. PIN & Auto-lock Controls Card
            item(key = "app_lock_controls_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        // Row 1: Set / Change 4-Digit PIN
                        val pinTitle = if (hasPin) {
                            if (isBangla) "পিন পরিবর্তন করুন" else "Change PIN"
                        } else {
                            if (isBangla) "৪-ডিজিট পিন সেট করুন" else "Set 4-Digit PIN"
                        }
                        val pinStatus = if (hasPin) {
                            if (isBangla) "সেট করা আছে" else "Set"
                        } else {
                            if (isBangla) "সেট করা নেই" else "Not set"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    enableLockAfterPinSet = false
                                    showPinSheet = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("app_lock_pin_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = primaryColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Pin,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = pinTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = bilingualFontFamily(pinTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = (if (hasPin) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant)
                                    .copy(alpha = if (isDark) 0.18f else 0.11f)
                            ) {
                                Text(
                                    text = pinStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(pinStatus, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasPin) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = if (isDark) Color(0x16FFFFFF) else Color(0x0D000000)
                        )

                        // Row 2: Security Questions (PIN Recovery)
                        val secQTitle = if (isBangla) "নিরাপত্তা প্রশ্ন" else "Security Questions"
                        val secQStatus = if (hasSecurityQuestions) {
                            if (isBangla) "সেট করা আছে" else "Set"
                        } else {
                            if (isBangla) "সেট করা নেই" else "Not set"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    promptQuestionsAfterPin = false
                                    showSecurityQuestionsSheet = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("app_lock_security_questions_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = incomeColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = incomeColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = secQTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = bilingualFontFamily(secQTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = (if (hasSecurityQuestions) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant)
                                    .copy(alpha = if (isDark) 0.18f else 0.11f)
                            ) {
                                Text(
                                    text = secQStatus,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(secQStatus, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasSecurityQuestions) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = if (isDark) Color(0x16FFFFFF) else Color(0x0D000000)
                        )

                        // Row 3: Auto-lock Interval
                        val autoLockTitle = if (isBangla) "অটো-লক" else "Auto-lock"
                        val autoLockValue = selectedAutoLock.displayLabel(isBangla)
                        val autoLockAlpha = if (isLockEnabled) 1f else 0.65f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .clickable {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    showAutoLockSheet = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .alpha(autoLockAlpha)
                                .testTag("app_lock_auto_lock_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.20f else 0.12f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = autoLockTitle,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = bilingualFontFamily(autoLockTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = autoLockValue,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(autoLockValue, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            item(key = "app_lock_encryption_badge") {
                EncryptionTrustBadge(
                    isBangla = isBangla,
                    isDark = isDark,
                    accentColor = primaryColor,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }

            item(key = "app_lock_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Fixed Frosted Header
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "app_lock_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = handleSmartBack,
                    shape = CircleShape,
                    color = BentoCardDefaults.containerColor(isDark),
                    border = BentoCardDefaults.borderStroke(isDark),
                    shadowElevation = BentoCardDefaults.DefaultElevation,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("app_lock_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBangla) "পেছনে যান" else "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                val headerTitle = if (isBangla) "অ্যাপ লক" else "App lock"
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 18.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Overlay 1: 4-Digit PIN Setup / Change Bottom Sheet
        if (showPinSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(6f)
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showPinSheet = false
                        enableLockAfterPinSet = false
                    }
            )
        }
        AnimatedVisibility(
            visible = showPinSheet,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(7f)
        ) {
            PinSetupBottomSheet(
                hasExistingPin = hasPin,
                isBangla = isBangla,
                language = language,
                isDark = isDark,
                hapticsEnabled = hapticsEnabled,
                onPinConfirmed = { newPin ->
                    val wasNewPin = !hasPin
                    val shouldEnable = enableLockAfterPinSet || !isLockEnabled
                    val saved = viewModel.saveAppLockPin(newPin, enableLock = shouldEnable)
                    showPinSheet = false
                    enableLockAfterPinSet = false
                    if (saved) {
                        viewModel.userNotificationMessage.value = if (hasPin) {
                            if (isBangla) "পিন আপডেট করা হয়েছে" else "PIN updated"
                        } else {
                            if (isBangla) "৪-ডিজিট পিন সেট করা হয়েছে" else "4-digit PIN set"
                        }
                        if (wasNewPin && !hasSecurityQuestions) {
                            promptQuestionsAfterPin = true
                            showSecurityQuestionsSheet = true
                        }
                    }
                },
                onRemovePin = {
                    viewModel.clearAppLockPin(disableLockIfNoDeviceLock = !isDeviceSecure)
                    showPinSheet = false
                    enableLockAfterPinSet = false
                    viewModel.userNotificationMessage.value = if (isBangla) {
                        "পিন মুছে ফেলা হয়েছে"
                    } else {
                        "PIN removed"
                    }
                },
                onDismiss = {
                    showPinSheet = false
                    enableLockAfterPinSet = false
                }
            )
        }

        // Overlay 1B: Security Questions Setup Sheet
        if (showSecurityQuestionsSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(8f)
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        showSecurityQuestionsSheet = false
                        promptQuestionsAfterPin = false
                    }
            )
        }
        AnimatedVisibility(
            visible = showSecurityQuestionsSheet,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(9f)
        ) {
            SecurityQuestionsSetupSheet(
                existingQuestionIds = savedQuestionIds,
                isBangla = isBangla,
                isDark = isDark,
                hapticsEnabled = hapticsEnabled,
                showSkipAction = promptQuestionsAfterPin,
                onSave = { pairs ->
                    val saved = viewModel.saveSecurityQuestions(pairs)
                    if (saved) {
                        showSecurityQuestionsSheet = false
                        promptQuestionsAfterPin = false
                        viewModel.userNotificationMessage.value = if (isBangla) {
                            "নিরাপত্তা প্রশ্ন সংরক্ষিত হয়েছে"
                        } else {
                            "Security questions saved"
                        }
                    }
                    saved
                },
                onSkip = {
                    showSecurityQuestionsSheet = false
                    promptQuestionsAfterPin = false
                },
                onDismiss = {
                    showSecurityQuestionsSheet = false
                    promptQuestionsAfterPin = false
                }
            )
        }

        // Overlay 2: Auto-lock Interval Bottom Sheet
        if (showAutoLockSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(6f)
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showAutoLockSheet = false }
            )
        }
        AnimatedVisibility(
            visible = showAutoLockSheet,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(7f)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("app_lock_auto_lock_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sheetTitle = if (isBangla) "অটো-লক সময়" else "Auto-lock"
                        Text(
                            text = sheetTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        IconButton(
                            onClick = { showAutoLockSheet = false },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AppLockAutoLockOption.entries.forEach { option ->
                        val isSelected = selectedAutoLock == option
                        val optLabel = option.displayLabel(isBangla)
                        Surface(
                            onClick = {
                                AppHaptics.performTap(view, hapticsEnabled)
                                viewModel.setAppLockAutoLockOption(option)
                                showAutoLockSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                primaryColor.copy(alpha = if (isDark) 0.20f else 0.11f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.4.dp else 0.7.dp,
                                color = if (isSelected) primaryColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("auto_lock_option_${option.storageKey}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = optLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(optLabel, OutfitFontFamily),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = primaryColor,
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

@Composable
private fun PinSetupBottomSheet(
    hasExistingPin: Boolean,
    isBangla: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onPinConfirmed: (String) -> Unit,
    onRemovePin: () -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val expenseColor = semanticExpenseColor(isDark)
    val primaryColor = if (LocalThemeColorOption.current.isRoyalIndigoSignature()) {
        Color(0xFF3B38F5)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val (sheetBgColor, sheetBgBrush) = rememberAppLockThemeBackground(isDark)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1)

    var step by remember { mutableStateOf(PinSetupStep.ENTER_NEW) }
    var firstPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var showDigits by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerError(message: String) {
        errorText = message
        currentInput = ""
        coroutineScope.launch {
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun handleDigit(digit: String) {
        if (currentInput.length >= 4) return
        AppHaptics.performTap(view, hapticsEnabled)
        errorText = null
        val updated = currentInput + digit
        currentInput = updated

        if (updated.length == 4) {
            coroutineScope.launch {
                delay(110)
                when (step) {
                    PinSetupStep.ENTER_NEW -> {
                        firstPin = updated
                        currentInput = ""
                        step = PinSetupStep.CONFIRM_NEW
                    }
                    PinSetupStep.CONFIRM_NEW -> {
                        if (updated == firstPin) {
                            onPinConfirmed(updated)
                        } else {
                            triggerError(
                                if (isBangla) "পিন মিলেনি, আবার চেষ্টা করুন" else "PINs don't match. Try again"
                            )
                        }
                    }
                }
            }
        }
    }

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
            .testTag("app_lock_pin_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(sheetBgBrush)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sheetTitle = when (step) {
                    PinSetupStep.ENTER_NEW -> if (hasExistingPin) {
                        if (isBangla) "নতুন পিন দিন" else "Enter new PIN"
                    } else {
                        if (isBangla) "৪-ডিজিট পিন সেট করুন" else "Set 4-digit PIN"
                    }
                    PinSetupStep.CONFIRM_NEW -> if (isBangla) "পিন নিশ্চিত করুন" else "Confirm PIN"
                }
                AnimatedContent(
                    targetState = sheetTitle,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "pin_step_title"
                ) { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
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

            Spacer(modifier = Modifier.height(22.dp))

            PinCodeSlotsIndicator(
                pinInput = currentInput,
                isError = errorText != null,
                showDigits = showDigits,
                isBangla = isBangla,
                isDark = isDark,
                accentColor = primaryColor,
                errorColor = expenseColor,
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            PinShowDigitsTogglePill(
                showDigits = showDigits,
                isBangla = isBangla,
                isDark = isDark,
                accentColor = primaryColor,
                onToggle = {
                    AppHaptics.performTap(view, hapticsEnabled)
                    showDigits = !showDigits
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier.height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                val err = errorText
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
                    val stepIndicator = when (step) {
                        PinSetupStep.ENTER_NEW -> if (isBangla) "ধাপ ১/২" else "Step 1 of 2"
                        PinSetupStep.CONFIRM_NEW -> if (isBangla) "ধাপ ২/২" else "Step 2 of 2"
                    }
                    Text(
                        text = stepIndicator,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(stepIndicator, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            StructuredAppLockKeypad(
                language = language,
                isDark = isDark,
                accentColor = primaryColor,
                onDigit = ::handleDigit,
                onBackspace = {
                    if (currentInput.isNotEmpty()) {
                        AppHaptics.performTap(view, hapticsEnabled)
                        currentInput = currentInput.dropLast(1)
                        errorText = null
                    }
                },
                leadingAction = if (step == PinSetupStep.CONFIRM_NEW) {
                    {
                        val isRoyalIndigoSheet = LocalThemeColorOption.current.isRoyalIndigoSignature()
                        Surface(
                            onClick = {
                                step = PinSetupStep.ENTER_NEW
                                firstPin = ""
                                currentInput = ""
                                errorText = null
                            },
                            shape = CircleShape,
                            color = BentoCardDefaults.containerColor(isDark, primaryColor, isRoyalIndigoSheet),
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
                                    accentColor = primaryColor,
                                    isRoyalIndigo = isRoyalIndigoSheet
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

            if (hasExistingPin && step == PinSetupStep.ENTER_NEW) {
                Spacer(modifier = Modifier.height(10.dp))
                val removeLabel = if (isBangla) "পিন মুছে ফেলুন" else "Remove PIN"
                TextButton(
                    onClick = onRemovePin,
                    modifier = Modifier.testTag("app_lock_remove_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = expenseColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = removeLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(removeLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = expenseColor
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockOverlay(
    hasPin: Boolean,
    isDeviceSecure: Boolean,
    hasSecurityQuestions: Boolean,
    securityQuestionIds: List<String>,
    language: AppLanguage,
    hapticsEnabled: Boolean,
    isDark: Boolean,
    onVerifyPin: (String) -> Boolean,
    onVerifySecurityAnswers: (Map<String, String>) -> Boolean,
    onResetPinWithSecurityQuestions: (Map<String, String>, String) -> Boolean,
    onUnlockSuccess: () -> Unit,
    onPromptDeviceUnlock: () -> Unit
) {
    val isBangla = language == AppLanguage.BANGLA
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val expenseColor = semanticExpenseColor(isDark)
    val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()

    val lockAccent = if (isRoyalIndigo) {
        Color(0xFF3B38F5)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val (bgColor, bgBrush) = rememberAppLockThemeBackground(isDark)

    var pinInput by remember { mutableStateOf("") }
    var showDigits by remember { mutableStateOf(false) }
    var wrongPinError by remember { mutableStateOf(false) }
    var showForgotPinSheet by remember { mutableStateOf(false) }
    var showNoQuestionsDialog by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    fun handlePinDigit(digit: String) {
        if (pinInput.length >= 4) return
        AppHaptics.performTap(view, hapticsEnabled)
        wrongPinError = false
        val updated = pinInput + digit
        pinInput = updated
        if (updated.length == 4) {
            coroutineScope.launch {
                delay(90)
                if (onVerifyPin(updated)) {
                    pinInput = ""
                    onUnlockSuccess()
                } else {
                    wrongPinError = true
                    pinInput = ""
                    listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                        shakeOffset.animateTo(target, animationSpec = tween(42))
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_lock_overlay"),
        color = bgColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(lockAccent.copy(alpha = if (isDark) 0.22f else 0.14f))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    lockAccent.copy(alpha = 0.50f),
                                    lockAccent.copy(alpha = 0.14f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = lockAccent,
                        modifier = Modifier.size(56.dp),
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = if (isBangla) "লক করা" else "Locked",
                                tint = Color.White,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val lockTitle = if (isBangla) "হিসাব পাতি লক করা আছে" else "Hishab Pati is Locked"
                Text(
                    text = lockTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = bilingualFontFamily(lockTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (hasPin) {
                    val subtitle = if (wrongPinError) {
                        if (isBangla) "ভুল পিন, আবার চেষ্টা করুন" else "Incorrect PIN. Try again"
                    } else if (isDeviceSecure) {
                        if (isBangla) "ফিঙ্গারপ্রিন্ট বা ৪-ডিজিট পিন দিয়ে আনলক করুন" else "Use fingerprint or enter your 4-digit PIN"
                    } else {
                        if (isBangla) "আনলক করতে ৪-ডিজিট পিন দিন" else "Enter your 4-digit PIN to unlock"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                            color = if (wrongPinError) expenseColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.5.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    PinCodeSlotsIndicator(
                        pinInput = pinInput,
                        isError = wrongPinError,
                        showDigits = showDigits,
                        isBangla = isBangla,
                        isDark = isDark,
                        accentColor = lockAccent,
                        errorColor = expenseColor,
                        modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    PinShowDigitsTogglePill(
                        showDigits = showDigits,
                        isBangla = isBangla,
                        isDark = isDark,
                        accentColor = lockAccent,
                        onToggle = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showDigits = !showDigits
                        }
                    )

                    Spacer(modifier = Modifier.height(26.dp))

                    StructuredAppLockKeypad(
                        language = language,
                        isDark = isDark,
                        accentColor = lockAccent,
                        onDigit = ::handlePinDigit,
                        onBackspace = {
                            if (pinInput.isNotEmpty()) {
                                AppHaptics.performTap(view, hapticsEnabled)
                                pinInput = pinInput.dropLast(1)
                                wrongPinError = false
                            }
                        },
                        leadingAction = if (isDeviceSecure) {
                            {
                                val fpInteraction = remember { MutableInteractionSource() }
                                val fpPressed by fpInteraction.collectIsPressedAsState()
                                val fpScale by animateFloatAsState(
                                    targetValue = if (fpPressed) 0.93f else 1f,
                                    animationSpec = tween(90),
                                    label = "fp_key_scale"
                                )
                                val fpBase = BentoCardDefaults.containerColor(isDark, lockAccent, isRoyalIndigo)
                                val fpBg = lerp(fpBase, lockAccent, if (isDark) 0.18f else 0.08f)
                                Surface(
                                    onClick = {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        onPromptDeviceUnlock()
                                    },
                                    interactionSource = fpInteraction,
                                    shape = CircleShape,
                                    color = fpBg,
                                    border = BorderStroke(
                                        width = if (fpPressed) 1.15.dp else 0.9.dp,
                                        color = lockAccent.copy(alpha = if (isDark) 0.38f else 0.28f)
                                    ),
                                    modifier = Modifier
                                        .size(66.dp)
                                        .graphicsLayer {
                                            scaleX = fpScale
                                            scaleY = fpScale
                                        }
                                        .bentoCardDepth(
                                            shape = CircleShape,
                                            isDarkTheme = isDark,
                                            elevation = 2.0.dp,
                                            accentColor = lockAccent,
                                            isRoyalIndigo = isRoyalIndigo
                                        )
                                        .testTag("screen_lock_device_fallback_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = if (isBangla) "ফিঙ্গারপ্রিন্ট ব্যবহার করুন" else "Use Fingerprint",
                                            tint = if (isDark) lerp(lockAccent, Color.White, 0.35f) else lockAccent,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                }
                            }
                        } else null
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val forgotLabel = if (isBangla) "পিন ভুলে গেছেন?" else "Forgot PIN?"
                    TextButton(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            if (hasSecurityQuestions && securityQuestionIds.size >= 2) {
                                showForgotPinSheet = true
                            } else {
                                showNoQuestionsDialog = true
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("screen_lock_forgot_pin_button")
                    ) {
                        Text(
                            text = forgotLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = bilingualFontFamily(forgotLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (isDark) lerp(lockAccent, Color.White, 0.35f) else lockAccent
                            )
                        )
                    }
                } else {
                    val subtitle = if (isBangla) {
                        "চালিয়ে যেতে আপনার ডিভাইস স্ক্রিন লক ব্যবহার করুন"
                    } else {
                        "Unlock with your device screen lock to continue"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    val unlockCtaGradient = LocalPrimaryCtaGradient.current
                    Button(
                        onClick = onPromptDeviceUnlock,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(50))
                            .background(unlockCtaGradient)
                            .testTag("screen_lock_unlock_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            val unlockLabel = if (isBangla) "অ্যাপ আনলক করুন" else "Unlock App"
                            Text(
                                text = unlockLabel,
                                fontFamily = bilingualFontFamily(unlockLabel, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        val secCaption = if (isBangla) {
                            "বায়োমেট্রিক ও ডিভাইস লক দ্বারা সুরক্ষিত"
                        } else {
                            "Secured with Device Lock"
                        }
                        Text(
                            text = secCaption,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(secCaption, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            }

            // Forgot PIN Recovery Sheet Overlay
            if (showForgotPinSheet) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(8f)
                        .background(Color.Black.copy(alpha = if (isDark) 0.58f else 0.38f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showForgotPinSheet = false }
                )
            }
            AnimatedVisibility(
                visible = showForgotPinSheet,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .zIndex(9f)
            ) {
                ForgotPinRecoverySheet(
                    questionIds = securityQuestionIds,
                    language = language,
                    isDark = isDark,
                    hapticsEnabled = hapticsEnabled,
                    accentColor = lockAccent,
                    onVerifyAnswers = onVerifySecurityAnswers,
                    onResetPin = onResetPinWithSecurityQuestions,
                    onRecoverySuccess = {
                        showForgotPinSheet = false
                        pinInput = ""
                        wrongPinError = false
                        onUnlockSuccess()
                    },
                    onDismiss = { showForgotPinSheet = false }
                )
            }

            if (showNoQuestionsDialog) {
                val dlgTitle = if (isBangla) "নিরাপত্তা প্রশ্ন সেট করা নেই" else "Security Questions Not Set"
                val dlgBody = if (isDeviceSecure) {
                    if (isBangla) {
                        "পিন পুনরুদ্ধারের জন্য এখনো কোনো নিরাপত্তা প্রশ্ন সেট করা হয়নি। ফিঙ্গারপ্রিন্ট বা ডিভাইস লক দিয়ে আনলক করে অ্যাপ লক সেটিংস থেকে নিরাপত্তা প্রশ্ন সেট করুন।"
                    } else {
                        "No security questions have been set up yet. Unlock using your fingerprint or device lock, then configure Security Questions in App lock settings."
                    }
                } else {
                    if (isBangla) {
                        "পিন পুনরুদ্ধারের জন্য কোনো নিরাপত্তা প্রশ্ন সেট করা হয়নি। আনলক করার পর অ্যাপ লক সেটিংস থেকে নিরাপত্তা প্রশ্ন সেট করে রাখুন।"
                    } else {
                        "No security questions have been configured yet. After unlocking, you can add Security Questions in App lock settings for safe PIN recovery."
                    }
                }
                AlertDialog(
                    onDismissRequest = { showNoQuestionsDialog = false },
                    title = {
                        Text(
                            text = dlgTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(dlgTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    },
                    text = {
                        Text(
                            text = dlgBody,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = bilingualFontFamily(dlgBody, OutfitFontFamily)
                            )
                        )
                    },
                    confirmButton = {
                        if (isDeviceSecure) {
                            val useFpLabel = if (isBangla) "ফিঙ্গারপ্রিন্ট ব্যবহার করুন" else "Use Fingerprint"
                            TextButton(
                                onClick = {
                                    showNoQuestionsDialog = false
                                    onPromptDeviceUnlock()
                                }
                            ) {
                                Text(
                                    text = useFpLabel,
                                    fontFamily = bilingualFontFamily(useFpLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            val okLabel = if (isBangla) "ঠিক আছে" else "OK"
                            TextButton(onClick = { showNoQuestionsDialog = false }) {
                                Text(
                                    text = okLabel,
                                    fontFamily = bilingualFontFamily(okLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
                    dismissButton = if (isDeviceSecure) {
                        {
                            val closeLabel = if (isBangla) "বন্ধ করুন" else "Close"
                            TextButton(onClick = { showNoQuestionsDialog = false }) {
                                Text(
                                    text = closeLabel,
                                    fontFamily = bilingualFontFamily(closeLabel, OutfitFontFamily)
                                )
                            }
                        }
                    } else null
                )
            }
        }
    }
}
