package com.zenkit.health.domain

import kotlin.math.roundToInt

/** 今日步数对应的进度与消耗估算。 */
data class HealthEstimate(
    val steps: Int,
    val distanceKm: Double,
    val caloriesKcal: Int,
    /** 环形进度，限定在 0..1。 */
    val progress: Float,
    /** 实际完成百分比，达标后可超过 100。 */
    val progressPercent: Int,
    val remainingSteps: Int,
    val goalReached: Boolean,
)

/** 中国成人 BMI 分级。 */
enum class BmiCategory { UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESE }

/**
 * 步行距离与热量估算（原创实现，思路来自公开的步行步幅与热量系数）：
 * - 步幅 ≈ 身高 × 0.415；
 * - 热量（千卡）≈ 体重(kg) × 距离(km) × 0.708（步行系数）。
 * 结果仅用于日常参考，不能替代医疗或运动处方。
 */
object HealthMetrics {
    const val WALKING_STRIDE_RATIO = 0.415
    const val WALKING_CALORIE_FACTOR = 0.708

    fun strideMeters(heightCm: Int): Double {
        val safeHeight = heightCm.coerceIn(HealthRules.MIN_HEIGHT_CM, HealthRules.MAX_HEIGHT_CM)
        return safeHeight * WALKING_STRIDE_RATIO / 100.0
    }

    fun distanceKm(steps: Int, heightCm: Int): Double =
        steps.coerceAtLeast(0) * strideMeters(heightCm) / 1000.0

    fun caloriesKcal(steps: Int, heightCm: Int, weightKg: Int): Int {
        val safeWeight = weightKg.coerceIn(HealthRules.MIN_WEIGHT_KG, HealthRules.MAX_WEIGHT_KG)
        return (safeWeight * distanceKm(steps, heightCm) * WALKING_CALORIE_FACTOR).roundToInt()
    }

    /** 体重指数 BMI = 体重(kg) ÷ 身高(m)²，输入越界时按规则范围截断。 */
    fun bmi(heightCm: Int, weightKg: Int): Double {
        val meters = heightCm.coerceIn(HealthRules.MIN_HEIGHT_CM, HealthRules.MAX_HEIGHT_CM) / 100.0
        val safeWeight = weightKg.coerceIn(HealthRules.MIN_WEIGHT_KG, HealthRules.MAX_WEIGHT_KG)
        return safeWeight / (meters * meters)
    }

    /** 中国成人 BMI 分级（WS/T 428-2013）：< 18.5 偏瘦，18.5–23.9 正常，24.0–27.9 超重，≥ 28 肥胖。 */
    fun bmiCategory(bmi: Double): BmiCategory = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 24.0 -> BmiCategory.NORMAL
        bmi < 28.0 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESE
    }

    fun estimate(steps: Int, targetSteps: Int, heightCm: Int, weightKg: Int): HealthEstimate {
        val safeSteps = steps.coerceAtLeast(0)
        val safeTarget = targetSteps.coerceAtLeast(1)
        val ratio = safeSteps.toDouble() / safeTarget
        return HealthEstimate(
            steps = safeSteps,
            distanceKm = distanceKm(safeSteps, heightCm),
            caloriesKcal = caloriesKcal(safeSteps, heightCm, weightKg),
            progress = ratio.coerceIn(0.0, 1.0).toFloat(),
            progressPercent = (ratio * 100.0).roundToInt(),
            remainingSteps = (safeTarget - safeSteps).coerceAtLeast(0),
            goalReached = safeSteps >= safeTarget,
        )
    }
}
