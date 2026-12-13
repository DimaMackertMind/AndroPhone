package de.mackerts.telefon.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import android.content.Intent
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.imePadding
import android.net.Uri
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.filled.EditNote
import de.mackerts.telefon.Reminders
import de.mackerts.telefon.QuickReplies
import de.mackerts.telefon.CallNotes
import android.media.AudioManager
import android.telecom.PhoneAccountHandle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.lerp
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.Job
import android.media.ToneGenerator
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.TelecomManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.mutableFloatStateOf
import android.graphics.Bitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mackerts.telefon.CallInfo
import de.mackerts.telefon.CallManager
import de.mackerts.telefon.CallerVideos
import de.mackerts.telefon.CallerPhotos
import de.mackerts.telefon.ContactMatch
import de.mackerts.telefon.ContactRepo
import de.mackerts.telefon.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private val nameShadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 12f)

@Composable
fun CallScreen(onOpenApp: () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        val calls by CallManager.calls.collectAsStateWithLifecycle()
        val audio by CallManager.audio.collectAsStateWithLifecycle()

        // Keep the last call around so "Anruf beendet" can still be shown.
        val last = remember { mutableStateOf<CallInfo?>(null) }
        val primary = CallManager.primary(calls)
        SideEffect { if (primary != null) last.value = primary }
        val shown = primary ?: last.value
        val nameBottom = remember { mutableFloatStateOf(0f) }

        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (shown == null) return@Box
            val match = rememberMatch(shown.number)
            val ctx = LocalContext.current
            // Caller video (if set): its first frame stands in for the photo (colours, glass, in-call background)
            val video = remember(match?.lookupKey) {
                // "Bild" chosen for this contact (and a photo exists)? Then no video.
                val photoOnly = de.mackerts.telefon.CallerMedia.mode(ctx, match?.lookupKey) == de.mackerts.telefon.CallerMedia.PHOTO &&
                    (CallerPhotos.get(ctx, match?.lookupKey) != null || match?.photoUri != null)
                if (photoOnly) null else CallerVideos.get(ctx, match?.lookupKey)
            }
            val videoFrame by produceState(video?.let { CallerVideos.cachedFrame(it) }, video) {
                if (value == null) value = video?.let { withContext(Dispatchers.IO) { CallerVideos.frame(it) } }
            }
            // With a caller video, never flash the old contact photo first: wait (black) for the video's frame
            var waitedLong by remember(video) { mutableStateOf(false) }
            LaunchedEffect(video) { delay(900); waitedLong = true }
            // Sharp caller photo set in the app (full resolution, portrait)
            val hqFile = remember(match?.lookupKey) { CallerPhotos.get(ctx, match?.lookupKey) }
            val hqPhoto by produceState(hqFile?.let { CallerPhotos.cached(it) }, hqFile) {
                if (value == null) value = hqFile?.let { withContext(Dispatchers.IO) { CallerPhotos.load(it) } }
            }
            if (video != null && videoFrame == null && !waitedLong) return@Box
            if (video == null && hqFile != null && hqPhoto == null && !waitedLong) return@Box
            val contactPhoto = rememberPhoto(match?.photoUri)
            val photo = videoFrame ?: hqPhoto ?: contactPhoto
            val fullBleed = videoFrame == null && hqPhoto != null
            // After sliding, the call is answered at once, but the incoming UI stays
            // a moment longer so the accept animation can play out.
            var answering by remember(shown.call) { mutableStateOf(false) }
            LaunchedEffect(answering) { if (answering) { delay(420); answering = false } }
            val ringing = shown.state == Call.STATE_RINGING ||
                (answering && shown.state != Call.STATE_DISCONNECTED)
            val conferenceName = rememberConferenceName(shown)
            val name = conferenceName ?: match?.name ?: shown.number.ifBlank { null }?.let(::formatNumber) ?: "Unbekannt"

            // Video also plays on outgoing calls while it rings on the other end
            val dialing = shown.state == Call.STATE_DIALING || shown.state == Call.STATE_CONNECTING
            CallBackground(photo, ringing, nameBottom.floatValue, video, playVideo = ringing || dialing, fullBleed = fullBleed)

            AnimatedContent(
                targetState = ringing,
                transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(300)) },
                label = "callContent",
            ) { isRinging ->
                if (isRinging) {
                    IncomingContent(
                        shown, match, name, hasPhoto = photo != null,
                        onNameBottom = { nameBottom.floatValue = it },
                        accepted = answering,
                        onAnswer = { answering = true; CallManager.answer(shown.call) },
                    )
                } else {
                    OngoingContent(
                        shown, match, name, audio,
                        others = calls.filter { it.call != shown.call && !it.isChild && it.state != Call.STATE_DISCONNECTED },
                        hasPhoto = photo != null,
                        onNameBottom = { nameBottom.floatValue = it },
                        onOpenApp = onOpenApp,
                    )
                }
            }

            if (shown.state == Call.STATE_SELECT_PHONE_ACCOUNT) SimPicker(shown)
        }
    }
}

