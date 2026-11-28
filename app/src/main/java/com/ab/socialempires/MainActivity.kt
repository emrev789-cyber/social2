
package com.ab.socialempires

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.RenderProcessGoneDetail
import android.widget.FrameLayout
import android.graphics.Color

class MainActivity : Activity() {

    private var webView: WebView? = null
    private lateinit var container: FrameLayout

    private val gameUrl = "https://empires.fbgamesweb.com/"

    @SuppressLint("SetJavaScriptEnabled")
    private fun createGameView(
        url: String,
        savedState: Bundle? = null
    ) {

        val newView = WebView(this)
        webView = newView

        newView.setBackgroundColor(Color.BLACK)
        newView.overScrollMode = View.OVER_SCROLL_NEVER
        newView.isVerticalScrollBarEnabled = false
        newView.isHorizontalScrollBarEnabled = false

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(newView, true)
        }

        newView.settings.apply {

            // Oyun için gerekli
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true

            // Ekran optimizasyonu
            useWideViewPort = true
            loadWithOverviewMode = true

            // Yakınlaştırma
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false

            // Gereksiz özellikler
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)

            allowFileAccess = false
            allowContentAccess = false

            // Medya
            mediaPlaybackRequiresUserGesture = true

            // Önbelleği koru
            cacheMode = android.webkit.WebSettings.LOAD_DEFAULT

            // Görselleri koru, oyun bozulmasın
            loadsImagesAutomatically = true
            blockNetworkImage = false

            // Boşta ön çizimi kapat
            offscreenPreRaster = false
        }

        newView.webChromeClient = WebChromeClient()

        newView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {

                val uri = request.url
                val host = uri.host ?: ""

                val allowed =
                    uri.scheme == "https" &&
                    (host == "fbgamesweb.com" ||
                    host.endsWith(".fbgamesweb.com"))

                if (allowed) return false

                try {
                    startActivity(
                        Intent(Intent.ACTION_VIEW, uri)
                    )
                } catch (_: Exception) {
                }

                return true
            }

            override fun onRenderProcessGone(
                view: WebView,
                detail: RenderProcessGoneDetail
            ): Boolean {

                val lastUrl = view.url
                    ?.takeIf {
                        it.startsWith("https://empires.fbgamesweb.com")
                    } ?: gameUrl

                container.removeView(view)

                view.stopLoading()
                view.webChromeClient = null
                view.destroy()

                if (webView === view) {
                    webView = null
                }

                // Renderer kapandıysa yeni WebView oluştur
                createGameView(lastUrl)

                return true
            }
        }

        container.addView(
            newView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        if (savedState != null) {
            val restored = newView.restoreState(savedState)
            if (restored == null) newView.loadUrl(url)
        } else {
            newView.loadUrl(url)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        hideSystemUi()

        container = FrameLayout(this)
        container.setBackgroundColor(Color.BLACK)

        setContentView(container)

        createGameView(gameUrl, savedInstanceState)
    }

    override fun onPause() {
        webView?.onPause()
        WebView.pauseTimers()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()

        WebView.resumeTimers()
        webView?.onResume()

        hideSystemUi()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onBackPressed() {
        val current = webView

        if (current != null && current.canGoBack()) {
            current.goBack()
        } else {
            super.onBackPressed()
        }
    }

    private fun hideSystemUi() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)

        if (hasFocus) hideSystemUi()
    }

    override fun onDestroy() {
        webView?.let {
            container.removeView(it)
            it.stopLoading()
            it.webChromeClient = null
            it.webViewClient = null
            it.destroy()
        }

        webView = null

        super.onDestroy()
    }
}
