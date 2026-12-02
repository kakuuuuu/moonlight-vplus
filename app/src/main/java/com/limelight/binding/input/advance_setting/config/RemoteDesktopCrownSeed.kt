package com.limelight.binding.input.advance_setting.config

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import com.limelight.binding.input.advance_setting.element.DigitalCombineButton
import com.limelight.binding.input.advance_setting.element.Element
import com.limelight.binding.input.advance_setting.sqlite.SuperConfigDatabaseHelper
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Seeds a "远程桌面" Crown profile once: a column of combo buttons on the right
 * edge for Sunshine display switching (Ctrl+Alt+Shift+F1/F2) and common desktop keys.
 * Touch settings are kept in direct mode so pinch-zoom + tap keep working.
 */
internal object RemoteDesktopCrownSeed {
    private const val SEEDED_KEY = "kaku_remote_desktop_crown_seeded_v1"
    const val PROFILE_NAME = "远程桌面"

    // Android KeyEvent keycodes, sent as kNN.
    private const val CTRL = "k113"
    private const val ALT = "k57"
    private const val SHIFT = "k59"
    private const val META = "k117"

    private val buttons = listOf(
        "屏幕1" to listOf(CTRL, ALT, SHIFT, "k131"),   // F1
        "屏幕2" to listOf(CTRL, ALT, SHIFT, "k132"),   // F2
        "Alt+Tab" to listOf(ALT, "k61"),
        "Win" to listOf(META),
        "Esc" to listOf("k111"),
        "桌面" to listOf(META, "k32"),                   // Win+D
        "复制" to listOf(CTRL, "k31"),                   // Ctrl+C
        "粘贴" to listOf(CTRL, "k50"),                   // Ctrl+V
    )

    private val valueColumns = listOf(
        Element.COLUMN_STRING_ELEMENT_VALUE,
        Element.COLUMN_STRING_ELEMENT_UP_VALUE,
        Element.COLUMN_STRING_ELEMENT_DOWN_VALUE,
        Element.COLUMN_STRING_ELEMENT_LEFT_VALUE,
        Element.COLUMN_STRING_ELEMENT_RIGHT_VALUE,
    )

    /** Returns the new profile id when a profile was created, otherwise null. */
    fun seedIfNeeded(context: Context, db: SuperConfigDatabaseHelper, prefs: SharedPreferences): Long? {
        if (prefs.getBoolean(SEEDED_KEY, false)) return null
        val metrics = context.resources.displayMetrics
        val width = max(metrics.widthPixels, metrics.heightPixels)   // landscape stream
        val height = min(metrics.widthPixels, metrics.heightPixels)

        val gap = (height * 0.015f).roundToInt()
        val btnH = ((height - gap * (buttons.size + 1)) / buttons.size).coerceAtMost((height * 0.11f).roundToInt())
        val btnW = (btnH * 1.6f).roundToInt()
        val totalH = buttons.size * btnH + (buttons.size - 1) * gap
        val top = (height - totalH) / 2
        val centerX = width - gap - btnW / 2

        val rows = buttons.mapIndexed { index, (label, keys) ->
            DigitalCombineButton.getInitialInfo().apply {
                put(Element.COLUMN_STRING_ELEMENT_TEXT, label)
                valueColumns.forEachIndexed { i, column -> put(column, keys.getOrNull(i) ?: "null") }
                put(Element.COLUMN_INT_ELEMENT_WIDTH, btnW)
                put(Element.COLUMN_INT_ELEMENT_HEIGHT, btnH)
                put(Element.COLUMN_INT_ELEMENT_CENTRAL_X, centerX)
                put(Element.COLUMN_INT_ELEMENT_CENTRAL_Y, top + index * (btnH + gap) + btnH / 2)
                put(Element.COLUMN_INT_ELEMENT_RADIUS, btnH / 4)
                put(Element.COLUMN_INT_ELEMENT_THICK, 3)
                put(Element.COLUMN_INT_ELEMENT_NORMAL_COLOR, 0x80888888.toInt())
                put(Element.COLUMN_INT_ELEMENT_PRESSED_COLOR, 0xC04080FF.toInt())
                put(Element.COLUMN_INT_ELEMENT_BACKGROUND_COLOR, 0x40000000)
                put(Element.COLUMN_INT_ELEMENT_TEXT_SIZE_PERCENT, 30)
            }
        }

        val id = db.createGeneratedConfig(PROFILE_NAME, rows) ?: return null
        // createGeneratedConfig defaults to trackpad touch; keep direct touch for zoom + tap.
        db.updateConfig(id, ContentValues().apply {
            put(PageConfigController.COLUMN_BOOLEAN_TOUCH_ENABLE, true.toString())
            put(PageConfigController.COLUMN_BOOLEAN_TOUCH_MODE, false.toString())
            put(PageConfigController.COLUMN_BOOLEAN_ENHANCED_TOUCH, false.toString())
        })
        prefs.edit().putBoolean(SEEDED_KEY, true).apply()
        return id
    }
}
