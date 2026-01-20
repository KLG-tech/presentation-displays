package com.namit.presentation_displays

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Display
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import io.flutter.embedding.android.FlutterView
import io.flutter.embedding.engine.FlutterEngineCache

class PresentationDisplay(
        context: Context,
        private val tag: String,
        display: Display,
        private val mode: String = "full", // default: full Flutter
        private val defaultUrl: String = "https://flutter.dev",
        private val isFullWebview: Boolean = true
) : Presentation(context, display) {

    private var flutterView: FlutterView? = null
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("PresentationDisplay", "Creating presentation with mode=$mode")

        when (mode.lowercase()) {

            // ✅ Full WebView only
            "web" -> {
                webView = createWebView(defaultUrl).also {
                    setContentView(it)
                }
            }

            // ✅ Row-stack overlay (Flutter full, WebView nimpa kanan)
            "split" -> {
                val root = FrameLayout(context).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
                setContentView(root)

                // FlutterView → full screen (background)
                FlutterEngineCache.getInstance().get(tag)?.let { engine ->
                    flutterView = FlutterView(context).apply {
                        attachToFlutterEngine(engine)
                    }
                    root.addView(
                            flutterView,
                            FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                            )
                    )
                } ?: Log.e("PresentationDisplay", "Can't find FlutterEngine with cache name $tag")

                // WebView → overlay kanan sebagian
                webView = createWebView(defaultUrl)
                val screenWidth = context.resources.displayMetrics.widthPixels
                val screenHeight = context.resources.displayMetrics.heightPixels

                val overlayWidth = (screenWidth * 0.5).toInt() // 50% layar kanan
                val toolbarHeightPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        if (isFullWebview) 0f else 56f, // kToolbarHeight Flutter
                        context.resources.displayMetrics
                ).toInt()

                val webViewParams = FrameLayout.LayoutParams(
                        overlayWidth,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ).apply {
                    marginStart = screenWidth - overlayWidth // posisikan di kanan
                    bottomMargin = toolbarHeightPx // 👈 kasih jarak bawah sebesar toolbar
                }

                webView?.setBackgroundColor(Color.WHITE)
                root.addView(webView, webViewParams)
            }

            // ✅ Full Flutter default
            else -> {
                val container = FrameLayout(context)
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

    // ✅ WebView setup (fit ke layar & auto scale)
    private fun createWebView(initialUrl: String = defaultUrl): WebView {
        return WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)

            settings.apply {
                javaScriptEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = false
                displayZoomControls = false
                domStorageEnabled = true
            }

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    // Inject CSS untuk scale & hilangin scroll
                    view?.evaluateJavascript(
                            """
                        (function() {
                            if (!document.querySelector('meta[name=viewport]')) {
                                var meta = document.createElement('meta');
                                meta.name = 'viewport';
                                meta.content = 'width=device-width, initial-scale=1.0, maximum-scale=1.0';
                                document.head.appendChild(meta);
                            }
                            document.body.style.margin = '0';
                            document.body.style.padding = '0';
                            document.body.style.overflow = 'hidden';
                            document.documentElement.style.height = '100%';
                            document.documentElement.style.width = '100%';
                            var imgs = document.getElementsByTagName('img');
                            for (var i = 0; i < imgs.length; i++) {
                                imgs[i].style.width = '100vw';
                                imgs[i].style.height = '100vh';
                                imgs[i].style.objectFit = 'contain';
                            }
                        })();
                        """.trimIndent(), null
                    )
                    view?.setInitialScale(100)
                }
            }

            loadUrl(initialUrl)
        }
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
            webView?.stopLoading()
            webView?.loadUrl(url)
        }
    }
}
