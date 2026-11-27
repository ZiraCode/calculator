package com.ziracode.calculator

import android.content.Context
import com.ziracode.calculator.engine.ResultFormat

/** How the decimal separator is chosen. */
enum class SeparatorChoice { AUTO, POINT, COMMA }

/**
 * User preferences: result format, separators, haptics and history.
 *
 * Stored in the app's private preferences: no data ever leaves the phone.
 * Only [DisplayOptions] (and the settings screen) should read the display
 * ones, so the formatting rules live in a single place.
 */
object Settings {

    // Persisted names: frozen once the app is on Play. Renaming them would
    // reset users' preferences on update.
    private const val PREFS_NAME = "settings"
    private const val KEY_RESULT_FORMAT = "result_format"
    private const val KEY_DECIMAL_SEPARATOR = "decimal_separator"
    private const val KEY_GROUPING = "grouping"
    private const val KEY_HAPTICS = "haptics"
    private const val KEY_SAVE_HISTORY = "save_history"

    private const val FORMAT_AUTO = "auto"
    private const val FORMAT_FIXED2 = "fixed2"
    private const val FORMAT_FIXED4 = "fixed4"
    private const val FORMAT_FIXED6 = "fixed6"
    private const val FORMAT_SCIENTIFIC = "scientific"

    private const val SEPARATOR_AUTO = "auto"
    private const val SEPARATOR_POINT = "point"
    private const val SEPARATOR_COMMA = "comma"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun resultFormat(context: Context): ResultFormat =
        when (prefs(context).getString(KEY_RESULT_FORMAT, FORMAT_AUTO)) {
            FORMAT_FIXED2 -> ResultFormat.FIXED_2
            FORMAT_FIXED4 -> ResultFormat.FIXED_4
            FORMAT_FIXED6 -> ResultFormat.FIXED_6
            FORMAT_SCIENTIFIC -> ResultFormat.SCIENTIFIC
            else -> ResultFormat.AUTO
        }

    fun setResultFormat(context: Context, format: ResultFormat) {
        val value = when (format) {
            ResultFormat.AUTO -> FORMAT_AUTO
            ResultFormat.FIXED_2 -> FORMAT_FIXED2
            ResultFormat.FIXED_4 -> FORMAT_FIXED4
            ResultFormat.FIXED_6 -> FORMAT_FIXED6
            ResultFormat.SCIENTIFIC -> FORMAT_SCIENTIFIC
        }
        prefs(context).edit().putString(KEY_RESULT_FORMAT, value).apply()
    }

    fun separatorChoice(context: Context): SeparatorChoice =
        when (prefs(context).getString(KEY_DECIMAL_SEPARATOR, SEPARATOR_AUTO)) {
            SEPARATOR_POINT -> SeparatorChoice.POINT
            SEPARATOR_COMMA -> SeparatorChoice.COMMA
            else -> SeparatorChoice.AUTO
        }

    fun setSeparatorChoice(context: Context, choice: SeparatorChoice) {
        val value = when (choice) {
            SeparatorChoice.AUTO -> SEPARATOR_AUTO
            SeparatorChoice.POINT -> SEPARATOR_POINT
            SeparatorChoice.COMMA -> SEPARATOR_COMMA
        }
        prefs(context).edit().putString(KEY_DECIMAL_SEPARATOR, value).apply()
    }

    /** Thousands separator. Enabled by default. */
    fun grouping(context: Context): Boolean = prefs(context).getBoolean(KEY_GROUPING, true)

    fun setGrouping(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_GROUPING, enabled).apply()
    }

    /** Haptic feedback on key presses. Enabled by default. */
    fun hapticsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_HAPTICS, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    /** Whether finished calculations are saved in the history. Enabled by default. */
    fun saveHistory(context: Context): Boolean = prefs(context).getBoolean(KEY_SAVE_HISTORY, true)

    fun setSaveHistory(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SAVE_HISTORY, enabled).apply()
    }
}
