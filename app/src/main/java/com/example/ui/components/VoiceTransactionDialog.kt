package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.getPrimaryCtaGradientColors
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticTransferColor
import com.example.ui.util.CategoryOrderingUtil
import com.example.ui.util.DateFormatter
import com.example.voice.ParsedVoiceTransaction
import com.example.voice.VoiceInputController
import com.example.voice.VoiceLocaleOption
import com.example.voice.VoiceTransactionParser
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTransactionDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSpeechRecognized: ((String) -> Unit)? = null,
    onApplyDraftToForm: ((ParsedVoiceTransaction) -> Unit)? = null,
    onSavedTransaction: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()
    val vmParsedResult by viewModel.voiceParsedResult.collectAsState()

    val appLanguage = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = appLanguage == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"

    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val themeColorOption = LocalThemeColorOption.current
    val isRoyalIndigo = themeColorOption.isRoyalIndigoSignature()
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryGradientColors = remember(themeColorOption) {
        getPrimaryCtaGradientColors(themeColorOption)
    }

    val expenseAccent = semanticExpenseColor(isDark)
    val incomeAccent = semanticIncomeColor(isDark)
    val transferAccent = semanticTransferColor(isDark)

    // Liquid Glass surface tokens harmonized with active theme and Light/Dark mode
    val glassContainerColor = if (isDark) {
        lerp(Color(0xFF101827), primaryColor, if (isRoyalIndigo) 0.12f else 0.10f).copy(alpha = 0.96f)
    } else {
        lerp(Color.White, primaryColor, if (isRoyalIndigo) 0.025f else 0.03f).copy(alpha = 0.96f)
    }
    val glassBorderBrush = remember(isDark, primaryColor) {
        Brush.verticalGradient(
            if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    primaryColor.copy(alpha = 0.22f),
                    Color.Black.copy(alpha = 0.30f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    primaryColor.copy(alpha = 0.18f),
                    Color(0x160F172A)
                )
            }
        )
    }
    val insetGlassBg = if (isDark) {
        Color.White.copy(alpha = 0.055f)
    } else {
        lerp(Color(0xFFF8FAFC), primaryColor, 0.045f).copy(alpha = 0.88f)
    }
    val insetGlassBorderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        primaryColor.copy(alpha = 0.14f)
    }

    val defaultWalletId = remember(accounts, extendedSettings.defaultWalletId) {
        com.example.data.local.UserSettingsPreferences.resolveDefaultWallet(
            accounts,
            extendedSettings.defaultWalletId
        )?.id ?: accounts.firstOrNull()?.id ?: ""
    }

    val controller = remember {
        VoiceInputController(
            initialBanglaUi = isBangla,
            initialParsedResult = vmParsedResult
        )
    }
    LaunchedEffect(isBangla) {
        controller.setBanglaUi(isBangla)
    }

    val uiState by controller.state.collectAsState()

    // Review Transaction state (never saves automatically)
    var reviewParsed by remember { mutableStateOf<ParsedVoiceTransaction?>(vmParsedResult) }
    var editableTranscript by remember { mutableStateOf(vmParsedResult?.rawText ?: "") }
    var draftType by remember { mutableStateOf(vmParsedResult?.type ?: TransactionType.EXPENSE) }
    var draftAmountText by remember {
        mutableStateOf(
            vmParsedResult?.let {
                if (it.hasConfidentAmount && it.amount > 0.0) {
                    if (it.amount % 1.0 == 0.0) it.amount.toLong().toString()
                    else String.format(Locale.US, "%.2f", it.amount)
                } else ""
            } ?: ""
        )
    }
    var draftTitle by remember {
        mutableStateOf(
            vmParsedResult?.let { if (it.hasConfidentDescription) it.description else "" } ?: ""
        )
    }
    var draftCategory by remember {
        mutableStateOf(
            vmParsedResult?.let { if (it.hasConfidentCategory) it.categoryName else "" } ?: ""
        )
    }
    var draftSubcategory by remember {
        mutableStateOf(
            vmParsedResult?.let { if (it.hasConfidentCategory) it.subcategoryName else "" } ?: ""
        )
    }
    var draftAccountId by remember {
        mutableStateOf(
            vmParsedResult?.matchedAccountId ?: defaultWalletId
        )
    }
    var draftToAccountId by remember {
        mutableStateOf(
            vmParsedResult?.matchedToAccountId
                ?: accounts.firstOrNull { it.id != (vmParsedResult?.matchedAccountId ?: defaultWalletId) }?.id
                ?: ""
        )
    }
    var draftDateMillis by remember {
        mutableLongStateOf(vmParsedResult?.dateMillis ?: System.currentTimeMillis())
    }
    var showReviewDatePicker by remember { mutableStateOf(false) }
    var showReviewCalculatorDialog by remember { mutableStateOf(false) }
    var reviewCalcExpression by remember { mutableStateOf(draftAmountText) }
    var expandedReviewCategoryId by remember { mutableStateOf<String?>(null) }
    var reviewValidationError by remember { mutableStateOf<String?>(null) }

    fun populateReviewFromParsed(parsed: ParsedVoiceTransaction) {
        reviewParsed = parsed
        editableTranscript = parsed.rawText
        draftType = parsed.type
        draftAmountText = if (parsed.hasConfidentAmount && parsed.amount > 0.0) {
            if (parsed.amount % 1.0 == 0.0) parsed.amount.toLong().toString()
            else String.format(Locale.US, "%.2f", parsed.amount)
        } else {
            ""
        }
        reviewCalcExpression = draftAmountText
        draftTitle = if (parsed.hasConfidentDescription) parsed.description else ""
        draftCategory = if (parsed.hasConfidentCategory) parsed.categoryName else ""
        draftSubcategory = if (parsed.hasConfidentCategory) {
            parsed.subcategoryName
        } else {
            ""
        }
        expandedReviewCategoryId = null
        if (parsed.hasConfidentAccount && parsed.matchedAccountId != null) {
            draftAccountId = parsed.matchedAccountId
        } else if (draftAccountId.isBlank()) {
            draftAccountId = defaultWalletId
        }
        if (parsed.matchedToAccountId != null) {
            draftToAccountId = parsed.matchedToAccountId
        } else if (draftToAccountId.isBlank() || draftToAccountId == draftAccountId) {
            draftToAccountId = accounts.firstOrNull { it.id != draftAccountId }?.id ?: ""
        }
        draftDateMillis = parsed.dateMillis ?: System.currentTimeMillis()
        reviewValidationError = null
    }

    val speechRecognizerRef = remember { mutableStateOf<SpeechRecognizer?>(null) }
    var recognizerNeedsRecreate by remember { mutableStateOf(false) }
    var hasAutoFallenBackForAttempt by remember { mutableStateOf(false) }
    val isDialogDisposed = remember { AtomicBoolean(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val activeToastRef = remember { mutableStateOf<Toast?>(null) }

    fun runOnMain(action: () -> Unit) {
        if (isDialogDisposed.get()) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            try {
                action()
            } catch (e: Exception) {
                Log.w(VoiceInputController.TAG, "Main thread voice action failed safely", e)
            }
        } else {
            mainHandler.post {
                if (!isDialogDisposed.get()) {
                    try {
                        action()
                    } catch (e: Exception) {
                        Log.w(VoiceInputController.TAG, "Posted voice action failed safely", e)
                    }
                }
            }
        }
    }

    fun showVoiceToast(message: String) {
        if (message.isBlank()) return
        runOnMain {
            try {
                activeToastRef.value?.cancel()
                val toast = Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT)
                activeToastRef.value = toast
                toast.show()
            } catch (_: Exception) {
            }
        }
    }

    fun releaseSpeechRecognizer() {
        val current = speechRecognizerRef.value
        speechRecognizerRef.value = null
        recognizerNeedsRecreate = false
        if (current != null) {
            try {
                current.stopListening()
            } catch (_: Exception) {
            }
            try {
                current.cancel()
            } catch (_: Exception) {
            }
            try {
                current.destroy()
            } catch (_: Exception) {
            }
        }
    }

    val currentAccounts by androidx.compose.runtime.rememberUpdatedState(accounts)
    val currentCategories by androidx.compose.runtime.rememberUpdatedState(categories)
    val currentSubcategories by androidx.compose.runtime.rememberUpdatedState(subcategories)

    fun onCompleteVoiceInputClicked() {
        releaseSpeechRecognizer()
        val parsed = controller.completeVoiceInput(currentAccounts, currentCategories, currentSubcategories) ?: return
        viewModel.processVoiceInput(parsed.rawText)
        populateReviewFromParsed(parsed)
    }

    val googleSpeechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (isDialogDisposed.get()) return@rememberLauncherForActivityResult
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val bestMatch = VoiceInputController.extractBestCandidateFromIntent(result.data)
                Log.d(
                    VoiceInputController.TAG,
                    "googleSpeechIntentLauncher RESULT_OK: hasMatch=${bestMatch.isNotBlank()}, length=${bestMatch.length}"
                )
                releaseSpeechRecognizer()
                val autoParsed = controller.onFinalTextCaptured(
                    finalSegment = bestMatch,
                    autoCompleteToReview = true,
                    accounts = currentAccounts,
                    categories = currentCategories,
                    subcategories = currentSubcategories
                )
                if (autoParsed != null) {
                    runOnMain {
                        viewModel.processVoiceInput(autoParsed.rawText)
                        populateReviewFromParsed(autoParsed)
                    }
                }
            }
            RecognizerIntent.RESULT_NO_MATCH -> {
                Log.w(VoiceInputController.TAG, "googleSpeechIntentLauncher RESULT_NO_MATCH")
                val autoParsed = controller.onError(
                    errorCode = SpeechRecognizer.ERROR_NO_MATCH,
                    autoCompleteToReview = true,
                    accounts = currentAccounts,
                    categories = currentCategories,
                    subcategories = currentSubcategories
                )
                if (autoParsed != null) {
                    runOnMain {
                        viewModel.processVoiceInput(autoParsed.rawText)
                        populateReviewFromParsed(autoParsed)
                    }
                }
            }
            RecognizerIntent.RESULT_NETWORK_ERROR -> {
                Log.w(VoiceInputController.TAG, "googleSpeechIntentLauncher RESULT_NETWORK_ERROR")
                controller.onError(SpeechRecognizer.ERROR_NETWORK)
            }
            RecognizerIntent.RESULT_AUDIO_ERROR -> {
                Log.w(VoiceInputController.TAG, "googleSpeechIntentLauncher RESULT_AUDIO_ERROR")
                controller.onError(SpeechRecognizer.ERROR_AUDIO)
            }
            RecognizerIntent.RESULT_SERVER_ERROR -> {
                Log.w(VoiceInputController.TAG, "googleSpeechIntentLauncher RESULT_SERVER_ERROR")
                controller.onError(SpeechRecognizer.ERROR_SERVER)
            }
            RecognizerIntent.RESULT_CLIENT_ERROR -> {
                Log.w(VoiceInputController.TAG, "googleSpeechIntentLauncher RESULT_CLIENT_ERROR")
                controller.onError(SpeechRecognizer.ERROR_CLIENT)
            }
            else -> {
                Log.d(
                    VoiceInputController.TAG,
                    "googleSpeechIntentLauncher cancelled: resultCode=${result.resultCode}"
                )
                controller.onSystemRecognizerCancelled()
            }
        }
    }

    fun launchGoogleSpeechDialog(
        languageTag: String = controller.state.value.selectedLocale.languageTag,
        isAutoFallback: Boolean = false
    ) {
        if (isDialogDisposed.get()) return
        releaseSpeechRecognizer()

        if (!VoiceInputController.isActivityRecognizerAvailable(context)) {
            controller.checkServiceAvailability(false)
            showVoiceToast(
                if (isBangla) {
                    "এই ডিভাইসে গুগল স্পিচ রিকগনিশন ইনস্টল করা নেই। নিচে টাইপ করে লিখুন।"
                } else {
                    "Speech recognition is not installed on this device. You can type below."
                }
            )
            return
        }

        val currentLocale = controller.state.value.selectedLocale
        val isBanglaLocale = currentLocale == VoiceLocaleOption.BANGLA ||
            languageTag.startsWith("bn", ignoreCase = true)
        controller.onSystemRecognizerLaunching(currentLocale, isFallback = isAutoFallback)

        val promptText = if (isBangla || isBanglaLocale) {
            "আপনার লেনদেনের কথা বলুন (যেমন: বিকাশে ৫০০ টাকা বাজার)"
        } else {
            "Speak your transaction (e.g., 500 on groceries with cash)"
        }

        try {
            val intent = VoiceInputController.buildRecognizerIntent(
                languageTag = languageTag,
                callingPackage = context.packageName,
                useFallbackLocale = false
            ).apply {
                putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
            }
            googleSpeechIntentLauncher.launch(intent)
        } catch (primaryEx: Exception) {
            Log.w(VoiceInputController.TAG, "Primary RecognizerIntent launch failed, trying fallback locale", primaryEx)
            try {
                val fallbackIntent = VoiceInputController.buildRecognizerIntent(
                    languageTag = languageTag,
                    callingPackage = context.packageName,
                    useFallbackLocale = true
                ).apply {
                    putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
                }
                googleSpeechIntentLauncher.launch(fallbackIntent)
            } catch (fallbackEx: ActivityNotFoundException) {
                Log.e(VoiceInputController.TAG, "No activity available for ACTION_RECOGNIZE_SPEECH", fallbackEx)
                controller.checkServiceAvailability(false)
            } catch (fallbackEx: Exception) {
                Log.e(VoiceInputController.TAG, "Fallback RecognizerIntent launch failed", fallbackEx)
                controller.checkServiceAvailability(false)
            }
        }
    }

    val recognitionListener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isDialogDisposed.get()) return
                Log.d(VoiceInputController.TAG, "Listener.onReadyForSpeech")
                controller.onReadyForSpeech()
            }

            override fun onBeginningOfSpeech() {
                if (isDialogDisposed.get()) return
                Log.d(VoiceInputController.TAG, "Listener.onBeginningOfSpeech")
                controller.onBeginningOfSpeech()
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (isDialogDisposed.get()) return
                Log.d(VoiceInputController.TAG, "Listener.onEndOfSpeech")
                controller.onEndOfSpeech()
            }

            override fun onError(error: Int) {
                if (isDialogDisposed.get()) return
                Log.w(VoiceInputController.TAG, "Listener.onError: $error (${VoiceInputController.getErrorCodeName(error)})")

                val currentState = controller.state.value
                if (
                    !currentState.hasUsableText &&
                    !hasAutoFallenBackForAttempt &&
                    VoiceInputController.shouldAutoFallbackToSystemRecognizer(error) &&
                    VoiceInputController.isActivityRecognizerAvailable(context)
                ) {
                    hasAutoFallenBackForAttempt = true
                    Log.i(
                        VoiceInputController.TAG,
                        "Auto-falling back to system RecognizerIntent after in-app error=$error"
                    )
                    runOnMain {
                        launchGoogleSpeechDialog(
                            languageTag = controller.state.value.selectedLocale.languageTag,
                            isAutoFallback = true
                        )
                    }
                    return
                }

                if (
                    error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                    error == SpeechRecognizer.ERROR_SERVER ||
                    error == VoiceInputController.ERROR_SERVER_DISCONNECTED ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == VoiceInputController.ERROR_LANGUAGE_NOT_SUPPORTED ||
                    error == VoiceInputController.ERROR_LANGUAGE_UNAVAILABLE
                ) {
                    recognizerNeedsRecreate = true
                }

                // If partial speech already captured usable text before trailing silence timeout/no-match,
                // transition automatically to Review Transaction immediately.
                val autoParsed = controller.onError(
                    errorCode = error,
                    autoCompleteToReview = true,
                    accounts = currentAccounts,
                    categories = currentCategories,
                    subcategories = currentSubcategories
                )
                if (autoParsed != null) {
                    runOnMain {
                        releaseSpeechRecognizer()
                        viewModel.processVoiceInput(autoParsed.rawText)
                        populateReviewFromParsed(autoParsed)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (isDialogDisposed.get()) return
                Log.d(VoiceInputController.TAG, "Listener.onResults received")
                val autoParsed = controller.onResults(
                    resultsBundle = results,
                    autoCompleteToReview = true,
                    accounts = currentAccounts,
                    categories = currentCategories,
                    subcategories = currentSubcategories
                )
                if (autoParsed != null) {
                    runOnMain {
                        releaseSpeechRecognizer()
                        viewModel.processVoiceInput(autoParsed.rawText)
                        populateReviewFromParsed(autoParsed)
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isDialogDisposed.get()) return
                Log.d(VoiceInputController.TAG, "Listener.onPartialResults received")
                controller.onPartialResults(partialResults)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
    }

    fun getOrCreateSpeechRecognizer(): SpeechRecognizer? {
        val defaultAvailable = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
        val resolvedComponent = VoiceInputController.resolveRecognitionServiceComponent(context)
        if (!defaultAvailable && resolvedComponent == null) {
            return null
        }
        val existing = speechRecognizerRef.value
        if (existing != null && !recognizerNeedsRecreate) {
            return existing
        }
        releaseSpeechRecognizer()
        return try {
            val recognizer = when {
                defaultAvailable -> {
                    try {
                        SpeechRecognizer.createSpeechRecognizer(context)
                    } catch (e: Exception) {
                        Log.w(VoiceInputController.TAG, "Default SpeechRecognizer failed, trying resolved component", e)
                        resolvedComponent?.let { SpeechRecognizer.createSpeechRecognizer(context, it) }
                    }
                }
                resolvedComponent != null -> {
                    SpeechRecognizer.createSpeechRecognizer(context, resolvedComponent)
                }
                else -> null
            }
            recognizer?.also { created ->
                created.setRecognitionListener(recognitionListener)
                speechRecognizerRef.value = created
                recognizerNeedsRecreate = false
            }
        } catch (e: Exception) {
            Log.e(VoiceInputController.TAG, "Failed to create SpeechRecognizer", e)
            speechRecognizerRef.value = null
            null
        }
    }

    fun stopSpeechListening() {
        runOnMain {
            try {
                speechRecognizerRef.value?.stopListening()
            } catch (_: Exception) {
            }
            controller.onEndOfSpeech()
        }
    }

    fun startSpeechListening(
        languageTag: String = controller.state.value.selectedLocale.languageTag,
        isRetry: Boolean = false
    ) {
        if (isDialogDisposed.get()) return
        hasAutoFallenBackForAttempt = false

        val hasPerm = VoiceInputController.hasRecordAudioPermission(context)
        val serviceAvailable = VoiceInputController.isSpeechServiceAvailable(context)

        val canProceed = if (isRetry) {
            controller.retry(hasPerm, serviceAvailable)
        } else {
            controller.onStartListeningRequested(hasPerm, serviceAvailable)
        }
        if (!canProceed) {
            if (!serviceAvailable) {
                showVoiceToast(
                    if (isBangla) {
                        "এই ডিভাইসে স্পিচ রিকগনিশন ইনস্টল নেই। নিচে টাইপ করে লিখুন।"
                    } else {
                        "Speech recognition is not installed on this device. Type below."
                    }
                )
            }
            return
        }

        val directAvailable = VoiceInputController.isDirectRecognizerAvailable(context)
        if (!directAvailable) {
            launchGoogleSpeechDialog(languageTag, isAutoFallback = false)
            return
        }

        runOnMain {
            val recognizer = getOrCreateSpeechRecognizer()
            if (recognizer != null) {
                try {
                    val intent = VoiceInputController.buildRecognizerIntent(
                        languageTag = languageTag,
                        callingPackage = context.packageName,
                        useFallbackLocale = false
                    )
                    recognizer.startListening(intent)
                } catch (e: Exception) {
                    Log.w(VoiceInputController.TAG, "startListening failed, falling back to Google Speech Dialog", e)
                    hasAutoFallenBackForAttempt = true
                    releaseSpeechRecognizer()
                    launchGoogleSpeechDialog(languageTag, isAutoFallback = true)
                }
            } else {
                hasAutoFallenBackForAttempt = true
                launchGoogleSpeechDialog(languageTag, isAutoFallback = true)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isDialogDisposed.get()) return@rememberLauncherForActivityResult
        controller.onPermissionResult(isGranted)
        if (isGranted) {
            startSpeechListening(controller.state.value.selectedLocale.languageTag)
        }
    }

    fun onMicrophoneButtonClicked() {
        if (uiState.isListening) {
            stopSpeechListening()
            return
        }
        val hasPerm = VoiceInputController.hasRecordAudioPermission(context)
        if (!hasPerm) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            val isRetryingFromError = uiState.errorMessage != null || uiState.lastErrorCode != null
            if (isRetryingFromError) {
                recognizerNeedsRecreate = true
            }
            startSpeechListening(uiState.selectedLocale.languageTag, isRetry = isRetryingFromError)
        }
    }

    fun handleTryAgainFromReview() {
        viewModel.voiceParsedResult.value = null
        controller.backToVoiceInput(clearText = true)
        val hasPerm = VoiceInputController.hasRecordAudioPermission(context)
        if (hasPerm && VoiceInputController.isSpeechServiceAvailable(context)) {
            startSpeechListening(uiState.selectedLocale.languageTag)
        }
    }

    DisposableEffect(context) {
        onDispose {
            isDialogDisposed.set(true)
            mainHandler.removeCallbacksAndMessages(null)
            try {
                activeToastRef.value?.cancel()
            } catch (_: Exception) {
            }
            activeToastRef.value = null
            releaseSpeechRecognizer()
        }
    }

    LaunchedEffect(Unit) {
        val serviceAvailable = VoiceInputController.isSpeechServiceAvailable(context)
        controller.checkServiceAvailability(serviceAvailable)
        if (!uiState.isReviewMode && serviceAvailable) {
            val hasPerm = VoiceInputController.hasRecordAudioPermission(context)
            if (hasPerm) {
                controller.onPermissionResult(true)
            }
        }
    }

    Dialog(
        onDismissRequest = {
            releaseSpeechRecognizer()
            viewModel.voiceParsedResult.value = null
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 480.dp)
                .imePadding()
                .padding(vertical = 12.dp)
                .testTag("voice_transaction_dialog"),
            shape = RoundedCornerShape(30.dp),
            color = glassContainerColor,
            border = BorderStroke(1.1.dp, glassBorderBrush),
            shadowElevation = if (isDark) 12.dp else 14.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Sleek Header Row
                val headerTitle = if (uiState.isReviewMode) {
                    if (isBangla) "লেনদেন যাচাই করুন" else "Review Transaction"
                } else {
                    if (isBangla) "ভয়েস এন্ট্রি" else "Voice Entry"
                }
                val headerSubtitle = if (uiState.isReviewMode) {
                    if (isBangla) "তথ্য মিলিয়ে সেভ করুন" else "Verify extracted details & save"
                } else {
                    if (isBangla) "বাংলা, ইংরেজি বা বাংলিশে বলুন" else "Speak in Bangla, English or Banglish"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            primaryColor.copy(alpha = if (isDark) 0.28f else 0.14f),
                                            primaryGradientColors.last().copy(alpha = if (isDark) 0.18f else 0.08f)
                                        )
                                    )
                                )
                                .border(1.dp, primaryColor.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.isReviewMode) Icons.Default.CheckCircle else Icons.Default.Mic,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("voice_dialog_title")
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(headerSubtitle, OutfitFontFamily),
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                releaseSpeechRecognizer()
                                viewModel.voiceParsedResult.value = null
                                onDismiss()
                            }
                            .testTag("voice_dialog_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(insetGlassBg)
                                .border(1.dp, insetGlassBorderColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = uiState.isReviewMode,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                    },
                    label = "voice_review_transition"
                ) { isReviewMode ->
                    if (!isReviewMode) {
                        // =========================================================================
                        // VOICE INPUT CAPTURE (MINIMAL LIQUID GLASS)
                        // =========================================================================
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Language Toggle Pill: বাংলা (BD) | English
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = insetGlassBg,
                                border = BorderStroke(1.dp, insetGlassBorderColor),
                                modifier = Modifier.testTag("voice_language_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VoiceLocaleOption.entries.forEach { localeOption ->
                                        val isSelected = uiState.selectedLocale == localeOption
                                        val localeLabel = if (isBangla) localeOption.labelBn else localeOption.labelEn
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isSelected) primaryColor else Color.Transparent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    val wasListening = uiState.isListening
                                                    hasAutoFallenBackForAttempt = false
                                                    if (wasListening) {
                                                        releaseSpeechRecognizer()
                                                        controller.onEndOfSpeech()
                                                    }
                                                    controller.selectLocale(localeOption)
                                                    if (wasListening) {
                                                        startSpeechListening(localeOption.languageTag)
                                                    }
                                                }
                                                .testTag("voice_lang_${localeOption.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = localeLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(localeLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Clean Sleek Liquid Glass Microphone Button (No outer shadow or halo ring)
                            val infiniteTransition = rememberInfiniteTransition(label = "voice_mic_pulse")
                            val pulseScale by infiniteTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = if (uiState.isListening) 1.06f else 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(820, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "voice_pulse_scale"
                            )

                            val showErrorIcon = !uiState.isListening && uiState.errorMessage != null && !uiState.hasUsableText

                            Surface(
                                modifier = Modifier
                                    .size(78.dp)
                                    .scale(if (uiState.isListening) pulseScale else 1f)
                                    .clip(CircleShape)
                                    .clickable { onMicrophoneButtonClicked() }
                                    .testTag("voice_mic_button"),
                                shape = CircleShape,
                                color = Color.Transparent,
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(
                                            brush = when {
                                                uiState.isListening -> Brush.linearGradient(primaryGradientColors)
                                                showErrorIcon -> Brush.linearGradient(
                                                    listOf(
                                                        expenseAccent.copy(alpha = 0.16f),
                                                        expenseAccent.copy(alpha = 0.10f)
                                                    )
                                                )
                                                else -> Brush.linearGradient(
                                                    listOf(
                                                        primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                                        primaryGradientColors.last().copy(alpha = if (isDark) 0.16f else 0.08f)
                                                    )
                                                )
                                            },
                                            shape = CircleShape
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                uiState.isListening -> Color.White.copy(alpha = 0.28f)
                                                showErrorIcon -> expenseAccent.copy(alpha = 0.35f)
                                                else -> primaryColor.copy(alpha = 0.28f)
                                            },
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            uiState.isPermissionDenied -> Icons.Default.MicOff
                                            showErrorIcon -> Icons.Default.Refresh
                                            else -> Icons.Default.Mic
                                        },
                                        contentDescription = if (uiState.isListening) {
                                            if (isBangla) "শোনা থামান" else "Stop Listening"
                                        } else {
                                            if (isBangla) "মাইকে ট্যাপ করে কথা বলুন" else "Tap microphone to speak"
                                        },
                                        tint = when {
                                            uiState.isListening -> Color.White
                                            showErrorIcon -> expenseAccent
                                            else -> primaryColor
                                        },
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val statusText = when {
                                uiState.isSystemDialogLaunching && uiState.statusNotice != null -> uiState.statusNotice!!
                                uiState.isListening -> {
                                    if (uiState.selectedLocale == VoiceLocaleOption.BANGLA) {
                                        "শুনছি (বাংলা BD)... এখন বলুন"
                                    } else {
                                        "Listening (English)... speak now"
                                    }
                                }
                                uiState.errorMessage != null -> uiState.errorMessage!!
                                uiState.hasUsableText -> {
                                    if (isBangla) "কথা শনাক্ত হয়েছে! যাচাই করতে নিচে ট্যাপ করুন।"
                                    else "Speech captured! Tap below to review."
                                }
                                uiState.statusNotice != null -> uiState.statusNotice!!
                                else -> {
                                    if (isBangla) "মাইকে ট্যাপ করে কথা বলুন"
                                    else "Tap microphone to speak"
                                }
                            }

                            val statusColor = when {
                                uiState.isSystemDialogLaunching -> primaryColor
                                uiState.isListening -> MaterialTheme.colorScheme.onSurface
                                uiState.errorMessage != null -> expenseAccent
                                uiState.hasUsableText -> incomeAccent
                                uiState.statusNotice != null -> primaryColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(statusText, OutfitFontFamily),
                                    fontWeight = if (uiState.isListening || uiState.hasUsableText) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = statusColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .testTag("voice_listening_status")
                            )

                            if (uiState.isPermissionDenied) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val permLabel = if (isBangla) "পারমিশন দিন ও আবার চেষ্টা করুন" else "Grant Permission & Retry"
                                OutlinedButton(
                                    onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("voice_retry_permission_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = permLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(permLabel, OutfitFontFamily)
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else if (!uiState.isListening && uiState.errorMessage != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val retryLabel = if (isBangla) "আবার চেষ্টা করুন" else "Retry Voice Input"
                                OutlinedButton(
                                    onClick = {
                                        val hasPerm = VoiceInputController.hasRecordAudioPermission(context)
                                        if (!hasPerm) {
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            recognizerNeedsRecreate = true
                                            startSpeechListening(uiState.selectedLocale.languageTag, isRetry = true)
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("voice_retry_recognition_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = retryLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(retryLabel, OutfitFontFamily)
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Frosted Speech / Manual Transcript Glass Box
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_captured_text_card"),
                                shape = RoundedCornerShape(18.dp),
                                color = if (uiState.hasUsableText) {
                                    primaryColor.copy(alpha = if (isDark) 0.14f else 0.07f)
                                } else {
                                    insetGlassBg
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.hasUsableText) primaryColor.copy(alpha = 0.32f) else insetGlassBorderColor
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val speechLabel = if (isBangla) "শনাক্তকৃত কথা" else "Recognized Speech"
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (uiState.hasUsableText) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = incomeAccent,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = speechLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(speechLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (uiState.recognizedText.isNotEmpty()) {
                                            val clearLabel = if (isBangla) "মুছুন" else "Clear"
                                            Text(
                                                text = clearLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(clearLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = primaryColor,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { controller.clearRecognizedText() }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    .testTag("voice_clear_text_button")
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val placeholderText = if (isBangla) {
                                        "বলুন বা লিখুন: যেমন \"বিকাশে ৫০০ টাকা ওষুধ\""
                                    } else {
                                        "Speak or type: e.g. \"1000 on medicine with cash\""
                                    }
                                    OutlinedTextField(
                                        value = uiState.recognizedText,
                                        onValueChange = { updated -> controller.updateRecognizedText(updated) },
                                        placeholder = {
                                            Text(
                                                text = placeholderText,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = bilingualFontFamily(placeholderText, OutfitFontFamily)
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("voice_captured_text_input"),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(uiState.recognizedText, OutfitFontFamily),
                                            fontWeight = FontWeight.Medium
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = primaryColor.copy(alpha = 0.65f),
                                            unfocusedBorderColor = insetGlassBorderColor,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent
                                        ),
                                        maxLines = 3,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Subtle concise example hint
                            val exampleHint = if (isBangla) {
                                "উদাহরণ: \"বিকাশে ৫০০ টাকা বাজার\" • \"বেতন ৫০০০০ ব্যাংকে\""
                            } else {
                                "Try: \"500 on groceries with cash\" • \"nagad e 250 tk lunch\""
                            }
                            Text(
                                text = exampleHint,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(exampleHint, OutfitFontFamily)
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Manual Review CTA (auto-navigates automatically on voice completion; used if user types or edits)
                            val reviewCtaLabel = if (isBangla) "পর্যালোচনা করুন" else "Review Transaction"
                            Button(
                                onClick = { onCompleteVoiceInputClicked() },
                                enabled = uiState.canCompleteVoiceInput,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .testTag("complete_voice_input_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = insetGlassBg,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = reviewCtaLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = bilingualFontFamily(reviewCtaLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 20.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Secondary Actions Row: Google Speech + Cancel
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val googleSpeechLabel = if (isBangla) "গুগল স্পিচ" else "Google Speech"
                                OutlinedButton(
                                    onClick = { launchGoogleSpeechDialog(uiState.selectedLocale.languageTag) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, insetGlassBorderColor),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("use_google_speech_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = googleSpeechLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(googleSpeechLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 18.sp
                                        ),
                                        color = primaryColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val cancelLabel = if (isBangla) "বাতিল" else "Cancel"
                                TextButton(
                                    onClick = {
                                        releaseSpeechRecognizer()
                                        viewModel.voiceParsedResult.value = null
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("voice_cancel_button")
                                ) {
                                    Text(
                                        text = cancelLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(cancelLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    } else {
                        // =========================================================================
                        // REVIEW TRANSACTION VIEW (SLEEK MINIMAL LIQUID GLASS + FULL-WIDTH CTA)
                        // =========================================================================
                        val currentParsed = reviewParsed ?: uiState.parsedTransaction
                        val amountDouble = VoiceTransactionParser.parseAmountText(draftAmountText)
                        val isAmountUnclear = amountDouble <= 0.0
                        val activeTypeColor = when (draftType) {
                            TransactionType.INCOME -> incomeAccent
                            TransactionType.TRANSFER -> transferAccent
                            else -> expenseAccent
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 1. Sleek Heard Transcript Strip (Editable + Try Again)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_review_transcript_card"),
                                shape = RoundedCornerShape(18.dp),
                                color = insetGlassBg,
                                border = BorderStroke(1.dp, insetGlassBorderColor)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val heardLabel = if (isBangla) "শোনা হয়েছে" else "Recognized Speech"
                                        Text(
                                            text = heardLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(heardLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val tryAgainLabel = if (isBangla) "আবার বলুন" else "Try Again"
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = primaryColor.copy(alpha = if (isDark) 0.18f else 0.10f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { handleTryAgainFromReview() }
                                                .testTag("voice_try_again_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Mic,
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = tryAgainLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = bilingualFontFamily(tryAgainLabel, OutfitFontFamily),
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = primaryColor,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val transcriptPlaceholder = if (isBangla) "যেমন: ১০ টাকা লাঞ্চ" else "e.g., 10 taka lunch"
                                    OutlinedTextField(
                                        value = editableTranscript,
                                        onValueChange = { newText ->
                                            editableTranscript = newText
                                            controller.updateRecognizedText(newText)
                                            val reparsed = VoiceTransactionParser.parse(
                                                newText,
                                                accounts,
                                                categories,
                                                subcategories = subcategories
                                            )
                                            reviewParsed = reparsed
                                            if (reparsed.hasConfidentAmount && reparsed.amount > 0.0) {
                                                draftAmountText = if (reparsed.amount % 1.0 == 0.0) {
                                                    reparsed.amount.toLong().toString()
                                                } else {
                                                    String.format(Locale.US, "%.2f", reparsed.amount)
                                                }
                                                reviewCalcExpression = draftAmountText
                                            }
                                            if (reparsed.hasConfidentDescription) {
                                                draftTitle = reparsed.description
                                            }
                                            if (reparsed.hasConfidentCategory) {
                                                draftCategory = reparsed.categoryName
                                                draftSubcategory = reparsed.subcategoryName.ifBlank { "General" }
                                            }
                                            if (reparsed.hasConfidentAccount && reparsed.matchedAccountId != null) {
                                                draftAccountId = reparsed.matchedAccountId
                                            }
                                            if (reparsed.matchedToAccountId != null) {
                                                draftToAccountId = reparsed.matchedToAccountId
                                            }
                                            if (reparsed.hasConfidentDate && reparsed.dateMillis != null) {
                                                draftDateMillis = reparsed.dateMillis
                                            }
                                            draftType = reparsed.type
                                        },
                                        placeholder = {
                                            Text(
                                                text = transcriptPlaceholder,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = bilingualFontFamily(transcriptPlaceholder, OutfitFontFamily)
                                                )
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(editableTranscript, OutfitFontFamily),
                                            fontWeight = FontWeight.Medium
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = primaryColor.copy(alpha = 0.6f),
                                            unfocusedBorderColor = insetGlassBorderColor,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("voice_recognized_text_input"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }

                            // Warning banner only when amount is unclear or 0
                            if (isAmountUnclear || currentParsed?.hasConfidentAmount != true) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val warningText = if (isBangla) {
                                    "টাকার পরিমাণ নিশ্চিত বোঝা যায়নি — নিচে ট্যাপ করে লিখুন বা আবার বলুন।"
                                } else {
                                    "Amount wasn't clear — tap Amount below to calculate or tap Try Again."
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voice_unclear_speech_banner"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = expenseAccent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, expenseAccent.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = expenseAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = warningText,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(warningText, OutfitFontFamily),
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = expenseAccent
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 2. Semantic Transaction Type Segmented 3D Capsule
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(segmentedTrackBackground(isDark), RoundedCornerShape(16.dp))
                                    .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(16.dp))
                                    .padding(4.dp)
                            ) {
                                val tabWidth = maxWidth / 3f
                                val activeIndex = when (draftType) {
                                    TransactionType.EXPENSE -> 0
                                    TransactionType.INCOME -> 1
                                    TransactionType.TRANSFER -> 2
                                    else -> 0
                                }
                                val indicatorOffsetX by animateDpAsState(
                                    targetValue = tabWidth * activeIndex.toFloat(),
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "voice_review_type_pill_offset"
                                )
                                val activePillColor by animateColorAsState(
                                    targetValue = when (draftType) {
                                        TransactionType.EXPENSE -> semanticExpenseButtonColor(isDark)
                                        TransactionType.INCOME -> semanticIncomeButtonColor(isDark)
                                        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
                                        else -> semanticExpenseButtonColor(isDark)
                                    },
                                    animationSpec = tween(durationMillis = 220),
                                    label = "voice_review_type_pill_color"
                                )

                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                                        .width(tabWidth)
                                        .fillMaxHeight()
                                        .pill3DActive(
                                            baseColor = activePillColor,
                                            cornerRadius = 12.dp,
                                            isDark = isDark
                                        )
                                )

                                Row(modifier = Modifier.fillMaxSize()) {
                                    listOf(
                                        TransactionType.EXPENSE to (if (isBangla) "খরচ" else "Expense"),
                                        TransactionType.INCOME to (if (isBangla) "আয়" else "Income"),
                                        TransactionType.TRANSFER to (if (isBangla) "ট্রান্সফার" else "Transfer")
                                    ).forEach { (typeOption, label) ->
                                        val isSelected = draftType == typeOption
                                        val activeTextColor = if (typeOption == TransactionType.TRANSFER) MaterialTheme.colorScheme.onPrimary else Color.White
                                        val textColor by animateColorAsState(
                                            targetValue = if (isSelected) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            animationSpec = tween(durationMillis = 200),
                                            label = "voice_review_tab_text_${typeOption.name}"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    draftType = typeOption
                                                    expandedReviewCategoryId = null
                                                    reviewValidationError = null
                                                    if (typeOption == TransactionType.TRANSFER &&
                                                        (draftToAccountId.isBlank() || draftToAccountId == draftAccountId)
                                                    ) {
                                                        draftToAccountId = accounts.firstOrNull { it.id != draftAccountId }?.id ?: ""
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = textColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 3. Amount Field (Tapping opens App Built-In Calculator instead of system keyboard)
                            val amountLabel = if (isBangla) "পরিমাণ ($currencySymbol)" else "Amount ($currencySymbol)"
                            val amountPlaceholder = if (isBangla) "পরিমাণ হিসাব করতে ট্যাপ করুন" else "Tap to enter or calculate amount"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        reviewCalcExpression = draftAmountText
                                        reviewValidationError = null
                                        showReviewCalculatorDialog = true
                                    }
                                    .testTag("voice_review_amount_input"),
                                shape = RoundedCornerShape(16.dp),
                                color = activeTypeColor.copy(alpha = if (isDark) 0.08f else 0.04f),
                                border = BorderStroke(
                                    1.dp,
                                    if (draftAmountText.isNotBlank()) activeTypeColor.copy(alpha = 0.45f)
                                    else insetGlassBorderColor
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = amountLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(amountLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "$currencySymbol ",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = activeTypeColor
                                            )
                                            if (draftAmountText.isNotBlank()) {
                                                Text(
                                                    text = draftAmountText,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontFamily = bilingualFontFamily(draftAmountText, OutfitFontFamily),
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = activeTypeColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = amountPlaceholder,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = bilingualFontFamily(amountPlaceholder, OutfitFontFamily)
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = activeTypeColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = if (isBangla) "ক্যালকুলেটর খুলুন" else "Open Calculator",
                                            tint = activeTypeColor,
                                            modifier = Modifier
                                                .padding(8.dp)
                                                .size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val titleLabel = if (isBangla) "লেনদেনের নাম" else "Transaction Name"
                            val titlePlaceholder = if (isBangla) "যেমন: ওষুধ" else "e.g., Medicine"
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { updatedTitle ->
                                    draftTitle = updatedTitle
                                    reviewValidationError = null
                                    val activeCat = categories.firstOrNull {
                                        it.name.equals(draftCategory, ignoreCase = true)
                                    }
                                    if (activeCat != null) {
                                        val smartSub = VoiceTransactionParser.resolveSmartSubcategory(
                                            lowerText = "$editableTranscript $updatedTitle".lowercase(Locale.ROOT),
                                            categoryName = activeCat.name,
                                            categoryEntity = activeCat,
                                            defaultSubcategory = draftSubcategory.ifBlank { "General" },
                                            allSubcategories = subcategories
                                        )
                                        if (smartSub.isNotBlank()) {
                                            draftSubcategory = smartSub
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        text = titleLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(titleLabel, OutfitFontFamily)
                                        )
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = titlePlaceholder,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(titlePlaceholder, OutfitFontFamily)
                                        )
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = bilingualFontFamily(draftTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryColor.copy(alpha = 0.75f),
                                    unfocusedBorderColor = insetGlassBorderColor,
                                    focusedContainerColor = insetGlassBg,
                                    unfocusedContainerColor = insetGlassBg
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_review_title_input"),
                                shape = RoundedCornerShape(16.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // 4. Date Row Pill
                            val formattedDateText = remember(draftDateMillis, appLanguage) {
                                val nowDay = HishabPatiDatePickerStyle.startOfDayMillis(System.currentTimeMillis())
                                val draftDay = HishabPatiDatePickerStyle.startOfDayMillis(draftDateMillis)
                                val yesterdayCal = Calendar.getInstance().apply {
                                    timeInMillis = nowDay
                                    add(Calendar.DAY_OF_YEAR, -1)
                                }.timeInMillis
                                val dayMonth = DateFormatter.formatDayMonth(draftDateMillis, appLanguage)
                                when (draftDay) {
                                    nowDay -> if (isBangla) "আজ, $dayMonth" else "Today, $dayMonth"
                                    yesterdayCal -> if (isBangla) "গতকাল, $dayMonth" else "Yesterday, $dayMonth"
                                    else -> DateFormatter.formatDateGroup(draftDateMillis, appLanguage)
                                }
                            }
                            val dateFieldLabel = if (isBangla) "তারিখ" else "Date"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showReviewDatePicker = true }
                                    .testTag("voice_review_date_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = insetGlassBg,
                                border = BorderStroke(1.dp, insetGlassBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = dateFieldLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(dateFieldLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formattedDateText,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = bilingualFontFamily(formattedDateText, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = primaryColor,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 5. Category + Subcategory Selection Chips with Smart Matching
                            val matchingCategories = remember(categories, draftType, categorySortTypes, transactions) {
                                CategoryOrderingUtil.sortCategoriesForType(
                                    categories = categories,
                                    type = draftType,
                                    sortTypes = categorySortTypes,
                                    transactions = transactions,
                                    activeOnly = true
                                )
                            }

                            if (draftType != TransactionType.TRANSFER && matchingCategories.isNotEmpty()) {
                                val catTitle = if (isBangla) "ক্যাটাগরি" else "Category"
                                val enableSubcategories = extendedSettings.enableSubcategories
                                val matchedCatEntity = matchingCategories.firstOrNull {
                                    it.name.equals(draftCategory, ignoreCase = true)
                                }
                                val activeCatSubcategories = remember(matchedCatEntity?.id, subcategories, enableSubcategories) {
                                    val catId = matchedCatEntity?.id
                                    if (!enableSubcategories || catId == null) emptyList()
                                    else subcategories
                                        .filter { it.categoryId == catId }
                                        .sortedBy { it.sortOrder }
                                }
                                val matchedSubEntity = activeCatSubcategories.firstOrNull {
                                    it.name.equals(draftSubcategory, ignoreCase = true)
                                }
                                val selectedCatDisplay = when {
                                    matchedCatEntity != null -> {
                                        val catLabel = if (isBangla && matchedCatEntity.nameBn.isNotBlank()) {
                                            matchedCatEntity.nameBn
                                        } else {
                                            matchedCatEntity.name
                                        }
                                        val subLabel = if (!enableSubcategories) {
                                            ""
                                        } else when {
                                            matchedSubEntity != null -> {
                                                if (isBangla && matchedSubEntity.nameBn.isNotBlank()) matchedSubEntity.nameBn
                                                else matchedSubEntity.name
                                            }
                                            draftSubcategory.isNotBlank() && !draftSubcategory.equals("General", ignoreCase = true) -> draftSubcategory
                                            else -> ""
                                        }
                                        if (subLabel.isNotBlank()) "$catLabel • $subLabel" else catLabel
                                    }
                                    draftCategory.isNotBlank() -> draftCategory
                                    isBangla -> "নির্বাচন করুন"
                                    else -> "Select category"
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = catTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(catTitle, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = selectedCatDisplay,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(selectedCatDisplay, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (draftCategory.isNotBlank()) primaryColor
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))

                                // Category chips row — tapping a category with subcategories reveals compact
                                // inline subcategory pills directly beneath it (matching Expense Input)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    matchingCategories.forEach { cat ->
                                        val isSelected = draftCategory.equals(cat.name, ignoreCase = true)
                                        val catSubs = remember(cat.id, subcategories, enableSubcategories) {
                                            if (!enableSubcategories) emptyList()
                                            else subcategories
                                                .filter { it.categoryId == cat.id }
                                                .sortedBy { it.sortOrder }
                                        }
                                        val hasSubcategories = catSubs.isNotEmpty()
                                        val isExpanded = isSelected && expandedReviewCategoryId == cat.id && hasSubcategories
                                        val chipLabel = if (isBangla && cat.nameBn.isNotBlank()) cat.nameBn else cat.name

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                primaryColor.copy(alpha = if (isDark) 0.24f else 0.12f)
                                            } else {
                                                insetGlassBg
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) primaryColor.copy(alpha = 0.55f) else insetGlassBorderColor
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (isSelected) {
                                                        if (hasSubcategories) {
                                                            expandedReviewCategoryId = if (isExpanded) null else cat.id
                                                        }
                                                    } else {
                                                        draftCategory = cat.name
                                                        if (enableSubcategories) {
                                                            val smartSub = VoiceTransactionParser.resolveSmartSubcategory(
                                                                lowerText = "$editableTranscript $draftTitle".lowercase(Locale.ROOT),
                                                                categoryName = cat.name,
                                                                categoryEntity = cat,
                                                                defaultSubcategory = "General",
                                                                allSubcategories = subcategories
                                                            )
                                                            draftSubcategory = when {
                                                                catSubs.any { it.name.equals(smartSub, ignoreCase = true) } -> {
                                                                    catSubs.first { it.name.equals(smartSub, ignoreCase = true) }.name
                                                                }
                                                                smartSub.isNotBlank() && !smartSub.equals("General", ignoreCase = true) -> smartSub
                                                                else -> ""
                                                            }
                                                            expandedReviewCategoryId = if (hasSubcategories) cat.id else null
                                                        } else {
                                                            draftSubcategory = ""
                                                            expandedReviewCategoryId = null
                                                        }
                                                    }
                                                }
                                                .testTag("voice_review_category_chip_${cat.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = primaryColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = chipLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = bilingualFontFamily(chipLabel, OutfitFontFamily),
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                if (hasSubcategories) {
                                                    Icon(
                                                        imageVector = if (isExpanded) {
                                                            Icons.Default.KeyboardArrowUp
                                                        } else {
                                                            Icons.Default.KeyboardArrowDown
                                                        },
                                                        contentDescription = null,
                                                        tint = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Inline subcategory pills expanded directly beneath the tapped category (no separate Subcategory section)
                                val showInlineSubPills = enableSubcategories &&
                                    expandedReviewCategoryId != null &&
                                    expandedReviewCategoryId == matchedCatEntity?.id &&
                                    activeCatSubcategories.isNotEmpty()
                                AnimatedVisibility(
                                    visible = showInlineSubPills,
                                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                                    exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
                                ) {
                                    val subDotPalette = remember(isDark) {
                                        if (isDark) {
                                            listOf(
                                                Color(0xFF818CF8),
                                                Color(0xFF34D399),
                                                Color(0xFFFBBF24),
                                                Color(0xFFF472B6),
                                                Color(0xFF38BDF8)
                                            )
                                        } else {
                                            listOf(
                                                Color(0xFF4F46E5),
                                                Color(0xFF059669),
                                                Color(0xFFD97706),
                                                Color(0xFFDB2777),
                                                Color(0xFF0284C7)
                                            )
                                        }
                                    }
                                    val hasExplicitGeneralSub = activeCatSubcategories.any {
                                        it.name.equals("General", ignoreCase = true)
                                    }
                                    val isNoneSelected = draftSubcategory.isBlank() ||
                                        (!hasExplicitGeneralSub && draftSubcategory.equals("General", ignoreCase = true))
                                    val noneLabel = if (isBangla) "কোনোটি না" else "None"

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .horizontalScroll(rememberScrollState())
                                            .testTag("voice_review_inline_subcategories_row"),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // "None" pill matching Expense Input's inline subcategory row
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isNoneSelected) {
                                                primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                                            } else {
                                                insetGlassBg
                                            },
                                            border = BorderStroke(
                                                0.9.dp,
                                                if (isNoneSelected) primaryColor.copy(alpha = 0.55f) else insetGlassBorderColor
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    draftSubcategory = ""
                                                }
                                                .testTag("voice_review_sub_chip_none")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isNoneSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = primaryColor,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                Text(
                                                    text = noneLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = bilingualFontFamily(noneLabel, OutfitFontFamily),
                                                        fontWeight = if (isNoneSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isNoneSelected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        activeCatSubcategories.forEachIndexed { index, sub ->
                                            val isSubSelected = !isNoneSelected &&
                                                draftSubcategory.equals(sub.name, ignoreCase = true)
                                            val subChipLabel = if (isBangla && sub.nameBn.isNotBlank()) sub.nameBn else sub.name
                                            val dotColor = subDotPalette[index % subDotPalette.size]

                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSubSelected) {
                                                    primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                                                } else {
                                                    insetGlassBg
                                                },
                                                border = BorderStroke(
                                                    0.9.dp,
                                                    if (isSubSelected) primaryColor.copy(alpha = 0.55f) else insetGlassBorderColor
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        draftSubcategory = sub.name
                                                    }
                                                    .testTag("voice_review_sub_chip_${sub.name}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                    )
                                                    Text(
                                                        text = subChipLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = bilingualFontFamily(subChipLabel, OutfitFontFamily),
                                                            fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSubSelected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    if (isSubSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = primaryColor,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // 6. Wallet / Account Selection Chips (Each showing its original wallet color)
                            if (accounts.isNotEmpty()) {
                                val walletTitle = when {
                                    draftType == TransactionType.TRANSFER && isBangla -> "যে ওয়ালেট থেকে"
                                    draftType == TransactionType.TRANSFER -> "From Wallet"
                                    isBangla -> "ওয়ালেট / অ্যাকাউন্ট"
                                    else -> "Wallet / Account"
                                }
                                val selectedAcc = accounts.firstOrNull { it.id == draftAccountId }
                                val selectedAccName = selectedAcc?.name ?: ""
                                val selectedAccColor = remember(selectedAcc?.colorHex, primaryColor) {
                                    runCatching {
                                        Color(android.graphics.Color.parseColor(selectedAcc?.colorHex?.ifBlank { "#4F46E5" } ?: "#4F46E5"))
                                    }.getOrDefault(primaryColor)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = walletTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(walletTitle, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (selectedAcc != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(selectedAccColor)
                                            )
                                        }
                                        Text(
                                            text = selectedAccName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(selectedAccName, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = selectedAccColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    accounts.forEach { acc ->
                                        val isSelected = draftAccountId == acc.id
                                        val walletColor = remember(acc.colorHex, primaryColor) {
                                            runCatching {
                                                Color(android.graphics.Color.parseColor(acc.colorHex.ifBlank { "#4F46E5" }))
                                            }.getOrDefault(primaryColor)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                walletColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                                            } else {
                                                walletColor.copy(alpha = if (isDark) 0.10f else 0.06f)
                                            },
                                            border = BorderStroke(
                                                if (isSelected) 1.3.dp else 1.dp,
                                                if (isSelected) walletColor.copy(alpha = 0.85f)
                                                else walletColor.copy(alpha = if (isDark) 0.36f else 0.28f)
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    draftAccountId = acc.id
                                                    reviewValidationError = null
                                                    if (draftType == TransactionType.TRANSFER && draftToAccountId == acc.id) {
                                                        draftToAccountId = accounts.firstOrNull { it.id != acc.id }?.id ?: ""
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = walletColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(walletColor)
                                                    )
                                                }
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                    ),
                                                    color = if (isSelected) walletColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                if (draftType == TransactionType.TRANSFER && accounts.size >= 2) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val toWalletTitle = if (isBangla) "যে ওয়ালেটে যাবে" else "To Wallet"
                                    val selectedToAcc = accounts.firstOrNull { it.id == draftToAccountId }
                                    val selectedToAccName = selectedToAcc?.name ?: ""
                                    val selectedToAccColor = remember(selectedToAcc?.colorHex, transferAccent) {
                                        runCatching {
                                            Color(android.graphics.Color.parseColor(selectedToAcc?.colorHex?.ifBlank { "#0EA5E9" } ?: "#0EA5E9"))
                                        }.getOrDefault(transferAccent)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = toWalletTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(toWalletTitle, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (selectedToAcc != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(selectedToAccColor)
                                                )
                                            }
                                            Text(
                                                text = selectedToAccName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(selectedToAccName, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = selectedToAccColor
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        accounts.filter { it.id != draftAccountId }.forEach { acc ->
                                            val isSelected = draftToAccountId == acc.id
                                            val walletColor = remember(acc.colorHex, transferAccent) {
                                                runCatching {
                                                    Color(android.graphics.Color.parseColor(acc.colorHex.ifBlank { "#0EA5E9" }))
                                                }.getOrDefault(transferAccent)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) {
                                                    walletColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                                                } else {
                                                    walletColor.copy(alpha = if (isDark) 0.10f else 0.06f)
                                                },
                                                border = BorderStroke(
                                                    if (isSelected) 1.3.dp else 1.dp,
                                                    if (isSelected) walletColor.copy(alpha = 0.85f)
                                                    else walletColor.copy(alpha = if (isDark) 0.36f else 0.28f)
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        draftToAccountId = acc.id
                                                        reviewValidationError = null
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = walletColor,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(walletColor)
                                                        )
                                                    }
                                                    Text(
                                                        text = acc.name,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                        ),
                                                        color = if (isSelected) walletColor else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (reviewValidationError != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = reviewValidationError!!,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(reviewValidationError!!, OutfitFontFamily),
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = expenseAccent,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = insetGlassBorderColor)
                            Spacer(modifier = Modifier.height(14.dp))

                            val resolvedFromAccountId = draftAccountId.ifBlank {
                                defaultWalletId.ifBlank { accounts.firstOrNull()?.id }
                            }
                            val resolvedToAccountId = if (draftType == TransactionType.TRANSFER) {
                                draftToAccountId.takeIf { it.isNotBlank() && it != resolvedFromAccountId }
                                    ?: accounts.firstOrNull { it.id != resolvedFromAccountId }?.id
                            } else {
                                null
                            }

                            val confirmedDraft = ParsedVoiceTransaction(
                                rawText = editableTranscript.ifBlank { uiState.recognizedText },
                                amount = amountDouble,
                                type = draftType,
                                categoryName = draftCategory,
                                subcategoryName = draftSubcategory.ifBlank { "General" },
                                matchedAccountId = resolvedFromAccountId,
                                matchedToAccountId = resolvedToAccountId,
                                description = draftTitle.trim(),
                                dateMillis = draftDateMillis,
                                hasConfidentAmount = amountDouble > 0.0,
                                hasConfidentCategory = draftCategory.isNotBlank(),
                                hasConfidentAccount = resolvedFromAccountId != null,
                                hasConfidentDescription = draftTitle.isNotBlank(),
                                hasConfidentDate = true
                            )

                            val editFormLabel = if (isBangla) "ফর্মে বসান" else "Edit in Form"
                            val confirmButtonLabel = if (isBangla) "নিশ্চিত ও সেভ" else "Confirm & Save"
                            val confirmBgColor = when (draftType) {
                                TransactionType.INCOME -> semanticIncomeButtonColor(isDark)
                                TransactionType.TRANSFER -> transferAccent
                                else -> semanticExpenseButtonColor(isDark)
                            }

                            // Bottom Action Row: ONLY "Edit in Form" on the left and "Confirm & Save" on the right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        when {
                                            onApplyDraftToForm != null -> {
                                                onApplyDraftToForm(confirmedDraft)
                                                viewModel.voiceParsedResult.value = null
                                            }
                                            onSpeechRecognized != null -> {
                                                onSpeechRecognized(confirmedDraft.rawText)
                                                viewModel.voiceParsedResult.value = null
                                            }
                                            else -> {
                                                viewModel.openAddTransactionWithVoiceDraft(confirmedDraft)
                                            }
                                        }
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .heightIn(min = 52.dp)
                                        .testTag("voice_apply_to_form_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, insetGlassBorderColor),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = editFormLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = bilingualFontFamily(editFormLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                lineHeight = 18.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Visible
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (amountDouble <= 0.0) {
                                            reviewValidationError = if (isBangla) {
                                                "অনুগ্রহ করে সঠিক টাকার পরিমাণ দিন।"
                                            } else {
                                                "Please enter a valid amount greater than 0 before saving."
                                            }
                                            return@Button
                                        }
                                        if (draftType == TransactionType.TRANSFER &&
                                            (resolvedFromAccountId == null || resolvedToAccountId == null || resolvedFromAccountId == resolvedToAccountId)
                                        ) {
                                            reviewValidationError = if (isBangla) {
                                                "ট্রান্সফারের জন্য দুটি আলাদা ওয়ালেট নির্বাচন করুন।"
                                            } else {
                                                "Please select two different wallets for a transfer."
                                            }
                                            return@Button
                                        }
                                        val finalCat = if (draftType == TransactionType.TRANSFER) {
                                            "Wallet Transfer"
                                        } else {
                                            draftCategory.ifBlank {
                                                matchingCategories.firstOrNull()?.name ?: "Other Expenses"
                                            }
                                        }
                                        val finalSub = draftSubcategory.ifBlank { "General" }
                                        val finalTitle = draftTitle.trim().ifBlank { finalCat }
                                        val toSave = confirmedDraft.copy(
                                            categoryName = finalCat,
                                            subcategoryName = finalSub,
                                            description = finalTitle,
                                            dateMillis = draftDateMillis,
                                            hasConfidentAmount = true,
                                            hasConfidentCategory = true,
                                            hasConfidentDescription = true,
                                            hasConfidentDate = true
                                        )
                                        viewModel.confirmVoiceTransaction(toSave)
                                        onSavedTransaction?.invoke()
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .heightIn(min = 52.dp)
                                        .testTag("voice_confirm_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = confirmBgColor,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = confirmButtonLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = bilingualFontFamily(confirmButtonLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                lineHeight = 18.sp
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Visible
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

    if (showReviewCalculatorDialog) {
        val calcSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val commitAndDismissCalculator = {
            val evaluated = CalculatorEvaluator.evaluate(reviewCalcExpression)
            if (evaluated > 0.0) {
                draftAmountText = if (evaluated % 1.0 == 0.0) {
                    evaluated.toLong().toString()
                } else {
                    String.format(Locale.US, "%.2f", evaluated)
                }
            }
            showReviewCalculatorDialog = false
        }

        ModalBottomSheet(
            onDismissRequest = commitAndDismissCalculator,
            sheetState = calcSheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = Color.Transparent,
            scrimColor = if (isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.42f),
            dragHandle = null,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            CalculatorKeypad(
                expression = reviewCalcExpression,
                onExpressionChange = { updatedExpr ->
                    reviewCalcExpression = updatedExpr
                    val evaluated = CalculatorEvaluator.evaluate(updatedExpr)
                    if (evaluated > 0.0) {
                        draftAmountText = if (evaluated % 1.0 == 0.0) {
                            evaluated.toLong().toString()
                        } else {
                            String.format(Locale.US, "%.2f", evaluated)
                        }
                        reviewValidationError = null
                    } else if (updatedExpr.isBlank()) {
                        draftAmountText = ""
                    }
                },
                onDone = { evaluated ->
                    if (evaluated > 0.0) {
                        val formatted = if (evaluated % 1.0 == 0.0) {
                            evaluated.toLong().toString()
                        } else {
                            String.format(Locale.US, "%.2f", evaluated)
                        }
                        draftAmountText = formatted
                        reviewCalcExpression = formatted
                        reviewValidationError = null
                    }
                    showReviewCalculatorDialog = false
                },
                onDismiss = commitAndDismissCalculator,
                language = appLanguage,
                currencySymbol = currencySymbol
            )
        }
    }

    if (showReviewDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = draftDateMillis,
            onDateSelected = { pickedMillis ->
                draftDateMillis = pickedMillis
                showReviewDatePicker = false
            },
            onDismissRequest = { showReviewDatePicker = false },
            language = appLanguage
        )
    }
}
