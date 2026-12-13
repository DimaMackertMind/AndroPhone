package de.mackerts.telefon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri

private val PALETTES = listOf(
    0xFF6366F1 to 0xFF8B5CF6, // indigo → violet
    0xFF0EA5E9 to 0xFF2563EB, // sky → blue
    0xFF14B8A6 to 0xFF059669, // teal → emerald
    0xFFF59E0B to 0xFFEA580C, // amber → orange
    0xFFEC4899 to 0xFFDB2777, // pink
    0xFFF43F5E to 0xFFBE123C, // rose
    0xFF84CC16 to 0xFF16A34A, // lime → green
    0xFFA855F7 to 0xFF7C3AED, // purple
)

/** Stable gradient colours for a name. */
fun avatarPalette(name: String?): Pair<Long, Long> =
    PALETTES[((name ?: "").hashCode() and 0x7fffffff) % PALETTES.size]

fun initials(name: String?): String {
    if (name.isNullOrBlank() || name.none { it.isLetter() }) return ""
    val parts = name.trim().split(Regex("\\s+")).filter { it.first().isLetter() }
    return when {
        parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}"
        parts.size == 1 -> parts[0].first().toString()
        else -> ""
    }.uppercase()
}

/** Round avatar bitmap for notifications: contact photo or coloured initials. */
fun avatarBitmap(ctx: Context, name: String?, photo: Uri?, size: Int = 192): Bitmap {
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    val r = size / 2f
    val src = photo?.let { ContactRepo.loadBitmap(ctx, it, size * 2) }
    if (src != null) {
        val scale = size.toFloat() / minOf(src.width, src.height)
        val shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(android.graphics.Matrix().apply {
                setScale(scale, scale)
                postTranslate((size - src.width * scale) / 2f, (size - src.height * scale) / 2f)
            })
        }
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
    } else {
        val (a, b) = avatarPalette(name)
        c.drawCircle(r, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), a.toInt(), b.toInt(), Shader.TileMode.CLAMP)
        })
        val text = initials(name).ifEmpty { "?" }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = size * 0.38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(text, r, r - (p.descent() + p.ascent()) / 2, p)
    }
    return out
}
