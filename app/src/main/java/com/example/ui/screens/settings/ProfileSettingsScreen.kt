package com.example.ui.screens.settings

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.util.AppHaptics
import com.example.ui.util.AppStrings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.credentials.CredentialManager
import com.example.ui.auth.AuthManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import com.example.ui.components.CompactSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import java.util.Calendar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.UserSettingsPreferences
import com.example.data.model.AppLanguage
import com.example.data.update.ChangelogExtractor
import com.example.data.update.ReleaseNoteEntry
import com.example.data.update.UpdateState
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GroupedChangelogSections
import com.example.ui.components.TranslucentCard
import com.example.ui.components.adaptiveFontScaledSp
import com.example.ui.screens.home.CustomizeHomeBottomSheet
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.screens.transaction.WalletSelectionBottomSheet
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.dualScriptAnnotatedString
import com.example.ui.theme.resolveThemeAwareAvatarColor
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsRowItem(
    val testTag: String,
    val targetSubScreen: SubScreen?
) {
    NOTIFICATIONS("settings_row_notifications", null),
    THEME("settings_row_theme", SubScreen.THEME_SETTINGS),
    LANGUAGE("settings_row_language", null),
    DEFAULT_CURRENCY("settings_row_default_currency", SubScreen.CURRENCY_SELECTION),
    CATEGORIES("settings_row_categories", SubScreen.CATEGORIES_MANAGEMENT),
    ACCOUNTS("settings_row_accounts", SubScreen.ACCOUNTS_MANAGEMENT),
    BACKUP_RESTORE("settings_row_backup_restore", SubScreen.BACKUP_RESTORE),
    ABOUT("settings_row_about", SubScreen.ABOUT)
}

data class LanguagePopupOption(
    val language: AppLanguage,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val isSelected: Boolean,
    val testTag: String,
    val selectedIndicatorTestTag: String
)

object SettingsAndAboutSpec {
    val DIALOG_CORNER_RADIUS = 28.dp
    val OPTION_CORNER_RADIUS = 16.dp
    val SELECTED_BORDER_WIDTH = 1.75.dp
    val UNSELECTED_BORDER_WIDTH = 1.dp

    val orderedRows: List<SettingsRowItem> = listOf(
        SettingsRowItem.NOTIFICATIONS,
        SettingsRowItem.THEME,
        SettingsRowItem.LANGUAGE,
        SettingsRowItem.DEFAULT_CURRENCY,
        SettingsRowItem.CATEGORIES,
        SettingsRowItem.ACCOUNTS,
        SettingsRowItem.BACKUP_RESTORE,
        SettingsRowItem.ABOUT
    )

    fun rowTitle(item: SettingsRowItem, language: AppLanguage): String {
        val isBangla = language == AppLanguage.BANGLA
        return when (item) {
            SettingsRowItem.NOTIFICATIONS -> if (isBangla) "বিজ্ঞপ্তি" else "Notifications"
            SettingsRowItem.THEME -> if (isBangla) "থিম" else "Theme"
            SettingsRowItem.LANGUAGE -> if (isBangla) "ভাষা" else "Language"
            SettingsRowItem.DEFAULT_CURRENCY -> if (isBangla) "ডিফল্ট মুদ্রা" else "Default currency"
            SettingsRowItem.CATEGORIES -> if (isBangla) "ক্যাটাগরি" else "Categories"
            SettingsRowItem.ACCOUNTS -> if (isBangla) "অ্যাকাউন্টসমূহ" else "Accounts"
            SettingsRowItem.BACKUP_RESTORE -> if (isBangla) "ব্যাকআপ ও রিস্টোর" else "Backup & Restore"
            SettingsRowItem.ABOUT -> if (isBangla) "সম্পর্কে" else "About"
        }
    }

    fun aboutAppName(language: AppLanguage): String = AppStrings.t("app_name", language)

    fun aboutSecondarySubtitle(): String? = null

    fun languagePopupOptions(currentLanguage: AppLanguage): List<LanguagePopupOption> {
        val isBangla = currentLanguage == AppLanguage.BANGLA
        return listOf(
            LanguagePopupOption(
                language = AppLanguage.ENGLISH,
                title = "English",
                subtitle = if (isBangla) "ইংরেজি ভাষা" else "Default language",
                badgeText = "EN",
                isSelected = currentLanguage == AppLanguage.ENGLISH,
                testTag = "language_option_english",
                selectedIndicatorTestTag = "language_selected_english"
            ),
            LanguagePopupOption(
                language = AppLanguage.BANGLA,
                title = "বাংলা (Bangla)",
                subtitle = if (isBangla) "বাংলা ভাষায় অ্যাপ ব্যবহার করুন" else "Bangla language",
                badgeText = "বাং",
                isSelected = currentLanguage == AppLanguage.BANGLA,
                testTag = "language_option_bangla",
                selectedIndicatorTestTag = "language_selected_bangla"
            )
        )
    }

    fun optionContainerColor(primary: Color, surfaceVariant: Color, isSelected: Boolean, isDark: Boolean): Color {
        return if (isSelected) {
            primary.copy(alpha = if (isDark) 0.22f else 0.10f)
        } else {
            if (isDark) Color(0xFF23283B) else surfaceVariant.copy(alpha = 0.45f)
        }
    }

