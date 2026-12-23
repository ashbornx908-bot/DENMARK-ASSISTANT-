package com.denmark.assistant.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    secondary = Color(0xFF4F46E5),
    tertiary = Color(0xFF10B981),
    background = Color(0xFF07090F),
    surface = Color(0xFF101522),
    surfaceVariant = Color(0xFF161D2E),
    error = Color(0xFFEF4444),
    onPrimary = Color(0xFF07090F),
    onSecondary = Color(0xFFFFFFFF),
    onBackground = Color(0xFFE8ECF4),
    onSurface = Color(0xFFC4CBD8),
    onError = Color(0xFFFFFFFF),
    outline = Color(0xFF2A3446),
    outlineVariant = Color(0xFF1A2236),
    scrim = Color(0x80000000),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF00B8D4),
    secondary = Color(0xFF4338CA),
    tertiary = Color(0xFF059669),
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F5F9),
    error = Color(0xFFDC2626),
    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF1E293B),
    onError = Color(0xFFFFFFFF),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1),
    scrim = Color(0x80000000),
)

@Composable
fun DenmarkColors(isDark: Boolean = true) = if (isDark) DarkColorScheme else LightColorScheme