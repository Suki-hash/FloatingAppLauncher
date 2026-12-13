package com.example.floatinglauncher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsHelper
    private lateinit var tvPermissionStatus: TextView
    private lateinit var btnGrantPermission: Button
    private lateinit var etPackageName: EditText
    private lateinit var etDelaySeconds: EditText
    private lateinit var tvSizeLabel: TextView
    private lateinit var seekWidth: SeekBar
    private lateinit var seekHeight: SeekBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsHelper(this)

        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        btnGrantPermission = findViewById(R.id.btnGrantPermission)
        etPackageName = findViewById(R.id.etPackageName)
        etDelaySeconds = findViewById(R.id.etDelaySeconds)
        tvSizeLabel = findViewById(R.id.tvSizeLabel)
        seekWidth = findViewById(R.id.seekWidth)
        seekHeight = findViewById(R.id.seekHeight)

        etPackageName.setText(prefs.targetPackage)
        etDelaySeconds.setText(prefs.delaySeconds.toString())

        syncSizeSlidersFromPrefs()

        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val w = PrefsHelper.MIN_WIDTH_DP + seekWidth.progress
                    val h = PrefsHelper.MIN_HEIGHT_DP + seekHeight.progress
                    prefs.windowWidthDp = w
                    prefs.windowHeightDp = h
                    updateSizeLabel(w, h)
                    notifyServiceLayoutUpdate()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekWidth.setOnSeekBarChangeListener(seekListener)
        seekHeight.setOnSeekBarChangeListener(seekListener)

        btnGrantPermission.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnPickApp).setOnClickListener {
            showInstalledAppsDialog()
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            saveInputs()
        }

        findViewById<Button>(R.id.btnStartFloating).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (saveInputs(showToast = false)) {
                requestNotificationPermissionIfNeeded()
                val intent = Intent(this, FloatingWindowService::class.java)
                ContextCompat.startForegroundService(this, intent)
                Toast.makeText(this, "悬浮窗已开启", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnStopFloating).setOnClickListener {
            val intent = Intent(this, FloatingWindowService::class.java).apply {
                action = FloatingWindowService.ACTION_STOP
            }
            startService(intent)
            Toast.makeText(this, "悬浮窗已关闭", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnResetWindow).setOnClickListener {
            prefs.resetWindow()
            syncSizeSlidersFromPrefs()
            notifyServiceLayoutUpdate()
            Toast.makeText(this, "已重置悬浮窗位置与大小", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
        syncSizeSlidersFromPrefs()
    }

    private fun updatePermissionStatus() {
        val granted = Settings.canDrawOverlays(this)
        tvPermissionStatus.text = if (granted) {
            "悬浮窗权限：已授予"
        } else {
            "悬浮窗权限：未授予（开启前请先授权）"
        }
        btnGrantPermission.isEnabled = !granted
    }

    private fun syncSizeSlidersFromPrefs() {
        val w = prefs.windowWidthDp
        val h = prefs.windowHeightDp
        seekWidth.progress = (w - PrefsHelper.MIN_WIDTH_DP).coerceIn(0, seekWidth.max)
        seekHeight.progress = (h - PrefsHelper.MIN_HEIGHT_DP).coerceIn(0, seekHeight.max)
        updateSizeLabel(w, h)
    }

    private fun updateSizeLabel(w: Int, h: Int) {
        tvSizeLabel.text = "悬浮窗大小 (宽 x 高 dp)：$w x $h"
    }

    private fun notifyServiceLayoutUpdate() {
        val intent = Intent(this, FloatingWindowService::class.java).apply {
            action = FloatingWindowService.ACTION_UPDATE_LAYOUT
        }
        try {
            startService(intent)
        } catch (_: Exception) {
        }
    }

    private fun saveInputs(showToast: Boolean = true): Boolean {
        val pkg = etPackageName.text.toString().trim()
        val delayStr = etDelaySeconds.text.toString().trim()
        val delay = delayStr.toFloatOrNull()
        if (delay == null || delay < 0f) {
            Toast.makeText(this, "请输入有效的时间（大于等于 0 的数字）", Toast.LENGTH_SHORT).show()
            return false
        }
        prefs.targetPackage = pkg
        prefs.delaySeconds = delay
        if (showToast) {
            Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show()
        }
        return true
    }

    private fun showInstalledAppsDialog() {
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, 0)
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val pkg = info.activityInfo.packageName
                label to pkg
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }

        if (apps.isEmpty()) {
            Toast.makeText(this, "未获取到可启动的应用列表", Toast.LENGTH_SHORT).show()
            return
        }

        val items = apps.map { "${it.first}\n(${it.second})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("选择目标应用")
            .setItems(items) { _, which ->
                etPackageName.setText(apps[which].second)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }
}
