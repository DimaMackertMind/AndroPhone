package de.mackerts.telefon.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Chooser ("Aus Galerie" / "Im Internet suchen") and the in-app web image search
 * of the caller photo picker. The user long-presses an image in Google Images;
 * it is downloaded and handed to the position editor like a gallery pick.
 */
@Composable
internal fun CallerPhotoPicker.Overlays(name: String) {
    if (choosing) PhotoSourceSheet(
        onGallery = { launchGallery() },
        onWeb = { choosing = false; searchQuery = name.trim() },
        onDismiss = { choosing = false },
    )
    searchQuery?.let { q ->
        WebImageSearch(
            initialQuery = q,
            onCancel = { searchQuery = null },
            onPicked = { bmp -> searchQuery = null; source = bmp },
        )
    }
}

@Composable
private fun PhotoSourceSheet(onGallery: () -> Unit, onWeb: () -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val glass = UI.Surface
    val stroke = Color.White.copy(alpha = if (UI.light) 0.7f else 0.10f)
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(Modifier.padding(horizontal = 10.dp).navigationBarsPadding().padding(bottom = 10.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(glass)
                    .border(0.8.dp, stroke, RoundedCornerShape(26.dp)).blockTouches(),
            ) {
                Text(
                    "Bild wählen", color = UI.Text2, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                SourceRow(Icons.Filled.PhotoLibrary, "Aus Galerie", onGallery)
                SourceRow(Icons.Filled.Language, "Im Internet suchen", onWeb)
            }
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(26.dp)).background(glass)
                    .border(0.8.dp, stroke, RoundedCornerShape(26.dp)).clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Text("Abbrechen", color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun SourceRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(UI.Text.copy(alpha = 0.08f)))
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp).height(54.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(UI.Text.copy(alpha = 0.07f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = UI.Text, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

private fun searchUrl(q: String) =
    // DuckDuckGo: no cookie wall, no tracking of the searched contact names
    "https://duckduckgo.com/?ia=images&iax=images&kp=1&q=" + URLEncoder.encode(q, "UTF-8")

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebImageSearch(initialQuery: String, onCancel: () -> Unit, onPicked: (Bitmap) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(initialQuery) }
    var loading by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    BackHandler {
        val w = web
        if (w != null && w.canGoBack()) w.goBack() else onCancel()
    }

    fun take(src: String?) {
        if (src.isNullOrBlank() || loading) return
        loading = true
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { runCatching { fetchImage(src) }.getOrNull() }
            loading = false
            if (bmp == null) Toast.makeText(ctx, "Bild konnte nicht geladen werden", Toast.LENGTH_SHORT).show()
            else onPicked(bmp)
        }
    }

    Column(Modifier.fillMaxSize().background(UI.Bg).blockTouches()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(UI.Surface)
                    .border(0.8.dp, UI.Text.copy(alpha = 0.06f), RoundedCornerShape(22.dp)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, tint = UI.Text2, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    query, { query = it }, singleLine = true,
                    textStyle = TextStyle(color = UI.Text, fontSize = 16.sp),
                    cursorBrush = SolidColor(UI.Text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { web?.loadUrl(searchUrl(query)) }),
                    modifier = Modifier.weight(1f),
                )
            }
            Box(
                Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(UI.Surface2).clickable(onClick = onCancel)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Abbrechen", color = UI.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
        Text(
            "Bild antippen für eine größere Version, dann gedrückt halten zum Übernehmen",
            color = UI.Text2, fontSize = 12.sp, lineHeight = 15.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                                !(request.url.scheme == "https" || request.url.scheme == "http")
                        }
                        // Long-press an image → take it
                        setOnLongClickListener { v ->
                            val w = v as WebView
                            val hit = w.hitTestResult
                            when (hit.type) {
                                WebView.HitTestResult.IMAGE_TYPE -> { take(hit.extra); true }
                                WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                                    val msg = Handler(Looper.getMainLooper()) { m -> take(m.data.getString("src")); true }.obtainMessage()
                                    w.requestImageRef(msg)
                                    true
                                }
                                else -> false
                            }
                        }
                        isLongClickable = true
                        loadUrl(searchUrl(initialQuery))
                        web = this
                    }
                },
                onRelease = { it.destroy() },
                modifier = Modifier.fillMaxSize(),
            )
            if (loading) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }
}

/** Downloads (or decodes a data: URI) and downsamples to at most ~2048 px. */
private fun fetchImage(src: String): Bitmap? {
    val bytes: ByteArray = if (src.startsWith("data:")) {
        val comma = src.indexOf(',')
        if (comma < 0 || !src.substring(0, comma).contains("base64")) return null
        Base64.decode(src.substring(comma + 1), Base64.DEFAULT)
    } else {
        val conn = URL(src).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000; conn.readTimeout = 10000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) AndroPhone")
        try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf); if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > 15 * 1024 * 1024) return null
                }
                out.toByteArray()
            }
        } finally { conn.disconnect() }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
}

/** Consumes taps so nothing underneath (e.g. a call button) can be hit. */
@Composable
private fun Modifier.blockTouches(): Modifier =
    clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}
