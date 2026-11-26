package com.zeriklabs.connect

import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun CameraStreamPlayer(
    streamUrl: String,
    modifier: Modifier
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                webViewClient = WebViewClient()
                settings.apply {
                    javaScriptEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                setBackgroundColor(android.graphics.Color.BLACK)
                tag = streamUrl
                loadDataWithBaseURL(null, buildStreamHtml(streamUrl), "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != streamUrl) {
                webView.tag = streamUrl
                webView.loadDataWithBaseURL(null, buildStreamHtml(streamUrl), "text/html", "UTF-8", null)
            }
        },
        modifier = modifier
    )
}

private fun buildStreamHtml(streamUrl: String): String = """
    <!DOCTYPE html>
    <html>
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
        <style>
            html, body {
                margin: 0;
                padding: 0;
                width: 100%;
                height: 100%;
                background-color: #000000;
                display: flex;
                justify-content: center;
                align-items: center;
                overflow: hidden;
            }
            img {
                width: 100%;
                height: 100%;
                object-fit: cover;
            }
        </style>
    </head>
    <body>
        <img src="$streamUrl" />
    </body>
    </html>
""".trimIndent()
