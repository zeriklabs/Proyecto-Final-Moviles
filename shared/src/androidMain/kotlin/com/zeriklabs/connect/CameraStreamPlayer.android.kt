package com.zeriklabs.connect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * Reproductor MJPEG nativo (sin WebView).
 * Lee el stream multipart/x-mixed-replace de la ESP32-CAM, extrae cada JPEG
 * (marcadores FFD8 ... FFD9) y lo dibuja como Bitmap.
 */
@Composable
actual fun CameraStreamPlayer(
    streamUrl: String,
    modifier: Modifier
) {
    val context = LocalContext.current
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var status by remember { mutableStateOf("Conectando a la cámara...") }

    LaunchedEffect(streamUrl) {
        frame = null
        while (isActive) {
            try {
                status = "Conectando a la cámara..."
                readMjpegStream(context, streamUrl) { bmp ->
                    frame = bmp.asImageBitmap()
                }
                status = "Stream finalizado, reconectando..."
            } catch (e: Exception) {
                if (!isActive) break
                Log.e("CameraStream", "Stream error for $streamUrl", e)
                status = "Sin señal ($streamUrl): ${e.message ?: e.javaClass.simpleName}. Reintentando..."
            }
            frame = null
            delay(1000)
        }
    }

    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        val current = frame
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = "Cámara en vivo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(status, color = Color.White, fontSize = 12.sp)
        }
    }
}

/** Busca la red Wi-Fi (aunque no tenga internet) para no salir por datos móviles. */
private fun findWifiNetwork(context: Context): Network? {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
    @Suppress("DEPRECATION")
    return cm.allNetworks.firstOrNull { net ->
        cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
}

private suspend fun readMjpegStream(
    context: Context,
    streamUrl: String,
    onFrame: (Bitmap) -> Unit
) = withContext(Dispatchers.IO) {
    val url = URL(streamUrl)
    val wifi = findWifiNetwork(context)
    val conn = (wifi?.openConnection(url) ?: url.openConnection()) as HttpURLConnection
    val cancelHandle = coroutineContext[Job]?.invokeOnCompletion { runCatching { conn.disconnect() } }
    conn.connectTimeout = 4000
    conn.readTimeout = 5000
    conn.useCaches = false
    conn.setRequestProperty("Connection", "keep-alive")
    try {
        conn.connect()
        if (conn.responseCode != HttpURLConnection.HTTP_OK) {
            throw java.io.IOException("HTTP ${conn.responseCode}")
        }
        Log.d("CameraStream", "Connected to $streamUrl (wifi=${wifi != null})")
        val input: InputStream = BufferedInputStream(conn.inputStream, 64 * 1024)
        val jpeg = ByteArrayOutputStream(64 * 1024)
        var inJpeg = false
        var prev = -1
        var loggedFirst = false

        while (coroutineContext.isActive) {
            val b = input.read()
            if (b == -1) break

            if (!inJpeg) {
                if (prev == 0xFF && b == 0xD8) {
                    inJpeg = true
                    jpeg.reset()
                    jpeg.write(0xFF)
                    jpeg.write(0xD8)
                }
            } else {
                jpeg.write(b)
                if (jpeg.size() > 2 * 1024 * 1024) {
                    inJpeg = false
                    jpeg.reset()
                } else if (prev == 0xFF && b == 0xD9) {
                    inJpeg = false
                    val bytes = jpeg.toByteArray()
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bmp ->
                        if (!loggedFirst) {
                            loggedFirst = true
                            Log.d("CameraStream", "First frame decoded: ${bmp.width}x${bmp.height}")
                        }
                        withContext(Dispatchers.Main) { onFrame(bmp) }
                    }
                }
            }
            prev = b
        }
    } finally {
        cancelHandle?.dispose()
        runCatching { conn.disconnect() }
    }
}
