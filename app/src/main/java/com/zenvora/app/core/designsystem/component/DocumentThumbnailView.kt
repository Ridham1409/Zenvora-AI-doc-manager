package com.zenvora.app.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.DocAccentPdf
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.designsystem.theme.getCategoryAccentColor
import com.zenvora.app.core.util.DocumentThumbnailHelper
import com.zenvora.app.core.util.DocumentTypeHelper
import com.zenvora.app.core.util.DocumentKind
import com.zenvora.app.data.local.db.entity.DocumentEntity

/**
 * Reusable, high-fidelity document thumbnail preview component.
 * Renders authentic page 1 of PDFs and downscaled previews for image documents off the main thread.
 * Displays a tactile folded-corner fallback when a preview cannot be extracted.
 */
@Composable
fun DocumentThumbnailView(
    document: DocumentEntity,
    modifier: Modifier = Modifier,
    width: Dp = 48.dp,
    height: Dp = 56.dp,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp)
) {
    DocumentThumbnailView(
        uriString = document.uriString,
        mimeType = document.mimeType,
        displayName = document.displayName,
        categoryId = document.categoryId,
        modifier = modifier,
        width = width,
        height = height,
        shape = shape,
        localCopyPath = document.localCopyPath
    )
}

@Composable
fun DocumentThumbnailView(
    uriString: String,
    mimeType: String,
    displayName: String,
    categoryId: String,
    modifier: Modifier = Modifier,
    width: Dp = 48.dp,
    height: Dp = 56.dp,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp),
    localCopyPath: String? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colors = ZenvoraTheme.colors
    val categoryColor = getCategoryAccentColor(categoryId)

    val kind = remember(mimeType, displayName) { DocumentTypeHelper.resolveKind(mimeType, displayName) }
    val docStyle = remember(kind) { DocumentTypeHelper.getStyle(kind) }
    val isPdf = kind == DocumentKind.PDF
    val isImage = kind == DocumentKind.IMAGE

    val targetWidthPx = with(density) { width.roundToPx() } * 2

    val thumbnailState = produceState<Bitmap?>(initialValue = null, key1 = uriString, key2 = localCopyPath) {
        if (isPdf || isImage) {
            value = DocumentThumbnailHelper.getThumbnail(
                context = context,
                uriString = uriString,
                mimeType = mimeType,
                targetWidth = targetWidthPx.coerceAtLeast(120),
                localCopyPath = localCopyPath
            )
        }
    }

    val thumbnailBitmap = thumbnailState.value

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(
                if (thumbnailBitmap != null) {
                    if (colors.isDark) colors.surfaceElevated else Color(0xFFF1F4F9)
                } else {
                    if (colors.isDark) docStyle.darkContainerColor else docStyle.lightContainerColor
                }
            )
            .border(
                1.dp,
                if (colors.isDark) colors.borderHighlight else Color(0xFFDCE2ED),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = thumbnailBitmap, label = "thumbnail_crossfade") { bitmap ->
            if (bitmap != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = displayName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Small file badge overlay in bottom corner
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = docStyle.badgeText,
                            color = Color.White,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                // Tactile Folded-Corner Fallback Badge with document-specific icon and theme-aware colors
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Icon(
                        imageVector = docStyle.icon,
                        contentDescription = null,
                        tint = docStyle.accentColor,
                        modifier = Modifier.size(16.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(docStyle.accentColor.copy(alpha = 0.4f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(docStyle.accentColor.copy(alpha = 0.25f))
                        )
                    }
                }
            }
        }
    }
}
