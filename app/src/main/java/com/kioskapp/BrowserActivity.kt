package com.kioskapp

import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class BrowserActivity : AppCompatActivity() {

    // Lista de sites proibidos (pode ser uma lista branca também, permitindo apenas alguns)
    private val BLOCKED_SITES = listOf("facebook.com", "instagram.com", "youtube.com", "tiktok.com")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_browser)

        val webView = findViewById<WebView>(R.id.webView)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)

        webView.settings.javaScriptEnabled = true
        
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: ""
                
                // Verifica se a URL contém algum site bloqueado
                val isBlocked = BLOCKED_SITES.any { url.contains(it) }
                
                if (isBlocked) {
                    Toast.makeText(this@BrowserActivity, "Site bloqueado pelas políticas educacionais.", Toast.LENGTH_SHORT).show()
                    return true // Intercepta e não deixa carregar
                }
                return false // Deixa carregar normalmente
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
            }
        }

        // Página inicial padrão do navegador
        webView.loadUrl("https://www.google.com")

        // Regra para o botão de "Voltar" do Android navegar no WebView
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }
}
