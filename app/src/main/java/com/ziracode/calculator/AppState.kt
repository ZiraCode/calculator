package com.ziracode.calculator

import android.content.Context
import com.ziracode.calculator.engine.AngleUnit

/**
 * State that survives closing the app: angle unit, memory and the previous
 * answer (and, from the scientific layout on, the chosen layout).
 *
 * Stored in private preferences: nothing leaves the phone.
 */
object AppState {

    // Persisted names: frozen once the app is on Play.
    private const val PREFS_NAME = "state"
    private const val KEY_LAYOUT = "layout"
    private const val KEY_ANGLE = "angle"
    private const val KEY_MEMORY = "memory"
    private const val KEY_ANS = "ans"

    private const val LAYOUT_BASIC = "basic"
    private const val LAYOUT_SCIENTIFIC = "scientific"
    private const val ANGLE_DEG = "deg"
    private const val ANGLE_RAD = "rad"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isScientific(context: Context): Boolean =
        prefs(context).getString(KEY_LAYOUT, LAYOUT_BASIC) == LAYOUT_SCIENTIFIC

    fun angleUnit(context: Context): AngleUnit =
        if (prefs(context).getString(KEY_ANGLE, ANGLE_DEG) == ANGLE_RAD) AngleUnit.RAD else AngleUnit.DEG

    fun memory(context: Context): Double = readDouble(context, KEY_MEMORY)

    fun ans(context: Context): Double = readDouble(context, KEY_ANS)

    fun save(
        context: Context,
        scientific: Boolean,
        angleUnit: AngleUnit,
        memory: Double,
        ans: Double
    ) {
        prefs(context).edit()
            .putString(KEY_LAYOUT, if (scientific) LAYOUT_SCIENTIFIC else LAYOUT_BASIC)
            .putString(KEY_ANGLE, if (angleUnit == AngleUnit.RAD) ANGLE_RAD else ANGLE_DEG)
            .putLong(KEY_MEMORY, memory.toRawBits())
            .putLong(KEY_ANS, ans.toRawBits())
            .apply()
    }

    private fun readDouble(context: Context, key: String): Double =
        Double.fromBits(prefs(context).getLong(key, 0.0.toRawBits()))
}
