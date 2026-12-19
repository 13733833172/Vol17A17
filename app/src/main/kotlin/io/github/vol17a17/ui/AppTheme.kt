package io.github.vol17a17.ui

import androidx.compose.runtime.Composable

/**
 * Android 17 dynamic-color theme. Implementation is in A17DynamicColors.kt and uses
 * the platform's already-resolved system_* colors when the dynamic-color option is on.
 */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    A17AppTheme(content)
}