@Composable
private fun rememberMatch(number: String): ContactMatch? {
    val ctx = LocalContext.current
    val m by produceState<ContactMatch?>(null, number) {
        value = withContext(Dispatchers.IO) { ContactRepo.lookup(ctx, number) }
    }
    return m
}

// ---------------------------------------------------------------------------
// Background: full photo while ringing, blurred photo during the call.
// ---------------------------------------------------------------------------

/** Average colour of a horizontal band of the photo (0f = top, 1f = bottom). */
private fun bandColor(b: Bitmap, from: Float, to: Float): Color {
    val y0 = (b.height * from).toInt().coerceIn(0, b.height - 1)
    val h = (b.height * (to - from)).toInt().coerceIn(1, b.height - y0)
    val small = Bitmap.createScaledBitmap(Bitmap.createBitmap(b, 0, y0, b.width, h), 12, 6, true)
    var r = 0L; var g = 0L; var bl = 0L
    for (x in 0 until small.width) for (y in 0 until small.height) {
        val p = small.getPixel(x, y)
        r += (p shr 16) and 0xff; g += (p shr 8) and 0xff; bl += p and 0xff
    }
    val n = small.width * small.height
    return Color((r / n).toInt(), (g / n).toInt(), (bl / n).toInt())
}

/** Same hue, but dark enough that white text on top stays readable. */
private fun Color.deepen(maxValue: Float, satBoost: Float = 1.15f): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    hsv[1] = (hsv[1] * satBoost).coerceAtMost(0.85f)
    hsv[2] = hsv[2].coerceAtMost(maxValue)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private data class PhotoColors(val glass: Color, val deep: Color)

@Composable
private fun CallBackground(
    photo: Bitmap?, ringing: Boolean, glassBottomPx: Float, video: java.io.File? = null, playVideo: Boolean = ringing,
    /** Sharp portrait photo: fill the whole screen instead of the upper 68 %. */
    fullBleed: Boolean = false,
) {
    // During the call the photo stays visible (slightly softened) behind the glass.
    val blur by animateDpAsState(if (ringing) 0.dp else 10.dp, tween(600), label = "blur")
    val dim by animateFloatAsState(if (ringing) 0f else 0.12f, tween(600), label = "dim")
    val glassAlpha = 1f
    val fadeStart by animateFloatAsState(if (ringing) 0.5f else 0.32f, tween(600), label = "fade")
    val colors by produceState<PhotoColors?>(null, photo) {
        value = photo?.let {
            withContext(Dispatchers.Default) {
                PhotoColors(
                    glass = bandColor(it, 0f, 0.35f).deepen(0.42f),
                    deep = bandColor(it, 0.6f, 1f).deepen(0.16f),
                )
            }
        }
    }
    val glass = colors?.glass ?: Color(0xFF2A2A2A)
    val deep = colors?.deep ?: Color.Black

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = maxHeight
        if (photo != null) {
            // Contact photos are small squares (often 480–720px). Filling the whole
            // screen would zoom them ~5x. Instead the photo covers the upper part
            // (less zoom, whole face visible) and melts into the photo's own deep colour.
            Box(Modifier.fillMaxSize().background(deep))
            Image(
                photo.asImageBitmap(), null,
                Modifier
                    .fillMaxWidth()
                    .height(if (fullBleed) screenH else screenH * 0.68f)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            if (fullBleed) Brush.verticalGradient(0f to Color.Black, 0.72f to Color.Black, 1f to Color.Black.copy(alpha = 0.35f))
                            else Brush.verticalGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .blur(blur),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            )

            // Caller video: full screen while ringing, fades to the (blurred) first frame once answered
            if (video != null) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = playVideo,
                    enter = fadeIn(tween(300)),
                    exit = fadeOut(tween(600)),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        LoopingVideo(video, Modifier.fillMaxSize())
                        // Outgoing: soften the video a little so the controls stay readable
                        val shade by animateFloatAsState(if (ringing) 0f else 0.28f, tween(400), label = "shade")
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shade }.background(Color.Black))
                    }
                }
            }

            // Frosted glass from the top, tinted with the photo's own colour,
            // fading out shortly below the name.
            val density = LocalDensity.current
            val target = if (glassBottomPx > 0f) with(density) { glassBottomPx.toDp() } + 70.dp else 340.dp
            val glassH by animateDpAsState(target, tween(400), label = "glassH")
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(glassH)
                    .graphicsLayer { alpha = glassAlpha; compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black, 0.55f to Color.Black.copy(alpha = 0.9f), 1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
            ) {
                Image(
                    photo.asImageBitmap(), null,
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .requiredHeight(screenH)
                        .blur(30.dp),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                )
                Box(Modifier.fillMaxSize().background(glass.copy(alpha = 0.55f)))
                Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.05f)))
            }

            // Gradient towards the bottom in a deep shade of the photo's colour
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        fadeStart to Color.Transparent,
                        (fadeStart + 0.2f) to deep.copy(alpha = 0.65f),
                        (fadeStart + 0.36f).coerceAtMost(0.95f) to deep.copy(alpha = 0.92f),
                        1.0f to deep,
                    )
                )
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0xFF55606E), Color(0xFF2A313B), Color(0xFF0E1116)))
                )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Incoming call