    fun optionBorderColor(primary: Color, outlineVariant: Color, isSelected: Boolean, isDark: Boolean): Color {
        return if (isSelected) {
            primary
        } else {
            if (isDark) outlineVariant.copy(alpha = 0.30f) else outlineVariant.copy(alpha = 0.50f)
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.SETTINGS
    )
) {
    SettingsScreen(
        viewModel = viewModel,
        onBack = onBack,
        modifier = modifier,
        listState = listState
    )
}

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.SETTINGS
    )
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val homeCustomization by viewModel.homeCustomization.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val restoreUiState by viewModel.restoreUiState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val lastUpdateCheckTimestamp by viewModel.lastUpdateCheckTimestamp.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCustomizeHomeSheet by remember { mutableStateOf(false) }
    var showDefaultWalletSheet by remember { mutableStateOf(false) }
    var showStartOfWeekSheet by remember { mutableStateOf(false) }
    var showBillingCycleSheet by remember { mutableStateOf(false) }
    var showExportFormatDialog by remember { mutableStateOf(false) }
    var pendingExportExtension by remember { mutableStateOf("json") }

    var showEraseStep1Dialog by remember { mutableStateOf(false) }
    var showEraseStep2Dialog by remember { mutableStateOf(false) }
    var preserveCloudOnErase by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }

    val resolvedDefaultWallet = remember(accounts, extendedSettings.defaultWalletId) {
        UserSettingsPreferences.resolveDefaultWallet(accounts, extendedSettings.defaultWalletId)
    }

    // Storage Access Framework: Export Document Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val ext = pendingExportExtension
                try {
                    val content = if (ext == "csv") {
                        viewModel.backupManager.createBackupCsv()
                    } else {
                        viewModel.backupManager.createBackupJson(viewModel.categorySortTypes.value)
                    }
                    val outputStream = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open destination file")
                    outputStream.use { os ->
                        os.write(content.toByteArray(Charsets.UTF_8))
                    }
                    if (ext != "csv") {
                        viewModel.recordLocalBackupTimestamp()
                    }
                    viewModel.userNotificationMessage.value = if (isBangla) "ব্যাকআপ সফলভাবে সংরক্ষণ করা হয়েছে!" else "Backup successfully exported!"
                } catch (e: Exception) {
                    viewModel.userNotificationMessage.value = "Export failed: ${e.localizedMessage ?: "Unable to write file"}"
                }
            }
        }
    }

    // Storage Access Framework: Import Document Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                var resolvedName = uri.lastPathSegment?.substringAfterLast('/') ?: "wallet_backup.json"
                var resolvedSize = 0L
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIdx >= 0) {
                                val displayName = cursor.getString(nameIdx)
                                if (!displayName.isNullOrBlank()) resolvedName = displayName
                            }
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                resolvedSize = cursor.getLong(sizeIdx)
                            }
                        }
                    }
                    if (!resolvedName.contains('.')) {
                        resolvedName = "$resolvedName.json"
                    }
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream == null) {
                        viewModel.reportBackupReadError(resolvedName, "Unable to open input stream for URI.")
                        return@launch
                    }
                    inputStream.use { stream ->
                        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                        val content = reader.readText()
                        val effectiveSize = if (resolvedSize > 0L) resolvedSize else content.toByteArray(Charsets.UTF_8).size.toLong()
                        viewModel.prepareBackupPreview(
                            jsonString = content,
                            fileName = resolvedName,
                            fileSizeBytes = effectiveSize
                        )
                    }
                } catch (e: Exception) {
                    viewModel.reportBackupReadError(resolvedName, e.localizedMessage ?: "Failed to read backup file.")
                }
            }
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            viewModel.updateSettingsScrollPosition(index, offset)
        }
    }

    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 32.dp
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("settings_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            // 1. Profile Section
            item(key = "settings_section_profile", contentType = "settings_profile") {
                SettingsGroupHeader(title = if (isBangla) "প্রোফাইল" else "PROFILE")
            val userState by viewModel.currentUser.collectAsState()
            val user = userState
            val currentDisplayName = if (user != null) {
                user.displayName?.takeIf { it.isNotBlank() } ?: settings?.userName ?: "Google User"
            } else {
                settings?.userName?.takeIf { it.isNotBlank() } ?: "Guest User"
            }
            val userInitials = currentDisplayName.split(" ")
                .mapNotNull { it.firstOrNull()?.toString() }
                .take(2)
                .joinToString("")
                .ifEmpty { "U" }
                .uppercase()

            val avatarPhoto = com.example.ui.components.resolveEffectiveProfilePhotoUrl(
                googlePhotoUrl = user?.photoUrl?.toString(),
                localPhotoUri = settings?.profilePhotoUri,
                avatarType = settings?.profileAvatarType,
                targetSizePx = 512
            )
            val avatarSymbol = if (settings?.profileAvatarType == "SYMBOL") settings?.profileAvatarSymbol else null
            val avatarBgColor = resolveThemeAwareAvatarColor(
                colorHex = settings?.profileAvatarColorHex,
                themePrimary = MaterialTheme.colorScheme.primary
            )

            val isSyncing by viewModel.isSyncingCloud.collectAsState()
            val credentialManager = remember { CredentialManager.create(context) }

            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    // Profile Info (Tapping opens editable profile)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_row_user_profile")
                            .clickable { viewModel.openSubScreen(SubScreen.USER_PROFILE) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(
                            initials = userInitials,
                            photoUrl = avatarPhoto,
                            symbolName = avatarSymbol,
                            backgroundColor = avatarBgColor,
                            size = 52.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentDisplayName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "${settings?.country ?: "Bangladesh"} · ${settings?.currencyCode ?: "BDT"} (${settings?.currencySymbol ?: "৳"})",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Edit Profile",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = if (isDark) Color(0x1AFFFFFF) else Color(0x0E000000)
                    )

                    // Account Status & Actions
                    if (user != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF4285F4).copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = "Cloud Connected",
                                        tint = Color(0xFF4285F4),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "গুগল অ্যাকাউন্ট সংযুক্ত" else "Google Account Connected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = user.email ?: user.displayName ?: "Authenticated with Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.syncWithCloud() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp),
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (isBangla) "সিঙ্ক করুন" else "Sync Cloud",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    AuthManager.signOut(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onSignOutComplete = {
                                            viewModel.onUserSignedOut()
                                            viewModel.userNotificationMessage.value = if (isBangla) "গুগল অ্যাকাউন্ট থেকে সাইন আউট সম্পন্ন হয়েছে" else "Signed out of Google account"
                                        },
                                        scope = coroutineScope
                                    )
                                },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBangla) "লগ আউট" else "Sign Out",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF4285F4).copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = "Cloud Backup",
                                        tint = Color(0xFF4285F4),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "গেস্ট মোড (অফলাইন)" else "Guest Mode (Local)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBangla) "ক্লাউড ব্যাকআপ ও মাল্টি-ডিভাইস সিঙ্ক চালু করতে গুগল সাইন ইন করুন" else "Sign in with Google to enable cloud backup & multi-device sync",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val signInGradient = LocalPrimaryCtaGradient.current
                        val signInContentColor = MaterialTheme.colorScheme.onPrimary
                        Button(
                            onClick = {
                                isSigningIn = true
                                AuthManager.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        viewModel.onUserSignedIn()
                                        viewModel.userNotificationMessage.value = if (isBangla) "সফলভাবে সাইন ইন হয়েছে!" else "Signed in successfully!"
                                    },
                                    onAuthError = { err ->
                                        isSigningIn = false
                                        viewModel.userNotificationMessage.value = "Sign in error: $err"
                                    },
                                    scope = coroutineScope,
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(23.dp))
                                .background(brush = signInGradient),
                            shape = RoundedCornerShape(23.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                contentColor = signInContentColor,
                                disabledContentColor = signInContentColor.copy(alpha = 0.72f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = signInContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBangla) "গুগল দিয়ে সাইন ইন করুন" else "Sign in with Google",
                                fontWeight = FontWeight.Bold,
                                color = signInContentColor
                            )
                        }
                    }
                }
            }
        }

        // 2. GENERAL & CUSTOMIZATION Card
        item(key = "settings_section_general", contentType = "settings_card_group") {
            SettingsGroupHeader(title = if (isBangla) "সাধারণ ও কাস্টমাইজেশন" else "GENERAL & CUSTOMIZATION")
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsClickableRow(
                        icon = Icons.Outlined.Palette,
                        iconColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.THEME, language),
                        value = "${settings?.themeColor?.displayName ?: "Indigo"} · ${settings?.themeMode?.displayName ?: "Auto"}",
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.THEME_SETTINGS)
                        },
                        testTag = SettingsRowItem.THEME.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    val lgConfig = com.example.data.local.LocalLiquidGlassConfig.current
                    SettingsClickableRow(
                        icon = Icons.Outlined.WaterDrop,
                        iconColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        title = if (isBangla) "লিকুইড গ্লাস" else "Liquid Glass",
                        value = if (lgConfig.enabled) {
                            if (isBangla) "চালু" else "On"
                        } else {
                            if (isBangla) "বন্ধ" else "Off"
                        },
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.LIQUID_GLASS_SETTINGS)
                        },
                        testTag = "settings_row_liquid_glass"
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.Language,
                        iconColor = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.LANGUAGE, language),
                        value = settings?.language?.displayName ?: "English",
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showLanguageDialog = true
                        },
                        testTag = SettingsRowItem.LANGUAGE.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.Notifications,
                        iconColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                        title = if (isBangla) "নোটিফিকেশন ম্যানেজার" else "Notification Manager",
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.NOTIFICATION_MANAGER)
                        },
                        testTag = SettingsRowItem.NOTIFICATIONS.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.DashboardCustomize,
                        iconColor = if (isDark) Color(0xFFA5B4FC) else Color(0xFF6366F1),
                        title = if (isBangla) "হোম ড্যাশবোর্ড কাস্টমাইজ করুন" else "Customize Home Dashboard",
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showCustomizeHomeSheet = true
                        },
                        testTag = "settings_row_customize_home"
                    )

                    SettingsRowDivider(isDark = isDark)

                    val widgetBalanceLabel = remember(accounts, widgetSettings, isBangla) {
                        val wallet = com.example.widget.WidgetSettingsStore.resolveSelectedWallet(
                            accounts = accounts,
                            settings = widgetSettings
                        )
                        if (wallet != null && wallet.name.isNotBlank()) {
                            wallet.name.trim()
                        } else {
                            if (isBangla) "মোট ব্যালেন্স" else "Total Balance"
                        }
                    }
                    SettingsClickableRow(
                        icon = Icons.Outlined.GridView,
                        iconColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
                        title = if (isBangla) "উইজেট সেটিং" else "Widget Setting",
                        value = widgetBalanceLabel,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.WIDGET_SETTINGS)
                        },
                        testTag = "settings_row_widget_setting"
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Dialpad,
                        iconColor = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
                        title = if (isBangla) "স্বয়ংক্রিয়ভাবে অ্যামাউন্ট কীপ্যাড খুলুন" else "Auto-Open Amount Keypad",
                        checked = extendedSettings.autoOpenAmountKeypad,
                        onCheckedChange = { enabled ->
                            AppHaptics.performToggle(view, hapticsEnabled)
                            viewModel.setAutoOpenAmountKeypad(enabled)
                        },
                        testTag = "settings_toggle_auto_open_keypad"
                    )
                }
            }
        }

        // 3. WALLET, CURRENCY, DATA & TIME Card
        item(key = "settings_section_wallet_data", contentType = "settings_card_group") {
            SettingsGroupHeader(title = if (isBangla) "ওয়ালেট, মুদ্রা, ডাটা ও সময়" else "WALLET, CURRENCY, DATA & TIME")
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    val walletName = resolvedDefaultWallet?.name ?: (if (isBangla) "ওয়ালেট ক্যাশ" else "Cash Wallet")
                    SettingsClickableRow(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        iconColor = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5),
                        title = if (isBangla) "ডিফল্ট ওয়ালেট" else "Default Wallet",
                        value = walletName,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showDefaultWalletSheet = true
                        },
                        testTag = "settings_row_default_wallet"
                    )

                    SettingsRowDivider(isDark = isDark)

                    val currencyCode = settings?.currencyCode ?: "BDT"
                    SettingsClickableRow(
                        icon = Icons.Outlined.Payments,
                        iconColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                        title = if (isBangla) "প্রধান মুদ্রা" else "Main Currency",
                        value = currencyCode,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.CURRENCY_SELECTION)
                        },
                        testTag = SettingsRowItem.DEFAULT_CURRENCY.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.Category,
                        iconColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.CATEGORIES, language),
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.CATEGORIES_MANAGEMENT)
                        },
                        testTag = SettingsRowItem.CATEGORIES.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.AccountTree,
                        iconColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488),
                        title = if (isBangla) "সাবক্যাটাগরি সক্রিয় করুন" else "Enable Subcategories",
                        checked = extendedSettings.enableSubcategories,
                        onCheckedChange = { enabled ->
                            AppHaptics.performToggle(view, hapticsEnabled)
                            viewModel.setEnableSubcategories(enabled)
                        },
                        testTag = "settings_toggle_subcategories"
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.CreditCard,
                        iconColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF6D28D9),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.ACCOUNTS, language),
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT)
                        },
                        testTag = SettingsRowItem.ACCOUNTS.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.CloudSync,
                        iconColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.BACKUP_RESTORE, language),
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.BACKUP_RESTORE)
                        },
                        testTag = SettingsRowItem.BACKUP_RESTORE.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    val startOfWeekLabel = UserSettingsPreferences.dayName(extendedSettings.startOfWeek, language)
                    SettingsClickableRow(
                        icon = Icons.Outlined.CalendarMonth,
                        iconColor = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED),
                        title = if (isBangla) "সপ্তাহের শুরু" else "Start of Week",
                        value = startOfWeekLabel,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showStartOfWeekSheet = true
                        },
                        testTag = "settings_row_start_of_week"
                    )

                    SettingsRowDivider(isDark = isDark)

                    val billingCycleLabel = UserSettingsPreferences.billingCycleSummaryLabel(
                        useCustom = extendedSettings.useCustomBillingCycle,
                        startDay = extendedSettings.billingCycleStartDay,
                        language = language,
                        durationDays = extendedSettings.effectiveBillingCycleDurationDays,
                        endDay = extendedSettings.effectiveBillingCycleEndDay
                    )
                    SettingsClickableRow(
                        icon = Icons.Outlined.DateRange,
                        iconColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        title = if (isBangla) "বিলিং সাইকেল" else "Billing cycle",
                        value = billingCycleLabel,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            showBillingCycleSheet = true
                        },
                        testTag = "settings_row_billing_cycle"
                    )
                }
            }
        }

        // 4. SECURITY, SYSTEM & ABOUT Card
        item(key = "settings_section_security_about", contentType = "settings_card_group") {
            SettingsGroupHeader(title = if (isBangla) "নিরাপত্তা, সিস্টেম ও সম্পর্কে" else "SECURITY, SYSTEM & ABOUT")
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    val appLockStatusText = when {
                        extendedSettings.useScreenLock && extendedSettings.hasAppLockPin ->
                            if (isBangla) "চালু · পিন" else "On · PIN"
                        extendedSettings.useScreenLock ->
                            if (isBangla) "চালু" else "On"
                        else ->
                            if (isBangla) "বন্ধ" else "Off"
                    }
                    SettingsClickableRow(
                        icon = Icons.Outlined.Lock,
                        iconColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                        title = if (isBangla) "অ্যাপ লক" else "App lock",
                        value = appLockStatusText,
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.APP_LOCK)
                        },
                        testTag = "settings_row_app_lock"
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        iconColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                        title = if (isBangla) "হ্যাপটিক ফিডব্যাক" else "Haptic Feedback",
                        checked = extendedSettings.hapticFeedbackEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                AppHaptics.performToggle(view, true)
                            }
                            viewModel.setHapticFeedbackEnabled(enabled)
                        },
                        testTag = "settings_toggle_haptic_feedback"
                    )

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.Info,
                        iconColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                        title = SettingsAndAboutSpec.rowTitle(SettingsRowItem.ABOUT, language),
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.ABOUT)
                        },
                        testTag = SettingsRowItem.ABOUT.testTag
                    )

                    SettingsRowDivider(isDark = isDark)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("settings_row_check_updates")
                            .clickable {
                                AppHaptics.performTap(view, hapticsEnabled)
                                viewModel.checkForUpdatesManually()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Outlined.SystemUpdate,
                            iconColor = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = AppStrings.t("check_for_updates", language),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))

                        // Trailing Status Badge Pill (before the > chevron)
                        when (val uState = updateState) {
                            is UpdateState.Checking -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.8.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = AppStrings.t("checking_short", language),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    }
                                }
                            }
                            is UpdateState.Available -> {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.26f else 0.14f)
                                ) {
                                    Text(
                                        text = "${AppStrings.t("update_pill_prefix", language)} • v${uState.releaseInfo.versionName}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            else -> {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) Color(0xFF064E3B).copy(alpha = 0.65f) else Color(0xFFDCFCE7)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME} · ${AppStrings.t("up_to_date", language)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = AppStrings.t("check_for_updates", language),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    SettingsRowDivider(isDark = isDark)

                    SettingsClickableRow(
                        icon = Icons.Outlined.AutoAwesome,
                        iconColor = if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                        title = AppStrings.t("whats_new", language),
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.openSubScreen(SubScreen.WHATS_NEW)
                        },
                        testTag = "settings_row_whats_new"
                    )
                }
            }
        }

        // 5. Footer Privacy Notice
        item(key = "settings_section_footer", contentType = "settings_footer") {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (isBangla)
                    "গোপনীয় ও নিরাপদ · আপনার সমস্ত তথ্য ডিভাইসে নিরাপদে থাকে"
                else
                    "Private & Secure · All your data stays locally on device",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontSize = 11.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    // Shared Fixed Scroll-Aware Frosted Header for Settings Page
    ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "settings_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("settings_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                val settingsHeaderMotion = rememberMotionEnabled()
                Crossfade(
                    targetState = isBangla,
                    animationSpec = if (settingsHeaderMotion) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                    label = "settings_header_lang_crossfade"
                ) { bn ->
                    Text(
                        text = if (bn) "সেটিংস" else "Settings",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 22.sp
                        )
                    )
                }
            }
        }

        if (showBillingCycleSheet) {
            BillingCycleSheetOverlay(
                initialUseCustom = extendedSettings.useCustomBillingCycle,
                initialStartDay = extendedSettings.billingCycleStartDay,
                initialDurationDays = extendedSettings.billingCycleDurationDays,
                initialEndDay = extendedSettings.billingCycleEndDay,
                language = language,
                isDark = isDark,
                hapticsEnabled = hapticsEnabled,
                onSave = { useCustom, startDay, durationDays, endDay ->
                    viewModel.setBillingCycle(useCustom, startDay, durationDays, endDay)
                    showBillingCycleSheet = false
                },
                onDismiss = { showBillingCycleSheet = false }
            )
        }
    }

    // Language Dialog
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = language,
            onSelectLanguage = { selectedLanguage ->
                viewModel.setLanguage(selectedLanguage)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    // Export Format Selector Dialog (JSON / CSV)
    if (showExportFormatDialog) {
        val dateStamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }
        AlertDialog(
            onDismissRequest = { showExportFormatDialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            title = {
                Text(
                    text = if (isBangla) "এক্সপোর্ট ফরম্যাট নির্বাচন করুন" else "Choose Export Format",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBangla) "আপনি কোন ফরম্যাটে ডাটা এক্সপোর্ট করতে চান?" else "Select which format you want to export your financial data in:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showExportFormatDialog = false
                                pendingExportExtension = "json"
                                exportLauncher.launch("HishabPati_Backup_$dateStamp.json")
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "JSON ব্যাকআপ ফাইল (.json)" else "JSON Backup File (.json)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBangla) "সম্পূর্ণ ডাটাবেজ ব্যাকআপ (ওয়ালেট, বাজেট, ঋণ)" else "Full database backup including wallets, budgets, debts",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showExportFormatDialog = false
                                pendingExportExtension = "csv"
                                exportLauncher.launch("HishabPati_Export_$dateStamp.csv")
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "CSV স্প্রেডশিট (.csv)" else "CSV Spreadsheet (.csv)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isBangla) "এক্সেল ও গুগল শিটস উপযোগী লেনদেন ও হিসাব" else "Compatible with Excel, Google Sheets and other apps",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExportFormatDialog = false }) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Erase Confirmation Step 1
    if (showEraseStep1Dialog) {
        AlertDialog(
            onDismissRequest = { showEraseStep1Dialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            title = {
                Text(
                    text = if (isBangla) "সমস্ত স্থানীয় ডাটা মুছে ফেলতে চান?" else "Erase All Data?",
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isBangla)
                            "এটি আপনার ডিভাইসে সংরক্ষিত সমস্ত অ্যাকাউন্ট, লেনদেন, ঋণ ও বাজেট স্থায়ীভাবে মুছে ফেলবে। এই পদক্ষেপটি ফিরিয়ে আনা যাবে না।"
                        else
                            "This will permanently delete all your accounts, transactions, debts, and budgets from this device. This action cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { preserveCloudOnErase = !preserveCloudOnErase }
                    ) {
                        Checkbox(
                            checked = preserveCloudOnErase,
                            onCheckedChange = { preserveCloudOnErase = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBangla) "ফায়ারবেস ক্লাউড ব্যাকআপ অক্ষত রাখুন" else "Preserve cloud backup in Firebase",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseStep1Dialog = false
                        showEraseStep2Dialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(if (isBangla) "পরবর্তী ধাপ" else "Continue to Erase", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseStep1Dialog = false }) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Erase Confirmation Step 2 (Final Warning)
    if (showEraseStep2Dialog) {
        AlertDialog(
            onDismissRequest = { showEraseStep2Dialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            title = {
                Text(
                    text = if (isBangla) "চূড়ান্ত নিশ্চিতকরণ" else "Final Confirmation",
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )
            },
            text = {
                Text(
                    text = if (isBangla)
                        "আপনি কি নিশ্চিত? একবার মুছে ফেললে স্থানীয় ডাটা আর পুনরুদ্ধার করা যাবে না।"
                    else
                        "Are you absolutely certain? Once erased, local records cannot be recovered.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseStep2Dialog = false
                        viewModel.eraseAllData(preserveCloud = preserveCloudOnErase)
                        viewModel.userNotificationMessage.value = if (isBangla)
                            "সমস্ত স্থানীয় তথ্য মুছে ফেলা হয়েছে।"
                        else
                            "All local data has been erased."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(if (isBangla) "স্থায়ীভাবে মুছুন" else "Permanently Erase", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseStep2Dialog = false }) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }



    // Customize Home Dashboard Bottom Sheet (opened from Settings)
    if (showCustomizeHomeSheet) {
        CustomizeHomeBottomSheet(
            current = homeCustomization,
            isBangla = isBangla,
            onDismiss = { showCustomizeHomeSheet = false },
            onUpdate = { updated ->
                viewModel.updateHomeCustomization(updated)
            }
        )
    }

    // Default Wallet Selection Bottom Sheet (reuses app's WalletSelectionBottomSheet)
    if (showDefaultWalletSheet) {
        WalletSelectionBottomSheet(
            title = if (isBangla) "ডিফল্ট ওয়ালেট নির্বাচন করুন" else "Select Default Wallet",
            selectedAccountId = resolvedDefaultWallet?.id ?: extendedSettings.defaultWalletId,
            accounts = accounts,
            currencySymbol = currencySymbol,
            onSelectAccount = { selectedAccount ->
                AppHaptics.performTap(view, hapticsEnabled)
                viewModel.setDefaultWalletId(selectedAccount.id)
                showDefaultWalletSheet = false
            },
            onDismiss = { showDefaultWalletSheet = false }
        )
    }

    // Start of the Week Selection Bottom Sheet (all 7 days of the week)
    if (showStartOfWeekSheet) {
        StartOfWeekBottomSheet(
            selectedDay = extendedSettings.startOfWeek,
            language = language,
            isDark = isDark,
            hapticsEnabled = hapticsEnabled,
            onSelectDay = { day ->
                viewModel.setStartOfWeek(day)
                showStartOfWeekSheet = false
            },
            onDismiss = { showStartOfWeekSheet = false }
        )
    }

    // Multi-step Backup Restore Modal (Selection Summary -> Caution Confirmation -> Progress -> Completion)
    com.example.ui.components.BackupRestoreModal(
        state = restoreUiState,
        isBangla = isBangla,
        currencySymbol = currencySymbol,
        onSelectMode = { mode -> viewModel.selectRestoreMode(mode) },
        onProceedToConfirm = { viewModel.proceedToRestoreConfirmation() },
        onBackToPreview = { viewModel.backToRestorePreview() },
        onExecuteRestore = { mode -> viewModel.executeRestoreWithMode(mode) },
        onExportFreshBackup = {
            exportLauncher.launch("HishabPati_pre_restore_${System.currentTimeMillis()}.json")
        },
        onPickAnotherFile = {
            viewModel.cancelRestore()
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
        onGoToDashboard = {
            viewModel.completeRestoreAndGoToDashboard()
        },
        onDismiss = {
            viewModel.cancelRestore()
        }
    )
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val isBangla = currentLanguage == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        SideEffect {
            dialogWindowProvider?.window?.setDimAmount(if (isDark) 0.48f else 0.28f)
        }
        val dialogShape = RoundedCornerShape(SettingsAndAboutSpec.DIALOG_CORNER_RADIUS)
        val frostedSurfaceColor = if (isDark) {
            Color(0xFF1A1E2E).copy(alpha = 0.96f)
        } else {
            Color(0xFFFDFEFF).copy(alpha = 0.96f)
        }
        val frostedBorderColor = if (isDark) {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 380.dp)
                .testTag("language_selection_dialog"),
            shape = dialogShape,
            color = frostedSurfaceColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(
                width = 1.dp,
                color = frostedBorderColor
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "ভাষা নির্বাচন করুন" else "Choose Language",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isBangla) "অ্যাপের ভাষা পরিবর্তন করুন" else "Select your preferred app language",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsAndAboutSpec.languagePopupOptions(currentLanguage).forEach { option ->
                        LanguageOptionCard(
                            title = option.title,
                            subtitle = option.subtitle,
                            badgeText = option.badgeText,
                            isSelected = option.isSelected,
                            isDark = isDark,
                            testTag = option.testTag,
                            selectedIndicatorTestTag = option.selectedIndicatorTestTag,
                            onClick = { onSelectLanguage(option.language) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("language_dialog_cancel")
                    ) {
                        Text(
                            text = if (isBangla) "বাতিল" else "Cancel",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    badgeText: String,
    isSelected: Boolean,
    isDark: Boolean,
    testTag: String,
    selectedIndicatorTestTag: String,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = SettingsAndAboutSpec.optionContainerColor(
        primary = primaryColor,
        surfaceVariant = MaterialTheme.colorScheme.surfaceVariant,
        isSelected = isSelected,
        isDark = isDark
    )
    val borderColor = SettingsAndAboutSpec.optionBorderColor(
        primary = primaryColor,
        outlineVariant = MaterialTheme.colorScheme.outlineVariant,
        isSelected = isSelected,
        isDark = isDark
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(SettingsAndAboutSpec.OPTION_CORNER_RADIUS),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(
            width = if (isSelected) SettingsAndAboutSpec.SELECTED_BORDER_WIDTH else SettingsAndAboutSpec.UNSELECTED_BORDER_WIDTH,
            color = borderColor
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    primaryColor
                } else {
                    primaryColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                },
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badgeText,
                        fontFamily = bilingualFontFamily(badgeText),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (isSelected) Color.White else primaryColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(title, MaterialTheme.typography.titleMedium.fontFamily),
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(subtitle, MaterialTheme.typography.bodySmall.fontFamily),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            if (isSelected) {
                Surface(
                    shape = CircleShape,
                    color = primaryColor,
                    modifier = Modifier
                        .size(24.dp)
                        .testTag(selectedIndicatorTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.size(24.dp)
                ) {}
            }
        }
    }
}

@Composable
fun AboutScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val settings by viewModel.settings.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.ABOUT
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 32.dp
    )

    Box(modifier = modifier.fillMaxSize().testTag("about_screen")) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("about_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.ic_app_logo),
                            contentDescription = "Hishab Pati Logo",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = SettingsAndAboutSpec.aboutAppName(language),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("about_app_name")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isBangla) "আপনার অর্থ, আপনার নিয়ন্ত্রণ।" else "Your Money, Your Control.",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        ) {
                            Text(
                                text = if (isBangla) "সংস্করণ ${BuildConfig.VERSION_NAME}" else "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("about_app_version")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isBangla)
                                "হিসাব পাতি একটি আধুনিক ও সুরক্ষিত ব্যক্তিগত অর্থ ব্যবস্থাপনা অ্যাপ। সম্পূর্ণ অফলাইনে আপনার আয়, ব্যয়, ঋণ, বাজেট ও ওয়ালেট নিয়ন্ত্রণ করুন সহজ ও স্বচ্ছভাবে।"
                            else
                                "Hishab Pati is a personal finance management app that helps you track income, expenses, accounts, budgets, debts, and financial records in one place. It helps you organize daily transactions, monitor spending, and manage your money more efficiently.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                lineHeight = 22.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(0.5f),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isBangla) "ডেভেলপার: খান ইশতিয়াক শাহাবুদ্দিন" else "Developer: Khan Istiak Shahabuddin",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isBangla) "বাংলাদেশে তৈরি ❤️" else "Made with ❤️ in Bangladesh",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (isBangla)
                        "গোপনীয় ও নিরাপদ · আপনার সমস্ত তথ্য ডিভাইসে নিরাপদে থাকে"
                    else
                        "Private & Secure · All your data stays locally on device",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "about_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("about_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = if (isBangla) "সম্পর্কে" else "About",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 22.sp
                    )
                )
            }
        }
    }
}

@Composable
fun WhatsNewScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val view = LocalView.current
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val whatsNewState by viewModel.whatsNewState.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(com.example.BuildConfig.VERSION_NAME) {
        viewModel.loadWhatsNewReleases(forceRefresh = false)
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.WHATS_NEW
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 32.dp
    )

    val releases = whatsNewState.releases
    val latestRelease = releases.firstOrNull { it.isLatest } ?: releases.firstOrNull()
    val previousReleases = if (latestRelease != null) {
        releases.filterNot { it === latestRelease }
    } else {
        emptyList()
    }

    val motionEnabled = rememberMotionEnabled()
    val refreshRotation = remember { Animatable(0f) }
    var refreshGeneration by remember { mutableStateOf(0) }
    var wasLoading by remember { mutableStateOf(false) }

    LaunchedEffect(whatsNewState.isLoading, motionEnabled) {
        if (whatsNewState.isLoading) {
            wasLoading = true
            if (motionEnabled) {
                while (true) {
                    refreshRotation.animateTo(
                        targetValue = refreshRotation.value + 360f,
                        animationSpec = tween(durationMillis = 820, easing = LinearEasing)
                    )
                }
            }
        } else {
            if (wasLoading) {
                refreshGeneration++
                wasLoading = false
            }
            if (motionEnabled) {
                val remainder = refreshRotation.value % 360f
                if (remainder > 1f) {
                    val target = refreshRotation.value + (360f - remainder)
                    refreshRotation.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                    )
                }
            }
            refreshRotation.snapTo(0f)
        }
    }

    val listAlpha = remember { Animatable(1f) }
    LaunchedEffect(refreshGeneration, motionEnabled) {
        if (refreshGeneration > 0 && motionEnabled) {
            listAlpha.snapTo(0.45f)
            listAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        } else {
            listAlpha.snapTo(1f)
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("whats_new_screen")) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = listAlpha.value }
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("whats_new_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            if (latestRelease != null) {
                item(key = "whats_new_latest_header", contentType = "whats_new_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Crossfade(
                        targetState = language,
                        animationSpec = if (motionEnabled) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                        label = "whats_new_latest_header_lang"
                    ) { lang ->
                        SettingsGroupHeader(
                            title = AppStrings.t("latest_release", lang).uppercase(Locale.getDefault())
                        )
                    }
                }

                item(key = "whats_new_latest_card_${latestRelease.version}", contentType = "whats_new_release_card") {
                    Crossfade(
                        targetState = language,
                        animationSpec = if (motionEnabled) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                        label = "whats_new_latest_card_lang"
                    ) { lang ->
                        ReleaseNoteCard(
                            entry = latestRelease,
                            language = lang,
                            isBangla = lang == AppLanguage.BANGLA,
                            isDark = isDark,
                            primaryColor = primaryColor,
                            testTag = "whats_new_release_card_${latestRelease.version}"
                        )
                    }
                }
            }

            if (previousReleases.isNotEmpty()) {
                item(key = "whats_new_history_header", contentType = "whats_new_header") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Crossfade(
                        targetState = language,
                        animationSpec = if (motionEnabled) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                        label = "whats_new_history_header_lang"
                    ) { lang ->
                        SettingsGroupHeader(
                            title = AppStrings.t("version_history", lang).uppercase(Locale.getDefault())
                        )
                    }
                }

                items(
                    count = previousReleases.size,
                    key = { index -> "whats_new_history_${previousReleases[index].version}" },
                    contentType = { "whats_new_release_card" }
                ) { index ->
                    val release = previousReleases[index]
                    ReleaseNoteCard(
                        entry = release,
                        language = language,
                        isBangla = isBangla,
                        isDark = isDark,
                        primaryColor = primaryColor,
                        testTag = "whats_new_release_card_${release.version}"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            item(key = "whats_new_footer", contentType = "whats_new_footer") {
                Spacer(modifier = Modifier.height(14.dp))
                Crossfade(
                    targetState = isBangla,
                    animationSpec = if (motionEnabled) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                    label = "whats_new_footer_lang"
                ) { bn ->
                    Text(
                        text = if (bn)
                            "গোপনীয় ও নিরাপদ · আপনার সমস্ত তথ্য ডিভাইসে নিরাপদে থাকে"
                        else
                            "Private & Secure · All your data stays locally on device",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "whats_new_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("whats_new_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Crossfade(
                    targetState = language,
                    animationSpec = if (motionEnabled) tween(durationMillis = 140, easing = FastOutSlowInEasing) else snap(),
                    modifier = Modifier.weight(1f),
                    label = "whats_new_header_title_lang"
                ) { lang ->
                    val whatsNewHeaderTitle = AppStrings.t("whats_new", lang)
                    Text(
                        text = dualScriptAnnotatedString(whatsNewHeaderTitle),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 22.sp
                        )
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("whats_new_refresh_button"),
                    onClick = {
                        if (!whatsNewState.isLoading) {
                            AppHaptics.performTap(view, hapticsEnabled)
                            viewModel.loadWhatsNewReleases(forceRefresh = true)
                        }
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = AppStrings.t("refresh_release_notes", language),
                            tint = if (whatsNewState.isLoading) primaryColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = refreshRotation.value }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReleaseNoteCard(
    entry: ReleaseNoteEntry,
    language: AppLanguage,
    isBangla: Boolean,
    isDark: Boolean,
    primaryColor: Color,
    testTag: String
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val title = remember(entry, isBangla) {
        ChangelogExtractor.sanitizeDisplayBullet(entry.titleFor(isBangla)).trim()
    }
    val dateLabel = remember(entry, isBangla) {
        if (isBangla) entry.dateBn else entry.dateEn
    }

    val cardTitleSize = adaptiveFontScaledSp(15.5f, fontScale, maxEffectiveScale = 1.42f)
    val cardTitleLine = adaptiveFontScaledSp(21f, fontScale, maxEffectiveScale = 1.42f)
    val badgeFontSize = adaptiveFontScaledSp(11.5f, fontScale, maxEffectiveScale = 1.38f)

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (entry.isLatest) {
                            primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.7f)
                        }
                    ) {
                        val versionText = "v${entry.version}"
                        val baseVersionStyle = MaterialTheme.typography.labelMedium
                        Text(
                            text = dualScriptAnnotatedString(versionText),
                            style = baseVersionStyle.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = badgeFontSize,
                                color = if (entry.isLatest) primaryColor else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        )
                    }

                    if (entry.isCurrentInstalled) {
                        val badgeText = AppStrings.t("current_version_badge", language)
                        val baseBadgeStyle = MaterialTheme.typography.labelSmall
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isDark) Color(0xFF064E3B).copy(alpha = 0.7f) else Color(0xFFDCFCE7)
                        ) {
                            Text(
                                text = dualScriptAnnotatedString(badgeText),
                                style = baseBadgeStyle.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = badgeFontSize,
                                    color = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    } else if (entry.isLatest) {
                        val badgeText = AppStrings.t("latest_version_badge", language)
                        val baseBadgeStyle = MaterialTheme.typography.labelSmall
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                        ) {
                            Text(
                                text = dualScriptAnnotatedString(badgeText),
                                style = baseBadgeStyle.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = badgeFontSize,
                                    color = primaryColor
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (dateLabel.isNotBlank()) {
                    val baseDateStyle = MaterialTheme.typography.labelSmall
                    Text(
                        text = dualScriptAnnotatedString(dateLabel),
                        style = baseDateStyle.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = badgeFontSize,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            if (title.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))

                val baseTitleStyle = MaterialTheme.typography.titleMedium
                Text(
                    text = dualScriptAnnotatedString(title),
                    style = baseTitleStyle.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = cardTitleSize,
                        lineHeight = cardTitleLine,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(
                color = if (isDark) Color(0x16FFFFFF) else Color(0x0D000000)
            )

            Spacer(modifier = Modifier.height(12.dp))

            GroupedChangelogSections(
                entry = entry,
                language = language,
                isDark = isDark,
                showSectionDividers = false
            )
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            letterSpacing = 1.sp,
            fontSize = 11.sp
        ),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    iconColor: Color
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(
                color = iconColor.copy(alpha = if (isDark) 0.18f else 0.14f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    value: String? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, iconColor = iconColor)
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                fontFamily = bilingualFontFamily(value),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val rowInteractionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = rowInteractionSource,
                indication = ripple(),
                onValueChange = onCheckedChange
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, iconColor = iconColor)
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontFamily = bilingualFontFamily(title, OutfitFontFamily),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        CompactSwitch(
            checked = checked,
            onCheckedChange = null,
            interactionSource = rowInteractionSource,
            checkedThumbColor = Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsRowDivider(isDark: Boolean) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = if (isDark) Color(0x16FFFFFF) else Color(0x0D000000)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartOfWeekBottomSheet(
    selectedDay: Int,
    language: AppLanguage,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onSelectDay: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val isBangla = language == AppLanguage.BANGLA
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBgUnselected = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val cardBgSelected = if (isDark) Color(0xFF0F253E) else Color(0xFFEFF6FF)
    val borderUnselected = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val accentBlue = MaterialTheme.colorScheme.primary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .testTag("start_of_week_bottom_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) "সপ্তাহের শুরু নির্বাচন করুন" else "Start of the Week",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = if (isBangla) {
                            "ক্যালেন্ডার এবং সাপ্তাহিক সারাংশের জন্য প্রথম দিন বেছে নিন"
                        } else {
                            "Choose the first day of the week for calendars and summaries"
                        },
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }

                SheetHeaderCircleActionButton(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onDismiss()
                    },
                    icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                    contentDescription = "Close",
                    isDark = isDark,
                    testTag = "btn_close_start_of_week_sheet"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                UserSettingsPreferences.allWeekDays.forEach { dayOption ->
                    val isSelected = dayOption.calendarDay == selectedDay
                    Surface(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onSelectDay(dayOption.calendarDay)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) cardBgSelected else cardBgUnselected,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentBlue else borderUnselected
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("start_of_week_option_${dayOption.englishName.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBangla) dayOption.banglaName else dayOption.englishName,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentBlue else textPrimary
                            )

                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accentBlue,
                                    unselectedColor = textSecondary
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

