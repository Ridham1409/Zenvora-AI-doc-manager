package com.zenvora.app.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0

        return when {
            gb >= 1.0 -> String.format(Locale.getDefault(), "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.getDefault(), "%.1f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0) return "Unknown date"
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatEpochDate(epochMillis: Long): String = formatDate(epochMillis)


    fun formatFullDate(epochMillis: Long): String {
        if (epochMillis <= 0) return "Unknown date"
        val sdf = SimpleDateFormat("MMMM d, yyyy, h:mm a", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatRelativeTime(epochMillis: Long): String {
        if (epochMillis <= 0) return "Recently"
        val diff = System.currentTimeMillis() - epochMillis
        val minutes = diff / (60 * 1000)
        val hours = minutes / 60
        val days = hours / 24

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> formatDate(epochMillis)
        }
    }

    fun formatShortTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0) return "Recently"
        val now = java.util.Calendar.getInstance()
        val time = java.util.Calendar.getInstance().apply { timeInMillis = epochMillis }
        return when {
            now.get(java.util.Calendar.YEAR) == time.get(java.util.Calendar.YEAR) &&
                    now.get(java.util.Calendar.DAY_OF_YEAR) == time.get(java.util.Calendar.DAY_OF_YEAR) -> {
                "Today, " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMillis))
            }
            now.get(java.util.Calendar.YEAR) == time.get(java.util.Calendar.YEAR) &&
                    now.get(java.util.Calendar.DAY_OF_YEAR) - time.get(java.util.Calendar.DAY_OF_YEAR) == 1 -> {
                "Yesterday"
            }
            now.get(java.util.Calendar.YEAR) == time.get(java.util.Calendar.YEAR) -> {
                SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMillis))
            }
            else -> {
                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMillis))
            }
        }
    }

    fun formatMimeType(mimeType: String): String {
        return when {
            mimeType.contains("pdf", ignoreCase = true) -> "PDF Document"
            mimeType.contains("jpeg", ignoreCase = true) || mimeType.contains("jpg", ignoreCase = true) -> "JPEG Image"
            mimeType.contains("png", ignoreCase = true) -> "PNG Image"
            mimeType.contains("webp", ignoreCase = true) -> "WebP Image"
            mimeType.contains("image", ignoreCase = true) -> "Image"
            else -> "Document"
        }
    }
}
