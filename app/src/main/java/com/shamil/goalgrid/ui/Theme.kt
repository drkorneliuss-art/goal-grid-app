package com.shamil.goalgrid.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFFC62828), onPrimary = Color.White, primaryContainer = Color(0xFFFFDAD6), onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF5C6BC0), secondaryContainer = Color(0xFFE0E3FF),
    background = Color(0xFFFFFBFA), surface = Color(0xFFFFFBFA), surfaceVariant = Color(0xFFF3EDEC),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4AB), onPrimary = Color(0xFF690005), primaryContainer = Color(0xFF93000A), onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFBAC3FF), secondaryContainer = Color(0xFF3A4378),
    background = Color(0xFF141212), surface = Color(0xFF141212), surfaceVariant = Color(0xFF2B2726),
)

@Composable
fun isDark(theme: Int): Boolean = when (theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

@Composable
fun GoalGridTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
