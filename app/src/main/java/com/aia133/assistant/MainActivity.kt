
package com.aia133.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : Activity() {

    // آدرس جدید سرور
    private val serverUrl =
        "http://192.168.42.144:8765/chat"

    private val bgColor = Color.rgb(5, 9, 18)
    private val panelColor = Color.rgb(13, 21, 35)
    private val blue = Color.rgb(0, 174, 255)
    private val cyan = Color.rgb(0, 225, 255)
    private val white = Color.rgb(235, 245, 255)
    private val muted = Color.rgb(125, 150, 180)

    private lateinit var conversation: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var sendButton: TextView
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech

    private var ttsReady = false
    private var busy = false

    private val micPermissionCode = 101
    private val speechRequestCode = 102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        window.decorView.systemUiVisibility = 0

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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidth: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeWidth > 0) {
                setStroke(dp(strokeWidth), strokeColor)
            }
        }
    }

    private fun createInterface() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(bgColor)
        }

        // HEADER

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(10), dp(4), dp(16))
        }

        val logo = TextView(this).apply {
            text = "A"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(blue, Color.rgb(20, 65, 150))
            ).apply {
                cornerRadius = dp(16).toFloat()
            }

            layoutParams = LinearLayout.LayoutParams(
                dp(54),
                dp(54)
            )
        }

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        val title = TextView(this).apply {
            text = "AIA133"
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
        }

        val subtitle = TextView(this).apply {
            text = "SMART AI ASSISTANT"
            textSize = 10f
            letterSpacing = 0.16f
            setTextColor(blue)
        }

        titleBox.addView(title)
        titleBox.addView(subtitle)

        header.addView(logo)
        header.addView(titleBox)

        val statusBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(panelColor, 20, blue, 1)
            setPadding(dp(10), dp(7), dp(10), dp(7))
        }

        val dot = TextView(this).apply {
            text = "●"
            textSize = 10f
            setTextColor(Color.rgb(40, 220, 150))
        }

        statusText = TextView(this).apply {
            text = "آماده"
            textSize = 11f
            setTextColor(white)
            setPadding(dp(5), 0, 0, 0)
        }

        statusBox.addView(dot)
        statusBox.addView(statusText)

        header.addView(
            statusBox,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginStart = dp(8)
            }
        )

        root.addView(header)

        // DIVIDER

        val divider = View(this).apply {
            setBackgroundColor(Color.rgb(20, 75, 115))
        }

        root.addView(
            divider,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            )
        )

        // CHAT AREA

        scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        conversation = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(4), dp(18), dp(4), dp(18))
        }

        scroll.addView(conversation)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // INPUT AREA

        val inputPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(
                panelColor,
                22,
                Color.rgb(25, 75, 115),
                1
            )
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }

        input = EditText(this).apply {
            hint = "پیامت را اینجا بنویس..."
            textSize = 15f
            setTextColor(white)
            setHintTextColor(muted)
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            textDirection = View.TEXT_DIRECTION_RTL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = null
            minLines = 1
            maxLines = 4
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        inputPanel.addView(
            input,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val micButton = TextView(this).apply {
            text = "🎙"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(cyan)
            background = rounded(
                Color.rgb(15, 35, 55),
                14,
                blue,
                1
            )

            setOnClickListener {
                startVoiceInput()
            }
        }

        actions.addView(
            micButton,
            LinearLayout.LayoutParams(dp(52), dp(48)).apply {
                marginEnd = dp(8)
            }
        )

        sendButton = TextView(this).apply {
            text = "ارسال  ➤"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)

            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.rgb(0, 115, 210),
                    Color.rgb(0, 195, 255)
                )
            ).apply {
                cornerRadius = dp(14).toFloat()
            }

            setOnClickListener {
                sendMessage()
            }
        }

        actions.addView(
            sendButton,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            )
        )

        inputPanel.addView(actions)

        root.addView(
            inputPanel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val footer = TextView(this).apply {
            text = "AIA133  •  FUTURE INTELLIGENCE"
            textSize = 9f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(12), 0, dp(3))
        }

        root.addView(footer)

        setContentView(root)

        addMessage(
            "سلام! من AIA133 هستم. چطور می‌توانم کمکت کنم؟",
            false
        )
    }

    private fun addMessage(
        message: String,
        fromUser: Boolean
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (fromUser) {
                Gravity.START
            } else {
                Gravity.END
            }
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val bubble = TextView(this).apply {
            text = message
            textSize = 15f
            setTextColor(white)
            gravity = Gravity.RIGHT
            textDirection = View.TEXT_DIRECTION_RTL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            maxWidth = dp(290)

            background = if (fromUser) {
                rounded(
                    Color.rgb(12, 48, 78),
                    18,
                    blue,
                    1
                )
            } else {
                rounded(
                    Color.rgb(17, 27, 43),
                    18,
                    Color.rgb(25, 85, 125),
                    1
                )
            }
        }

        row.addView(
            bubble,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        conversation.addView(
            row,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        )

        scroll.post {
            scroll.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun sendMessage() {

        if (busy) return

        val message = input.text.toString().trim()

        if (message.isEmpty()) return

        input.text.clear()

        addMessage(message, true)

        busy = true
        sendButton.isEnabled = false
        sendButton.alpha = 0.55f
        statusText.text = "در حال پاسخ..."

        addMessage("در حال دریافت پاسخ...", false)

        Thread {

            var answer: String

            try {

                val connection =
                    URL(serverUrl).openConnection()
                        as HttpURLConnection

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
                    it.write(
                        json.toString().toByteArray(Charsets.UTF_8)
                    )
                }

                val code = connection.responseCode

                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream?.bufferedReader(
                    Charsets.UTF_8
                )?.use {
                    it.readText()
                } ?: ""

                connection.disconnect()

                val result = JSONObject(response)

                answer = result.optString(
                    "reply",
                    result.optString(
                        "error",
                        "پاسخی دریافت نشد."
                    )
                )

            } catch (e: Exception) {

                answer =
                    "ارتباط با سرور برقرار نشد. لطفاً اتصال شبکه را بررسی کن."

            }

            runOnUiThread {

                if (conversation.childCount > 0) {
                    conversation.removeViewAt(
                        conversation.childCount - 1
                    )
                }

                addMessage(answer, false)

                if (ttsReady) {
                    tts.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "AIA133_RESPONSE"
                    )
                }

                busy = false
                sendButton.isEnabled = true
                sendButton.alpha = 1f
                statusText.text = "آماده"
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

            addMessage(
                "سرویس تشخیص صدا در دسترس نیست.",
                false
            )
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
                addMessage(
                    "برای استفاده از میکروفون باید اجازه دسترسی بدهی.",
                    false
                )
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
