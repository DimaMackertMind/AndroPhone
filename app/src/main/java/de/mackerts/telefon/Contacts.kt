package de.mackerts.telefon

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.PhoneLookup
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.util.LruCache
import android.widget.Toast
import java.util.Locale

data class ContactMatch(
    val id: Long,
    val name: String,
    val photoUri: Uri?,
    val label: String?,
    val lookupKey: String? = null,
    val starred: Boolean = false,
)

data class Contact(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val photoUri: Uri?,
    val thumbUri: Uri?,
    val starred: Boolean,
)

data class PhoneNumber(val number: String, val label: String, val primary: Boolean)

data class RecentCall(
    val number: String,
    val name: String?,
    val label: String?,
    val type: Int,
    val date: Long,
    val photoUri: Uri?,
    val count: Int,
    /** Call log row ids of all calls grouped into this entry. */
    val ids: List<Long> = emptyList(),
    /** At least one call of this entry ran over WLAN. */
    val wifi: Boolean = false,
) {
    val missed get() = type == CallLog.Calls.MISSED_TYPE
}

fun Context.has(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

fun formatNumber(n: String): String =
    PhoneNumberUtils.formatNumber(n, Locale.getDefault().country.ifEmpty { "DE" }) ?: n

object ContactRepo {

    fun lookup(ctx: Context, number: String): ContactMatch? {
        if (Demo.on) return Demo.match(number)
        if (number.isBlank() || !ctx.has(Manifest.permission.READ_CONTACTS)) return null
        val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        return ctx.contentResolver.query(
            uri,
            arrayOf(PhoneLookup._ID, PhoneLookup.DISPLAY_NAME, PhoneLookup.PHOTO_URI, PhoneLookup.TYPE, PhoneLookup.LABEL, PhoneLookup.LOOKUP_KEY, PhoneLookup.STARRED),
            null, null, null,
        )?.use { c ->
            if (!c.moveToFirst()) return null
            val type = c.getInt(3)
            ContactMatch(
                id = c.getLong(0),
                name = c.getString(1) ?: number,
                photoUri = c.getString(2)?.let(Uri::parse),
                label = Phone.getTypeLabel(ctx.resources, type, c.getString(4)).toString(),
                lookupKey = c.getString(5),
                starred = c.getInt(6) == 1,
            )
        }
    }

    fun all(ctx: Context, starredOnly: Boolean = false): List<Contact> {
        if (Demo.on) return Demo.contacts(starredOnly)
        if (!ctx.has(Manifest.permission.READ_CONTACTS)) return emptyList()
        val sel = buildString {
            append("${Contacts.HAS_PHONE_NUMBER}=1")
            if (starredOnly) append(" AND ${Contacts.STARRED}=1")
        }
        return ctx.contentResolver.query(
            Contacts.CONTENT_URI,
            arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY, Contacts.PHOTO_URI, Contacts.PHOTO_THUMBNAIL_URI, Contacts.STARRED),
            sel, null, "${Contacts.SORT_KEY_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Contact(
                        id = c.getLong(0),
                        lookupKey = c.getString(1) ?: "",
                        name = c.getString(2) ?: "",
                        photoUri = c.getString(3)?.let(Uri::parse),
                        thumbUri = c.getString(4)?.let(Uri::parse),
                        starred = c.getInt(5) == 1,
                    )
                )
            }
        } ?: emptyList()
    }

    fun byId(ctx: Context, id: Long): Contact? =
        all(ctx).firstOrNull { it.id == id }

    fun numbers(ctx: Context, contactId: Long): List<PhoneNumber> {
        if (Demo.on) return Demo.numbers(contactId)
        if (!ctx.has(Manifest.permission.READ_CONTACTS)) return emptyList()
        return ctx.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.NUMBER, Phone.TYPE, Phone.LABEL, Phone.IS_SUPER_PRIMARY, Phone.NORMALIZED_NUMBER),
            "${Phone.CONTACT_ID}=?", arrayOf(contactId.toString()), null,
        )?.use { c ->
            val seen = HashSet<String>()
            buildList {
                while (c.moveToNext()) {
                    val n = c.getString(0) ?: continue
                    val key = c.getString(4) ?: n.filter { it.isDigit() || it == '+' }
                    if (!seen.add(key)) continue
                    add(PhoneNumber(n, Phone.getTypeLabel(ctx.resources, c.getInt(1), c.getString(2)).toString(), c.getInt(3) == 1))
                }
            }.sortedByDescending { it.primary }
        } ?: emptyList()
    }

    fun setStarred(ctx: Context, contactId: Long, starred: Boolean) {
        val v = ContentValues().apply { put(Contacts.STARRED, if (starred) 1 else 0) }
        runCatching {
            ctx.contentResolver.update(Contacts.CONTENT_URI, v, "${Contacts._ID}=?", arrayOf(contactId.toString()))
        }
    }

    fun recents(ctx: Context): List<RecentCall> {
        if (Demo.on) return Demo.recents()
        if (!ctx.has(Manifest.permission.READ_CALL_LOG)) return emptyList()
        val raw: List<RecentCall> = ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI.buildUpon().appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, "500").build(),
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.CACHED_NUMBER_TYPE, CallLog.Calls.CACHED_NUMBER_LABEL, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.CACHED_PHOTO_URI, CallLog.Calls._ID, CallLog.Calls.FEATURES),
            null, null, "${CallLog.Calls.DATE} DESC",
        )?.use { c ->
            buildList<RecentCall> {
                while (c.moveToNext()) {
                    val name = c.getString(1)?.takeIf { it.isNotBlank() }
                    add(
                        RecentCall(
                            number = c.getString(0) ?: "",
                            name = name,
                            label = if (name != null) Phone.getTypeLabel(ctx.resources, c.getInt(2), c.getString(3)).toString() else null,
                            type = c.getInt(4),
                            date = c.getLong(5),
                            photoUri = c.getString(6)?.let(Uri::parse),
                            count = 1,
                            ids = listOf(c.getLong(7)),
                            wifi = c.getInt(8) and CallLog.Calls.FEATURES_WIFI != 0,
                        )
                    )
                }
            }
        } ?: return emptyList()
        // Group consecutive calls with the same number and missed-ness, like iOS does.
        val out = ArrayList<RecentCall>()
        for (r in raw) {
            val last = out.lastOrNull()
            if (last != null && PhoneNumberUtils.areSamePhoneNumber(last.number, r.number, "DE") && last.missed == r.missed) {
                out[out.lastIndex] = last.copy(count = last.count + 1, ids = last.ids + r.ids, wifi = last.wifi || r.wifi)
            } else out += r
        }
        // The call log often has no (or an outdated) photo – resolve it from the contacts.
        val cache = HashMap<String, ContactMatch?>()
        return out.map { r ->
            if (r.number.isBlank()) return@map r
            val m = cache.getOrPut(r.number) { lookup(ctx, r.number) } ?: return@map r
            r.copy(name = m.name, photoUri = m.photoUri ?: r.photoUri, label = m.label ?: r.label)
        }
    }

    /** Removes the given call log rows. Returns how many were deleted. */
    fun deleteCalls(ctx: Context, ids: List<Long>): Int {
        if (ids.isEmpty() || !ctx.has(Manifest.permission.WRITE_CALL_LOG)) return 0
        return ids.chunked(200).sumOf { chunk ->
            ctx.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} IN (${chunk.joinToString(",") { "?" }})",
                chunk.map { it.toString() }.toTypedArray(),
            )
        }
    }

    /** Empties the whole call history. */
    fun clearCallLog(ctx: Context): Int {
        if (!ctx.has(Manifest.permission.WRITE_CALL_LOG)) return 0
        return ctx.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
    }

    // --- photos -------------------------------------------------------------

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    /** Forget cached photos (after a contact photo was changed). */
    fun clearPhotoCache() {
        cache.evictAll()
        photoVersion.intValue++
    }

    /** Bumped whenever photos change: Android reuses the same photo URI for a new picture,
     *  so UI that remembers bitmaps by URI must also key on this. */
    val photoVersion = androidx.compose.runtime.mutableIntStateOf(0)

    fun loadBitmap(ctx: Context, uri: Uri, maxSize: Int = 1440): Bitmap? {
        if (uri.scheme == "demo") return Demo.art(uri, maxSize)
        val key = "$uri@$maxSize"
        cache.get(key)?.let { return it }
        return runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { decoder, info, _ ->
                val s = info.size
                val scale = maxSize.toFloat() / maxOf(s.width, s.height)
                if (scale < 1f) decoder.setTargetSize((s.width * scale).toInt(), (s.height * scale).toInt())
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }.getOrNull()?.also { cache.put(key, it) }
    }
}

