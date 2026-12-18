package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.YouTubeSong
import com.example.model.extractYouTubeVideoId
import com.example.ui.theme.StudioTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeSongsSection(
    songs: List<YouTubeSong>,
    activeSlot: Int?,
    isWide: Boolean,
    onPlayInline: (Int) -> Unit,
    onCloseInline: () -> Unit,
    onOpenExternal: (String) -> Unit,
    onSaveSongs: (List<Pair<String, String>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    var showEditor by rememberSaveable { mutableStateOf(false) }
    val activeSong = activeSlot?.let { slot -> songs.firstOrNull { it.slot == slot && it.embedUrl != null } }

    Column(modifier = modifier.fillMaxWidth()) {
        StudioSectionHeader(
            kicker = stringResource(R.string.yt_kicker),
            title = stringResource(R.string.yt_title),
            subtitle = stringResource(R.string.yt_subtitle),
            kickerColor = palette.youtubeRed,
            titleColors = palette.heroGradient,
            trailing = {
                TextButton(
                    onClick = { showEditor = true },
                    modifier = Modifier.testTag("yt_edit_songs_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = palette.cyanBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.yt_edit_songs),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.cyanBright
                    )
                }
            }
        )

        Spacer(Modifier.height(14.dp))

        // Inline embedded YouTube video theater when a direct video ID is playing
        AnimatedVisibility(
            visible = activeSong != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (activeSong != null && activeSong.embedUrl != null) {
                Column {
                    YouTubeInlinePlayerTheater(
                        song = activeSong,
                        onOpenExternal = { onOpenExternal(activeSong.externalUrl) },
                        onClose = onCloseInline
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        // 3 YouTube Song Cards (3 columns side-by-side on desktop/wide, stacked on portrait phone)
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                songs.take(3).forEach { song ->
                    YouTubeSongCard(
                        song = song,
                        isPlayingInline = activeSong?.slot == song.slot,
                        onPrimaryAction = {
                            if (song.embedUrl != null) onPlayInline(song.slot)
                            else onOpenExternal(song.externalUrl)
                        },
                        onEditLink = { showEditor = true },
                        onOpenExternal = { onOpenExternal(song.externalUrl) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                songs.take(3).forEach { song ->
                    YouTubeSongCard(
                        song = song,
                        isPlayingInline = activeSong?.slot == song.slot,
                        onPrimaryAction = {
                            if (song.embedUrl != null) onPlayInline(song.slot)
                            else onOpenExternal(song.externalUrl)
                        },
                        onEditLink = { showEditor = true },
                        onOpenExternal = { onOpenExternal(song.externalUrl) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = palette.baseBg,
            contentColor = palette.textPrimary
        ) {
            EditYouTubeSongsSheet(
                songs = songs,
                onSave = { pairs ->
                    onSaveSongs(pairs)
                    showEditor = false
                }
            )
        }
    }
}

@Composable
private fun YouTubeSongCard(
    song: YouTubeSong,
    isPlayingInline: Boolean,
    onPrimaryAction: () -> Unit,
    onEditLink: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = StudioTheme.palette
    val context = LocalContext.current
    val accent = if (isPlayingInline) palette.youtubeRed else zoneAccentColor(song.accentIndex)
    val hasEmbed = song.embedUrl != null

    StudioGlassCard(
        modifier = modifier.testTag("yt_song_card_${song.slot}"),
        accentColor = accent,
        contentPadding = PaddingValues(0.dp)
    ) {
        // 16:9 thumbnail cover on shared studio stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(palette.consoleWell)
                .clickable(onClick = onPrimaryAction)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_stage_bg_1797606591033),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (song.thumbnailUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(song.thumbnailUrl)
                        .crossfade(true)
                        .error(song.fallbackCoverRes)
                        .placeholder(song.fallbackCoverRes)
                        .build(),
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = song.fallbackCoverRes),
                    contentDescription = song.title,
                    contentScale = if (song.fallbackCoverRes == R.drawable.photo_alex_mic) ContentScale.Fit else ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to palette.voidBg.copy(alpha = 0.25f),
                            0.5f to Color.Transparent,
                            1.0f to palette.voidBg.copy(alpha = 0.88f)
                        )
                    )
            )

            // Top track badge + status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(text = song.tag, color = accent)
                StudioPillBadge(
                    text = if (hasEmbed) stringResource(R.string.yt_ready_embed)
                    else stringResource(R.string.yt_search_mode),
                    color = if (hasEmbed) palette.emerald else palette.youtubeRed,
                    icon = Icons.Rounded.PlayCircle
                )
            }

            // Center glossy YouTube Play button
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(palette.youtubeRed, palette.coral)
                        )
                    )
                    .border(2.dp, palette.textPrimary.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = song.title,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = song.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.youtubeRed.copy(alpha = 0.18f))
                        .border(1.dp, palette.youtubeRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .testTag("yt_play_btn_${song.slot}")
                        .clickable(onClick = onPrimaryAction)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (hasEmbed) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(if (hasEmbed) R.string.yt_play_inline else R.string.yt_watch_youtube),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = if (hasEmbed) onOpenExternal else onEditLink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.consoleWell)
                        .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
                        .testTag("yt_aux_btn_${song.slot}")
                ) {
                    Icon(
                        imageVector = if (hasEmbed) Icons.AutoMirrored.Rounded.OpenInNew else Icons.Rounded.Link,
                        contentDescription = stringResource(if (hasEmbed) R.string.yt_watch_youtube else R.string.yt_add_link),
                        tint = palette.cyanBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeInlinePlayerTheater(
    song: YouTubeSong,
    onOpenExternal: () -> Unit,
    onClose: () -> Unit
) {
    val palette = StudioTheme.palette
    val embedUrl = song.embedUrl ?: return
    val context = LocalContext.current

    val webView = remember(embedUrl) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(AndroidColor.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = false
                allowContentAccess = false
                loadWithOverviewMode = true
                useWideViewPort = true
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url
                    val scheme = uri?.scheme?.lowercase().orEmpty()
                    val host = uri?.host?.lowercase().orEmpty()
                    val isAllowedHost = host == "youtube-nocookie.com" ||
                        host.endsWith(".youtube-nocookie.com") ||
                        host == "youtube.com" ||
                        host.endsWith(".youtube.com") ||
                        host == "googlevideo.com" ||
                        host.endsWith(".googlevideo.com")
                    // Keep embed frames strictly on HTTPS YouTube/Google domains; send clicks outside to system browser
                    if (scheme == "https" && isAllowedHost) {
                        return false
                    }
                    onOpenExternal()
                    return true
                }
            }
            loadUrl(embedUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            try {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            } catch (_: Throwable) {
            }
        }
    }

    StudioGlassCard(
        accentColor = palette.youtubeRed,
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.consoleWell)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NOW PLAYING · YOUTUBE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.youtubeRed
                )
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenExternal) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.yt_watch_youtube),
                    tint = palette.cyanBright
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("yt_close_player_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.yt_close_player),
                    tint = palette.textPrimary
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(palette.voidBg)
        ) {
            key(embedUrl) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun EditYouTubeSongsSheet(
    songs: List<YouTubeSong>,
    onSave: (List<Pair<String, String>>) -> Unit
) {
    val palette = StudioTheme.palette
    val titles = remember { mutableStateListOf<String>().apply { addAll(songs.map { it.title }) } }
    val urls = remember { mutableStateListOf<String>().apply { addAll(songs.map { it.rawUrl }) } }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.cyan,
        unfocusedBorderColor = palette.hairline,
        focusedLabelColor = palette.cyanBright,
        unfocusedLabelColor = palette.textMuted,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        cursorColor = palette.cyan
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        GradientText(
            text = stringResource(R.string.yt_sheet_title),
            style = MaterialTheme.typography.headlineLarge,
            colors = palette.heroGradient
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.yt_sheet_desc),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))

        for (i in 0 until 3) {
            val validId = extractYouTubeVideoId(urls.getOrElse(i) { "" })
            Text(
                text = if (validId != null) "TRACK 0${i + 1} · ID: $validId ✓" else "TRACK 0${i + 1}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (validId != null) palette.emerald else palette.amberBright
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = titles.getOrElse(i) { "" },
                onValueChange = { if (i < titles.size) titles[i] = it },
                label = { Text(stringResource(R.string.yt_song_title_label)) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = urls.getOrElse(i) { "" },
                onValueChange = { if (i < urls.size) urls[i] = it },
                label = { Text(stringResource(R.string.yt_song_url_label)) },
                placeholder = { Text(stringResource(R.string.yt_song_url_placeholder), color = palette.textMuted) },
                leadingIcon = { Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = palette.youtubeRed) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("yt_url_input_$i")
            )
            Spacer(Modifier.height(14.dp))
        }

        StudioPrimaryButton(
            text = stringResource(R.string.yt_save_songs),
            onClick = {
                val result = (0 until 3).map { i ->
                    titles.getOrElse(i) { "" } to urls.getOrElse(i) { "" }
                }
                onSave(result)
            },
            tag = "yt_save_songs_button",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}
