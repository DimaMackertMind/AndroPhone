package de.mackerts.telefon.ui

import android.provider.CallLog
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.ContactRepo
import de.mackerts.telefon.Dialer
import de.mackerts.telefon.RecentCall
import de.mackerts.telefon.formatDuration
import de.mackerts.telefon.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class CallDetail(val type: Int, val date: Long, val duration: Long, val wifi: Boolean)

/**
 * Details for one entry of the call history. Tapping a history row opens this –
 * it never calls by itself; calling needs the explicit "Anrufen" button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CallInfoSheet(
    r: RecentCall,
    isBlocked: Boolean,
    onDismiss: () -> Unit,
    onOpenContact: () -> Unit,
    onToggleBlock: () -> Unit,
) {
    val ctx = LocalContext.current
    val messenger = LocalMessenger.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close(then: () -> Unit) = scope.launch { state.hide() }.invokeOnCompletion { onDismiss(); then() }

    val match by produceState<de.mackerts.telefon.ContactMatch?>(null, r.number) {
        value = if (r.number.isBlank()) null else withContext(Dispatchers.IO) { runCatching { ContactRepo.lookup(ctx, r.number) }.getOrNull() }
    }
    val calls by produceState(emptyList<CallDetail>(), r.ids) {
        if (de.mackerts.telefon.Demo.on) {
            value = (0 until r.count).map { i ->
                CallDetail(if (i == 0) r.type else CallLog.Calls.OUTGOING_TYPE, r.date - i * 5_400_000L,
                    if (r.type == CallLog.Calls.MISSED_TYPE && i == 0) 0 else 64L + i * 191, r.wifi && i == 0)
            }
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                ctx.contentResolver.query(
                    CallLog.Calls.CONTENT_URI,
                    arrayOf(CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.FEATURES),
                    "${CallLog.Calls._ID} IN (${r.ids.joinToString(",")})", null, "${CallLog.Calls.DATE} DESC",
                )?.use { c ->
                    buildList {
                        while (c.moveToNext()) add(
                            CallDetail(c.getInt(0), c.getLong(1), c.getLong(2), c.getInt(3) and CallLog.Calls.FEATURES_WIFI != 0)
                        )
                    }
                }
            }.getOrNull().orEmpty()
        }
    }
    val hasNumber = r.number.isNotBlank()
    val title = match?.name ?: r.name ?: if (hasNumber) formatNumber(r.number) else "Unbekannt"

    val photo = rememberPhoto(match?.photoUri ?: r.photoUri, 600)
    val (glowA, glowB) = de.mackerts.telefon.avatarPalette(title)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = UI.Surface,
        scrimColor = Color.Black.copy(alpha = 0.28f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(bottom = 12.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Frosted header: the photo (or the avatar colours), heavily blurred and milky
            Box(Modifier.fillMaxWidth().height(250.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                if (photo != null) Image(
                    photo.asImageBitmap(), null,
                    Modifier.matchParentSize().scale(1.3f).blur(46.dp, BlurredEdgeTreatment.Unbounded),
                    contentScale = ContentScale.Crop, alpha = 0.75f,
                ) else Box(
                    Modifier.matchParentSize().background(
                        Brush.radialGradient(listOf(Color(glowA).copy(alpha = 0.45f), Color(glowB).copy(alpha = 0.15f), Color.Transparent))
                    )
                )
                // Milky veil that melts into the sheet
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0f to UI.Surface.copy(alpha = 0.35f), 0.55f to UI.Surface.copy(alpha = 0.55f), 1f to UI.Surface,
                        )
                    )
                )
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape).background(UI.Text.copy(alpha = 0.18f))
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 18.dp)) {
                    Box(
                        Modifier.size(92.dp).shadow(18.dp, CircleShape, ambientColor = Color.Black.copy(0.25f), spotColor = Color.Black.copy(0.25f))
                            .clip(CircleShape).background(Color.White.copy(alpha = 0.6f)).padding(3.dp),
                    ) { Avatar(title, match?.photoUri ?: r.photoUri, 86.dp) }
                    Spacer(Modifier.size(12.dp))
                    Text(
                        title, color = UI.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        letterSpacing = (-0.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    if (hasNumber) Text(
                        listOfNotNull(match?.label ?: r.label, formatNumber(r.number)).joinToString(" · "),
                        color = UI.Text2, fontSize = 14.sp,
                    )
                    if (hasNumber && match == null) SpamHint(r.number, onDark = false, modifier = Modifier.padding(top = 8.dp))
                    if (isBlocked) Text("Blockiert", color = UI.Missed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Compact round glass actions – calling only happens here, on purpose
            if (hasNumber) {
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    SheetAction(Icons.Filled.Call, "Anrufen", primary = true) { close { Dialer.call(ctx, r.number) } }
                    SheetAction(Icons.Outlined.ChatBubbleOutline, "Nachricht") { close { messenger(r.number) } }
                    SheetAction(
                        if (match != null) Icons.Outlined.Person else Icons.Outlined.PersonAdd,
                        if (match != null) "Kontakt" else "Speichern",
                    ) { close(onOpenContact) }
                }
            }

            // The individual calls of this entry – light, no heavy box
            Text(
                if (calls.size == 1) "ANRUF" else "ANRUFE",
                color = UI.Text3, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth().padding(start = 28.dp, top = 26.dp, bottom = 6.dp),
            )
            Column(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(UI.Text.copy(alpha = 0.035f))
                    .border(1.dp, UI.Text.copy(alpha = 0.06f), RoundedCornerShape(22.dp)),
            ) {
                calls.forEachIndexed { i, c ->
                    CallLine(c)
                    if (i < calls.lastIndex) Box(Modifier.padding(start = 50.dp).fillMaxWidth().height(0.5.dp).background(UI.Text.copy(alpha = 0.08f)))
                }
            }

            if (hasNumber) Row(
                Modifier.padding(top = 14.dp).clip(RoundedCornerShape(50)).clickable { close(onToggleBlock) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Block, null, tint = if (isBlocked) UI.Text2 else UI.Missed.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isBlocked) "Blockierung aufheben" else "Nummer blockieren",
                    color = if (isBlocked) UI.Text2 else UI.Missed.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, primary: Boolean = false, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape)
                .background(if (primary) UI.Text.copy(alpha = 0.9f) else UI.Text.copy(alpha = 0.06f))
                .border(1.dp, if (primary) Color.Transparent else UI.Text.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = if (primary) UI.OnText else UI.Text, modifier = Modifier.size(23.dp)) }
        Spacer(Modifier.size(6.dp))
        Text(label, color = UI.Text2, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CallLine(c: CallDetail) {
    val missed = c.type == CallLog.Calls.MISSED_TYPE || c.type == CallLog.Calls.REJECTED_TYPE
    val (icon, what) = when (c.type) {
        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade to "Ausgehend"
        CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Filled.CallMissed to "Verpasst"
        CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Filled.CallMissed to "Abgelehnt"
        CallLog.Calls.BLOCKED_TYPE -> Icons.Filled.Block to "Blockiert"
        else -> Icons.AutoMirrored.Filled.CallReceived to "Eingehend"
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (missed) UI.Missed else UI.Text3, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(what, color = if (missed) UI.Missed else UI.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(SimpleDateFormat("EE, d. MMM · HH:mm", Locale.GERMANY).format(Date(c.date)), color = UI.Text2, fontSize = 13.sp)
        }
        if (c.wifi) {
            Icon(Icons.Filled.Wifi, "WLAN-Anruf", tint = UI.Text2, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(if (c.duration > 0) formatDuration(c.duration) else "–", color = UI.Text2, fontSize = 14.sp)
    }
}