object Dialer {
    private const val PREFS = "dialer"

    fun call(ctx: Context, number: String) {
        if (number.isBlank()) return
        if (!ctx.has(Manifest.permission.CALL_PHONE)) {
            Toast.makeText(ctx, "Berechtigung „Anrufe“ fehlt", Toast.LENGTH_SHORT).show()
            return
        }
        ctx.getSharedPreferences(PREFS, 0).edit().putString("last", number).apply()
        val tm = ctx.getSystemService(TelecomManager::class.java)
        tm.placeCall(Uri.fromParts("tel", number, null), Bundle())
    }

    fun callVoicemail(ctx: Context) {
        if (!ctx.has(Manifest.permission.CALL_PHONE)) return
        ctx.getSystemService(TelecomManager::class.java)
            .placeCall(Uri.fromParts("voicemail", "", null), Bundle())
    }

    fun lastNumber(ctx: Context): String? = ctx.getSharedPreferences(PREFS, 0).getString("last", null)
}

/** One phone number of a contact, pre-processed for fast keypad search. */
data class DialEntry(
    val contactId: Long,
    val name: String,
    val number: String,
    val label: String,
    val photoUri: Uri?,
    val digitForms: List<String>,
    val t9Words: List<String>,
)

data class DialSuggestion(val entry: DialEntry, val exact: Boolean)

