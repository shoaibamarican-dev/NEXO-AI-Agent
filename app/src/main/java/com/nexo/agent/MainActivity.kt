package com.nexo.agent

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.inputmethod.EditorInfo
import android.widget.Toast

private data class NexoTheme(
    val title: String,
    val background: Int,
    val backgroundDeep: Int,
    val panel: Int,
    val panelAlt: Int,
    val accent: Int,
    val accent2: Int,
    val text: Int,
    val muted: Int,
    val userBubble: Int,
    val botBubble: Int,
    val border: Int
)

private data class ChatItem(val sender: String, val message: String, val isUser: Boolean)

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val chatHistory = mutableListOf<ChatItem>()

    private val blueTheme = NexoTheme(
        "NEON BLUE", Color.rgb(5, 10, 23), Color.rgb(8, 22, 45),
        Color.rgb(15, 26, 48), Color.rgb(20, 37, 66),
        Color.rgb(0, 205, 255), Color.rgb(59, 104, 255),
        Color.WHITE, Color.rgb(151, 173, 205), Color.rgb(17, 72, 117),
        Color.rgb(15, 30, 55), Color.rgb(27, 85, 135)
    )
    private val whiteTheme = NexoTheme(
        "CLEAN WHITE", Color.rgb(239, 244, 251), Color.rgb(226, 234, 246),
        Color.WHITE, Color.rgb(246, 249, 253), Color.rgb(31, 104, 224),
        Color.rgb(78, 144, 255), Color.rgb(20, 31, 50), Color.rgb(103, 119, 143),
        Color.rgb(220, 235, 255), Color.rgb(255, 255, 255), Color.rgb(211, 222, 238)
    )
    private val redTheme = NexoTheme(
        "RED CORE", Color.rgb(16, 7, 14), Color.rgb(35, 8, 19),
        Color.rgb(34, 17, 29), Color.rgb(52, 20, 38), Color.rgb(255, 55, 95),
        Color.rgb(255, 116, 75), Color.WHITE, Color.rgb(201, 160, 175),
        Color.rgb(91, 23, 49), Color.rgb(39, 19, 32), Color.rgb(132, 34, 68)
    )

    private var activeTheme = blueTheme
    private var chatColumn: LinearLayout? = null
    private var chatScroll: ScrollView? = null
    private var inputBox: EditText? = null
    private var orbView: NexoOrbView? = null
    private var dashboardShown = false

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = blueTheme.background
        window.navigationBarColor = blueTheme.background
        showSplash()
    }

    private fun makeRounded(color: Int, radius: Int, strokeColor: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = true
        }
    }

    private fun showSplash() {
        val page = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(blueTheme.background, Color.rgb(2, 6, 18), blueTheme.backgroundDeep)
            )
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val icon = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = 0f
        }
        content.addView(icon, LinearLayout.LayoutParams(dp(224), dp(224)))
        val name = label("NEXO AI AGENT", 23f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.14f
            setPadding(0, dp(22), 0, dp(5))
            alpha = 0f
        }
        content.addView(name)
        val tagline = label("YOUR MOBILE COMMAND INTELLIGENCE", 10f, Color.rgb(91, 211, 255), true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
            alpha = 0f
        }
        content.addView(tagline)
        val progress = ProgressGlowView(this, blueTheme.accent).apply {
            alpha = 0f
        }
        content.addView(progress, LinearLayout.LayoutParams(-1, dp(5)).apply {
            topMargin = dp(34)
            leftMargin = dp(24)
            rightMargin = dp(24)
        })
        val status = label("INITIALIZING NEXO CORE  •  PLEASE WAIT", 10f, blueTheme.muted).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.06f
            setPadding(0, dp(14), 0, 0)
            alpha = 0f
        }
        content.addView(status)
        page.addView(content, FrameLayout.LayoutParams(-1, -1))
        setContentView(page)

        icon.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(850)
            .setInterpolator(OvershootInterpolator()).start()
        name.animate().alpha(1f).setStartDelay(260).setDuration(650).start()
        tagline.animate().alpha(1f).setStartDelay(520).setDuration(650).start()
        progress.animate().alpha(1f).setStartDelay(650).setDuration(500).start()
        status.animate().alpha(1f).setStartDelay(800).setDuration(500).start()
        progress.startProgress()
        handler.postDelayed({
            if (!isFinishing && !dashboardShown) {
                dashboardShown = true
                showDashboard()
            }
        }, 2850)
    }

    private fun showDashboard() {
        window.statusBarColor = activeTheme.background
        window.navigationBarColor = activeTheme.background
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(10), dp(15), dp(9))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(activeTheme.background, activeTheme.backgroundDeep, activeTheme.background)
            )
        }

        // Top identity and actual device-network indicator.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(12), dp(8))
            background = makeRounded(activeTheme.panel, 20, activeTheme.border)
        }
        val smallIcon = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        header.addView(smallIcon, LinearLayout.LayoutParams(dp(49), dp(49)))
        val brandColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brandColumn.addView(label("NEXO", 21f, activeTheme.text, true))
        brandColumn.addView(label("AI MOBILE AGENT", 9f, activeTheme.muted, true))
        header.addView(brandColumn, LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = dp(9)
        })
        val networkLabel = label(if (hasInternetConnection()) "● SYSTEM ONLINE" else "● SYSTEM OFFLINE", 10f,
            if (hasInternetConnection()) Color.rgb(65, 226, 160) else activeTheme.accent, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = makeRounded(activeTheme.panelAlt, 30, activeTheme.border)
        }
        header.addView(networkLabel)
        root.addView(header, LinearLayout.LayoutParams(-1, -2))

        // Animated command core / 3D-style orb.
        val corePanel = FrameLayout(this).apply {
            background = makeRounded(activeTheme.panel, 24, activeTheme.border)
            clipToOutline = true
        }
        orbView = NexoOrbView(this, activeTheme.accent, activeTheme.accent2)
        corePanel.addView(orbView, FrameLayout.LayoutParams(-1, dp(174)))
        val coreCaption = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), dp(12))
        }
        coreCaption.addView(label("NEXO COMMAND CORE", 12f, activeTheme.text, true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.13f
        })
        coreCaption.addView(label("AI LINK: NOT CONNECTED  •  LOCAL MODE READY", 9f, activeTheme.muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        })
        val captionParams = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        corePanel.addView(coreCaption, captionParams)
        root.addView(corePanel, LinearLayout.LayoutParams(-1, dp(222)).apply {
            topMargin = dp(12)
        })

        // Quick actions are horizontal, scrollable command shortcuts.
        val quickTitle = label("QUICK COMMANDS", 10f, activeTheme.muted, true).apply {
            letterSpacing = 0.12f
            setPadding(dp(3), dp(12), 0, dp(7))
        }
        root.addView(quickTitle)
        val quickScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val quickRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        quickRow.addView(commandChip("▣  SELECT VIDEO") { runQuickCommand("select video") })
        quickRow.addView(commandChip("✦  WRITE CAPTION") { runQuickCommand("write a caption") })
        quickRow.addView(commandChip("#  HASHTAGS") { runQuickCommand("generate hashtags") })
        quickRow.addView(commandChip("?  HELP") { runQuickCommand("help") })
        quickScroll.addView(quickRow)
        root.addView(quickScroll, LinearLayout.LayoutParams(-1, dp(42)))

        // Message stream.
        val chatHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3), dp(12), dp(3), dp(6))
        }
        chatHeader.addView(label("LIVE COMMAND STREAM", 10f, activeTheme.muted, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        val clear = label("CLEAR", 9f, activeTheme.accent, true).apply {
            setPadding(dp(10), dp(5), dp(5), dp(5))
            setOnClickListener {
                chatHistory.clear()
                chatColumn?.removeAllViews()
                addMessage("NEXO", "Command stream cleared. NEXO is ready for your next task.", false)
            }
        }
        chatHeader.addView(clear)
        root.addView(chatHeader)

        chatScroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            background = makeRounded(activeTheme.backgroundDeep, 18, activeTheme.border)
        }
        chatColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(10))
        }
        chatScroll?.addView(chatColumn)
        root.addView(chatScroll, LinearLayout.LayoutParams(-1, 0, 1f))

        // Animated composer.
        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(7), dp(7), dp(7))
            background = makeRounded(activeTheme.panel, 19, activeTheme.border)
        }
        val attach = label("＋", 23f, activeTheme.accent, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { openVideoPicker() }
        }
        composer.addView(attach, LinearLayout.LayoutParams(dp(40), dp(46)))
        inputBox = EditText(this).apply {
            hint = "Send a command to NEXO..."
            setHintTextColor(activeTheme.muted)
            setTextColor(activeTheme.text)
            textSize = 14f
            maxLines = 3
            minLines = 1
            imeOptions = EditorInfo.IME_ACTION_SEND
            setSingleLine(false)
            setPadding(dp(7), dp(8), dp(7), dp(8))
            background = null
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendCurrentCommand()
                    true
                } else false
            }
        }
        composer.addView(inputBox, LinearLayout.LayoutParams(0, -2, 1f))
        val send = label("➤", 20f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = makeRounded(activeTheme.accent, 14)
            setOnClickListener {
                animateSend(this)
                sendCurrentCommand()
            }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(48), dp(46)))
        root.addView(composer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) })

        // Bottom navigation shortcuts.
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, 0)
        }
        bottom.addView(navItem("⌂  CHAT", true) { chatScroll?.post { chatScroll?.fullScroll(View.FOCUS_DOWN) } },
            LinearLayout.LayoutParams(0, dp(38), 1f))
        bottom.addView(navItem("◈  THEMES", false) { showThemePicker() },
            LinearLayout.LayoutParams(0, dp(38), 1f))
        bottom.addView(navItem("⚙  SETTINGS", false) { showSettings() },
            LinearLayout.LayoutParams(0, dp(38), 1f))
        root.addView(bottom)

        setContentView(root)
        if (chatHistory.isEmpty()) {
            addMessage("NEXO", "Assalam-o-Alaikum! Main NEXO hoon. Apna command likho ya neeche quick command select karo. Abhi local mode active hai; real AI service abhi connect nahi hui.", false)
        } else {
            chatHistory.forEach { addMessageView(it, false, false) }
        }
        orbView?.startMotion()
    }

    private fun hasInternetConnection(): Boolean {
        return try {
            val manager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = manager.activeNetwork ?: return false
            val caps = manager.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun commandChip(value: String, action: () -> Unit): TextView {
        return label(value, 10f, activeTheme.text, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(13), 0, dp(13), 0)
            background = makeRounded(activeTheme.panelAlt, 13, activeTheme.border)
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(-2, dp(36)).apply { rightMargin = dp(7) }
        }
    }

    private fun navItem(value: String, selected: Boolean, action: () -> Unit): TextView {
        return label(value, 9f, if (selected) activeTheme.accent else activeTheme.muted, true).apply {
            gravity = Gravity.CENTER
            background = makeRounded(if (selected) activeTheme.panelAlt else Color.TRANSPARENT, 12)
            setOnClickListener { action() }
        }
    }

    private fun animateSend(view: View) {
        view.animate().scaleX(0.88f).scaleY(0.88f).setDuration(80).withEndAction {
            view.animate().scaleX(1f).scaleY(1f).setDuration(130).start()
        }.start()
    }

    private fun sendCurrentCommand() {
        val command = inputBox?.text?.toString()?.trim().orEmpty()
        if (command.isEmpty()) return
        inputBox?.setText("")
        addMessage("YOU", command, true)
        handler.postDelayed({ handleCommand(command) }, 280)
    }

    private fun runQuickCommand(command: String) {
        addMessage("YOU", command, true)
        handler.postDelayed({ handleCommand(command) }, 280)
    }

    private fun addMessage(sender: String, message: String, isUser: Boolean) {
        val item = ChatItem(sender, message, isUser)
        chatHistory.add(item)
        addMessageView(item, true, !isUser)
    }

    private fun addMessageView(item: ChatItem, animate: Boolean, typeText: Boolean) {
        val column = chatColumn ?: return
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (item.isUser) Gravity.END else Gravity.START
            setPadding(0, dp(4), 0, dp(5))
        }
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(9), dp(12), dp(10))
            background = makeRounded(if (item.isUser) activeTheme.userBubble else activeTheme.botBubble, 16,
                if (item.isUser) activeTheme.accent2 else activeTheme.border)
        }
        val sender = label(if (item.isUser) "YOU  •  SENT" else "NEXO  •  MESSAGE INCOMING", 9f,
            if (item.isUser) activeTheme.accent else activeTheme.accent2, true)
        sender.letterSpacing = 0.06f
        bubble.addView(sender)
        val body = label("", 13f, activeTheme.text).apply {
            setPadding(0, dp(4), 0, 0)
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        bubble.addView(body)
        row.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { width = (resources.displayMetrics.widthPixels * 0.78f).toInt() })
        column.addView(row)

        if (animate) {
            row.alpha = 0f
            row.translationY = dp(14).toFloat()
            row.animate().alpha(1f).translationY(0f).setDuration(320).start()
        }
        if (typeText) {
            body.text = ""
            val chars = item.message.toCharArray()
            var index = 0
            val typing = object : Runnable {
                override fun run() {
                    if (index < chars.size) {
                        body.append(chars[index].toString())
                        index++
                        chatScroll?.post { chatScroll?.fullScroll(View.FOCUS_DOWN) }
                        handler.postDelayed(this, 14)
                    }
                }
            }
            handler.postDelayed(typing, 160)
        } else {
            body.text = item.message
        }
        chatScroll?.post { chatScroll?.fullScroll(View.FOCUS_DOWN) }
    }

    private fun handleCommand(raw: String) {
        val command = raw.lowercase()
        when {
            command == "help" || command == "/help" -> respond(
                "Commands you can try:\n• select video — open your video picker\n• status — check device/network state\n• themes — choose Blue, White, or Red\n• settings — view agent connection status\n\nWriting captions and advanced AI tasks need an AI service connection."
            )
            command == "status" || command == "/status" -> respond(
                "NEXO UI: READY\nDevice network: ${if (hasInternetConnection()) "CONNECTED" else "NOT CONNECTED"}\nAI cloud service: NOT CONNECTED\nVideo picker: AVAILABLE\nThemes and animated chat: ACTIVE"
            )
            command.contains("theme") || command.contains("look") -> showThemePicker()
            command.contains("setting") -> showSettings()
            command.contains("gallery") || command.contains("select video") ||
                command.contains("choose video") || command.contains("attach video") -> openVideoPicker()
            command.contains("caption") || command.contains("hashtag") || command.contains("title") ||
                command.contains("summar") || command.contains("translate") -> respond(
                    "Task received. Is feature ke liye real AI engine connect karna zaroori hai. Abhi NEXO local demo mode mein hai, isliye main fake AI result nahi banaunga. Settings mein connection status dekh sakte ho."
                )
            else -> respond(
                "Command receive ho gayi: \"$raw\"\nMain abhi local mode mein hoon. Video picker, status, themes aur help ready hain. Natural-language AI tasks ke liye secure AI service next integration step hai."
            )
        }
    }

    private fun respond(message: String) {
        addMessage("NEXO", message, false)
    }

    private fun openVideoPicker() {
        try {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "video/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(pick, 210)
        } catch (_: Exception) {
            respond("Video picker open nahi ho saka. Android file picker is device par available nahi hai.")
        }
    }

    @Deprecated("Legacy activity result callback for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 210 && resultCode == RESULT_OK && data?.data != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    data.data!!,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some document providers do not offer persistable permissions.
            }
            respond("Video successfully selected. File stays on your device; NEXO has not uploaded or shared it.")
        }
    }

    private fun showThemePicker() {
        val choices = arrayOf("Neon Blue — original NEXO", "Clean White — bright minimal", "Red Core — dark red")
        AlertDialog.Builder(this)
            .setTitle("Choose NEXO theme")
            .setItems(choices) { _, which ->
                activeTheme = when (which) {
                    1 -> whiteTheme
                    2 -> redTheme
                    else -> blueTheme
                }
                showDashboard()
                Toast.makeText(this, "${activeTheme.title} theme applied", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun showSettings() {
        AlertDialog.Builder(this)
            .setTitle("NEXO • SYSTEM SETTINGS")
            .setMessage(
                "Interface engine: ACTIVE\nAnimated message stream: ACTIVE\nLauncher icon: INSTALLED\nTheme engine: 3 THEMES\n\nDevice network: ${if (hasInternetConnection()) "CONNECTED" else "NOT CONNECTED"}\nAI cloud engine: NOT CONNECTED\n\nReal AI tasks require a secure backend/API connection. Cross-app actions and social publishing require official APIs, user approval, and supported Android permissions. NEXO will not claim those features are active until configured."
            )
            .setPositiveButton("OK", null)
            .setNeutralButton("SHOW HELP") { _, _ -> respond("Try: select video, status, themes, or help. Real AI connection is not configured yet.") }
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        orbView?.stopMotion()
    }
}

private class ProgressGlowView(context: android.content.Context, private val glow: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var progress = 0f
    private var animator: ValueAnimator? = null
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val y = height / 2f
        paint.color = Color.rgb(31, 49, 78)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(0f, y - height / 2f, width.toFloat(), y + height / 2f, height.toFloat(), height.toFloat(), paint)
        paint.color = glow
        canvas.drawRoundRect(0f, y - height / 2f, width * progress, y + height / 2f, height.toFloat(), height.toFloat(), paint)
    }
    fun startProgress() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2450
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            start()
        }
    }
}

