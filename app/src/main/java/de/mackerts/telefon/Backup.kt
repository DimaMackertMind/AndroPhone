package de.mackerts.telefon

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup of everything Google does NOT sync: caller videos, sharp caller photos,
 * "Video oder Bild" per contact, call notes, quick replies, speed dial, settings.
 *
 * Videos/photos are keyed by the contact's lookup key, which can change after a
 * reset. So the manifest also stores name and numbers, and restore re-matches.
 */
object Backup {
    private val PREFS = listOf("notes", "replies", "speeddial", "settings")
    private const val MEDIA_PREF = "caller_media"

    data class Result(val videos: Int, val photos: Int, val unmatched: Int)

    private fun safe(key: String) = key.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120)

    private class Person(val id: Long, val key: String, val name: String)

    private fun allContacts(ctx: Context): List<Person> =
        ctx.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME),
            null, null, null,
        )?.use { c ->
            buildList { while (c.moveToNext()) add(Person(c.getLong(0), c.getString(1) ?: continue, c.getString(2) ?: "")) }
        }.orEmpty()

    private fun numbersOf(ctx: Context, contactId: Long): List<String> =
        ctx.contentResolver.query(
            Phone.CONTENT_URI, arrayOf(Phone.NUMBER), "${Phone.CONTACT_ID}=?", arrayOf(contactId.toString()), null,
        )?.use { c -> buildList { while (c.moveToNext()) c.getString(0)?.let { add(it) } } }.orEmpty()

    // ---- Export ----

    /** Writes a ZIP to [target]. Call off the main thread. */
    fun export(ctx: Context, target: Uri): Result {
        val videoDir = File(ctx.filesDir, "caller_videos")
        val photoDir = File(ctx.filesDir, "caller_photos")
        val media = ctx.getSharedPreferences(MEDIA_PREF, Context.MODE_PRIVATE).all
        val people = JSONArray()
        var videos = 0; var photos = 0

        ctx.contentResolver.openOutputStream(target, "wt")!!.use { raw ->
            ZipOutputStream(raw.buffered()).use { zip ->
                fun put(name: String, file: File) {
                    zip.putNextEntry(ZipEntry(name)); file.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                }
                allContacts(ctx).forEach { p ->
                    val s = safe(p.key)
                    val video = File(videoDir, "$s.mp4").takeIf { it.exists() && it.length() > 0 }
                    val photo = File(photoDir, "$s.jpg").takeIf { it.exists() && it.length() > 0 }
                    val mode = media[p.key] as? Int
                    if (video == null && photo == null && mode == null) return@forEach
                    val id = "c${people.length()}"
                    video?.let { put("media/$id.mp4", it); videos++ }
                    photo?.let { put("media/$id.jpg", it); photos++ }
                    people.put(JSONObject().apply {
                        put("id", id); put("key", p.key); put("name", p.name)
                        put("numbers", JSONArray(numbersOf(ctx, p.id)))
                        put("video", video != null); put("photo", photo != null)
                        if (mode != null) put("mode", mode)
                    })
                }
                val prefs = JSONObject()
                PREFS.forEach { name -> prefs.put(name, prefsToJson(ctx.getSharedPreferences(name, Context.MODE_PRIVATE).all)) }
                val manifest = JSONObject().apply {
                    put("app", "de.mackerts.telefon"); put("version", 1); put("created", System.currentTimeMillis())
                    put("contacts", people); put("prefs", prefs)
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray())
                zip.closeEntry()
            }
        }
        return Result(videos, photos, 0)
    }

    private fun prefsToJson(all: Map<String, *>): JSONObject = JSONObject().apply {
        all.forEach { (k, v) ->
            val (t, value) = when (v) {
                is Boolean -> "b" to v
                is Int -> "i" to v
                is Long -> "l" to v
                is Float -> "f" to v.toDouble()
                is String -> "s" to v
                is Set<*> -> "set" to JSONArray(v.map { it.toString() })
                else -> return@forEach
            }
            put(k, JSONObject().put("t", t).put("v", value))
        }
    }

    private fun jsonToPrefs(ctx: Context, name: String, o: JSONObject) {
        val e = ctx.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
        o.keys().forEach { k ->
            val item = o.getJSONObject(k)
            when (item.getString("t")) {
                "b" -> e.putBoolean(k, item.getBoolean("v"))
                "i" -> e.putInt(k, item.getInt("v"))
                "l" -> e.putLong(k, item.getLong("v"))
                "f" -> e.putFloat(k, item.getDouble("v").toFloat())
                "s" -> e.putString(k, item.getString("v"))
                "set" -> item.getJSONArray("v").let { a -> e.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet()) }
            }
        }
        e.commit()
    }

    // ---- Restore ----

    /** Finds the contact today: old lookup key → phone number → name. */
    private fun resolve(ctx: Context, key: String, numbers: List<String>, name: String, byName: Map<String, Person>): String? {
        runCatching {
            val uri = ContactsContract.Contacts.lookupContact(
                ctx.contentResolver, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_LOOKUP_URI, key),
            )
            uri?.let {
                ctx.contentResolver.query(it, arrayOf(ContactsContract.Contacts.LOOKUP_KEY), null, null, null)
                    ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }
        }.getOrNull()?.let { return it }
        numbers.forEach { n -> ContactRepo.lookup(ctx, n)?.lookupKey?.let { return it } }
        return byName[name.trim().lowercase()]?.key
    }

    /** Restores a ZIP made by [export]. Existing videos/photos of matched contacts are replaced. */
    fun restore(ctx: Context, source: Uri): Result {
        val tmp = File(ctx.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        var manifest: JSONObject? = null
        ctx.contentResolver.openInputStream(source)!!.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name
                    when {
                        name == "manifest.json" -> manifest = JSONObject(zip.readBytes().decodeToString())
                        // only our own flat media files, nothing else (no paths)
                        Regex("""media/c\d+\.(mp4|jpg)""").matches(name) ->
                            File(tmp, name.removePrefix("media/")).outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
        val m = manifest ?: run { tmp.deleteRecursively(); throw IllegalArgumentException("Keine Telefon-Sicherung") }
        require(m.optString("app") == "de.mackerts.telefon") { "Keine Telefon-Sicherung" }

        m.optJSONObject("prefs")?.let { p -> PREFS.forEach { n -> p.optJSONObject(n)?.let { jsonToPrefs(ctx, n, it) } } }

        val byName = allContacts(ctx).associateBy { it.name.trim().lowercase() }
        val videoDir = File(ctx.filesDir, "caller_videos").apply { mkdirs() }
        val photoDir = File(ctx.filesDir, "caller_photos").apply { mkdirs() }
        val media = ctx.getSharedPreferences(MEDIA_PREF, Context.MODE_PRIVATE).edit()
        var videos = 0; var photos = 0; var unmatched = 0
        val list = m.optJSONArray("contacts") ?: JSONArray()
        for (i in 0 until list.length()) {
            val c = list.getJSONObject(i)
            val nums = c.optJSONArray("numbers")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
            val key = resolve(ctx, c.getString("key"), nums, c.optString("name"), byName)
            if (key == null) { unmatched++; continue }
            val id = c.getString("id")
            val s = safe(key)
            File(tmp, "$id.mp4").takeIf { it.exists() }?.let { f ->
                File(videoDir, "$s.jpg").delete() // old poster, regenerated on demand
                if (f.copyTo(File(videoDir, "$s.mp4"), overwrite = true).exists()) videos++
            }
            File(tmp, "$id.jpg").takeIf { it.exists() }?.let { f ->
                if (f.copyTo(File(photoDir, "$s.jpg"), overwrite = true).exists()) photos++
            }
            if (c.has("mode")) media.putInt(key, c.getInt("mode"))
        }
        media.commit()
        tmp.deleteRecursively()
        CallerPhotos.clearCache()
        CallerVideos.clearCache()
        return Result(videos, photos, unmatched)
    }
}
