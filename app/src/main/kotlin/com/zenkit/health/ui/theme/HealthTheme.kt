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
import com.zenkit.health.ui.LocalReduceMotion

/** ColorOS 风格圆角体系：胶囊 / 24dp 卡片 / 20dp 行 / 16dp 小控件 / 10dp 小磁贴。 */
val HealthCardShape = RoundedCornerShape(24.dp)
val HealthLargeShape = RoundedCornerShape(28.dp)
val HealthRowShape = RoundedCornerShape(20.dp)
val HealthSmallShape = RoundedCornerShape(16.dp)
val HealthTileShape = RoundedCornerShape(10.dp)
val HealthPillShape = RoundedCornerShape(percent = 50)

/**
 * Material 3 色板之外的健康计步语义色：
 * 浅色底 #E3E4E6 + 纯白卡片、深色底 #1E1E20 + #2A2A2D 卡片，配发丝描边与 tonal 层次。
 */
@Immutable
data class HealthPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val card: Color,
    val cardBorder: Color,
    val selectedBorder: Color,
    val surfaceAlt: Color,
    val surfaceHigh: Color,
    val mutedText: Color,
    val divider: Color,
    val hairline: Color,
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
    val accentSoft: Color,
    val onAccentSoft: Color,
    val successContainer: Color,
    val successContent: Color,
    val warningContainer: Color,
    val warningContent: Color,
    val danger: Color,
    val dangerSoft: Color,
    val distanceTint: Color,
    val distanceContainer: Color,
    val calorieTint: Color,
    val calorieContainer: Color,
    val placeholder: Color,
    val highlight: Color,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F9D6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCF5EA),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0E8FA8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDF4F8),
    onSecondaryContainer = Color(0xFF06343D),
    tertiary = Color(0xFF3D8F4E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9F2DC),
    onTertiaryContainer = Color(0xFF0C3314),
    background = Color(0xFFE3E4E6),
    onBackground = Color(0xFF1D1D1D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1D1D),
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF73757A),
    surfaceTint = Color.Transparent,
    outline = Color(0xFFD6D7DA),
    outlineVariant = Color(0xFFE9EAEC),
    error = Color(0xFFD9483F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFECEA),
    onErrorContainer = Color(0xFF8C1D18),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2B2B2E),
    inverseOnSurface = Color(0xFFF2F2F2),
    inversePrimary = Color(0xFF6FE0B5),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD5D6D9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8F9),
    surfaceContainer = Color(0xFFF0F1F3),
    surfaceContainerHigh = Color(0xFFEAEBED),
    surfaceContainerHighest = Color(0xFFE3E4E6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4ADE9B),
    onPrimary = Color(0xFF052E20),
    primaryContainer = Color(0xFF16382B),
    onPrimaryContainer = Color(0xFFB8F5D8),
    secondary = Color(0xFF5FD4E8),
    onSecondary = Color(0xFF052E38),
    secondaryContainer = Color(0xFF123039),
    onSecondaryContainer = Color(0xFFC2F1FA),
    tertiary = Color(0xFF6FE0B5),
    onTertiary = Color(0xFF05301B),
    tertiaryContainer = Color(0xFF1B3A29),
    onTertiaryContainer = Color(0xFFC8EED6),
    background = Color(0xFF1E1E20),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF2A2A2D),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF343438),
    onSurfaceVariant = Color(0xFFA0A0A4),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF47474D),
    outlineVariant = Color(0xFF3A3A3E),
    error = Color(0xFFFF6B61),
    onError = Color(0xFF3A0A0A),
    errorContainer = Color(0xFF3D2523),
    onErrorContainer = Color(0xFFFFDAD7),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6E6E8),
    inverseOnSurface = Color(0xFF2A2A2D),
    inversePrimary = Color(0xFF0F9D6B),
    surfaceBright = Color(0xFF3A3A3E),
    surfaceDim = Color(0xFF18181A),
    surfaceContainerLowest = Color(0xFF161618),
    surfaceContainerLow = Color(0xFF222225),
    surfaceContainer = Color(0xFF2A2A2D),
    surfaceContainerHigh = Color(0xFF313135),
    surfaceContainerHighest = Color(0xFF3A3A3E),
)

