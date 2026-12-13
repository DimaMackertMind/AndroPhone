package de.mackerts.telefon

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.telephony.PhoneNumberUtils
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private fun Context.prefs(name: String) = getSharedPreferences(name, Context.MODE_PRIVATE)

private fun sameNumber(a: String, b: String) =
    a.isNotBlank() && b.isNotBlank() && PhoneNumberUtils.areSamePhoneNumber(a, b, "DE")

// ---------------------------------------------------------------------------
// Quick replies (editable)
// ---------------------------------------------------------------------------

object QuickReplies {
    private val DEFAULTS = listOf(
        "Ich kann gerade nicht sprechen.",
        "Ich rufe dich gleich zurück.",
        "Bin unterwegs, melde mich später.",
        "Bin im Meeting – schreib mir kurz.",
    )

    fun all(ctx: Context): List<String> {
        val raw = ctx.prefs("replies").getString("list", null) ?: return DEFAULTS
        return runCatching { JSONArray(raw).let { a -> List(a.length()) { a.getString(it) } } }.getOrDefault(DEFAULTS)
    }

    fun save(ctx: Context, list: List<String>) {
        ctx.prefs("replies").edit().putString("list", JSONArray(list.filter { it.isNotBlank() }).toString()).apply()
    }

    fun add(ctx: Context, text: String) {
        val t = text.trim(); if (t.isEmpty()) return
        save(ctx, (all(ctx) - t) + t)
    }

    fun remove(ctx: Context, text: String) = save(ctx, all(ctx) - text)
}

// ---------------------------------------------------------------------------
// "Remind me" – call back reminders
// ---------------------------------------------------------------------------

object Reminders {
    private const val CHANNEL = "reminders"

