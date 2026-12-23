package de.mackerts.telefon.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Full-screen editor for the caller photo: a portrait frame shaped like the call
 * screen, pinch to zoom and drag to position. [onDone] gets the cropped portrait.
 */
@Composable
internal fun PhotoEditor(source: Bitmap, name: String, onCancel: () -> Unit, onDone: (Bitmap) -> Unit) {
    BackHandler(onBack = onCancel)
    val image = remember(source) { source.asImageBitmap() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var frame by remember { mutableStateOf(IntSize.Zero) }
    var saving by remember { mutableStateOf(false) }

    // Scale at which the image just covers the frame
    fun baseScale(): Float =
        if (frame.width == 0) 1f else maxOf(frame.width.toFloat() / source.width, frame.height.toFloat() / source.height)

    // Keep the frame fully covered by the image
    fun clamp(o: Offset, z: Float): Offset {
        val s = baseScale() * z
        val maxX = ((source.width * s - frame.width) / 2f).coerceAtLeast(0f)
        val maxY = ((source.height * s - frame.height) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Text(
                "Mit zwei Fingern zoomen und verschieben",
                color = Color.White.copy(0.6f), fontSize = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Phone-shaped frame (9:19.5 like the screen)
                Box(
                    Modifier
                        .padding(horizontal = 28.dp)
                        .aspectRatio(9f / 19.5f, matchHeightConstraintsFirst = maxWidth / maxHeight > 9f / 19.5f)
                        .clip(RoundedCornerShape(36.dp))
                        .border(1.dp, Color.White.copy(0.25f), RoundedCornerShape(36.dp))
                        .pointerInput(source) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                offset = clamp(offset + pan, zoom)
                            }
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val fw = size.width.toInt(); val fh = size.height.toInt()
                        if (frame.width != fw || frame.height != fh) frame = IntSize(fw, fh)
                        val s = maxOf(size.width / source.width, size.height / source.height) * zoom
                        val w = source.width * s; val h = source.height * s
                        drawImage(
                            image,
                            srcOffset = IntOffset.Zero, srcSize = IntSize(source.width, source.height),
                            dstOffset = IntOffset((size.width / 2 + offset.x - w / 2).toInt(), (size.height / 2 + offset.y - h / 2).toInt()),
                            dstSize = IntSize(w.toInt(), h.toInt()),
                        )
                        // Soft shade at the top so the preview name is readable, like on the call screen
                        drawRect(Brush.verticalGradient(0f to Color.Black.copy(0.35f), 0.25f to Color.Transparent))
                    }
                    Text(
                        name,
                        style = TextStyle(color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        modifier = Modifier.fillMaxWidth().padding(top = 40.dp, start = 16.dp, end = 16.dp),
                        maxLines = 2,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Abbrechen", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Color.White.copy(0.12f))
                        .clickable(enabled = !saving, onClick = onCancel).padding(vertical = 15.dp),
                )
                Text(
                    if (saving) "Speichert …" else "Fertig", color = Color(0xFF111114), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(Color.White.copy(0.92f))
                        .clickable(enabled = !saving && frame.width > 0) {
                            saving = true
                            onDone(crop(source, frame, zoom, offset))
                        }
                        .padding(vertical = 15.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Cuts the visible frame out of the source, at most 1080 px wide. */
private fun crop(src: Bitmap, frame: IntSize, zoom: Float, offset: Offset): Bitmap {
    val s = maxOf(frame.width.toFloat() / src.width, frame.height.toFloat() / src.height) * zoom
    val cw = (frame.width / s).coerceAtMost(src.width.toFloat())
    val ch = (frame.height / s).coerceAtMost(src.height.toFloat())
    val cx = src.width / 2f - offset.x / s
    val cy = src.height / 2f - offset.y / s
    val left = (cx - cw / 2).coerceIn(0f, src.width - cw).toInt()
    val top = (cy - ch / 2).coerceIn(0f, src.height - ch).toInt()
    val cut = Bitmap.createBitmap(src, left, top, cw.toInt().coerceAtLeast(1), ch.toInt().coerceAtLeast(1))
    val outW = minOf(1080, cut.width)
    val outH = (cut.height * outW.toFloat() / cut.width).toInt()
    return if (outW == cut.width) cut else Bitmap.createScaledBitmap(cut, outW, outH, true)
}

/**
 * Pick → position → save flow for the sharp caller photo, shared by the contact
 * page and the contact editor. Call [launch] to start; put [Host] last in a Box
 * so the editor appears on top.
 */
internal class CallerPhotoPicker(
    private val launcher: androidx.activity.result.ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest>,
) {
    var busy by mutableStateOf(false)
        internal set
    internal var source by mutableStateOf<Bitmap?>(null)
    /** Chooser "Galerie / Im Internet suchen" is open */
    internal var choosing by mutableStateOf(false)
    /** Web image search is open with this query */
    internal var searchQuery by mutableStateOf<String?>(null)
    /** Nothing of the picker is on screen */
    val idle get() = source == null && !choosing && searchQuery == null

    fun launch() {
        if (busy) return
        choosing = true
    }

    internal fun launchGallery() {
        choosing = false
        launcher.launch(
            androidx.activity.result.PickVisualMediaRequest(
                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
            )
        )
    }
}

@Composable
internal fun rememberCallerPhotoPicker(): CallerPhotoPicker {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var holder: CallerPhotoPicker? = null
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val p = holder ?: return@rememberLauncherForActivityResult
        if (uri != null) scope.launch {
            p.busy = true
            p.source = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { de.mackerts.telefon.CallerPhotos.decode(ctx, uri) }
            p.busy = false
            if (p.source == null) android.widget.Toast.makeText(ctx, "Bild konnte nicht geladen werden", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val picker = remember(launcher) { CallerPhotoPicker(launcher) }
    holder = picker
    return picker
}

/** Shows the position editor while a picked image is pending and saves it. */
@Composable
internal fun CallerPhotoPicker.Host(contactId: Long, lookupKey: String, name: String, onSaved: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Overlays(name)
    val src = source ?: return
    PhotoEditor(
        src, name,
        onCancel = { source = null },
        onDone = { portrait ->
            if (busy) return@PhotoEditor
            busy = true
            scope.launch {
                val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { de.mackerts.telefon.CallerPhotos.save(ctx, contactId, lookupKey, portrait) }.getOrDefault(false)
                        .also { de.mackerts.telefon.ContactRepo.clearPhotoCache() }
                }
                source = null
                busy = false
                onSaved()
                android.widget.Toast.makeText(
                    ctx, if (ok) "Anruferbild gespeichert" else "Speichern fehlgeschlagen", android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )
}
