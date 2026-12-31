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

private fun folderLabelFromUri(uri: Uri): String =
    uri.lastPathSegment?.substringAfterLast("/") ?: "Folder .SET"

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
            appendLine("- ${bank.bankName} (${bank.fileName}, ${bank.sizeBytes / 1024} KB)")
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

    LaunchedEffect(Unit) {
        recentUris = loadRecentUris(context)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            saveRecentUri(context, uri.toString())
            recentUris = loadRecentUris(context)

            selectedFolderName = folderLabelFromUri(uri)
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    KorgSetEngine.scanSetFolder(context, uri)
                }
                setContent = scanned
                expandedBankKey = null
                searchQuery = ""
                onlyEmptyNames = false
                isLoading = false
            }
        }
    }

    val totalBanks = setContent.values.sumOf { it.size }
    val emptyNameBanks = setContent.values.flatten().count { it.detectedNames.isEmpty() }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.background_yantokey),
            contentDescription = "Background Y4nto Key",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xDF090D16),
                            Color(0xDD0D121E),
                            Color(0xE5060A11)
                        )
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0x33080C14),
                        titleContentColor = Color.White
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Korg SET Reader",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = if (totalBanks > 0) "$selectedFolderName • $totalBanks bank" else selectedFolderName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB0BEC5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (totalBanks > 0) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val report = buildSetReport(selectedFolderName, setContent)
                                        val saved = withContext(Dispatchers.IO) {
                                            exportReportToDownloads(context, selectedFolderName, report)
                                        }
                                        val msg = if (saved != null) {
                                            "Tersimpan di $saved"
                                        } else {
                                            "Gagal mengekspor laporan"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Ekspor TXT",
                                    tint = Color(0xFF00E5FF)
                                )
                            }
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4F46E5)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.padding(end = 8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buka .SET", fontSize = 13.sp, color = Color.White)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                CategoryBoxGrid(
                    categories = categories,
                    selectedTab = selectedTab,
                    counts = { category -> setContent[category]?.size ?: 0 },
                    onSelect = { index ->
                        selectedTab = index
                        expandedBankKey = null
                    }
                )

                if (recentUris.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = Color(0xFFB0BEC5),
                            modifier = Modifier.size(16.dp)
                        )
                        recentUris.forEach { rawUri ->
                            val parsed = Uri.parse(rawUri)
                            val shortLabel = folderLabelFromUri(parsed)
                            OutlinedButton(
                                onClick = {
                                    selectedFolderName = shortLabel
                                    isLoading = true
                                    scope.launch {
                                        val scanned = withContext(Dispatchers.IO) {
                                            KorgSetEngine.scanSetFolder(context, parsed)
                                        }
                                        setContent = scanned
                                        expandedBankKey = null
                                        searchQuery = ""
                                        onlyEmptyNames = false
                                        isLoading = false
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                border = BorderStroke(1.dp, Color(0x3300E5FF)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = shortLabel,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE0F7FA),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x22131929),
                        unfocusedContainerColor = Color(0x180D1322),
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color(0x22FFFFFF),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedPlaceholderColor = Color(0x88FFFFFF),
                        unfocusedPlaceholderColor = Color(0x66FFFFFF)
                    ),
                    placeholder = { Text("Cari bank, style, atau sound...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Hapus",
                                    tint = Color.LightGray
                                )
                            }
                        }
                    }
                )

                if (totalBanks > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = onlyEmptyNames,
                            onClick = { onlyEmptyNames = !onlyEmptyNames },
                            label = {
                                Text(
                                    text = "Tanpa nama ($emptyNameBanks)",
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0x33FF9F43),
                                selectedLabelColor = Color.White
                            )
                        )
                        OutlinedButton(
                            onClick = {
                                val currentCat = categories[selectedTab]
                                val text = buildSetReport(
                                    "$selectedFolderName - ${currentCat.label}",
                                    mapOf(currentCat to setContent[currentCat].orEmpty())
                                )
                                copyToClipboard(context, "Korg SET Category", text)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, Color(0x33FFFFFF))
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Color(0xFF00E5FF)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Salin Tab", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color(0xFF00E5FF))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Memindai isi folder .SET...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    val currentCategory = categories[selectedTab]
                    val rawItems = setContent[currentCategory].orEmpty()
                    val query = searchQuery.trim().lowercase()
                    val itemsList = rawItems.filter { item ->
                        val matchesQuery = query.isEmpty() ||
                            item.bankName.lowercase().contains(query) ||
                            item.fileName.lowercase().contains(query) ||
                            item.detectedNames.any { it.lowercase().contains(query) }
                        val matchesEmpty = !onlyEmptyNames || item.detectedNames.isEmpty()
                        matchesQuery && matchesEmpty
                    }

                    if (itemsList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = currentCategory.icon(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .alpha(0.5f),
                                    tint = currentCategory.color()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (query.isNotEmpty()) {
                                        "Tidak cocok dengan \"$searchQuery\""
                                    } else {
                                        "Tidak ada file ${currentCategory.ext} ditemukan."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xB3FFFFFF),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = itemsList,
                                key = { item: KorgBankItem -> "${item.category.name}_${item.fileName}" }
                            ) { item: KorgBankItem ->
                                val itemKey = "${item.category.name}_${item.fileName}"
                                val isExpanded = expandedBankKey == itemKey

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedBankKey = if (isExpanded) null else itemKey
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isExpanded) 1.5.dp else 1.dp,
                                        color = if (isExpanded) currentCategory.color().copy(alpha = 0.8f) else Color(0x1AFFFFFF)
                                    ),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0x3D111726)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = item.category.icon(),
                                                    contentDescription = null,
                                                    tint = currentCategory.color(),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        text = item.bankName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${item.fileName} • ${item.sizeBytes / 1024} KB • ${item.detectedNames.size} data",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0xB3FFFFFF),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    val bankText = buildString {
                                                        appendLine("${item.bankName} (${item.fileName})")
                                                        if (item.tracks.isNotEmpty()) {
                                                            appendLine(
                                                                item.tracks.joinToString("\n") {
                                                                    "${it.trackLabel}: ${it.soundName ?: "-"} [${it.pcCode}]"
                                                                }
                                                            )
                                                        } else if (item.programSlots.isNotEmpty()) {
                                                            appendLine(
                                                                item.programSlots.joinToString("\n") {
                                                                    "${it.name ?: "- - -"} [${it.pcCode}]"
                                                                }
                                                            )
                                                        } else if (item.detectedNames.isNotEmpty()) {
                                                            appendLine(item.detectedNames.joinToString("\n"))
                                                        }
                                                    }
                                                    copyToClipboard(context, item.bankName, bankText)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ContentCopy,
                                                    contentDescription = "Salin bank",
                                                    tint = Color(0xFFB0BEC5),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) {
                                                    Icons.Rounded.ExpandLess
                                                } else {
                                                    Icons.Rounded.ExpandMore
                                                },
                                                tint = Color.White,
                                                contentDescription = if (isExpanded) "Tutup" else "Buka"
                                            )
                                        }

                                        AnimatedVisibility(visible = isExpanded) {
                                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                                HorizontalDivider(color = Color(0x1AFFFFFF))
                                                Spacer(modifier = Modifier.height(8.dp))
                                                if (item.category == KorgCategory.STYLE && item.tracks.isNotEmpty()) {
                                                    StyleTracksInspector(
                                                        item = item,
                                                        accentColor = currentCategory.color(),
                                                        onCopy = { label, text ->
                                                            copyToClipboard(context, label, text)
                                                        }
                                                    )
                                                } else if (item.programSlots.isNotEmpty()) {
                                                    var showPcGrid by remember(itemKey) { mutableStateOf(true) }

                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(bottom = 8.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        FilterChip(
                                                            selected = showPcGrid,
                                                            onClick = { showPcGrid = true },
                                                            label = { Text("Grid PC", fontSize = 11.sp) }
                                                        )
                                                        FilterChip(
                                                            selected = !showPcGrid,
                                                            onClick = { showPcGrid = false },
                                                            label = { Text("Daftar Nama", fontSize = 11.sp) }
                                                        )
                                                    }

                                                    if (showPcGrid) {
                                                        ProgramChangeGrid(
                                                            slots = item.programSlots,
                                                            accentColor = currentCategory.color(),
                                                            onSlotClick = { slot ->
                                                                val label = slot.name ?: "- - -"
                                                                copyToClipboard(context, "PC", "$label (${slot.pcCode})")
                                                            }
                                                        )
                                                    } else {
                                                        DetectedNamesList(
                                                            names = item.detectedNames,
                                                            accentColor = currentCategory.color(),
                                                            onNameClick = { name ->
                                                                copyToClipboard(context, "Item", name)
                                                            }
                                                        )
                                                    }
                                                } else if (item.detectedNames.isEmpty()) {
                                                    Text(
                                                        text = "Belum ada nama internal terbaca.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color(0x88FFFFFF)
                                                    )
                                                } else {
                                                    DetectedNamesList(
                                                        names = item.detectedNames,
                                                        accentColor = currentCategory.color(),
                                                        onNameClick = { name ->
                                                            copyToClipboard(context, "Item", name)
                                                        }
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
            }
        }
    }
}

