package com.razor.keyboard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.razor.keyboard.data.ThemeOption

private val AmoledColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF003840),
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricViolet,
    background = AmoledBlack,
    surface = AmoledBlack,
    surfaceVariant = AmoledKeyBorder,
    surfaceContainer = AmoledBlack,
    surfaceContainerHigh = AmoledKeyBase,
    surfaceContainerHighest = Color(0xFF1E1E24),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB0B0C0)
)

private val CyberNeonColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF00404D),
    secondary = NeonPink,
    background = Color(0xFF07070D),
    surface = Color(0xFF0A0A14),
    surfaceVariant = Color(0xFF1A1A2E),
    surfaceContainer = Color(0xFF0D0E1C),
    surfaceContainerHigh = Color(0xFF15162B),
    surfaceContainerHighest = Color(0xFF222442),
    onSurface = Color(0xFFE0F7FA),
    onSurfaceVariant = Color(0xFF80DEEA)
)

private val CleanLightColorScheme = lightColorScheme(
    primary = Color(0xFF3355EE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE2FF),
    onPrimaryContainer = Color(0xFF001550),
    secondary = Color(0xFF535F70),
    background = LightBackground,
    surface = LightBackground,
    surfaceVariant = LightKeyVariant,
    surfaceContainer = Color(0xFFEBEFF6),
    surfaceContainerHigh = LightKeyBase,
    surfaceContainerHighest = Color(0xFFD6DBE4),
    onSurface = Color(0xFF191C20),
    onSurfaceVariant = Color(0xFF44474F)
)

private val DeepDarkColorScheme = darkColorScheme(
    primary = Purple80,
    onPrimary = DeepCharcoal,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = DeepCharcoal,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF333644),
    onSurface = Color(0xFFE2E2E9),
    onSurfaceVariant = Color(0xFFC4C6D0)
)

private val RoseGoldColorScheme = darkColorScheme(
    primary = Color(0xFFE0A9A8),
    onPrimary = Color(0xFF421213),
    primaryContainer = Color(0xFF5B2929),
    onPrimaryContainer = Color(0xFFFFDADA),
    secondary = Color(0xFFE7B8B8),
    background = Color(0xFF1C1212),
    surface = Color(0xFF221616),
    surfaceVariant = Color(0xFF382929),
    surfaceContainer = Color(0xFF251919),
    surfaceContainerHigh = Color(0xFF312222),
    surfaceContainerHighest = Color(0xFF483535),
    onSurface = Color(0xFFF4ECEC),
    onSurfaceVariant = Color(0xFFD8C2C2)
)

private val LiquidFrostColorScheme = darkColorScheme(
    primary = Color(0xFF64D2FF), // Arctic Cyan
    onPrimary = Color(0xFF00354A),
    primaryContainer = Color(0xFF004D68),
    onPrimaryContainer = Color(0xFFBEE9FF),
    secondary = Color(0xFF8AD2EB), // Glacier Ice Blue
    background = Color(0xFF0A141D), // Deep Arctic Night
    surface = Color(0xFF0D1B26), // Frosted Deep Blue
    surfaceVariant = Color(0xFF1E3547), // Ice Frost Overlay
    surfaceContainer = Color(0xFF0F1E2B),
    surfaceContainerHigh = Color(0xFF182D3E), // Frosted Glass Key Base
    surfaceContainerHighest = Color(0xFF233E54), // Frosted Glass Highlight
    onSurface = Color(0xFFF0F8FF), // Crisp Snow White
    onSurfaceVariant = Color(0xFFB0CEDB) // Translucent Frost Silver
)

@Composable
fun KillaKeyboardTheme(
    themeOption: ThemeOption = ThemeOption.MATERIAL_YOU,
    themePreset: String = "MATERIAL_YOU",
    customPrimaryColor: Long = 0xFF64D2FF,
    customBackgroundColor: Long = 0xFF0D1B26L,
    customKeyColor: Long = 0xFF182D3EL,
    customFontColor: Long = 0xFFF0F8FFL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme: ColorScheme = when (themePreset) {
        "MIDNIGHT_OLED" -> AmoledColorScheme
        "CYBER_NEON" -> CyberNeonColorScheme
        "ROSE_GOLD" -> RoseGoldColorScheme
        "LIQUID_FROST" -> LiquidFrostColorScheme
        "LIGHT" -> CleanLightColorScheme
        "DARK" -> DeepDarkColorScheme
        "DYNAMIC", "MATERIAL_YOU" -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } catch (_: Exception) {
                    if (darkTheme) DeepDarkColorScheme else CleanLightColorScheme
                }
            } else {
                if (darkTheme) DeepDarkColorScheme else CleanLightColorScheme
            }
        }
        "CUSTOM" -> {
            val customPrimary = Color(customPrimaryColor)
            val customBg = Color(customBackgroundColor)
            val customKey = Color(customKeyColor)
            val customFont = Color(customFontColor)
            darkColorScheme(
                primary = customPrimary,
                onPrimary = if (customPrimary == Color.White) Color.Black else Color.White,
                primaryContainer = customPrimary.copy(alpha = 0.35f),
                onPrimaryContainer = customPrimary,
                secondary = customPrimary,
                background = customBg,
                surface = customBg,
                surfaceVariant = customKey.copy(alpha = 0.85f),
                surfaceContainer = customBg,
                surfaceContainerHigh = customKey,
                surfaceContainerHighest = customKey.copy(alpha = 0.9f),
                onSurface = customFont,
                onSurfaceVariant = customFont.copy(alpha = 0.75f)
            )
        }
        else -> {
            when (themeOption) {
                ThemeOption.AMOLED -> AmoledColorScheme
                ThemeOption.CYBER_NEON -> CyberNeonColorScheme
                ThemeOption.LIQUID_FROST -> LiquidFrostColorScheme
                ThemeOption.LIGHT -> CleanLightColorScheme
                ThemeOption.DARK -> DeepDarkColorScheme
                ThemeOption.DYNAMIC, ThemeOption.MATERIAL_YOU -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        try {
                            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                        } catch (_: Exception) {
                            if (darkTheme) DeepDarkColorScheme else CleanLightColorScheme
                        }
                    } else {
                        if (darkTheme) DeepDarkColorScheme else CleanLightColorScheme
                    }
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Backward compatibility alias
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    KillaKeyboardTheme(
        themeOption = if (dynamicColor) ThemeOption.MATERIAL_YOU else (if (darkTheme) ThemeOption.DARK else ThemeOption.LIGHT),
        darkTheme = darkTheme,
        content = content
    )
}
