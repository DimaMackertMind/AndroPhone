package de.mackerts.telefon.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.PhoneNumberUtils
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.compositeOver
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.formatNumber
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt


/**
 * Row that can be swiped: right → call, left → message.
 * The action fires once the row is released past ~30% of its width.
 */
@Composable
fun SwipeRow(
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var x by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        val threshold = w * 0.3f
        val p = (abs(x) / threshold).coerceIn(0f, 1f)

        // Revealed action behind the row: a frosted glass circle, no loud colours
        if (x != 0f) {
            val right = x > 0
            Box(
                Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.28f * p)),
                contentAlignment = if (right) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Row(
                    Modifier.padding(horizontal = 24.dp).graphicsLayer {
                        val s = 0.75f + 0.25f * p + if (armed) 0.06f else 0f
                        scaleX = s; scaleY = s; alpha = p
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (armed) Color.White else Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = if (armed) 0f else 0.2f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (right) Icons.Filled.Call else Icons.Filled.ChatBubble, null,
                            tint = if (armed) Color.Black else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        val corner = 22.dp * p
        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), 0) }
                .graphicsLayer {
                    val sc = 1f - 0.03f * p
                    scaleX = sc; scaleY = sc
                }
                .clip(RoundedCornerShape(corner))
                .background(UI.Surface2.copy(alpha = p).compositeOver(UI.Surface))
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    state = rememberDraggableState { d ->
                        // a little resistance past the threshold
                        val nx = x + if (abs(x) > threshold) d * 0.35f else d
                        x = nx.coerceIn(-w * 0.6f, w * 0.6f)
                        val a = abs(x) >= threshold
                        if (a != armed) {
                            armed = a
                            if (a) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragStopped = { v ->
                        val fire = abs(x) >= threshold
                        val dir = x
                        if (fire) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            if (dir > 0) onSwipeRight() else onSwipeLeft()
                        }
                        armed = false
                        scope.launch {
                            animate(x, 0f, v, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { value, _ -> x = value }
                        }
                    },
                ),
        ) { content() }
    }
}

// ---------------------------------------------------------------------------
// Message app picker
// ---------------------------------------------------------------------------

/** Opens the "send message with …" sheet for a number. */
val LocalMessenger = staticCompositionLocalOf<(String) -> Unit> { {} }

private data class MessengerApp(val label: String, val pkg: String?, val intent: (String) -> Intent)

private fun e164(number: String): String =
    PhoneNumberUtils.formatNumberToE164(number, "DE") ?: number.filter { it.isDigit() || it == '+' }

private val MESSENGERS = listOf(
    MessengerApp("SMS", null) { n -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$n")) },
    MessengerApp("WhatsApp", "com.whatsapp") { n ->
        Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=${e164(n).removePrefix("+")}")).setPackage("com.whatsapp")
    },
    MessengerApp("WhatsApp Business", "com.whatsapp.w4b") { n ->
        Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=${e164(n).removePrefix("+")}")).setPackage("com.whatsapp.w4b")
    },
    MessengerApp("Telegram", "org.telegram.messenger") { n ->
        Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?phone=${e164(n).removePrefix("+")}")).setPackage("org.telegram.messenger")
    },
    MessengerApp("Signal", "org.thoughtcrime.securesms") { n ->
        Intent(Intent.ACTION_VIEW, Uri.parse("https://signal.me/#p/${e164(n)}")).setPackage("org.thoughtcrime.securesms")
    },
    MessengerApp("Threema", "ch.threema.app") { n -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$n")).setPackage("ch.threema.app") },
)

private fun installed(ctx: Context, pkg: String) =
    runCatching { ctx.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageSheet(number: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val apps = remember {
        MESSENGERS.filter { it.pkg == null || installed(ctx, it.pkg) }.map { app ->
            val smsPkg = if (app.pkg == null) android.provider.Telephony.Sms.getDefaultSmsPackage(ctx) else app.pkg
            val icon = smsPkg?.let { runCatching { ctx.packageManager.getApplicationIcon(it).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
            app to icon
        }
    }
    val name = remember(number) { runCatching { de.mackerts.telefon.ContactRepo.lookup(ctx, number)?.name }.getOrNull() }
    fun open(app: MessengerApp) {
        runCatching { ctx.startActivity(app.intent(number).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
    }
    // Floating frosted-glass action sheet (iOS style): grouped rows + separate cancel pill
    val glass = UI.Surface.copy(alpha = 0.90f)
    val stroke = Color.White.copy(alpha = if (UI.light) 0.7f else 0.10f)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(Modifier.padding(horizontal = 10.dp).navigationBarsPadding().padding(bottom = 10.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(glass)
                    .border(0.8.dp, stroke, RoundedCornerShape(26.dp)),
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Nachricht an", color = UI.Text2, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(name ?: formatNumber(number), color = UI.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (name != null) Text(formatNumber(number), color = UI.Text2, fontSize = 13.sp, maxLines = 1)
                }
                apps.forEach { (app, icon) ->
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(UI.Text.copy(alpha = 0.08f)))
                    Row(
                        Modifier.fillMaxWidth().clickable { open(app) }.padding(horizontal = 18.dp).height(54.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(UI.Text.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
                            if (icon != null) Image(icon, app.label, Modifier.size(32.dp))
                            else Icon(Icons.Filled.ChatBubble, null, tint = UI.Text, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UI.Text2.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(26.dp)).background(glass)
                    .border(0.8.dp, stroke, RoundedCornerShape(26.dp))
                    .clickable { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } },
                contentAlignment = Alignment.Center,
            ) { Text("Abbrechen", color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}
