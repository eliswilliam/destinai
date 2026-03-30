package br.com.destinai.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DestinaiBlue = Color(0xFF185FA5)
val DestinaiBlueDark = Color(0xFF0F4A82)
val DestinaiBlueLight = Color(0xFFDCEBFA)
val DestinaiBlueSurface = Color(0xFFE6F1FB)
val DestinaiBlueText = Color(0xFF0C447C)
val DestinaiSkyBlue = Color(0xFF378ADD)

val DestinaiEmerald = Color(0xFF0F6E56)
val DestinaiEmeraldSurface = Color(0xFFE1F5EE)
val DestinaiEmeraldText = Color(0xFF085041)

val DestinaiAmber = Color(0xFF9A6700)
val DestinaiBackground = Color(0xFFF6F8FB)
val DestinaiSurface = Color(0xFFFFFFFF)
val DestinaiBorder = Color(0xFFDDE3EC)
val DestinaiTrackGray = Color(0xFFE6EAF0)
val DestinaiHandleGray = Color(0xFFB8C2D0)
val DestinaiTextPrimary = Color(0xFF0F1B2D)
val DestinaiTextSecondary = Color(0xFF4A5668)

private val LightColors = lightColorScheme(
    primary = DestinaiBlue,
    onPrimary = Color.White,
    primaryContainer = DestinaiBlueSurface,
    onPrimaryContainer = DestinaiBlueText,
    secondary = DestinaiEmerald,
    onSecondary = Color.White,
    secondaryContainer = DestinaiEmeraldSurface,
    onSecondaryContainer = DestinaiEmeraldText,
    tertiary = DestinaiSkyBlue,
    background = DestinaiBackground,
    onBackground = DestinaiTextPrimary,
    surface = DestinaiSurface,
    onSurface = DestinaiTextPrimary,
    surfaceVariant = DestinaiBlueSurface,
    onSurfaceVariant = DestinaiTextSecondary,
    outline = DestinaiBorder
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AB8F5),
    onPrimary = Color(0xFF06294D),
    primaryContainer = DestinaiBlueDark,
    onPrimaryContainer = DestinaiBlueLight,
    secondary = Color(0xFF4FD1AE),
    onSecondary = Color(0xFF04382A),
    secondaryContainer = Color(0xFF0A5240),
    onSecondaryContainer = DestinaiEmeraldSurface,
    tertiary = DestinaiSkyBlue,
    background = Color(0xFF0B1320),
    onBackground = Color(0xFFEAF0F8),
    surface = Color(0xFF141F30),
    onSurface = Color(0xFFEAF0F8),
    surfaceVariant = Color(0xFF1D2C42),
    onSurfaceVariant = Color(0xFFA9B7C9),
    outline = Color(0xFF2B3B54)
)

val DestinaiTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun DestinaiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DestinaiTypography,
        content = content
    )
}
