package com.ziracode.calculator

import android.content.Context
import android.util.AttributeSet
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.widget.AppCompatEditText

/**
 * Expression field: an EditText that never opens the system keyboard and has
 * no copy/paste menu. It reports where the user puts the cursor.
 */
class CalculatorEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.appcompat.R.attr.editTextStyle
) : AppCompatEditText(context, attrs, defStyleAttr) {

    /** Called with the new cursor offset when the user (not the code) moves it. */
    var onCursorMoved: ((Int) -> Unit)? = null

    /** Set while the Activity draws its own state, so those changes are not reported. */
    var suppressCursorEvents = false

    init {
        showSoftInputOnFocus = false
        isLongClickable = false
        val noMenu = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?) = false
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?) = false
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?) = false
            override fun onDestroyActionMode(mode: ActionMode?) {}
        }
        customSelectionActionModeCallback = noMenu
        customInsertionActionModeCallback = noMenu
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (suppressCursorEvents) return
        if (selStart != selEnd) {
            // No selections: collapse to a plain cursor (this fires again).
            setSelection(selEnd)
            return
        }
        onCursorMoved?.invoke(selEnd)
    }
}
