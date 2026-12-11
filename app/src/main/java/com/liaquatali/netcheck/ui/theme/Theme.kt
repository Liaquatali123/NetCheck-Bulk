package com.liaquatali.netcheck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Scheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF43D5F4),
    secondary = androidx.compose.ui.graphics.Color(0xFF9C8BFF),
    background = androidx.compose.ui.graphics.Color(0xFF081321),
    surface = androidx.compose.ui.graphics.Color(0xFF14263B)
)

@Composable
fun NetCheckTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
