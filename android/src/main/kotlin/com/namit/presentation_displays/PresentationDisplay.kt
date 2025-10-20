package com.namit.presentation_displays

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.flutter.embedding.android.FlutterView
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterEngineCache

class PresentationDisplay(
        context: Context,
        private val tag: String,
        display: Display,
        private val mode: String = "full" // default: full Flutter
) : Presentation(context, display) {

    private var flutterView: FlutterView? = null
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("PresentationDisplay", "Creating presentation with mode=$mode")

        when (mode.lowercase()) {

            // ✅ full webview only
            "web" -> {
                webView = createWebView("https://pub.dev/").also {
                    setContentView(it)
                }
            }

            // ✅ split mode (half Flutter, half WebView)
            "split" -> {
                val root = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }

                val left = FrameLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                }

                val right = FrameLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                }

                root.addView(left)
                root.addView(right)
                setContentView(root)

                // attach flutter engine to left side
                FlutterEngineCache.getInstance().get(tag)?.let { engine ->
                    flutterView = FlutterView(context).apply {
                        attachToFlutterEngine(engine)
                    }
                    left.addView(
                            flutterView,
                            FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                            )
                    )
                } ?: Log.e("PresentationDisplay", "Can't find FlutterEngine with cache name $tag")

                // webview to right side
                createWebView("https://flutter.dev").also {
                    webView = it
                    right.addView(it)
                }
            }

            // ✅ default: full Flutter
            else -> {
                val container = FrameLayout(context).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
                setContentView(container)

                FlutterEngineCache.getInstance().get(tag)?.let { engine ->
                    flutterView = FlutterView(context).apply {
                        attachToFlutterEngine(engine)
                    }
                    container.addView(
                            flutterView,
                            FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                            )
                    )
                } ?: Log.e("PresentationDisplay", "Can't find FlutterEngine with cache name $tag")
            }
        }
    }

    // helper buat bikin webview
    private fun createWebView(initialUrl: String = "https://google.com"): WebView = WebView(context).apply {
        layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        )
        setBackgroundColor(Color.BLACK)
        settings.javaScriptEnabled = true
        webViewClient = WebViewClient()
        loadUrl(initialUrl)
    }

    override fun onStop() {
        super.onStop()
        webView?.let {
            it.stopLoading()
            it.destroy()
        }
        webView = null

        flutterView?.detachFromFlutterEngine()
        flutterView = null
    }

    fun loadUrl(url: String?) {
        if (url.isNullOrEmpty()) return
        webView?.post {
            Log.d("PresentationDisplay", "Loading new URL: $url")
            webView?.loadUrl(url)
        }
    }

}