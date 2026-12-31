package com.korg.setreader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PREFS_NAME = "korg_set_reader_prefs"
private const val KEY_RECENT_URIS = "recent_set_uris"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val korgDarkScheme = darkColorScheme(
                primary = Color(0xFF00E5FF),
                onPrimary = Color(0xFF07141A),
                primaryContainer = Color(0x3300E5FF),
                onPrimaryContainer = Color(0xFFE0F7FA),
                surface = Color(0xAA0B0F19),
                onSurface = Color(0xFFF0F4F8),
                surfaceContainerHigh = Color(0x22131929),
                outlineVariant = Color(0x33FFFFFF)
            )
            MaterialTheme(colorScheme = korgDarkScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0A0D14)) {
                    KorgSetReaderApp()
                }
            }
        }
    }
}

private fun KorgCategory.icon(): ImageVector = when (this) {
    KorgCategory.STYLE -> Icons.Outlined.LibraryMusic
    KorgCategory.SOUND -> Icons.Outlined.GraphicEq
    KorgCategory.PERFORM -> Icons.Outlined.MusicNote
    KorgCategory.PAD -> Icons.Outlined.TouchApp
    KorgCategory.GLOBAL -> Icons.Outlined.Settings
}

private fun KorgCategory.color(): Color = when (this) {
    KorgCategory.STYLE -> Color(0xFF00E5FF)
    KorgCategory.SOUND -> Color(0xFFFF9F43)
    KorgCategory.PERFORM -> Color(0xFF9D4EDD)
    KorgCategory.PAD -> Color(0xFF10B981)
    KorgCategory.GLOBAL -> Color(0xFF3B82F6)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Disalin ke clipboard", Toast.LENGTH_SHORT).show()
}

private fun saveRecentUri(context: Context, uriString: String) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val current = prefs.getString(KEY_RECENT_URIS, "")
        .orEmpty()
        .split("|")
        .filter { it.isNotBlank() && it != uriString }
    val updated = (listOf(uriString) + current).take(5)
    prefs.edit().putString(KEY_RECENT_URIS, updated.joinToString("|")).apply()
}

private fun loadRecentUris(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getString(KEY_RECENT_URIS, "")
        .orEmpty()
        .split("|")
        .filter { it.isNotBlank() }
}

private fun buildSetReport(
    folderName: String,
    content: Map<KorgCategory, List<KorgBankItem>>
): String = buildString {
    appendLine("KORG SET READER REPORT")
    appendLine("Folder: $folderName")
    val totalBanks = content.values.sumOf { it.size }
    appendLine("Total Bank: $totalBanks")
    appendLine("========================================")
    KorgCategory.entries.forEach { category ->
        val banks = content[category].orEmpty()
        appendLine()
        appendLine("[${category.label.uppercase()} (${banks.size})]")
        banks.forEach { bank ->
            appendLine("- ${bank.bankName} (${bank.fileName},${bank.sizeBytes / 1024} KB)")
            if (bank.tracks.isNotEmpty()) {
                val trackSummary = bank.tracks.joinToString(", ") {
                    "${it.trackLabel}:${it.soundName ?: "-"} [${it.pcCode}]"
                }
                appendLine("  Tracks: $trackSummary")
            } else if (bank.programSlots.isNotEmpty()) {
                val slotSummary = bank.programSlots.joinToString(", ") {
                    "${it.name ?: "- - -"} [${it.pcCode}]"
                }
                appendLine("  Slots: $slotSummary")
            } else if (bank.detectedNames.isNotEmpty()) {
                appendLine("  Items: ${bank.detectedNames.joinToString(", ")}")
            }
        }
    }
}

private fun exportReportToDownloads(
    context: Context,
    folderName: String,
    reportText: String
): String? {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val safeFolder = folderName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val fileName = "KorgSET_${safeFolder}_$stamp.txt"

    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                out.write(reportText.toByteArray(Charsets.UTF_8))
            }
            "Downloads/$fileName"
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                out.write(reportText.toByteArray(Charsets.UTF_8))
            }
            outFile.absolutePath
        }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KorgSetReaderApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFolderName: String by remember { mutableStateOf("Belum ada .SET dipilih") }
    var isLoading: Boolean by remember { mutableStateOf(false) }
    var setContent: Map<KorgCategory, List<KorgBankItem>> by remember { mutableStateOf(emptyMap()) }
    var selectedTab: Int by remember { mutableIntStateOf(0) }
    var expandedBankKey: String? by remember { mutableStateOf(null) }
    var searchQuery: String by remember { mutableStateOf("") }
    var onlyEmptyNames: Boolean by remember { mutableStateOf(false) }
    var recentUris: List<String> by remember { mutableStateOf(emptyList()) }

    val categories = KorgCategory.entries

    fun scanUri(uri: Uri) {
        val label = uri.lastPathSegment?.substringAfterLast("/") ?: "Folder .SET"
        selectedFolderName = label
        isLoading = true
        
