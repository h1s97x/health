package com.zenkit.health.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zenkit.health.BuildConfig
import com.zenkit.health.R
import com.zenkit.health.domain.BmiCategory
import com.zenkit.health.domain.HealthMetrics
import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.HealthUnits
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.components.GoalChip
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.InfoRow
import com.zenkit.health.ui.components.PrimaryButton
import com.zenkit.health.ui.components.SecondaryButton
import com.zenkit.health.ui.components.SectionLabel
import com.zenkit.health.ui.components.SegmentedControl
import com.zenkit.health.ui.formatBmi
import com.zenkit.health.ui.formatDistance
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.formatStride
import com.zenkit.health.ui.staggeredAppear
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthSmallShape
import java.time.LocalDate

private const val SETTINGS_STAGGER_ITEMS = 16

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

private fun BmiCategory.labelRes(): Int = when (this) {
    BmiCategory.UNDERWEIGHT -> R.string.bmi_underweight
    BmiCategory.NORMAL -> R.string.bmi_normal
    BmiCategory.OVERWEIGHT -> R.string.bmi_overweight
    BmiCategory.OBESE -> R.string.bmi_obese
}

private fun UnitSystem.labelRes(): Int = when (this) {
    UnitSystem.METRIC -> R.string.units_metric
    UnitSystem.IMPERIAL -> R.string.units_imperial
}

