package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared styling tokens for Material 3 DropdownMenu and ExposedDropdownMenu components
 * so every dropdown anchor and popup menu matches the active AppSkinTheme squircle design.
 */
object ThemedDropdownDefaults {
    val AnchorShape = RoundedCornerShape(14.dp)
    val MenuShape = RoundedCornerShape(16.dp)
    val ItemShape = RoundedCornerShape(10.dp)

    @Composable
    fun containerColor(): Color {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        return if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    }

    @Composable
    fun border(): BorderStroke {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        return BorderStroke(
            width = 0.85.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.72f else 0.85f)
        )
    }

    @Composable
    fun shadowElevation(): Dp {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        return if (isDark) 8.dp else 10.dp
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun outlinedTextFieldColors(): TextFieldColors {
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val scheme = MaterialTheme.colorScheme
        return ExposedDropdownMenuDefaults.outlinedTextFieldColors(
            focusedTextColor = scheme.onSurface,
            unfocusedTextColor = scheme.onSurface,
            focusedContainerColor = if (isDark) {
                scheme.surfaceContainerLow
            } else {
                scheme.surfaceContainerLow.copy(alpha = 0.92f)
            },
            unfocusedContainerColor = if (isDark) {
                scheme.surfaceContainerLow.copy(alpha = 0.82f)
            } else {
                scheme.surfaceContainerLow.copy(alpha = 0.75f)
            },
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = scheme.outline.copy(alpha = if (isDark) 0.72f else 0.85f),
            focusedLabelColor = scheme.primary,
            unfocusedLabelColor = scheme.onSurfaceVariant,
            focusedTrailingIconColor = scheme.primary,
            unfocusedTrailingIconColor = scheme.onSurfaceVariant,
            focusedLeadingIconColor = scheme.primary,
            unfocusedLeadingIconColor = scheme.primary
        )
    }

    @Composable
    fun itemColors(isSelected: Boolean): MenuItemColors {
        val scheme = MaterialTheme.colorScheme
        return MenuDefaults.itemColors(
            textColor = if (isSelected) scheme.primary else scheme.onSurface,
            leadingIconColor = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
            trailingIconColor = if (isSelected) scheme.primary else scheme.onSurfaceVariant
        )
    }

    @Composable
    fun itemModifier(isSelected: Boolean): Modifier {
        val scheme = MaterialTheme.colorScheme
        return Modifier
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(ItemShape)
            .background(
                if (isSelected) scheme.primaryContainer.copy(alpha = 0.6f)
                else Color.Transparent
            )
    }
}
