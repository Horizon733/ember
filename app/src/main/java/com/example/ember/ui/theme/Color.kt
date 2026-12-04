package com.example.ember.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * "Quiet Earth" palette, in a light and a dark version.
 *
 * Screens keep using the short names (Paper, Ink, Clay…). Each name reads the palette of the
 * current theme, so dark mode needed no changes in the screens themselves.
 */
@Immutable
data class EmberColors(
    val paper: Color,            // page background
    val oat: Color,              // cards, settings groups
    val clay: Color,             // accent: buttons, highlights
    val sage: Color,
    val ink: Color,              // main text
    val taupe: Color,            // secondary text, icons
    val outlineVariant: Color,
    val sageContainer: Color,
    val reflectionCardBg: Color,
    val darkSageText: Color,
    val darkInkText: Color,      // body text on cards
    val warmCard: Color,         // reflection / hint cards
    val danger: Color            // "Delete" actions
)

val LightEmberColors = EmberColors(
    paper = Color(0xFFFAF6EF),
    oat = Color(0xFFE8DCC8),
    clay = Color(0xFFC97B5A),
    sage = Color(0xFF8A9A7B),
    ink = Color(0xFF403831),
    taupe = Color(0xFFA8957C),
    outlineVariant = Color(0xFFD9C2B9),
    sageContainer = Color(0xFFD7E8C5),
    reflectionCardBg = Color(0xFFF9EBE1),
    darkSageText = Color(0xFF5A694D),
    darkInkText = Color(0xFF53433D),
    warmCard = Color(0xFFF4E6DB),
    danger = Color(0xFFB85C5C)
)

val DarkEmberColors = EmberColors(
    paper = Color(0xFF1C1916),
    oat = Color(0xFF2C2722),
    clay = Color(0xFFD98B69),
    sage = Color(0xFF9DAE8D),
    ink = Color(0xFFEDE6DC),
    taupe = Color(0xFFA8957C),
    outlineVariant = Color(0xFF4A3F38),
    sageContainer = Color(0xFF2F3B27),
    reflectionCardBg = Color(0xFF2A221D),
    darkSageText = Color(0xFFBFD3AE),
    darkInkText = Color(0xFFD9CCC1),
    warmCard = Color(0xFF33271F),
    danger = Color(0xFFE08A8A)
)

val LocalEmberColors = staticCompositionLocalOf { LightEmberColors }

val Paper: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.paper
val Oat: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.oat
val Clay: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.clay
val Sage: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.sage
val Ink: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.ink
val Taupe: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.taupe

// Specific tokens
val OutlineVariant: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.outlineVariant
val SageContainer: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.sageContainer
val ReflectionCardBg: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.reflectionCardBg
val DarkSageText: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.darkSageText
val DarkInkText: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.darkInkText
val WarmCard: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.warmCard
val Danger: Color @Composable @ReadOnlyComposable get() = LocalEmberColors.current.danger
