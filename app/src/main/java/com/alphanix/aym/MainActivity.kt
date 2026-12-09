package com.alphanix.aym

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: BackgroundWebView
    private var cachedInjectScript: String = ""

    private var musicService: MusicPlaybackService? = null
    private var isServiceBound = false

//    private val allowedAuthHosts = setOf(
//        "accounts.google.com",
//        "myaccount.google.com",
//        "consent.google.com",
//        "www.google.com"
//    )

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicPlaybackService.LocalBinder
            musicService = binder.getService()
            isServiceBound = true

            musicService?.onMediaCommand = { jsCommand ->
                runOnUiThread {
                    if (::webView.isInitialized) {
                        webView.evaluateJavascript(jsCommand, null)
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isServiceBound = false
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun onPlaybackStateChanged(jsonStr: String) {
            try {
                val obj = JSONObject(jsonStr)
                val title = obj.optString("title", "YouTube Music")
                val artist = obj.optString("artist", "")
                val artwork = obj.optString("artwork", "")
                val isPlaying = obj.optBoolean("isPlaying", false)
                val duration = obj.optLong("duration", 0L)
                val position = obj.optLong("position", 0L)

                musicService?.updatePlaybackState(title, artist, artwork, isPlaying, duration, position)
            } catch (_: Exception) {}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rootView = findViewById<View>(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        requestNotificationPermission()
        startAndBindMusicService()

        cachedInjectScript = assets.open("inject.js").bufferedReader().use { it.readText() }

        webView = findViewById(R.id.webView)
        setupWebView()
        setupBackNavigation()

        if (savedInstanceState == null) {
            webView.loadUrl("https://music.youtube.com")
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        }

        webView.addJavascriptInterface(WebAppInterface(), "AndroidBridge")

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(
                webView,
                cachedInjectScript,
                setOf("https://music.youtube.com")
            )
        }

        webView.webChromeClient = WebChromeClient()

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                view?.evaluateJavascript(cachedInjectScript, null)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                try {
                    CookieManager.getInstance().flush()
                } catch (_: Exception) {}
                if (cachedInjectScript.isNotEmpty()) {
                    view?.evaluateJavascript(cachedInjectScript, null)
                }
            }

//            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
//                val host = request?.url?.host?.lowercase() ?: return false
//                if (host.contains("play.google.com")) return true
//                val isAllowed = host == "music.youtube.com" ||
//                        host.endsWith(".music.youtube.com") ||
//                        host == "m.youtube.com" ||
//                        host.endsWith(".youtube.com") ||
//                        host == "google.com" ||
//                        host.endsWith(".google.com") ||
//                        host.endsWith(".googleapis.com") ||
//                        host.endsWith(".gstatic.com")
//                return !isAllowed
//            }
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false

                // فقط لینک‌های وب (http / https) را داخل WebView باز می‌کنیم
                if (scheme != "http" && scheme != "https") {
                    return true
                }

                val host = uri.host?.lowercase() ?: return false

                if (host.contains("play.google.com")) {
                    return true
                }

                return false
            }
        }
    }

    private fun startAndBindMusicService() {
        val intent = Intent(this, MusicPlaybackService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    moveTaskToBack(true)
                }
            }
        })
    }

    override fun onDestroy() {
        if (isServiceBound) {
            musicService?.onMediaCommand = null
            unbindService(serviceConnection)
            isServiceBound = false
        }
        stopService(Intent(this, MusicPlaybackService::class.java))
        webView.removeJavascriptInterface("AndroidBridge")
        webView.destroy()
        super.onDestroy()
    }
}
