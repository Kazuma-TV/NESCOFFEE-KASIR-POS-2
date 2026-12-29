package com.aistudio.nescoffee.kasirpos.ui.motion

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.Log
import android.view.Display
import androidx.compose.runtime.Immutable
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import kotlin.math.abs

@Immutable
data class DisplayModeSpec(
    val modeId: Int,
    val width: Int,
    val height: Int,
    val refreshRate: Float
)

@Immutable
data class DisplayRefreshStatus(
    val activeRefreshRate: Float,
    val maxRefreshRate: Float,
    val targetModeId: Int,
    val statusText: String
)

object DisplayRefreshRateController {
    private const val TAG = "DisplayRefreshRate"
    private const val MIN_STANDARD_HZ = 59.5f
    private const val TARGET_BATTERY_HZ = 60.0f

    /**
     * Memilih ID Display.Mode dengan resolusi fisik sama persis:
     * - PENUH: refresh rate tertinggi yang didukung layar
     * - HEMAT / MATI: refresh rate terdekat ke 60 Hz (>= 59.5 Hz), fallback ke paling rendah jika tidak ada >= 59.5 Hz
     * - IKUTI_SISTEM: 0 (serahkan penuh ke sistem Android)
     */
    fun selectTargetDisplayMode(
        motionLevel: MotionLevel,
        currentMode: DisplayModeSpec,
        supportedModes: List<DisplayModeSpec>
    ): Int {
        if (motionLevel == MotionLevel.IKUTI_SISTEM) return 0
        val sameResolution = supportedModes.filter {
            it.width == currentMode.width && it.height == currentMode.height
        }
        if (sameResolution.isEmpty()) return 0

        return when (motionLevel) {
            MotionLevel.PENUH -> sameResolution.maxByOrNull { it.refreshRate }?.modeId ?: 0
            MotionLevel.HEMAT, MotionLevel.MATI -> {
                val standardOrHigher = sameResolution.filter { it.refreshRate >= MIN_STANDARD_HZ }
                if (standardOrHigher.isNotEmpty()) {
                    standardOrHigher.minByOrNull { abs(it.refreshRate - TARGET_BATTERY_HZ) }?.modeId ?: 0
                } else {
                    sameResolution.minByOrNull { it.refreshRate }?.modeId ?: 0
                }
            }
            MotionLevel.IKUTI_SISTEM -> 0
        }
    }

    fun buildStatusText(
        motionLevel: MotionLevel,
        activeRefreshRate: Float,
        maxRefreshRate: Float
    ): String {
        val activeHz = activeRefreshRate.toInt().coerceAtLeast(0)
        val maxHz = maxRefreshRate.toInt().coerceAtLeast(activeHz)
        return when {
            activeHz <= 0 -> "Laju segar layar tidak dilaporkan oleh perangkat."
            motionLevel == MotionLevel.IKUTI_SISTEM -> "Laju segar layar: ${activeHz} Hz (ikuti sistem, maks ${maxHz} Hz)"
            motionLevel == MotionLevel.PENUH && maxHz > activeHz ->
                "Laju segar layar diminta: ${maxHz} Hz (saat ini ${activeHz} Hz • dapat dibatasi mode hemat baterai sistem)"
            motionLevel == MotionLevel.PENUH ->
                "Laju segar layar aktif: ${activeHz} Hz (maksimum perangkat)"
            else ->
                "Laju segar layar: ${activeHz} Hz (hemat baterai / maks ${maxHz} Hz)"
        }
    }

    fun applyToActivity(activity: Activity, motionLevel: MotionLevel): DisplayRefreshStatus {
        val display = resolveDisplay(activity)
            ?: return DisplayRefreshStatus(0f, 0f, 0, buildStatusText(motionLevel, 0f, 0f))

        return try {
            val current = display.mode.toSpec()
            val supported = display.supportedModes.map { it.toSpec() }
            val maxRate = supported
                .filter { it.width == current.width && it.height == current.height }
                .maxOfOrNull { it.refreshRate }
                ?: current.refreshRate

            val targetModeId = selectTargetDisplayMode(motionLevel, current, supported)
            val attrs = activity.window.attributes
            if (attrs.preferredDisplayModeId != targetModeId) {
                attrs.preferredDisplayModeId = targetModeId
                activity.window.attributes = attrs
            }

            DisplayRefreshStatus(
                activeRefreshRate = current.refreshRate,
                maxRefreshRate = maxRate,
                targetModeId = targetModeId,
                statusText = buildStatusText(motionLevel, current.refreshRate, maxRate)
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Gagal mengatur preferredDisplayModeId: ${t.message}")
            DisplayRefreshStatus(0f, 0f, 0, buildStatusText(motionLevel, 0f, 0f))
        }
    }

    fun inspectStatus(context: Context, motionLevel: MotionLevel): DisplayRefreshStatus {
        val activity = context.findActivity()
        val display = if (activity != null) {
            resolveDisplay(activity)
        } else {
            context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        } ?: return DisplayRefreshStatus(0f, 0f, 0, buildStatusText(motionLevel, 0f, 0f))

        return try {
            val current = display.mode.toSpec()
            val supported = display.supportedModes.map { it.toSpec() }
            val maxRate = supported
                .filter { it.width == current.width && it.height == current.height }
                .maxOfOrNull { it.refreshRate }
                ?: current.refreshRate
            val targetModeId = selectTargetDisplayMode(motionLevel, current, supported)
            DisplayRefreshStatus(
                activeRefreshRate = current.refreshRate,
                maxRefreshRate = maxRate,
                targetModeId = targetModeId,
                statusText = buildStatusText(motionLevel, current.refreshRate, maxRate)
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Gagal membaca status refresh rate: ${t.message}")
            DisplayRefreshStatus(0f, 0f, 0, buildStatusText(motionLevel, 0f, 0f))
        }
    }

    private fun resolveDisplay(activity: Activity): Display? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Display tidak tersedia: ${t.message}")
            null
        }
    }

    private fun Display.Mode.toSpec(): DisplayModeSpec = DisplayModeSpec(
        modeId = modeId,
        width = physicalWidth,
        height = physicalHeight,
        refreshRate = refreshRate
    )

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
