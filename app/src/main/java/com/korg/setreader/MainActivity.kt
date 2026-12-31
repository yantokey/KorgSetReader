package com.korg.setreader

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    KorgSetReaderApp()
                }
            }
        }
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

    val categories = KorgCategory.entries

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFolderName = uri.lastPathSegment?.substringAfterLast("/") ?: "Folder .SET"
            isLoading = true
            scope.launch {
                val scanned = withContext(Dispatchers.IO) {
                    KorgSetEngine.scanSetFolder(context, uri)
                }
                setContent = scanned
                expandedBankKey = null
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Korg SET Reader", fontWeight = FontWeight.Bold)
                        Text(selectedFolderName, style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = {
                    Button(
                        onClick = { folderPicker.launch(null) },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("Buka .SET")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = selectedTab) {
                categories.forEachIndexed { index, category ->
                    val count = setContent[category]?.size ?: 0
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text("${category.label} ($count)") }
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val currentCategory = categories[selectedTab]
                val itemsList = setContent[currentCategory].orEmpty()

                if (itemsList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Tidak ada file ${currentCategory.ext} ditemukan.")
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        items(
                            items = itemsList,
                            key = { item: KorgBankItem -> "${item.category.name}_${item.fileName}" }
                        ) { item: KorgBankItem ->
                            val itemKey = "${item.category.name}_${item.fileName}"
                            val isExpanded = expandedBankKey == itemKey

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        expandedBankKey = if (isExpanded) null else itemKey
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.bankName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${item.sizeBytes / 1024} KB",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = "${item.fileName} • ${item.detectedNames.size} data terbaca",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    if (isExpanded) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        HorizontalDivider()
                                        Spacer(modifier = Modifier.height(4.dp))
                                        item.detectedNames.forEach { name: String ->
                                            Text("• $name", style = MaterialTheme.typography.bodyMedium)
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
