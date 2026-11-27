package com.ziracode.calculator

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.text.util.Linkify
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.ziracode.calculator.databinding.ActivitySettingsBinding
import com.ziracode.calculator.engine.ResultFormat

/**
 * App settings: result format, separators, key haptics, history, privacy
 * policy and "about".
 *
 * The privacy policy is published on GitHub Pages ([PRIVACY_BASE_URL]); the
 * Play Store listing links to the same page. The main screen and the history
 * reread the settings when they come back, so changes apply immediately.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    private val formats = listOf(
        ResultFormat.AUTO,
        ResultFormat.FIXED_2,
        ResultFormat.FIXED_4,
        ResultFormat.FIXED_6,
        ResultFormat.SCIENTIFIC
    )
    private val separators = listOf(SeparatorChoice.AUTO, SeparatorChoice.POINT, SeparatorChoice.COMMA)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonBack.setOnClickListener { finish() }

        // Results
        refreshValues()
        binding.formatCard.setOnClickListener { chooseFormat() }
        binding.separatorCard.setOnClickListener { chooseSeparator() }
        binding.groupingSwitch.isChecked = Settings.grouping(this)
        binding.groupingSwitch.setOnCheckedChangeListener { _, enabled ->
            Settings.setGrouping(this, enabled)
        }

        // Keyboard
        binding.hapticsSwitch.isChecked = Settings.hapticsEnabled(this)
        binding.hapticsSwitch.setOnCheckedChangeListener { _, enabled ->
            Settings.setHapticsEnabled(this, enabled)
        }

        // History
        binding.saveHistorySwitch.isChecked = Settings.saveHistory(this)
        binding.saveHistorySwitch.setOnCheckedChangeListener { _, enabled ->
            Settings.setSaveHistory(this, enabled)
        }
        binding.clearHistoryCard.setOnClickListener { confirmClearHistory() }

        // About
        binding.privacyCard.setOnClickListener { openPrivacyPolicy() }
        binding.aboutCard.setOnClickListener { showAbout() }
    }

    private fun formatLabel(format: ResultFormat): String = when (format) {
        ResultFormat.AUTO -> getString(R.string.format_auto)
        ResultFormat.FIXED_2 -> getString(R.string.format_fixed, 2)
        ResultFormat.FIXED_4 -> getString(R.string.format_fixed, 4)
        ResultFormat.FIXED_6 -> getString(R.string.format_fixed, 6)
        ResultFormat.SCIENTIFIC -> getString(R.string.format_scientific)
    }

    private fun separatorLabel(choice: SeparatorChoice): String = getString(
        when (choice) {
            SeparatorChoice.AUTO -> R.string.separator_auto
            SeparatorChoice.POINT -> R.string.separator_point
            SeparatorChoice.COMMA -> R.string.separator_comma
        }
    )

    /** Subtitles show the current value of each choice. */
    private fun refreshValues() {
        binding.formatValue.text = formatLabel(Settings.resultFormat(this))
        binding.separatorValue.text = separatorLabel(Settings.separatorChoice(this))
    }

    private fun chooseFormat() {
        AlertDialog.Builder(this)
            .setTitle(R.string.result_format)
            .setSingleChoiceItems(
                formats.map { formatLabel(it) }.toTypedArray(),
                formats.indexOf(Settings.resultFormat(this))
            ) { dialog, which ->
                Settings.setResultFormat(this, formats[which])
                refreshValues()
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun chooseSeparator() {
        AlertDialog.Builder(this)
            .setTitle(R.string.decimal_separator)
            .setSingleChoiceItems(
                separators.map { separatorLabel(it) }.toTypedArray(),
                separators.indexOf(Settings.separatorChoice(this))
            ) { dialog, which ->
                Settings.setSeparatorChoice(this, separators[which])
                refreshValues()
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmClearHistory() {
        val count = History.load(this).size
        if (count == 0) {
            Toast.makeText(this, R.string.history_empty, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_confirm_title)
            .setMessage(resources.getQuantityString(R.plurals.clear_confirm_message, count, count))
            .setPositiveButton(R.string.clear_confirm_accept) { _, _ ->
                History.save(this, emptyList())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun openPrivacyPolicy() {
        // The policy is published in Spanish and English: the version matching
        // the app language is opened (English as fallback, same as resources).
        val page = if (resources.configuration.locales[0].language == "es") {
            "privacidad.html"
        } else {
            "privacy.html"
        }
        try {
            // BROWSABLE: only apps prepared to open web links.
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("$PRIVACY_BASE_URL/$page"))
                    .addCategory(Intent.CATEGORY_BROWSABLE)
            )
        } catch (_: Exception) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAbout() {
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (_: Exception) {
            null
        }
        val message = getString(R.string.about_text) +
            "\n\n" + getString(R.string.about_author) + "\n" + WEBSITE_URL +
            (version?.let { "\n\n" + getString(R.string.version, it) } ?: "")
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.app_name)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
        // Make the website address tappable (opens in the browser).
        dialog.findViewById<TextView>(android.R.id.message)?.let {
            Linkify.addLinks(it, Linkify.WEB_URLS)
            it.movementMethod = LinkMovementMethod.getInstance()
        }
    }

    companion object {
        /** Base URL of the privacy policy (ES and EN), published on GitHub Pages. */
        private const val PRIVACY_BASE_URL = "https://ziracode.github.io/calculator"

        /** Author's website, shown in "About". */
        private const val WEBSITE_URL = "https://ziracode.github.io"
    }
}
