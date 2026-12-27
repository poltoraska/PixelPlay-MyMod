package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.data.model.Song

/** Cassette labels are outside the reorderable list, preserving all queue/drag indices. */
@Composable
internal fun QueueTapeSides(song: Song?, upcomingCount: Int, onLocateCurrent: () -> Unit, modifier: Modifier = Modifier) {
    if (song == null) return
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onLocateCurrent() }, modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 24.dp, bottomEnd = 24.dp),
            color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                TapeSideLetter("A")
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.queue_tape_now), style = MaterialTheme.typography.labelSmall)
                    AnimatedContent(song.id to song.title, modifier = Modifier.fillMaxWidth().clipToBounds(),
                        transitionSpec = {
                            (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(120)))
                        }, label = "queueTapeLabel") { (_, title) ->
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        AnimatedVisibility(upcomingCount > 0,
            enter = expandHorizontally(tween(240)) + fadeIn(tween(180)),
            exit = shrinkHorizontally(tween(240)) + fadeOut(tween(120))) {
        Surface(
            modifier = Modifier.widthIn(max = 132.dp), shape = RoundedCornerShape(20.dp),
            color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                TapeSideLetter("B")
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(stringResource(R.string.queue_tape_next), style = MaterialTheme.typography.labelSmall)
                    Text(pluralStringResource(R.plurals.queue_tape_tracks, upcomingCount, upcomingCount),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        }
    }
}

@Composable
private fun TapeSideLetter(letter: String) {
    Text(letter, style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold))
}
