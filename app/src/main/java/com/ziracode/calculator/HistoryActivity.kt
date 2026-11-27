package com.ziracode.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.ziracode.calculator.databinding.ActivityHistoryBinding

/**
 * List of the last calculations (stored only on this phone).
 *
 * The layout root uses fitsSystemWindows: the system reserves the space
 * of the status and navigation bars, so the top bar stays always
 * visible and usable.
 *
 * Tapping an entry returns its expression to the main screen; a long
 * press copies "expression = result".
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var adapter: HistoryAdapter
    private var entries: MutableList<HistoryEntry> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonBack.setOnClickListener { finish() }
        binding.buttonClear.setOnClickListener { confirmClear() }

        entries = History.load(this)
        adapter = HistoryAdapter(
            entries,
            onTap = { entry ->
                setResult(RESULT_OK, Intent().putExtra(EXTRA_EXPRESSION, entry.expression))
                finish()
            },
            onLongTap = { entry -> copyEntry(entry) }
        )
        binding.list.adapter = adapter
        refreshEmptyState()
    }

    private fun copyEntry(entry: HistoryEntry) {
        val text = DisplayOptions.expression(this, entry.expression) + " = " + DisplayOptions.format(this, entry.value)
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.clipboard_label), text))
        // Android 13+ already shows its own confirmation.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshEmptyState() {
        binding.emptyText.isVisible = entries.isEmpty()
        binding.list.isVisible = entries.isNotEmpty()
        binding.counter.isVisible = entries.isNotEmpty()
        binding.counter.text = resources.getQuantityString(
            R.plurals.history_count, entries.size, entries.size
        )
        binding.buttonClear.isEnabled = entries.isNotEmpty()
    }

    private fun confirmClear() {
        if (entries.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_confirm_title)
            .setMessage(
                resources.getQuantityString(
                    R.plurals.clear_confirm_message, entries.size, entries.size
                )
            )
            .setPositiveButton(R.string.clear_confirm_accept) { _, _ ->
                entries.clear()
                History.save(this, entries)
                adapter.notifyDataSetChanged()
                refreshEmptyState()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_EXPRESSION = "expression"
    }
}
