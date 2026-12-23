package de.mackerts.telefon

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import java.io.File

/**
 * Caller photos ("Anruferbild") in full resolution.
 *
 * Android stores contact photos with at most 720×720 px, which looks soft on a
 * full-screen call. We keep a sharp portrait copy in the app and additionally
 * write a square version into the contact itself (so Google Contacts gets it too).
 */
object CallerPhotos {
    private val cache = LruCache<String, Bitmap>(6)

    private fun dir(ctx: Context) = File(ctx.filesDir, "caller_photos").apply { mkdirs() }

    private fun fileFor(ctx: Context, lookupKey: String) =
        File(dir(ctx), lookupKey.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120) + ".jpg")

    fun get(ctx: Context, lookupKey: String?): File? =
        lookupKey?.let { fileFor(ctx, it) }?.takeIf { it.exists() && it.length() > 0 }

    /** In-memory only – instant, may be null. */
    fun cached(file: File): Bitmap? = cache.get(file.path + file.lastModified())

    /** Call off the main thread. */
    fun load(file: File): Bitmap? {
        val key = file.path + file.lastModified()
        cache.get(key)?.let { return it }
        return BitmapFactory.decodeFile(file.path)?.also { cache.put(key, it) }
    }

    /** Loads a picked image, limited to [maxSize] on the long side. Call off the main thread. */
    fun decode(ctx: Context, uri: Uri, maxSize: Int = 2600): Bitmap? = runCatching {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
            val s = info.size
            val scale = maxSize.toFloat() / maxOf(s.width, s.height)
            if (scale < 1f) d.setTargetSize((s.width * scale).toInt(), (s.height * scale).toInt())
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()

    /**
     * Saves the cropped portrait for the call screen and writes a square version
     * into the contact. Returns false if saving failed. Call off the main thread.
     */
    fun save(ctx: Context, contactId: Long, lookupKey: String, portrait: Bitmap): Boolean {
        val target = fileFor(ctx, lookupKey)
        val tmp = File(target.path + ".tmp")
        val ok = runCatching {
            tmp.outputStream().use { portrait.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            tmp.renameTo(target)
        }.getOrDefault(false)
        if (!ok) return false
        cache.evictAll()
        // Square for the contact: full width, taken from the upper part (where the face usually is)
        val side = minOf(portrait.width, portrait.height)
        val top = ((portrait.height - side) * 0.3f).toInt().coerceAtLeast(0)
        val square = Bitmap.createBitmap(portrait, 0, top, side, side)
        val scaled = if (side > 720) Bitmap.createScaledBitmap(square, 720, 720, true) else square
        runCatching { writeContactPhoto(ctx, contactId, scaled) }
        return true
    }

    fun clearCache() = cache.evictAll()

    fun remove(ctx: Context, lookupKey: String) {
        fileFor(ctx, lookupKey).delete()
        cache.evictAll()
    }

    /** Writes the photo into the contact – preferring the Google account so it syncs. */
    private fun writeContactPhoto(ctx: Context, contactId: Long, photo: Bitmap) {
        val raws = ctx.contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts._ID, ContactsContract.RawContacts.ACCOUNT_TYPE),
            "${ContactsContract.RawContacts.CONTACT_ID}=? AND ${ContactsContract.RawContacts.DELETED}=0",
            arrayOf(contactId.toString()), null,
        )?.use { c -> buildList<Pair<Long, String>> { while (c.moveToNext()) add(c.getLong(0) to (c.getString(1) ?: "")) } } ?: return
        val raw = raws.firstOrNull { it.second == "com.google" } ?: raws.firstOrNull() ?: return
        val uri = Uri.withAppendedPath(
            ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, raw.first),
            ContactsContract.RawContacts.DisplayPhoto.CONTENT_DIRECTORY,
        )
        val before = photoId(ctx, contactId)
        ctx.contentResolver.openAssetFileDescriptor(uri, "rw")?.use { fd ->
            fd.createOutputStream().use { photo.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        }
        // The provider stores the photo asynchronously. Wait (max ~4 s) until the contact
        // points to the new photo file (the photo row id is reused), so lists that reload right after this show it.
        repeat(40) {
            val now = photoId(ctx, contactId)
            if (now != null && now != before) return
            Thread.sleep(100)
        }
    }

    private fun photoId(ctx: Context, contactId: Long): Long? =
        ctx.contentResolver.query(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
            arrayOf(ContactsContract.Contacts.PHOTO_FILE_ID), null, null, null,
        )?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
}
