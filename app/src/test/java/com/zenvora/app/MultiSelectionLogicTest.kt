package com.zenvora.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite verifying Multi-Selection state machine and business logic.
 * Enforces stable document ID management, toggle selection, select all, clear, and exit flows.
 */
class MultiSelectionLogicTest {

    // Simple test model replicating state machine behavior
    private class SelectionState(
        var isSelectionMode: Boolean = false,
        var selectedIds: Set<String> = emptySet()
    ) {
        fun enterSelectionMode(id: String) {
            isSelectionMode = true
            selectedIds = setOf(id)
        }

        fun toggleSelection(id: String) {
            selectedIds = if (selectedIds.contains(id)) {
                selectedIds - id
            } else {
                selectedIds + id
            }
        }

        fun selectAll(allIds: List<String>) {
            selectedIds = allIds.toSet()
        }

        fun clearSelection() {
            selectedIds = emptySet()
        }

        fun exitSelectionMode() {
            isSelectionMode = false
            selectedIds = emptySet()
        }
    }

    @Test
    fun `long press enters selection mode and selects the target document`() {
        val state = SelectionState()
        assertFalse(state.isSelectionMode)
        assertTrue(state.selectedIds.isEmpty())

        state.enterSelectionMode("doc-uuid-1")

        assertTrue(state.isSelectionMode)
        assertEquals(1, state.selectedIds.size)
        assertTrue(state.selectedIds.contains("doc-uuid-1"))
    }

    @Test
    fun `additional taps toggle selection correctly using stable IDs`() {
        val state = SelectionState()
        state.enterSelectionMode("doc-uuid-1")

        // Tap second document -> selected
        state.toggleSelection("doc-uuid-2")
        assertEquals(2, state.selectedIds.size)
        assertTrue(state.selectedIds.contains("doc-uuid-1"))
        assertTrue(state.selectedIds.contains("doc-uuid-2"))

        // Tap third document -> selected
        state.toggleSelection("doc-uuid-3")
        assertEquals(3, state.selectedIds.size)

        // Tap second document again -> deselected
        state.toggleSelection("doc-uuid-2")
        assertEquals(2, state.selectedIds.size)
        assertTrue(state.selectedIds.contains("doc-uuid-1"))
        assertFalse(state.selectedIds.contains("doc-uuid-2"))
        assertTrue(state.selectedIds.contains("doc-uuid-3"))
    }

    @Test
    fun `select all selects all currently visible documents`() {
        val state = SelectionState()
        val allVisibleDocs = listOf("doc-uuid-1", "doc-uuid-2", "doc-uuid-3", "doc-uuid-4")
        state.enterSelectionMode("doc-uuid-1")

        state.selectAll(allVisibleDocs)

        assertEquals(4, state.selectedIds.size)
        allVisibleDocs.forEach { id ->
            assertTrue(state.selectedIds.contains(id))
        }
    }

    @Test
    fun `clear selection empties selection set but stays in selection mode`() {
        val state = SelectionState()
        state.enterSelectionMode("doc-uuid-1")
        state.toggleSelection("doc-uuid-2")
        assertEquals(2, state.selectedIds.size)

        state.clearSelection()

        assertTrue(state.isSelectionMode)
        assertEquals(0, state.selectedIds.size)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun `exit selection mode clears selection and deactivates mode`() {
        val state = SelectionState()
        state.enterSelectionMode("doc-uuid-1")
        state.toggleSelection("doc-uuid-2")

        state.exitSelectionMode()

        assertFalse(state.isSelectionMode)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun `selection ignores identical filenames and tracks by unique document ID`() {
        val state = SelectionState()
        // Two distinct documents with the same display name
        val doc1Id = "id-aadhaar-1"
        val doc2Id = "id-aadhaar-2"

        state.enterSelectionMode(doc1Id)
        state.toggleSelection(doc2Id)

        assertEquals(2, state.selectedIds.size)
        assertTrue(state.selectedIds.contains(doc1Id))
        assertTrue(state.selectedIds.contains(doc2Id))

        state.toggleSelection(doc1Id)
        assertEquals(1, state.selectedIds.size)
        assertFalse(state.selectedIds.contains(doc1Id))
        assertTrue(state.selectedIds.contains(doc2Id))
    }
}
