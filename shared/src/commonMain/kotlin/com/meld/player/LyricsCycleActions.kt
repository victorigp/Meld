package com.meld.player

import androidx.compose.runtime.staticCompositionLocalOf

data class LyricsCycleActions(
    val onNextLyrics: () -> Unit,
    val onResetLyrics: () -> Unit,
    val isLoading: Boolean = false,
)

val LocalLyricsCycleActions = staticCompositionLocalOf<LyricsCycleActions?> { null }
