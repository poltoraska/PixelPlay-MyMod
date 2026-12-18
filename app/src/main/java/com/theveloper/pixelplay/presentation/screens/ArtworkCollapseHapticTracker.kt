package com.theveloper.pixelplay.presentation.screens

internal enum class ArtworkCollapseFeedback { SHRINK, SETTLE }

/** Hysteresis prevents scroll noise or the spatial spring's overshoot replaying feedback. */
internal class ArtworkCollapseHapticTracker(initialCollapse: Float) {
    private enum class Phase { READY, SHRINKING, SETTLED, SUPPRESSED }
    private var phase = if (initialCollapse <= 0.015f) Phase.READY else Phase.SUPPRESSED

    fun update(collapse: Float, progress: Float): ArtworkCollapseFeedback? {
        if (!collapse.isFinite() || !progress.isFinite()) return null
        if (collapse <= 0.015f && progress <= 0.02f) {
            phase = Phase.READY
            return null
        }
        // The large artwork shrinks directly with the header, well before the
        // compact artwork starts appearing at 65% collapse.
        if (phase == Phase.READY && collapse >= 0.06f) {
            phase = Phase.SHRINKING
            return ArtworkCollapseFeedback.SHRINK
        }
        if (phase == Phase.SHRINKING && collapse >= 0.995f && progress >= 0.98f) {
            phase = Phase.SETTLED
            return ArtworkCollapseFeedback.SETTLE
        }
        return null
    }
}
