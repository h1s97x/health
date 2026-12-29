package com.zenkit.health.domain

import kotlin.math.roundToInt

/** 展示与输入使用的单位制：内部始终以公制（cm / kg / 公里）存储与估算，只在显示与录入时换算。 */
enum class UnitSystem { METRIC, IMPERIAL }

/** 公制与英制之间的换算（国际标准精确系数）。 */
object HealthUnits {
    const val KM_PER_MILE = 1.609344
    const val CM_PER_INCH = 2.54
    const val KG_PER_POUND = 0.45359237
    const val INCHES_PER_FOOT = 12
    private const val METERS_PER_FOOT = 0.3048

    fun milesFromKm(km: Double): Double = km / KM_PER_MILE

    fun feetFromMeters(meters: Double): Double = meters / METERS_PER_FOOT

    fun inchesFromCm(cm: Int): Int = (cm / CM_PER_INCH).roundToInt()

    fun cmFromInches(inches: Int): Int = (inches * CM_PER_INCH).roundToInt()

    fun poundsFromKg(kg: Int): Int = (kg / KG_PER_POUND).roundToInt()

    fun kgFromPounds(pounds: Int): Int = (pounds * KG_PER_POUND).roundToInt()
}
