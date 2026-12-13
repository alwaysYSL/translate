package io.github.alwaysysl.terjemah

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

/** Settings plus a box for translating typed or pasted text. */
class MainActivity : Activity() {

    private lateinit var settings: Settings
    private lateinit var geminiKey: EditText
    private lateinit var groqKey: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)

        val input = findViewById<EditText>(R.id.input)
        findViewById<Button>(R.id.translate).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isNotEmpty()) {
                save()
                startActivity(
                    Intent(this, TranslateActivity::class.java)
                        .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
                        .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true),
                )
            }
        }

        geminiKey = findViewById(R.id.gemini_key)
        groqKey = findViewById(R.id.groq_key)
        geminiKey.setText(settings.geminiKey)
        groqKey.setText(settings.groqKey)

        setupKeyRow(
            test = R.id.gemini_test, link = R.id.gemini_link, status = R.id.gemini_status,
            keyUrl = "https://aistudio.google.com/apikey",
        ) { GeminiEngine(geminiKey.text.toString().trim()) }
        setupKeyRow(
            test = R.id.groq_test, link = R.id.groq_link, status = R.id.groq_status,
            keyUrl = "https://console.groq.com/keys",
        ) { GroqEngine(groqKey.text.toString().trim()) }
    }

    override fun onPause() {
        super.onPause()
        save()
    }

    private fun save() {
        settings.geminiKey = geminiKey.text.toString()
        settings.groqKey = groqKey.text.toString()
    }

    private fun setupKeyRow(test: Int, link: Int, status: Int, keyUrl: String, engine: () -> Engine) {
        val statusView = findViewById<TextView>(status)
        val testButton = findViewById<Button>(test)
        findViewById<Button>(link).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(keyUrl)))
        }
        testButton.setOnClickListener {
            save()
            val e = engine()
            testButton.isEnabled = false
            statusView.setText(R.string.testing)
            Background.run({ e.translate(TEST_TEXT, Tone.AUTO) }) { outcome ->
                testButton.isEnabled = true
                statusView.text = outcome.fold(
                    { getString(R.string.test_ok, it.text) },
                    { getString(R.string.test_failed, it.describe()) },
                )
            }
        }
    }

    private companion object {
        const val TEST_TEXT = "I'm not gonna sugarcoat it."
    }
}
