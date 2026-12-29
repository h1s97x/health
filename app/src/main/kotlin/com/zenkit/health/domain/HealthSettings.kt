package com.zenkit.health.domain

/** 应用设置：每日目标、身高体重（用于估算）与主题模式。 */
data class HealthSettings(
    val targetSteps: Int = HealthRules.DEFAULT_TARGET_STEPS,
    val heightCm: Int = HealthRules.DEFAULT_HEIGHT_CM,
    val weightKg: Int = HealthRules.DEFAULT_WEIGHT_KG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
) {
    val isValid: Boolean
        get() = HealthRules.isValidTarget(targetSteps) &&
            HealthRules.isValidHeight(heightCm) &&
            HealthRules.isValidWeight(weightKg)
}

/** 设置项的取值范围校验，界面、存储与领域层共用同一套规则。 */
object HealthRules {
    const val DEFAULT_TARGET_STEPS = 8000
    const val DEFAULT_HEIGHT_CM = 170
    const val DEFAULT_WEIGHT_KG = 65

    const val MIN_TARGET_STEPS = 1000
    const val MAX_TARGET_STEPS = 100_000
    const val MIN_HEIGHT_CM = 100
    const val MAX_HEIGHT_CM = 250
    const val MIN_WEIGHT_KG = 30
    const val MAX_WEIGHT_KG = 300

    val TARGET_PRESETS: List<Int> = listOf(6000, 8000, 10000)

    fun isValidTarget(steps: Int): Boolean = steps in MIN_TARGET_STEPS..MAX_TARGET_STEPS
    fun isValidHeight(cm: Int): Boolean = cm in MIN_HEIGHT_CM..MAX_HEIGHT_CM
    fun isValidWeight(kg: Int): Boolean = kg in MIN_WEIGHT_KG..MAX_WEIGHT_KG
}
