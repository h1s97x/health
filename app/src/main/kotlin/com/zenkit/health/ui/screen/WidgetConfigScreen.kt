package com.zenkit.health.ui.screen

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.zenkit.health.R
import com.zenkit.health.domain.HealthRules
import com.zenkit.health.ui.components.GoalChip
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.PrimaryButton
import com.zenkit.health.ui.components.SecondaryButton
import com.zenkit.health.ui.components.SectionLabel
import com.zenkit.health.ui.components.SegmentedControl
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthSmallShape
import com.zenkit.health.widget.WidgetBackground
import com.zenkit.health.widget.WidgetConfig
import com.zenkit.health.widget.WidgetFontSize

private fun WidgetBackground.labelRes(): Int = when (this) {
    WidgetBackground.SYSTEM -> R.string.theme_system
    WidgetBackground.LIGHT -> R.string.theme_light
    WidgetBackground.DARK -> R.string.theme_dark
}

private fun WidgetFontSize.labelRes(): Int = when (this) {
    WidgetFontSize.SMALL -> R.string.widget_config_font_small
    WidgetFontSize.STANDARD -> R.string.widget_config_font_standard
    WidgetFontSize.LARGE -> R.string.widget_config_font_large
}

/** 桌面小组件配置页：为单个小组件设置目标（跟随应用或自定义）、背景与字号。 */
@Composable
fun WidgetConfigScreen(
    initialConfig: WidgetConfig,
    appTargetSteps: Int,
    darkTheme: Boolean,
    onCancel: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    var targetInput by rememberSaveable { mutableStateOf(initialConfig.targetSteps?.toString().orEmpty()) }
    var backgroundIndex by rememberSaveable { mutableIntStateOf(initialConfig.background.ordinal) }
    var fontIndex by rememberSaveable { mutableIntStateOf(initialConfig.fontSize.ordinal) }

    val backgrounds = WidgetBackground.entries
    val fonts = WidgetFontSize.entries
    val background = backgrounds[backgroundIndex.coerceIn(backgrounds.indices)]
    val fontSize = fonts[fontIndex.coerceIn(fonts.indices)]
    val trimmedTarget = targetInput.trim()
    val parsedTarget = trimmedTarget.toIntOrNull()
    val targetError = trimmedTarget.isNotEmpty() &&
        (parsedTarget == null || !HealthRules.isValidTarget(parsedTarget))
    val currentConfig = WidgetConfig(
        targetSteps = if (trimmedTarget.isEmpty()) null else parsedTarget,
        background = background,
        fontSize = fontSize,
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        focusedContainerColor = palette.surfaceAlt,
        unfocusedContainerColor = palette.surfaceAlt,
        cursorColor = colors.primary,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = palette.hairline,
        errorBorderColor = colors.error,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = palette.mutedText,
        errorSupportingTextColor = colors.error,
        unfocusedSupportingTextColor = palette.mutedText,
        focusedSupportingTextColor = palette.mutedText,
    )
    val followHint = stringResource(R.string.widget_config_goal_placeholder, formatSteps(appTargetSteps))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.widget_config_title),
            style = MaterialTheme.typography.headlineLarge,
            color = colors.onBackground,
        )
        Text(
            text = stringResource(R.string.widget_config_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
        )

        SectionLabel(text = stringResource(R.string.widget_config_goal_section))
        HealthCard {
            Text(
                text = stringResource(R.string.widget_config_goal_desc),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GoalChip(
                    label = stringResource(R.string.widget_config_goal_follow),
                    selected = trimmedTarget.isEmpty(),
                    onClick = { targetInput = "" },
                    modifier = Modifier.weight(1f),
                )
                HealthRules.TARGET_PRESETS.forEach { preset ->
                    GoalChip(
                        label = formatSteps(preset),
                        selected = trimmedTarget == preset.toString(),
                        onClick = { targetInput = preset.toString() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = targetInput,
                onValueChange = { raw -> targetInput = raw.filter { it.isDigit() }.take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.widget_config_goal_field_label)) },
                isError = targetError,
                supportingText = {
                    Text(
                        if (targetError) {
                            stringResource(R.string.widget_config_goal_error)
                        } else {
                            followHint
                        },
                    )
                },
                singleLine = true,
                shape = HealthSmallShape,
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            )
        }

        SectionLabel(text = stringResource(R.string.widget_config_appearance_section))
        HealthCard {
            Text(
                text = stringResource(R.string.widget_config_background),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SegmentedControl(
                options = backgrounds.map { stringResource(it.labelRes()) },
                selectedIndex = backgroundIndex.coerceIn(backgrounds.indices),
                onSelect = { backgroundIndex = it },
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.widget_config_font_size),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            SegmentedControl(
                options = fonts.map { stringResource(it.labelRes()) },
                selectedIndex = fontIndex.coerceIn(fonts.indices),
                onSelect = { fontIndex = it },
            )
        }

        Text(
            text = stringResource(R.string.widget_config_tip),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        PrimaryButton(
            text = stringResource(R.string.widget_config_save),
            onClick = {
                focusManager.clearFocus()
                if (!targetError) onSave(currentConfig)
            },
            enabled = !targetError,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = stringResource(R.string.widget_config_cancel),
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
    }
}
