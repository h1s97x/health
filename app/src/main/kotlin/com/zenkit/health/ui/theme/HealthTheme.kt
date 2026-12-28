package com.zenkit.health.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 与 clock / flashlight 一致的 ZenKit 大圆角体系。 */
val HealthCardShape = RoundedCornerShape(24.dp)
val HealthLargeShape = RoundedCornerShape(30.dp)
val HealthSmallShape = RoundedCornerShape(16.dp)
val HealthPillShape = RoundedCornerShape(percent = 50)

/** Material 3 色板之外的健康计步语义色：渐变背景、环形进度、导航胶囊、提示色。 */
@Immutable
data class HealthPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val divider: Color,
    val track: Color,
    val innerTile: Color,
    val navContainer: Color,
    val navBorder: Color,
    val navSelectedContainer: Color,
    val navShadow: Color,
    val ringTrack: Color,
    val ringStart: Color,
    val ringEnd: Color,
    val goalStart: Color,
    val goalEnd: Color,
    val ringGlow: Color,
    val goalGlow: Color,
    val goalContainer: Color,
    val goalContent: Color,
    val successContainer: Color,
    val successContent: Color,
    val warningContainer: Color,
    val warningContent: Color,
    val distanceTint: Color,
    val distanceContainer: Color,
    val calorieTint: Color,
    val calorieContainer: Color,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F9D6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCF5EA),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0E8FA8),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F7F5),
    onBackground = Color(0xFF10201A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF13231C),
    surfaceVariant = Color(0xFFEEF4F1),
    onSurfaceVariant = Color(0xFF5D7269),
    outline = Color(0xFFD7E2DC),
    outlineVariant = Color(0xFFE8F0EC),
    error = Color(0xFFD94A4A),
    onError = Color(0xFFFFFFFF),
    surfaceTint = Color(0xFF0F9D6B),
    inverseSurface = Color(0xFF20332B),
    inverseOnSurface = Color(0xFFF0F7F3),
    inversePrimary = Color(0xFF6FE0B5),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE3ECE8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FBF9),
    surfaceContainer = Color(0xFFF2F7F4),
    surfaceContainerHigh = Color(0xFFEBF2EE),
    surfaceContainerHighest = Color(0xFFE4EDE8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4ADE9B),
    onPrimary = Color(0xFF052E20),
    primaryContainer = Color(0xFF133D2D),
    onPrimaryContainer = Color(0xFFB8F5D8),
    secondary = Color(0xFF5FD4E8),
    onSecondary = Color(0xFF052E38),
    background = Color(0xFF0B1310),
    onBackground = Color(0xFFEAF5EF),
    surface = Color(0xFF14201B),
    onSurface = Color(0xFFEAF5EF),
    surfaceVariant = Color(0xFF1C2B25),
    onSurfaceVariant = Color(0xFF9DB5AA),
    outline = Color(0xFF2D4038),
    outlineVariant = Color(0xFF22332B),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF3A0A0A),
    surfaceTint = Color(0xFF4ADE9B),
    inverseSurface = Color(0xFFE4EDE8),
    inverseOnSurface = Color(0xFF14201B),
    inversePrimary = Color(0xFF0F9D6B),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF24342D),
    surfaceDim = Color(0xFF080F0C),
    surfaceContainerLowest = Color(0xFF070C0A),
    surfaceContainerLow = Color(0xFF101A16),
    surfaceContainer = Color(0xFF14201B),
    surfaceContainerHigh = Color(0xFF1A2822),
    surfaceContainerHighest = Color(0xFF21322B),
)

private val LightPalette = HealthPalette(
    isDark = false,
    backgroundTop = Color(0xFFF7FAF8),
    backgroundBottom = Color(0xFFE8F1ED),
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0x0F0B2A1E),
    mutedText = Color(0xFF66796F),
    divider = Color(0xFFEDF3F0),
    track = Color(0x140B2A1E),
    innerTile = Color(0xFFF1F6F3),
    navContainer = Color(0xFFFFFFFF),
    navBorder = Color(0x120B2A1E),
    navSelectedContainer = Color(0x1F0F9D6B),
    navShadow = Color(0x1A0B2A1E),
    ringTrack = Color(0xFFE1ECE6),
    ringStart = Color(0xFF34D399),
    ringEnd = Color(0xFF0EA5A4),
    goalStart = Color(0xFFFBBF24),
    goalEnd = Color(0xFFF97316),
    ringGlow = Color(0x3D0F9D6B),
    goalGlow = Color(0x40F59E0B),
    goalContainer = Color(0xFFFEF3C7),
    goalContent = Color(0xFF92400E),
    successContainer = Color(0xFFDCF5EA),
    successContent = Color(0xFF085E42),
    warningContainer = Color(0xFFFFF4DF),
    warningContent = Color(0xFF8A5300),
    distanceTint = Color(0xFF0E8FA8),
    distanceContainer = Color(0xFFDDF4F8),
    calorieTint = Color(0xFFD97706),
    calorieContainer = Color(0xFFFEF0D8),
)

private val DarkPalette = HealthPalette(
    isDark = true,
    backgroundTop = Color(0xFF0E1713),
    backgroundBottom = Color(0xFF070C0A),
    card = Color(0xFF14201B),
    cardBorder = Color(0xFF24352E),
    mutedText = Color(0xFF92A99F),
    divider = Color(0xFF1E2D27),
    track = Color(0x24FFFFFF),
    innerTile = Color(0xFF1B2A24),
    navContainer = Color(0xFF16231D),
    navBorder = Color(0xFF263830),
    navSelectedContainer = Color(0x334ADE9B),
    navShadow = Color(0x00000000),
    ringTrack = Color(0xFF234036),
    ringStart = Color(0xFF34D399),
    ringEnd = Color(0xFF22D3EE),
    goalStart = Color(0xFFFBBF24),
    goalEnd = Color(0xFFFB923C),
    ringGlow = Color(0x554ADE9B),
    goalGlow = Color(0x55F59E0B),
    goalContainer = Color(0xFF3D2C12),
    goalContent = Color(0xFFFCD9A0),
    successContainer = Color(0xFF123A2B),
    successContent = Color(0xFF8DF0C2),
    warningContainer = Color(0xFF3A2C14),
    warningContent = Color(0xFFFFD79A),
    distanceTint = Color(0xFF5FD4E8),
    distanceContainer = Color(0xFF11343C),
    calorieTint = Color(0xFFFBBF24),
    calorieContainer = Color(0xFF3A2C12),
)

private val HealthTypography = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
)

private val HealthShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = HealthCardShape,
    extraLarge = HealthLargeShape,
)

/** 应用主题：清新薄荷绿底色 + 大圆角卡片 + 绿色主色，深色模式同源切换。 */
@Composable
fun HealthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalHealthPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = HealthShapes,
            typography = HealthTypography,
            content = content,
        )
    }
}

val LocalHealthPalette = staticCompositionLocalOf { LightPalette }

/** 扩展色入口：`HealthDesign.palette.ringStart`。 */
object HealthDesign {
    val palette: HealthPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalHealthPalette.current
}
