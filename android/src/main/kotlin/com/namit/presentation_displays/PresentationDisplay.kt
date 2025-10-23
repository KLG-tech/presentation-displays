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
import io.flutter.embedding.android.FlutterView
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

            // ✅ Full WebView only
            "web" -> {
                webView = createWebView("https://pub.dev/").also {
                    setContentView(it)
                }
            }

            // ✅ Row-stack (Flutter full, WebView nimpa sisi kanan)
            "split" -> {
                val root = FrameLayout(context).apply {
                    layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
                setContentView(root)

                // FlutterView → full screen di bawah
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

                // WebView → nimpa kanan sebagian
                webView = createWebView("https://flutter.dev")
                val screenWidth = context.resources.displayMetrics.widthPixels
                val screenHeight = context.resources.displayMetrics.heightPixels

                val overlayWidth = (screenWidth * 0.4).toInt() // misal: 40% layar kanan
                val webViewParams = FrameLayout.LayoutParams(
                        overlayWidth,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
                webViewParams.marginStart = screenWidth - overlayWidth // posisikan di kanan

                webView?.setBackgroundColor(Color.WHITE) // ubah ke TRANSPARENT kalau mau tembus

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
    private fun createWebView(initialUrl: String = "https://flutter.dev"): WebView {
        val webView = WebView(context).apply {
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

                    // 1️⃣ Tambah meta viewport kalau gak ada
                    view?.evaluateJavascript(
                            """
                    (function() {
                        if (!document.querySelector('meta[name=viewport]')) {
                            var meta = document.createElement('meta');
                            meta.name = 'viewport';
                            meta.content = 'width=device-width, height=device-height, initial-scale=1.0, maximum-scale=1.0, user-scalable=no';
                            document.head.appendChild(meta);
                        }

                        // 2️⃣ Hilangkan margin dan scroll
                        document.body.style.margin = '0';
                        document.body.style.padding = '0';
                        document.body.style.overflow = 'hidden';
                        document.documentElement.style.height = '100%';
                        document.documentElement.style.width = '100%';

                        // 3️⃣ Scale semua gambar biar full ke layar proporsional
                        var imgs = document.getElementsByTagName('img');
                        for (var i = 0; i < imgs.length; i++) {
                            var img = imgs[i];
                            img.style.width = '100vw';
                            img.style.height = '100vh';
                            img.style.objectFit = 'contain'; // atau 'cover' kalau mau isi penuh
                            img.style.display = 'block';
                            img.style.margin = '0';
                        }

                        // 4️⃣ Kalau carousel pakai container tertentu, paksa container-nya juga full
                        var carousels = document.querySelectorAll('.carousel, .swiper, .slider');
                        for (var j = 0; j < carousels.length; j++) {
                            var c = carousels[j];
                            c.style.width = '100vw';
                            c.style.height = '100vh';
                            c.style.overflow = 'hidden';
                        }

                        console.log('✅ Force scale done');
                    })();
                    """.trimIndent(),
                            null
                    )

                    // 5️⃣ (opsional) bantu scale via Android side (backup)
                    view?.setInitialScale(100)
                }
            }

            loadUrl(initialUrl)
        }
        return webView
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
