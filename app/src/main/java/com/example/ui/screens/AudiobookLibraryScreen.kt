package com.example.ui.screens

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.audio.AudioTrack
import com.example.data.audio.AudiobookItem
import com.example.data.audio.LibriVoxRepository
import com.example.data.extras.LearnerExtrasStore
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AudiobookLibraryScreen(
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extrasPrefs = remember(context) { LearnerExtrasStore.prefs(context) }

    var query by remember { mutableStateOf("") }
    var books by remember { mutableStateOf<List<AudiobookItem>>(emptyList()) }
    var bookmarks by remember { mutableStateOf(LearnerExtrasStore.loadAudiobookBookmarks(extrasPrefs)) }
    var showBookmarksOnly by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var selectedBook by remember { mutableStateOf<AudiobookItem?>(null) }
    var tracks by remember { mutableStateOf<List<AudioTrack>>(emptyList()) }
    var tracksLoading by remember { mutableStateOf(false) }

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var sleepMinutes by remember { mutableIntStateOf(0) }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        isPlaying = false
        activeTrack = null
    }

    fun playTrack(track: AudioTrack) {
        stopPlayback()
        activeTrack = track
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(track.mp3Url)
                setOnPreparedListener { ready ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        runCatching { ready.playbackParams = PlaybackParams().setSpeed(speed) }
                    }
                    ready.start()
                    isPlaying = true
                }
                setOnCompletionListener { isPlaying = false }
                prepareAsync()
            }
            player = mp
        }.onFailure {
            errorMsg = "Could not stream track: ${it.localizedMessage}"
        }
    }

    DisposableEffect(Unit) { onDispose { stopPlayback() } }

    LaunchedEffect(speed, isPlaying) {
        val mp = player ?: return@LaunchedEffect
        if (isPlaying && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed) }
        }
    }

    LaunchedEffect(sleepMinutes, isPlaying) {
        if (sleepMinutes > 0 && isPlaying) {
            delay(sleepMinutes * 60_000L)
            stopPlayback()
            sleepMinutes = 0
        }
    }

    fun doSearch(q: String) {
        busy = true
        errorMsg = null
        scope.launch {
            LibriVoxRepository.searchGermanAudiobooks(q)
                .onSuccess { books = it }
                .onFailure { errorMsg = it.localizedMessage ?: "Failed to load audiobooks." }
            busy = false
        }
    }

    LaunchedEffect(Unit) { doSearch("") }

    val displayBooks = remember(books, showBookmarksOnly, bookmarks) {
        if (showBookmarksOnly) books.filter { it.id in bookmarks } else books
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenHeader(
            title = selectedBook?.title ?: "German Audiobooks",
            subtitle = selectedBook?.author ?: "Free public-domain LibriVox audio & speed player",
            onBack = {
                if (selectedBook != null) { selectedBook = null; tracks = emptyList() }
                else onBack()
            },
        )

        if (activeTrack != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(activeTrack!!.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val mp = player ?: return@IconButton
                            if (mp.isPlaying) { mp.pause(); isPlaying = false } else { mp.start(); isPlaying = true }
                        }) {
                            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play/Pause")
                        }
                        IconButton(onClick = { stopPlayback() }) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop")
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                            FilterChip(selected = speed == spd, onClick = { speed = spd }, label = { Text("${spd}x") })
                        }
                        listOf(0, 10, 20, 30).forEach { min ->
                            FilterChip(selected = sleepMinutes == min, onClick = { sleepMinutes = min }, label = { Text(com.example.core.tr(if (min == 0) "No timer" else "${min}m")) })
                        }
                    }
                }
            }
        }

        if (selectedBook != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tracksLoading) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(com.example.core.tr("Loading chapters…"))
                        }
                    }
                } else if (tracks.isEmpty()) {
                    item { Text(com.example.core.tr("No MP3 tracks found for this audiobook."), style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(tracks, key = { it.mp3Url }) { tr ->
                        EditorialCard(modifier = Modifier.fillMaxWidth(), onClick = { playTrack(tr) }) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(com.example.core.tr(tr.title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 2)
                            }
                        }
                    }
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(com.example.core.tr("Search German audiobooks (Grimm, Kafka…)")) },
                        modifier = Modifier.weight(1f).testTag("audiobook_search_input"),
                    )
                    Button(onClick = { doSearch(query) }, modifier = Modifier.height(54.dp)) {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    }
                }
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !showBookmarksOnly, onClick = { showBookmarksOnly = false }, label = { Text(com.example.core.trf("All ({1})", books.size)) })
                    FilterChip(selected = showBookmarksOnly, onClick = { showBookmarksOnly = true }, label = { Text(com.example.core.trf("Saved ({1})", bookmarks.size)) })
                    listOf("Märchen", "Kafka", "Goethe", "Storm", "Heine").forEach { tag ->
                        FilterChip(selected = query == tag, onClick = { query = tag; showBookmarksOnly = false; doSearch(tag) }, label = { Text(tag) })
                    }
                }
            }
            if (busy) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(com.example.core.tr("Searching LibriVox German…"))
                    }
                }
            } else if (errorMsg != null) {
                item {
                    Column {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { doSearch(query) }) { Text(com.example.core.tr("Retry")) }
                    }
                }
            } else {
                items(displayBooks, key = { it.id }) { book ->
                    val saved = book.id in bookmarks
                    EditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            selectedBook = book
                            tracksLoading = true
                            scope.launch {
                                LibriVoxRepository.fetchTracks(book.id)
                                    .onSuccess { tracks = it }
                                    .onFailure { errorMsg = it.localizedMessage }
                                tracksLoading = false
                            }
                        },
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = book.coverUrl,
                                contentDescription = book.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(com.example.core.tr(book.title), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            IconButton(onClick = {
                                val next = if (saved) bookmarks - book.id else bookmarks + book.id
                                bookmarks = next
                                LearnerExtrasStore.saveAudiobookBookmarks(extrasPrefs, next)
                            }) {
                                Icon(if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = "Bookmark")
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
