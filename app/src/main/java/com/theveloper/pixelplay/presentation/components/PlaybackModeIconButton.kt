package com.theveloper.pixelplay.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp

/** Change the silhouette inside a fixed touch target; never displace adjacent controls. */
@Composable
fun PlaybackModeIconButton(
    active: Boolean,
    onClick: () -> Unit,
    colors: IconButtonColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val radius by animateDpAsState(if (active) 14.dp else 24.dp,
        spring(dampingRatio = 0.7f, stiffness = 350f), label = "playbackModeShape")
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberExpressivePressScale(interaction)
    val haptic = LocalHapticFeedback.current
    val container by animateColorAsState(colors.containerColor, tween(250), label = "modeBackground")
    val foreground by animateColorAsState(colors.contentColor, tween(250), label = "modeForeground")
    val animatedColors = IconButtonColors(containerColor = container, contentColor = foreground,
        disabledContainerColor = colors.disabledContainerColor, disabledContentColor = colors.disabledContentColor)
    FilledTonalIconButton(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
        enabled = enabled, interactionSource = interaction, colors = animatedColors,
        shape = RoundedCornerShape(radius.coerceAtLeast(0.dp)),
        modifier = modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .semantics { selected = active }, content = content
    )
}
