package de.mackerts.telefon.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.ContactRepo
import de.mackerts.telefon.avatarPalette
import de.mackerts.telefon.initials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Colours used by the call screen (iOS look). */
object IOS {
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF3B30)
    val Gray = Color(0xFF8E8E93)
}

/**
 * Colours of the main app. Switches live between dark and light
 * (reading [light] inside composition makes everything recompose on change).
 */
object UI {
    private val lightState = androidx.compose.runtime.mutableStateOf(false)
    var light: Boolean
        get() = lightState.value
        set(v) { lightState.value = v }

    val Bg get() = if (light) Color(0xFFF2F2F5) else Color(0xFF09090B)
    val Surface get() = if (light) Color(0xFFFFFFFF) else Color(0xFF151519)
    val Surface2 get() = if (light) Color(0xFFEBEBEF) else Color(0xFF1F1F25)
    val Surface3 get() = if (light) Color(0xFFDFDFE5) else Color(0xFF2A2A31)
    val Stroke get() = if (light) Color(0x14000000) else Color(0x14FFFFFF)
    val Text get() = if (light) Color(0xFF111114) else Color(0xFFF4F4F5)
    val Text2 get() = if (light) Color(0xFF6B6B76) else Color(0xFF9B9BA6)
    val Text3 get() = if (light) Color(0xFFA1A1AA) else Color(0xFF63636E)
    val Accent get() = if (light) Color(0xFF16A34A) else Color(0xFF3DDC84)
    val AccentDark = Color(0xFF16A34A)
    val Missed get() = if (light) Color(0xFFE5484D) else Color(0xFFFF5C5C)
    val AccentGradient = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A)))
    /** Text/icons on top of UI.Text-coloured fills (e.g. active chip). */
    val OnText get() = if (light) Color.White else Color(0xFF111114)
}

@Composable
fun rememberPhoto(uri: Uri?, maxSize: Int = 1440): Bitmap? {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, uri, maxSize) {
        value = uri?.let { withContext(Dispatchers.IO) { ContactRepo.loadBitmap(ctx, it, maxSize) } }
    }
    return bmp
}

/**
 * Round avatar: photo, otherwise initials on a gradient
 * (colourful per name in the app, neutral grey on the call screen).
 */
@Composable
fun Avatar(name: String?, photo: Uri?, size: Dp, modifier: Modifier = Modifier, colorful: Boolean = true) {
    val bmp = rememberPhoto(photo, maxSize = (size.value * 3).toInt().coerceAtLeast(96))
    val brush = if (colorful) {
        val (a, b) = avatarPalette(name)
        Brush.linearGradient(listOf(Color(a), Color(b)))
    } else Brush.verticalGradient(listOf(Color(0xFFA5ABB8), Color(0xFF858994)))
    Box(
        modifier.size(size).clip(CircleShape).background(brush),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), null, Modifier.size(size), contentScale = ContentScale.Crop)
        } else {
            val ini = initials(name)
            if (ini.isNotEmpty()) {
                Text(ini, color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.SemiBold)
            } else {
                Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
            }
        }
    }
}


/** Content scrolling out at the top fades away softly instead of being cut off hard. */
fun Modifier.fadeTopEdge(height: Dp = 56.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val h = height.toPx()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.35f to Color.Black.copy(alpha = 0.35f), 1f to Color.Black, startY = 0f, endY = h),
            size = androidx.compose.ui.geometry.Size(size.width, h),
            blendMode = BlendMode.DstIn,
        )
    }