// ---------------------------------------------------------------------------

private val GlassFill = Color.White.copy(alpha = 0.16f)
private val GlassStroke = Color.White.copy(alpha = 0.22f)

@Composable
private fun IncomingContent(
    info: CallInfo, match: ContactMatch?, name: String, hasPhoto: Boolean,
    onNameBottom: (Float) -> Unit,
    accepted: Boolean,
    onAnswer: () -> Unit,
) {
    val actionsAlpha by animateFloatAsState(if (accepted) 0f else 1f, tween(180), label = "actions")
    // Remember the capability from while it was ringing (it disappears once answered)
    val canText = remember { info.call.details.can(Call.Details.CAPABILITY_RESPOND_VIA_TEXT) }
    val ctx = LocalContext.current
    var panel by remember { mutableStateOf<IncomingPanel?>(null) }
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(52.dp))

        Text(
            name,
            style = TextStyle(
                color = Color.White,
                fontSize = if (hasPhoto) 50.sp else 38.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = if (hasPhoto) 54.sp else 42.sp,
                letterSpacing = (-1).sp,
                shadow = nameShadow,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        val subtitle = when {
            match != null -> listOfNotNull(match.label, formatNumber(info.number)).joinToString("  ·  ")
            info.number.isBlank() -> "Rufnummer unterdrückt"
            else -> "Mobilfunk"
        }
        // Glass pill with label + number (+ WLAN symbol for WiFi calls)
        Row(
            Modifier
                .onGloballyPositioned { onNameBottom(it.boundsInRoot().bottom) }
                .clip(RoundedCornerShape(50))
                .background(GlassFill)
                .border(1.dp, GlassStroke, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (info.isWifi) WifiMark()
            Text(subtitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        if (match == null && info.number.isNotBlank()) {
            SpamHint(info.number, onDark = true, modifier = Modifier.padding(top = 10.dp))
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (!hasPhoto) Monogram(match?.name)
        }

        Row(Modifier.fillMaxWidth().graphicsLayer { alpha = actionsAlpha }, horizontalArrangement = Arrangement.SpaceEvenly) {
            SmallAction(Icons.Filled.NotificationsOff, "Stumm") {
                runCatching { ctx.getSystemService(TelecomManager::class.java).silenceRinger() }
            }
            if (canText || info.number.isNotBlank()) {
                SmallAction(Icons.Filled.Sms, "Nachricht") { panel = IncomingPanel.Reply }
            }
            if (info.number.isNotBlank()) {
                SmallAction(Icons.Filled.Alarm, "Erinnern") { panel = IncomingPanel.Remind }
            }
            SmallAction(Icons.Filled.CallEnd, "Ablehnen", tint = Color(0xFFFF6B60)) {
                CallManager.decline(info.call)
            }
        }
        Spacer(Modifier.height(34.dp))

        AnswerSlider(onAnswer = onAnswer)
        Spacer(Modifier.height(34.dp))
    }
    IncomingPanelHost(panel, info, match, name, canText, onClose = { panel = null })
    }
}

@Composable
private fun SmallAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String,
    tint: Color = Color.White, onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(62.dp).clip(CircleShape).background(GlassFill)
                .border(1.dp, GlassStroke, CircleShape).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = tint, modifier = Modifier.size(26.dp)) }
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, style = TextStyle(shadow = nameShadow))
    }
}

