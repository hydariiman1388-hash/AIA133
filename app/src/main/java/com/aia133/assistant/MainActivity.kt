
package com.aia133.assistant

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.Color
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : Activity() {

    private val serverUrl =
        "http://192.168.42.25:8765/chat"

    private lateinit var conversation: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: Button
    private lateinit var tts: TextToSpeech

    private var ttsReady = false

    private val micPermissionCode = 101
    private val speechRequestCode = 102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts.setLanguage(Locale("fa", "IR"))
                ttsReady =
                    result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }

        createInterface()
    }

    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 18)
            setBackgroundColor(Color.rgb(245, 247, 250))
        }

        val title = TextView(this).apply {
            text = "AIA133"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 45, 75))
            setPadding(8, 12, 8, 18)
        }

        root.addView(title)

        scroll = ScrollView(this)

        conversation = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 12, 8, 12)
        }

        scroll.addView(conversation)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        input = EditText(this).apply {
            hint = "پیامت را بنویس..."
            textSize = 16f
            setSingleLine(false)
        }

        root.addView(input)

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val micButton = Button(this).apply {
            text = "🎤 میکروفون"
            setOnClickListener {
                startVoiceInput()
            }
        }

        sendButton = Button(this).apply {
            text = "ارسال"
            setOnClickListener {
                sendMessage()
            }
        }

        buttons.addView(
            micButton,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        buttons.addView(
            sendButton,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        root.addView(buttons)

        setContentView(root)

        addMessage("AIA133: سلام! من آماده‌ام. چطور می‌توانم کمک کنم؟")
    }

    private fun addMessage(message: String) {

        val textView = TextView(this).apply {
            text = message
            textSize = 16f
            setTextColor(Color.BLACK)
            setPadding(12, 12, 12, 12)
        }

        conversation.addView(textView)

        scroll.post {
            scroll.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun sendMessage() {

        val message = input.text.toString().trim()

        if (message.isEmpty()) return

        input.text.clear()

        addMessage("شما: $message")

        sendButton.isEnabled = false

        addMessage("AIA133: در حال دریافت پاسخ...")

        Thread {

            var answer = ""

            try {

                val url = URL(serverUrl)
                val connection =
                    url.openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 60000
                connection.doOutput = true

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                val json = JSONObject()
                json.put("message", message)

                connection.outputStream.use {
                    it.write(json.toString().toByteArray(Charsets.UTF_8))
                }

                val status = connection.responseCode

                val responseStream =
                    if (status in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }

                val response = responseStream.bufferedReader(
                    Charsets.UTF_8
                ).use {
                    it.readText()
                }

                val result = JSONObject(response)

                answer = result.optString(
                    "reply",
                    result.optString("error", "پاسخی دریافت نشد.")
                )

                connection.disconnect()

            } catch (e: Exception) {

                answer = "خطا در اتصال به سرور: ${e.message}"

            }

            runOnUiThread {

                addMessage("AIA133: $answer")

                if (ttsReady) {
                    tts.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "AIA133_RESPONSE"
                    )
                }

                sendButton.isEnabled = true
            }

        }.start()
    }

    private fun startVoiceInput() {

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO),
                micPermissionCode
            )
            return
        }

        launchSpeechRecognizer()
    }

    private fun launchSpeechRecognizer() {

        try {

            val intent = Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            )

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "fa-IR"
            )

            intent.putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "صحبت کن..."
            )

            startActivityForResult(
                intent,
                speechRequestCode
            )

        } catch (e: Exception) {

            addMessage("AIA133: سرویس تشخیص صدا در دسترس نیست.")

        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == micPermissionCode) {

            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                launchSpeechRecognizer()
            } else {
                addMessage("AIA133: اجازه استفاده از میکروفون داده نشد.")
            }
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == speechRequestCode &&
            resultCode == RESULT_OK
        ) {

            val results = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val spokenText = results?.firstOrNull()

            if (!spokenText.isNullOrBlank()) {
                input.setText(spokenText)
                sendMessage()
            }
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }

        super.onDestroy()
    }
}

