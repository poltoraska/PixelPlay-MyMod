package com.theveloper.pixelplay.presentation.components

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theveloper.pixelplay.presentation.viewmodel.PlayerSheetState
import coil.size.Size
import com.theveloper.pixelplay.R
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.presentation.viewmodel.PlayerVisualFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Stable
class PlayerFeedbackAnchors {
    var queue by mutableStateOf<Rect?>(null)
}
val LocalPlayerFeedbackAnchors = staticCompositionLocalOf<PlayerFeedbackAnchors?> { null }

@Composable
fun Modifier.queueFeedbackTarget(): Modifier {
    val anchors = LocalPlayerFeedbackAnchors.current ?: return this
    // Ignore cached full-player layouts that are outside the visible root.
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInRoot()
        if (bounds.width > 0 && bounds.height > 0) anchors.queue = bounds
    }
}

/** Decorative, non-interactive feedback. No replay or background animation work. */
@Composable
fun PlayerFeedbackHost(playerViewModel: PlayerViewModel, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val anchors = LocalPlayerFeedbackAnchors.current
    val haptics by rememberUpdatedState(LocalHapticFeedback.current)
    var event by remember { mutableStateOf<PlayerVisualFeedback?>(null) }
    var lastFavoriteAt by remember { mutableLongStateOf(-20_000L) }
    val motion = remember { Animatable(0f) }
    val visibility = remember { Animatable(1f) }
    val sheetState by playerViewModel.sheetState.collectAsStateWithLifecycle()
    var origin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(playerViewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                playerViewModel.visualFeedback.collectLatest { next ->
                    event = null
                    // Coalesce batch additions, and let the action sheet dismiss first.
                    delay(240)
                    if (next is PlayerVisualFeedback.FavoriteAdded) {
                        val now = SystemClock.uptimeMillis()
                        if (now - lastFavoriteAt < 20_000L) return@collectLatest
                        lastFavoriteAt = now
                    }
                    visibility.snapTo(1f)
                    motion.snapTo(0f)
                    event = next
                    if (next is PlayerVisualFeedback.Queued) {
                        motion.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                        // Landing followed by a lighter rebound. Keeping both in this
                        // coroutine cancels the rebound on a new event or backgrounding.
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        delay(55)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else {
                        motion.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 240f))
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    delay(if (next is PlayerVisualFeedback.FavoriteAdded) 900 else 180)
                    visibility.animateTo(0f, tween(180))
                    event = null
                }
            } finally { event = null }
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().zIndex(20f).onGloballyPositioned { origin = it.localToRoot(Offset.Zero) }) {
        val current = event ?: return@BoxWithConstraints
        when (current) {
            PlayerVisualFeedback.FavoriteAdded -> Surface(
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(bottom = 100.dp).width(160.dp).graphicsLayer {
                        alpha = motion.value.coerceIn(0f, 1f) * visibility.value
                        scaleX = 0.82f + 0.18f * motion.value
                        scaleY = scaleX
                        translationY = 24.dp.toPx() * (1f - motion.value)
                    },
                shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(R.drawable.wolf_favorite), null, Modifier.size(120.dp))
                    Text(stringResource(R.string.feedback_favorite_added), style = MaterialTheme.typography.labelLarge)
                }
            }
            is PlayerVisualFeedback.Queued -> {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val width = with(density) { maxWidth.toPx() }
                val height = with(density) { maxHeight.toPx() }
                val target = remember(current) { anchors?.queue?.center?.minus(origin)?.takeIf {
                    sheetState == PlayerSheetState.EXPANDED &&
                    it.x in 0f..width && it.y in 0f..height
                } ?: Offset(width - with(density) { 48.dp.toPx() }, height - with(density) { 100.dp.toPx() }) }
                Box(Modifier.fillMaxSize()) {
                    Surface(Modifier.size(64.dp).graphicsLayer {
                        val t = motion.value.coerceIn(0f, 1f)
                        val start = Offset(width * 0.5f, height * 0.52f)
                        translationX = start.x + (target.x - start.x) * t - size.width / 2
                        translationY = start.y + (target.y - start.y) * t - size.height / 2 - height * 0.12f * 4f * t * (1f - t)
                        scaleX = 1f - 0.45f * t; scaleY = scaleX
                        alpha = if (t < 0.8f) 1f else (1f - t) / 0.2f
                    }, shape = RoundedCornerShape(20.dp), shadowElevation = 6.dp) {
                        SmartImage(current.song.albumArtUriString, null, targetSize = Size(128, 128),
                            crossfadeDurationMillis = 0, modifier = Modifier.fillMaxSize())
                    }
                    Surface(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                        .padding(bottom = 96.dp).graphicsLayer { alpha = motion.value.coerceIn(0f, 1f) * visibility.value },
                        shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.feedback_queue_added), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