private enum class IncomingPanel { Reply, Remind }

/** Frosted glass sheet over the incoming call: quick replies or "remind me". */
@Composable
private fun IncomingPanelHost(
    panel: IncomingPanel?, info: CallInfo, match: ContactMatch?, name: String, canText: Boolean,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    AnimatedVisibility(panel != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) { detectTapGestures { onClose() } }
        )
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            panel != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 3 },
        ) {
            val shown = remember { mutableStateOf(panel) }
            if (panel != null) shown.value = panel
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF1C1C21).copy(alpha = 0.92f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(32.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                when (shown.value) {
                    IncomingPanel.Reply -> ReplyPanel(info, canText, onClose)
                    IncomingPanel.Remind -> RemindPanel(info, match, name, onClose)
                    null -> {}
                }
            }
        }
    }
}

@Composable
private fun PanelTitle(title: String, subtitle: String) {
    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
    Text(subtitle, color = Color.White.copy(0.55f), fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, bottom = 12.dp))
}

@Composable
private fun PanelRow(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.07f)).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White.copy(0.8f), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(text, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ReplyPanel(info: CallInfo, canText: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val replies = remember { QuickReplies.all(ctx) }
    val waPkg = remember {
        listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull {
            runCatching { ctx.packageManager.getPackageInfo(it, 0) }.isSuccess
        }
    }
    var viaWhatsApp by remember { mutableStateOf(!canText && waPkg != null) }
    var custom by remember { mutableStateOf("") }
    val send: (String) -> Unit = { msg ->
        onClose()
        if (viaWhatsApp && waPkg != null) {
            CallManager.decline(info.call)
            val digits = info.number.filter { it.isDigit() || it == '+' }
                .let { if (it.startsWith("+")) it.drop(1) else if (it.startsWith("00")) it.drop(2) else if (it.startsWith("0")) "49" + it.drop(1) else it }
            runCatching {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=" + Uri.encode(msg)))
                        .setPackage(waPkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        } else {
            info.call.reject(true, msg)
        }
    }
    PanelTitle("Nachricht senden", if (viaWhatsApp) "Anruf ablehnen und per WhatsApp antworten" else "Anruf ablehnen und per SMS antworten")
    Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
        replies.forEach { msg -> PanelRow(msg) { send(msg) } }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.07f))
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
            if (custom.isEmpty()) Text("Eigene Nachricht …", color = Color.White.copy(0.4f), fontSize = 16.sp)
            BasicTextField(
                custom, { custom = it },
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .background(if (custom.isBlank()) Color.White.copy(0.1f) else Color.White)
                .clickable(enabled = custom.isNotBlank()) { send(custom.trim()) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, "Senden", tint = if (custom.isBlank()) Color.White.copy(0.4f) else Color.Black, modifier = Modifier.size(18.dp))
        }
    }
    if (waPkg != null && canText) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "SMS", true to "WhatsApp").forEach { (wa, label) ->
                val active = viaWhatsApp == wa
                Text(
                    label, color = if (active) Color(0xFF111114) else Color.White.copy(0.75f),
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (active) Color.White.copy(0.92f) else Color.White.copy(0.08f))
                        .clickable { viaWhatsApp = wa }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun RemindPanel(info: CallInfo, match: ContactMatch?, name: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val remind: (Long, String) -> Unit = { at, label ->
        onClose()
        CallManager.decline(info.call)
        Reminders.schedule(ctx, info.number, match?.name ?: name, at)
        android.widget.Toast.makeText(ctx, "Ich erinnere dich $label", android.widget.Toast.LENGTH_SHORT).show()
    }
    PanelTitle("Erinnern", "Anruf ablehnen und später zurückrufen")
    val now = System.currentTimeMillis()
    PanelRow("In 15 Minuten", Icons.Filled.Alarm) { remind(now + 15 * 60_000L, "in 15 Minuten") }
    PanelRow("In 1 Stunde", Icons.Filled.Alarm) { remind(now + 60 * 60_000L, "in 1 Stunde") }
    PanelRow("Heute Abend", Icons.Filled.Alarm) { remind(Reminders.eveningMillis(), "heute Abend") }
    PanelRow("Morgen früh", Icons.Filled.Alarm) { remind(Reminders.tomorrowMorningMillis(), "morgen früh") }
}

/**
 * "Slide to answer": glass track, round knob; the label drifts and fades.
 * On success the slider simply glides out.
 */
@Composable
fun AnswerSlider(onAnswer: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val knobSize = 80.dp
    val inset = 7.dp
    val height = knobSize + inset * 2
    val nudge = 16.dp

    BoxWithConstraints(Modifier.padding(horizontal = 8.dp).fillMaxWidth().height(height)) {
        val maxX = with(density) { (maxWidth - knobSize - inset * 2).toPx() }.coerceAtLeast(1f)
        var x by remember { mutableFloatStateOf(0f) }
        var done by remember { mutableStateOf(false) }
        var armed by remember { mutableStateOf(false) }
        var dragging by remember { mutableStateOf(false) }
        var settle by remember { mutableStateOf<Job?>(null) }
        var exit by remember { mutableFloatStateOf(0f) }       // 0 → 1 when accepted
        val p = (x / maxX).coerceIn(0f, 1f)

        fun animateTo(target: Float, velocity: Float = 0f, spec: AnimationSpec<Float>) {
            settle?.cancel()
            settle = scope.launch { animate(x, target, velocity, spec) { v, _ -> x = v } }
        }

        fun accept() {
            done = true
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onAnswer() // answer right away; what follows is only visual
            settle?.cancel()
            scope.launch {
                launch { animate(x, maxX, animationSpec = tween(220, easing = FastOutSlowInEasing)) { v, _ -> x = v } }
                delay(160)
                animate(0f, 1f, animationSpec = tween(260, easing = FastOutSlowInEasing)) { v, _ -> exit = v }
            }
        }

        // Hint: the knob keeps nudging to the right while nobody touches it
        LaunchedEffect(Unit) {
            delay(700)
            val n = with(density) { nudge.toPx() }
            while (!done) {
                if (!dragging && x == 0f) {
                    animateTo(n, spec = tween(220, easing = FastOutSlowInEasing)); settle?.join()
                    if (!dragging && !done) {
                        animateTo(0f, spec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessLow)); settle?.join()
                    }
                }
                delay(1700)
            }
        }

        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = 1f - exit
                val sc = 1f - exit * 0.05f
                scaleX = sc; scaleY = sc
            }
        ) {
            // Glass track
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(50))
                    .background(GlassFill)
                    .background(Color.White.copy(alpha = p * 0.08f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(50)),
            )

            // Label: own area right of the knob, drifts along and fades out
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = inset + knobSize + nudge + 6.dp, end = 20.dp)
                    .graphicsLayer {
                        translationX = x * 0.35f
                        alpha = (1f - p * 2.2f).coerceIn(0f, 1f)
                    },
                contentAlignment = Alignment.Center,
            ) { ShimmerText("Zum Annehmen streichen") }

            // Knob (liquid)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((inset.toPx() + x).roundToInt(), 0) }
                    .size(knobSize)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        onDragStarted = { dragging = true; settle?.cancel() },
                        state = rememberDraggableState { delta ->
                            if (done) return@rememberDraggableState
                            x = (x + delta).coerceIn(0f, maxX)
                            val a = x / maxX > 0.85f
                            if (a != armed) {
                                armed = a
                                if (a) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onDragStopped = { velocity ->
                            dragging = false
                            if (done) return@draggable
                            val pr = x / maxX
                            if (pr > 0.85f || (pr > 0.5f && velocity > 2500f)) accept()
                            else animateTo(0f, velocity, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Call, null, tint = IOS.Green,
                    modifier = Modifier.size(36.dp).graphicsLayer { rotationZ = -p * 12f },
                )
            }
        }
    }
}

