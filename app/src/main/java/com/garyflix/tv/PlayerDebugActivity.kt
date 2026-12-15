package com.garyflix.tv

import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PlayerDebugActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        val incomingUrl = intent?.getStringExtra("url")
            ?: intent?.dataString
            ?: ""

        Toast.makeText(this, "URL recibida: '$incomingUrl'", Toast.LENGTH_LONG).show()

        val urlToLoad = if (incomingUrl.isBlank()) {
            "https://example.com"
        } else {
            incomingUrl
        }

        setupWebView(urlToLoad)
    }

    private fun setupWebView(targetUrl: String) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase()
                return if (scheme == "http" || scheme == "https") {
                    false
                } else {
                    Toast.makeText(
                        this@PlayerDebugActivity,
                        "Esquema no http/https bloqueado: $uri",
                        Toast.LENGTH_LONG
                    ).show()
                    true
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                Toast.makeText(
                    this@PlayerDebugActivity,
                    "Error WebView: ${error?.description}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val parsed = Uri.parse(targetUrl)
        if (parsed.scheme == null) {
            Toast.makeText(this, "URL sin esquema válido: $targetUrl", Toast.LENGTH_LONG).show()
            return
        }

        webView.loadUrl(targetUrl)
    }
}
