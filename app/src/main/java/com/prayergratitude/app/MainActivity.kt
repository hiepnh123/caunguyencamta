package com.prayergratitude.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var lastAudioTarget: String = "private"
    private var activeMediaPlayer: android.media.MediaPlayer? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = fileChooserCallback
        fileChooserCallback = null
        if (callback == null) return@registerForActivityResult

        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data
            val clipData = data?.clipData
            val uris = mutableListOf<Uri>()
            if (clipData != null) {
                for (i in 0 until clipData.itemCount) {
                    clipData.getItemAt(i).uri?.let { uris.add(it) }
                }
            } else {
                data?.data?.let { uris.add(it) }
            }
            // Try persisting read permission for alarm playback
            for (u in uris) {
                try {
                    contentResolver.takePersistableUriPermission(
                        u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
            }
            callback.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        } else {
            callback.onReceiveValue(null)
        }
    }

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
        webView.evaluateJavascript(
            "window.onNativeAudioPicked && window.onNativeAudioPicked(${org.json.JSONObject.quote(displayName)});",
            null
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_player", false)) {
            triggerWebPlayer()
        }
    }

    private fun triggerWebPlayer() {
        webView.post {
            webView.evaluateJavascript("window.onAlarmTrigger && window.onAlarmTrigger();", null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        webView = WebView(this)
        setContentView(webView)

        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (intent?.getBooleanExtra("open_player", false) == true) {
                    triggerWebPlayer()
                }
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = filePathCallback

                val acceptTypes = fileChooserParams?.acceptTypes?.filter { it.isNotBlank() } ?: emptyList()
                val mimeType = if (acceptTypes.isNotEmpty()) acceptTypes[0] else "*/*"

                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = mimeType
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }

                return try {
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    fileChooserCallback = null
                    false
                }
            }
        }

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
getSharedPreferences(PrayerAlarmScheduler.PREFS_NAME, MODE_PRIVATE)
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
