package com.prayergratitude.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        val prefs = getSharedPreferences(PrayerAlarmScheduler.PREFS_NAME, MODE_PRIVATE)
        prefs.edit().putString(PrayerAlarmScheduler.KEY_AUDIO_URI, uri.toString()).apply()
        val displayName = uri.lastPathSegment ?: "Đã chọn file âm thanh"
        webView.evaluateJavascript("window.onNativeAudioPicked && window.onNativeAudioPicked(${org.json.JSONObject.quote(displayName)});", null)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        webView = WebView(this)
        setContentView(webView)

        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(NativeBridge(), "AndroidBridge")
        webView.loadUrl("file:///android_asset/index.html")

        PrayerAlarmScheduler.rescheduleAll(this)
    }

    inner class NativeBridge {
        @JavascriptInterface
        fun saveSlots(slotsJson: String) {
            val prefs = getSharedPreferences(PrayerAlarmScheduler.PREFS_NAME, MODE_PRIVATE)
            prefs.edit().putString(PrayerAlarmScheduler.KEY_SLOTS_JSON, slotsJson).apply()
            PrayerAlarmScheduler.rescheduleAll(this@MainActivity)
        }

        @JavascriptInterface
        fun setPrayerMode(mode: String) {
            val prefs = getSharedPreferences(PrayerAlarmScheduler.PREFS_NAME, MODE_PRIVATE)
            val normalized = if (mode == "group") "group" else "private"
            prefs.edit().putString(PrayerAlarmScheduler.KEY_PRAYER_MODE, normalized).apply()
        }

        @JavascriptInterface
        fun pickAudioFile() {
            runOnUiThread {
                pickAudioLauncher.launch(arrayOf("audio/*"))
            }
        }
    }
}
