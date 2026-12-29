package cat.narezany.patcher.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import cat.narezany.patcher.Strings
import cat.narezany.patcher.data.Prefs

val LocalWords = staticCompositionLocalOf { Strings.of("en") }

// RadonTok blue, for phones with no palette of their own to offer.
private val Light = lightColorScheme(
    primary = Color(0xFF00668C), onPrimary = Color.White,
    primaryContainer = Color(0xFFBDEAFF), onPrimaryContainer = Color(0xFF001F2D),
    secondary = Color(0xFF4D616D), secondaryContainer = Color(0xFFCFE6F5), onSecondaryContainer = Color(0xFF091E2A),
    tertiary = Color(0xFF3E6374), tertiaryContainer = Color(0xFFC2E8FC),
    background = Color(0xFFF5FAFF), surface = Color(0xFFF5FAFF),
    surfaceVariant = Color(0xFFDBE5ED), onSurfaceVariant = Color(0xFF404950),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEFF5FA),
    surfaceContainer = Color(0xFFE9EFF5), surfaceContainerHigh = Color(0xFFE4EAF0),
    surfaceContainerHighest = Color(0xFFDEE4EB),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF38BFF8), onPrimary = Color(0xFF002F44),
    primaryContainer = Color(0xFF004D6B), onPrimaryContainer = Color(0xFFBDEAFF),
    secondary = Color(0xFFB3CBDD), secondaryContainer = Color(0xFF354B59), onSecondaryContainer = Color(0xFFCFE6F5),
    tertiary = Color(0xFFA6CCE0), tertiaryContainer = Color(0xFF254B5B),
    background = Color(0xFF0F172A), surface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFF404950), onSurfaceVariant = Color(0xFFBFC9D1),
    surfaceContainerLowest = Color(0xFF090F1D), surfaceContainerLow = Color(0xFF172033),
    surfaceContainer = Color(0xFF1E293B), surfaceContainerHigh = Color(0xFF253249),
    surfaceContainerHighest = Color(0xFF303E55),
)

@Composable
fun PatcherTheme(prefs: Prefs.Now, content: @Composable () -> Unit) {
    val dark = when (prefs.theme) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colours = when {
        prefs.dynamic && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = colours, content = content)
}
