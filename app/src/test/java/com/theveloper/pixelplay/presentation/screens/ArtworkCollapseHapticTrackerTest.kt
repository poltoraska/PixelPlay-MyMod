package com.theveloper.pixelplay.presentation.screens

import org.junit.Assert.*
import org.junit.Test

class ArtworkCollapseHapticTrackerTest {
    @Test fun `feedback starts with large cover shrink before mini cover appears`() {
        val tracker = ArtworkCollapseHapticTracker(0f)
        assertNull(tracker.update(0.02f, 0f))
        assertEquals(ArtworkCollapseFeedback.SHRINK, tracker.update(0.06f, 0f))
        assertNull(tracker.update(1f, 0.7f))
        assertEquals(ArtworkCollapseFeedback.SETTLE, tracker.update(1f, 0.98f))
    }

    @Test fun `spring overshoot and continued scrolling do not replay feedback`() {
        val tracker = ArtworkCollapseHapticTracker(0f)
        tracker.update(1f, 0.1f)
        tracker.update(1f, 1f)
        listOf(1.04f, 0.99f, 1.01f, 1f).forEach { assertNull(tracker.update(1f, it)) }
        repeat(30) { assertNull(tracker.update(1f, 1f)) }
    }

    @Test fun `expansion is silent and rearms the next shrink`() {
        val tracker = ArtworkCollapseHapticTracker(0f)
        tracker.update(1f, 0.1f)
        tracker.update(1f, 1f)
        assertNull(tracker.update(0.7f, 0.4f))
        assertNull(tracker.update(0f, 0f))
        assertEquals(ArtworkCollapseFeedback.SHRINK, tracker.update(0.8f, 0.1f))
    }

    @Test fun `cancelled shrink does not produce landing feedback`() {
        val tracker = ArtworkCollapseHapticTracker(0f)
        tracker.update(0.8f, 0.2f)
        assertNull(tracker.update(0.5f, 0.3f))
        assertNull(tracker.update(0f, 0f))
        assertEquals(ArtworkCollapseFeedback.SHRINK, tracker.update(0.8f, 0.2f))
    }

    @Test fun `restored collapsed screen is silent until cover expands again`() {
        val tracker = ArtworkCollapseHapticTracker(1f)
        assertNull(tracker.update(1f, 1f))
        assertNull(tracker.update(0f, 0f))
        assertEquals(ArtworkCollapseFeedback.SHRINK, tracker.update(0.9f, 0.3f))
    }

    @Test fun `invalid samples and expanded header scroll noise are silent`() {
        val tracker = ArtworkCollapseHapticTracker(0f)
        assertNull(tracker.update(Float.NaN, 1f))
        assertNull(tracker.update(1f, Float.POSITIVE_INFINITY))
        assertNull(tracker.update(0.01f, 0f))
        assertNull(tracker.update(0.03f, 0f))
        assertEquals(ArtworkCollapseFeedback.SHRINK, tracker.update(0.8f, 0.2f))
    }
}
