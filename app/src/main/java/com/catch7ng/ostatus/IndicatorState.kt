package com.catch7ng.ostatus

import android.graphics.Color

/** All updates arrive on the View's main thread. Publish one appearance per input event. */
internal class IndicatorState(
    private val inputs: IndicatorInputs,
    private val onAppearanceChanged: () -> Unit
) {
    var appearance = inputs.appearance()
        private set

    fun update(change: IndicatorInputs.() -> Unit) {
        inputs.change()
        val next = inputs.appearance()
        if (next == appearance) return
        appearance = next
        onAppearanceChanged()
    }
}

internal class IndicatorInputs(
    var colorMode: String,
    var batteryPercentageEnabled: Boolean,
    var nightMode: Boolean
) {
    var shizukuAutoBlack: Boolean? = null
    var batteryPercent = 0
    var charging = false
    var powerSaveMode = false
    var wifiConnected = false
    var wifiLevel = 0
    var cellularLevel = 0
    var cellularNetworkLabel = ""
    var mobileDataConnected = false
    var airplaneMode = false

    fun appearance(): IndicatorAppearance {
        val black = when (colorMode) {
            "black" -> true
            "white" -> false
            else -> shizukuAutoBlack ?: !nightMode
        }
        val batteryColor = when {
            batteryPercent == 0 -> Color.TRANSPARENT // No progress arc is visible.
            batteryPercent >= 100 || charging -> 0xFF34C759.toInt()
            powerSaveMode -> 0xFFFFCC00.toInt()
            batteryPercent <= 20 -> 0xFFFF3B30.toInt()
            black -> Color.BLACK
            else -> Color.WHITE
        }
        val center = when {
            wifiConnected -> CenterIcon.Wifi(wifiLevel.coerceIn(0, 2))
            airplaneMode -> CenterIcon.Airplane
            mobileDataConnected && cellularNetworkLabel.isNotEmpty() -> CenterIcon.Mobile(cellularNetworkLabel)
            else -> CenterIcon.None
        }
        return IndicatorAppearance(
            black = black,
            batteryPercent = batteryPercent,
            batteryColor = batteryColor,
            showPercentage = batteryPercentageEnabled || batteryPercent <= 20,
            litCellularDots = if (airplaneMode) 0 else cellularLevel,
            center = center
        )
    }
}

/** Values used by the drawing code. Constructor properties participate in equality automatically. */
internal data class IndicatorAppearance(
    val black: Boolean,
    val batteryPercent: Int,
    val batteryColor: Int,
    val showPercentage: Boolean,
    val litCellularDots: Int,
    val center: CenterIcon
)

internal sealed interface CenterIcon {
    data class Wifi(val litArcs: Int) : CenterIcon
    data class Mobile(val label: String) : CenterIcon
    data object Airplane : CenterIcon
    data object None : CenterIcon
}