object DialSearch {
    private val T9 = mapOf(
        'a' to '2', 'b' to '2', 'c' to '2', 'ä' to '2', 'd' to '3', 'e' to '3', 'f' to '3',
        'g' to '4', 'h' to '4', 'i' to '4', 'j' to '5', 'k' to '5', 'l' to '5',
        'm' to '6', 'n' to '6', 'o' to '6', 'ö' to '6', 'p' to '7', 'q' to '7', 'r' to '7', 's' to '7', 'ß' to '7',
        't' to '8', 'u' to '8', 'v' to '8', 'ü' to '8', 'w' to '9', 'x' to '9', 'y' to '9', 'z' to '9',
    )

    private fun t9(word: String) = word.lowercase().mapNotNull { T9[it] ?: it.takeIf(Char::isDigit) }.joinToString("")

    /** "+49 171 123" → ["49171123", "0171123"] so both ways of typing match. */
    private fun digitForms(number: String): List<String> {
        val d = number.filter(Char::isDigit)
        val forms = mutableListOf(d)
        val intl = number.trim().startsWith("+") || d.startsWith("00")
        val core = if (d.startsWith("00")) d.drop(2) else d
        if (intl) {
            // Country codes are 1–3 digits; try the common European ones explicitly.
            listOf("49", "43", "41", "39", "31", "33", "44", "48", "1").firstOrNull { core.startsWith(it) }?.let {
                forms += "0" + core.drop(it.length)
            }
        }
        return forms.distinct()
    }

    fun index(ctx: Context): List<DialEntry> {
        if (Demo.on) return Demo.dialEntries().map { (id, name, nl) ->
            DialEntry(id, name, nl.first, nl.second, Demo.photoFor(id), digitForms(nl.first),
                name.split(Regex("[\\s\\-]+")).filter { it.isNotBlank() }.map(::t9))
        }
        if (!ctx.has(Manifest.permission.READ_CONTACTS)) return emptyList()
        return ctx.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.CONTACT_ID, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER, Phone.TYPE, Phone.LABEL, Phone.PHOTO_THUMBNAIL_URI),
            null, null, null,
        )?.use { c ->
            val seen = HashSet<String>()
            buildList<DialEntry> {
                while (c.moveToNext()) {
                    val number = c.getString(2) ?: continue
                    val id = c.getLong(0)
                    val forms = digitForms(number)
                    if (!seen.add("$id:${forms.first()}")) continue
                    val name = c.getString(1) ?: number
                    add(
                        DialEntry(
                            contactId = id, name = name, number = number,
                            label = Phone.getTypeLabel(ctx.resources, c.getInt(3), c.getString(4)).toString(),
                            photoUri = c.getString(5)?.let(Uri::parse),
                            digitForms = forms,
                            t9Words = name.split(Regex("[\\s\\-]+")).filter { it.isNotBlank() }.map(::t9),
                        )
                    )
                }
            }
        } ?: emptyList()
    }

    /** Best matches for what was typed on the keypad (number or T9 name). */
    fun search(index: List<DialEntry>, typed: String, limit: Int = 3): List<DialSuggestion> {
        val q = typed.filter(Char::isDigit)
        if (q.length < 2) return emptyList()
        val qForms = digitForms(typed)
        return index.mapNotNull { e ->
            val score = when {
                e.digitForms.any { f -> qForms.any { it == f } } -> 100
                e.digitForms.any { f -> qForms.any { f.startsWith(it) } } -> 60
                e.t9Words.any { it.startsWith(q) } -> 40 + if (e.t9Words.firstOrNull()?.startsWith(q) == true) 5 else 0
                q.length >= 3 && e.digitForms.any { it.contains(q) } -> 20
                else -> return@mapNotNull null
            }
            score to e
        }
            .sortedWith(compareByDescending<Pair<Int, DialEntry>> { it.first }.thenBy { it.second.name.lowercase() })
            .distinctBy { it.second.contactId to it.second.digitForms.first() }
            .take(limit)
            .map { (s, e) -> DialSuggestion(e, exact = s == 100) }
    }
}
