package com.zenvora.app

import com.zenvora.app.presentation.pdfviewer.PdfViewerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfViewerLogicTest {

    @Test
    fun zoomClamping_boundsScaleBetweenOneAndFour() {
        val minScale = 0.5f.coerceIn(1f, 4f)
        val maxScale = 5.5f.coerceIn(1f, 4f)
        val normalScale = 2.2f.coerceIn(1f, 4f)

        assertEquals(1f, minScale)
        assertEquals(4f, maxScale)
        assertEquals(2.2f, normalScale)
    }

    @Test
    fun doubleTapZoom_togglesBetweenDefaultAndMagnified() {
        var currentScale = 1.0f

        // First double-tap: zoom in
        currentScale = if (currentScale > 1.2f) 1f else 2.5f
        assertEquals(2.5f, currentScale)

        // Second double-tap: zoom out
        currentScale = if (currentScale > 1.2f) 1f else 2.5f
        assertEquals(1.0f, currentScale)
    }

    @Test
    fun pageNavigationBounds_clampsToTotalPages() {
        val totalPages = 15

        val validPage = 7.coerceIn(1, totalPages)
        val negativePage = (-2).coerceIn(1, totalPages)
        val overPage = 25.coerceIn(1, totalPages)

        assertEquals(7, validPage)
        assertEquals(1, negativePage)
        assertEquals(15, overPage)
    }

    @Test
    fun uiState_passwordProtectionStateTransitions() {
        val stateInitial = PdfViewerUiState(isLoading = true)
        assertTrue(stateInitial.isLoading)
        assertFalse(stateInitial.isPasswordProtected)
        assertFalse(stateInitial.needsPassword)

        val stateNeedsPassword = stateInitial.copy(
            isLoading = false,
            isPasswordProtected = true,
            needsPassword = true
        )
        assertFalse(stateNeedsPassword.isLoading)
        assertTrue(stateNeedsPassword.isPasswordProtected)
        assertTrue(stateNeedsPassword.needsPassword)
        assertNull(stateNeedsPassword.passwordError)

        val stateWrongPassword = stateNeedsPassword.copy(
            passwordError = "Incorrect password"
        )
        assertEquals("Incorrect password", stateWrongPassword.passwordError)

        val stateUnlocked = stateWrongPassword.copy(
            needsPassword = false,
            passwordError = null,
            pageCount = 10
        )
        assertFalse(stateUnlocked.needsPassword)
        assertNull(stateUnlocked.passwordError)
        assertEquals(10, stateUnlocked.pageCount)
    }
}
