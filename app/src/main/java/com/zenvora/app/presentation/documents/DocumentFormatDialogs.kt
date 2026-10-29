package com.zenvora.app.presentation.documents

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.DocumentFormat
import com.zenvora.app.data.local.db.entity.DocumentEntity

/**
 * Universal Dialog for selecting the format when sharing a document (PDF, JPG, PNG).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareFormatDialog(
    document: DocumentEntity,
    onDismiss: () -> Unit,
    onSelectFormat: (DocumentFormat) -> Unit
) {
    val colors = ZenvoraTheme.colors
    val currentFormat = DocumentFormat.fromDocument(document)

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Share Document",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = colors.textPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Choose format for ${document.displayName.take(30)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormatOptionRow(
                        title = "Share as PDF",
                        subtitle = "Standard multi-platform document",
                        icon = Icons.Default.PictureAsPdf,
                        iconBg = Color(0xFFEF4444).copy(alpha = 0.12f),
                        iconTint = Color(0xFFEF4444),
                        isCurrent = currentFormat == DocumentFormat.PDF,
                        onClick = {
                            onSelectFormat(DocumentFormat.PDF)
                            onDismiss()
                        }
                    )

                    FormatOptionRow(
                        title = "Share as JPG",
                        subtitle = "High quality compressed image",
                        icon = Icons.Default.Image,
                        iconBg = Color(0xFF0284C7).copy(alpha = 0.12f),
                        iconTint = Color(0xFF0284C7),
                        isCurrent = currentFormat == DocumentFormat.JPG,
                        onClick = {
                            onSelectFormat(DocumentFormat.JPG)
                            onDismiss()
                        }
                    )

                    FormatOptionRow(
                        title = "Share as PNG",
                        subtitle = "Lossless crisp image",
                        icon = Icons.Default.Image,
                        iconBg = Color(0xFF10B981).copy(alpha = 0.12f),
                        iconTint = Color(0xFF10B981),
                        isCurrent = currentFormat == DocumentFormat.PNG,
                        onClick = {
                            onSelectFormat(DocumentFormat.PNG)
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

/**
 * Dialog for converting document into a different format (e.g. PDF to JPG/PNG, or Image to PDF).
 * Converted file is saved in the exact same folder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConvertToDialog(
    document: DocumentEntity,
    onDismiss: () -> Unit,
    onSelectFormat: (DocumentFormat) -> Unit
) {
    val colors = ZenvoraTheme.colors
    val currentFormat = DocumentFormat.fromDocument(document)
    val availableFormats = DocumentFormat.values().filter { it != currentFormat }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00897B).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Transform,
                            contentDescription = null,
                            tint = Color(0xFF00897B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Convert Document",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Current: ${currentFormat.label}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    availableFormats.forEach { target ->
                        val (icon, iconTint) = when (target) {
                            DocumentFormat.PDF -> Icons.Default.PictureAsPdf to Color(0xFFEF4444)
                            DocumentFormat.JPG -> Icons.Default.Image to Color(0xFF0284C7)
                            DocumentFormat.PNG -> Icons.Default.Image to Color(0xFF10B981)
                        }

                        val description = when (target) {
                            DocumentFormat.PDF -> "Create a PDF document for printing & viewing"
                            DocumentFormat.JPG -> "Convert to high-quality compressed JPEG image"
                            DocumentFormat.PNG -> "Convert to crisp lossless PNG image"
                        }

                        FormatOptionRow(
                            title = "Convert to ${target.extension.uppercase()}",
                            subtitle = description,
                            icon = icon,
                            iconBg = iconTint.copy(alpha = 0.12f),
                            iconTint = iconTint,
                            isCurrent = false,
                            onClick = {
                                onSelectFormat(target)
                                onDismiss()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Same folder indicator note
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "📁 Saved in the same folder next to original file",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatOptionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val colors = ZenvoraTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary
                )
                if (isCurrent) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "(Current)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.textSecondary,
                maxLines = 1
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}
