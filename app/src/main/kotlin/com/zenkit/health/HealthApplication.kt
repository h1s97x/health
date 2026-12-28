package com.zenkit.health

import android.app.Application

class HealthApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
