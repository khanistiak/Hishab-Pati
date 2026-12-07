package com.example.ui.screens.backup

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import com.example.ui.components.CompactSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.credentials.CredentialManager
import com.example.data.backup.AutoBackupFrequency
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthManager
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.ExpenseRed
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBangla = settings?.language == AppLanguage.BANGLA

    // Reactive Auth & Cloud states from ViewModel
    val currentUser by viewModel.currentUser.collectAsState()
    val isCloudSyncEnabled by viewModel.isCloudSyncEnabled.collectAsState()
    val autoBackupFrequency by viewModel.autoBackupFrequency.collectAsState()
    val isSyncing by viewModel.isSyncingCloud.collectAsState()
    val isBackingUpCloud by viewModel.isBackingUpCloud.collectAsState()
    val isRestoringCloud by viewModel.isRestoringCloud.collectAsState()
    val lastLocalBackupTime by viewModel.lastLocalBackupTimestamp.collectAsState()
    val lastBackupTime by viewModel.lastCloudBackupTimestamp.collectAsState()
    val lastBackupSize by viewModel.lastCloudBackupSize.collectAsState()
    val lastSyncTime by viewModel.lastCloudSyncTimestamp.collectAsState()
    val cloudSyncError by viewModel.cloudSyncError.collectAsState()
    val cloudBackupInfo by viewModel.cloudBackupInfo.collectAsState()
    val isCheckingCloudBackup by viewModel.isCheckingCloudBackup.collectAsState()

    LaunchedEffect(currentUser?.uid) {
        viewModel.onBackupScreenOpened()
    }

    var isSigningIn by remember { mutableStateOf(false) }

    // Dialog & Flow States
    var pendingExportType by remember { mutableStateOf<String?>(null) } // "JSON" or "CSV" or "SAMPLE_JSON"
    var showSyncEnableDialog by remember { mutableStateOf(false) }

    // Two-step Erase Confirmation States (Preserved Danger Zone)
    var showEraseStep1Dialog by remember { mutableStateOf(false) }
    var showEraseStep2Dialog by remember { mutableStateOf(false) }
    var preserveCloudDataOnErase by remember { mutableStateOf(true) }

    val credentialManager = remember { CredentialManager.create(context) }
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val dividerColor = if (isDark) Color(0x1EFFFFFF) else Color(0x10000000)
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    val primaryColor = MaterialTheme.colorScheme.primary

    // Storage Access Framework: Create Document Launcher
    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val exportType = pendingExportType
                try {
                    val content = when (exportType) {
                        "CSV" -> viewModel.backupManager.createBackupCsv()
                        "SAMPLE_JSON" -> viewModel.getSampleJsonTemplate()
                        else -> viewModel.backupManager.createBackupJson(viewModel.categorySortTypes.value)
                    }
                    val outputStream = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open destination file")
                    outputStream.use { os ->
                        os.write(content.toByteArray(Charsets.UTF_8))
                    }
                    if (exportType != "CSV" && exportType != "SAMPLE_JSON") {
                        viewModel.recordLocalBackupTimestamp()
                    }
                    viewModel.userNotificationMessage.value = if (isBangla) {
                        "ফাইল সফলভাবে সংরক্ষণ করা হয়েছে!"
                    } else {
                        "File successfully exported and saved!"
                    }
                } catch (e: Exception) {
                    viewModel.userNotificationMessage.value = if (isBangla) {
                        "এক্সপোর্ট ব্যর্থ হয়েছে: ${e.localizedMessage ?: "ত্রুটি"}"
                    } else {
                        "Export failed: ${e.localizedMessage ?: "Unable to write file"}"
                    }
                } finally {
                    pendingExportType = null
                }
            }
        } else {
            pendingExportType = null
        }
    }

    // Storage Access Framework: Import Document Launcher (JSON or CSV)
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
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream == null) {
                        viewModel.reportBackupReadError(resolvedName, "Unable to open input stream.")
                        return@launch
                    }
                    inputStream.use { stream ->
                        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                        val content = reader.readText()
                        val effectiveSize = if (resolvedSize > 0L) {
                            resolvedSize
                        } else {
                            content.toByteArray(Charsets.UTF_8).size.toLong()
                        }
                        viewModel.prepareBackupPreview(
                            jsonString = content,
                            fileName = resolvedName,
                            fileSizeBytes = effectiveSize
                        )
                    }
                } catch (e: Exception) {
                    viewModel.reportBackupReadError(
                        resolvedName,
                        e.localizedMessage ?: "Failed to read file."
                    )
                }
            }
        }
    }

    fun shareExportFile(content: String, fileName: String, mimeType: String) {
        try {
            val cacheFile = File(context.cacheDir, fileName)
            FileOutputStream(cacheFile).use { it.write(content.toByteArray(Charsets.UTF_8)) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, if (isBangla) "ফাইল শেয়ার করুন" else "Share Backup File")
            )
        } catch (_: Exception) {
            runCatching {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, content)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Backup"))
            }
        }
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = com.example.ui.SubScreen.BACKUP_RESTORE
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 56.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 28.dp
    )

    val bentoShape = RoundedCornerShape(BentoCardDefaults.CornerRadius)
    val bentoContainerColor = BentoCardDefaults.containerColor(isDark)
    val bentoBorder = BentoCardDefaults.borderStroke(isDark)
    val bentoElevation = CardDefaults.cardElevation(defaultElevation = 0.dp)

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
                .testTag("backup_restore_lazy_column"),
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // =========================================================================
            // CARD A: LOCAL BACKUP & RESTORE
            // =========================================================================
            item(key = "section_local_backup") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BackupSectionLabel(
                        title = if (isBangla) "লোকাল ব্যাকআপ" else "LOCAL BACKUP"
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .bentoCardDepth(shape = bentoShape, isDarkTheme = isDark),
                        shape = bentoShape,
                        colors = CardDefaults.cardColors(containerColor = bentoContainerColor),
                        border = bentoBorder,
                        elevation = bentoElevation
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            // Action 1: Export Data (JSON & CSV)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = primaryColor.copy(alpha = 0.12f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBangla) "ডাটা এক্সপোর্ট" else "Export Data",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val lastLocalLabel = remember(lastLocalBackupTime, isBangla) {
                                        if (lastLocalBackupTime > 0L) {
                                            runCatching {
                                                val formatted = timeFormatter.format(Date(lastLocalBackupTime))
                                                if (isBangla) "শেষ JSON: $formatted" else "Last JSON: $formatted"
                                            }.getOrNull()
                                        } else {
                                            null
                                        }
                                    }
                                    Text(
                                        text = lastLocalLabel ?: if (isBangla) "লোকাল ব্যাকআপ ফাইল সংরক্ষণ" else "Save local backup file",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            color = subtitleColor
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportType = "JSON"
                                            createDocLauncher.launch("HishabPati_Backup_${System.currentTimeMillis()}.json")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("export_json_button")
                                    ) {
                                        Text(
                                            text = "JSON",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            pendingExportType = "CSV"
                                            createDocLauncher.launch("HishabPati_Export_${System.currentTimeMillis()}.csv")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("export_csv_button")
                                    ) {
                                        Text(
                                            text = "CSV",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = dividerColor
                            )

                            // Action 2: Import & Restore
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF0284C7).copy(alpha = 0.12f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.UploadFile,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBangla) "ইমপোর্ট ও রিস্টোর" else "Import & Restore",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isBangla) "JSON বা CSV ফাইল থেকে" else "Restore from JSON or CSV",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            color = subtitleColor
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        importLauncher.launch(
                                            arrayOf(
                                                "application/json",
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "text/plain",
                                                "*/*"
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("select_backup_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBangla) "বাছাই" else "Select",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = dividerColor
                            )

                            // Action 3: Sample JSON Template
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF10B981).copy(alpha = 0.12f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Code,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBangla) "নমুনা টেমপ্লেট" else "Sample Template",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isBangla) "JSON ব্যাকআপ ফরম্যাট" else "JSON backup format",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            color = subtitleColor
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportType = "SAMPLE_JSON"
                                            createDocLauncher.launch("HishabPati_Sample_Template_${System.currentTimeMillis()}.json")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("sample_template_download")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isBangla) "সেভ" else "Save",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val json = viewModel.getSampleJsonTemplate()
                                            shareExportFile(json, "HishabPati_Sample_Template.json", "application/json")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("sample_template_share")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isBangla) "শেয়ার" else "Share",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // CARD B: CLOUD BACKUP & MULTI-DEVICE SYNC
            // =========================================================================
            item(key = "section_cloud_sync") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BackupSectionLabel(
                        title = if (isBangla) "ক্লাউড ও সিঙ্ক" else "CLOUD & SYNC"
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .bentoCardDepth(shape = bentoShape, isDarkTheme = isDark),
                        shape = bentoShape,
                        colors = CardDefaults.cardColors(containerColor = bentoContainerColor),
                        border = bentoBorder,
                        elevation = bentoElevation
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            // 1. Google Account Connection Status
                            if (currentUser == null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBangla) "গুগল অ্যাকাউন্ট" else "Google Account",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isBangla) {
                                                "ক্লাউড ব্যাকআপ ও মাল্টি-ডিভাইস সিঙ্কের জন্য সাইন-ইন করুন"
                                            } else {
                                                "Sign in to enable cloud backup & multi-device sync"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.5.sp,
                                                color = subtitleColor,
                                                lineHeight = 17.sp
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = {
                                        isSigningIn = true
                                        AuthManager.onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isSigningIn = false
                                                viewModel.onUserSignedIn()
                                                viewModel.userNotificationMessage.value = if (isBangla) {
                                                    "গুগল সাইন-ইন সফল হয়েছে!"
                                                } else {
                                                    "Signed in with Google successfully!"
                                                }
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
                                        .testTag("google_sign_in_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (isBangla) "লগইন হচ্ছে..." else "Signing in...",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.AccountCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isBangla) "গুগল সাইন-ইন করুন" else "Sign In with Google",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else {
                                // Authenticated State: Google Account Info
                                val user = currentUser!!
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF10B981).copy(alpha = 0.14f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CloudDone,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.email ?: user.displayName ?: "Google Account",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isBangla) "ক্লাউড অ্যাকাউন্ট সংযুক্ত" else "Cloud account connected",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.5.sp,
                                                color = Color(0xFF059669)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            AuthManager.signOut(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onSignOutComplete = {
                                                    viewModel.onUserSignedOut()
                                                    viewModel.userNotificationMessage.value = if (isBangla) {
                                                        "লগআউট সম্পন্ন হয়েছে"
                                                    } else {
                                                        "Signed out"
                                                    }
                                                },
                                                scope = coroutineScope
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("cloud_sign_out_button")
                                    ) {
                                        Text(
                                            text = if (isBangla) "লগআউট" else "Sign Out",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = dividerColor
                                )

                                // 2. Last Backup Status + Readable Record Counts
                                val formattedSize = when {
                                    lastBackupSize >= 1024L * 1024L ->
                                        String.format(Locale.ENGLISH, " · %.1f MB", lastBackupSize / (1024.0 * 1024.0))
                                    lastBackupSize > 0L ->
                                        " · ${(lastBackupSize / 1024L).coerceAtLeast(1L)} KB"
                                    else -> ""
                                }
                                val lastBackupFormatted = when {
                                    lastBackupTime > 0L -> timeFormatter.format(Date(lastBackupTime)) + formattedSize
                                    isCheckingCloudBackup -> if (isBangla) "যাচাই হচ্ছে..." else "Checking..."
                                    else -> if (isBangla) "কোনো ব্যাকআপ নেই" else "No cloud backup yet"
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isBangla) "সর্বশেষ ব্যাকআপ" else "Last Backup",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isCheckingCloudBackup && lastBackupTime <= 0L) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 1.8.dp,
                                                    color = primaryColor
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = lastBackupFormatted,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = if (lastBackupTime > 0L) FontWeight.Medium else FontWeight.Normal,
                                                    color = if (lastBackupTime > 0L) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        subtitleColor
                                                    }
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    cloudBackupInfo?.let { info ->
                                        val summaryParts = buildList {
                                            add(if (isBangla) "${info.accountsCount} অ্যাকাউন্ট" else "${info.accountsCount} accounts")
                                            add(if (isBangla) "${info.transactionsCount} লেনদেন" else "${info.transactionsCount} transactions")
                                            if (info.budgetsCount > 0) {
                                                add(if (isBangla) "${info.budgetsCount} বাজেট" else "${info.budgetsCount} budgets")
                                            }
                                            if (info.debtsCount > 0) {
                                                add(if (isBangla) "${info.debtsCount} ঋণ" else "${info.debtsCount} debts")
                                            }
                                            if (info.savingsGoalsCount > 0) {
                                                add(if (isBangla) "${info.savingsGoalsCount} লক্ষ্য" else "${info.savingsGoalsCount} goals")
                                            }
                                        }.joinToString(" · ")
                                        Text(
                                            text = summaryParts,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.5.sp,
                                                color = subtitleColor
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = dividerColor
                                )

                                // 3. Auto Backup Schedule Selector
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isBangla) "স্বয়ংক্রিয় ব্যাকআপ" else "Auto Backup",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDark) Color(0xFF1E2230) else Color(0xFFF1F5F9))
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AutoBackupFrequency.values().forEach { freq ->
                                            val isSelected = autoBackupFrequency == freq
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .clickable { viewModel.setAutoBackupFrequency(freq) },
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (isSelected) primaryColor else Color.Transparent,
                                                shadowElevation = if (isSelected) 1.dp else 0.dp
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isBangla) freq.labelBn else freq.labelEn,
                                                        fontSize = 13.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // 4. Back Up Now & Restore Cloud Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.backupToCloud() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("cloud_backup_now_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        enabled = !isBackingUpCloud && !isRestoringCloud,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primaryColor,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        if (isBackingUpCloud) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CloudUpload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (isBangla) "ব্যাকআপ নিন" else "Back Up Now",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.restoreFromCloud() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("cloud_restore_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.45f)),
                                        enabled = !isBackingUpCloud && !isRestoringCloud,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = primaryColor
                                        )
                                    ) {
                                        if (isRestoringCloud) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = primaryColor
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (isBangla) "ক্লাউড রিস্টোর" else "Restore Cloud",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = dividerColor
                                )

                                // 5. Multi-Device Sync Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBangla) "মাল্টি-ডিভাইস সিঙ্ক" else "Multi-Device Sync",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isBangla) {
                                                "একই অ্যাকাউন্টের সব ডিভাইসে অটো-সিঙ্ক"
                                            } else {
                                                "Keep data synced across devices on this account"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.5.sp,
                                                color = subtitleColor
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    CompactSwitch(
                                        checked = isCloudSyncEnabled,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                showSyncEnableDialog = true
                                            } else {
                                                viewModel.setCloudSyncEnabled(false)
                                            }
                                        },
                                        modifier = Modifier.testTag("cloud_sync_switch"),
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = primaryColor
                                    )
                                }

                                if (isCloudSyncEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))

                                    val hasSyncError = !cloudSyncError.isNullOrBlank() && !isSyncing
                                    val isSyncedSuccessfully = lastSyncTime > 0L && !isSyncing && !hasSyncError
                                    val statusBgColor = when {
                                        hasSyncError -> Color(0xFFF59E0B).copy(alpha = if (isDark) 0.16f else 0.11f)
                                        isSyncedSuccessfully -> Color(0xFF10B981).copy(alpha = if (isDark) 0.14f else 0.09f)
                                        else -> primaryColor.copy(alpha = if (isDark) 0.14f else 0.08f)
                                    }
                                    val statusAccentColor = when {
                                        hasSyncError -> Color(0xFFD97706)
                                        isSyncedSuccessfully -> Color(0xFF059669)
                                        else -> primaryColor
                                    }
                                    val statusLabel = when {
                                        isSyncing -> if (isBangla) "ক্লাউডের সাথে সিঙ্ক হচ্ছে..." else "Syncing with cloud..."
                                        hasSyncError -> if (isBangla) "সিঙ্ক ব্যর্থ · আবার চেষ্টা করুন" else "Sync failed · Tap Sync to retry"
                                        lastSyncTime > 0L -> {
                                            val formattedSync = timeFormatter.format(Date(lastSyncTime))
                                            if (isBangla) "সর্বশেষ সিঙ্ক · $formattedSync" else "Last synced · $formattedSync"
                                        }
                                        isCheckingCloudBackup -> if (isBangla) "ক্লাউড অবস্থা যাচাই হচ্ছে..." else "Checking cloud status..."
                                        lastBackupTime > 0L -> if (isBangla) "ক্লাউড ব্যাকআপ আছে · সিঙ্ক করুন" else "Cloud backup ready · Tap Sync"
                                        else -> if (isBangla) "সিঙ্কের জন্য প্রস্তুত" else "Ready to sync"
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(statusBgColor)
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .testTag("cloud_sync_status_banner"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        when {
                                            isSyncing || isCheckingCloudBackup -> {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    strokeWidth = 2.dp,
                                                    color = statusAccentColor
                                                )
                                            }
                                            hasSyncError -> {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = statusAccentColor,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            isSyncedSuccessfully -> {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = statusAccentColor,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = Icons.Default.CloudQueue,
                                                    contentDescription = null,
                                                    tint = statusAccentColor,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = statusLabel,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (hasSyncError) statusAccentColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            onClick = { if (!isSyncing) viewModel.syncWithCloud(force = true) },
                                            enabled = !isSyncing,
                                            shape = RoundedCornerShape(9.dp),
                                            color = primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("cloud_sync_now_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = null,
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isBangla) "সিঙ্ক" else "Sync",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = primaryColor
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

            // =========================================================================
            // CARD C: DANGER ZONE (Unified Bento Style with Safe 2-Step Confirmation)
            // =========================================================================
            item(key = "section_danger_zone") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BackupSectionLabel(
                        title = if (isBangla) "বিপদ অঞ্চল" else "DANGER ZONE",
                        color = ExpenseRed
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .bentoCardDepth(shape = bentoShape, isDarkTheme = isDark),
                        shape = bentoShape,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF231619) else Color(0xFFFFF6F6)
                        ),
                        border = BorderStroke(1.dp, ExpenseRed.copy(alpha = if (isDark) 0.34f else 0.24f)),
                        elevation = bentoElevation
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = ExpenseRed.copy(alpha = 0.15f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBangla) "সব লোকাল ডাটা মুছুন" else "Erase Local Data",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = ExpenseRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isBangla) {
                                            "স্থায়ীভাবে মুছে যাবে, ফেরানো যাবে না"
                                        } else {
                                            "Permanently deletes local records; cannot be undone"
                                        },
                                        fontSize = 12.5.sp,
                                        color = subtitleColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = { showEraseStep1Dialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("erase_all_data_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBangla) "সমস্ত তথ্য মুছে ফেলুন" else "Erase All Data",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed Liquid Glass Header pinned at top so content scrolls smoothly beneath
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "backup_restore_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("backup_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBangla) "পেছনে" else "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = if (isBangla) "ব্যাকআপ ও রিস্টোর" else "Backup & Restore",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // ==========================================
    // DIALOGS
    // ==========================================

    // Enable Cloud Sync Confirmation Dialog
    if (showSyncEnableDialog) {
        AlertDialog(
            onDismissRequest = { showSyncEnableDialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            title = {
                Text(
                    text = if (isBangla) "ক্লাউড সিঙ্ক চালু করবেন?" else "Enable Multi-Device Cloud Sync?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = if (isBangla) {
                        "মাল্টি-ডিভাইস সিঙ্ক চালু করলে আপনার গুগল অ্যাকাউন্টে থাকা সব ডিভাইসে অ্যাকাউন্ট, লেনদেন, ক্যাটাগরি ও বাজেট স্বয়ংক্রিয়ভাবে হালনাগাদ থাকবে।"
                    } else {
                        "Enabling Multi-Device Sync keeps your accounts, transactions, categories, budgets, debts, and settings automatically synced across devices signed into this Google account."
                    },
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSyncEnableDialog = false
                        viewModel.setCloudSyncEnabled(true)
                    }
                ) {
                    Text(if (isBangla) "সিঙ্ক চালু করুন" else "Enable Sync")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncEnableDialog = false }) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Erase Step 1 Dialog
    if (showEraseStep1Dialog) {
        AlertDialog(
            onDismissRequest = { showEraseStep1Dialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (isBangla) "ধাপ ১/২: আপনি কি নিশ্চিত?" else "Step 1/2: Erase All Data?",
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )
            },
            text = {
                Text(
                    text = if (isBangla) {
                        "ডিভাইসের সব অ্যাকাউন্ট, লেনদেন ও বাজেট স্থায়ীভাবে মুছে যাবে।\n\nএটি আর ফিরিয়ে আনা যাবে না।"
                    } else {
                        "Permanently deletes all local accounts, transactions, and budgets from this device.\n\nThis action cannot be undone."
                    },
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseStep1Dialog = false
                        showEraseStep2Dialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(
                        text = if (isBangla) "পরবর্তী ধাপ" else "Proceed to Step 2",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseStep1Dialog = false }) {
                    Text(
                        text = if (isBangla) "বাতিল" else "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    // Erase Step 2 Dialog (Final explicit confirmation + preserve cloud choice)
    if (showEraseStep2Dialog) {
        AlertDialog(
            onDismissRequest = { showEraseStep2Dialog = false },
            containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (isBangla) "ধাপ ২/২: চূড়ান্ত নিশ্চিতকরণ" else "Step 2/2: Final Confirmation",
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isBangla) {
                            "স্থানীয় ডাটা মোছার আগে ক্লাউড ব্যাকআপের অপশন নির্বাচন করুন:"
                        } else {
                            "Review cloud backup protection before deleting local records:"
                        },
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (preserveCloudDataOnErase) {
                            Color(0xFF10B981).copy(alpha = if (isDark) 0.18f else 0.10f)
                        } else {
                            ExpenseRed.copy(alpha = if (isDark) 0.18f else 0.10f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (preserveCloudDataOnErase) Color(0xFF10B981).copy(alpha = 0.4f) else ExpenseRed.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { preserveCloudDataOnErase = !preserveCloudDataOnErase }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = preserveCloudDataOnErase,
                                onCheckedChange = { preserveCloudDataOnErase = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF10B981))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isBangla) "ক্লাউড ডাটা সুরক্ষিত রাখুন (প্রস্তাবিত)" else "Preserve Cloud Data (Recommended)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (preserveCloudDataOnErase) Color(0xFF10B981) else ExpenseRed
                                )
                                Text(
                                    text = if (isBangla) {
                                        "গুগল ক্লাউড ব্যাকআপ অক্ষত থাকবে"
                                    } else {
                                        "Keeps your Google cloud backup safe"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEraseStep2Dialog = false
                        viewModel.eraseAllData(preserveCloud = preserveCloudDataOnErase)
                        onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text(
                        text = if (isBangla) "স্থায়ীভাবে মুছে ফেলুন" else "Permanently Erase",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseStep2Dialog = false }) {
                    Text(
                        text = if (isBangla) "বাতিল" else "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

@Composable
private fun BackupSectionLabel(
    title: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 1.0.sp
        ),
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}