    fun schedule(ctx: Context, number: String, name: String, atMillis: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val id = (number + atMillis).hashCode()
        val pi = PendingIntent.getBroadcast(
            ctx, id,
            Intent(ctx, ReminderReceiver::class.java)
                .putExtra("number", number).putExtra("name", name).putExtra("id", id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
    }

    /** Next "this evening" slot: 19:00 today, or in 3 hours if it's already later. */
    fun eveningMillis(): Long {
        val now = java.time.ZonedDateTime.now()
        val evening = now.with(LocalTime.of(19, 0))
        return (if (evening.isAfter(now.plusMinutes(30))) evening else now.plusHours(3)).toInstant().toEpochMilli()
    }

    fun tomorrowMorningMillis(): Long =
        java.time.ZonedDateTime.now().plusDays(1).with(LocalTime.of(9, 0)).toInstant().toEpochMilli()

    internal fun show(ctx: Context, number: String, name: String, id: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Rückruf-Erinnerungen", NotificationManager.IMPORTANCE_HIGH))
        val match = ContactRepo.lookup(ctx, number)
        val call = PendingIntent.getBroadcast(
            ctx, id + 1,
            Intent(ctx, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_CALL)
                .putExtra(CallActionReceiver.EXTRA_NUMBER, number).putExtra("notif", id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val open = PendingIntent.getActivity(
            ctx, id + 2, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_fg)
            .setLargeIcon(Icon.createWithBitmap(avatarBitmap(ctx, match?.name ?: name, match?.photoUri)))
            .setContentTitle("Zurückrufen: ${match?.name ?: name}")
            .setContentText("Du wolltest dich noch melden.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, R.drawable.ic_launcher_fg), "Jetzt anrufen", call).build())
            .build()
        nm.notify(id, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val number = intent.getStringExtra("number") ?: return
        Reminders.show(context, number, intent.getStringExtra("name") ?: number, intent.getIntExtra("id", 77))
    }
}

// ---------------------------------------------------------------------------
// Call notes
// ---------------------------------------------------------------------------

data class CallNote(val number: String, val time: Long, val text: String)

object CallNotes {
    private fun load(ctx: Context): MutableList<CallNote> {
        val raw = ctx.prefs("notes").getString("list", "[]")!!
        return runCatching {
            val a = JSONArray(raw)
            MutableList(a.length()) { i -> a.getJSONObject(i).let { CallNote(it.getString("n"), it.getLong("t"), it.getString("x")) } }
        }.getOrDefault(mutableListOf())
    }

    private fun store(ctx: Context, list: List<CallNote>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("n", it.number).put("t", it.time).put("x", it.text)) }
        ctx.prefs("notes").edit().putString("list", a.toString()).apply()
    }

    fun all(ctx: Context): List<CallNote> = load(ctx)

    /** The note belonging to a call of [number] around [time] (±3 min). */
    fun find(list: List<CallNote>, number: String, time: Long) =
        list.firstOrNull { sameNumber(it.number, number) && kotlin.math.abs(it.time - time) < 180_000 }

    fun set(ctx: Context, number: String, time: Long, text: String) {
        val list = load(ctx)
        list.removeAll { sameNumber(it.number, number) && kotlin.math.abs(it.time - time) < 180_000 }
        if (text.isNotBlank()) list.add(CallNote(number, time, text.trim()))
        store(ctx, list)
    }
}

// ---------------------------------------------------------------------------
// Speed dial (long press 2–9)
// ---------------------------------------------------------------------------

data class SpeedDialEntry(val digit: Char, val number: String, val name: String)

object SpeedDial {
    fun get(ctx: Context, digit: Char): SpeedDialEntry? {
        val p = ctx.prefs("speeddial")
        val n = p.getString("n$digit", null) ?: return null
        return SpeedDialEntry(digit, n, p.getString("name$digit", n) ?: n)
    }

    fun all(ctx: Context) = ('2'..'9').map { it to get(ctx, it) }

    fun set(ctx: Context, digit: Char, number: String?, name: String?) {
        val e = ctx.prefs("speeddial").edit()
        if (number == null) e.remove("n$digit").remove("name$digit")
        else e.putString("n$digit", number).putString("name$digit", name ?: number)
        e.apply()
    }
}

// ---------------------------------------------------------------------------
// Settings: quiet hours, caller announcement, theme
// ---------------------------------------------------------------------------

object AppSettings {
    fun quietOn(ctx: Context) = ctx.prefs("settings").getBoolean("quiet_on", false)
    fun quietFrom(ctx: Context) = ctx.prefs("settings").getInt("quiet_from", 22)
    fun quietTo(ctx: Context) = ctx.prefs("settings").getInt("quiet_to", 7)
    fun setQuiet(ctx: Context, on: Boolean, from: Int, to: Int) =
        ctx.prefs("settings").edit().putBoolean("quiet_on", on).putInt("quiet_from", from).putInt("quiet_to", to).apply()

    fun inQuietHours(ctx: Context, hour: Int = LocalTime.now().hour): Boolean {
        if (!quietOn(ctx)) return false
        val f = quietFrom(ctx); val t = quietTo(ctx)
        return if (f <= t) hour in f until t else hour >= f || hour < t
    }

    fun announce(ctx: Context) = ctx.prefs("settings").getBoolean("announce", false)
    fun setAnnounce(ctx: Context, v: Boolean) = ctx.prefs("settings").edit().putBoolean("announce", v).apply()

    fun flipToSilence(ctx: Context) = ctx.prefs("settings").getBoolean("flip_silence", true)
    fun setFlipToSilence(ctx: Context, v: Boolean) = ctx.prefs("settings").edit().putBoolean("flip_silence", v).apply()

    /** 0 = system, 1 = light, 2 = dark */
    fun theme(ctx: Context) = ctx.prefs("settings").getInt("theme", 2)
    fun setTheme(ctx: Context, v: Int) = ctx.prefs("settings").edit().putInt("theme", v).apply()
}

/** Speaks the caller's name while the phone rings (only in normal ringer mode). */
class CallerAnnouncer(private val ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    fun announce(name: String) {
        val am = ctx.getSystemService(AudioManager::class.java)
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val text = "Anruf von $name"
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.language = Locale.GERMANY
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                    )
                    pending?.let { speak(it) }; pending = null
                }
            }
            pending = text
        } else if (ready) speak(text) else pending = text
    }

