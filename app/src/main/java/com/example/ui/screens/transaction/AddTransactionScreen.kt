package com.example.ui.screens.transaction

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ocr.ParsedReceiptData
import com.example.ocr.ReceiptOcrManager
import com.example.ui.components.ConfirmedReceiptDraft
import com.example.ui.components.ReceiptReviewDialog
import com.example.ui.components.VoiceTransactionDialog
import com.example.voice.VoiceTransactionParser
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.HishabPatiDatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.isSavingsAccount
import com.example.data.local.entity.isSavingsDestination
import com.example.data.model.TransactionType
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.MainViewModel
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.CategoryIcon
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.formatEvaluatedNumber
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticTransferColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import com.example.data.model.AppLanguage
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.loadRulePlannerBucketOverrides
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SpendingNature
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.local.entity.defaultSpendingNatureForCategory
import com.example.data.local.entity.extractExplicitTransferNeutral
import com.example.data.local.entity.extractInternalDebtId
import com.example.data.local.entity.extractSpendingNature
import com.example.data.local.entity.stripInternalDebtTags
import com.example.ui.screens.settings.AddEditCategoryPanel
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.example.ui.ActiveWalletSheet
import com.example.ui.SubScreen
import com.example.ui.TransactionDraftState
import com.example.ui.screens.accounts.AdjustBalanceScreen
import com.example.ui.screens.accounts.EditAccountScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AddTxCalculatorTarget {
    AMOUNT,
    TRANSFER_FEE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rawTxToEdit by viewModel.transactionToEdit.collectAsState()
    val rawInitialType by viewModel.newTransactionInitialType.collectAsState()
    val rawPreselectedAccId by viewModel.preselectedAccountIdForNewTx.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val optimisticAccounts by viewModel.optimisticAccounts.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()

    val motionEnabled = rememberMotionEnabled()
    var isExiting by remember { mutableStateOf(false) }
    var isSaveSuccess by remember { mutableStateOf(false) }
    LaunchedEffect(isSaveSuccess) {
        if (isSaveSuccess) {
            delay(230L)
            onBack()
        }
    }
    var stickyTxToEdit by remember { mutableStateOf(rawTxToEdit) }
    var stickyInitialType by remember { mutableStateOf(rawInitialType) }
    var stickyPreselectedAccId by remember { mutableStateOf(rawPreselectedAccId) }

    if (currentSubScreen == SubScreen.ADD_EDIT_TRANSACTION && !isExiting) {
        if (rawTxToEdit != null) {
            stickyTxToEdit = rawTxToEdit
        }
        stickyInitialType = rawInitialType
        if (rawPreselectedAccId != null) {
            stickyPreselectedAccId = rawPreselectedAccId
        }
    }

    val txToEdit = rawTxToEdit ?: stickyTxToEdit
    val initialType = if (currentSubScreen == SubScreen.ADD_EDIT_TRANSACTION && !isExiting) {
        rawInitialType
    } else {
        stickyInitialType
    }
    val preselectedAccId = rawPreselectedAccId ?: stickyPreselectedAccId

    val linkedDebtId = remember(txToEdit) {
        txToEdit?.debtId?.takeIf { it.isNotBlank() } ?: extractInternalDebtId(txToEdit?.notes)
    }

    val effectiveAccounts = remember(accounts, optimisticAccounts) {
        val existingIds = accounts.map { it.id }.toSet()
        accounts + optimisticAccounts.filter { it.id !in existingIds }
    }

    val activeDraft = remember(txToEdit?.id) {
        viewModel.transactionDraftState.value?.takeIf { it.editingTransactionId == txToEdit?.id }
    }

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val focusManager = LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    var selectedType by remember(txToEdit, initialType) {
        mutableStateOf(activeDraft?.selectedType ?: txToEdit?.type ?: initialType)
    }

    var expression by remember(txToEdit) {
        mutableStateOf(
            activeDraft?.expression ?: if (txToEdit != null) {
                if (txToEdit!!.amount % 1.0 == 0.0) txToEdit!!.amount.toLong().toString()
                else String.format(Locale.US, "%.2f", txToEdit!!.amount)
            } else ""
        )
    }

    var transferFeeExpression by remember(txToEdit) {
        mutableStateOf(activeDraft?.transferFeeExpression ?: "")
    }

    var activeCalculatorTarget by remember(txToEdit) {
        mutableStateOf(AddTxCalculatorTarget.AMOUNT)
    }

    var isCalculatorVisible by remember(txToEdit, extendedSettings.autoOpenAmountKeypad) {
        mutableStateOf(
            activeDraft?.isCalculatorVisible
                ?: (txToEdit == null && extendedSettings.autoOpenAmountKeypad)
        )
    }

    LaunchedEffect(selectedType) {
        if (selectedType != TransactionType.TRANSFER && activeCalculatorTarget == AddTxCalculatorTarget.TRANSFER_FEE) {
            activeCalculatorTarget = AddTxCalculatorTarget.AMOUNT
        }
    }

    LaunchedEffect(isCalculatorVisible) {
        if (isCalculatorVisible) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val commitAndCloseCalculator: () -> Unit = {
        when (activeCalculatorTarget) {
            AddTxCalculatorTarget.AMOUNT -> {
                val evaluated = CalculatorEvaluator.evaluate(expression)
                if (evaluated > 0.0) {
                    expression = formatEvaluatedNumber(evaluated)
                }
            }
            AddTxCalculatorTarget.TRANSFER_FEE -> {
                val evaluatedFee = CalculatorEvaluator.evaluate(transferFeeExpression)
                transferFeeExpression = if (evaluatedFee > 0.0) {
                    formatEvaluatedNumber(evaluatedFee)
                } else {
                    ""
                }
            }
        }
        isCalculatorVisible = false
    }

    // Transaction Name (formerly Merchant/Payee)
    var title by remember(txToEdit) {
        mutableStateOf(activeDraft?.title ?: txToEdit?.title ?: "")
    }

    var optimisticCategories by remember(txToEdit) {
        mutableStateOf(activeDraft?.optimisticCategories ?: emptyList())
    }
    var optimisticSubcategories by remember(txToEdit) {
        mutableStateOf(activeDraft?.optimisticSubcategories ?: emptyList())
    }
    var newlyCreatedCategoryName by remember(txToEdit) {
        mutableStateOf(activeDraft?.newlyCreatedCategoryName)
    }

    val effectiveCategories = remember(categories, optimisticCategories) {
        val existingIds = categories.map { it.id }.toSet()
        val existingKeys = categories.map { "${it.name.lowercase().trim()}_${it.isIncome}_${it.isTransfer}" }.toSet()
        categories + optimisticCategories.filter {
            it.id !in existingIds && "${it.name.lowercase().trim()}_${it.isIncome}_${it.isTransfer}" !in existingKeys
        }
    }

    val effectiveSubcategories = remember(subcategories, optimisticSubcategories) {
        val existingIds = subcategories.map { it.id }.toSet()
        subcategories + optimisticSubcategories.filter { it.id !in existingIds }
    }

    val orderedCurrentTypeCategories = remember(effectiveCategories, selectedType, categorySortTypes, transactions) {
        com.example.ui.util.CategoryOrderingUtil.sortCategoriesForType(
            categories = effectiveCategories,
            type = selectedType,
            sortTypes = categorySortTypes,
            transactions = transactions,
            activeOnly = true
        )
    }

    var selectedCategoryName by remember(txToEdit) {
        mutableStateOf(
            activeDraft?.selectedCategoryName
                ?: txToEdit?.category
                ?: orderedCurrentTypeCategories.firstOrNull()?.name
                ?: "Daily Essentials"
        )
    }

    var selectedSubcategoryName by remember(txToEdit) {
        mutableStateOf(
            if (extendedSettings.enableSubcategories) {
                activeDraft?.selectedSubcategoryName ?: txToEdit?.subcategory ?: ""
            } else {
                ""
            }
        )
    }

    LaunchedEffect(extendedSettings.enableSubcategories) {
        if (!extendedSettings.enableSubcategories) {
            selectedSubcategoryName = ""
        }
    }

    LaunchedEffect(orderedCurrentTypeCategories, selectedType) {
        if (txToEdit == null && orderedCurrentTypeCategories.isNotEmpty() && selectedType != TransactionType.TRANSFER) {
            val matchesCurrentType = orderedCurrentTypeCategories.any {
                it.name.equals(selectedCategoryName, ignoreCase = true)
            }
            if (!matchesCurrentType) {
                orderedCurrentTypeCategories.firstOrNull()?.let { firstCat ->
                    selectedCategoryName = firstCat.name
                    selectedSubcategoryName = ""
                }
            }
        }
    }

    val resolvedDefaultWallet = remember(effectiveAccounts, extendedSettings.defaultWalletId) {
        com.example.data.local.UserSettingsPreferences.resolveDefaultWallet(effectiveAccounts, extendedSettings.defaultWalletId)
    }
    var userManuallyChangedWallet by remember(txToEdit) {
        mutableStateOf(activeDraft?.userManuallyChangedWallet ?: false)
    }

    var selectedAccountId by remember(txToEdit, preselectedAccId) {
        mutableStateOf(
            activeDraft?.selectedAccountId?.takeIf { it.isNotBlank() }
                ?: txToEdit?.accountId
                ?: preselectedAccId
                ?: resolvedDefaultWallet?.id
                ?: ""
        )
    }

    var selectedToAccountId by remember(txToEdit) {
        val nonHidden = effectiveAccounts.filter { !it.isHidden }
        val initialFrom = activeDraft?.selectedAccountId?.takeIf { it.isNotBlank() }
            ?: txToEdit?.accountId
            ?: preselectedAccId
            ?: resolvedDefaultWallet?.id
            ?: ""
        mutableStateOf(
            activeDraft?.selectedToAccountId?.takeIf { it.isNotBlank() && it != initialFrom }
                ?: txToEdit?.toAccountId?.takeIf { it.isNotBlank() && it != initialFrom }
                ?: nonHidden.firstOrNull { it.id != initialFrom }?.id
                ?: ""
        )
    }

    val spendableAccounts = remember(effectiveAccounts) {
        effectiveAccounts.filter { !it.isSavingsAccount() }
    }

    LaunchedEffect(effectiveAccounts, resolvedDefaultWallet?.id, preselectedAccId, txToEdit, selectedType) {
        if (txToEdit == null && !userManuallyChangedWallet) {
            val selectableList = if (selectedType == TransactionType.EXPENSE) spendableAccounts else effectiveAccounts
            val activeIds = selectableList.filter { !it.isHidden }.map { it.id }.toSet()
            val targetId = preselectedAccId?.takeIf { it in activeIds } ?: resolvedDefaultWallet?.id?.takeIf { it in activeIds } ?: selectableList.firstOrNull { !it.isHidden }?.id ?: ""
            if (selectedAccountId.isBlank() || selectedAccountId !in activeIds || (targetId.isNotBlank() && preselectedAccId == null && selectedType != TransactionType.TRANSFER)) {
                selectedAccountId = targetId
            }
            if (selectedToAccountId.isBlank() || selectedToAccountId == selectedAccountId || selectedToAccountId !in effectiveAccounts.filter { !it.isHidden }.map { it.id }) {
                val other = effectiveAccounts.firstOrNull { !it.isHidden && it.id != selectedAccountId }
                selectedToAccountId = other?.id ?: ""
            }
        } else if (txToEdit == null && selectedType == TransactionType.EXPENSE) {
            val activeSpendableIds = spendableAccounts.filter { !it.isHidden }.map { it.id }.toSet()
            if (selectedAccountId !in activeSpendableIds) {
                selectedAccountId = resolvedDefaultWallet?.id?.takeIf { it in activeSpendableIds }
                    ?: spendableAccounts.firstOrNull { !it.isHidden }?.id
                    ?: ""
            }
        } else if (selectedType == TransactionType.TRANSFER && selectedToAccountId == selectedAccountId) {
            val other = effectiveAccounts.firstOrNull { !it.isHidden && it.id != selectedAccountId }
            selectedToAccountId = other?.id ?: ""
        }
    }

    var selectedDateTimestamp by remember(txToEdit) {
        mutableStateOf(activeDraft?.selectedDateTimestamp ?: txToEdit?.timestamp ?: System.currentTimeMillis())
    }

    var notes by remember(txToEdit) {
        mutableStateOf(stripInternalDebtTags(activeDraft?.notes ?: txToEdit?.notes))
    }

    var excludeFromBudgets by remember(txToEdit) {
        mutableStateOf(
            activeDraft?.excludeFromBudgets
                ?: (txToEdit?.excludeFromBudgets == true ||
                    txToEdit?.notes?.contains("[EXCLUDE_BUDGET]", ignoreCase = true) == true)
        )
    }

    var assignedBudgetIds by remember(txToEdit) {
        val raw = activeDraft?.assignedBudgetIds
            ?: run {
                val tx = txToEdit
                if (tx == null) {
                    emptySet()
                } else {
                    val rawTokens = tx.rawAssignedBudgetStateSet()
                    if (rawTokens.any { it.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) }) {
                        setOf(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL)
                    } else if (budgets.isEmpty()) {
                        rawTokens
                    } else {
                        val validExisting = tx.parsedAssignedBudgetIds()
                            .firstOrNull { id -> budgets.any { it.id == id } }
                        if (validExisting != null) setOf(validExisting) else emptySet()
                    }
                }
            }
        mutableStateOf(raw)
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showAssignedBudgetsSheet by remember { mutableStateOf(false) }
    var showSourceWalletSheet by remember(txToEdit) {
        mutableStateOf(activeDraft?.activeWalletSheet == ActiveWalletSheet.SOURCE)
    }
    var showDestinationWalletSheet by remember(txToEdit) {
        mutableStateOf(activeDraft?.activeWalletSheet == ActiveWalletSheet.DESTINATION)
    }
    var showAddCategoryPage by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val ruleCategoryOverrides = remember(context, currentSubScreen) {
        UserSettingsPreferences.loadRulePlannerBucketOverrides(context)
            .mapNotNull { (k, v) -> SpendingNature.fromTag(v)?.let { k to it } }
            .toMap()
    }
    fun resolveAutoSpendingNature(categoryName: String): SpendingNature {
        val matchedCat = effectiveCategories.firstOrNull {
            it.name.equals(categoryName, ignoreCase = true) ||
                it.nameBn.equals(categoryName, ignoreCase = true)
        }
        val canonicalName = matchedCat?.name ?: categoryName
        val keyCanonical = canonicalName.trim().lowercase(Locale.US)
        val keyRaw = categoryName.trim().lowercase(Locale.US)
        return ruleCategoryOverrides[keyCanonical]
            ?: ruleCategoryOverrides[keyRaw]
            ?: defaultSpendingNatureForCategory(canonicalName)
    }

    fun resolveAutoTransferNature(fromId: String, toId: String): SpendingNature? {
        val fromAcc = effectiveAccounts.firstOrNull { it.id == fromId }
        val toAcc = effectiveAccounts.firstOrNull { it.id == toId }
        return if (toAcc != null && toAcc.isSavingsDestination() && fromAcc?.isSavingsDestination() != true) {
            SpendingNature.SAVINGS_DEBT
        } else {
            null
        }
    }

    var selectedSpendingNature by remember(txToEdit) {
        val extracted = extractSpendingNature(txToEdit?.notes)
        mutableStateOf(
            activeDraft?.spendingNature
                ?: extracted
                ?: resolveAutoSpendingNature(selectedCategoryName)
        )
    }
    var userManuallyChangedSpendingNature by remember(txToEdit) {
        val extracted = extractSpendingNature(txToEdit?.notes)
        val autoForTx = resolveAutoSpendingNature(txToEdit?.category ?: selectedCategoryName)
        mutableStateOf(
            activeDraft?.userManuallyChangedSpendingNature
                ?: (extracted != null && extracted != autoForTx)
        )
    }
    var lastAutoNatureCategory by remember(txToEdit) {
        mutableStateOf(
            if (selectedType == TransactionType.EXPENSE) selectedCategoryName else ""
        )
    }

    var selectedTransferNature by remember(txToEdit) {
        val extractedNature = extractSpendingNature(txToEdit?.notes)
        val markedNeutral = extractExplicitTransferNeutral(txToEdit?.notes)
        mutableStateOf(
            when {
                activeDraft != null && activeDraft.selectedType == TransactionType.TRANSFER -> activeDraft.transferNature
                txToEdit != null && txToEdit.type == TransactionType.TRANSFER -> when {
                    markedNeutral -> null
                    extractedNature != null -> extractedNature
                    else -> resolveAutoTransferNature(selectedAccountId, selectedToAccountId)
                }
                else -> resolveAutoTransferNature(selectedAccountId, selectedToAccountId)
            }
        )
    }
    var userManuallyChangedTransferNature by remember(txToEdit) {
        val extractedNature = extractSpendingNature(txToEdit?.notes)
        val markedNeutral = extractExplicitTransferNeutral(txToEdit?.notes)
        val autoForTx = resolveAutoTransferNature(selectedAccountId, selectedToAccountId)
        mutableStateOf(
            when {
                activeDraft != null && activeDraft.selectedType == TransactionType.TRANSFER -> activeDraft.userManuallyChangedTransferNature
                txToEdit != null && txToEdit.type == TransactionType.TRANSFER -> when {
                    markedNeutral -> autoForTx != null
                    extractedNature != null -> extractedNature != autoForTx
                    else -> false
                }
                else -> false
            }
        )
    }
    var lastAutoTransferPair by remember(txToEdit) {
        mutableStateOf(
            if (selectedType == TransactionType.TRANSFER) selectedAccountId to selectedToAccountId else "" to ""
        )
    }

    fun applyAutoSpendingNature(categoryName: String) {
        lastAutoNatureCategory = categoryName
        selectedSpendingNature = resolveAutoSpendingNature(categoryName)
        userManuallyChangedSpendingNature = false
    }

    fun applyAutoTransferNature(fromId: String, toId: String) {
        lastAutoTransferPair = fromId to toId
        selectedTransferNature = resolveAutoTransferNature(fromId, toId)
        userManuallyChangedTransferNature = false
    }

    LaunchedEffect(selectedCategoryName, selectedType, ruleCategoryOverrides) {
        if (selectedType == TransactionType.EXPENSE) {
            if (selectedCategoryName.isNotBlank() &&
                !selectedCategoryName.equals(lastAutoNatureCategory, ignoreCase = true)
            ) {
                applyAutoSpendingNature(selectedCategoryName)
            } else if (!userManuallyChangedSpendingNature && selectedCategoryName.isNotBlank()) {
                selectedSpendingNature = resolveAutoSpendingNature(selectedCategoryName)
            }
        } else {
            lastAutoNatureCategory = ""
            userManuallyChangedSpendingNature = false
        }
    }

    LaunchedEffect(selectedAccountId, selectedToAccountId, selectedType, effectiveAccounts) {
        if (selectedType == TransactionType.TRANSFER) {
            val currentPair = selectedAccountId to selectedToAccountId
            if (currentPair != lastAutoTransferPair) {
                applyAutoTransferNature(selectedAccountId, selectedToAccountId)
            } else if (!userManuallyChangedTransferNature) {
                selectedTransferNature = resolveAutoTransferNature(selectedAccountId, selectedToAccountId)
            }
        } else {
            lastAutoTransferPair = "" to ""
            userManuallyChangedTransferNature = false
        }
    }

    var showVoiceDialog by remember { mutableStateOf(false) }
    var isScanningReceipt by remember { mutableStateOf(false) }
    var voiceOrReceiptNotice by remember(txToEdit) {
        mutableStateOf(activeDraft?.voiceOrReceiptNotice)
    }
    var receiptScanError by remember { mutableStateOf<String?>(null) }
    var isReceiptNotice by remember(txToEdit) {
        mutableStateOf(activeDraft?.isReceiptNotice ?: false)
    }
    var isCameraPermissionDenied by remember { mutableStateOf(false) }

    fun currentDraftSnapshot(
        overrideWalletSheet: ActiveWalletSheet? = null,
        overrideCalculatorVisible: Boolean? = null
    ): TransactionDraftState {
        val currentSheet = overrideWalletSheet ?: when {
            showSourceWalletSheet -> ActiveWalletSheet.SOURCE
            showDestinationWalletSheet -> ActiveWalletSheet.DESTINATION
            else -> ActiveWalletSheet.NONE
        }
        return TransactionDraftState(
            editingTransactionId = txToEdit?.id,
            selectedType = selectedType,
            expression = expression,
            transferFeeExpression = transferFeeExpression,
            isCalculatorVisible = overrideCalculatorVisible ?: isCalculatorVisible,
            title = title,
            selectedCategoryName = selectedCategoryName,
            selectedSubcategoryName = selectedSubcategoryName,
            selectedAccountId = selectedAccountId,
            selectedToAccountId = selectedToAccountId,
            userManuallyChangedWallet = userManuallyChangedWallet,
            selectedDateTimestamp = selectedDateTimestamp,
            notes = notes,
            activeWalletSheet = currentSheet,
            optimisticCategories = optimisticCategories,
            optimisticSubcategories = optimisticSubcategories,
            newlyCreatedCategoryName = newlyCreatedCategoryName,
            voiceOrReceiptNotice = voiceOrReceiptNotice,
            isReceiptNotice = isReceiptNotice,
            excludeFromBudgets = excludeFromBudgets,
            assignedBudgetIds = assignedBudgetIds,
            spendingNature = selectedSpendingNature,
            userManuallyChangedSpendingNature = userManuallyChangedSpendingNature,
            transferNature = selectedTransferNature,
            userManuallyChangedTransferNature = userManuallyChangedTransferNature
        )
    }

    LaunchedEffect(
        txToEdit?.id,
        selectedType,
        expression,
        transferFeeExpression,
        isCalculatorVisible,
        title,
        selectedCategoryName,
        selectedSubcategoryName,
        selectedAccountId,
        selectedToAccountId,
        userManuallyChangedWallet,
        selectedDateTimestamp,
        notes,
        showSourceWalletSheet,
        showDestinationWalletSheet,
        optimisticCategories,
        optimisticSubcategories,
        newlyCreatedCategoryName,
        voiceOrReceiptNotice,
        isReceiptNotice,
        excludeFromBudgets,
        assignedBudgetIds,
        selectedSpendingNature,
        userManuallyChangedSpendingNature,
        selectedTransferNature,
        userManuallyChangedTransferNature
    ) {
        if (!isExiting && currentSubScreen == SubScreen.ADD_EDIT_TRANSACTION) {
            viewModel.updateTransactionDraft(currentDraftSnapshot())
        }
    }

    val titleInteractionSource = remember { MutableInteractionSource() }
    LaunchedEffect(titleInteractionSource) {
        titleInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release || interaction is FocusInteraction.Focus) {
                isCalculatorVisible = false
            }
        }
    }

    var pendingReceiptUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var capturedReceiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingReceiptReview by remember { mutableStateOf<ParsedReceiptData?>(null) }
    var activeOcrJob by remember { mutableStateOf<Job?>(null) }
    var activeOcrRunId by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            activeOcrJob?.cancel()
            activeOcrJob = null
            isScanningReceipt = false
        }
    }

    fun handleOcrResult(result: Result<ParsedReceiptData>, isRefreshInReview: Boolean = false) {
        isScanningReceipt = false
        result.onSuccess { parsed ->
            if (parsed.hasText) {
                receiptScanError = null
                pendingReceiptReview = parsed
                if (isRefreshInReview) {
                    viewModel.userNotificationMessage.value = if (isBn) {
                        "রসিদ পুনরায় স্ক্যান সম্পন্ন হয়েছে"
                    } else {
                        "Receipt re-scanned"
                    }
                }
            } else if (isRefreshInReview) {
                viewModel.userNotificationMessage.value = if (isBn) {
                    "রসিদে কোনো স্পষ্ট লেখা পাওয়া যায়নি। চাইলে আবার ছবি তুলুন।"
                } else {
                    "No clearer text detected. Try rotating or retaking the photo."
                }
            } else {
                isReceiptNotice = false
                receiptScanError = if (isBn) {
                    "রসিদে কোনো স্পষ্ট লেখা পাওয়া যায়নি। পর্যাপ্ত আলোতে আবার ছবি তুলুন।"
                } else {
                    "No readable text was detected on the receipt. Please retake the photo in clear lighting."
                }
            }
        }.onFailure {
            if (isRefreshInReview) {
                viewModel.userNotificationMessage.value = if (isBn) {
                    "রসিদ পুনরায় স্ক্যান করা যায়নি। আবার চেষ্টা করুন।"
                } else {
                    "Could not re-scan receipt. Please try again."
                }
            } else {
                isReceiptNotice = false
                receiptScanError = if (isBn) {
                    "রশিদ স্ক্যান ত্রুটি। পুনরায় চেষ্টা করতে পারেন।"
                } else {
                    "Receipt scan failed. Please try again or enter details manually."
                }
            }
        }
    }

    fun runReceiptOcr(
        uri: Uri? = null,
        bitmap: Bitmap? = null,
        isRefreshInReview: Boolean = false
    ) {
        activeOcrJob?.cancel()
        val runId = activeOcrRunId + 1
        activeOcrRunId = runId
        isScanningReceipt = true
        if (!isRefreshInReview) {
            receiptScanError = null
            voiceOrReceiptNotice = null
            isReceiptNotice = false
        }
        activeOcrJob = coroutineScope.launch {
            try {
                val targetBitmap = when {
                    bitmap != null -> bitmap
                    uri != null -> ReceiptOcrManager.decodeSampledBitmapFromUri(context, uri)
                    else -> null
                }
                if (targetBitmap != null && activeOcrRunId == runId) {
                    capturedReceiptBitmap = targetBitmap
                }

                val result = when {
                    uri != null && bitmap == null -> {
                        val uriResult = ReceiptOcrManager.processReceiptUri(context, uri, accounts, categories)
                        if (uriResult.isSuccess) {
                            uriResult
                        } else if (targetBitmap != null) {
                            ReceiptOcrManager.processReceiptBitmap(targetBitmap, accounts, categories)
                        } else {
                            uriResult
                        }
                    }
                    targetBitmap != null -> {
                        ReceiptOcrManager.processReceiptBitmap(targetBitmap, accounts, categories)
                    }
                    else -> {
                        Result.failure(IllegalStateException("No receipt image available for OCR"))
                    }
                }
                if (activeOcrRunId == runId) {
                    handleOcrResult(result, isRefreshInReview = isRefreshInReview)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (activeOcrRunId == runId) {
                    handleOcrResult(Result.failure(t), isRefreshInReview = isRefreshInReview)
                }
            } finally {
                if (activeOcrRunId == runId) {
                    isScanningReceipt = false
                }
            }
        }
    }

    val previewCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap == null) {
            isScanningReceipt = false
            return@rememberLauncherForActivityResult
        }
        pendingReceiptUriString = null
        capturedReceiptBitmap = bitmap
        runReceiptOcr(uri = null, bitmap = bitmap, isRefreshInReview = false)
    }

    val fullResCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingReceiptUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (!success || uri == null) {
            isScanningReceipt = false
            return@rememberLauncherForActivityResult
        }
        runReceiptOcr(uri = uri, bitmap = null, isRefreshInReview = false)
    }

    fun startCameraCapture() {
        activeOcrJob?.cancel()
        isScanningReceipt = false
        try {
            val dir = File(context.cacheDir, "receipt_captures").apply { mkdirs() }
            val tempFile = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            pendingReceiptUriString = uri.toString()
            fullResCameraLauncher.launch(uri)
        } catch (_: Exception) {
            pendingReceiptUriString = null
            try {
                previewCameraLauncher.launch(null)
            } catch (_: Exception) {
                receiptScanError = if (isBn) {
                    "ক্যামেরা চালু করা যায়নি। আবার চেষ্টা করুন।"
                } else {
                    "Could not open the camera. Please try again."
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isCameraPermissionDenied = false
            receiptScanError = null
            startCameraCapture()
        } else {
            isCameraPermissionDenied = true
            receiptScanError = if (isBn) {
                "রশিদ স্ক্যান করতে ক্যামেরা পারমিশন দেওয়া আবশ্যক।"
            } else {
                "Camera permission is required to capture and scan receipts."
            }
        }
    }

    fun launchCameraFlow() {
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPerm) {
            isCameraPermissionDenied = false
            receiptScanError = null
            startCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val pendingStartReceiptScan by viewModel.pendingStartReceiptScan.collectAsState()
    LaunchedEffect(pendingStartReceiptScan) {
        if (pendingStartReceiptScan) {
            viewModel.pendingStartReceiptScan.value = false
            launchCameraFlow()
        }
    }

    val isShowingAddAccountPage = currentSubScreen == SubScreen.EDIT_ACCOUNT ||
        currentSubScreen == SubScreen.ADJUST_BALANCE

    val triggerExitBack: () -> Unit = {
        if (!isExiting) {
            isExiting = true
            isCalculatorVisible = false
            focusManager.clearFocus()
            keyboardController?.hide()
            viewModel.clearTransactionDraft()
            onBack()
        }
    }

    // Intercept back button to dismiss Add Account page, Add Category page, or calculator if visible
    BackHandler(enabled = (currentSubScreen == SubScreen.ADD_EDIT_TRANSACTION || isShowingAddAccountPage) && !isExiting) {
        when {
            isShowingAddAccountPage -> {
                viewModel.closeSubScreen()
            }
            showAddCategoryPage -> {
                showAddCategoryPage = false
                showCategorySheet = true
            }
            isCalculatorVisible -> {
                commitAndCloseCalculator()
            }
            else -> {
                triggerExitBack()
            }
        }
    }

    val selectedAccount = effectiveAccounts.firstOrNull { it.id == selectedAccountId }
    val selectedToAccount = effectiveAccounts.firstOrNull { it.id == selectedToAccountId }

    val liveEvaluatedAmount = remember(expression) {
        CalculatorEvaluator.evaluate(expression)
    }
    val liveEvaluatedTransferFee = remember(transferFeeExpression) {
        CalculatorEvaluator.evaluate(transferFeeExpression).coerceAtLeast(0.0)
    }

    val formattedDate = remember(selectedDateTimestamp, language) {
        val raw = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date(selectedDateTimestamp))
        DateFormatter.localizeText(raw, language)
    }

    val scrollState = viewModel.rememberScreenScrollState(
        subKey = txToEdit?.id ?: "new",
        screenOverride = SubScreen.ADD_EDIT_TRANSACTION
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    if (currentSubScreen == SubScreen.ADJUST_BALANCE) {
        val accountForAdjust by viewModel.accountForAdjustBalance.collectAsState()
        AdjustBalanceScreen(
            viewModel = viewModel,
            account = accountForAdjust,
            onBack = { viewModel.closeSubScreen() }
        )
    } else if (currentSubScreen == SubScreen.EDIT_ACCOUNT) {
        val accountToEdit by viewModel.accountToEdit.collectAsState()
        EditAccountScreen(
            viewModel = viewModel,
            account = accountToEdit,
            onBack = { viewModel.closeSubScreen() },
            onNavigateToAdjustBalance = { acc -> viewModel.openAdjustBalance(acc) }
        )
    } else if (showAddCategoryPage) {
        AddEditCategoryPanel(
            categoryToEdit = null,
            initialTypeIndex = when (selectedType) {
                TransactionType.INCOME -> 1
                TransactionType.TRANSFER -> 2
                else -> 0
            },
            language = language,
            isDark = isDark,
            allSubcategories = effectiveSubcategories,
            enableSubcategories = extendedSettings.enableSubcategories,
            onBack = {
                showAddCategoryPage = false
                showCategorySheet = true
            },
            onSave = { name, nameBn, isIncome, isTransfer, isActive, iconName, colorHex, newSubnames ->
                val (createdCat, createdSubs) = viewModel.addCategory(
                    name = name,
                    nameBn = nameBn,
                    isIncome = isIncome,
                    isTransfer = isTransfer,
                    isActive = isActive,
                    iconName = iconName,
                    colorHex = colorHex,
                    initialSubcategories = newSubnames
                )
                optimisticCategories = optimisticCategories + createdCat
                if (createdSubs.isNotEmpty()) {
                    optimisticSubcategories = optimisticSubcategories + createdSubs
                }
                if (isIncome && selectedType != TransactionType.INCOME) {
                    selectedType = TransactionType.INCOME
                } else if (!isIncome && !isTransfer && selectedType != TransactionType.EXPENSE) {
                    selectedType = TransactionType.EXPENSE
                }
                newlyCreatedCategoryName = createdCat.name
                showAddCategoryPage = false
                showCategorySheet = true
            },
            onAddSubcategory = { catId, subName ->
                viewModel.addSubcategory(catId, subName, "")
            },
            onDeleteSubcategory = { subId ->
                viewModel.deleteSubcategory(subId)
            }
        )
    } else {
        val isBackdropActive = !isExiting && currentSubScreen == SubScreen.ADD_EDIT_TRANSACTION
        val glassLayout = rememberScrollAwareGlassLayout(
            scrollState = scrollState,
            defaultHeaderHeight = 52.dp,
            extraTopGap = 2.dp,
            bottomNavClearance = 66.dp,
            isActive = isBackdropActive
        )
        val headerPillBg = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.78f)
        val headerPillBorder = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)
        )
        val imeInsets = WindowInsets.ime
        val navBarInsets = WindowInsets.navigationBars
        val density = LocalDensity.current
        val imeBottomBreathingPx = with(density) { 8.dp.roundToPx() }

        BoxWithConstraints(
            modifier = modifier.fillMaxSize()
        ) {
            val imeBottomPx = imeInsets.getBottom(density)
            val navBottomDp = with(density) { navBarInsets.getBottom(density).toDp() }
            var stableViewportHeight by remember(maxWidth) { mutableStateOf(maxHeight) }
            if (imeBottomPx == 0 && maxHeight > 0.dp) {
                stableViewportHeight = maxHeight
            } else if (maxHeight > stableViewportHeight) {
                stableViewportHeight = maxHeight
            }
            val topClearanceDp = glassLayout.contentPadding.calculateTopPadding()
            val availableBodyHeight = (stableViewportHeight - topClearanceDp - navBottomDp - 66.dp).coerceAtLeast(360.dp)
            val adaptiveMetrics = rememberAddTransactionAdaptiveMetrics(
                availableBodyHeight = availableBodyHeight,
                availableWidth = maxWidth,
                selectedType = selectedType
            )
            val sidePadding = ((maxWidth - 600.dp) / 2f).coerceAtLeast(0.dp) + adaptiveMetrics.horizontalPadding
            val closedBottomClearancePx = with(density) {
                (adaptiveMetrics.saveButtonHeight + adaptiveMetrics.saveButtonVerticalPadding * 2).roundToPx()
            }

            // Scrollable Content Underneath Seamless Frosted Header & Pinned Bottom Save Button
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        backdropState = glassLayout.backdropState,
                        contentLayer = glassLayout.contentGraphicsLayer,
                        isActive = isBackdropActive
                    )
                    .imePadding()
                    .verticalScroll(scrollState)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        commitAndCloseCalculator()
                        focusManager.clearFocus()
                    }
                    .padding(horizontal = sidePadding)
                    .padding(top = topClearanceDp)
                    .testTag("add_transaction_scroll_content")
            ) {
                    // Voice or Receipt Feedback Banner
                AnimatedVisibility(
                    visible = voiceOrReceiptNotice != null || isScanningReceipt || receiptScanError != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    when {
                        isScanningReceipt -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .testTag("receipt_scanning_progress")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (isBn) "রশিদ বিশ্লেষণ করা হচ্ছে (অন-ডিভাইস OCR)..." else "Analyzing receipt (on-device OCR)...",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        voiceOrReceiptNotice != null -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IncomeGreen.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .testTag("populated_feedback_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = IncomeGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = voiceOrReceiptNotice!!,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isReceiptNotice) {
                                        TextButton(
                                            onClick = { launchCameraFlow() },
                                            modifier = Modifier.testTag("retake_receipt_button")
                                        ) {
                                            Text(
                                                text = if (isBn) "পুনরায় স্ক্যান" else "Retake",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { voiceOrReceiptNotice = null },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        receiptScanError != null -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .testTag("receipt_scan_error_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = receiptScanError!!,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCameraPermissionDenied) {
                                        TextButton(
                                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                            modifier = Modifier.testTag("grant_camera_permission_button")
                                        ) {
                                            Text(
                                                text = if (isBn) "অনুমতি দিন" else "Grant",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        TextButton(
                                            onClick = { launchCameraFlow() },
                                            modifier = Modifier.testTag("retake_receipt_button")
                                        ) {
                                            Text(
                                                text = if (isBn) "পুনরায় চেষ্টা" else "Retake",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { receiptScanError = null },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(adaptiveMetrics.topSpacer))

                // 2. Segmented Tabs: Expense, Income, Transfer (or locked flow badge for Lent/Borrowed debt records)
                if (selectedType == TransactionType.LEND || selectedType == TransactionType.BORROW) {
                    val isBorrowFlow = selectedType == TransactionType.BORROW
                    val flowAccent = if (isBorrowFlow) IncomeGreen else ExpenseRed
                    val flowLabel = if (isBorrowFlow) {
                        if (isBn) "↓ ঋণ গ্রহণ (ওয়ালেটে যোগ)" else "Borrowed • Added to Wallet"
                    } else {
                        if (isBn) "↑ ঋণ প্রদান (ওয়ালেট থেকে বিয়োগ)" else "Lent • Deducted from Wallet"
                    }
                    Surface(
                        shape = CircleShape,
                        color = flowAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                        border = BorderStroke(1.dp, flowAccent.copy(alpha = if (isDark) 0.35f else 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(adaptiveMetrics.segmentedTabsHeight)
                            .testTag("debt_tx_locked_type_pill")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = flowLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(flowLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = flowAccent
                                )
                            )
                        }
                    }
                } else {
                    TransactionTypeSegmentedTabs(
                        selectedType = selectedType,
                        language = language,
                        height = adaptiveMetrics.segmentedTabsHeight,
                        iconSize = adaptiveMetrics.segmentedTabsIconSize,
                        onSelectType = { newType ->
                            if (newType != selectedType) {
                                selectedType = newType
                                when (newType) {
                                    TransactionType.EXPENSE -> {
                                        val defaultCat = effectiveCategories.firstOrNull { !it.isIncome && !it.isTransfer && it.isActive }
                                            ?: effectiveCategories.firstOrNull { !it.isIncome && !it.isTransfer }
                                        if (defaultCat != null) {
                                            selectedCategoryName = defaultCat.name
                                            selectedSubcategoryName = ""
                                            applyAutoSpendingNature(defaultCat.name)
                                        }
                                    }
                                    TransactionType.INCOME -> {
                                        lastAutoNatureCategory = ""
                                        userManuallyChangedSpendingNature = false
                                        val defaultCat = effectiveCategories.firstOrNull { it.isIncome && it.isActive }
                                            ?: effectiveCategories.firstOrNull { it.isIncome }
                                        if (defaultCat != null) {
                                            selectedCategoryName = defaultCat.name
                                            selectedSubcategoryName = ""
                                        }
                                    }
                                    TransactionType.TRANSFER -> {
                                        lastAutoNatureCategory = ""
                                        userManuallyChangedSpendingNature = false
                                        applyAutoTransferNature(selectedAccountId, selectedToAccountId)
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))

                // 3. Date Selector Card (First field under mode switcher for Expense, Income & Transfer)
                BentoTransactionDateField(
                    label = AppStrings.t("date", language),
                    formattedDate = formattedDate,
                    onClick = {
                        commitAndCloseCalculator()
                        focusManager.clearFocus()
                        showDatePickerDialog = true
                    },
                    testTag = "transaction_date_picker",
                    minHeight = adaptiveMetrics.dateCardMinHeight,
                    badgeSize = adaptiveMetrics.fieldBadgeSize,
                    iconSize = adaptiveMetrics.fieldIconSize,
                    verticalPadding = adaptiveMetrics.fieldVerticalPadding,
                    chevronSize = adaptiveMetrics.chevronSize
                )

                Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))

                // 4. Compact Amount Section (with Prominent In-App Calculator Trigger)
                val isDarkSemantic = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val activeTypeSemantic = when (selectedType) {
                    TransactionType.EXPENSE, TransactionType.LEND -> semanticExpenseColor(isDarkSemantic)
                    TransactionType.INCOME, TransactionType.BORROW -> semanticIncomeColor(isDarkSemantic)
                    TransactionType.TRANSFER -> semanticTransferColor(isDarkSemantic)
                    else -> MaterialTheme.colorScheme.primary
                }
                val calcButtonSemantic = when (selectedType) {
                    TransactionType.EXPENSE, TransactionType.LEND -> semanticExpenseButtonColor(isDarkSemantic)
                    TransactionType.INCOME, TransactionType.BORROW -> semanticIncomeButtonColor(isDarkSemantic)
                    TransactionType.TRANSFER -> semanticTransferColor(isDarkSemantic)
                    else -> MaterialTheme.colorScheme.primary
                }
                val isAmountCalcFocused = isCalculatorVisible && activeCalculatorTarget == AddTxCalculatorTarget.AMOUNT
                val isFeeCalcFocused = isCalculatorVisible && activeCalculatorTarget == AddTxCalculatorTarget.TRANSFER_FEE

                val cleanCardSurface = if (isDarkSemantic) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    Color.White.copy(alpha = 0.94f)
                }
                val amountCardSurface by animateColorAsState(
                    targetValue = if (isAmountCalcFocused) {
                        androidx.compose.ui.graphics.lerp(
                            cleanCardSurface,
                            activeTypeSemantic,
                            if (isDarkSemantic) 0.12f else 0.06f
                        )
                    } else {
                        cleanCardSurface
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "amount_card_surface"
                )
                val feeCardSurface by animateColorAsState(
                    targetValue = if (isFeeCalcFocused) {
                        androidx.compose.ui.graphics.lerp(
                            cleanCardSurface,
                            activeTypeSemantic,
                            if (isDarkSemantic) 0.12f else 0.06f
                        )
                    } else {
                        cleanCardSurface
                    },
                    animationSpec = tween(durationMillis = 180),
                    label = "transfer_fee_card_surface"
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = amountCardSurface,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            activeCalculatorTarget = AddTxCalculatorTarget.AMOUNT
                            isCalculatorVisible = true
                        }
                        .testTag("amount_card_container")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = adaptiveMetrics.amountCardMinHeight)
                            .padding(horizontal = 14.dp, vertical = adaptiveMetrics.amountVerticalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Amount Area: Currency Symbol + Amount Numerals
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    activeCalculatorTarget = AddTxCalculatorTarget.AMOUNT
                                    isCalculatorVisible = true
                                }
                                .testTag("amount_display_field"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val displayStr = formatCalculatorDisplayExpression(expression, language)
                            val hasCalcOp = expression.contains("+") || expression.contains("-") ||
                                    expression.contains("×") || expression.contains("÷") || expression.contains("%")
                            val resolvedAmountFontSize = if (displayStr.length > 11 || hasCalcOp) {
                                adaptiveMetrics.amountLongValueFontSize
                            } else {
                                adaptiveMetrics.amountValueFontSize
                            }

                            Text(
                                text = currencySymbol,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = activeTypeSemantic,
                                    fontSize = adaptiveMetrics.amountCurrencyFontSize,
                                    lineHeight = adaptiveMetrics.amountCurrencyFontSize * 1.12f
                                )
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            AnimatedAmountText(
                                text = displayStr,
                                motionEnabled = motionEnabled,
                                durationMillis = 150
                            ) { animatedDisplayStr ->
                                Text(
                                    text = animatedDisplayStr,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = bilingualFontFamily(animatedDisplayStr, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = resolvedAmountFontSize,
                                        lineHeight = resolvedAmountFontSize * 1.12f,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Show live evaluation preview when doing calculation
                            if (hasCalcOp && liveEvaluatedAmount > 0) {
                                val liveEvalText = " = ${CurrencyFormatter.format(liveEvaluatedAmount, "", language = language)}"
                                AnimatedAmountText(
                                    text = liveEvalText,
                                    motionEnabled = motionEnabled,
                                    durationMillis = 150,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) { animatedLiveEval ->
                                    Text(
                                        text = animatedLiveEval,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = bilingualFontFamily(animatedLiveEval, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = activeTypeSemantic,
                                            fontSize = 16.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Prominent Calculator Keypad Toggle Button
                        Surface(
                            shape = CircleShape,
                            color = if (isAmountCalcFocused) calcButtonSemantic
                            else calcButtonSemantic.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(adaptiveMetrics.calcButtonSize)
                                .clip(CircleShape)
                                .clickable {
                                    if (isAmountCalcFocused) {
                                        commitAndCloseCalculator()
                                    } else {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        activeCalculatorTarget = AddTxCalculatorTarget.AMOUNT
                                        isCalculatorVisible = true
                                    }
                                }
                                .testTag("calculator_toggle_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Toggle Calculator",
                                    tint = if (isAmountCalcFocused) Color.White else calcButtonSemantic,
                                    modifier = Modifier.size(adaptiveMetrics.calcIconSize)
                                )
                            }
                        }
                    }
                }

                // 4b. Transfer Fee Field (Transfer mode only, directly beneath Amount)
                AnimatedVisibility(
                    visible = selectedType == TransactionType.TRANSFER,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))
                        val transferFeeLabel = if (isBn) "ট্রান্সফার ফি" else "Transfer fee"
                        val transferFeeOptionalHint = if (isBn) "ঐচ্ছিক • ০" else "Optional • 0"
                        val hasFeeInput = transferFeeExpression.isNotBlank()
                        val feeDisplayStr = if (hasFeeInput) {
                            formatCalculatorDisplayExpression(transferFeeExpression, language)
                        } else {
                            transferFeeOptionalHint
                        }

                        Text(
                            text = transferFeeLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(transferFeeLabel, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = adaptiveMetrics.sectionLabelFontSize,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(bottom = adaptiveMetrics.labelBottomGap)
                        )

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = feeCardSurface,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    activeCalculatorTarget = AddTxCalculatorTarget.TRANSFER_FEE
                                    isCalculatorVisible = true
                                }
                                .testTag("transfer_fee_input_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = adaptiveMetrics.transferFeeCardMinHeight)
                                    .padding(horizontal = 12.dp, vertical = adaptiveMetrics.transferFeeVerticalPadding),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currencySymbol,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasFeeInput) activeTypeSemantic else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        fontSize = 18.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = feeDisplayStr,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(feeDisplayStr, OutfitFontFamily),
                                        fontWeight = if (hasFeeInput) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 16.sp,
                                        color = if (hasFeeInput) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasFeeInput) {
                                    IconButton(
                                        onClick = { transferFeeExpression = "" },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("clear_transfer_fee_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (isBn) "ফি মুছুন" else "Clear fee",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFeeCalcFocused) calcButtonSemantic
                                    else calcButtonSemantic.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .size(adaptiveMetrics.transferFeeCalcButtonSize)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isFeeCalcFocused) {
                                                commitAndCloseCalculator()
                                            } else {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                activeCalculatorTarget = AddTxCalculatorTarget.TRANSFER_FEE
                                                isCalculatorVisible = true
                                            }
                                        }
                                        .testTag("transfer_fee_calculator_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = if (isBn) "ট্রান্সফার ফি ক্যালকুলেটর" else "Transfer fee calculator",
                                            tint = if (isFeeCalcFocused) Color.White else calcButtonSemantic,
                                            modifier = Modifier.size((adaptiveMetrics.transferFeeCalcButtonSize * 0.50f).coerceIn(17.dp, 20.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(adaptiveMetrics.sectionGap))

                val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val activeTypeAccent = when (selectedType) {
                    TransactionType.EXPENSE, TransactionType.LEND -> semanticExpenseColor(isDarkTheme)
                    TransactionType.INCOME, TransactionType.BORROW -> semanticIncomeColor(isDarkTheme)
                    TransactionType.TRANSFER -> semanticTransferColor(isDarkTheme)
                    else -> MaterialTheme.colorScheme.primary
                }
                val primaryBadgeAccent = MaterialTheme.colorScheme.primary

                // 5. Transaction Name (Directly beneath Amount for Expense/Income, and beneath Transfer Fee for Transfer)
                Column(modifier = Modifier.fillMaxWidth()) {
                    val txNameLabel = AppStrings.t("transaction_name_label", language)
                    Text(
                        text = txNameLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(txNameLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = adaptiveMetrics.sectionLabelFontSize,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.padding(bottom = adaptiveMetrics.labelBottomGap)
                    )

                    BentoTransactionTextField(
                        value = title,
                        onValueChange = {
                            isCalculatorVisible = false
                            title = it
                        },
                        placeholder = AppStrings.t("enter_transaction_name", language),
                        leadingIcon = Icons.Rounded.EditNote,
                        iconTint = if (isDarkTheme) androidx.compose.ui.graphics.lerp(primaryBadgeAccent, Color.White, 0.28f) else primaryBadgeAccent,
                        badgeBackgroundColor = primaryBadgeAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.11f),
                        badgeBorderColor = primaryBadgeAccent.copy(alpha = if (isDarkTheme) 0.32f else 0.20f),
                        activeAccentColor = activeTypeAccent,
                        interactionSource = titleInteractionSource,
                        singleLine = true,
                        onFocusGained = { isCalculatorVisible = false },
                        testTag = "merchant_payee_input",
                        minHeight = adaptiveMetrics.textFieldMinHeight,
                        badgeSize = adaptiveMetrics.fieldBadgeSize,
                        iconSize = adaptiveMetrics.fieldIconSize,
                        verticalPadding = adaptiveMetrics.fieldVerticalPadding
                    )
                }

                Spacer(modifier = Modifier.height(adaptiveMetrics.sectionGap))

                // 6 & 7. Mode-Specific Remaining Fields:
                // - Expense & Income: Category (with inline subcategories) -> Assigned Budget (Expense) -> Wallets / Accounts
                // - Transfer: From Wallet -> To Wallet
                AnimatedContent(
                    targetState = selectedType == TransactionType.TRANSFER,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.84f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    label = "tx_type_wallet_category_crossfade"
                ) { isTransferMode ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (!isTransferMode) {
                            // Category Selection Field + Inline Subcategory Pills (for Expense & Income)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val categoryLabelText = if (isBn) "ক্যাটাগরি" else "Category"
                                Text(
                                    text = categoryLabelText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(categoryLabelText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = adaptiveMetrics.sectionLabelFontSize,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.padding(bottom = adaptiveMetrics.labelBottomGap)
                                )

                                val currentCategory = effectiveCategories.firstOrNull {
                                    it.name.equals(selectedCategoryName, ignoreCase = true) &&
                                        (if (selectedType == TransactionType.INCOME) it.isIncome else (!it.isIncome && !it.isTransfer))
                                } ?: effectiveCategories.firstOrNull {
                                    it.name.equals(selectedCategoryName, ignoreCase = true)
                                }
                                val currentCategorySubs = remember(currentCategory?.id, effectiveSubcategories) {
                                    if (currentCategory == null) emptyList()
                                    else effectiveSubcategories
                                        .filter { it.categoryId == currentCategory.id }
                                        .sortedBy { it.sortOrder }
                                }
                                val currentSubEntity = currentCategorySubs.firstOrNull {
                                    it.name.equals(selectedSubcategoryName, ignoreCase = true)
                                }

                                Surface(
                                    onClick = {
                                        commitAndCloseCalculator()
                                        focusManager.clearFocus()
                                        showCategorySheet = true
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = cleanCardSurface,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("category_field_selector")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = adaptiveMetrics.categoryCardMinHeight)
                                            .padding(horizontal = 12.dp, vertical = adaptiveMetrics.fieldVerticalPadding),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIcon(
                                            iconName = currentCategory?.iconName ?: "category",
                                            colorHex = currentCategory?.colorHex ?: "#6366F1",
                                            size = adaptiveMetrics.categoryIconSize
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        val categoryDisplayName = currentCategory?.getDisplayName(language) ?: selectedCategoryName
                                        val subDisplayName = currentSubEntity?.getDisplayName(language) ?: selectedSubcategoryName
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = categoryDisplayName,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = bilingualFontFamily(categoryDisplayName, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            if (extendedSettings.enableSubcategories && selectedSubcategoryName.isNotBlank()) {
                                                Text(
                                                    text = subDisplayName,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = bilingualFontFamily(subDisplayName, OutfitFontFamily),
                                                        fontSize = 11.5.sp,
                                                        color = MaterialTheme.colorScheme.primary
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.size(adaptiveMetrics.chevronSize)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                    contentDescription = if (isBn) "ক্যাটাগরি নির্বাচন করুন" else "Select Category",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size((adaptiveMetrics.chevronSize * 0.40f).coerceIn(10.dp, 13.dp))
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Assigned Budget Preview (Expense mode only, directly beneath Category)
                            AnimatedVisibility(
                                visible = selectedType == TransactionType.EXPENSE,
                                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))
                                    AssignedBudgetPreviewCard(
                                        budgets = budgets,
                                        transactions = transactions,
                                        selectedCategoryName = selectedCategoryName,
                                        selectedSubcategoryName = if (extendedSettings.enableSubcategories) selectedSubcategoryName else "",
                                        selectedDateTimestamp = selectedDateTimestamp,
                                        pendingAmount = liveEvaluatedAmount,
                                        excludeFromBudgets = excludeFromBudgets,
                                        editingTransactionId = txToEdit?.id,
                                        currencySymbol = currencySymbol,
                                        language = language,
                                        assignedBudgetIds = assignedBudgetIds,
                                        billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay,
                                        minHeight = adaptiveMetrics.budgetCardMinHeight,
                                        iconBadgeSize = adaptiveMetrics.budgetIconBadgeSize,
                                        iconSize = adaptiveMetrics.budgetIconSize,
                                        verticalPadding = adaptiveMetrics.budgetVerticalPadding,
                                        onClick = {
                                            commitAndCloseCalculator()
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            showAssignedBudgetsSheet = true
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(adaptiveMetrics.sectionGap))

                            // Wallets / Accounts Selector
                            WalletRowSelector(
                                label = if (isBn) "ওয়ালেট / অ্যাকাউন্ট" else "Wallet / Account",
                                selectedAccountId = selectedAccountId,
                                accounts = if (selectedType == TransactionType.EXPENSE) spendableAccounts else effectiveAccounts,
                                currencySymbol = currencySymbol,
                                onSelectAccount = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    userManuallyChangedWallet = true
                                    selectedAccountId = it.id
                                },
                                onViewAllWallets = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    showSourceWalletSheet = true
                                },
                                testTagPrefix = "tx_wallet",
                                labelFontSize = adaptiveMetrics.sectionLabelFontSize,
                                headerGap = adaptiveMetrics.walletHeaderGap,
                                cardWidth = adaptiveMetrics.walletCardWidth,
                                cardMinHeight = adaptiveMetrics.walletCardMinHeight,
                                iconSize = adaptiveMetrics.walletIconSize,
                                checkBadgeSize = adaptiveMetrics.walletCheckBadgeSize,
                                cardHorizontalPadding = adaptiveMetrics.walletCardHorizontalPadding,
                                cardVerticalPadding = adaptiveMetrics.walletCardVerticalPadding,
                                nameFontSize = adaptiveMetrics.walletNameFontSize,
                                balanceFontSize = adaptiveMetrics.walletBalanceFontSize
                            )

                            // Spending Nature Selector (Expense mode only, aligned below Wallet & above Save just like Transfer Nature)
                            AnimatedVisibility(
                                visible = selectedType == TransactionType.EXPENSE,
                                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                                exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))
                                    SpendingNatureSelector(
                                        selectedNature = selectedSpendingNature,
                                        isManualOverride = userManuallyChangedSpendingNature,
                                        language = language,
                                        adaptiveMetrics = adaptiveMetrics,
                                        onSelectNature = { picked ->
                                            commitAndCloseCalculator()
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            selectedSpendingNature = picked
                                            userManuallyChangedSpendingNature = true
                                        }
                                    )
                                }
                            }
                        } else {
                            // Transfer: From Wallet
                            WalletRowSelector(
                                label = if (isBn) "উৎস ওয়ালেট" else "From Wallet",
                                selectedAccountId = selectedAccountId,
                                accounts = effectiveAccounts,
                                currencySymbol = currencySymbol,
                                onSelectAccount = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    userManuallyChangedWallet = true
                                    selectedAccountId = it.id
                                    if (selectedToAccountId == it.id) {
                                        val other = effectiveAccounts.firstOrNull { acc -> !acc.isHidden && acc.id != it.id }
                                        selectedToAccountId = other?.id ?: ""
                                    }
                                    applyAutoTransferNature(it.id, selectedToAccountId)
                                },
                                onViewAllWallets = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    showSourceWalletSheet = true
                                },
                                testTagPrefix = "transfer_from_wallet",
                                labelFontSize = adaptiveMetrics.sectionLabelFontSize,
                                headerGap = adaptiveMetrics.walletHeaderGap,
                                cardWidth = adaptiveMetrics.walletCardWidth,
                                cardMinHeight = adaptiveMetrics.walletCardMinHeight,
                                iconSize = adaptiveMetrics.walletIconSize,
                                checkBadgeSize = adaptiveMetrics.walletCheckBadgeSize,
                                cardHorizontalPadding = adaptiveMetrics.walletCardHorizontalPadding,
                                cardVerticalPadding = adaptiveMetrics.walletCardVerticalPadding,
                                nameFontSize = adaptiveMetrics.walletNameFontSize,
                                balanceFontSize = adaptiveMetrics.walletBalanceFontSize
                            )

                            Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))

                            // Transfer: To Wallet (source wallet is excluded & unselectable)
                            WalletRowSelector(
                                label = if (isBn) "গন্তব্য ওয়ালেট" else "To Wallet",
                                selectedAccountId = selectedToAccountId,
                                accounts = effectiveAccounts,
                                currencySymbol = currencySymbol,
                                excludedAccountId = selectedAccountId,
                                onSelectAccount = {
                                    if (it.id == selectedAccountId) return@WalletRowSelector
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    userManuallyChangedWallet = true
                                    selectedToAccountId = it.id
                                    applyAutoTransferNature(selectedAccountId, it.id)
                                },
                                onViewAllWallets = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    showDestinationWalletSheet = true
                                },
                                testTagPrefix = "transfer_to_wallet",
                                labelFontSize = adaptiveMetrics.sectionLabelFontSize,
                                headerGap = adaptiveMetrics.walletHeaderGap,
                                cardWidth = adaptiveMetrics.walletCardWidth,
                                cardMinHeight = adaptiveMetrics.walletCardMinHeight,
                                iconSize = adaptiveMetrics.walletIconSize,
                                checkBadgeSize = adaptiveMetrics.walletCheckBadgeSize,
                                cardHorizontalPadding = adaptiveMetrics.walletCardHorizontalPadding,
                                cardVerticalPadding = adaptiveMetrics.walletCardVerticalPadding,
                                nameFontSize = adaptiveMetrics.walletNameFontSize,
                                balanceFontSize = adaptiveMetrics.walletBalanceFontSize
                            )

                            Spacer(modifier = Modifier.height(adaptiveMetrics.compactGap))

                            TransferNatureSelector(
                                selectedNature = selectedTransferNature,
                                isManualOverride = userManuallyChangedTransferNature,
                                language = language,
                                adaptiveMetrics = adaptiveMetrics,
                                onSelectNature = { picked ->
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    selectedTransferNature = picked
                                    userManuallyChangedTransferNature = true
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(adaptiveMetrics.bottomBreathingSpacer))

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val imeBottom = imeInsets.getBottom(this)
                            val navBottom = navBarInsets.getBottom(this)
                            val closedBottom = navBottom + closedBottomClearancePx
                            val resolvedBottom = (closedBottom - imeBottom).coerceAtLeast(imeBottomBreathingPx)
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = resolvedBottom, maxHeight = resolvedBottom)
                            )
                            layout(placeable.width, placeable.height) {
                                placeable.placeRelative(0, 0)
                            }
                        }
                )
            }

            // 8. Always-Pinned Bottom Save Pill Button (Dimmed & Disabled Until All Required Fields Are Validly Filled)
            val finalAmountToSave = if (liveEvaluatedAmount > 0) liveEvaluatedAmount else CalculatorEvaluator.evaluate(expression)
            val finalTransferFeeToSave = if (selectedType == TransactionType.TRANSFER) {
                (if (liveEvaluatedTransferFee > 0) liveEvaluatedTransferFee else CalculatorEvaluator.evaluate(transferFeeExpression)).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val isDebtLinked = !linkedDebtId.isNullOrBlank()
            val hasValidTitle = title.trim().isNotEmpty()
            val hasValidCategory = selectedType == TransactionType.TRANSFER || selectedCategoryName.trim().isNotEmpty()
            val isValidAccountSelection = if (selectedType == TransactionType.TRANSFER) {
                selectedAccountId.isNotBlank() && selectedToAccountId.isNotBlank() && selectedAccountId != selectedToAccountId
            } else {
                selectedAccountId.isNotBlank() || isDebtLinked
            }
            val saveButtonEnabled = finalAmountToSave > 0.0 && hasValidTitle && hasValidCategory && isValidAccountSelection
            val activeSaveColor = when (selectedType) {
                TransactionType.EXPENSE, TransactionType.LEND -> semanticExpenseButtonColor(isDark)
                TransactionType.INCOME, TransactionType.BORROW -> semanticIncomeButtonColor(isDark)
                TransactionType.TRANSFER -> semanticTransferColor(isDark)
                else -> MaterialTheme.colorScheme.primary
            }
            val disabledSaveContainerColor = if (isDark) Color(0xFF282D3E) else Color(0xFFE2E6EF)
            val disabledSaveContentColor = if (isDark) Color.White.copy(alpha = 0.45f) else Color(0xFF64748B)
            val animatedSaveContainerColor by animateColorAsState(
                targetValue = if (saveButtonEnabled) activeSaveColor else disabledSaveContainerColor,
                animationSpec = tween(durationMillis = 200),
                label = "save_button_container_color"
            )
            val animatedSaveContentColor by animateColorAsState(
                targetValue = if (saveButtonEnabled) Color.White else disabledSaveContentColor,
                animationSpec = tween(durationMillis = 200),
                label = "save_button_content_color"
            )

            val saveButtonPulseScale by animateFloatAsState(
                targetValue = if (isSaveSuccess && motionEnabled) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "save_tx_pulse_scale"
            )

            Button(
                onClick = {
                    if (isExiting || isSaveSuccess || !saveButtonEnabled) return@Button
                    isExiting = true
                    isCalculatorVisible = false
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    val effectiveSubcategoryToSave = if (
                        selectedType == TransactionType.TRANSFER || !extendedSettings.enableSubcategories
                    ) {
                        ""
                    } else {
                        selectedSubcategoryName
                    }
                    val cleanTitle = title.trim()
                    viewModel.saveTransaction(
                        id = txToEdit?.id,
                        type = selectedType,
                        amount = finalAmountToSave,
                        title = cleanTitle,
                        category = if (selectedType == TransactionType.TRANSFER) "Transfer" else selectedCategoryName,
                        subcategory = effectiveSubcategoryToSave,
                        accountId = selectedAccountId,
                        toAccountId = if (selectedType == TransactionType.TRANSFER) selectedToAccountId else null,
                        timestamp = selectedDateTimestamp,
                        notes = notes,
                        debtId = linkedDebtId,
                        excludeFromBudgets = if (selectedType == TransactionType.EXPENSE) excludeFromBudgets else false,
                        assignedBudgetIds = if (selectedType == TransactionType.EXPENSE && !excludeFromBudgets) assignedBudgetIds else emptySet(),
                        spendingNature = when (selectedType) {
                            TransactionType.EXPENSE -> selectedSpendingNature
                            TransactionType.TRANSFER -> selectedTransferNature
                            else -> null
                        },
                        explicitInternalTransfer = selectedType == TransactionType.TRANSFER && selectedTransferNature == null
                    )
                    // Record optional transfer fee as a separate Expense from source wallet when creating a Transfer
                    if (selectedType == TransactionType.TRANSFER && txToEdit == null && finalTransferFeeToSave > 0.0) {
                        val feeCategoryName = effectiveCategories.firstOrNull {
                            it.id == "cat_transfer_fee" ||
                                it.name.contains("transfer fee", ignoreCase = true) ||
                                it.name.contains("fee", ignoreCase = true)
                        }?.name ?: "Bank & Transfer Fees"
                        val feeTitle = if (isBn) "$cleanTitle (ট্রান্সফার ফি)" else "$cleanTitle (Transfer Fee)"
                        viewModel.saveTransaction(
                            id = null,
                            type = TransactionType.EXPENSE,
                            amount = finalTransferFeeToSave,
                            title = feeTitle,
                            category = feeCategoryName,
                            subcategory = "",
                            accountId = selectedAccountId,
                            toAccountId = null,
                            timestamp = selectedDateTimestamp,
                            notes = if (isBn) "ট্রান্সফার ফি" else "Transfer fee",
                            debtId = null,
                            excludeFromBudgets = false,
                            assignedBudgetIds = emptySet()
                        )
                    }
                    viewModel.clearTransactionDraft()
                    if (motionEnabled) {
                        isSaveSuccess = true
                    } else {
                        onBack()
                    }
                },
                enabled = saveButtonEnabled || isSaveSuccess,
                shape = RoundedCornerShape(26.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 2.dp,
                    disabledElevation = 0.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = animatedSaveContainerColor,
                    contentColor = animatedSaveContentColor,
                    disabledContainerColor = animatedSaveContainerColor,
                    disabledContentColor = animatedSaveContentColor
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(3f)
                    .navigationBarsPadding()
                    .padding(horizontal = sidePadding, vertical = adaptiveMetrics.saveButtonVerticalPadding)
                    .fillMaxWidth()
                    .height(adaptiveMetrics.saveButtonHeight)
                    .graphicsLayer {
                        scaleX = saveButtonPulseScale
                        scaleY = saveButtonPulseScale
                    }
                    .testTag("save_transaction_button")
            ) {
                val saveButtonText = if (txToEdit != null) {
                    if (isBn) "লেনদেন আপডেট করুন" else "Update transaction"
                } else {
                    when (selectedType) {
                        TransactionType.EXPENSE -> if (isBn) "ব্যয় সংরক্ষণ করুন" else "Save expense"
                        TransactionType.INCOME -> if (isBn) "আয় সংরক্ষণ করুন" else "Save income"
                        TransactionType.TRANSFER -> if (isBn) "স্থানান্তর সম্পন্ন করুন" else "Save transfer"
                        else -> if (isBn) "সংরক্ষণ করুন" else "Save transaction"
                    }
                }
                val savedFeedbackLabel = if (isBn) "সংরক্ষিত" else "Saved"
                if (!motionEnabled) {
                    Text(
                        text = saveButtonText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(saveButtonText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = animatedSaveContentColor,
                            fontSize = 16.sp
                        )
                    )
                } else {
                    AnimatedContent(
                        targetState = isSaveSuccess,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f)))
                                .togetherWith(fadeOut(tween(100)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "save_tx_button_content"
                    ) { succeeded ->
                        if (succeeded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = savedFeedbackLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = savedFeedbackLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(savedFeedbackLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 16.sp
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = saveButtonText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = bilingualFontFamily(saveButtonText, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = animatedSaveContentColor,
                                    fontSize = 16.sp
                                )
                            )
                        }
                    }
                }
            }

            // 1. Pinned Top Header Row: Seamless Transparent at rest, Soft Feathered Frosted Glass on scroll
            ScrollAwareFixedHeader(
                layoutState = glassLayout,
                testTag = "add_transaction_fixed_header",
                modifier = Modifier
                    .zIndex(2f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        commitAndCloseCalculator()
                        focusManager.clearFocus()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Close ✕ button
                    Surface(
                        shape = CircleShape,
                        color = headerPillBg,
                        border = headerPillBorder,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("btn_close_transaction"),
                        onClick = triggerExitBack
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Compact, consistent Heading
                    val headingText = if (txToEdit != null) {
                        when (selectedType) {
                            TransactionType.EXPENSE -> if (isBn) "ব্যয় সম্পাদনা" else "Edit Expense"
                            TransactionType.INCOME -> if (isBn) "আয় সম্পাদনা" else "Edit Income"
                            TransactionType.TRANSFER -> if (isBn) "স্থানান্তর সম্পাদনা" else "Edit Transfer"
                            else -> if (isBn) "লেনদেন সম্পাদনা" else "Edit Transaction"
                        }
                    } else {
                        when (selectedType) {
                            TransactionType.EXPENSE -> if (isBn) "নতুন ব্যয়" else "New Expense"
                            TransactionType.INCOME -> if (isBn) "নতুন আয়" else "New Income"
                            TransactionType.TRANSFER -> if (isBn) "নতুন স্থানান্তর" else "New Transfer"
                            else -> if (isBn) "নতুন লেনদেন" else "New Transaction"
                        }
                    }
                    Text(
                        text = headingText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = bilingualFontFamily(headingText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    // Right action icons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Camera for receipt OCR
                        Surface(
                            shape = CircleShape,
                            color = headerPillBg,
                            border = headerPillBorder,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .testTag("receipt_camera_button"),
                            onClick = {
                                commitAndCloseCalculator()
                                focusManager.clearFocus()
                                launchCameraFlow()
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = if (isBn) "রশিদ স্ক্যান করুন" else "Scan Receipt",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Mic for voice input
                        Surface(
                            shape = CircleShape,
                            color = headerPillBg,
                            border = headerPillBorder,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .testTag("voice_input_button"),
                            onClick = {
                                commitAndCloseCalculator()
                                focusManager.clearFocus()
                                showVoiceDialog = true
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = if (isBn) "ভয়েস ইনপুট" else "Voice Input",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Delete button if editing
                        if (txToEdit != null) {
                            Surface(
                                shape = CircleShape,
                                color = ExpenseRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.22f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.size(38.dp),
                                onClick = {
                                    commitAndCloseCalculator()
                                    focusManager.clearFocus()
                                    showDeleteConfirm = true
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Transaction",
                                        tint = ExpenseRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 10. Modal Dim Scrim + Calculator Bottom Sheet Overlay (commits exact amount before closing)
            val scrimTargetColor = when {
                !isCalculatorVisible -> Color.Transparent
                isDark -> Color.Black.copy(alpha = 0.62f)
                else -> Color.Black.copy(alpha = 0.42f)
            }
            val animatedScrimColor by animateColorAsState(
                targetValue = scrimTargetColor,
                animationSpec = tween(durationMillis = if (motionEnabled) 200 else 0, easing = FastOutSlowInEasing),
                label = "calculator_modal_dim_scrim"
            )

            if (isCalculatorVisible || animatedScrimColor.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(9f)
                        .background(animatedScrimColor)
                        .testTag("calculator_modal_scrim")
                )
            }

            AnimatedVisibility(
                visible = isCalculatorVisible,
                enter = if (motionEnabled) {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 160))
                } else {
                    EnterTransition.None
                },
                exit = if (motionEnabled) {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 140))
                } else {
                    ExitTransition.None
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .zIndex(10f)
            ) {
                CalculatorKeypad(
                    expression = if (activeCalculatorTarget == AddTxCalculatorTarget.TRANSFER_FEE) transferFeeExpression else expression,
                    onExpressionChange = { nextExpr ->
                        if (activeCalculatorTarget == AddTxCalculatorTarget.TRANSFER_FEE) {
                            transferFeeExpression = nextExpr
                        } else {
                            expression = nextExpr
                        }
                    },
                    onDone = { evaluated ->
                        if (activeCalculatorTarget == AddTxCalculatorTarget.TRANSFER_FEE) {
                            transferFeeExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
                        } else {
                            expression = formatEvaluatedNumber(evaluated)
                        }
                        isCalculatorVisible = false
                    },
                    onDismiss = commitAndCloseCalculator,
                    language = language,
                    currencySymbol = currencySymbol
                )
            }
        }
    }

    // Category Selection Modal Bottom Sheet
    if (showCategorySheet && !showAddCategoryPage && !isShowingAddAccountPage) {
        CategorySelectionBottomSheet(
            selectedCategoryName = selectedCategoryName,
            selectedSubcategoryName = if (extendedSettings.enableSubcategories) selectedSubcategoryName else "",
            selectedType = selectedType,
            categories = effectiveCategories,
            subcategories = effectiveSubcategories,
            language = language,
            enableSubcategories = extendedSettings.enableSubcategories,
            onTypeChanged = { nextType ->
                if (selectedType != TransactionType.LEND && selectedType != TransactionType.BORROW) {
                    selectedType = nextType
                    if (nextType == TransactionType.INCOME) {
                        lastAutoNatureCategory = ""
                        userManuallyChangedSpendingNature = false
                    }
                }
            },
            onCategorySelected = { catName, subName ->
                selectedCategoryName = catName
                selectedSubcategoryName = if (extendedSettings.enableSubcategories) subName else ""
                if (selectedType == TransactionType.EXPENSE) {
                    applyAutoSpendingNature(catName)
                }
                showCategorySheet = false
            },
            onAddNewCategory = {
                showCategorySheet = false
                showAddCategoryPage = true
            },
            onDismiss = { showCategorySheet = false },
            newlyAddedCategoryName = newlyCreatedCategoryName,
            transactions = transactions,
            categorySortTypes = categorySortTypes
        )
    }

    // View Wallet Bottom Sheet (Source Wallet)
    if (showSourceWalletSheet && !isShowingAddAccountPage) {
        WalletSelectionBottomSheet(
            title = if (selectedType == TransactionType.TRANSFER) (if (isBn) "উৎস ওয়ালেট নির্বাচন করুন" else "Select Source Wallet")
                    else (if (isBn) "ওয়ালেট নির্বাচন করুন" else "Select Wallet"),
            selectedAccountId = selectedAccountId,
            accounts = if (selectedType == TransactionType.EXPENSE) spendableAccounts else effectiveAccounts,
            currencySymbol = currencySymbol,
            onSelectAccount = {
                userManuallyChangedWallet = true
                selectedAccountId = it.id
                if (selectedType == TransactionType.TRANSFER) {
                    if (selectedToAccountId == it.id) {
                        val other = effectiveAccounts.firstOrNull { acc -> !acc.isHidden && acc.id != it.id }
                        selectedToAccountId = other?.id ?: ""
                    }
                    applyAutoTransferNature(it.id, selectedToAccountId)
                }
            },
            onDismiss = { showSourceWalletSheet = false },
            onAddAccount = {
                isCalculatorVisible = false
                viewModel.openAddAccountFromTransaction(
                    currentDraftSnapshot(
                        overrideWalletSheet = ActiveWalletSheet.SOURCE,
                        overrideCalculatorVisible = false
                    )
                )
            }
        )
    }

    // View Wallet Bottom Sheet (Destination Wallet for Transfer)
    if (showDestinationWalletSheet && !isShowingAddAccountPage) {
        WalletSelectionBottomSheet(
            title = if (isBn) "গন্তব্য ওয়ালেট নির্বাচন করুন" else "Select Destination Wallet",
            selectedAccountId = selectedToAccountId,
            accounts = effectiveAccounts,
            currencySymbol = currencySymbol,
            excludedAccountId = selectedAccountId,
            onSelectAccount = {
                if (it.id == selectedAccountId) return@WalletSelectionBottomSheet
                userManuallyChangedWallet = true
                selectedToAccountId = it.id
                if (selectedType == TransactionType.TRANSFER) {
                    applyAutoTransferNature(selectedAccountId, it.id)
                }
            },
            onDismiss = { showDestinationWalletSheet = false },
            onAddAccount = {
                isCalculatorVisible = false
                viewModel.openAddAccountFromTransaction(
                    currentDraftSnapshot(
                        overrideWalletSheet = ActiveWalletSheet.DESTINATION,
                        overrideCalculatorVisible = false
                    )
                )
            }
        )
    }

    // Date Picker Dialog
    if (showDatePickerDialog) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = selectedDateTimestamp,
            language = language,
            firstDayOfWeek = extendedSettings.startOfWeek,
            onDateSelected = { pickedMillis ->
                selectedDateTimestamp = pickedMillis
                showDatePickerDialog = false
            },
            onDismissRequest = { showDatePickerDialog = false }
        )
    }

    // Delete Confirmation Dialog
    val currentTx = txToEdit
    if (showDeleteConfirm && currentTx != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isBn) "লেনদেন মুছবেন?" else "Delete Transaction?") },
            text = {
                Text(
                    if (isBn) "আপনি কি নিশ্চিতভাবে \"${currentTx.title}\" লেনদেনটি মুছে ফেলতে চান? অ্যাকাউন্টের ব্যালেন্স সেই অনুযায়ী সমন্বয় করা হবে।"
                    else "Are you sure you want to permanently delete \"${currentTx.title}\"? Account balances will be updated accordingly."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isExiting) return@Button
                        isExiting = true
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        viewModel.deleteTransaction(currentTx.id)
                        showDeleteConfirm = false
                        viewModel.clearTransactionDraft()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(if (isBn) "মুছুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Receipt OCR Review Dialog (never saves automatically)
    val activeReceiptReview = pendingReceiptReview
    if (activeReceiptReview != null) {
        ReceiptReviewDialog(
            parsedReceipt = activeReceiptReview,
            receiptBitmap = capturedReceiptBitmap,
            isProcessingOcr = isScanningReceipt,
            isBangla = isBn,
            currencySymbol = currencySymbol,
            accounts = accounts,
            categories = com.example.ui.util.CategoryOrderingUtil.sortCategoriesForType(
                categories = categories,
                type = TransactionType.EXPENSE,
                sortTypes = categorySortTypes,
                transactions = transactions,
                activeOnly = true
            ),
            defaultAccountId = selectedAccountId,
            enableSubcategories = extendedSettings.enableSubcategories,
            onRotateReceipt = {
                val bmp = capturedReceiptBitmap ?: return@ReceiptReviewDialog
                if (isScanningReceipt) return@ReceiptReviewDialog
                activeOcrJob?.cancel()
                val runId = activeOcrRunId + 1
                activeOcrRunId = runId
                isScanningReceipt = true
                activeOcrJob = coroutineScope.launch {
                    try {
                        val rotated = withContext(Dispatchers.Default) {
                            ReceiptOcrManager.rotateBitmap(bmp, 90f)
                        }
                        if (activeOcrRunId == runId) {
                            capturedReceiptBitmap = rotated
                        }
                        val res = ReceiptOcrManager.processReceiptBitmap(rotated, accounts, categories)
                        if (activeOcrRunId == runId) {
                            handleOcrResult(res, isRefreshInReview = true)
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        if (activeOcrRunId == runId) {
                            handleOcrResult(Result.failure(t), isRefreshInReview = true)
                        }
                    } finally {
                        if (activeOcrRunId == runId) {
                            isScanningReceipt = false
                        }
                    }
                }
            },
            onRescanReceipt = {
                if (isScanningReceipt) return@ReceiptReviewDialog
                val currentBmp = capturedReceiptBitmap
                val currentUri = pendingReceiptUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
                if (currentBmp != null || currentUri != null) {
                    runReceiptOcr(
                        uri = currentUri,
                        bitmap = currentBmp,
                        isRefreshInReview = true
                    )
                } else {
                    pendingReceiptReview = null
                    launchCameraFlow()
                }
            },
            onRetakeReceipt = {
                activeOcrJob?.cancel()
                isScanningReceipt = false
                pendingReceiptReview = null
                launchCameraFlow()
            },
            onCopyExtractedText = {
                viewModel.userNotificationMessage.value = if (isBn) {
                    "রসিদের টেক্সট কপি হয়েছে"
                } else {
                    "Extracted receipt text copied"
                }
            },
            onApplyToForm = { confirmedDraft ->
                activeOcrJob?.cancel()
                isScanningReceipt = false
                pendingReceiptReview = null
                val filledFields = mutableListOf<String>()
                if (confirmedDraft.amount > 0.0) {
                    expression = if (confirmedDraft.amount % 1.0 == 0.0) {
                        confirmedDraft.amount.toLong().toString()
                    } else {
                        String.format(Locale.US, "%.2f", confirmedDraft.amount)
                    }
                    filledFields.add(if (isBn) "পরিমাণ: $currencySymbol$expression" else "Amount: $currencySymbol$expression")
                }
                if (confirmedDraft.title.isNotBlank()) {
                    title = confirmedDraft.title
                    filledFields.add(if (isBn) "বিবরণ: $title" else "Title: $title")
                }
                if (confirmedDraft.dateMillis != null) {
                    selectedDateTimestamp = confirmedDraft.dateMillis
                    filledFields.add(if (isBn) "তারিখ" else "Date")
                }
                if (confirmedDraft.categoryName.isNotBlank()) {
                    if (selectedCategoryName != confirmedDraft.categoryName) {
                        selectedSubcategoryName = ""
                    }
                    selectedCategoryName = confirmedDraft.categoryName
                    if (extendedSettings.enableSubcategories && confirmedDraft.subcategoryName.isNotBlank()) {
                        selectedSubcategoryName = confirmedDraft.subcategoryName
                    } else if (!extendedSettings.enableSubcategories) {
                        selectedSubcategoryName = ""
                    }
                    filledFields.add(if (isBn) "ক্যাটাগরি: $selectedCategoryName" else "Category: $selectedCategoryName")
                }
                if (confirmedDraft.accountId.isNotBlank()) {
                    selectedAccountId = confirmedDraft.accountId
                }
                if (notes.isBlank() && confirmedDraft.notes.isNotBlank()) {
                    notes = confirmedDraft.notes
                }
                selectedType = TransactionType.EXPENSE
                applyAutoSpendingNature(selectedCategoryName)
                isReceiptNotice = true
                receiptScanError = null
                voiceOrReceiptNotice = if (isBn) {
                    "✓ রসিদ থেকে তথ্য পূরণ হয়েছে (${filledFields.joinToString(", ")})। সংরক্ষণের আগে যাচাই করুন।"
                } else {
                    "✓ Populated from reviewed receipt (${filledFields.joinToString(", ")}). Tap Save when ready."
                }
            },
            onConfirmAndSave = { confirmedDraft ->
                activeOcrJob?.cancel()
                isScanningReceipt = false
                pendingReceiptReview = null
                viewModel.saveTransaction(
                    id = txToEdit?.id,
                    type = TransactionType.EXPENSE,
                    amount = confirmedDraft.amount,
                    title = confirmedDraft.title,
                    category = confirmedDraft.categoryName,
                    subcategory = if (extendedSettings.enableSubcategories) confirmedDraft.subcategoryName else "",
                    accountId = confirmedDraft.accountId.ifBlank { selectedAccountId },
                    toAccountId = null,
                    timestamp = confirmedDraft.dateMillis ?: selectedDateTimestamp,
                    notes = confirmedDraft.notes,
                    debtId = linkedDebtId,
                    excludeFromBudgets = excludeFromBudgets,
                    assignedBudgetIds = if (!excludeFromBudgets) assignedBudgetIds else emptySet(),
                    spendingNature = resolveAutoSpendingNature(confirmedDraft.categoryName)
                )
                viewModel.userNotificationMessage.value = if (isBn) {
                    "রসিদ থেকে খরচ সংরক্ষিত হয়েছে"
                } else {
                    "Expense saved from receipt"
                }
                isExiting = true
                focusManager.clearFocus()
                keyboardController?.hide()
                onBack()
            },
            onDismiss = {
                activeOcrJob?.cancel()
                isScanningReceipt = false
                pendingReceiptReview = null
            }
        )
    }

    if (showAssignedBudgetsSheet) {
        AssignedBudgetsPickerSheet(
            budgets = budgets,
            transactions = transactions,
            selectedCategoryName = selectedCategoryName,
            selectedSubcategoryName = if (extendedSettings.enableSubcategories) selectedSubcategoryName else "",
            selectedDateTimestamp = selectedDateTimestamp,
            editingTransactionId = txToEdit?.id,
            assignedBudgetIds = assignedBudgetIds,
            currencySymbol = currencySymbol,
            language = language,
            onAssignedBudgetIdsChange = { nextIds ->
                assignedBudgetIds = nextIds
                val hasConcreteBudget = nextIds.any { token ->
                    val clean = token.trim()
                    clean.isNotEmpty() && !clean.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true)
                }
                if (hasConcreteBudget && excludeFromBudgets) {
                    excludeFromBudgets = false
                }
            },
            onDismiss = { showAssignedBudgetsSheet = false },
            categories = effectiveCategories,
            billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay
        )
    }

    // Voice Input Dialog with Review Transaction Step
    if (showVoiceDialog) {
        VoiceTransactionDialog(
            viewModel = viewModel,
            onDismiss = { showVoiceDialog = false },
            onApplyDraftToForm = { parsed ->
                showVoiceDialog = false
                val populated = mutableListOf<String>()

                if (parsed.hasConfidentAmount && parsed.amount > 0.0) {
                    expression = if (parsed.amount % 1.0 == 0.0) parsed.amount.toLong().toString()
                    else String.format(Locale.US, "%.2f", parsed.amount)
                    populated.add(if (isBn) "পরিমাণ: $currencySymbol$expression" else "Amount: $currencySymbol$expression")
                }
                if (parsed.hasConfidentDescription && parsed.description.isNotBlank()) {
                    title = parsed.description
                    populated.add(if (isBn) "বিবরণ: $title" else "Title: $title")
                }
                if (parsed.hasConfidentCategory && parsed.categoryName.isNotBlank()) {
                    selectedCategoryName = parsed.categoryName
                    if (extendedSettings.enableSubcategories && parsed.subcategoryName.isNotBlank()) {
                        selectedSubcategoryName = parsed.subcategoryName
                    } else if (!extendedSettings.enableSubcategories) {
                        selectedSubcategoryName = ""
                    }
                    populated.add(if (isBn) "ক্যাটাগরি: $selectedCategoryName" else "Category: $selectedCategoryName")
                }
                if (parsed.hasConfidentAccount && parsed.matchedAccountId != null) {
                    selectedAccountId = parsed.matchedAccountId
                    userManuallyChangedWallet = true
                    val accName = accounts.firstOrNull { it.id == parsed.matchedAccountId }?.name
                    if (accName != null) {
                        populated.add(if (isBn) "ওয়ালেট: $accName" else "Wallet: $accName")
                    }
                }
                if (parsed.type == TransactionType.TRANSFER && parsed.matchedToAccountId != null) {
                    selectedToAccountId = parsed.matchedToAccountId
                }
                if (parsed.hasConfidentDate && parsed.dateMillis != null) {
                    selectedDateTimestamp = parsed.dateMillis
                }
                if (parsed.type != selectedType) {
                    selectedType = parsed.type
                }
                if (parsed.type == TransactionType.EXPENSE) {
                    applyAutoSpendingNature(selectedCategoryName)
                } else if (parsed.type == TransactionType.TRANSFER) {
                    applyAutoTransferNature(selectedAccountId, selectedToAccountId)
                }
                if (notes.isBlank() && parsed.rawText.isNotBlank()) {
                    notes = "Voice: \"${parsed.rawText}\""
                }

                isReceiptNotice = false
                if (populated.isNotEmpty()) {
                    receiptScanError = null
                    voiceOrReceiptNotice = if (isBn) {
                        "✓ ভয়েস ইনপুট থেকে তথ্য পূরণ হয়েছে (${populated.joinToString(", ")})। অনুগ্রহ করে তথ্য যাচাই করুন।"
                    } else {
                        "✓ Populated from speech (${populated.joinToString(", ")}). Review details before saving."
                    }
                } else {
                    voiceOrReceiptNotice = null
                    receiptScanError = if (isBn) {
                        "বক্তব্য থেকে কোনো নির্দিষ্ট তথ্য শনাক্ত করা যায়নি। অনুগ্রহ করে নিজে তথ্য প্রদান করুন বা পুনরায় বলুন।"
                    } else {
                        "Could not detect transaction details from speech. Please enter manually or speak again."
                    }
                }
            },
            onSavedTransaction = {
                showVoiceDialog = false
                isExiting = true
                focusManager.clearFocus()
                keyboardController?.hide()
                onBack()
            }
        )
    }
}

@Composable
private fun SpendingNatureSelector(
    selectedNature: SpendingNature,
    isManualOverride: Boolean,
    language: AppLanguage,
    adaptiveMetrics: AddTransactionAdaptiveMetrics,
    onSelectNature: (SpendingNature) -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val needsColor = MaterialTheme.colorScheme.primary
    val wantsColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val savingsColor = semanticIncomeColor(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spending_nature_selector")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sectionTitle = if (isBn) "ব্যয়ের ধরন" else "Spending Nature"
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(sectionTitle, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            )

            val modeLabel = if (isManualOverride) {
                if (isBn) "ম্যানুয়াল" else "Manual"
            } else {
                if (isBn) "ক্যাটাগরি অনুযায়ী অটো" else "Auto by category"
            }
            val modeTint = if (isManualOverride) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isManualOverride) {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
                }
            ) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(modeLabel, OutfitFontFamily),
                        fontWeight = if (isManualOverride) FontWeight.SemiBold else FontWeight.Medium,
                        color = modeTint,
                        fontSize = 10.sp
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(adaptiveMetrics.natureHeaderGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val options = listOf(
                Triple(
                    SpendingNature.NEEDS,
                    if (isBn) "প্রয়োজন" else "Needs",
                    Triple(Icons.Default.Home, needsColor, if (isBn) 0.94f else 0.78f)
                ),
                Triple(
                    SpendingNature.WANTS,
                    if (isBn) "চাহিদা" else "Wants",
                    Triple(Icons.Default.ShoppingBag, wantsColor, if (isBn) 0.80f else 0.78f)
                ),
                Triple(
                    SpendingNature.SAVINGS_DEBT,
                    if (isBn) "সঞ্চয় ও ঋণ" else "Savings & Debt",
                    Triple(Icons.Default.Savings, savingsColor, if (isBn) 1.26f else 1.44f)
                )
            )

            val cardShape = RoundedCornerShape(12.dp)
            val baseOptionSurface = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                Color.White.copy(alpha = 0.94f)
            }
            options.forEach { (nature, label, styleAndWeight) ->
                val (icon, accent, itemWeight) = styleAndWeight
                val isSelected = selectedNature == nature
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        androidx.compose.ui.graphics.lerp(
                            baseOptionSurface,
                            accent,
                            if (isDark) 0.24f else 0.13f
                        )
                    } else {
                        baseOptionSurface
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "spending_nature_bg_${nature.tagValue}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        accent.copy(alpha = if (isDark) 0.72f else 0.62f)
                    } else {
                        accent.copy(alpha = if (isDark) 0.34f else 0.28f)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "spending_nature_border_${nature.tagValue}"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 160),
                    label = "spending_nature_icon_${nature.tagValue}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                    animationSpec = tween(durationMillis = 160),
                    label = "spending_nature_text_${nature.tagValue}"
                )
                Surface(
                    shape = cardShape,
                    color = containerColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.1.dp else 0.9.dp,
                        color = borderColor
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(itemWeight)
                        .testTag("spending_nature_option_${nature.tagValue.lowercase(Locale.US)}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = adaptiveMetrics.natureChipMinHeight)
                            .clip(cardShape)
                            .clickable(role = Role.RadioButton) { onSelectNature(nature) }
                            .semantics { selected = isSelected }
                            .padding(
                                horizontal = adaptiveMetrics.spendingNatureChipHorizontalPadding,
                                vertical = adaptiveMetrics.natureChipVerticalPadding
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeSize = (adaptiveMetrics.spendingNatureIconSize + 7.dp).coerceIn(19.dp, 23.dp)
                        val innerIconSize = (adaptiveMetrics.spendingNatureIconSize - 1.5.dp).coerceIn(11.dp, 14.dp)
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        accent.copy(alpha = if (isDark) 0.28f else 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.14f else 0.09f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(innerIconSize)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = adaptiveMetrics.spendingNatureFontSize,
                                lineHeight = 14.sp,
                                color = labelColor
                            ),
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

@Composable
private fun TransferNatureSelector(
    selectedNature: SpendingNature?,
    isManualOverride: Boolean,
    language: AppLanguage,
    adaptiveMetrics: AddTransactionAdaptiveMetrics,
    onSelectNature: (SpendingNature?) -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val internalColor = semanticTransferColor(isDark)
    val savingsColor = semanticIncomeColor(isDark)
    val needsColor = MaterialTheme.colorScheme.primary
    val wantsColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_nature_selector")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sectionTitle = if (isBn) "ট্রান্সফারের ধরন" else "Transfer Nature"
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(sectionTitle, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            )

            val modeLabel = when {
                isManualOverride -> if (isBn) "ম্যানুয়াল" else "Manual"
                selectedNature == SpendingNature.SAVINGS_DEBT -> if (isBn) "অটো (সঞ্চয়)" else "Auto (Savings)"
                else -> if (isBn) "অটো" else "Auto"
            }
            val modeTint = if (isManualOverride) {
                MaterialTheme.colorScheme.primary
            } else if (selectedNature == SpendingNature.SAVINGS_DEBT) {
                savingsColor
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    isManualOverride -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
                    selectedNature == SpendingNature.SAVINGS_DEBT -> savingsColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
                }
            ) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(modeLabel, OutfitFontFamily),
                        fontWeight = if (isManualOverride || selectedNature == SpendingNature.SAVINGS_DEBT) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Medium
                        },
                        color = modeTint,
                        fontSize = 10.sp
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(adaptiveMetrics.natureHeaderGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val options = listOf(
                Triple(
                    null,
                    if (isBn) "সাধারণ" else "Internal",
                    Triple(Icons.Default.SwapHoriz, internalColor, if (isBn) 1.00f else 1.12f)
                ),
                Triple(
                    SpendingNature.SAVINGS_DEBT,
                    if (isBn) "সঞ্চয়" else "Savings",
                    Triple(Icons.Default.Savings, savingsColor, if (isBn) 0.94f else 1.04f)
                ),
                Triple(
                    SpendingNature.NEEDS,
                    if (isBn) "প্রয়োজন" else "Needs",
                    Triple(Icons.Default.Home, needsColor, if (isBn) 1.14f else 0.92f)
                ),
                Triple(
                    SpendingNature.WANTS,
                    if (isBn) "চাহিদা" else "Wants",
                    Triple(Icons.Default.ShoppingBag, wantsColor, 0.92f)
                )
            )

            val cardShape = RoundedCornerShape(12.dp)
            val baseOptionSurface = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                Color.White.copy(alpha = 0.94f)
            }
            options.forEach { (nature, label, styleAndWeight) ->
                val (icon, accent, itemWeight) = styleAndWeight
                val isSelected = selectedNature == nature
                val tagSuffix = nature?.tagValue?.lowercase(Locale.US) ?: "internal"
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        androidx.compose.ui.graphics.lerp(
                            baseOptionSurface,
                            accent,
                            if (isDark) 0.24f else 0.13f
                        )
                    } else {
                        baseOptionSurface
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "transfer_nature_bg_$tagSuffix"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        accent.copy(alpha = if (isDark) 0.72f else 0.62f)
                    } else {
                        accent.copy(alpha = if (isDark) 0.34f else 0.28f)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "transfer_nature_border_$tagSuffix"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 160),
                    label = "transfer_nature_icon_$tagSuffix"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                    animationSpec = tween(durationMillis = 160),
                    label = "transfer_nature_text_$tagSuffix"
                )
                Surface(
                    shape = cardShape,
                    color = containerColor,
                    border = BorderStroke(
                        width = if (isSelected) 1.1.dp else 0.9.dp,
                        color = borderColor
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(itemWeight)
                        .testTag("transfer_nature_option_$tagSuffix")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = adaptiveMetrics.natureChipMinHeight)
                            .clip(cardShape)
                            .clickable(role = Role.RadioButton) { onSelectNature(nature) }
                            .semantics { selected = isSelected }
                            .padding(
                                horizontal = adaptiveMetrics.transferNatureChipHorizontalPadding,
                                vertical = adaptiveMetrics.natureChipVerticalPadding
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeSize = (adaptiveMetrics.transferNatureIconSize + 6.dp).coerceIn(17.dp, 21.dp)
                        val innerIconSize = (adaptiveMetrics.transferNatureIconSize - 1.5.dp).coerceIn(10.dp, 13.dp)
                        Box(
                            modifier = Modifier
                                .size(badgeSize)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        accent.copy(alpha = if (isDark) 0.28f else 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.14f else 0.09f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(innerIconSize)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = adaptiveMetrics.transferNatureFontSize,
                                lineHeight = 13.sp,
                                color = labelColor
                            ),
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

