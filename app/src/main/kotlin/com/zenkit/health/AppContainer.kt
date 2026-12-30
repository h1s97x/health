package com.zenkit.health

import android.content.Context
import com.zenkit.health.data.HealthDatabase
import com.zenkit.health.data.HealthStore
import com.zenkit.health.data.PreferencesHealthStore
import com.zenkit.health.data.RoomStepRepository
import com.zenkit.health.data.StepRepository
import com.zenkit.health.hardware.AndroidStepSensor
import com.zenkit.health.hardware.StepSensor
import com.zenkit.health.notifications.AndroidGoalNotifier
import com.zenkit.health.notifications.GoalNotifier

/** 手动依赖注入容器，沿用 ZenKit 现有应用的轻量做法。 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: HealthDatabase by lazy { HealthDatabase.build(appContext) }

    val stepRepository: StepRepository by lazy { RoomStepRepository(database.stepDao()) }
    val healthStore: HealthStore by lazy { PreferencesHealthStore.create(appContext) }
    val stepSensor: StepSensor by lazy { AndroidStepSensor(appContext) }
    val goalNotifier: GoalNotifier by lazy { AndroidGoalNotifier(appContext) }
}