    private fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "caller") }

    fun stop() { tts?.stop() }

    fun shutdown() { tts?.shutdown(); tts = null; ready = false }
}

// ---------------------------------------------------------------------------
// Birthdays
// ---------------------------------------------------------------------------

data class Birthday(val month: Int, val day: Int, val year: Int?) {
    fun isToday(today: LocalDate = LocalDate.now()) = today.monthValue == month && today.dayOfMonth == day
    fun ageToday(today: LocalDate = LocalDate.now()) = year?.let { today.year - it }
    fun label(): String = "%02d.%02d.%s".format(day, month, year?.toString() ?: "").trimEnd('.')
}

object Birthdays {
    fun of(ctx: Context, contactId: Long): Birthday? {
        if (!ctx.has(Manifest.permission.READ_CONTACTS)) return null
        return ctx.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Event.START_DATE),
            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=? AND ${ContactsContract.CommonDataKinds.Event.TYPE}=?",
            arrayOf(
                contactId.toString(), ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
                ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString(),
            ),
            null,
        )?.use { c -> if (c.moveToFirst()) parse(c.getString(0)) else null }
    }

    /** All contacts with a birthday today, keyed by contact id. */
    fun today(ctx: Context): Map<Long, Birthday> {
        if (!ctx.has(Manifest.permission.READ_CONTACTS)) return emptyMap()
        val out = HashMap<Long, Birthday>()
        ctx.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.CommonDataKinds.Event.START_DATE),
            "${ContactsContract.Data.MIMETYPE}=? AND ${ContactsContract.CommonDataKinds.Event.TYPE}=?",
            arrayOf(ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()),
            null,
        )?.use { c -> while (c.moveToNext()) parse(c.getString(1))?.takeIf { it.isToday() }?.let { out[c.getLong(0)] = it } }
        return out
    }

    /** Formats: "1990-05-17", "--05-17", "19900517" */
    fun parse(s: String?): Birthday? {
        if (s.isNullOrBlank()) return null
        Regex("""^(\d{4}|-)-?(\d{2})-?(\d{2})""").find(s.trim())?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            return Birthday(m.groupValues[2].toInt(), m.groupValues[3].toInt(), y)
        }
        return null
    }
}

// ---------------------------------------------------------------------------
// Call history per contact & statistics
// ---------------------------------------------------------------------------

data class LogEntry(val number: String, val name: String?, val type: Int, val date: Long, val duration: Long, val wifi: Boolean = false)

object CallHistory {
    fun entries(ctx: Context, since: Long = 0, limit: Int = 2000): List<LogEntry> {
        if (!ctx.has(Manifest.permission.READ_CALL_LOG)) return emptyList()
        return ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI.buildUpon().appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, "$limit").build(),
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.FEATURES),
            "${CallLog.Calls.DATE}>=?", arrayOf(since.toString()), "${CallLog.Calls.DATE} DESC",
        )?.use { c ->
            buildList {
                while (c.moveToNext()) add(
                    LogEntry(c.getString(0) ?: "", c.getString(1)?.takeIf { it.isNotBlank() }, c.getInt(2), c.getLong(3), c.getLong(4), c.getInt(5) and CallLog.Calls.FEATURES_WIFI != 0)
                )
            }
        } ?: emptyList()
    }

    fun forNumbers(ctx: Context, numbers: List<String>, limit: Int = 30): List<LogEntry> =
        entries(ctx, limit = 1500).filter { e -> numbers.any { sameNumber(it, e.number) } }.take(limit)
}

data class CallStats(
    val total: Int, val incoming: Int, val outgoing: Int, val missed: Int,
    val talkSeconds: Long,
    val perDay: List<Pair<LocalDate, Long>>,      // last 7 days, talk seconds
    val top: List<Triple<String, String, Long>>,  // number, name, talk seconds
)

