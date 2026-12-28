package com.zenkit.health.hardware

/** 计步传感器抽象：ViewModel 只依赖该接口，便于单测替换。 */
interface StepSensor {
    /** 设备是否提供 `TYPE_STEP_COUNTER` 硬件传感器。 */
    val isAvailable: Boolean

    /**
     * 开始监听开机以来累计步数。返回 false 表示注册失败（无传感器、无权限或被系统拒绝）。
     * 重复调用会先注销旧监听，保证同一时刻只有一个回调。
     */
    fun start(onRawValue: (Float) -> Unit): Boolean

    fun stop()
}