@Composable
private fun StyleTracksInspector(
    item: KorgBankItem,
    accentColor: Color,
    onCopy: (String, String) -> Unit
) {
    var selectedTrackIndex by remember(item.fileName) { mutableIntStateOf(0) }
    val tracks = item.tracks
    val activeTrack = tracks.getOrElse(selectedTrackIndex) { tracks.first() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0x330D1B2A),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trk: ${activeTrack.trackLabel}",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = activeTrack.pcCode,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = activeTrack.soundName?.uppercase() ?: "Belum terbaca dari .STY",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeTrack.bankSource ?: "Bank/Source: -",
                        color = Color(0xB3FFFFFF),
                        fontSize = 11.sp
                    )
                    Text(
                        text = activeTrack.volume?.let { "Vol: $it" } ?: "Vol: -",
                        color = Color(0xB3FFFFFF),
                        fontSize = 11.sp
                    )
                }
            }
        }

        tracks.chunked(4).forEach { rowTracks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowTracks.forEach { track ->
                    val idx = tracks.indexOf(track)
                    val isSelected = idx == selectedTrackIndex
                    Surface(
                        onClick = {
                            selectedTrackIndex = idx
                            onCopy(
                                "${item.bankName} ${track.trackLabel}",
                                "${track.trackLabel}: ${track.soundName ?: "-"} [${track.pcCode}]"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) accentColor.copy(alpha = 0.25f) else Color(0x26111726),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else Color(0x29FFFFFF)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = track.trackLabel,
                                color = if (isSelected) accentColor else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.pcCode,
                                color = Color(0xFFE0F7FA),
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.soundName ?: "---",
                                color = Color(0xB3FFFFFF),
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectedNamesList(
    names: List<String>,
    accentColor: Color,
    onNameClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        names.forEach { name: String ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNameClick(name) }
                    .border(
                        BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                        RoundedCornerShape(6.dp)
                    )
                    .background(
                        accentColor.copy(alpha = 0.1f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = accentColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = name,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgramChangeGrid(
    slots: List<KorgProgramSlot>,
    accentColor: Color,
    onSlotClick: (KorgProgramSlot) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        slots.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { slot ->
                    val isEmpty = slot.name.isNullOrBlank()
                    Surface(
                        onClick = { onSlotClick(slot) },
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isEmpty) Color(0x445A1818) else Color(0xAA8E1B1B),
                        border = BorderStroke(
                            1.dp,
                            if (isEmpty) Color(0x33FF8A80) else accentColor.copy(alpha = 0.65f)
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isEmpty) "- - -" else slot.name.uppercase(),
                                color = if (isEmpty) Color(0xB3FFFFFF) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = slot.pcCode,
                                color = Color(0xFFFFEBEE),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryBoxGrid(
    categories: List<KorgCategory>,
    selectedTab: Int,
    counts: (KorgCategory) -> Int,
    onSelect: (Int) -> Unit
) {
    val firstRow = categories.take(3)
    val secondRow = categories.drop(3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            firstRow.forEach { category ->
                val index = categories.indexOf(category)
                CategoryBoxTile(
                    category = category,
                    count = counts(category),
                    selected = selectedTab == index,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (secondRow.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                secondRow.forEach { category ->
                    val index = categories.indexOf(category)
                    CategoryBoxTile(
                        category = category,
                        count = counts(category),
                        selected = selectedTab == index,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBoxTile(
    category: KorgCategory,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = category.color()
    val borderColor = if (selected) accentColor else Color(0x33FFFFFF)
    val containerColor = if (selected) accentColor.copy(alpha = 0.22f) else Color(0x220D1324)

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = category.icon(),
                contentDescription = category.label,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = category.label.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "($count)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
