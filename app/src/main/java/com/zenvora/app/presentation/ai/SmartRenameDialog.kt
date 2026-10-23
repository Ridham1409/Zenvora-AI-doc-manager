package com.zenvora.app.presentation.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ZenvoraTheme
import com.zenvora.app.core.util.OcrEngine
import com.zenvora.app.data.ai.SmartRenameEngine
import com.zenvora.app.data.local.db.entity.DocumentEntity

/**
 * Review-and-confirm Smart Auto-Rename Dialog.
 * Shows existing filename, provides one-tap on-device AI suggestion with rationale,
 * and allows manual edits before safely applying without corrupting original file.
 */
@Composable
fun SmartRenameDialog(
    document: DocumentEntity,
    onDismissRequest: () -> Unit,
    onConfirmRename: (String) -> Unit,
    smartRenameEngine: SmartRenameEngine = remember { SmartRenameEngine() }
) {
    val context = LocalContext.current
    val colors = ZenvoraTheme.colors
    var currentInput by remember(document) { mutableStateOf(document.displayName) }
    var suggestionRationale by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Rename Document",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Current Name: ${document.displayName}",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                // Smart AI Auto-Suggest Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PrimaryAccent.copy(alpha = 0.10f))
                        .border(1.dp, PrimaryAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .clickable {
                            val targetDoc = if (document.extractedText.isNullOrBlank()) {
                                val uri = runCatching { Uri.parse(document.uriString) }.getOrNull()
                                val extracted = if (uri != null && (document.mimeType == "application/pdf" || document.displayName.endsWith(".pdf", ignoreCase = true))) {
                                    OcrEngine.extractDirectPdfText(context, uri)
                                } else ""
                                if (extracted.isNotBlank()) document.copy(extractedText = extracted) else document
                            } else {
                                document
                            }
                            val suggestion = smartRenameEngine.suggestRename(targetDoc)
                            currentInput = suggestion.suggestedName
                            suggestionRationale = suggestion.rationale
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Auto-Suggest with Xpeartz",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryAccent
                        )
                    }
                }

                AnimatedVisibility(visible = suggestionRationale != null) {
                    Text(
                        text = "💡 ${suggestionRationale ?: ""}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF0E9F6E),
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = currentInput,
                    onValueChange = { currentInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Text(
                    text = "Note: Renaming changes the in-app document name safely without corrupting the original file.",
                    fontSize = 11.sp,
                    color = colors.textSecondary.copy(alpha = 0.8f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = currentInput.trim()
                    if (clean.isNotBlank()) {
                        onConfirmRename(clean)
                    }
                    onDismissRequest()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Apply Name", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}
