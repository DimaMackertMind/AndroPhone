package de.mackerts.telefon.ui

import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.ContactEditor
import de.mackerts.telefon.EditField
import de.mackerts.telefon.EditableContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PHONE_TYPES = listOf(Phone.TYPE_MOBILE to "Mobil", Phone.TYPE_HOME to "Privat", Phone.TYPE_WORK to "Arbeit", Phone.TYPE_OTHER to "Sonstige")
private val EMAIL_TYPES = listOf(Email.TYPE_HOME to "Privat", Email.TYPE_WORK to "Arbeit", Email.TYPE_OTHER to "Sonstige")

private fun label(types: List<Pair<Int, String>>, type: Int) = types.firstOrNull { it.first == type }?.second ?: "Eigene"
private fun next(types: List<Pair<Int, String>>, type: Int): Int {
    val i = types.indexOfFirst { it.first == type }
    return types[(i + 1) % types.size].first
}

/**
 * Our own contact editor. [contactId] null = new contact ([prefillNumber] optional).
 * Saves straight into the Google account, Android syncs it with Google Contacts.
 */
@Composable
internal fun ContactEditScreen(
    contactId: Long?, lookupKey: String?, prefillNumber: String?,
    onCancel: () -> Unit, onSaved: (Long?) -> Unit, onDeleted: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<EditableContact?>(null) }
    var c by remember { mutableStateOf<EditableContact?>(null) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Photo: current one (sharp caller photo or contact photo) and a newly chosen one, saved with "Fertig"
    val photoPicker = rememberCallerPhotoPicker()
    var pendingPhoto by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val currentPhoto by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, contactId, lookupKey) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                de.mackerts.telefon.CallerPhotos.get(ctx, lookupKey)?.let { de.mackerts.telefon.CallerPhotos.load(it) }
                    ?: contactId?.let { id ->
                        ctx.contentResolver.query(
                            android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI, id),
                            arrayOf(android.provider.ContactsContract.Contacts.PHOTO_URI), null, null, null,
                        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    }?.let { de.mackerts.telefon.ContactRepo.loadBitmap(ctx, android.net.Uri.parse(it), 600) }
            }.getOrNull()
        }
    }
    BackHandler(enabled = photoPicker.idle, onBack = onCancel)

    LaunchedEffect(contactId) {
        val loaded = if (contactId == null) null else withContext(Dispatchers.IO) { runCatching { ContactEditor.load(ctx, contactId) }.getOrNull() }
        original = loaded
        c = loaded ?: EditableContact(phones = listOf(EditField(value = prefillNumber ?: "", type = Phone.TYPE_MOBILE)))
    }
    val cur = c

    val birthdayInvalid = cur != null && cur.birthday.isNotBlank() && ContactEditor.birthdayToStorage(cur.birthday) == null
    val canSave = cur != null && !saving && !birthdayInvalid &&
        (cur.displayName.isNotBlank() || cur.company.isNotBlank() || cur.phones.any { it.value.isNotBlank() })

    Box(Modifier.fillMaxSize().background(UI.Bg).statusBarsPadding().imePadding()) {
        Column(Modifier.fillMaxSize()) {
            // Top bar
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillButton("Abbrechen", filled = false, enabled = !saving, onClick = onCancel)
                Text(
                    if (contactId == null) "Neuer Kontakt" else "Bearbeiten",
                    color = UI.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                PillButton(if (saving) "…" else "Fertig", filled = true, enabled = canSave) {
                    val e = cur ?: return@PillButton
                    saving = true
                    scope.launch {
                        val portrait = pendingPhoto
                        val id = withContext(Dispatchers.IO) {
                            ContactEditor.save(ctx, e, original)?.also { newId ->
                                if (portrait != null) runCatching {
                                    val key = ctx.contentResolver.query(
                                        android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Contacts.CONTENT_URI, newId),
                                        arrayOf(android.provider.ContactsContract.Contacts.LOOKUP_KEY), null, null, null,
                                    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                                    if (key != null) de.mackerts.telefon.CallerPhotos.save(ctx, newId, key, portrait)
                                    de.mackerts.telefon.ContactRepo.clearPhotoCache()
                                }
                            }
                        }
                        saving = false
                        if (id == null) android.widget.Toast.makeText(ctx, "Speichern fehlgeschlagen", android.widget.Toast.LENGTH_SHORT).show()
                        else onSaved(id)
                    }
                }
            }
            if (cur == null) return@Column

            LazyColumn(contentPadding = PaddingValues(bottom = 60.dp)) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val shown = pendingPhoto ?: currentPhoto
                        Box(
                            Modifier.size(104.dp).clip(CircleShape).clickable { photoPicker.launch() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (shown != null) androidx.compose.foundation.Image(
                                shown.asImageBitmap(), null, Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                alignment = androidx.compose.ui.BiasAlignment(0f, -0.4f),
                            ) else Avatar(cur.displayName.ifBlank { cur.company }.ifBlank { "?" }, null, 104.dp)
                        }
                        Text(
                            when { photoPicker.busy -> "Lädt …"; shown != null -> "Bild ändern"; else -> "Bild hinzufügen" },
                            color = UI.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).background(UI.Surface2)
                                .clickable { photoPicker.launch() }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                item { SectionLabel("Name") }
                item {
                    Card {
                        Field("Vorname", cur.given, cap = KeyboardCapitalization.Words) { c = cur.copy(given = it) }
                        Divider(18.dp)
                        Field("Nachname", cur.family, cap = KeyboardCapitalization.Words) { c = cur.copy(family = it) }
                        Divider(18.dp)
                        Field("Firma", cur.company, cap = KeyboardCapitalization.Words) { c = cur.copy(company = it) }
                    }
                }

                item { SectionLabel("Telefon") }
                item {
                    Card {
                        cur.phones.forEachIndexed { i, p ->
                            ListFieldRow(
                                typeLabel = label(PHONE_TYPES, p.type), value = p.value, hint = "Telefonnummer",
                                keyboard = KeyboardType.Phone,
                                onType = { c = cur.copy(phones = cur.phones.mapIndexed { j, x -> if (j == i) x.copy(type = next(PHONE_TYPES, x.type)) else x }) },
                                onValue = { v -> c = cur.copy(phones = cur.phones.mapIndexed { j, x -> if (j == i) x.copy(value = v) else x }) },
                                onRemove = { c = cur.copy(phones = cur.phones.filterIndexed { j, _ -> j != i }) },
                            )
                            Divider(18.dp)
                        }
                        AddRow("Nummer hinzufügen") {
                            c = cur.copy(phones = cur.phones + EditField(type = if (cur.phones.isEmpty()) Phone.TYPE_MOBILE else Phone.TYPE_HOME))
                        }
                    }
                }

                item { SectionLabel("E-Mail") }
                item {
                    Card {
                        cur.emails.forEachIndexed { i, m ->
                            ListFieldRow(
                                typeLabel = label(EMAIL_TYPES, m.type), value = m.value, hint = "E-Mail-Adresse",
                                keyboard = KeyboardType.Email,
                                onType = { c = cur.copy(emails = cur.emails.mapIndexed { j, x -> if (j == i) x.copy(type = next(EMAIL_TYPES, x.type)) else x }) },
                                onValue = { v -> c = cur.copy(emails = cur.emails.mapIndexed { j, x -> if (j == i) x.copy(value = v) else x }) },
                                onRemove = { c = cur.copy(emails = cur.emails.filterIndexed { j, _ -> j != i }) },
                            )
                            Divider(18.dp)
                        }
                        AddRow("E-Mail hinzufügen") { c = cur.copy(emails = cur.emails + EditField(type = Email.TYPE_HOME)) }
                    }
                }

                item { SectionLabel("Weiteres") }
                item {
                    Card {
                        Field("Geburtstag (TT.MM.JJJJ)", cur.birthday, keyboard = KeyboardType.Number, error = birthdayInvalid) { v ->
                            c = cur.copy(birthday = v.filter { it.isDigit() || it == '.' }.take(10))
                        }
                        Divider(18.dp)
                        Field("Notiz", cur.note, singleLine = false, cap = KeyboardCapitalization.Sentences) { c = cur.copy(note = it) }
                    }
                    if (birthdayInvalid) Text(
                        "Geburtstag bitte als TT.MM.JJJJ oder TT.MM. eingeben",
                        color = UI.Missed, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp),
                    )
                    Text(
                        "Wird in deinem Google-Konto gespeichert und automatisch mit Google synchronisiert.",
                        color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp),
                    )
                }

                if (contactId != null) item {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Kontakt löschen", color = UI.Missed, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface)
                            .clickable(enabled = !saving) { confirmDelete = true }.padding(vertical = 16.dp),
                    )
                }
            }
        }
    }

    photoPicker.Overlays(cur?.displayName?.ifBlank { null } ?: cur?.company.orEmpty())
    photoPicker.source?.let { src ->
        PhotoEditor(
            src, cur?.displayName?.ifBlank { null } ?: "Neuer Kontakt",
            onCancel = { photoPicker.source = null },
            onDone = { portrait -> pendingPhoto = portrait; photoPicker.source = null },
        )
    }

    if (confirmDelete && contactId != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = UI.Surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Kontakt löschen?", color = UI.Text) },
            text = { Text("${cur?.displayName?.ifBlank { null } ?: "Dieser Kontakt"} wird überall gelöscht – auch in Google Kontakte.", color = UI.Text2) },
            confirmButton = {
                PillButton("Löschen", filled = true, danger = true) {
                    confirmDelete = false
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { ContactEditor.delete(ctx, contactId, lookupKey) }
                        if (ok) onDeleted()
                        else android.widget.Toast.makeText(ctx, "Löschen fehlgeschlagen", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            },
            dismissButton = { PillButton("Abbrechen", filled = false) { confirmDelete = false } },
        )
    }
}