@Composable
private fun ShimmerText(text: String, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -250f,
        targetValue = 750f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "x",
    )
    val brush = Brush.linearGradient(
        colors = listOf(Color.White.copy(0.5f), Color.White, Color.White.copy(0.5f)),
        start = Offset(x - 160f, 0f),
        end = Offset(x + 160f, 0f),
    )
    Text(text, modifier = modifier, maxLines = 1, softWrap = false, style = TextStyle(brush = brush, fontSize = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp))
}

// ---------------------------------------------------------------------------
// SIM selection (dual SIM, "always ask")
// ---------------------------------------------------------------------------

private data class SimOption(val handle: PhoneAccountHandle, val label: String, val detail: String?, val color: Color)

@Composable
private fun SimPicker(info: CallInfo) {
    val ctx = LocalContext.current
    val options = remember(info.call) {
        val tm = ctx.getSystemService(TelecomManager::class.java)
        @Suppress("DEPRECATION")
        val fromCall = info.call.details.intentExtras
            ?.getParcelableArrayList(Call.AVAILABLE_PHONE_ACCOUNTS, PhoneAccountHandle::class.java)
        val handles = fromCall?.takeIf { it.isNotEmpty() }
            ?: runCatching { tm.callCapablePhoneAccounts }.getOrDefault(emptyList())
        handles.mapNotNull { h ->
            val acc = runCatching { tm.getPhoneAccount(h) }.getOrNull() ?: return@mapNotNull null
            SimOption(
                h, acc.label?.toString() ?: "SIM",
                acc.address?.schemeSpecificPart?.takeIf { it.isNotBlank() }?.let(::formatNumber)
                    ?: acc.shortDescription?.toString(),
                if (acc.highlightColor != 0) Color(acc.highlightColor) else IOS.Green,
            )
        }
    }
    var remember by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp)
                .clip(RoundedCornerShape(32.dp)).background(Color(0xFF1C1C21))
                .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(32.dp))
                .padding(20.dp),
        ) {
            Text("SIM für diesen Anruf", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(formatNumber(info.number), color = Color.White.copy(0.6f), fontSize = 15.sp)
            Spacer(Modifier.height(16.dp))
            options.forEach { o ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(0.06f))
                        .clickable { info.call.phoneAccountSelected(o.handle, remember) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(o.color.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.SimCard, null, tint = o.color, modifier = Modifier.size(24.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(o.label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        o.detail?.let { Text(it, color = Color.White.copy(0.6f), fontSize = 14.sp) }
                    }
                    Icon(Icons.Filled.Call, null, tint = IOS.Green)
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { remember = !remember }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.Switch(checked = remember, onCheckedChange = { remember = it })
                Spacer(Modifier.width(12.dp))
                Text("Immer diese SIM verwenden", color = Color.White, fontSize = 15.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Abbrechen", color = IOS.Red, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { info.call.disconnect() }.padding(12.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Ongoing call
// ---------------------------------------------------------------------------

@Composable
private fun OngoingContent(
    info: CallInfo,
    match: ContactMatch?,
    name: String,
    audio: CallAudioState?,
    others: List<CallInfo>,
    hasPhoto: Boolean,
    onNameBottom: (Float) -> Unit,
    onOpenApp: () -> Unit,
) {
    var keypad by remember { mutableStateOf(false) }
    var dtmf by remember { mutableStateOf("") }
    val ended = info.state == Call.STATE_DISCONNECTED
    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 70) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }
    var noteOpen by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        others.forEach { HeldCallPill(it) }
        Spacer(Modifier.height(if (keypad) 12.dp else if (others.isEmpty()) 40.dp else 12.dp))

        Column(
            Modifier.onGloballyPositioned { onNameBottom(it.boundsInRoot().bottom) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (keypad) {
                Text(name, color = Color.White.copy(0.8f), fontSize = 17.sp, maxLines = 1, style = TextStyle(shadow = nameShadow))
                Text(
                    dtmf.ifEmpty { " " }, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light,
                    maxLines = 1, overflow = TextOverflow.StartEllipsis,
                )
            } else {
                Text(
                    name,
                    style = TextStyle(
                        color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, lineHeight = 46.sp, letterSpacing = (-1).sp, shadow = nameShadow,
                    ),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                CallStatus(info)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // No photo: big, soft initials instead of the usual round avatar
            if (!hasPhoto && !keypad) Monogram(match?.name)
        }

        if (keypad) {
            Keypad(
                keyColor = Color.White.copy(alpha = 0.16f),
                pressedColor = Color.White.copy(alpha = 0.45f),
                onDown = { c ->
                    dtmf += c
                    info.call.playDtmfTone(c)
                    tone?.startTone(toneFor(c), 150)
                },
                onUp = { info.call.stopDtmfTone() },
            )
        } else {
            ControlGrid(
                info, audio, enabled = !ended, onKeypad = { keypad = true }, onOpenApp = onOpenApp, onNote = { noteOpen = true },
                held = others.firstOrNull { it.state == Call.STATE_HOLDING },
            )
        }

        Spacer(Modifier.height(34.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EndButton(enabled = !ended) { CallManager.hangup(info.call) }
            if (keypad) {
                Text(
                    "Ausblenden", color = Color.White, fontSize = 17.sp,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).clickable { keypad = false },
                )
            }
        }
        Spacer(Modifier.height(36.dp))
    }
    NoteOverlay(noteOpen, info, onClose = { noteOpen = false })
    }
}

/** Write a note during the call; it shows up later in the call history. */
@Composable
private fun NoteOverlay(open: Boolean, info: CallInfo, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val time = remember(info.call) { info.call.details.creationTimeMillis }
    var text by remember(info.call) {
        mutableStateOf(CallNotes.find(CallNotes.all(ctx), info.number, time)?.text ?: "")
    }
    val save = { CallNotes.set(ctx, info.number, time, text); onClose() }
    AnimatedVisibility(open, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                .pointerInput(Unit) { detectTapGestures { save() } }
        )
    }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            open,
            enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 3 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it / 3 },
        ) {
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            LaunchedEffect(Unit) { delay(250); runCatching { focus.requestFocus() } }
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF1C1C21).copy(alpha = 0.94f))
                    .border(1.dp, GlassStroke, RoundedCornerShape(32.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(18.dp),
            ) {
                PanelTitle("Notiz zum Anruf", "Erscheint später im Verlauf")
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 110.dp).clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.07f)).padding(16.dp)
                ) {
                    if (text.isEmpty()) Text("z. B. Termin Do 14 Uhr bestätigt …", color = Color.White.copy(0.4f), fontSize = 16.sp)
                    BasicTextField(
                        text, { text = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Speichern", color = Color(0xFF111114), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.White.copy(0.92f))
                        .clickable { save() }.padding(vertical = 14.dp),
                )
            }
        }
    }
}

