package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

/** Shows course pages and their videos without leaving the app. */
class WebActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var fullScreen: View? = null
    private var exitFullScreen: WebChromeClient.CustomViewCallback? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(URL).orEmpty()
        if (!url.startsWith("https://") && !url.startsWith("http://")) return finish()
        val root = FrameLayout(this).apply { fitsSystemWindows = true }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    fullScreen = view
                    exitFullScreen = callback
                    root.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }

                override fun onHideCustomView() {
                    fullScreen?.let(root::removeView)
                    fullScreen = null
                }
            }
            // Files the page offers for download are handed to the system.
            setDownloadListener { link, _, _, _, _ ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
            }
            loadUrl(url)
        }
        root.addView(web)
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    fullScreen != null -> exitFullScreen?.onCustomViewHidden()
                    web.canGoBack() -> web.goBack()
                    else -> finish()
                }
            }
        })
    }

    override fun onPause() {
        super.onPause()
        if (::web.isInitialized) web.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::web.isInitialized) web.onResume()
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    companion object {
        private const val URL = "url"
        fun open(context: Context, url: String) {
            context.startActivity(Intent(context, WebActivity::class.java).putExtra(URL, url))
        }
    }
}