/** 设置页：每日目标（预设 + 自定义）、身体数据（身高体重）、深浅色模式、单位制、本地备份、计步说明与关于隐私。 */
@Composable
fun SettingsScreen(
    state: HealthUiState,
    onTargetSave: (Int) -> Unit,
    onBodySave: (Int, Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val settings = state.settings
    val presets = HealthRules.TARGET_PRESETS
    val focusManager = LocalFocusManager.current
    val targetFocusRequester = remember { FocusRequester() }

    val units = settings.unitSystem
    val imperial = units == UnitSystem.IMPERIAL

    val displayedHeight = if (imperial) HealthUnits.inchesFromCm(settings.heightCm).toString() else settings.heightCm.toString()
    val displayedWeight = if (imperial) HealthUnits.poundsFromKg(settings.weightKg).toString() else settings.weightKg.toString()
    var targetInput by rememberSaveable(settings.targetSteps) { mutableStateOf(settings.targetSteps.toString()) }
    var heightInput by rememberSaveable(units, settings.heightCm) { mutableStateOf(displayedHeight) }
    var weightInput by rememberSaveable(units, settings.weightKg) { mutableStateOf(displayedWeight) }

    val parsedTarget = targetInput.trim().toIntOrNull()
    val targetError = parsedTarget == null || !HealthRules.isValidTarget(parsedTarget)
    // 未改动的输入沿用存储值，避免英制来回换算把 200 cm 悄悄改成 201 cm。
    val validHeightCm = HealthUnits.heightCmFromInput(heightInput, displayedHeight, settings.heightCm, imperial)
    val heightError = validHeightCm == null
    val validWeightKg = HealthUnits.weightKgFromInput(weightInput, displayedWeight, settings.weightKg, imperial)
    val weightError = validWeightKg == null
    val targetChanged = !targetError && parsedTarget != settings.targetSteps
    val bodyChanged = validHeightCm != null && validWeightKg != null &&
        (validHeightCm != settings.heightCm || validWeightKg != settings.weightKg)

    val previewHeight = validHeightCm ?: settings.heightCm
    val previewWeight = validWeightKg ?: settings.weightKg

    // 按最近 14 天有记录的日期推算目标建议；与当前目标相同或样本不足时不展示。
    val recommendation = remember(state.loaded, state.days, state.todayEpochDay, settings.targetSteps) {
        if (!state.loaded) {
            null
        } else {
            StepStatistics.recommendTarget(state.days, LocalDate.ofEpochDay(state.todayEpochDay))
                ?.takeIf { it.suggestedSteps != settings.targetSteps }
        }
    }

    val themeModes = ThemeMode.entries
    val themeLabels = themeModes.map { stringResource(it.labelRes()) }
    val unitSystems = UnitSystem.entries
    val unitLabels = unitSystems.map { stringResource(it.labelRes()) }

    val saveTarget: () -> Unit = {
        focusManager.clearFocus()
        if (!targetError) onTargetSave(parsedTarget)
    }
    val saveBody: () -> Unit = {
        focusManager.clearFocus()
        if (validHeightCm != null && validWeightKg != null) {
            onBodySave(validHeightCm, validWeightKg)
        }
    }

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
        focusedSuffixColor = palette.mutedText,
        unfocusedSuffixColor = palette.mutedText,
        errorSupportingTextColor = colors.error,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .staggeredAppear(0, maxAnimated = SETTINGS_STAGGER_ITEMS),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground,
                )
            }
        }

        // ---------- 每日目标 ----------
        item(key = "goal_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_goal),
                modifier = Modifier.staggeredAppear(1, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "goal") {
            HealthCard(modifier = Modifier.staggeredAppear(2, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Text(
                    text = stringResource(R.string.settings_goal_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        GoalChip(
                            label = formatSteps(preset),
                            selected = settings.targetSteps == preset,
                            onClick = {
                                focusManager.clearFocus()
                                onTargetSave(preset)
                            },
                            modifier = Modifier.weight(1f),
                            contentDescription = stringResource(R.string.home_goal_preset_desc, formatSteps(preset)),
                        )
                    }
                    GoalChip(
                        label = stringResource(R.string.home_goal_custom),
                        selected = settings.targetSteps !in presets,
                        onClick = {
                            runCatching { targetFocusRequester.requestFocus() }
                        },
                        modifier = Modifier.weight(1f),
                        contentDescription = stringResource(R.string.home_goal_custom_desc, formatSteps(settings.targetSteps)),
                    )
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { raw -> targetInput = raw.filter { it.isDigit() }.take(6) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(targetFocusRequester),
                    label = { Text(stringResource(R.string.settings_goal_custom_label)) },
                    suffix = { Text(stringResource(R.string.ring_unit)) },
                    isError = targetError,
                    supportingText = {
                        if (targetError) {
                            Text(stringResource(R.string.settings_goal_error))
                        }
                    },
                    singleLine = true,
                    shape = HealthSmallShape,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { saveTarget() }),
                )
                if (recommendation != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HealthSmallShape)
                            .background(palette.surfaceAlt)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column {
                            Text(
                                text = stringResource(
                                    R.string.settings_goal_recommend_desc,
                                    recommendation.sampleDays,
                                    formatSteps(recommendation.averageSteps),
                                    formatSteps(recommendation.suggestedSteps),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                            )
                            Spacer(Modifier.height(8.dp))
                            SecondaryButton(
                                text = stringResource(R.string.settings_goal_recommend_apply),
                                onClick = {
                                    focusManager.clearFocus()
                                    onTargetSave(recommendation.suggestedSteps)
                                },
                                icon = HealthGlyph.TARGET,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    text = stringResource(R.string.settings_goal_save),
                    onClick = saveTarget,
                    enabled = targetChanged,
                    icon = HealthGlyph.TARGET,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // ---------- 身体数据 ----------
        item(key = "body_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_body),
                modifier = Modifier.staggeredAppear(3, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "body") {
            HealthCard(modifier = Modifier.staggeredAppear(4, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Text(
                    text = stringResource(R.string.settings_body_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = heightInput,
                        onValueChange = { raw -> heightInput = raw.filter { it.isDigit() }.take(3) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                stringResource(
                                    if (imperial) R.string.settings_height_label_imperial else R.string.settings_height_label,
                                ),
                                maxLines = 1,
                            )
                        },
                        isError = heightError,
                        supportingText = {
                            if (heightError) {
                                Text(
                                    stringResource(
                                        if (imperial) R.string.settings_height_error_imperial else R.string.settings_height_error,
                                    ),
                                )
                            }
                        },
                        singleLine = true,
                        shape = HealthSmallShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { raw -> weightInput = raw.filter { it.isDigit() }.take(3) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                stringResource(
                                    if (imperial) R.string.settings_weight_label_imperial else R.string.settings_weight_label,
                                ),
                                maxLines = 1,
                            )
                        },
                        isError = weightError,
                        supportingText = {
                            if (weightError) {
                                Text(
                                    stringResource(
                                        if (imperial) R.string.settings_weight_error_imperial else R.string.settings_weight_error,
                                    ),
                                )
                            }
                        },
                        singleLine = true,
                        shape = HealthSmallShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { saveBody() }),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HealthSmallShape)
                        .background(palette.surfaceAlt)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    val bmi = HealthMetrics.bmi(previewHeight, previewWeight)
                    Column {
                        Text(
                            text = if (imperial) {
                                stringResource(
                                    R.string.settings_body_preview_imperial,
                                    formatDistance(HealthUnits.feetFromMeters(HealthMetrics.strideMeters(previewHeight))),
                                    formatDistance(HealthUnits.milesFromKm(HealthMetrics.distanceKm(10_000, previewHeight))),
                                    formatSteps(HealthMetrics.caloriesKcal(10_000, previewHeight, previewWeight)),
                                )
                            } else {
                                stringResource(
                                    R.string.settings_body_preview,
                                    formatStride(HealthMetrics.strideMeters(previewHeight)),
                                    formatDistance(HealthMetrics.distanceKm(10_000, previewHeight)),
                                    formatSteps(HealthMetrics.caloriesKcal(10_000, previewHeight, previewWeight)),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_body_bmi,
                                formatBmi(bmi),
                                stringResource(HealthMetrics.bmiCategory(bmi).labelRes()),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = stringResource(R.string.settings_body_save),
                    onClick = saveBody,
                    enabled = bodyChanged,
                    icon = HealthGlyph.ROUTE,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // ---------- 外观 ----------
        item(key = "appearance_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_appearance),
                modifier = Modifier.staggeredAppear(5, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "appearance") {
            HealthCard(modifier = Modifier.staggeredAppear(6, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_theme_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(12.dp))
                SegmentedControl(
                    options = themeLabels,
                    selectedIndex = themeModes.indexOf(settings.themeMode),
                    onSelect = { onThemeModeChange(themeModes[it]) },
                )
            }
        }

        // ---------- 单位制 ----------
        item(key = "units_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_units),
                modifier = Modifier.staggeredAppear(7, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "units") {
            HealthCard(modifier = Modifier.staggeredAppear(8, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Text(
                    text = stringResource(R.string.settings_units_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_units_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(12.dp))
                SegmentedControl(
                    options = unitLabels,
                    selectedIndex = unitSystems.indexOf(settings.unitSystem),
                    onSelect = { onUnitSystemChange(unitSystems[it]) },
                )
            }
        }

        // ---------- 数据备份 ----------
        item(key = "backup_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_backup),
                modifier = Modifier.staggeredAppear(9, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "backup") {
            HealthCard(modifier = Modifier.staggeredAppear(10, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Text(
                    text = stringResource(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = stringResource(R.string.settings_backup_export),
                    onClick = onExportBackup,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.loaded,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = stringResource(R.string.settings_backup_import),
                    onClick = onImportBackup,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.loaded,
                )
            }
        }

        // ---------- 计步说明 ----------
        item(key = "guide_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_guide),
                modifier = Modifier.staggeredAppear(11, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "guide") {
            HealthCard(modifier = Modifier.staggeredAppear(12, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                GuideItem(
                    glyph = HealthGlyph.STEPS,
                    title = stringResource(R.string.settings_guide_sensor_title),
                    body = stringResource(R.string.settings_guide_sensor_body),
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = palette.divider, thickness = 1.dp)
                Spacer(Modifier.height(14.dp))
                GuideItem(
                    glyph = HealthGlyph.POWER,
                    title = stringResource(R.string.settings_guide_reboot_title),
                    body = stringResource(R.string.settings_guide_reboot_body),
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = palette.divider, thickness = 1.dp)
                Spacer(Modifier.height(14.dp))
                GuideItem(
                    glyph = HealthGlyph.FLAME,
                    title = stringResource(R.string.settings_guide_estimate_title),
                    body = stringResource(R.string.settings_guide_estimate_body),
                )
            }
        }

        // ---------- 关于与隐私 ----------
        item(key = "about_label") {
            SectionLabel(
                text = stringResource(R.string.settings_section_about),
                modifier = Modifier.staggeredAppear(13, maxAnimated = SETTINGS_STAGGER_ITEMS),
            )
        }
        item(key = "about") {
            HealthCard(
                modifier = Modifier.staggeredAppear(14, maxAnimated = SETTINGS_STAGGER_ITEMS),
                contentPadding = 8.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    InfoRow(
                        label = stringResource(R.string.settings_about_name),
                        value = stringResource(R.string.app_name),
                    )
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    InfoRow(
                        label = stringResource(R.string.settings_about_version),
                        value = BuildConfig.VERSION_NAME,
                    )
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    InfoRow(
                        label = stringResource(R.string.settings_about_storage),
                        value = stringResource(R.string.settings_about_storage_value),
                    )
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    InfoRow(
                        label = stringResource(R.string.settings_about_permission),
                        value = stringResource(R.string.settings_about_permission_value),
                    )
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    InfoRow(
                        label = stringResource(R.string.settings_about_network),
                        value = stringResource(R.string.settings_about_network_value),
                    )
                }
            }
        }
        item(key = "privacy") {
            HealthCard(modifier = Modifier.staggeredAppear(15, maxAnimated = SETTINGS_STAGGER_ITEMS)) {
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.successContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        HealthIcon(glyph = HealthGlyph.SHIELD, modifier = Modifier.size(18.dp), tint = palette.successContent)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.successContent,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.settings_privacy_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideItem(
    glyph: HealthGlyph,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.successContainer),
            contentAlignment = Alignment.Center,
        ) {
            HealthIcon(glyph = glyph, modifier = Modifier.size(18.dp), tint = palette.successContent)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                textAlign = TextAlign.Start,
            )
        }
    }
}
