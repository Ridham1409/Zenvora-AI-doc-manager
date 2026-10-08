package com.zenvora.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.DarkBorderHighlight
import com.zenvora.app.core.designsystem.theme.DarkSurfaceCard
import com.zenvora.app.core.designsystem.theme.LightBorder
import com.zenvora.app.core.designsystem.theme.LightSurfaceCard
import com.zenvora.app.core.designsystem.theme.PlusJakartaSans
import com.zenvora.app.core.designsystem.theme.PrimaryAccent
import com.zenvora.app.core.designsystem.theme.ShapeButton
import com.zenvora.app.core.designsystem.theme.ShapePill
import com.zenvora.app.core.designsystem.theme.TextPrimaryDark
import com.zenvora.app.core.designsystem.theme.TextPrimaryLight
import com.zenvora.app.core.designsystem.theme.TextSecondaryDark
import com.zenvora.app.core.designsystem.theme.TextSecondaryLight

/**
 * Modern Search Input matching DESIGN.md:
 * Height 50dp, Pill (9999px) or 16dp rounded, background #FFFFFF / #161D33,
 * leading search icon #64708A, trailing action / clear button.
 */
@Composable
fun ZenvoraSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search documents, OCR text, tags...",
    placeholderText: String = placeholder,
    isPill: Boolean = true,
    height: Dp = 50.dp,
    trailingAction: (@Composable () -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    val displayPlaceholder = if (placeholderText != placeholder) placeholderText else placeholder
    val shape: RoundedCornerShape = if (isPill) ShapePill else ShapeButton

    val surfaceBg = if (isDark) DarkSurfaceCard else LightSurfaceCard
    val borderColor = if (isDark) DarkBorderHighlight else LightBorder
    val iconColor = if (isDark) TextSecondaryDark else TextSecondaryLight
    val textColor = if (isDark) TextPrimaryDark else TextPrimaryLight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(surfaceBg)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = displayPlaceholder,
                        style = TextStyle(
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            color = iconColor.copy(alpha = 0.8f)
                        )
                    )
                }

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        color = textColor
                    ),
                    cursorBrush = SolidColor(PrimaryAccent),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() })
                )
            }

            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        onClear?.invoke()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear search",
                        tint = iconColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (trailingAction != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingAction()
            }
        }
    }
}

// Alias for semantic clarity
@Composable
fun ZenvoraSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search documents, OCR text, tags...",
    isPill: Boolean = true,
    trailingAction: (@Composable () -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null
) {
    ZenvoraSearchField(
        query = query,
        onQueryChange = onQueryChange,
        modifier = modifier,
        placeholder = placeholder,
        isPill = isPill,
        trailingAction = trailingAction,
        onSearch = onSearch,
        onClear = onClear
    )
}
