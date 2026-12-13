package com.example.floatinglauncher

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: PrefsHelper
    private var floatingView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var tvStatus: TextView? = null
    private var countDownTimer: CountDownTimer? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = PrefsHelper(this)
        startForeground(NOTIFICATION_ID, createNotification())
        showFloatingWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_UPDATE_LAYOUT -> updateWindowFromPrefs()
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
        floatingView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        floatingView = null
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    private fun pxToDp(px: Int): Int {
        return (px / resources.displayMetrics.density).roundToInt()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingWindow() {
        if (floatingView != null) return

        val view = LayoutInflater.from(this).inflate(R.layout.layout_floating_window, null)
        tvStatus = view.findViewById(R.id.tvFloatingStatus)
        val resizeHandle = view.findViewById<View>(R.id.tvResizeHandle)

        val params = WindowManager.LayoutParams(
            dpToPx(prefs.windowWidthDp),
            dpToPx(prefs.windowHeightDp),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.windowX
            y = prefs.windowY
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).roundToInt()
                    val dy = (event.rawY - initialTouchY).roundToInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(view, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        prefs.windowX = params.x
                        prefs.windowY = params.y
                    } else {
                        onFloatingClicked()
                    }
                    true
                }
                else -> false
            }
        }

        var startW = 0
        var startH = 0
        var resizeTouchX = 0f
        var resizeTouchY = 0f

        resizeHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startW = params.width
                    startH = params.height
                    resizeTouchX = event.rawX
                    resizeTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - resizeTouchX).roundToInt()
                    val dy = (event.rawY - resizeTouchY).roundToInt()
                    val newW = (startW + dx).coerceIn(
                        dpToPx(PrefsHelper.MIN_WIDTH_DP),
                        dpToPx(PrefsHelper.MAX_WIDTH_DP)
                    )
                    val newH = (startH + dy).coerceIn(
                        dpToPx(PrefsHelper.MIN_HEIGHT_DP),
                        dpToPx(PrefsHelper.MAX_HEIGHT_DP)
                    )
                    params.width = newW
                    params.height = newH
                    windowManager.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    prefs.windowWidthDp = pxToDp(params.width)
                    prefs.windowHeightDp = pxToDp(params.height)
                    true
                }
                else -> false
            }
        }

        windowManager.addView(view, params)
        floatingView = view
        layoutParams = params
    }

    private fun updateWindowFromPrefs() {
        val view = floatingView ?: return
        val params = layoutParams ?: return
        params.x = prefs.windowX
        params.y = prefs.windowY
        params.width = dpToPx(prefs.windowWidthDp)
        params.height = dpToPx(prefs.windowHeightDp)
        windowManager.updateViewLayout(view, params)
    }

    private fun onFloatingClicked() {
        val targetPkg = prefs.targetPackage
        if (targetPkg.isBlank()) {
            Toast.makeText(this, "请先在应用内设置目标包名", Toast.LENGTH_SHORT).show()
            return
        }

        val delayMs = (prefs.delaySeconds * 1000f).roundToInt().toLong()
        countDownTimer?.cancel()

        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)

        if (delayMs <= 0L) {
            launchTargetApp(targetPkg)
            return
        }

        countDownTimer = object : CountDownTimer(delayMs, 200L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = ((millisUntilFinished + 999L) / 1000L).toInt()
                tvStatus?.text = "${sec}s"
            }

            override fun onFinish() {
                tvStatus?.text = "回桌面"
                launchTargetApp(targetPkg)
            }
        }.start()
    }

    private fun launchTargetApp(targetPkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(targetPkg)
        if (launchIntent == null) {
            Toast.makeText(this, "未找到可启动的应用: $targetPkg", Toast.LENGTH_LONG).show()
            return
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        startActivity(launchIntent)
    }

    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "悬浮窗服务",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("悬浮跳转助手运行中")
            .setContentText("点击悬浮窗可返回桌面并定时打开目标应用")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "floating_launcher_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_UPDATE_LAYOUT = "com.example.floatinglauncher.UPDATE_LAYOUT"
        const val ACTION_STOP = "com.example.floatinglauncher.STOP"
    }
}
