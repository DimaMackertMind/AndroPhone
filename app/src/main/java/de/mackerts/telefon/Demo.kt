package de.mackerts.telefon

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.provider.CallLog

/**
 * Demo mode for anonymous screenshots: made-up contacts and calls, abstract pictures instead of photos.
 * Only switched on by `adb shell am start -n de.mackerts.telefon/.MainActivity --ez demo true`,
 * lives in memory only (gone after the app is closed). Never touches real data.
 */
object Demo {
    @Volatile var on = false

    private data class P(val name: String, val numbers: List<Pair<String, String>>, val starred: Boolean, val art: Int?)

    // Numbers from the range reserved for film/TV (030 23125 xxx) – nobody real.
    private val people = listOf(
        P("Anna Berger", listOf("+49 30 23125101" to "Mobil", "+49 30 23125102" to "Arbeit"), true, 0),
        P("Ben Krüger", listOf("+49 30 23125110" to "Mobil"), true, 1),
        P("Clara Wolf", listOf("+49 30 23125120" to "Mobil"), true, 2),
        P("David Schulz", listOf("+49 30 23125130" to "Mobil"), false, null),
        P("Elena Fischer", listOf("+49 30 23125140" to "Mobil"), true, 3),
        P("Felix Wagner", listOf("+49 30 23125150" to "Privat"), false, 4),
        P("Greta Hoffmann", listOf("+49 30 23125160" to "Mobil"), false, null),
        P("Jonas Becker", listOf("+49 30 23125170" to "Mobil"), false, 5),
        P("Lea Richter", listOf("+49 30 23125180" to "Mobil"), true, null),
        P("Max Neumann", listOf("+49 30 23125190" to "Arbeit"), false, null),
        P("Mia Lange", listOf("+49 30 23125200" to "Mobil"), false, 6),
        P("Nina Schwarz", listOf("+49 30 23125210" to "Mobil"), false, null),
        P("Paul Zimmermann", listOf("+49 30 23125220" to "Mobil"), false, 7),
        P("Sophie Braun", listOf("+49 30 23125230" to "Mobil"), false, null),
        P("Tim Hartmann", listOf("+49 30 23125240" to "Privat"), false, null),
        P("Zu Hause", listOf("+49 30 23125250" to "Festnetz"), true, 8),
    )

    private fun id(i: Int) = 900_000L + i
    private fun art(i: Int?) = i?.let { Uri.parse("demo://art/$it") }

    fun contacts(starredOnly: Boolean): List<Contact> = people.mapIndexed { i, p ->
        Contact(id(i), "demo$i", p.name, art(p.art), art(p.art), p.starred)
    }.filter { !starredOnly || it.starred }.sortedBy { it.name }

    fun numbers(contactId: Long): List<PhoneNumber> =
        people.getOrNull((contactId - 900_000L).toInt())?.numbers?.mapIndexed { i, (n, l) -> PhoneNumber(n, l, i == 0) } ?: emptyList()

    fun dialEntries(): List<Triple<Long, String, Pair<String, String>>> =
        people.flatMapIndexed { i, p -> p.numbers.map { Triple(id(i), p.name, it) } }

    fun match(number: String): ContactMatch? {
        val digits = number.filter { it.isDigit() }
        people.forEachIndexed { i, p ->
            p.numbers.firstOrNull { (n, _) -> n.filter { it.isDigit() } == digits }?.let { (_, label) ->
                return ContactMatch(id(i), p.name, art(p.art), label, "demo$i", p.starred)
            }
        }
        return null
    }

    fun photoFor(contactId: Long): Uri? = art(people.getOrNull((contactId - 900_000L).toInt())?.art)

    fun recents(): List<RecentCall> {
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        fun r(i: Int, type: Int, ago: Long, count: Int = 1, wifi: Boolean = false, unknown: String? = null): RecentCall {
            val p = people.getOrNull(i)
            return RecentCall(
                number = unknown ?: p!!.numbers.first().first, name = if (unknown != null) null else p!!.name,
                label = if (unknown != null) null else p!!.numbers.first().second, type = type, date = now - ago,
                photoUri = if (unknown != null) null else art(p!!.art), count = count, wifi = wifi,
            )
        }
        val IN = CallLog.Calls.INCOMING_TYPE; val OUT = CallLog.Calls.OUTGOING_TYPE; val MISS = CallLog.Calls.MISSED_TYPE
        return listOf(
            r(0, IN, 1 * h / 3, wifi = true),
            r(15, OUT, 2 * h, count = 2),
            r(2, MISS, 4 * h),
            r(-1, IN, 5 * h, unknown = "+49 30 23125999"),
            r(1, OUT, 26 * h, wifi = true),
            r(4, IN, 29 * h, count = 3),
            r(7, MISS, 31 * h),
            r(10, OUT, 52 * h),
            r(5, IN, 75 * h, wifi = true),
            r(8, OUT, 99 * h, count = 2),
            r(12, IN, 123 * h),
        )
    }

    /** Abstract, soft "photo" – colourful blurred blobs, no people. */
    fun art(uri: Uri, maxSize: Int): Bitmap? {
        val n = uri.lastPathSegment?.toIntOrNull() ?: return null
        val palettes = listOf(
            intArrayOf(0xFFFFB199.toInt(), 0xFFFF0844.toInt(), 0xFFFFD86F.toInt()),
            intArrayOf(0xFF89F7FE.toInt(), 0xFF66A6FF.toInt(), 0xFFB8F1C8.toInt()),
            intArrayOf(0xFFF6D365.toInt(), 0xFFFDA085.toInt(), 0xFFFF9A9E.toInt()),
            intArrayOf(0xFFA18CD1.toInt(), 0xFFFBC2EB.toInt(), 0xFF8EC5FC.toInt()),
            intArrayOf(0xFF43E97B.toInt(), 0xFF38F9D7.toInt(), 0xFFF9F586.toInt()),
            intArrayOf(0xFF30CFD0.toInt(), 0xFF330867.toInt(), 0xFF6A85B6.toInt()),
            intArrayOf(0xFFFF9A8B.toInt(), 0xFFFF6A88.toInt(), 0xFFFF99AC.toInt()),
            intArrayOf(0xFF2B5876.toInt(), 0xFF4E4376.toInt(), 0xFF96E6A1.toInt()),
            intArrayOf(0xFFFAD0C4.toInt(), 0xFFFFD1FF.toInt(), 0xFFC2E9FB.toInt()),
        )
        val pal = palettes[n % palettes.size]
        val w = maxSize.coerceAtMost(900); val hgt = (w * 1.25f).toInt()
        val bmp = Bitmap.createBitmap(w, hgt, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), hgt.toFloat(), pal[0], pal[1], Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), hgt.toFloat(), p)
        val rnd = java.util.Random(n * 7919L)
        repeat(5) { k ->
            val cx = rnd.nextFloat() * w; val cy = rnd.nextFloat() * hgt
            val rad = w * (0.35f + rnd.nextFloat() * 0.5f)
            val col = pal[(k + 1) % pal.size]
            p.shader = RadialGradient(cx, cy, rad, intArrayOf(col, Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))), null, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, rad, p)
        }
        return bmp
    }
}
