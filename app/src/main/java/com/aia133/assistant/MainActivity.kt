package com.aia133.assistant

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var conversation: LinearLayout
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
        }

        val title = TextView(this).apply {
            text = "SARA AI  •  AIA133"
            textSize = 24f
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val scroll = ScrollView(this)
        conversation = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 20, 8, 20)
        }
        scroll.addView(conversation)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        input = EditText(this).apply { hint = "پیامت را بنویس..." }
        root.addView(input)

        val send = Button(this).apply {
            text = "ارسال"
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    addMessage("شما: $message")
                    addMessage("AIA133: رابط چت آماده است؛ برای پاسخ هوشمند باید سرور را راه‌اندازی و نشانی آن را متصل کنیم.")
                    input.text.clear()
                }
            }
        }
        root.addView(send)
        setContentView(root)
        addMessage("سلام! من AIA133 هستم. چطور می‌توانم کمک کنم؟")
    }

    private fun addMessage(message: String) {
        conversation.addView(TextView(this).apply {
            text = message
            textSize = 16f
            setPadding(8, 12, 8, 12)
        })
    }
}
