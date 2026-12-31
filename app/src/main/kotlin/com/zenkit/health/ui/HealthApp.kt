package com.zenkit.health.ui

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zenkit.health.R
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.screen.HistoryScreen
import com.zenkit.health.ui.screen.HomeScreen
import com.zenkit.health.ui.screen.SettingsScreen
import com.zenkit.health.ui.screen.StatsScreen
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape
import com.zenkit.health.ui.theme.HealthTheme
import com.zenkit.health.widget.HealthWidgetProvider
import kotlinx.coroutines.delay

enum class HealthTab(val titleRes: Int, val glyph: HealthGlyph) {
    TODAY(R.string.tab_today, HealthGlyph.STEPS),
    STATS(R.string.tab_stats, HealthGlyph.CHART),
    HISTORY(R.string.tab_history, HealthGlyph.HISTORY),
    SETTINGS(R.string.tab_settings, HealthGlyph.SETTINGS),
}

/** 应用根 Composable：解析深浅色主题后进入主内容。 */
@Composable
fun HealthApp(
    viewModel: HealthViewModel,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    openTodaySignal: Int = 0,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val reduceMotion = rememberReduceMotion()
    HealthTheme(darkTheme = darkTheme, reduceMotion = reduceMotion) {
        HealthContent(
            viewModel = viewModel,
            state = state,
            darkTheme = darkTheme,
            onRequestPermission = onRequestPermission,
            onOpenSystemSettings = onOpenSystemSettings,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            openTodaySignal = openTodaySignal,
        )
    }
}

@Composable
private fun HealthContent(
    viewModel: HealthViewModel,
    state: HealthUiState,
    darkTheme: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    openTodaySignal: Int,
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedTab = HealthTab.entries[selectedIndex]
    val palette = HealthDesign.palette
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val view = LocalView.current

    // 状态栏 / 导航栏图标随浅色或深色主题切换。
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // 每 30 秒校准一次“今天”，跨零点后自动切换日期。
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            viewModel.refreshToday()
        }
    }

    // 小组件点击打开今日页：每次请求递增信号，切换回今日 Tab。
    LaunchedEffect(openTodaySignal) {
        if (openTodaySignal > 0) selectedIndex = HealthTab.TODAY.ordinal
    }

    // 步数或设置（目标、身高体重、单位制等）变化时刷新桌面小组件（没有放置小组件时静默忽略）。
    val appContext = context.applicationContext
    LaunchedEffect(state.days, state.settings) {
        if (state.loaded) HealthWidgetProvider.requestUpdate(appContext)
    }

    // 一次性提示 -> 底部 Snackbar（位于悬浮导航上方）。
    val message = state.message
    val messageId = state.messageId
    LaunchedEffect(messageId) {
        if (message == null) return@LaunchedEffect
        viewModel.dismissMessage(messageId)
        snackbarHostState.showSnackbar(
            message = context.getString(message.textRes()),
            duration = SnackbarDuration.Short,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(HealthMotion.enterTween()) + slideInVertically(HealthMotion.enterTween()) { it / 22 }) togetherWith
                        fadeOut(HealthMotion.fastTween())
                },
                label = "healthTabContent",
            ) { tab ->
                when (tab) {
                    HealthTab.TODAY -> HomeScreen(
                        state = state,
                        onRequestPermission = onRequestPermission,
                        onOpenSystemSettings = onOpenSystemSettings,
                        onRetrySensor = viewModel::retrySensor,
                        onSelectTarget = { viewModel.setTargetSteps(it) },
                        onOpenSettings = { selectedIndex = HealthTab.SETTINGS.ordinal },
                    )

                    HealthTab.STATS -> StatsScreen(state = state)

                    HealthTab.HISTORY -> HistoryScreen(state = state)

                    HealthTab.SETTINGS -> SettingsScreen(
                        state = state,
                        onTargetSave = { viewModel.setTargetSteps(it) },
                        onBodySave = { height, weight -> viewModel.setBodyMetrics(height, weight) },
                        onThemeModeChange = viewModel::setThemeMode,
                        onUnitSystemChange = viewModel::setUnitSystem,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                    )
                }
            }
        }

        FloatingCapsuleNav(
            selected = selectedTab,
            onSelected = { selectedIndex = it.ordinal },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 92.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = HealthPillShape,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }
    }
}

/** 底部悬浮胶囊导航：选中项主色填充 + 图标轻微放大 + 按压回弹与触感反馈。 */
@Composable
private fun FloatingCapsuleNav(
    selected: HealthTab,
    onSelected: (HealthTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = HealthDesign.palette
    val haptics = rememberHealthHaptics()

    Surface(
        modifier = modifier,
        shape = HealthPillShape,
        color = palette.navContainer,
        contentColor = colors.onSurface,
        shadowElevation = if (palette.isDark) 0.dp else 10.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, palette.navBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HealthTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val interaction = remember(tab) { MutableInteractionSource() }
                val scale = rememberPressedScale(interaction, pressedScale = 0.9f)
                val container by animateColorAsState(
                    targetValue = if (isSelected) palette.navSelectedContainer else Color.Transparent,
                    animationSpec = HealthMotion.mediumTween(),
                    label = "navContainer",
                )
                val content by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else palette.mutedText,
                    animationSpec = HealthMotion.mediumTween(),
                    label = "navContent",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = HealthMotion.spatialSpring(dampingRatio = 0.6f, stiffness = 520f),
                    label = "navIconScale",
                )
                Column(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(HealthPillShape)
                        .background(container)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.2f)),
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptics(HealthHaptic.TICK)
                                    onSelected(tab)
                                }
                            },
                        )
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HealthIcon(
                        glyph = tab.glyph,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        tint = content,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(tab.titleRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = content,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
