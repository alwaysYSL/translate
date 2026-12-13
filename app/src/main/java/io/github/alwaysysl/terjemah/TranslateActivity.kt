package io.github.alwaysysl.terjemah

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

/**
 * Bottom popup opened from the "Terjemahkan" item in the text selection menu.
 * The app underneath stays visible; tapping outside or Back closes the popup.
 */
class TranslateActivity : Activity() {

    private lateinit var settings: Settings
    private var source = ""
    private var canReplace = false
    private var tone = Tone.AUTO
    private var current: Translation? = null
    private var requestId = 0

    private lateinit var meta: TextView
    private lateinit var original: TextView
    private lateinit var progress: ProgressBar
    private lateinit var result: TextView
    private lateinit var notesHeader: TextView
    private lateinit var notes: TextView
    private lateinit var error: TextView
    private lateinit var copy: Button
    private lateinit var replace: Button
    private lateinit var toneButton: Button
    private lateinit var retry: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        source = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim().orEmpty()
            .take(MAX_CHARS)
        if (source.isEmpty()) {
            finish()
            return
        }
        // Only offer "Ganti" when the calling app asked for a result on editable text.
        canReplace = callingActivity != null &&
            !intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)

        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        window.setGravity(Gravity.BOTTOM)
        setContentView(R.layout.activity_translate)
        settings = Settings(this)
        bindViews()
        original.text = source
        translate()
    }

    private fun bindViews() {
        meta = findViewById(R.id.meta)
        original = findViewById(R.id.original)
        progress = findViewById(R.id.progress)
        result = findViewById(R.id.result)
        notesHeader = findViewById(R.id.notes_header)
        notes = findViewById(R.id.notes)
        error = findViewById(R.id.error)
        copy = findViewById(R.id.copy)
        replace = findViewById(R.id.replace)
        toneButton = findViewById(R.id.tone)
        retry = findViewById(R.id.retry)

        findViewById<View>(R.id.close).setOnClickListener { finish() }
        original.setOnClickListener {
            original.maxLines = if (original.maxLines == COLLAPSED_LINES) Int.MAX_VALUE else COLLAPSED_LINES
        }
        notesHeader.setOnClickListener {
            notes.visibility = if (notes.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        copy.setOnClickListener { current?.let { copyText(it.text) } }
        replace.setOnClickListener {
            current?.let {
                setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, it.text))
                finish()
            }
        }
        toneButton.setOnClickListener {
            tone = if (tone == Tone.FORMAL) Tone.CASUAL else Tone.FORMAL
            translate()
        }
        retry.setOnClickListener { translate() }
    }

    private fun translate() {
        val id = ++requestId
        val chain = EngineChain.from(settings)
        val text = source
        val tone = tone
        showLoading()
        Background.run({ chain.translate(text, tone) }) { outcome ->
            if (id != requestId || isFinishing || isDestroyed) return@run
            outcome.fold(::show, ::showError)
        }
    }

    private fun showLoading() {
        progress.visibility = View.VISIBLE
        error.visibility = View.GONE
        result.alpha = 0.4f
        setActionsEnabled(false)
    }

    private fun show(t: Translation) {
        current = t
        progress.visibility = View.GONE
        result.alpha = 1f
        result.visibility = View.VISIBLE
        result.text = t.text
        meta.text = getString(R.string.meta_format, t.from.uppercase(), t.to.uppercase(), t.engine)

        if (t.notes.isEmpty()) {
            notesHeader.visibility = View.GONE
            notes.visibility = View.GONE
        } else {
            notesHeader.visibility = View.VISIBLE
            notesHeader.text = getString(R.string.notes_header, t.notes.size)
            notes.visibility = View.VISIBLE
            notes.text = formatNotes(t.notes)
        }

        copy.visibility = View.VISIBLE
        replace.visibility = if (canReplace) View.VISIBLE else View.GONE
        toneButton.visibility = if (t.supportsTone) View.VISIBLE else View.GONE
        toneButton.setText(if (tone == Tone.FORMAL) R.string.tone_casual else R.string.tone_formal)
        setActionsEnabled(true)
    }

    private fun showError(e: Throwable) {
        progress.visibility = View.GONE
        result.alpha = 1f
        error.visibility = View.VISIBLE
        error.text = getString(R.string.error_format, e.describe())
        if (current == null) {
            result.visibility = View.GONE
            copy.visibility = View.GONE
            replace.visibility = View.GONE
            toneButton.visibility = View.GONE
        }
        setActionsEnabled(true)
    }

    private fun setActionsEnabled(enabled: Boolean) {
        listOf(copy, replace, toneButton, retry).forEach { it.isEnabled = enabled }
    }

    private fun formatNotes(list: List<Note>): CharSequence {
        val sb = SpannableStringBuilder()
        list.forEachIndexed { i, note ->
            if (i > 0) sb.append("\n")
            val start = sb.length
            sb.append(note.term)
            sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append(" — ").append(note.meaning)
        }
        return sb
    }

    private fun copyText(text: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val MAX_CHARS = 5_000
        const val COLLAPSED_LINES = 3
    }
}
