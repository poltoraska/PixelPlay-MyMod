package com.theveloper.pixelplay.presentation.viewmodel

import com.theveloper.pixelplay.data.model.Song

sealed interface PlayerVisualFeedback {
    data class Queued(val song: Song) : PlayerVisualFeedback
    data object FavoriteAdded : PlayerVisualFeedback
}
