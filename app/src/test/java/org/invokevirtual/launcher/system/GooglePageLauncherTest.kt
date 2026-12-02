package org.invokevirtual.launcher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooglePageLauncherTest {

    private fun shouldOpen(
        dragDeltaX: Float,
        thresholdPx: Float = 120f,
        enabled: Boolean = true,
        isEditMode: Boolean = false,
        isOverlayOpen: Boolean = false,
        isRtl: Boolean = false,
    ) = shouldOpenGooglePage(
        dragDeltaX = dragDeltaX,
        thresholdPx = thresholdPx,
        enabled = enabled,
        isEditMode = isEditMode,
        isOverlayOpen = isOverlayOpen,
        isRtl = isRtl,
    )

    @Test
    fun `opens on swipe right beyond threshold in LTR`() {
        assertTrue(shouldOpen(dragDeltaX = 121f))
        assertFalse(shouldOpen(dragDeltaX = 120f))
        assertFalse(shouldOpen(dragDeltaX = -200f))
    }

    @Test
    fun `opens on swipe left beyond threshold in RTL`() {
        assertTrue(shouldOpen(dragDeltaX = -121f, isRtl = true))
        assertFalse(shouldOpen(dragDeltaX = -120f, isRtl = true))
        assertFalse(shouldOpen(dragDeltaX = 200f, isRtl = true))
    }

    @Test
    fun `does nothing when disabled, editing, or an overlay is open`() {
        assertFalse(shouldOpen(dragDeltaX = 240f, enabled = false))
        assertFalse(shouldOpen(dragDeltaX = 240f, isEditMode = true))
        assertFalse(shouldOpen(dragDeltaX = 240f, isOverlayOpen = true))
    }

    @Test
    fun `normalizeGoogleSearchQuery trims whitespace and rejects blank queries`() {
        assertEquals("pixel weather", normalizeGoogleSearchQuery("  pixel weather  "))
        assertNull(normalizeGoogleSearchQuery("   "))
        assertNull(normalizeGoogleSearchQuery(""))
    }
}
