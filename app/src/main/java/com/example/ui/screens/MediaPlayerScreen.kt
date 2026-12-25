package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.provider.OpenableColumns
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.SupportLanguage
import com.example.core.pickLocalized
import com.example.data.downloads.SubtitleFormatHelper
import com.example.ui.components.EditorialCard
import com.example.ui.components.SubScreenHeader
import java.io.File

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun queryDocName(context: Context, uri: Uri, fallback: String): String {
    var name = fallback
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(idx) ?: fallback
            }
        }
    }
    return name
}

private fun resolveMediaUri(raw: String): Uri? {
    if (raw.isBlank()) return null
    return when {
        raw.startsWith("http://") || raw.startsWith("https://") ||
            raw.startsWith("content://") || raw.startsWith("file://") -> Uri.parse(raw)
        raw.startsWith("/") -> Uri.fromFile(File(raw))
        else -> Uri.parse(raw)
    }
}

@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerScreen(
    itemId: String = "",
    initialTitle: String,
    initialMediaUrl: String,
    initialSubtitle: String,
    initialLicenseNote: String,
    initialSubtitlePath: String = "",
    startFullscreen: Boolean = false,
    supportLanguage: SupportLanguage,
    onAttachSubtitle: (itemId: String, uri: Uri, displayName: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val originalOrientation = remember(activity) {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    var currentItemId by remember(itemId) { mutableStateOf(itemId) }
    var currentTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var currentUrl by remember(initialMediaUrl) { mutableStateOf(initialMediaUrl) }
    var currentSubtitle by remember(initialSubtitle) { mutableStateOf(initialSubtitle) }
    var currentLicense by remember(initialLicenseNote) { mutableStateOf(initialLicenseNote) }
    var currentSubtitleRef by remember(initialSubtitlePath) { mutableStateOf(initialSubtitlePath) }
    var currentSubtitleLabel by remember(initialSubtitlePath) {
        mutableStateOf(
            if (initialSubtitlePath.isBlank()) ""
            else File(initialSubtitlePath.substringBefore('?')).name.ifBlank { "Bundled subtitle" }
        )
    }
    var captionsEnabled by remember(initialSubtitlePath) { mutableStateOf(initialSubtitlePath.isNotBlank()) }
    var isFullscreen by remember(startFullscreen) { mutableStateOf(startFullscreen) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isBuffering by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Exit fullscreen first on Back press; restore portrait/default when leaving screen.
    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Manage system bars & orientation for immersive fullscreen.
    DisposableEffect(isFullscreen, activity, view) {
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = originalOrientation
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { }
    }

    DisposableEffect(activity, view) {
        onDispose {
            val window = activity?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = originalOrientation
        }
    }

    val isAudioOnly = remember(currentUrl, currentTitle) {
        val lower = "$currentUrl $currentTitle".lowercase()
        lower.endsWith(".mp3") || lower.endsWith(".ogg") || lower.endsWith(".m4a") ||
            lower.endsWith(".wav") || lower.contains(".mp3 ") || lower.contains(".ogg ") ||
            (lower.contains("audio") && !lower.contains("video") && !lower.contains(".mp4") && !lower.contains(".webm"))
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    errorMessage = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = error.localizedMessage
                    ?: pickLocalized(
                        supportLanguage,
                        "Could not play this media. Check your connection or pick a local file.",
                        "Bu media oxudulmadı. Bağlantını yoxla və ya lokal fayl seç.",
                        "Bu medya oynatılamadı. Bağlantınızı kontrol edin veya yerel dosya seçin.",
                    )
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun applyCaptionToggle(enabled: Boolean) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .build()
    }

    fun loadSource(
        rawMedia: String,
        rawSubRef: String,
        seekToMs: Long = 0L,
        autoPlay: Boolean = true,
    ) {
        val mediaUri = resolveMediaUri(rawMedia)
        errorMessage = null
        if (mediaUri == null) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            return
        }
        val builder = MediaItem.Builder().setUri(mediaUri)
        val subUri = resolveMediaUri(rawSubRef)
        if (subUri != null) {
            val mime = SubtitleFormatHelper.mimeTypeFor(currentSubtitleLabel.ifBlank { rawSubRef })
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(mime)
                .setLanguage("de")
                .setLabel(currentSubtitleLabel.ifBlank { "German (CC)" })
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }
        isBuffering = true
        exoPlayer.setMediaItem(builder.build())
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        applyCaptionToggle(captionsEnabled)
        if (seekToMs > 0L) {
            exoPlayer.seekTo(seekToMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    LaunchedEffect(currentUrl) {
        if (currentUrl.isNotBlank()) {
            loadSource(currentUrl, currentSubtitleRef, seekToMs = 0L, autoPlay = true)
        }
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    LaunchedEffect(captionsEnabled) {
        applyCaptionToggle(captionsEnabled)
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val displayName = queryDocName(context, uri, "Local German Media")
            currentItemId = ""
            currentTitle = displayName
            currentSubtitle = pickLocalized(
                supportLanguage,
                "Playing local file from your device storage.",
                "Cihaz yaddaşından lokal fayl oxudulur.",
                "Cihaz depolamasından yerel dosya oynatılıyor.",
            )
            currentLicense = pickLocalized(
                supportLanguage,
                "Local user file — stays private on your device",
                "Lokal istifadəçi faylı — cihazında məxfi qalır",
                "Yerel kullanıcı dosyası — cihazınızda gizli kalır",
            )
            currentSubtitleRef = ""
            currentSubtitleLabel = ""
            captionsEnabled = false
            currentUrl = uri.toString()
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val displayName = queryDocName(context, uri, "subtitles.srt")
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentSubtitleLabel = displayName
            currentSubtitleRef = uri.toString()
            captionsEnabled = true
            if (currentItemId.isNotBlank()) {
                onAttachSubtitle(currentItemId, uri, displayName)
            }
            if (currentUrl.isNotBlank()) {
                loadSource(currentUrl, uri.toString(), seekToMs = pos, autoPlay = isPlaying || true)
            }
        }
    }

    @Composable
    fun PlayerSurfaceBox(modifier: Modifier) {
        Box(
            modifier = modifier.background(if (isFullscreen) Color.Black else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (currentUrl.isNotBlank()) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            controllerShowTimeoutMs = 4000
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            setFullscreenButtonClickListener { enterFs ->
                                isFullscreen = enterFs
                            }
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    update = { pv ->
                        if (pv.player !== exoPlayer) pv.player = exoPlayer
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("media_player_view"),
                )
                if (isAudioOnly) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = if (isFullscreen) 48.dp else 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(
                                Icons.Filled.Headphones,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(14.dp).size(28.dp),
                            )
                        }
                        Text(
                            if (isPlaying) {
                                pickLocalized(supportLanguage, "Now Listening", "Dinlənilir", "Dinleniyor")
                            } else {
                                pickLocalized(supportLanguage, "German Audio Track", "Alman audio yazısı", "Almanca Ses Kaydı")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isFullscreen) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Compact top-end overlay for quick Fullscreen + CC toggle.
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentSubtitleRef.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            IconButton(
                                onClick = { captionsEnabled = !captionsEnabled },
                                modifier = Modifier.testTag("media_cc_overlay_toggle"),
                            ) {
                                Icon(
                                    if (captionsEnabled) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionDisabled,
                                    contentDescription = if (captionsEnabled) "Disable subtitles" else "Enable subtitles",
                                    tint = if (captionsEnabled) Color.White else Color.LightGray,
                                )
                            }
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("media_fullscreen_toggle"),
                        ) {
                            Icon(
                                if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) "Exit full screen" else "Enter full screen",
                                tint = Color.White,
                            )
                        }
                    }
                }
                if (isFullscreen && currentTitle.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = currentTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(20.dp),
                ) {
                    Icon(
                        Icons.Filled.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        pickLocalized(
                            supportLanguage,
                            "Choose a German video or audio file to play offline.",
                            "Oflayn oxutmaq üçün alman video və ya audio faylı seç.",
                            "Çevrimdışı oynatmak için bir Almanca video veya ses dosyası seçin.",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (isFullscreen) {
        PlayerSurfaceBox(modifier = Modifier.fillMaxSize().testTag("media_fullscreen_root"))
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubScreenHeader(
            title = currentTitle.ifBlank {
                pickLocalized(supportLanguage, "Media Player", "Media pleyer", "Medya Oynatıcı")
            },
            subtitle = pickLocalized(
                supportLanguage,
                "Media3 ExoPlayer · Full screen, speed & .srt/.vtt subtitles",
                "Media3 ExoPlayer · Tam ekran, sürət və .srt/.vtt altyazı",
                "Media3 ExoPlayer · Tam ekran, hız ve .srt/.vtt altyazı",
            ),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    PlayerSurfaceBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    errorMessage ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            OutlinedButton(
                                onClick = { loadSource(currentUrl, currentSubtitleRef, autoPlay = true) },
                                modifier = Modifier.height(48.dp).testTag("media_retry_button"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(pickLocalized(supportLanguage, "Retry", "Yenidən cəhd et", "Tekrar dene"))
                            }
                        }
                    }
                }
            }

            // Speed + Fullscreen + Subtitles Card
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                pickLocalized(supportLanguage, "Playback Controls", "Oxutma idarələri", "Oynatma Kontrolleri"),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (currentUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { isFullscreen = true },
                                    modifier = Modifier.height(48.dp).testTag("media_open_fullscreen_button"),
                                ) {
                                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pickLocalized(supportLanguage, "Full screen", "Tam ekran", "Tam ekran"))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(0.75f, 0.9f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                FilterChip(
                                    selected = playbackSpeed == spd,
                                    onClick = { playbackSpeed = spd },
                                    label = { Text("${spd}x") },
                                    modifier = Modifier.testTag("media_speed_${spd}"),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (currentSubtitleRef.isNotBlank()) {
                                FilterChip(
                                    selected = captionsEnabled,
                                    onClick = { captionsEnabled = !captionsEnabled },
                                    leadingIcon = {
                                        Icon(
                                            if (captionsEnabled) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionDisabled,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            if (captionsEnabled) {
                                                pickLocalized(supportLanguage, "CC On", "Altyazı aktiv", "CC Açık")
                                            } else {
                                                pickLocalized(supportLanguage, "CC Off", "Altyazı bağlı", "CC Kapalı")
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("media_cc_chip"),
                                )
                            }
                            OutlinedButton(
                                onClick = { subtitlePicker.launch(arrayOf("*/*")) },
                                modifier = Modifier.height(48.dp).testTag("media_attach_subtitle_button"),
                            ) {
                                Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (currentSubtitleRef.isNotBlank()) {
                                        pickLocalized(supportLanguage, "Replace .srt/.vtt", "Altyazını dəyiş", "Altyazı değiştir")
                                    } else {
                                        pickLocalized(supportLanguage, "Attach .srt/.vtt", "Altyazı əlavə et", "Altyazı ekle")
                                    }
                                )
                            }
                        }
                        if (currentSubtitleLabel.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = pickLocalized(
                                        supportLanguage,
                                        "Bundled subtitle: $currentSubtitleLabel",
                                        "Bağlanmış altyazı: $currentSubtitleLabel",
                                        "Paketlenen altyazı: $currentSubtitleLabel",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        if (currentSubtitle.isNotBlank()) {
                            Text(
                                currentSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (currentLicense.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    currentLicense,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Open any local video/audio file from device or custom download folder
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                pickLocalized(
                                    supportLanguage,
                                    "Play Your Own German Media",
                                    "Öz alman medianı oxut",
                                    "Kendi Almanca Medyanızı Oynatın",
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            pickLocalized(
                                supportLanguage,
                                "Open any downloaded MP4, WebM, MKV, MP3, M4A, or OGG lesson video or podcast straight from your device storage. Attach any .srt or .vtt subtitle file above.",
                                "Cihaz yaddaşındakı istənilən MP4, WebM, MKV, MP3, M4A və ya OGG faylını birbaşa aç. Yuxarıdan .srt və ya .vtt altyazı faylı əlavə edə bilərsən.",
                                "Cihazınızdaki MP4, WebM, MKV, MP3, M4A veya OGG dosyalarını doğrudan oynatın. Yukarıdan .srt veya .vtt altyazı dosyası ekleyebilirsiniz.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { mediaPicker.launch(arrayOf("video/*", "audio/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("media_open_local_button"),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                pickLocalized(
                                    supportLanguage,
                                    "Open Local Video / Audio",
                                    "Lokal video / audio aç",
                                    "Yerel Video / Ses Aç",
                                )
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
