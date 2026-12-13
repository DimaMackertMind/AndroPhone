package de.mackerts.telefon.ui

import android.provider.CallLog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Shield
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material.icons.filled.SettingsPhone
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.AppSettings
import de.mackerts.telefon.Birthday
import de.mackerts.telefon.CallHistory
import de.mackerts.telefon.CallNote
import de.mackerts.telefon.CallNotes
import de.mackerts.telefon.DialEntry
import de.mackerts.telefon.PhoneNumber
import de.mackerts.telefon.QuickReplies
import de.mackerts.telefon.SpeedDial
import de.mackerts.telefon.Stats
import de.mackerts.telefon.formatDuration
import de.mackerts.telefon.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

@Composable
internal fun SettingsScreen(
    dialIndex: List<DialEntry>,
    theme: Int, onTheme: (Int) -> Unit,
    onBack: () -> Unit, onOpenSpam: () -> Unit, onOpenStats: () -> Unit,
    onHistoryChanged: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var replies by remember { mutableStateOf(QuickReplies.all(ctx)) }
    var newReply by remember { mutableStateOf("") }
    var quietOn by remember { mutableStateOf(AppSettings.quietOn(ctx)) }
    var quietFrom by remember { mutableIntStateOf(AppSettings.quietFrom(ctx)) }
    var quietTo by remember { mutableIntStateOf(AppSettings.quietTo(ctx)) }
    var announce by remember { mutableStateOf(AppSettings.announce(ctx)) }
    var flip by remember { mutableStateOf(AppSettings.flipToSilence(ctx)) }
    var speed by remember { mutableStateOf(SpeedDial.all(ctx)) }
    var pickFor by remember { mutableStateOf<Char?>(null) }
    val saveQuiet = { AppSettings.setQuiet(ctx, quietOn, quietFrom, quietTo) }
    var confirmClear by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(UI.Bg).statusBarsPadding()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 60.dp)) {
            item {
                Row(Modifier.padding(start = 12.dp, top = 8.dp)) {
                    RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", onClick = onBack)
                }
                Header("Einstellungen")
            }

            item { SectionLabel("Design") }
            item {
                Row(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0 to "System", 1 to "Hell", 2 to "Dunkel").forEach { (v, label) ->
                        val active = theme == v
                        Text(
                            label, color = if (active) UI.OnText else UI.Text2,
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                .background(if (active) UI.Text.copy(alpha = 0.92f) else Color.Transparent)
                                .clickable { onTheme(v) }.padding(vertical = 12.dp),
                        )
                    }
                }
            }

            item { SectionLabel("Anrufe") }
            item {
                Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                    OverlayRow()
                    Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(0.5.dp).background(UI.Surface3))
                    SettingSwitch(
                        Icons.Filled.RecordVoiceOver, "Anrufer ansagen",
                        "Sagt beim Klingeln, wer anruft – praktisch mit Kopfhörern oder beim Kochen", announce,
                    ) { announce = it; AppSettings.setAnnounce(ctx, it) }
                    Divider(70.dp)
                    SettingSwitch(
                        Icons.Filled.ScreenRotation, "Umdrehen = stumm",
                        "Klingelt es, Handy mit dem Display nach unten hinlegen – sofort leise", flip,
                    ) { flip = it; AppSettings.setFlipToSilence(ctx, it) }
                    Divider(70.dp)
                    SettingSwitch(
                        Icons.Filled.Bedtime, "Ruhezeiten",
                        "In dieser Zeit klingeln nur Favoriten – alle anderen landen still im Verlauf", quietOn,
                    ) { quietOn = it; saveQuiet() }
                    if (quietOn) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 70.dp, end = 16.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HourStepper("Von", quietFrom) { quietFrom = it; saveQuiet() }
                            Spacer(Modifier.width(12.dp))
                            HourStepper("Bis", quietTo) { quietTo = it; saveQuiet() }
                        }
                    }
                    Divider(70.dp)
                    NavRow(Icons.Filled.Shield, "Spam-Schutz", "Blockierte Nummern, Unbekannte stumm", onOpenSpam)
                    Divider(70.dp)
                    NavRow(Icons.Filled.BarChart, "Statistik", "Wie viel du telefonierst", onOpenStats)
                    Divider(70.dp)
                    NavRow(Icons.Filled.SettingsPhone, "Anrufeinstellungen", "Rufumleitung, Anklopfen, Rufnummer anzeigen") {
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(android.telecom.TelecomManager.ACTION_SHOW_CALL_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure {
                            android.widget.Toast.makeText(ctx, "Anrufeinstellungen nicht gefunden", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                    Divider(70.dp)
                    NavRow(Icons.Filled.Voicemail, "Mailbox", "Mailbox-Nummer und Benachrichtigungen") {
                        runCatching {
                            ctx.startActivity(
                                android.content.Intent(android.telephony.TelephonyManager.ACTION_CONFIGURE_VOICEMAIL)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }.onFailure {
                            android.widget.Toast.makeText(ctx, "Mailbox-Einstellungen nicht gefunden", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                Text(
                    "Ruhezeiten und Spam-Schutz brauchen die Erlaubnis als Spam-App (wird im Spam-Schutz angefragt).",
                    color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
                )
            }

            item { SectionLabel("Schnellantworten") }
            item {
                Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                    replies.forEachIndexed { i, r ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Sms, null, tint = UI.Text3, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(r, color = UI.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            RoundIconButton(Icons.Filled.Close, "Entfernen", size = 40.dp, bg = Color.Transparent, tint = UI.Text3) {
                                QuickReplies.remove(ctx, r); replies = QuickReplies.all(ctx)
                            }
                        }
                        if (i < replies.lastIndex) Divider(46.dp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(UI.Surface)
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (newReply.isEmpty()) Text("Neue Antwort …", color = UI.Text3, fontSize = 16.sp)
                        BasicTextField(
                            newReply, { newReply = it }, singleLine = true,
                            textStyle = TextStyle(color = UI.Text, fontSize = 16.sp), cursorBrush = SolidColor(UI.Text),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RoundIconButton(Icons.Filled.Add, "Hinzufügen", bg = UI.Surface3) {
                        if (newReply.isNotBlank()) { QuickReplies.add(ctx, newReply); replies = QuickReplies.all(ctx); newReply = "" }
                    }
                }
                Text(
                    "Erscheinen beim Anruf unter „Nachricht“ – per SMS oder WhatsApp.",
                    color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
                )
            }

            item { SectionLabel("Kurzwahl") }
            item {
                Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                    speed.forEachIndexed { i, (digit, entry) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { pickFor = digit }
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(UI.Surface3), contentAlignment = Alignment.Center) {
                                Text("$digit", color = UI.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry?.name ?: "Nicht belegt", color = if (entry != null) UI.Text else UI.Text3, fontSize = 16.sp)
                                if (entry != null) Text(formatNumber(entry.number), color = UI.Text2, fontSize = 13.sp)
                            }
                            if (entry != null) RoundIconButton(Icons.Filled.Close, "Entfernen", size = 40.dp, bg = Color.Transparent, tint = UI.Text3) {
                                SpeedDial.set(ctx, digit, null, null); speed = SpeedDial.all(ctx)
                            } else Icon(Icons.Filled.Add, null, tint = UI.Text3, modifier = Modifier.padding(10.dp).size(20.dp))
                        }
                        if (i < speed.lastIndex) Divider(66.dp)
                    }
                }
                Text(
                    "Auf dem Tastenfeld die Ziffer lange drücken, um direkt anzurufen.",
                    color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
                )
            }

            item { SectionLabel("Verlauf") }
            item {
                Row(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface)
                        .clickable { confirmClear = true }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(UI.Missed.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.DeleteSweep, null, tint = UI.Missed, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Gesamten Verlauf löschen", color = UI.Missed, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Einzelne Einträge: im Verlauf lange drücken", color = UI.Text2, fontSize = 13.sp)
                    }
                }
            }

            item { SectionLabel("Sicherung") }
            item { BackupCard() }

            item { SectionLabel("Widget") }
            item {
                Row(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(Icons.Filled.Widgets)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "Startbildschirm lange drücken → Widgets → „Telefon Favoriten“. Zeigt deine ersten vier Favoriten zum Antippen.",
                        color = UI.Text2, fontSize = 14.sp, modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (confirmClear) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = UI.Surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Gesamten Verlauf löschen?", color = UI.Text) },
            text = { Text("Alle Anrufe in der Liste werden entfernt. Das lässt sich nicht rückgängig machen.", color = UI.Text2) },
            confirmButton = {
                Text(
                    "Löschen", color = Color.White, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Missed)
                        .clickable {
                            confirmClear = false
                            scope.launch {
                                val n = withContext(Dispatchers.IO) { runCatching { de.mackerts.telefon.ContactRepo.clearCallLog(ctx) }.getOrDefault(0) }
                                onHistoryChanged()
                                android.widget.Toast.makeText(ctx, "$n Einträge gelöscht", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                )
            },
            dismissButton = {
                Text(
                    "Abbrechen", color = UI.Text2,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { confirmClear = false }.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            },
        )
    }

    pickFor?.let { digit ->
        ContactPickerSheet("Kurzwahl $digit", dialIndex, onDismiss = { pickFor = null }) { e ->
            SpeedDial.set(ctx, digit, e.number, e.name); speed = SpeedDial.all(ctx); pickFor = null
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(UI.Surface3), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = UI.Text, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = UI.Text2, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UI.Text3)
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(UI.Surface2).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = UI.Text2, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp, end = 4.dp))
        Text("–", color = UI.Text, fontSize = 18.sp, modifier = Modifier.clip(CircleShape).clickable { onChange((hour + 23) % 24 ) }.padding(horizontal = 10.dp, vertical = 2.dp))
        Text("%02d:00".format(hour), color = UI.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("+", color = UI.Text, fontSize = 18.sp, modifier = Modifier.clip(CircleShape).clickable { onChange((hour + 1) % 24) }.padding(horizontal = 10.dp, vertical = 2.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactPickerSheet(title: String, index: List<DialEntry>, onDismiss: () -> Unit, onPick: (DialEntry) -> Unit) {
    var q by remember { mutableStateOf("") }
    val list = remember(q, index) {
        index.filter { q.isBlank() || it.name.contains(q, ignoreCase = true) || it.number.contains(q) }.take(80)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = UI.Surface,
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 40.dp, height = 4.dp).clip(CircleShape).background(UI.Surface3)) },
    ) {
        Column(Modifier.fillMaxHeight(0.8f).navigationBarsPadding()) {
            Text(title, color = UI.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.padding(horizontal = 6.dp)) { SearchField(q) { q = it } }
            LazyColumn {
                items(list, key = { it.contactId.toString() + it.number }) { e ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(e) }.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(e.name, e.photoUri, 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(e.name, color = UI.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${e.label} · ${formatNumber(e.number)}", color = UI.Text2, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Statistics
// ---------------------------------------------------------------------------

@Composable
internal fun StatsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val stats by produceState<de.mackerts.telefon.CallStats?>(null) {
        value = withContext(Dispatchers.IO) { Stats.compute(ctx) }
    }
    Box(Modifier.fillMaxSize().background(UI.Bg).statusBarsPadding()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 60.dp)) {
            item {
                Row(Modifier.padding(start = 12.dp, top = 8.dp)) {
                    RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", onClick = onBack)
                }
                Header("Statistik", "Letzte 30 Tage")
            }
            val s = stats ?: return@LazyColumn
            item {
                Column(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface).padding(20.dp)
                ) {
                    Text("Gesprächszeit", color = UI.Text2, fontSize = 14.sp)
                    Text(formatDuration(s.talkSeconds), color = UI.Text, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                    Spacer(Modifier.height(18.dp))
                    // Last 7 days as soft bars
                    val max = (s.perDay.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
                    Row(Modifier.fillMaxWidth().height(124.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        s.perDay.forEachIndexed { i, (day, sec) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                val frac = (sec.toFloat() / max).coerceIn(0.04f, 1f)
                                Box(
                                    Modifier.fillMaxWidth().height((84 * frac).dp).clip(RoundedCornerShape(10.dp))
                                        .background(UI.Text.copy(alpha = if (i == s.perDay.lastIndex) 0.85f else 0.22f))
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.GERMANY).take(2),
                                    color = UI.Text2, fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Eingehend", s.incoming, Icons.AutoMirrored.Filled.CallReceived, Modifier.weight(1f))
                    StatTile("Ausgehend", s.outgoing, Icons.AutoMirrored.Filled.CallMade, Modifier.weight(1f))
                    StatTile("Verpasst", s.missed, Icons.AutoMirrored.Filled.CallMissed, Modifier.weight(1f))
                }
            }
            if (s.top.isNotEmpty()) {
                item { SectionLabel("Am längsten telefoniert mit") }
                item {
                    val max = s.top.first().third.coerceAtLeast(1)
                    Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface).padding(vertical = 6.dp)) {
                        s.top.forEach { (_, name, sec) ->
                            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                                Row {
                                    Text(name, color = UI.Text, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatDuration(sec), color = UI.Text2, fontSize = 14.sp)
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(UI.Surface3)) {
                                    Box(Modifier.fillMaxWidth(sec.toFloat() / max).height(6.dp).clip(CircleShape).background(UI.Text.copy(alpha = 0.7f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: Int, icon: ImageVector, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(UI.Surface).padding(16.dp)) {
        Icon(icon, null, tint = UI.Text2, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(8.dp))
        Text("$value", color = UI.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(label, color = UI.Text2, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------------------
// Contact detail extras: birthday, notes, history
// ---------------------------------------------------------------------------

@Composable
internal fun ContactExtras(contactId: Long, numbers: List<PhoneNumber>) {
    val ctx = LocalContext.current
    val birthday by produceState<Birthday?>(null, contactId) {
        value = withContext(Dispatchers.IO) { de.mackerts.telefon.Birthdays.of(ctx, contactId) }
    }
    val history by produceState(emptyList<de.mackerts.telefon.LogEntry>(), numbers) {
        value = if (numbers.isEmpty()) emptyList() else withContext(Dispatchers.IO) { CallHistory.forNumbers(ctx, numbers.map { it.number }, 15) }
    }
    val notes by produceState(emptyList<CallNote>(), numbers) {
        value = withContext(Dispatchers.IO) { CallNotes.all(ctx) }
    }

    birthday?.let { b ->
        SectionLabel("Geburtstag")
        Row(
            Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Filled.Cake)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    if (b.isToday()) "Heute! " + (b.ageToday()?.let { "Wird $it" } ?: "") else b.label(),
                    color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                )
                if (!b.isToday()) {
                    val next = nextBirthdayInDays(b)
                    Text(if (next == 1L) "Morgen" else "In $next Tagen", color = UI.Text2, fontSize = 13.sp)
                }
            }
        }
    }

    if (history.isNotEmpty()) {
        SectionLabel("Verlauf")
        Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
            history.forEachIndexed { i, e ->
                val note = CallNotes.find(notes, e.number, e.date)
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.Top) {
                    val (icon, tint) = when (e.type) {
                        CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Filled.CallMissed to UI.Missed
                        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade to UI.Text2
                        else -> Icons.AutoMirrored.Filled.CallReceived to UI.Text2
                    }
                    Icon(icon, null, tint = tint, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            SimpleDateFormat("EE, d. MMM · HH:mm", Locale.GERMANY).format(Date(e.date)),
                            color = UI.Text, fontSize = 15.sp,
                        )
                        if (note != null) NoteChip(note.text)
                    }
                    if (e.wifi) {
                        Icon(Icons.Filled.Wifi, "WLAN-Anruf", tint = UI.Text2, modifier = Modifier.padding(top = 2.dp).size(15.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        if (e.duration > 0) formatDuration(e.duration) else if (e.type == CallLog.Calls.MISSED_TYPE) "Verpasst" else "–",
                        color = UI.Text2, fontSize = 14.sp,
                    )
                }
                if (i < history.lastIndex) Divider(48.dp)
            }
        }
    }
}

@Composable
internal fun NoteChip(text: String) {
    Row(
        Modifier.padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).background(UI.Surface2).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Filled.EditNote, null, tint = UI.Text2, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = UI.Text, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

private fun nextBirthdayInDays(b: Birthday): Long {
    val today = java.time.LocalDate.now()
    var next = runCatching { java.time.LocalDate.of(today.year, b.month, b.day) }.getOrElse { java.time.LocalDate.of(today.year, 3, 1) }
    if (next.isBefore(today)) next = next.plusYears(1)
    return java.time.temporal.ChronoUnit.DAYS.between(today, next)
}


/** Contact detail: pick this contact's own ringtone. */
@Composable
internal fun RingtoneSection(contactId: Long) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val current by produceState<android.net.Uri?>(null, contactId, version) {
        value = withContext(Dispatchers.IO) { runCatching { de.mackerts.telefon.ContactRingtone.get(ctx, contactId) }.getOrNull() }
    }
    val title by produceState("Standard-Klingelton", current) {
        value = withContext(Dispatchers.IO) { de.mackerts.telefon.ContactRingtone.title(ctx, current) }
    }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = res.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            val default = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            runCatching { de.mackerts.telefon.ContactRingtone.set(ctx, contactId, uri?.takeIf { it != default && it != android.provider.Settings.System.DEFAULT_RINGTONE_URI }) }
            version++
        }
    }
    val launch = {
        picker.launch(
            android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "Klingelton für diesen Kontakt")
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(
                    android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                    current ?: android.provider.Settings.System.DEFAULT_RINGTONE_URI,
                )
        )
    }
    CompactRow(
        icon = Icons.Filled.MusicNote, title = "Klingelton",
        value = if (current == null) "Standard" else title,
        onClick = launch,
        onRemove = if (current != null) ({ runCatching { de.mackerts.telefon.ContactRingtone.set(ctx, contactId, null) }; version++ }) else null,
    )
}

/** iOS-style grouped row: small glyph tile, title, value + chevron on the right. Compact (52dp). */
@Composable
internal fun CompactRow(
    icon: ImageVector, title: String, value: String,
    thumb: android.graphics.Bitmap? = null, enabled: Boolean = true,
    onClick: () -> Unit, onRemove: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(enabled = enabled, onClick = onClick)
            .padding(start = 14.dp, end = if (onRemove != null) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(UI.Text.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            if (thumb != null) Image(thumb.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(icon, null, tint = UI.Text, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, color = UI.Text, fontSize = 16.sp, modifier = Modifier.weight(1f), maxLines = 1)
        Text(
            value, color = UI.Text2, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 170.dp),
        )
        if (onRemove != null) Box(
            Modifier.padding(start = 4.dp).size(32.dp).clip(CircleShape).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(UI.Text.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, "Entfernen", tint = UI.Text2, modifier = Modifier.size(11.dp))
            }
        } else Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = UI.Text3,
            modifier = Modifier.padding(start = 2.dp).size(20.dp),
        )
    }
}



/** Export / import of videos, photos, notes and settings (what Google doesn't sync). */
@Composable
private fun BackupCard() {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }
    fun toast(t: String) = android.widget.Toast.makeText(ctx, t, android.widget.Toast.LENGTH_LONG).show()

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = "Sicherung wird erstellt …"
        scope.launch {
            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { de.mackerts.telefon.Backup.export(ctx, uri) }
            }
            busy = null
            r.onSuccess { toast("Gesichert: ${it.videos} Videos, ${it.photos} Bilder, Notizen & Einstellungen") }
                .onFailure { toast("Sicherung fehlgeschlagen") }
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) confirmRestore = uri }

    Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface)) {
        NavRow(Icons.Filled.CloudUpload, "Sicherung erstellen", busy ?: "Videos, Anruferbilder, Notizen, Einstellungen") {
            if (busy == null) {
                val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.GERMANY).format(java.util.Date())
                exportLauncher.launch("Telefon-Sicherung-$day.zip")
            }
        }
        Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(0.5.dp).background(UI.Surface3))
        NavRow(Icons.Filled.CloudDownload, "Sicherung wiederherstellen", "Nach einem Reset oder auf neuem Handy") {
            if (busy == null) importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
        }
    }
    Text(
        "Kontakte selbst synchronisiert Google automatisch. Speichere die Sicherung am besten in Google Drive (im Speicherort-Dialog links „Drive“ wählen).",
        color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
    )

    confirmRestore?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmRestore = null },
            containerColor = UI.Surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Sicherung wiederherstellen?", color = UI.Text) },
            text = { Text("Videos, Anruferbilder, Notizen und Einstellungen aus der Sicherung werden übernommen. Vorhandene Einträge mit gleichem Kontakt werden ersetzt.", color = UI.Text2) },
            confirmButton = {
                Text(
                    "Wiederherstellen", color = UI.OnText, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Text).clickable {
                        confirmRestore = null
                        busy = "Wird wiederhergestellt …"
                        scope.launch {
                            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { de.mackerts.telefon.Backup.restore(ctx, uri) }
                            }
                            busy = null
                            r.onSuccess {
                                toast("Wiederhergestellt: ${it.videos} Videos, ${it.photos} Bilder" +
                                    if (it.unmatched > 0) " · ${it.unmatched} Kontakte nicht gefunden" else "")
                            }.onFailure { toast(it.message?.takeIf { m -> m.startsWith("Keine") } ?: "Wiederherstellen fehlgeschlagen") }
                        }
                    }.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            },
            dismissButton = {
                Text(
                    "Abbrechen", color = UI.Text, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Surface2).clickable { confirmRestore = null }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            },
        )
    }
}


/**
 * Without "Über anderen Apps einblenden" Android won't open our call screen while
 * another app is in use – the call then only shows as a small notification.
 */
@Composable
private fun OverlayRow() {
    val ctx = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var allowed by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(ctx)) }
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) allowed = android.provider.Settings.canDrawOverlays(ctx)
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    NavRow(
        Icons.Filled.Fullscreen,
        "Anrufbildschirm immer zeigen",
        if (allowed) "Aktiv – erscheint auch, wenn du gerade eine andere App nutzt"
        else "Aus – tippen und „Telefon“ erlauben, sonst nur kleine Benachrichtigung",
    ) {
        runCatching {
            ctx.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${ctx.packageName}"),
                )
            )
        }
    }
}
