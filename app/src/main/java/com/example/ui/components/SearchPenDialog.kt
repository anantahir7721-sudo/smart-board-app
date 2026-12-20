package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TextbookDiagram
import com.example.data.TextbookDiagramCatalog
import com.example.network.SearchImageResult
import com.example.network.SearchPenService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SearchPenDialog(
    initialQuery: String = "",
    initialTab: Int = 0, // 0 = Offline Textbook Diagrams, 1 = Online Search
    onSelectDiagram: (TextbookDiagram) -> Unit = {},
    onSelectImage: (SearchImageResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var tabIndex by remember { mutableIntStateOf(initialTab) }
    var query by remember { mutableStateOf(initialQuery) }
    var selectedChapter by remember { mutableStateOf<Int?>(null) }

    // Offline results react instantly on every keystroke (Gujarati, English, transliteration, fuzzy)
    val offlineResults = remember(query, selectedChapter) {
        TextbookDiagramCatalog.search(query, selectedChapter)
    }

    // Online Wikimedia search state
    var results by remember { mutableStateOf<List<SearchImageResult>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var hasSearched by remember { mutableStateOf(false) }

    val quickTopics = listOf("Solar system", "Human heart", "Volcano", "Plant cell", "Atom", "Microscope")

    fun runOnlineSearch(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        query = clean
        isLoading = true
        errorMsg = null
        hasSearched = true
        scope.launch {
            SearchPenService.searchImages(clean)
                .onSuccess { list ->
                    results = list
                    if (list.isEmpty()) errorMsg = "No images found for \"$clean\". Try another word."
                }
                .onFailure { err ->
                    results = emptyList()
                    errorMsg = "Could not search internet: ${err.message ?: "Check Wi-Fi connection"}"
                }
            isLoading = false
        }
    }

    LaunchedEffect(initialQuery, initialTab) {
        if (initialTab == 1 && initialQuery.isNotBlank()) runOnlineSearch(initialQuery)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(640.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (tabIndex == 0) Icons.Rounded.MenuBook else Icons.Rounded.ImageSearch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Diagrams & Search", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (tabIndex == 0) "Offline Std 10 Science book • English & ગુજરાતી"
                            else "Search pictures online & tap to place on board",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close diagram search")
                    }
                }

                PrimaryTabRow(selectedTabIndex = tabIndex) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("Textbook (Offline)") },
                        modifier = Modifier.testTag("tab_textbook_offline"),
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("Web Search") },
                        modifier = Modifier.testTag("tab_web_search"),
                    )
                }

                // Shared search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                if (tabIndex == 0) "Search Foodweb, આહારજાળ, heart, eye..."
                                else "e.g. solar system, volcano, cell...",
                                maxLines = 1,
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { if (tabIndex == 1) runOnlineSearch(query) },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diagram_search_input"),
                    )
                    if (tabIndex == 1) {
                        Button(
                            onClick = { runOnlineSearch(query) },
                            enabled = !isLoading && query.isNotBlank(),
                            modifier = Modifier.height(52.dp),
                        ) { Text("Go") }
                    }
                }

                if (tabIndex == 0) {
                    // Chapter filter strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedChapter == null,
                            onClick = { selectedChapter = null },
                            label = { Text("All (${TextbookDiagramCatalog.allDiagrams.size})") },
                        )
                        TextbookDiagramCatalog.chapters.forEach { ch ->
                            FilterChip(
                                selected = selectedChapter == ch,
                                onClick = { selectedChapter = if (selectedChapter == ch) null else ch },
                                label = { Text("Ch $ch") },
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (offlineResults.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    "No textbook diagram matched \"$query\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Try \"Foodweb\", \"આહારજાળ\", \"Male reproductive\", \"Heart\", or \"Ohm\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 140.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(offlineResults, key = { it.id }) { diagram ->
                                    TextbookDiagramTile(
                                        diagram = diagram,
                                        onClick = {
                                            onSelectDiagram(diagram)
                                            onDismiss()
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Online Search quick topics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickTopics.forEach { topic ->
                            FilterChip(
                                selected = query.equals(topic, ignoreCase = true),
                                onClick = { runOnlineSearch(topic) },
                                label = { Text(topic) },
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isLoading -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator()
                                    Text("Searching web images...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            errorMsg != null -> {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            !hasSearched -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        Icons.Rounded.ImageSearch,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        "Type a word or pick a quick topic above to insert educational photos onto your board.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 136.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 12.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(results, key = { it.id }) { item ->
                                        SearchImageTile(
                                            item = item,
                                            onClick = {
                                                onSelectImage(item)
                                                onDismiss()
                                            },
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

@Composable
private fun TextbookDiagramTile(
    diagram: TextbookDiagram,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var bmp by remember(diagram.assetPath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(diagram.assetPath) {
        bmp = withContext(Dispatchers.IO) {
            TextbookDiagramCatalog.loadAssetBitmap(context, diagram.assetPath, maxSize = 280)
        }
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("diagram_tile_${diagram.id}"),
    ) {
        Column {
            // Soft clean light backing so black textbook labels are always sharp in both Light & Dark themes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(Color(0xFFF8FAFC))
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val loaded = bmp
                if (loaded != null) {
                    Image(
                        bitmap = loaded.asImageBitmap(),
                        contentDescription = diagram.titleEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Text(
                        text = "${diagram.displayChapter} • ${diagram.figureLabel}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(
                    text = diagram.titleEn,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = diagram.titleGu,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchImageTile(
    item: SearchImageResult,
    onClick: () -> Unit,
) {
    var bmp by remember(item.thumbUrl) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(item.thumbUrl) { mutableStateOf(false) }

    LaunchedEffect(item.thumbUrl) {
        val loaded = SearchPenService.loadThumbnailBitmap(item.thumbUrl)
        if (loaded != null) bmp = loaded else failed = true
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val loadedBmp = bmp
                when {
                    loadedBmp != null -> Image(
                        bitmap = loadedBmp.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    failed -> Text("Preview N/A", style = MaterialTheme.typography.labelSmall)
                    else -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
