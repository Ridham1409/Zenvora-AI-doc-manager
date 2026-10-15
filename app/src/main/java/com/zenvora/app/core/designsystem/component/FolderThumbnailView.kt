package com.zenvora.app.core.designsystem.component

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import java.io.File

/**
 * Reusable component for rendering folder covers, contextual icons, and reliable fallbacks.
 *
 * Guarantees:
 * 1. Never renders an empty/blank placeholder, even if cover image is missing or corrupted.
 * 2. Checks local file accessibility before triggering image decoders.
 * 3. Resolves contextual Material Symbols based on folder names (e.g. Family, Home, Vehicle, Work).
 * 4. Preserves user-assigned folder color themes.
 */
object FolderThumbnailHelper {

    fun parseFolderColor(colorHex: String?, defaultColor: Color = Color(0xFF3B82F6)): Color {
        if (colorHex.isNullOrBlank()) return defaultColor
        return try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (_: Exception) {
            defaultColor
        }
    }

    fun resolveDefaultFolderIcon(folderName: String): ImageVector {
        val lower = folderName.trim().lowercase()
        val words = lower.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }.toSet()

        return when {
            lower.contains("family") || lower.contains("parent") || lower.contains("child") || lower.contains("kid") ->
                Icons.Default.FamilyRestroom
            lower.contains("home") || lower.contains("house") || lower.contains("property") || lower.contains("apartment") || lower.contains("rent") ->
                Icons.Default.Home
            lower.contains("car") || lower.contains("vehicle") || lower.contains("auto") || lower.contains("drive") || lower.contains("bike") || lower.contains("motor") ->
                Icons.Default.DirectionsCar
            lower.contains("work") || lower.contains("office") || lower.contains("job") || lower.contains("career") || lower.contains("business") || lower.contains("company") ->
                Icons.Default.BusinessCenter
            lower.contains("tax") || lower.contains("finance") || lower.contains("bank") || lower.contains("bill") || lower.contains("salary") || lower.contains("invoice") || lower.contains("receipt") || lower.contains("money") ->
                Icons.Default.AccountBalance
            lower.contains("health") || lower.contains("medical") || lower.contains("doctor") || lower.contains("hospital") || lower.contains("clinic") || lower.contains("insurance") || lower.contains("pharma") ->
                Icons.Default.HealthAndSafety
            lower.contains("school") || lower.contains("college") || lower.contains("univ") || lower.contains("edu") || lower.contains("study") || lower.contains("cert") || lower.contains("degree") ->
                Icons.Default.School
            lower.contains("travel") || lower.contains("trip") || lower.contains("tour") || lower.contains("vacation") || lower.contains("flight") || lower.contains("hotel") || lower.contains("ticket") ->
                Icons.Default.Flight
            words.contains("id") || words.contains("pan") || lower.contains("identity") || lower.contains("passport") || lower.contains("license") || lower.contains("aadhaar") || lower.contains("card") ->
                Icons.Default.Badge
            lower.contains("private") || lower.contains("secret") || lower.contains("vault") || lower.contains("lock") || lower.contains("secure") || lower.contains("confidential") ->
                Icons.Default.Lock
            lower.contains("shop") || lower.contains("store") || lower.contains("purchase") || lower.contains("order") ->
                Icons.Default.ShoppingBag
            lower.contains("personal") || lower.contains("profile") || lower.contains("user") || words.contains("me") || lower.contains("ridham") ->
                Icons.Default.Person
            else -> Icons.Default.Folder
        }
    }

    fun isCoverUriAccessible(context: Context, coverUri: String?): Boolean {
        if (coverUri.isNullOrBlank()) return false
        return try {
            val uri = Uri.parse(coverUri)
            when (uri.scheme) {
                "file" -> {
                    val path = uri.path ?: coverUri
                    File(path).exists()
                }
                "content" -> {
                    context.contentResolver.openInputStream(uri)?.use { true } ?: false
                }
                else -> File(coverUri).exists()
            }
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun FolderThumbnailView(
    folderName: String,
    colorHex: String?,
    coverUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = (size * 0.55f),
    shape: RoundedCornerShape = RoundedCornerShape(10.dp)
) {
    val context = LocalContext.current
    val folderColor = remember(colorHex) { FolderThumbnailHelper.parseFolderColor(colorHex) }
    val defaultIcon = remember(folderName) { FolderThumbnailHelper.resolveDefaultFolderIcon(folderName) }
    val isAccessible = remember(coverUri) { FolderThumbnailHelper.isCoverUriAccessible(context, coverUri) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(folderColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (isAccessible && !coverUri.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = coverUri,
                contentDescription = "$folderName Cover",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = defaultIcon,
                            contentDescription = null,
                            tint = folderColor,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                },
                error = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = defaultIcon,
                            contentDescription = null,
                            tint = folderColor,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = defaultIcon,
                contentDescription = folderName,
                tint = folderColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
