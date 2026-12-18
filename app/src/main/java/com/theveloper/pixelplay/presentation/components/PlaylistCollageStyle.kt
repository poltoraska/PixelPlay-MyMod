package com.theveloper.pixelplay.presentation.components

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Playlist
import com.theveloper.pixelplay.data.model.Song

internal enum class PlaylistCollageStyle(val label: Int) {
    AUTO(R.string.collage_auto), GRID(R.string.collage_grid),
    CIRCLES(R.string.collage_circles), STACK(R.string.collage_stack)
}

@Composable
internal fun rememberPlaylistCollageStyle(id: String): Pair<PlaylistCollageStyle, (PlaylistCollageStyle) -> Unit> {
    val context = LocalContext.current.applicationContext
    val prefs = remember(context) { context.getSharedPreferences("playlist_collage", 0) }
    fun read() = PlaylistCollageStyle.entries.firstOrNull { it.name == prefs.getString(id, null) } ?: PlaylistCollageStyle.AUTO
    var style by remember(id, prefs) { mutableStateOf(read()) }
    DisposableEffect(id, prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == id || key == null) style = read() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return style to { value -> style = value; prefs.edit().putString(id, value.name).apply() }
}

/** Only distinct albums contribute to the automatic artwork; duplicate tracks cannot fill it. */
internal fun playlistCollageSongs(songs: List<Song>): List<Song> = songs.asSequence()
    .filter { !it.albumArtUriString.isNullOrBlank() }
    .distinctBy { it.albumArtUriString }.take(4).toList()

@Composable
internal fun StyledPlaylistCollage(songs: List<Song>, style: PlaylistCollageStyle, modifier: Modifier = Modifier) {
    val covers = remember(songs) { playlistCollageSongs(songs) }
    val resolved = if (style == PlaylistCollageStyle.AUTO) {
        if (covers.size in 2..3) PlaylistCollageStyle.STACK else PlaylistCollageStyle.GRID
    } else style
    AnimatedContent(resolved, modifier = modifier, label = "playlistCollageStyle") { composition ->
        when {
            covers.isEmpty() || composition == PlaylistCollageStyle.CIRCLES -> ClassicPlaylistArtCollage(covers, Modifier.fillMaxSize())
            composition == PlaylistCollageStyle.STACK -> BoxWithConstraints(
                Modifier.fillMaxSize(), contentAlignment = Alignment.Center
            ) {
                covers.asReversed().forEachIndexed { index, song ->
                    val layer = covers.lastIndex - index
                    SmartImage(song.albumArtUriString, null,
                        shape = RoundedCornerShape(16), crossfadeDurationMillis = 0,
                        modifier = Modifier.size(maxWidth * 0.72f).graphicsLayer {
                            rotationZ = (layer - (covers.size - 1) / 2f) * 13f
                            translationX = (layer - (covers.size - 1) / 2f) * size.width * 0.09f
                        })
                }
            }
            covers.size == 1 -> SmartImage(covers[0].albumArtUriString, null, modifier = Modifier.fillMaxSize())
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val columns = 2
                val rows = if (covers.size == 2) 1 else 2
                repeat(rows) { row ->
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(columns) { col ->
                            val song = covers[(row * columns + col) % covers.size]
                            SmartImage(song.albumArtUriString, null, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistCollageHeader(playlist: Playlist, songs: List<Song>) {
    if (playlist.coverImageUri != null || playlist.coverColorArgb != null) return
    val (style, setStyle) = rememberPlaylistCollageStyle(playlist.id)
    var showPicker by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PlaylistCover(playlist, songs, size = 72.dp)
        Spacer(Modifier.width(16.dp))
        TextButton(onClick = { showPicker = true }) { Text(stringResource(R.string.collage_choose)) }
    }
    if (showPicker) AlertDialog(
        onDismissRequest = { showPicker = false },
        title = { Text(stringResource(R.string.collage_choose)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                PlaylistCollageStyle.entries.forEach { option ->
                    val interaction = remember { MutableInteractionSource() }
                    val scale by rememberExpressivePressScale(interaction)
                    Surface(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        setStyle(option)
                    }, interactionSource = interaction, color = if (style == option) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StyledPlaylistCollage(songs, option, Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(option.label), Modifier.weight(1f))
                            RadioButton(selected = style == option, onClick = null)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.common_done)) } }
    )
}
