package vn.edu.uit.nearby.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun NearbyTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NearbyLightColorScheme,
        typography = NearbyTypography,
        shapes = NearbyShapes,
        content = content
    )
}