object Stats {
    fun compute(ctx: Context, days: Int = 30): CallStats {
        val since = System.currentTimeMillis() - days * 86_400_000L
        val list = CallHistory.entries(ctx, since)
        val zone = java.time.ZoneId.systemDefault()
        val today = LocalDate.now()
        val perDay = (6 downTo 0).map { d ->
            val day = today.minusDays(d.toLong())
            day to list.filter { java.time.Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() == day }.sumOf { it.duration }
        }
        val groups = mutableListOf<Triple<String, String, Long>>()
        list.filter { it.duration > 0 }.forEach { e ->
            val i = groups.indexOfFirst { sameNumber(it.first, e.number) }
            if (i >= 0) groups[i] = groups[i].copy(third = groups[i].third + e.duration)
            else groups.add(Triple(e.number, e.name ?: formatNumber(e.number), e.duration))
        }
        return CallStats(
            total = list.size,
            incoming = list.count { it.type == CallLog.Calls.INCOMING_TYPE },
            outgoing = list.count { it.type == CallLog.Calls.OUTGOING_TYPE },
            missed = list.count { it.type == CallLog.Calls.MISSED_TYPE },
            talkSeconds = list.sumOf { it.duration },
            perDay = perDay,
            top = groups.sortedByDescending { it.third }.take(5),
        )
    }
}

fun formatDuration(sec: Long): String = when {
    sec < 60 -> "${sec} s"
    sec < 3600 -> "${sec / 60} min" + if (sec % 60 != 0L && sec < 600) " ${sec % 60} s" else ""
    else -> "${sec / 3600} h ${(sec % 3600) / 60} min"
}

// ---------------------------------------------------------------------------
// Flip to silence: turning the ringing phone face down mutes the ringer
// ---------------------------------------------------------------------------

class FlipToSilence(private val ctx: Context, private val onFlip: () -> Unit) : android.hardware.SensorEventListener {
    private val sm = ctx.getSystemService(android.hardware.SensorManager::class.java)
    private var active = false
    private var wasFaceUp = false
    private var faceDownSince = 0L

    fun start() {
        if (active || !AppSettings.flipToSilence(ctx)) return
        val sensor = sm.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
            ?: sm.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) ?: return
        active = true; wasFaceUp = false; faceDownSince = 0L
        sm.registerListener(this, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        if (!active) return
        active = false
        sm.unregisterListener(this)
    }

    override fun onSensorChanged(e: android.hardware.SensorEvent) {
        val z = e.values[2]
        // Only react to an actual turn: it must have been face up (or upright) first
        if (z > -3f) { wasFaceUp = true; faceDownSince = 0L; return }
        if (wasFaceUp && z < -8.5f) {
            if (faceDownSince == 0L) faceDownSince = e.timestamp
            else if (e.timestamp - faceDownSince > 400_000_000L) { stop(); onFlip() }
        }
    }

    override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
}

// ---------------------------------------------------------------------------
// Per-contact ringtone (Android plays it automatically for this contact)
// ---------------------------------------------------------------------------

object ContactRingtone {
    fun get(ctx: Context, contactId: Long): android.net.Uri? =
        ctx.contentResolver.query(
            android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
            arrayOf(ContactsContract.Contacts.CUSTOM_RINGTONE), null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0)?.let(android.net.Uri::parse) else null }

    fun set(ctx: Context, contactId: Long, uri: android.net.Uri?) {
        val v = android.content.ContentValues().apply { put(ContactsContract.Contacts.CUSTOM_RINGTONE, uri?.toString()) }
        ctx.contentResolver.update(
            android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), v, null, null,
        )
    }

    fun title(ctx: Context, uri: android.net.Uri?): String =
        if (uri == null) "Standard-Klingelton"
        else runCatching { android.media.RingtoneManager.getRingtone(ctx, uri)?.getTitle(ctx) }.getOrNull() ?: "Eigener Klingelton"
}