private class NexoOrbView(
    context: android.content.Context,
    private val accent: Int,
    private val accentTwo: Int
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rotation = 0f
    private var pulse = 0f
    private var spinAnimator: ValueAnimator? = null
    private var pulseAnimator: ValueAnimator? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f - dp(5)
        val radius = minOf(width * 0.20f, height * 0.43f)

        // Diffuse energy glow behind the core.
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(cx, cy, radius * 2.0f,
            intArrayOf(withAlpha(accent, 75), withAlpha(accentTwo, 23), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 2.0f, paint)
        paint.shader = null

        // Rotating elliptical energy rings.
        val ringRect = RectF(cx - radius * 1.65f, cy - radius * 0.62f,
            cx + radius * 1.65f, cy + radius * 0.62f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(3).toFloat()
        paint.shader = SweepGradient(cx, cy,
            intArrayOf(Color.TRANSPARENT, accent, Color.WHITE, accentTwo, Color.TRANSPARENT), null)
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        canvas.drawOval(ringRect, paint)
        canvas.restore()
        paint.shader = null

        val secondRect = RectF(cx - radius * 1.35f, cy - radius * 0.94f,
            cx + radius * 1.35f, cy + radius * 0.94f)
        paint.color = withAlpha(accentTwo, 150)
        paint.strokeWidth = dp(1).toFloat() * 1.5f
        canvas.save()
        canvas.rotate(-rotation * 0.58f, cx, cy)
        canvas.drawOval(secondRect, paint)
        canvas.restore()

        // Sphere shading gives the core a glassy 3D appearance.
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(cx - radius * 0.32f, cy - radius * 0.42f,
            radius * 1.52f,
            intArrayOf(Color.WHITE, accent, accentTwo, Color.rgb(4, 13, 33)),
            floatArrayOf(0f, 0.18f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * (0.92f + pulse * 0.035f), paint)
        paint.shader = null

        // Glossy highlight and inner core.
        paint.color = withAlpha(Color.WHITE, 150)
        canvas.drawOval(RectF(cx - radius * 0.55f, cy - radius * 0.73f,
            cx + radius * 0.05f, cy - radius * 0.48f), paint)
        paint.color = withAlpha(accent, 185)
        canvas.drawCircle(cx + radius * 0.18f, cy + radius * 0.12f, radius * 0.17f, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(cx + radius * 0.18f, cy + radius * 0.12f, radius * 0.055f, paint)

        // Small orbiting nodes.
        for (i in 0..2) {
            val angle = Math.toRadians((rotation + i * 120.0).toDouble())
            val nodeX = cx + kotlin.math.cos(angle).toFloat() * radius * 1.55f
            val nodeY = cy + kotlin.math.sin(angle).toFloat() * radius * 0.55f
            paint.color = if (i % 2 == 0) Color.WHITE else accent
            canvas.drawCircle(nodeX, nodeY, dp(3).toFloat(), paint)
            paint.color = withAlpha(accent, 80)
            canvas.drawCircle(nodeX, nodeY, dp(7).toFloat(), paint)
        }
    }

    fun startMotion() {
        if (spinAnimator?.isRunning == true) return
        spinAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 12500
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { rotation = it.animatedValue as Float; invalidate() }
            start()
        }
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1700
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { pulse = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun stopMotion() {
        spinAnimator?.cancel()
        pulseAnimator?.cancel()
        spinAnimator = null
        pulseAnimator = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    override fun onDetachedFromWindow() {
        stopMotion()
        super.onDetachedFromWindow()
    }
}
