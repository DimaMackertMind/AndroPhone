package de.mackerts.telefon

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import java.io.File

/**
 * Caller videos ("Anrufervideo"): one MP4 per contact, stored privately in the app.
 * Keyed by the contact's lookup key, which stays stable across syncs.
 */
object CallerVideos {
    private val frames = LruCache<String, Bitmap>(8)

    private fun dir(ctx: Context) = File(ctx.filesDir, "caller_videos").apply { mkdirs() }

    private fun fileFor(ctx: Context, lookupKey: String) =
        File(dir(ctx), lookupKey.replace(Regex("[^A-Za-z0-9._-]"), "_").take(120) + ".mp4")

    fun get(ctx: Context, lookupKey: String?): File? =
        lookupKey?.let { fileFor(ctx, it) }?.takeIf { it.exists() && it.length() > 0 }

    /** Copies the picked video into app storage. Call off the main thread. */
    fun set(ctx: Context, lookupKey: String, source: Uri): Boolean = runCatching {
        val target = fileFor(ctx, lookupKey)
        val tmp = File(target.path + ".tmp")
        ctx.contentResolver.openInputStream(source)!!.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
        tmp.renameTo(target).also { frames.remove(target.path); poster(target).delete(); frame(target) }
    }.getOrDefault(false)

    fun clearCache() = frames.evictAll()

    fun remove(ctx: Context, lookupKey: String) {
        val f = fileFor(ctx, lookupKey)
        frames.remove(f.path)
        poster(f).delete()
        f.delete()
    }

    private fun poster(video: File) = File(video.path.removeSuffix(".mp4") + ".jpg")

    /** In-memory only (no disk access) – instant, may be null. */
    fun cachedFrame(file: File): Bitmap? = frames.get(file.path)

    /**
     * First frame, used for colours, the frosted glass and as poster. Call off the main thread.
     * Saved as JPEG next to the video so it's ready instantly when a call comes in.
     */
    fun frame(file: File): Bitmap? {
        frames.get(file.path)?.let { return it }
        val p = poster(file)
        if (p.exists() && p.lastModified() >= file.lastModified()) {
            android.graphics.BitmapFactory.decodeFile(p.path)?.let { frames.put(file.path, it); return it }
        }
        return runCatching {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(file.path)
                r.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 1080, 1920)
            }
        }.getOrNull()?.also { bmp ->
            frames.put(file.path, bmp)
            runCatching { p.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) } }
        }
    }
}
