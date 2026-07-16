package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.BackupEntity
import com.example.data.BackupRepository
import com.example.network.ServerFileDto
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TestrxBoxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Room DB
        val database = AppDatabase.getDatabase(this)
        val repository = BackupRepository(database.backupDao())
        val factory = MainViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]

        setContent {
            val themeState by viewModel.selectedTheme.collectAsStateWithLifecycle()
            
            TestrxBoxTheme(selectedTheme = themeState) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(viewModel: MainViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // --- STATES ---
    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableIntStateOf(0) } // 0=Editor, 1=Emulator, 2=Hosting/DB
    var showBackupDialog by remember { mutableStateOf(false) }
    var showCustomUploadDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    // Form Inputs
    var backupNameInput by remember { mutableStateOf("") }
    var backupExtInput by remember { mutableStateOf(".html") }
    var customUploadNameInput by remember { mutableStateOf("") }
    var customUploadExtInput by remember { mutableStateOf(".html") }

    // Alert Dialog state
    var showAlertDialog by remember { mutableStateOf(false) }
    var alertMsg by remember { mutableStateOf("") }
    var alertType by remember { mutableStateOf("info") }

    // View Model states
    val code by viewModel.codeText.collectAsStateWithLifecycle()
    val version by viewModel.versionCounter.collectAsStateWithLifecycle()
    val activeTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    val serverUrlVal by viewModel.serverUrl.collectAsStateWithLifecycle()
    
    val widthVal by viewModel.previewWidth.collectAsStateWithLifecycle()
    val heightVal by viewModel.previewHeight.collectAsStateWithLifecycle()
    val scaleVal by viewModel.previewScale.collectAsStateWithLifecycle()
    val isLocked by viewModel.isScreenLocked.collectAsStateWithLifecycle()

    val sysLogs by viewModel.systemLogs.collectAsStateWithLifecycle()
    val errLogs by viewModel.errorLogs.collectAsStateWithLifecycle()
    val isServerLoadingVal by viewModel.isServerLoading.collectAsStateWithLifecycle()
    val currentPathVal by viewModel.currentServerPath.collectAsStateWithLifecycle()
    val serverFilesList by viewModel.serverFiles.collectAsStateWithLifecycle()
    val quickCommandVal by viewModel.quickCommandText.collectAsStateWithLifecycle()
    val hackerConsoleLogsList by viewModel.hackerConsoleLogs.collectAsStateWithLifecycle()
    val isHackerConsoleRunningVal by viewModel.isHackerConsoleRunning.collectAsStateWithLifecycle()
    val localBackupsList by viewModel.backups.collectAsStateWithLifecycle()

    // Splash Timer
    LaunchedEffect(Unit) {
        delay(2500)
        showSplash = false
    }

    // Monitor events
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowAlert -> {
                    alertMsg = event.message
                    alertType = event.type
                    showAlertDialog = true
                }
            }
        }
    }

    // --- MAIN RENDER ---
    Box(modifier = Modifier.fillMaxSize()) {
        if (showSplash) {
            SplashScreen()
        } else {
            if (activeTheme == AppTheme.DEFAULT) {
                AmbientGlowMeshBackground()
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = if (activeTheme == AppTheme.DEFAULT) Color.Transparent else MaterialTheme.colorScheme.background,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "TestrxBox Tools",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Box(
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "V$version",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        actions = {
                            // Theme Dropdown Menu Icon
                            var showThemeMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showThemeMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = "Pilih Tema",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                DropdownMenu(
                                    expanded = showThemeMenu,
                                    onDismissRequest = { showThemeMenu = false },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                ) {
                                    AppTheme.values().forEach { theme ->
                                        DropdownMenuItem(
                                            text = { Text(theme.displayName, color = MaterialTheme.colorScheme.onSurface) },
                                            onClick = {
                                                viewModel.changeTheme(theme)
                                                showThemeMenu = false
                                            },
                                            leadingIcon = {
                                                if (activeTheme == theme) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = if (activeTheme == AppTheme.DEFAULT) Color.Transparent else MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = if (activeTheme == AppTheme.DEFAULT) Color(0xCC090D16) else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (activeTheme == AppTheme.DEFAULT) 0.dp else 8.dp,
                        windowInsets = WindowInsets.navigationBars,
                        modifier = if (activeTheme == AppTheme.DEFAULT) Modifier.border(BorderStroke(0.8.dp, Color(0x1AFFFFFF))) else Modifier
                    ) {
                        NavigationBarItem(
                            selected = currentTab == 0,
                            onClick = { currentTab = 0 },
                            icon = { Icon(Icons.Default.Code, "Editor") },
                            label = { Text("Editor") }
                        )
                        NavigationBarItem(
                            selected = currentTab == 1,
                            onClick = { currentTab = 1 },
                            icon = { Icon(Icons.Default.DeveloperMode, "Simulator") },
                            label = { Text("Pratinjau") }
                        )
                        NavigationBarItem(
                            selected = currentTab == 2,
                            onClick = { currentTab = 2 },
                            icon = { Icon(Icons.Default.CloudQueue, "Hosting") },
                            label = { Text("Database") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        0 -> EditorTab(
                            viewModel = viewModel,
                            code = code,
                            quickCommand = quickCommandVal,
                            clipboardManager = clipboardManager,
                            onSaveBackupClick = { showBackupDialog = true }
                        )
                        1 -> EmulatorTab(
                            viewModel = viewModel,
                            code = code,
                            width = widthVal,
                            height = heightVal,
                            scale = scaleVal,
                            isLocked = isLocked,
                            sysLogs = sysLogs,
                            errLogs = errLogs,
                            onSettingsClick = { showSettingsDialog = true }
                        )
                        2 -> DatabaseTab(
                            viewModel = viewModel,
                            serverUrl = serverUrlVal,
                            isServerLoading = isServerLoadingVal,
                            currentPath = currentPathVal,
                            serverFiles = serverFilesList,
                            localBackups = localBackupsList,
                            onUploadCustomClick = { showCustomUploadDialog = true }
                        )
                    }
                }
            }
        }

        // --- HACKER CONSOLE OVERLAY ---
        if (isHackerConsoleRunningVal) {
            HackerConsoleOverlay(logs = hackerConsoleLogsList)
        }

        // --- DIALOGS ---

        // Local Backup Dialog
        if (showBackupDialog) {
            AlertDialog(
                onDismissRequest = { showBackupDialog = false },
                title = { Text("Simpan Backup Kode", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = backupNameInput,
                            onValueChange = { backupNameInput = it },
                            label = { Text("Nama Backup") },
                            placeholder = { Text("contoh: update_nav_baru") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Column {
                            Text("Ekstensi File", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { backupExtInput = ".html" }) {
                                    RadioButton(selected = backupExtInput == ".html", onClick = { backupExtInput = ".html" })
                                    Text(".html", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { backupExtInput = ".php" }) {
                                    RadioButton(selected = backupExtInput == ".php", onClick = { backupExtInput = ".php" })
                                    Text(".php", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.saveBackup(backupNameInput, backupExtInput)
                            showBackupDialog = false
                            backupNameInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBackupDialog = false }) { Text("Batal") }
                }
            )
        }

        // Custom Folder Upload Dialog
        if (showCustomUploadDialog) {
            AlertDialog(
                onDismissRequest = { showCustomUploadDialog = false },
                title = { Text("Upload ke Folder Spesifik", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Folder Aktif: /${currentPathVal.ifEmpty { "Utama" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = customUploadNameInput,
                            onValueChange = { customUploadNameInput = it },
                            label = { Text("Nama File") },
                            placeholder = { Text("nama_file_baru") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Column {
                            Text("Ekstensi File", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { customUploadExtInput = ".html" }) {
                                    RadioButton(selected = customUploadExtInput == ".html", onClick = { customUploadExtInput = ".html" })
                                    Text(".html", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { customUploadExtInput = ".php" }) {
                                    RadioButton(selected = customUploadExtInput == ".php", onClick = { customUploadExtInput = ".php" })
                                    Text(".php", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (customUploadNameInput.isBlank()) {
                                viewModel.addSystemLog("Upload failed: file name empty.")
                            } else {
                                viewModel.uploadCustomFile(
                                    path = currentPathVal,
                                    filename = customUploadNameInput.trim(),
                                    ext = customUploadExtInput
                                )
                                showCustomUploadDialog = false
                                customUploadNameInput = ""
                            }
                        }
                    ) {
                        Text("Upload Di Sini")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomUploadDialog = false }) { Text("Batal") }
                }
            )
        }

        // Settings / Viewport Config Dialog
        if (showSettingsDialog) {
            var tempWidth by remember { mutableStateOf(widthVal.toString()) }
            var tempHeight by remember { mutableStateOf(heightVal.toString()) }
            var tempScale by remember { mutableStateOf(scaleVal.toString()) }

            AlertDialog(
                onDismissRequest = { showSettingsDialog = false },
                title = { Text("Pengaturan Pratinjau Emulator", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = tempWidth,
                                onValueChange = { tempWidth = it },
                                label = { Text("Lebar (px)") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = tempHeight,
                                onValueChange = { tempHeight = it },
                                label = { Text("Tinggi (px)") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                singleLine = true
                            )
                        }
                        OutlinedTextField(
                            value = tempScale,
                            onValueChange = { tempScale = it },
                            label = { Text("Tingkat Skala/Zoom (%)") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val w = tempWidth.toIntOrNull() ?: 360
                            val h = tempHeight.toIntOrNull() ?: 760
                            val s = tempScale.toIntOrNull() ?: 100
                            viewModel.updateViewport(w, h)
                            viewModel.updateScale(s)
                            showSettingsDialog = false
                        }
                    ) {
                        Text("Terapkan & Tutup")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSettingsDialog = false }) { Text("Batal") }
                }
            )
        }

        // Base App Alert Dialog (Beautiful Custom Material Alert)
        if (showAlertDialog) {
            val alertTitle = when (alertType) {
                "success" -> "Berhasil"
                "error" -> "Kesalahan"
                else -> "Informasi"
            }
            val alertColor = when (alertType) {
                "success" -> Color(0xFF10B981)
                "error" -> Color(0xFFEF4444)
                else -> Color(0xFF3B82F6)
            }

            AlertDialog(
                onDismissRequest = { showAlertDialog = false },
                icon = {
                    Icon(
                        imageVector = when (alertType) {
                            "success" -> Icons.Default.CheckCircle
                            "error" -> Icons.Default.Error
                            else -> Icons.Default.Info
                        },
                        contentDescription = alertTitle,
                        tint = alertColor,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = { Text(alertTitle, fontWeight = FontWeight.Bold, color = alertColor) },
                text = {
                    Text(
                        text = alertMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showAlertDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = alertColor)
                    ) {
                        Text("OK", color = Color.White)
                    }
                },
                dismissButton = {
                    if (alertType == "error") {
                        TextButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(alertMsg))
                                scope.launch {
                                    viewModel.addSystemLog("Error message copied to clipboard.")
                                }
                            }
                        ) {
                            Text("Salin Error")
                        }
                    }
                }
            )
        }
    }
}

// ==========================================
// --- SCREEN TABS ---
// ==========================================

@Composable
fun EditorTab(
    viewModel: MainViewModel,
    code: String,
    quickCommand: String,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    onSaveBackupClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcoming Brand Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🚀",
                        fontSize = 32.sp,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Column {
                        Text(
                            text = "TestrxBox Workspace",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tulis skrip & injeksikan perintah cepat secara instan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Source Code Workspace Editor
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target Code Sandbox (HTML)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Copy button
                            IconButton(onClick = {
                                clipboardManager.setText(AnnotatedString(code))
                                viewModel.addSystemLog("Editor source code copied.")
                            }) {
                                Icon(Icons.Default.ContentCopy, "Salin Kode", modifier = Modifier.size(20.dp))
                            }
                            // Paste button
                            IconButton(onClick = {
                                clipboardManager.getText()?.text?.let {
                                    viewModel.codeText.value = it
                                    viewModel.versionCounter.value += 1
                                    viewModel.addSystemLog("Pasted code into editor.")
                                }
                            }) {
                                Icon(Icons.Default.ContentPaste, "Tempel Kode", modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Main Editor TextField
                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            viewModel.codeText.value = it
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .testTag("code_editor_input"),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        placeholder = { Text("Tulis HTML/CSS/JS di sini...", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            }
        }

        // Quick Command / Injection Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "AI JSON Override Commands",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = quickCommand,
                        onValueChange = { viewModel.quickCommandText.value = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("quick_command_input"),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        placeholder = { Text("[{\"snippet\":\"...\",\"target\":\"...\",\"action\":\"replace\"}]", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Buttons Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.applyQuickCommand() },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("run_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("▶️ Run", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                clipboardManager.getText()?.text?.let { clipboardText ->
                                    viewModel.quickCommandText.value = clipboardText
                                    viewModel.applyQuickCommand()
                                }
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .height(46.dp)
                                .testTag("auto_run_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🚀 Auto-Run", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.appBeautifyCode() },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("beautify_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🪄 Rapi Kode", style = TextStyle(fontWeight = FontWeight.Bold))
                        }

                        OutlinedButton(
                            onClick = { viewModel.appFixSyntaxDiagnostic() },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("syntax_fix_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("🩺 Syntax Fix", style = TextStyle(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Quick File Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveBackupClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Backup Lokal", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmulatorTab(
    viewModel: MainViewModel,
    code: String,
    width: Int,
    height: Int,
    scale: Int,
    isLocked: Boolean,
    sysLogs: List<String>,
    errLogs: List<String>,
    onSettingsClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val activeTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Interceptor JS Bridge Setup
    val consoleBridge = remember {
        ConsoleBridge(
            onLogReceived = { viewModel.addSystemLog(it) },
            onErrorReceived = { viewModel.addErrorLog(it) }
        )
    }

    // Process code to inject JS Logger Bridge
    val injectedCode = remember(code) {
        val bridgeScript = consoleBridge.getInterceptorScript()
        if (code.contains("<head>")) {
            code.replace("<head>", "<head>\n$bridgeScript")
        } else {
            "$bridgeScript\n$code"
        }
    }

    // Force refresh WebView on code change
    LaunchedEffect(injectedCode) {
        webViewRef?.loadDataWithBaseURL("https://localhost/", injectedCode, "text/html", "UTF-8", null)
    }

    // Layout configuration
    val viewWidthDp = (width * (scale / 100f)).dp
    val viewHeightDp = (height * (scale / 100f)).dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Emulator Header Configurations
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Pengaturan Device", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.toggleScreenLock() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = if (isLocked) "Buka Layar" else "Kunci Layar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Phone Frame Live Simulation
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer Phone Frame
                Card(
                    shape = RoundedCornerShape(32.dp),
                    border = BorderStroke(6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .width(viewWidthDp + 24.dp)
                        .height(viewHeightDp + 56.dp)
                        .shadow(16.dp, RoundedCornerShape(32.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Notch Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                    .background(Color.Black)
                            )
                        }

                        // WebView Canvas Area
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(Color.White)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        webViewClient = WebViewClient()
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.useWideViewPort = true
                                        settings.loadWithOverviewMode = true
                                        
                                        // Dynamic Bridge Injection
                                        addJavascriptInterface(consoleBridge, "AndroidBridge")
                                        
                                        loadDataWithBaseURL("https://localhost/", injectedCode, "text/html", "UTF-8", null)
                                        webViewRef = this
                                    }
                                },
                                update = { webView ->
                                    webViewRef = webView
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Disabled Layer when Locked Screen is on
                            if (isLocked) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.02f))
                                        .clickable(enabled = false) {} // Consume all touches
                                )
                            }
                        }

                        // Bottom Virtual Navigation Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { webViewRef?.goBack() }) {
                                Icon(Icons.Default.ArrowBack, "Back", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = {
                                webViewRef?.loadDataWithBaseURL("https://localhost/", injectedCode, "text/html", "UTF-8", null)
                                viewModel.addSystemLog("Simulator Home reloaded.")
                            }) {
                                Icon(Icons.Default.Home, "Home", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { /* No-Op Recents */ }) {
                                Icon(Icons.Default.CropSquare, "Recents", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Dual Log Terminals Console
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Console 1: Deteksi Error (Red Alert Terminal)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = if (activeTheme == AppTheme.DEFAULT) Color(0x1F2C0B0B) else Color(0xFF0F0505)),
                    border = BorderStroke(1.dp, Color(0xFF7F1D1D))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (activeTheme == AppTheme.DEFAULT) Color(0x997F1D1D) else Color(0xFF7F1D1D))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Console: Deteksi Error",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Clear",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clickable { viewModel.clearErrorLogs() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .padding(10.dp)
                        ) {
                            if (errLogs.isEmpty()) {
                                Text(
                                    "Tidak terdeteksi error pada JavaScript.",
                                    color = Color(0xFFFCA5A5).copy(alpha = 0.5f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(errLogs) { log ->
                                        Text(
                                            log,
                                            color = Color(0xFFF87171),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.padding(bottom = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Console 2: Sistem Berjalan (Green System Logs)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = if (activeTheme == AppTheme.DEFAULT) Color(0x1F0B2212) else Color(0xFF050F06)),
                    border = BorderStroke(1.dp, Color(0xFF064E3B))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (activeTheme == AppTheme.DEFAULT) Color(0x99064E3B) else Color(0xFF064E3B))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Console: Sistem Berjalan",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Clear",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clickable { viewModel.clearSystemLogs() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .padding(10.dp)
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(sysLogs) { log ->
                                    Text(
                                        log,
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(bottom = 2.dp)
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
fun DatabaseTab(
    viewModel: MainViewModel,
    serverUrl: String,
    isServerLoading: Boolean,
    currentPath: String,
    serverFiles: List<ServerFileDto>,
    localBackups: List<BackupEntity>,
    onUploadCustomClick: () -> Unit
) {
    var editServerUrl by remember { mutableStateOf(serverUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Server Configuration Panel
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Web Server Base URL Configuration",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "Kosongkan untuk mengaktifkan Simulated Web Hosting internal, atau masukkan URL domain PHP Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editServerUrl,
                            onValueChange = { editServerUrl = it },
                            placeholder = { Text("https://mydomain.com/api") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            )
                        )
                        Button(
                            onClick = {
                                viewModel.serverUrl.value = editServerUrl.trim()
                                viewModel.loadServerFiles("")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }

        // Simulated Remote Server Explorer / Explorer Tree
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (serverUrl.isEmpty()) "Simulated Server Hosting" else "Live Hosting Files",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Path: /${currentPath.ifEmpty { "Utama" }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (currentPath.isNotEmpty()) {
                            IconButton(onClick = {
                                val parent = if (currentPath.contains("/")) currentPath.substring(0, currentPath.lastIndexOf("/")) else ""
                                viewModel.loadServerFiles(parent)
                            }) {
                                Icon(Icons.Default.ArrowBack, "Back folder")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isServerLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (serverFiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Folder kosong.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            serverFiles.forEach { file ->
                                ServerFileItem(file = file, onClick = {
                                    if (file.type == "dir") {
                                        viewModel.loadServerFiles(file.path)
                                    } else {
                                        viewModel.selectServerFile(file.path)
                                    }
                                })
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Easy index/panel uploads
                    Text("Upload Cepat File Utama:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.uploadIndexOrPanel("index", ".html") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("📥 Index.html")
                        }
                        Button(
                            onClick = { viewModel.uploadIndexOrPanel("paneladmin", ".php") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("📥 Panel.php")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onUploadCustomClick,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Upload Ke Folder Spesifik", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Room Local Backup Manager Table
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Saved Backups Manager (Room DB)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (localBackups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Tidak ada file backup tersimpan.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                Text("Gunakan tab Editor untuk menyimpan backup.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            localBackups.forEach { backup ->
                                BackupItem(
                                    backup = backup,
                                    onRestore = { viewModel.restoreBackup(backup) },
                                    onDelete = { viewModel.deleteBackup(backup) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Branding Footer
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("@donitata1717", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
                Text("cs/wa: 6285156776974", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f))
                Text("Developer & Modder Utilities", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f))
            }
        }
    }
}

// ==========================================
// --- REUSABLE SUB-COMPONENTS ---
// ==========================================

@Composable
fun ServerFileItem(file: ServerFileDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .clickable { onClick() }
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Text(
                text = if (file.type == "dir") "📁" else "📄",
                fontSize = 18.sp,
                modifier = Modifier.padding(end = 10.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (file.type == "file") {
                    Text(
                        text = "Ukuran: ${file.size} KB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
        Icon(
            imageVector = if (file.type == "dir") Icons.Default.ChevronRight else Icons.Default.FileDownload,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun BackupItem(
    backup: BackupEntity,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val date = remember(backup.timestamp) {
        java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(backup.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp)
            .testTag("backup_list_item"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${backup.name}${backup.extension}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = "${backup.sizeKb} KB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onRestore, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Restore, "Restore", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// --- PREMIUM ROCKET SPLASH SCREEN ---
@Composable
fun SplashScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "Splash animation")
    
    val rocketScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rocket scale"
    )

    val rocketTranslateY by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rocket translation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF020617))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = "🚀",
                fontSize = 72.sp,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = rocketScale
                        scaleY = rocketScale
                        translationY = rocketTranslateY
                    }
                    .padding(bottom = 24.dp)
            )

            Text(
                text = "TestrxBox Tools 2026",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "made by @donitata1717",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF818CF8),
                textAlign = TextAlign.Center
            )

            Text(
                text = "cs/wa: 6285156776974",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(48.dp))

            CircularProgressIndicator(
                color = Color(0xFF818CF8),
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

// --- MATRIX HACKER OVERLAY LOGS ---
@Composable
fun HackerConsoleOverlay(logs: List<String>) {
    Dialog(onDismissRequest = {}) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .border(2.dp, Color(0xFF00FF00), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header console
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Red)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Yellow)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Green)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Root Console [Injeksi AI...]",
                        color = Color(0xFF00FF00).copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Divider(color = Color(0xFF005500), thickness = 1.dp)

                Spacer(modifier = Modifier.height(8.dp))

                // Log outputs
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs) { log ->
                        Text(
                            text = log,
                            color = Color(0xFF39FF14),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

// --- AMBIENT GLOW MESH BACKGROUND FOR FROSTED GLASS THEME ---
@Composable
fun AmbientGlowMeshBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020617)) // Slate 950 base
    ) {
        // Top-left soft Indigo glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.TopStart)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x2B818CF8), // Soft Indigo-400
                            Color.Transparent
                        )
                    )
                )
        )
        // Center-right soft Fuchsia glow
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .fillMaxHeight(0.6f)
                .align(Alignment.CenterEnd)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x22F472B6), // Soft Fuchsia-400
                            Color.Transparent
                        )
                    )
                )
        )
        // Bottom-left soft Blue glow
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .fillMaxHeight(0.5f)
                .align(Alignment.BottomStart)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x223B82F6), // Soft Blue-500
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
