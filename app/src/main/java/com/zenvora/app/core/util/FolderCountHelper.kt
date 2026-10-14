package com.zenvora.app.core.util

import com.zenvora.app.data.local.db.dao.FolderWithCount
import com.zenvora.app.data.local.db.entity.DocumentEntity

/**
 * Utility for computing recursive document counts across nested folder hierarchies.
 * Ensures a parent folder displays direct documents plus all documents in its descendant subtree
 * with zero double-counting and O(N) traversal efficiency.
 */
object FolderCountHelper {

    fun computeRecursiveCounts(
        folders: List<FolderWithCount>,
        documents: List<DocumentEntity>
    ): List<FolderWithCount> {
        if (folders.isEmpty()) return emptyList()

        // 1. Direct document counts per folder (each document has at most one folderId)
        val directCounts = documents
            .filter { !it.folderId.isNullOrBlank() }
            .groupBy { it.folderId!! }
            .mapValues { it.value.size }

        // 2. Child folder mapping: parentFolderId -> list of child folder IDs
        val childrenMap = folders
            .filter { !it.parentFolderId.isNullOrBlank() }
            .groupBy({ it.parentFolderId!! }, { it.id })

        val memo = mutableMapOf<String, Int>()
        val visiting = mutableSetOf<String>()

        fun getSubtreeCount(folderId: String): Int {
            memo[folderId]?.let { return it }
            if (folderId in visiting) return directCounts[folderId] ?: 0 // Cycle prevention

            visiting.add(folderId)
            val direct = directCounts[folderId] ?: 0
            val children = childrenMap[folderId] ?: emptyList()
            val total = direct + children.sumOf { childId -> getSubtreeCount(childId) }

            visiting.remove(folderId)
            memo[folderId] = total
            return total
        }

        return folders.map { folder ->
            val recursiveDocCount = getSubtreeCount(folder.id)
            folder.copy(documentCount = recursiveDocCount)
        }
    }
}
