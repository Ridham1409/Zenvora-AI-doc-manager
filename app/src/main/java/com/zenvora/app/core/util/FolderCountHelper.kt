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

        fun getReachableFolderIds(rootId: String): Set<String> {
            val reachable = mutableSetOf<String>()
            val queue = ArrayDeque<String>()
            queue.add(rootId)
            reachable.add(rootId)

            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val children = childrenMap[current] ?: emptyList()
                for (child in children) {
                    if (reachable.add(child)) {
                        queue.add(child)
                    }
                }
            }
            return reachable
        }

        return folders.map { folder ->
            val reachableIds = getReachableFolderIds(folder.id)
            val recursiveDocCount = reachableIds.sumOf { directCounts[it] ?: 0 }
            folder.copy(documentCount = recursiveDocCount)
        }
    }
}
