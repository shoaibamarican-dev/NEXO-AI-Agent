package com.nexo.agent

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {

    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView

    private val bg = Color.rgb(9, 14, 29)
    private val panel = Color.rgb(19, 28, 49)
    private val blue = Color.rgb(40, 170, 255)
    private val white = Color.WHITE

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(panel, 22)
        }

        header.addView(text("NEXO AI", 26f, blue, true))
        header.addView(text("YOUR PERSONAL MOBILE AGENT", 11f, white))
        header.addView(
            text("● SYSTEM ONLINE  |  VERSION 1.0.0", 11f,
                Color.rgb(80, 220, 160))
        )

        root.addView(
            header,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(14)
            }
        )

        scroll = ScrollView(this)
        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(12))
        }

        scroll.addView(messages)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val inputPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = rounded(panel, 18)
        }

        input = EditText(this).apply {
            hint = "Type your command..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 14f
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE
            maxLines = 3
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = null
        }

        val send = Button(this).apply {
            text = "SEND"
            setTextColor(Color.WHITE)
            background = rounded(blue, 14)
            setOnClickListener {
                val command = input.text.toString().trim()
                if (command.isNotEmpty()) {
                    input.setText("")
                    handleCommand(command)
                }
            }
        }

        inputPanel.addView(
            input,
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        inputPanel.addView(
            send,
            LinearLayout.LayoutParams(dp(85), dp(48))
        )

        root.addView(
            inputPanel,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(10)
            }
        )

        setContentView(root)

        addMessage(
            "NEXO",
            "Assalam-o-Alaikum! Main NEXO hoon. Apna task likho. " +
            "Main abhi basic commands aur gallery picker support karta hoon.",
            false
        )
    }

    private fun addMessage(
        sender: String,
        message: String,
        user: Boolean
    ) {
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(
                if (user) Color.rgb(20, 76, 125) else panel, 18
            )
        }

        bubble.addView(
            text(sender, 11f, blue, true)
        )
        bubble.addView(
            text(message, 14f, white)
        )

        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (user) Gravity.END else Gravity.START
            setPadding(0, dp(5), 0, dp(5))
            addView(
                bubble,
                LinearLayout.LayoutParams(-2, -2).apply {
                    weight = 0f
                }
            )
        }

        messages.addView(wrapper)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun handleCommand(command: String) {
        addMessage("YOU", command, true)

        val lower = command.lowercase()

        when {
            lower == "/help" || lower == "help" -> {
                addMessage(
                    "NEXO",
                    "Available commands:\\n" +
                    "/help - Show commands\\n" +
                    "/status - System status\\n" +
                    "/gallery - Select a video\\n" +
                    "open gallery - Open video picker",
                    false
                )
            }

            lower == "/status" -> {
                addMessage(
                    "NEXO",
                    "System operational. Chat UI active. " +
                    "AI cloud connection abhi configure nahi hui.",
                    false
                )
            }

            lower == "/gallery" ||
            lower.contains("open gallery") ||
            lower.contains("select video") ||
            lower.contains("video select") -> {
                openGallery()
            }

            else -> {
                addMessage(
                    "NEXO",
                    "Command receive ho gayi! Is version mein " +
                    "AI brain abhi connect nahi hai. Agle development " +
                    "steps mein AI integration add karenge.",
                    false
                )
            }
        }
    }

    private fun openGallery() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "video/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, 101)
        } catch (e: Exception) {
            addMessage("NEXO", "Gallery open nahi ho saki.", false)
        }
    }

    @Deprecated("Legacy result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 101 && resultCode == RESULT_OK) {
            if (data?.data != null) {
                addMessage(
                    "NEXO",
                    "Video successfully select ho gayi! " +
                    "Abhi upload integration configure nahi hui.",
                    false
                )
            }
        }
    }
}