/** Large, soft initials – used instead of a round avatar when there is no photo. */
@Composable
private fun Monogram(name: String?) {
    val ini = de.mackerts.telefon.initials(name)
    if (ini.isEmpty()) {
        Icon(Icons.Filled.Person, null, tint = Color.White.copy(alpha = 0.14f), modifier = Modifier.size(200.dp))
    } else {
        Text(
            ini,
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.06f))),
                fontSize = 180.sp, fontWeight = FontWeight.Black, letterSpacing = (-6).sp,
            ),
        )
    }
}

private fun toneFor(c: Char) = when (c) {
    in '0'..'9' -> ToneGenerator.TONE_DTMF_0 + (c - '0')
    '*' -> ToneGenerator.TONE_DTMF_S
    '#' -> ToneGenerator.TONE_DTMF_P
    else -> ToneGenerator.TONE_DTMF_0
}

@Composable
private fun CallStatus(info: CallInfo) {
    val text by produceState("", info.state, info.connectTimeMillis) {
        while (true) {
            value = when (info.state) {
                Call.STATE_SELECT_PHONE_ACCOUNT -> "SIM auswählen …"
                Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_NEW -> "Wählen …"
                Call.STATE_HOLDING -> "Gehalten"
                Call.STATE_DISCONNECTING -> "Wird beendet …"
                Call.STATE_DISCONNECTED -> "Anruf beendet"
                Call.STATE_ACTIVE -> if (info.connectTimeMillis > 0) {
                    val s = ((System.currentTimeMillis() - info.connectTimeMillis) / 1000).coerceAtLeast(0)
                    if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
                } else "0:00"
                else -> ""
            }
            delay(500)
        }
    }
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(GlassFill)
            .border(1.dp, GlassStroke, RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (info.isWifi) WifiMark()
        Text(
            text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}

/** Small WLAN symbol + label, shown when the call runs over WiFi. */
@Composable
private fun WifiMark() {
    Icon(Icons.Filled.Wifi, "WLAN-Anruf", tint = Color.White, modifier = Modifier.size(16.dp))
    Text(" WLAN", color = Color.White.copy(0.85f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Text("  ·  ", color = Color.White.copy(0.6f), fontSize = 14.sp)
}

@Composable
private fun HeldCallPill(info: CallInfo) {
    val match = rememberMatch(info.number)
    val name = rememberConferenceName(info) ?: match?.name ?: formatNumber(info.number)
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable { if (info.state == Call.STATE_HOLDING) info.call.unhold() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(match?.name, match?.photoUri, 28.dp, colorful = false)
        Spacer(Modifier.width(10.dp))
        Text(name, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
        Spacer(Modifier.width(10.dp))
        Text(
            if (info.state == Call.STATE_HOLDING) "Gehalten · Tauschen" else "",
            color = IOS.Green, fontSize = 15.sp, fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ControlGrid(
    info: CallInfo, audio: CallAudioState?, enabled: Boolean,
    onKeypad: () -> Unit, onOpenApp: () -> Unit, onNote: () -> Unit,
    held: CallInfo? = null,
) {
    val muted = audio?.isMuted == true
    val route = audio?.route ?: CallAudioState.ROUTE_EARPIECE
    val mask = audio?.supportedRouteMask ?: 0
    val hasBt = mask and CallAudioState.ROUTE_BLUETOOTH != 0
    var routeMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            ControlButton(Icons.Filled.MicOff, "Stumm", active = muted, enabled = enabled) { CallManager.setMuted(!muted) }
            ControlButton(Icons.Filled.Dialpad, "Tastenfeld", enabled = enabled, onClick = onKeypad)
            Box {
                val (icon, label) = when (route) {
                    CallAudioState.ROUTE_BLUETOOTH -> Icons.Filled.Bluetooth to "Audio"
                    CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Filled.Headset to "Audio"
                    else -> Icons.AutoMirrored.Filled.VolumeUp to (if (hasBt) "Audio" else "Lautsprecher")
                }
                ControlButton(
                    icon, label,
                    active = route == CallAudioState.ROUTE_SPEAKER || (hasBt && route == CallAudioState.ROUTE_BLUETOOTH),
                    enabled = enabled,
                ) {
                    if (hasBt) routeMenu = true
                    else CallManager.setRoute(
                        if (route == CallAudioState.ROUTE_SPEAKER) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER
                    )
                }
                DropdownMenu(routeMenu, onDismissRequest = { routeMenu = false }) {
                    listOfNotNull(
                        Triple(CallAudioState.ROUTE_BLUETOOTH, "Bluetooth", Icons.Filled.Bluetooth),
                        if (mask and CallAudioState.ROUTE_WIRED_HEADSET != 0) Triple(CallAudioState.ROUTE_WIRED_HEADSET, "Kopfhörer", Icons.Filled.Headset)
                        else Triple(CallAudioState.ROUTE_EARPIECE, "Telefon", Icons.Filled.PhoneAndroid),
                        Triple(CallAudioState.ROUTE_SPEAKER, "Lautsprecher", Icons.AutoMirrored.Filled.VolumeUp),
                    ).forEach { (r, text, ic) ->
                        DropdownMenuItem(
                            text = { Text(text + if (r == route) "  ✓" else "") },
                            leadingIcon = { Icon(ic, null) },
                            onClick = { routeMenu = false; CallManager.setRoute(r) },
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            if (held != null) {
                // Two calls: switch between them or join them (like on the iPhone)
                ControlButton(Icons.Filled.SwapCalls, "Tauschen", enabled = enabled) { CallManager.swap(info, held) }
                ControlButton(
                    Icons.AutoMirrored.Filled.CallMerge, "Zusammen­führen",
                    enabled = enabled && (info.canMerge || held.canMerge),
                ) { CallManager.merge(info, held) }
            } else {
                ControlButton(
                    Icons.Filled.Pause, "Halten",
                    active = info.state == Call.STATE_HOLDING,
                    enabled = enabled && info.canHold,
                ) { CallManager.toggleHold(info) }
                ControlButton(Icons.Filled.Add, "Hinzufügen", enabled = enabled, onClick = onOpenApp)
            }
            ControlButton(Icons.Filled.EditNote, "Notiz", enabled = enabled, onClick = onNote)
        }
    }
}

@Composable
private fun ControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f },
    ) {
        Box(
            Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else GlassFill)
                .border(1.dp, if (active) Color.White else GlassStroke, CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
fun EndButton(enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(78.dp)
            .clip(CircleShape)
            .background(IOS.Red.copy(alpha = if (enabled) 1f else 0.5f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.CallEnd, "Auflegen", tint = Color.White, modifier = Modifier.size(38.dp))
    }
}


/** For a conference: the participants' names ("Maja & Papa", "Maja, Papa +1"); null otherwise. */
@Composable
private fun rememberConferenceName(info: CallInfo): String? {
    if (!info.isConference) return null
    val ctx = LocalContext.current
    val numbers = info.call.children.mapNotNull { it.details.handle?.schemeSpecificPart }
    val names by produceState<List<String>>(emptyList(), numbers) {
        value = withContext(Dispatchers.IO) {
            numbers.map { n -> runCatching { ContactRepo.lookup(ctx, n)?.name }.getOrNull() ?: formatNumber(n) }
        }
    }
    return when {
        names.isEmpty() -> "Konferenz"
        names.size == 1 -> names[0]
        names.size == 2 -> "${names[0]} & ${names[1]}"
        else -> "${names[0]}, ${names[1]} +${names.size - 2}"
    }
}
