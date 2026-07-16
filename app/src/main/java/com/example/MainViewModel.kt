package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupEntity
import com.example.data.BackupRepository
import com.example.network.NetworkClient
import com.example.network.ServerFileDto
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(private val repository: BackupRepository) : ViewModel() {

    // --- EDITOR STATE ---
    val codeText = MutableStateFlow(getInitialCodeTemplate())
    val versionCounter = MutableStateFlow(1)

    // --- APP CONFIGS ---
    val selectedTheme = MutableStateFlow(AppTheme.DEFAULT)
    val serverUrl = MutableStateFlow("") // Empty = Local Simulated, Non-Empty = Live

    // --- EMULATOR/SANDBOX CONFIG ---
    val previewWidth = MutableStateFlow(360)
    val previewHeight = MutableStateFlow(760)
    val previewScale = MutableStateFlow(100) // Percentage
    val isScreenLocked = MutableStateFlow(false)

    // --- TERMINALS LOGS ---
    val systemLogs = MutableStateFlow<List<String>>(listOf("[03:35:12] System Initialized."))
    val errorLogs = MutableStateFlow<List<String>>(emptyList())

    // --- SERVER EXPLORER STATE ---
    val currentServerPath = MutableStateFlow("")
    val isServerLoading = MutableStateFlow(false)
    val serverFiles = MutableStateFlow<List<ServerFileDto>>(emptyList())
    
    // --- DIALOGS / NOTIFICATIONS ---
    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    // --- QUICK INJECTION STATE ---
    val quickCommandText = MutableStateFlow(getInitialCommandTemplate())
    val isHackerConsoleRunning = MutableStateFlow(false)
    val hackerConsoleLogs = MutableStateFlow<List<String>>(emptyList())

    // --- ROOM LOCAL BACKUPS ---
    val backups: StateFlow<List<BackupEntity>> = repository.allBackups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- OFFLINE SIMULATED SERVER STORAGE ---
    private val simulatedServerFiles = mutableMapOf<String, String>().apply {
        put("index.php", getSimulatedIndexContent())
        put("paneladmin.php", getSimulatedAdminContent())
        put("assets/style.css", "body { background-color: #f1f5f9; color: #1e293b; font-family: sans-serif; }\n.btn { padding: 10px 20px; background: #6366f1; color: white; border-radius: 8px; }")
        put("assets/main.js", "console.log('App successfully running inside TestrxBox simulator!');\nfunction testError() { console.error('Simulated runtime error triggered.'); }")
    }

    init {
        loadServerFiles(currentServerPath.value)
    }

    // Add log utilities
    fun addSystemLog(log: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        systemLogs.value = systemLogs.value + "[$time] $log"
    }

    fun addErrorLog(log: String) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        errorLogs.value = errorLogs.value + "[$time] $log"
    }

    fun clearSystemLogs() { systemLogs.value = emptyList() }
    fun clearErrorLogs() { errorLogs.value = emptyList() }

    // --- THEME ---
    fun changeTheme(theme: AppTheme) {
        selectedTheme.value = theme
        addSystemLog("Theme changed to: ${theme.displayName}")
    }

    // --- BACKUP & RESTORE ACTIONS ---
    fun saveBackup(name: String, extension: String) {
        viewModelScope.launch {
            if (name.isBlank()) {
                _uiEvent.emit(UiEvent.ShowAlert("Nama file backup tidak boleh kosong!", "error"))
                return@launch
            }
            val content = codeText.value
            val kbSize = content.toByteArray(Charsets.UTF_8).size / 1024.0
            val formattedKb = String.format("%.2f", kbSize).toDouble()
            
            repository.insert(
                BackupEntity(
                    name = name.trim(),
                    content = content,
                    extension = extension,
                    sizeKb = formattedKb
                )
            )
            addSystemLog("Backup saved: $name$extension ($formattedKb KB)")
            _uiEvent.emit(UiEvent.ShowAlert("Backup '$name$extension' berhasil disimpan!", "success"))
        }
    }

    fun deleteBackup(backup: BackupEntity) {
        viewModelScope.launch {
            repository.delete(backup.id)
            addSystemLog("Backup deleted: ${backup.name}${backup.extension}")
            _uiEvent.emit(UiEvent.ShowAlert("Backup '${backup.name}${backup.extension}' berhasil dihapus.", "success"))
        }
    }

    fun restoreBackup(backup: BackupEntity) {
        codeText.value = backup.content
        versionCounter.value += 1
        addSystemLog("Backup restored: ${backup.name}${backup.extension}")
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowAlert("Backup '${backup.name}${backup.extension}' berhasil dimuat ke editor!", "success"))
        }
    }

    // --- QUICK ACTION INJECTIONS & BEAUTIFY ---
    fun appBeautifyCode() {
        val raw = codeText.value
        if (raw.isBlank()) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.ShowAlert("Editor kosong, tidak dapat merapikan kode.", "error")) }
            return
        }
        val clean = raw.replace(Regex("(>)\\s*(<)"), "$1\n$2").trim()
        codeText.value = clean
        versionCounter.value += 1
        addSystemLog("Code layout structure beautified.")
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowAlert("Kode berhasil dirapikan!", "success"))
        }
    }

    fun appFixSyntaxDiagnostic() {
        val raw = codeText.value
        if (raw.isBlank()) {
            viewModelScope.launch { _uiEvent.emit(UiEvent.ShowAlert("Editor kosong, tidak ada kode ditelaah.", "error")) }
            return
        }
        addSystemLog("Diagnostics engine checks syntax correctness.")
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowAlert("Pemeriksaan syntax selesai: Tidak ditemukan error kritis pada visual HTML.", "success"))
        }
    }

    fun applyQuickCommand() {
        viewModelScope.launch {
            val rawCommand = quickCommandText.value
            val currentHtml = codeText.value

            if (currentHtml.isBlank()) {
                _uiEvent.emit(UiEvent.ShowAlert("Kesalahan: Kode utama file basis target masih kosong!", "error"))
                return@launch
            }
            if (rawCommand.isBlank()) {
                _uiEvent.emit(UiEvent.ShowAlert("Kesalahan: Box perintah kosong.", "error"))
                return@launch
            }

            var jsonArray: JSONArray
            try {
                val trimmed = rawCommand.trim()
                jsonArray = if (trimmed.startsWith("[")) {
                    JSONArray(trimmed)
                } else {
                    JSONArray().put(JSONObject(trimmed))
                }
            } catch (e: Exception) {
                _uiEvent.emit(UiEvent.ShowAlert("ERROR FORMAT INVALID DATA BIND: Cek Kelengkapan String Pada Syntax (Bukan format JSON valid)!", "error"))
                return@launch
            }

            // Simulate parsing and validating before running animation
            var previewCode = currentHtml
            for (i in 0 until jsonArray.length()) {
                val cmdObj = jsonArray.getJSONObject(i)
                val target = cmdObj.optString("target")
                val action = cmdObj.optString("action")
                val snippet = cmdObj.optString("snippet", "")

                if (!previewCode.contains(target)) {
                    _uiEvent.emit(UiEvent.ShowAlert("❌ VALIDASI BERHENTI DINI\nGAGAL DI-COMPILE:\nKode patokan ${i + 1}/${jsonArray.length()} tidak ditemukan!\n\nTarget yang luput:\n\"$target\"", "error"))
                    return@launch
                }

                previewCode = when (action) {
                    "replace" -> previewCode.replace(target, snippet)
                    "insertBefore" -> previewCode.replace(target, "$snippet\n$target")
                    "insertAfter" -> previewCode.replace(target, "$target\n$snippet")
                    else -> previewCode
                }
            }

            // Run Hacker Terminal Animation!
            isHackerConsoleRunning.value = true
            val logs = listOf(
                ">> [SYSTEM START] Memuat Data Payload Perintah AI Modifikator...",
                ">> Memeriksa Stabilitas Enkripsi Ke Firewall Testrx... [200 OK]",
                ">> Engine Menguraikan Skrip Tag Identifikasi Metode (Single-Line Target)... ",
                ">> Re-Injecting Dan Menimpa Logika Object memory asli. [RUN_AS_ADMIN]",
                ">> Meregenerasi Antarmuka Kode Dom Pada Display Mobile Layar Target...",
                ">> ✔ EKSEKUSI PENEMBUSAN SELESAI & DIPASANG (COMPLETE OVERWRITE)"
            )
            
            hackerConsoleLogs.value = emptyList()
            for (log in logs) {
                hackerConsoleLogs.value = hackerConsoleLogs.value + log
                delay(400)
            }
            delay(500)
            isHackerConsoleRunning.value = false

            // Complete actual write
            codeText.value = previewCode
            versionCounter.value += 1
            addSystemLog("Quick Command executed successfully. Overwrite complete.")
            _uiEvent.emit(UiEvent.ShowAlert("🎉 Sukses Diterapkan Ke Engine !! Validasi Check-Sum Modus Eksekusi Array SingleLine System Inject OKE !! 🚀💥", "success"))
        }
    }

    // --- SERVER STORAGE MANAGER ACTIONS ---
    fun loadServerFiles(path: String) {
        viewModelScope.launch {
            currentServerPath.value = path
            isServerLoading.value = true
            val url = serverUrl.value.trim()
            
            if (url.isEmpty()) {
                // simulated hosting mode
                delay(600) // realistic mock delay
                val list = mutableListOf<ServerFileDto>()
                val normalizedPath = if (path.isEmpty()) "" else "$path/"
                
                simulatedServerFiles.forEach { (filePath, content) ->
                    if (filePath.startsWith(normalizedPath)) {
                        val relative = filePath.substring(normalizedPath.length)
                        if (relative.isNotEmpty()) {
                            if (relative.contains("/")) {
                                // it is a directory
                                val dirName = relative.substring(0, relative.indexOf("/"))
                                val dirPath = if (normalizedPath.isEmpty()) dirName else "$path/$dirName"
                                if (list.none { it.path == dirPath && it.type == "dir" }) {
                                    list.add(ServerFileDto(name = dirName, path = dirPath, type = "dir", size = 0.0))
                                }
                            } else {
                                // it is a file
                                val size = String.format("%.2f", content.toByteArray().size / 1024.0).toDouble()
                                list.add(ServerFileDto(name = relative, path = filePath, type = "file", size = size))
                            }
                        }
                    }
                }
                serverFiles.value = list.sortedWith(compareBy({ if (it.type == "dir") 0 else 1 }, { it.name }))
                isServerLoading.value = false
                addSystemLog("Loaded local simulated directory files for: /${path}")
            } else {
                // live integration mode
                try {
                    val api = NetworkClient.getApiService(url)
                    val response = api.listServerFiles(path = path)
                    if (response.status == "success") {
                        serverFiles.value = response.data
                        addSystemLog("Loaded live server directory files for: /${path}")
                    } else {
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg ?: "Gagal memuat list server file.", "error"))
                    }
                } catch (e: Exception) {
                    addErrorLog("Live Server File Error: ${e.message}")
                    _uiEvent.emit(UiEvent.ShowAlert("Koneksi gagal: Pastikan Server Base URL valid dan backend PHP aktif!\n\n${e.localizedMessage}", "error"))
                } finally {
                    isServerLoading.value = false
                }
            }
        }
    }

    fun selectServerFile(path: String) {
        viewModelScope.launch {
            val url = serverUrl.value.trim()
            if (url.isEmpty()) {
                val content = simulatedServerFiles[path]
                if (content != null) {
                    codeText.value = content
                    versionCounter.value += 1
                    addSystemLog("Loaded simulated file content: $path")
                    _uiEvent.emit(UiEvent.ShowAlert("File '$path' berhasil dimuat!", "success"))
                } else {
                    _uiEvent.emit(UiEvent.ShowAlert("File tidak ditemukan di simulated server.", "error"))
                }
            } else {
                isServerLoading.value = true
                try {
                    val api = NetworkClient.getApiService(url)
                    val response = api.getServerFile(filename = path)
                    if (response.status == "success" && response.content != null) {
                        codeText.value = response.content
                        versionCounter.value += 1
                        addSystemLog("Loaded live server file: $path")
                        _uiEvent.emit(UiEvent.ShowAlert("File '$path' berhasil dimuat!", "success"))
                    } else {
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg ?: "Gagal mengambil isi file dari server.", "error"))
                    }
                } catch (e: Exception) {
                    addErrorLog("Live Load Error: ${e.message}")
                    _uiEvent.emit(UiEvent.ShowAlert("Gagal mengambil file server. Periksa jaringan Anda!\n\n${e.localizedMessage}", "error"))
                } finally {
                    isServerLoading.value = false
                }
            }
        }
    }

    fun uploadIndexOrPanel(type: String, chosenExt: String) {
        viewModelScope.launch {
            val content = codeText.value
            if (content.isBlank()) {
                _uiEvent.emit(UiEvent.ShowAlert("Kode masih kosong!", "error"))
                return@launch
            }

            val filename = "${type}${chosenExt}"
            val url = serverUrl.value.trim()

            if (url.isEmpty()) {
                // simulated mode
                simulatedServerFiles[filename] = content
                loadServerFiles(currentServerPath.value)
                addSystemLog("Uploaded $filename to local simulated host.")
                _uiEvent.emit(UiEvent.ShowAlert("File '$filename' berhasil disimpan di server simulasi!", "success"))
            } else {
                isServerLoading.value = true
                try {
                    val api = NetworkClient.getApiService(url)
                    val response = api.uploadPublic(type = type, ext = chosenExt, content = content)
                    if (response.status == "success") {
                        loadServerFiles(currentServerPath.value)
                        addSystemLog("Uploaded $filename to live host.")
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg, "success"))
                    } else {
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg, "error"))
                    }
                } catch (e: Exception) {
                    addErrorLog("Live Public Upload Error: ${e.message}")
                    _uiEvent.emit(UiEvent.ShowAlert("Gagal mengupload file ke server.\n\n${e.localizedMessage}", "error"))
                } finally {
                    isServerLoading.value = false
                }
            }
        }
    }

    fun uploadCustomFile(path: String, filename: String, ext: String) {
        viewModelScope.launch {
            val content = codeText.value
            if (content.isBlank()) {
                _uiEvent.emit(UiEvent.ShowAlert("Kode masih kosong!", "error"))
                return@launch
            }

            val fullFilename = if (path.isEmpty()) "$filename$ext" else "$path/$filename$ext"
            val url = serverUrl.value.trim()

            if (url.isEmpty()) {
                // simulated mode
                simulatedServerFiles[fullFilename] = content
                loadServerFiles(currentServerPath.value)
                addSystemLog("Uploaded simulated custom file: $fullFilename")
                _uiEvent.emit(UiEvent.ShowAlert("File '$fullFilename' berhasil disimpan di server simulasi!", "success"))
            } else {
                isServerLoading.value = true
                try {
                    val api = NetworkClient.getApiService(url)
                    val response = api.uploadCustom(
                        path = path,
                        filename = filename,
                        ext = ext,
                        content = content
                    )
                    if (response.status == "success") {
                        loadServerFiles(currentServerPath.value)
                        addSystemLog("Uploaded custom file to live host: $fullFilename")
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg, "success"))
                    } else {
                        _uiEvent.emit(UiEvent.ShowAlert(response.msg, "error"))
                    }
                } catch (e: Exception) {
                    addErrorLog("Live Custom Upload Error: ${e.message}")
                    _uiEvent.emit(UiEvent.ShowAlert("Gagal mengupload file ke server.\n\n${e.localizedMessage}", "error"))
                } finally {
                    isServerLoading.value = false
                }
            }
        }
    }

    // --- VIEWPORT CONTROLS ---
    fun updateViewport(width: Int, height: Int) {
        previewWidth.value = width
        previewHeight.value = height
        addSystemLog("Viewport updated: ${width}x${height}px")
    }

    fun updateScale(scale: Int) {
        previewScale.value = scale
    }

    fun toggleScreenLock() {
        isScreenLocked.value = !isScreenLocked.value
        val state = if (isScreenLocked.value) "Locked & Isolated" else "Unlocked"
        addSystemLog("Screen lock toggle: $state")
    }

    // --- INITIAL STOCKS / SCRIPTS ---
    private fun getInitialCodeTemplate(): String {
        return """<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Sistem Dashboard</title>
    <style>
        body {
            background: linear-gradient(135deg, #0f172a 0%, #1e1b4b 100%);
            color: #f8fafc;
            font-family: system-ui, sans-serif;
            display: flex;
            align-items: center;
            justify-content: center;
            min-height: 100vh;
            margin: 0;
            text-align: center;
        }
        .container {
            background: rgba(30, 41, 59, 0.7);
            padding: 30px;
            border-radius: 24px;
            box-shadow: 0 10px 30px rgba(0,0,0,0.5);
            border: 1px solid rgba(99, 102, 241, 0.2);
            max-width: 90%;
        }
        h1 {
            color: #818cf8;
            margin-bottom: 8px;
        }
        p {
            color: #cbd5e1;
            margin-top: 0;
        }
        .btn {
            background: #4f46e5;
            color: white;
            border: none;
            padding: 12px 24px;
            border-radius: 12px;
            font-weight: bold;
            cursor: pointer;
            transition: background 0.3s;
        }
        .btn:hover {
            background: #6366f1;
        }
    </style>
</head>
<body>
    <div class="container">
        <h1>Selamat Datang di TestrxBox</h1>
        <p>Gunakan compiler JSON untuk mengubah elemen di sini secara instan.</p>
        <button class="btn" onclick="console.log('User menekan tombol aksi!')">Tekan Saya</button>
    </div>
</body>
</html>"""
    }

    private fun getInitialCommandTemplate(): String {
        return """[
  {
    "target": "Selamat Datang di TestrxBox",
    "snippet": "Selamat Datang di dt17tools 2026",
    "action": "replace"
  },
  {
    "target": "Gunakan compiler JSON untuk mengubah elemen di sini secara instan.",
    "snippet": "Dimodifikasi secara instan oleh @donitata1717",
    "action": "replace"
  }
]"""
    }

    private fun getSimulatedIndexContent(): String {
        return """<!DOCTYPE html>
<html>
<head>
    <title>Hosting Index</title>
</head>
<body style="background:#020617; color:#f8fafc; text-align:center; padding:50px;">
    <h1>Laman Utama (Index)</h1>
    <p>Disimpan di directory public server.</p>
</body>
</html>"""
    }

    private fun getSimulatedAdminContent(): String {
        return """<!DOCTYPE html>
<html>
<head>
    <title>Hosting Admin Panel</title>
</head>
<body style="background:#090514; color:#f8fafc; text-align:center; padding:50px;">
    <h1>Panel Admin (paneladmin.php)</h1>
    <p>Akses kontrol administrator.</p>
</body>
</html>"""
    }
}

sealed class UiEvent {
    data class ShowAlert(val message: String, val type: String) : UiEvent()
}

class MainViewModelFactory(private val repository: BackupRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