private val LightPalette = HealthPalette(
    isDark = false,
    background = Color(0xFFE3E4E6),
    backgroundTop = Color(0xFFE3E4E6),
    backgroundBottom = Color(0xFFE3E4E6),
    card = Color(0xFFFFFFFF),
    cardBorder = Color(0x12000000),
    selectedBorder = Color(0x380F9D6B),
    surfaceAlt = Color(0xFFF0F1F3),
    surfaceHigh = Color(0xFFFFFFFF),
    mutedText = Color(0xFF73757A),
    divider = Color(0x0F000000),
    hairline = Color(0x12000000),
    track = Color(0xFFE6E7EA),
    innerTile = Color(0xFFF0F1F3),
    navContainer = Color(0xFFFFFFFF),
    navBorder = Color(0x12000000),
    navSelectedContainer = Color(0x1F0F9D6B),
    navShadow = Color(0x1F000000),
    ringTrack = Color(0xFFE1E5E3),
    ringStart = Color(0xFF34D399),
    ringEnd = Color(0xFF0EA5A4),
    goalStart = Color(0xFFFBBF24),
    goalEnd = Color(0xFFF97316),
    ringGlow = Color(0x3D0F9D6B),
    goalGlow = Color(0x40F59E0B),
    goalContainer = Color(0xFFFEF3C7),
    goalContent = Color(0xFF92400E),
    accentSoft = Color(0xFFDCF5EA),
    onAccentSoft = Color(0xFF075B41),
    successContainer = Color(0xFFDCF5EA),
    successContent = Color(0xFF075B41),
    warningContainer = Color(0xFFFFF2DF),
    warningContent = Color(0xFF8A5300),
    danger = Color(0xFFD9483F),
    dangerSoft = Color(0xFFFFECEA),
    distanceTint = Color(0xFF0E8FA8),
    distanceContainer = Color(0xFFDDF4F8),
    calorieTint = Color(0xFFD97706),
    calorieContainer = Color(0xFFFEF0D8),
    placeholder = Color(0xFFD9DADD),
    highlight = Color(0xFFECEDEF),
)

private val DarkPalette = HealthPalette(
    isDark = true,
    background = Color(0xFF1E1E20),
    backgroundTop = Color(0xFF1E1E20),
    backgroundBottom = Color(0xFF1E1E20),
    card = Color(0xFF2A2A2D),
    cardBorder = Color(0x1AFFFFFF),
    selectedBorder = Color(0x4D4ADE9B),
    surfaceAlt = Color(0xFF343438),
    surfaceHigh = Color(0xFF313135),
    mutedText = Color(0xFFA0A0A4),
    divider = Color(0x14FFFFFF),
    hairline = Color(0x1AFFFFFF),
    track = Color(0xFF3A3A3E),
    innerTile = Color(0xFF343438),
    navContainer = Color(0xFF2A2A2D),
    navBorder = Color(0x1AFFFFFF),
    navSelectedContainer = Color(0x334ADE9B),
    navShadow = Color(0x00000000),
    ringTrack = Color(0xFF3A3A3E),
    ringStart = Color(0xFF34D399),
    ringEnd = Color(0xFF22D3EE),
    goalStart = Color(0xFFFBBF24),
    goalEnd = Color(0xFFFB923C),
    ringGlow = Color(0x554ADE9B),
    goalGlow = Color(0x55F59E0B),
    goalContainer = Color(0xFF3D2C12),
    goalContent = Color(0xFFFCD9A0),
    accentSoft = Color(0xFF16382B),
    onAccentSoft = Color(0xFF8DF0C2),
    successContainer = Color(0xFF16382B),
    successContent = Color(0xFF8DF0C2),
    warningContainer = Color(0xFF3D2E17),
    warningContent = Color(0xFFFFD79A),
    danger = Color(0xFFFF6B61),
    dangerSoft = Color(0xFF3D2523),
    distanceTint = Color(0xFF5FD4E8),
    distanceContainer = Color(0xFF11343C),
    calorieTint = Color(0xFFFBBF24),
    calorieContainer = Color(0xFF3A2C12),
    placeholder = Color(0xFF343438),
    highlight = Color(0xFF44444A),
)

/** 字体层级：30sp 大标题到 11sp 标签，关键数字使用等宽数字（tnum）。 */
private val HealthTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
)

private val HealthShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = HealthRowShape,
    large = HealthCardShape,
    extraLarge = HealthLargeShape,
)

/** 应用主题：ColorOS 中性灰底 + 大圆角白卡片 + 健康绿主色，深色模式同源切换；[reduceMotion] 下发减弱动画开关。 */
@Composable
fun HealthTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(
        LocalHealthPalette provides palette,
        LocalReduceMotion provides reduceMotion,
    ) {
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