@Composable
private fun PillButton(text: String, filled: Boolean, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    val bg = when {
        danger -> UI.Missed
        filled -> UI.Text.copy(alpha = if (enabled) 0.92f else 0.25f)
        else -> UI.Surface2
    }
    Text(
        text,
        color = when { danger -> Color.White; filled -> UI.OnText; else -> UI.Text },
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface)) { content() }
}

@Composable
private fun Field(
    hint: String, value: String,
    keyboard: KeyboardType = KeyboardType.Text, cap: KeyboardCapitalization = KeyboardCapitalization.None,
    singleLine: Boolean = true, error: Boolean = false,
    onChange: (String) -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp)) {
        if (value.isEmpty()) Text(hint, color = UI.Text3, fontSize = 16.sp)
        BasicTextField(
            value, onChange, singleLine = singleLine,
            textStyle = TextStyle(color = if (error) UI.Missed else UI.Text, fontSize = 16.sp),
            cursorBrush = SolidColor(UI.Text),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard, capitalization = cap),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ListFieldRow(
    typeLabel: String, value: String, hint: String, keyboard: KeyboardType,
    onType: () -> Unit, onValue: (String) -> Unit, onRemove: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tap the type to switch it (Mobil → Privat → Arbeit → …)
        Text(
            typeLabel, color = UI.Text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(86.dp).clip(RoundedCornerShape(50)).clickable(onClick = onType)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        )
        Box(Modifier.weight(1f).padding(vertical = 15.dp)) {
            if (value.isEmpty()) Text(hint, color = UI.Text3, fontSize = 16.sp)
            BasicTextField(
                value, onValue, singleLine = true,
                textStyle = TextStyle(color = UI.Text, fontSize = 16.sp), cursorBrush = SolidColor(UI.Text),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Close, "Entfernen", tint = UI.Text3, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun AddRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Add, null, tint = UI.Text2, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = UI.Text2, fontSize = 16.sp)
    }
}
