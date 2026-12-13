package de.mackerts.telefon.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.key
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.AddAPhoto
import de.mackerts.telefon.AppSettings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mackerts.telefon.BlockedEntry
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import de.mackerts.telefon.Blocklist
import de.mackerts.telefon.SpamSettings
import de.mackerts.telefon.Contact
import de.mackerts.telefon.DialEntry
import de.mackerts.telefon.DialSearch
import de.mackerts.telefon.DialSuggestion
import de.mackerts.telefon.ContactRepo
import de.mackerts.telefon.Dialer
import de.mackerts.telefon.MissedCalls
import de.mackerts.telefon.PhoneNumber
import de.mackerts.telefon.RecentCall
import de.mackerts.telefon.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class Tab(val label: String, val icon: ImageVector) {
    Favorites("Favoriten", Icons.Filled.Star),
    Recents("Verlauf", Icons.Filled.History),
    Contacts("Kontakte", Icons.Filled.Group),
    Keypad("Wählen", Icons.Filled.Dialpad),
}

internal val CardShape = RoundedCornerShape(24.dp)

/** One row of a rounded card that is split into separate lazy items. */
internal fun Modifier.cardSegment(index: Int, last: Int): Modifier {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == last) 24.dp else 0.dp
    return this.padding(horizontal = 14.dp)
        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
        .background(UI.Surface)
}
internal val NavBarSpace = 110.dp

@Composable
fun PhoneApp(
    refresh: Int,
    isDefault: Boolean,
    onRequestDefault: () -> Unit,
    dialNumber: String?,
    onDialNumberConsumed: () -> Unit,
    showMissed: Int,
) {
    val ctx0 = LocalContext.current
    var themePref by remember { mutableIntStateOf(AppSettings.theme(ctx0)) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    UI.light = themePref == 1 || (themePref == 0 && !systemDark)
    val light = UI.light
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        (view.context as? android.app.Activity)?.window?.let { w ->
            androidx.core.view.WindowCompat.getInsetsController(w, view).apply {
                isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light
            }
        }
    }
    MaterialTheme(
        colorScheme = if (light) androidx.compose.material3.lightColorScheme(
            primary = UI.Text, background = UI.Bg, surface = UI.Surface, onSurface = UI.Text,
            surfaceContainer = UI.Surface, onSurfaceVariant = UI.Text2,
        ) else darkColorScheme(
            primary = UI.Text, background = UI.Bg, surface = UI.Surface2, onSurface = UI.Text,
        )
    ) {
        val ctx = LocalContext.current
        var tab by rememberSaveable { mutableStateOf(Tab.Recents) }
        var detailId by rememberSaveable { mutableStateOf<Long?>(null) }
        var typed by rememberSaveable { mutableStateOf("") }
        var missedOnly by rememberSaveable { mutableStateOf(false) }
        var localRefresh by remember { mutableIntStateOf(0) }

        LaunchedEffect(dialNumber) {
            if (dialNumber != null) {
                if (dialNumber.isNotEmpty()) typed = dialNumber
                tab = Tab.Keypad
                detailId = null
                onDialNumberConsumed()
            }
        }
        // Opening a contact (or another page) closes the keyboard from the search field
        val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        LaunchedEffect(detailId, tab) { keyboard?.hide(); focusManager.clearFocus() }
        LaunchedEffect(showMissed) {
            if (showMissed > 0) { tab = Tab.Recents; missedOnly = true; detailId = null }
        }
        // Looking at the call history counts as "seen" – but only while the app is really
        // in front of the user. In the background (or behind the lock screen) the history
        // also updates, and that must not swallow the missed-call notification.
        val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
        val lifeState by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
        val inFront = lifeState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        LaunchedEffect(tab, refresh, inFront) {
            if (tab == Tab.Recents && inFront) {
                delay(800) // a short look, not just a flash while switching apps
                withContext(Dispatchers.IO) { MissedCalls.clear(ctx) }
            }
        }

        val key = refresh + localRefresh
        val contacts by produceState(emptyList<Contact>(), key) { value = withContext(Dispatchers.IO) { ContactRepo.all(ctx) } }
        val recents by produceState(emptyList<RecentCall>(), key) { value = withContext(Dispatchers.IO) { ContactRepo.recents(ctx) } }
        val dialIndex by produceState(emptyList<DialEntry>(), key) { value = withContext(Dispatchers.IO) { DialSearch.index(ctx) } }
        val blocked by produceState(emptyList<BlockedEntry>(), key) { value = withContext(Dispatchers.IO) { Blocklist.all(ctx) } }
        var showSpam by rememberSaveable { mutableStateOf(false) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var showStats by rememberSaveable { mutableStateOf(false) }
        val notes by produceState(emptyList<de.mackerts.telefon.CallNote>(), key) {
            value = withContext(Dispatchers.IO) { de.mackerts.telefon.CallNotes.all(ctx) }
        }
        val birthdays by produceState(emptyMap<Long, de.mackerts.telefon.Birthday>(), key) {
            value = withContext(Dispatchers.IO) { de.mackerts.telefon.Birthdays.today(ctx) }
        }
        val scope = rememberCoroutineScope()
        val toggleBlock: (String) -> Unit = { number ->
            scope.launch {
                withContext(Dispatchers.IO) {
                    if (Blocklist.isBlocked(Blocklist.all(ctx), number)) Blocklist.unblock(ctx, number) else Blocklist.block(ctx, number)
                }
                localRefresh++
            }
        }

        val hazeState = dev.chrisbanes.haze.rememberHazeState()
        var messageNumber by remember { mutableStateOf<String?>(null) }
        var editRequest by remember { mutableStateOf<EditRequest?>(null) }
        var editVersion by remember { mutableIntStateOf(0) }
        messageNumber?.let { MessageSheet(it, onDismiss = { messageNumber = null }) }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalMessenger provides { n -> messageNumber = n },
            LocalContactEditor provides { id, key, n -> editRequest = EditRequest(id, key, n) },
        ) {
        Box(Modifier.fillMaxSize().background(UI.Bg)) {
            // Everything in here is what the frosted navigation blurs
            Box(Modifier.fillMaxSize().background(UI.Bg).hazeSource(hazeState).statusBarsPadding()) {
                when (tab) {
                    Tab.Favorites -> FavoritesScreen(
                        contacts.filter { it.starred }, contacts, dialIndex,
                        onOpen = { detailId = it.id },
                        onChanged = { localRefresh++ },
                    )
                    Tab.Recents -> RecentsScreen(
                        recents, missedOnly, onFilter = { missedOnly = it },
                        blocked = blocked, onToggleBlock = toggleBlock, onOpenSpam = { showSpam = true },
                        onOpenSettings = { showSettings = true },
                        notes = notes, onNotesChanged = { localRefresh++ },
                        birthdays = contacts.filter { it.id in birthdays.keys }, onOpenContact = { detailId = it },
                        onInfo = { r ->
                            val match = withContext(Dispatchers.IO) { ContactRepo.lookup(ctx, r.number) }
                            if (match != null) detailId = match.id else editRequest = EditRequest(null, null, r.number)
                        },
                    )
                    Tab.Contacts -> ContactsScreen(contacts, onOpen = { detailId = it.id })
                    Tab.Keypad -> KeypadScreen(typed, dialIndex, onChange = { typed = it })
                }
            }

            // Light fade at the very bottom (below the bar) – content stays visible behind the glass
            if (tab != Tab.Keypad) Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(60.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, UI.Bg.copy(alpha = 0.85f))))
            )
            Column(Modifier.align(Alignment.BottomCenter)) {
                if (!isDefault) DefaultBanner(onRequestDefault)
                FloatingNav(tab, hazeState) { tab = it; detailId = null }
            }

            AnimatedVisibility(
                visible = detailId != null,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                val c = remember(detailId, contacts) { contacts.firstOrNull { it.id == detailId } }
                if (c != null) key(editVersion) {
                    ContactDetail(
                        contact = c, onBack = { detailId = null }, onChanged = { localRefresh++ },
                        blocked = blocked, onToggleBlock = toggleBlock,
                    )
                }
            }
            BackHandler(enabled = detailId != null) { detailId = null }

            BackHandler(enabled = showSpam) { showSpam = false }

            AnimatedVisibility(
                visible = showSettings,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                SettingsScreen(
                    dialIndex, themePref, onTheme = { themePref = it; AppSettings.setTheme(ctx, it) },
                    onBack = { showSettings = false },
                    onOpenSpam = { showSpam = true }, onOpenStats = { showStats = true },
                    onHistoryChanged = { localRefresh++ },
                )
            }
            AnimatedVisibility(
                visible = showSpam,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                SpamScreen(blocked, onBack = { showSpam = false }, onToggleBlock = toggleBlock)
            }
            AnimatedVisibility(
                visible = showStats,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                StatsScreen(onBack = { showStats = false })
            }
            BackHandler(enabled = showSettings && !showSpam && !showStats) { showSettings = false }

            // Our own contact editor (on top of everything)
            AnimatedVisibility(
                visible = editRequest != null,
                enter = slideInVertically { it / 4 } + fadeIn(),
                exit = slideOutVertically { it / 4 } + fadeOut(),
            ) {
                val req = remember { mutableStateOf(editRequest) }
                if (editRequest != null) req.value = editRequest
                req.value?.let { r ->
                    key(r) {
                        ContactEditScreen(
                            contactId = r.contactId, lookupKey = r.lookupKey, prefillNumber = r.number,
                            onCancel = { editRequest = null },
                            onSaved = { id ->
                                editRequest = null
                                editVersion++
                                localRefresh++
                                if (id != null) detailId = id
                            },
                            onDeleted = {
                                editRequest = null
                                detailId = null
                                localRefresh++
                            },
                        )
                    }
                }
            }
            BackHandler(enabled = showStats) { showStats = false }
        }
        }
    }
}

/** Opens our own contact editor: (contactId or null for new, lookupKey, prefilled number). */
internal val LocalContactEditor = androidx.compose.runtime.staticCompositionLocalOf<(Long?, String?, String?) -> Unit> { { _, _, _ -> } }

private data class EditRequest(val contactId: Long?, val lookupKey: String?, val number: String?)

@Suppress("unused")
private fun addContactExternal(ctx: Context, number: String) {
    val i = Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
        type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
        putExtra(ContactsContract.Intents.Insert.PHONE, number)
    }
    runCatching { ctx.startActivity(i) }
}

// ---------------------------------------------------------------------------
// Chrome
// ---------------------------------------------------------------------------

/** Floating pill navigation; the active tab expands with its label. */
@Composable
private fun FloatingNav(selected: Tab, hazeState: HazeState, onSelect: (Tab) -> Unit) {
    val light = UI.light
    val glass = remember(light) {
        HazeBlurStyle {
            blurRadius(22.dp)
            backgroundColor(UI.Bg)
            noiseFactor(0.06f)
            colorEffects(listOf(HazeColorEffect.tint(if (light) Color.White.copy(alpha = 0.55f) else Color(0xFF2A2A31).copy(alpha = 0.28f))))
            fallbackColorEffect(HazeColorEffect.tint(UI.Surface2.copy(alpha = 0.96f)))
        }
    }
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .shadow(24.dp, RoundedCornerShape(36.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(36.dp))
                .hazeBlur(HazeInput.Sources(hazeState), style = glass)
                // glass edge: brighter on top, fading downwards
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        if (light) listOf(Color.White.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.06f))
                        else listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
                    ),
                    RoundedCornerShape(36.dp),
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { t ->
                val active = t == selected
                val bg by animateColorAsState(if (active) UI.Text.copy(alpha = 0.16f) else Color.Transparent, label = "navBg")
                val fg by animateColorAsState(if (active) UI.Text else UI.Text2, label = "navFg")
                Row(
                    Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(bg)
                        .clickable { onSelect(t) }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(t.icon, t.label, tint = fg, modifier = Modifier.size(24.dp))
                    AnimatedVisibility(active, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                        Text(
                            t.label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp), maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun Header(title: String, subtitle: String? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = UI.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            if (subtitle != null) Text(subtitle, color = UI.Text2, fontSize = 14.sp)
        }
        trailing()
    }
}

@Composable
internal fun RoundIconButton(
    icon: ImageVector, desc: String, size: Dp = 44.dp, bg: Color = UI.Surface2, tint: Color = UI.Text,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

@Composable
private fun DefaultBanner(onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(UI.AccentGradient)
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Call, null, tint = Color.Black)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Als Standard-Telefon-App festlegen", color = Color.Black, fontWeight = FontWeight.Bold)
            Text("Nötig für den eigenen Anrufbildschirm", color = Color.Black.copy(0.7f), fontSize = 13.sp)
        }
    }
}

@Composable
internal fun EmptyState(icon: ImageVector, title: String, text: String) {
    Column(
        Modifier.fillMaxSize().padding(bottom = NavBarSpace, start = 40.dp, end = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(80.dp).clip(CircleShape).background(UI.Surface2), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = UI.Text2, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = UI.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(text, color = UI.Text2, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text.uppercase(Locale.GERMANY), color = UI.Text3, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 26.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
internal fun Divider(start: Dp) {
    Box(Modifier.padding(start = start).fillMaxWidth().height(1.dp).background(UI.Stroke))
}

// ---------------------------------------------------------------------------
// Favoriten – große runde Kacheln
// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesScreen(
    favs: List<Contact>, all: List<Contact>, dialIndex: List<DialEntry>,
    onOpen: (Contact) -> Unit, onChanged: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    // Compact cards, three per row (2026: dense, not billboard-sized)
    val cols = 3
    // "Häufig angerufen": most called contacts of the last 60 days that aren't favourites yet
    val frequent by produceState(emptyList<Contact>(), favs, all) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val since = System.currentTimeMillis() - 60L * 86_400_000L
                val byId = all.associateBy { it.id }
                val counts = HashMap<Long, Int>()
                val seen = HashMap<String, Long?>()
                de.mackerts.telefon.CallHistory.entries(ctx, since).forEach { e ->
                    if (e.number.isBlank()) return@forEach
                    val id = seen.getOrPut(e.number) { ContactRepo.lookup(ctx, e.number)?.id } ?: return@forEach
                    counts[id] = (counts[id] ?: 0) + 1
                }
                counts.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }
                    .filter { !it.starred }.take(8)
            }.getOrDefault(emptyList())
        }
    }
    val star: (Long) -> Unit = { id ->
        scope.launch {
            withContext(Dispatchers.IO) {
                ContactRepo.setStarred(ctx, id, true)
                runCatching { de.mackerts.telefon.FavoritesWidget.update(ctx.applicationContext) }
            }
            onChanged()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Header("Favoriten", if (favs.isEmpty()) null else "Tippen zum Anrufen · Halten für Details")
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = NavBarSpace),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(favs, key = { it.id }) { c ->
                FavoritePoster(
                    c, compact = cols == 3,
                    onCall = {
                        scope.launch {
                            val n = withContext(Dispatchers.IO) { ContactRepo.numbers(ctx, c.id) }.firstOrNull()
                            if (n != null) Dialer.call(ctx, n.number) else onOpen(c)
                        }
                    },
                    onOpen = { onOpen(c) },
                )
            }
            item(key = "add") { AddFavoriteTile(compact = cols == 3) { picking = true } }
            if (frequent.isNotEmpty()) {
                item(key = "freq_label", span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = 18.dp)) {
                        Text("HÄUFIG ANGERUFEN", color = UI.Text3, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
                        Column(Modifier.fillMaxWidth().clip(CardShape).background(UI.Surface)) {
                            frequent.forEachIndexed { i, c ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { onOpen(c) }.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Avatar(c.name, c.thumbUri ?: c.photoUri, 36.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(c.name, color = UI.Text, fontSize = 16.sp,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    // Add as favourite – never calls
                                    Box(
                                        Modifier.size(36.dp).clip(CircleShape).clickable { star(c.id) },
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(Icons.Filled.StarBorder, "Zu Favoriten", tint = UI.Text3, modifier = Modifier.size(20.dp)) }
                                }
                                if (i < frequent.lastIndex) Divider(62.dp)
                            }
                        }
                    }
                }
            }
        }
    }
    if (picking) ContactPickerSheet("Favorit hinzufügen", dialIndex, onDismiss = { picking = false }) { e ->
        picking = false
        star(e.contactId)
    }
}

/** Big photo card: full-bleed picture, name on a real frosted-glass band (the photo itself, blurred). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritePoster(c: Contact, compact: Boolean, onCall: () -> Unit, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    // Sharp caller photo if set, else the contact photo
    val hq by produceState<android.graphics.Bitmap?>(null, c.lookupKey) {
        value = withContext(Dispatchers.IO) { de.mackerts.telefon.CallerPhotos.get(ctx, c.lookupKey)?.let { de.mackerts.telefon.CallerPhotos.load(it) } }
    }
    val photo = hq ?: rememberPhoto(c.photoUri, 700)
    val label by produceState<String?>(null, c.id) {
        value = withContext(Dispatchers.IO) { runCatching { ContactRepo.numbers(ctx, c.id).firstOrNull()?.label }.getOrNull() }
    }
    val shape = RoundedCornerShape(if (compact) 22.dp else 28.dp)
    val bandHeight = if (compact) 46.dp else 64.dp
    val (ga, gb) = de.mackerts.telefon.avatarPalette(c.name)
    // The picture – drawn twice: sharp, and blurred inside the glass band
    val picture: @Composable (Modifier) -> Unit = { m ->
        if (photo != null) Image(
            photo.asImageBitmap(), null, m.fillMaxSize(), contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(0f, -0.3f),
        ) else Box(m.fillMaxSize().background(Brush.linearGradient(listOf(Color(ga), Color(gb)))))
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(if (compact) 0.78f else 0.8f).clip(shape)
            .combinedClickable(onClick = onCall, onLongClick = onOpen),
    ) {
        picture(Modifier)
        if (photo == null) Text(
            initials(c.name), color = Color.White.copy(alpha = 0.92f), fontSize = if (compact) 34.sp else 46.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center).padding(bottom = bandHeight / 2),
        )
        // Frosted glass band: same picture, blurred, only visible at the bottom
        Box(
            Modifier.fillMaxSize().drawWithContent {
                clipRect(top = size.height - bandHeight.toPx()) { this@drawWithContent.drawContent() }
            }
        ) {
            picture(Modifier.blur(if (compact) 18.dp else 24.dp, BlurredEdgeTreatment.Rectangle))
            // Milky veil + light edge on top
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.16f)))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = bandHeight).fillMaxWidth().height(1.dp)
                .background(Color.White.copy(alpha = 0.35f))
        )
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().height(bandHeight)
                .padding(horizontal = if (compact) 10.dp else 16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                c.name, color = Color.White, fontSize = if (compact) 13.sp else 17.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.35f), blurRadius = 8f)),
            )
            if (!compact && label != null) Text(
                label!!, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp,
                style = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.3f), blurRadius = 6f)),
            )
        }
        // Thin glass edge around the whole card
        Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = 0.14f), shape))
    }
}

@Composable
private fun AddFavoriteTile(compact: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().aspectRatio(0.78f).clip(shape)
            .background(UI.Text.copy(alpha = 0.035f)).border(1.dp, UI.Text.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(UI.Text.copy(alpha = 0.07f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, null, tint = UI.Text2, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("Hinzufügen", color = UI.Text2, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun initials(name: String) =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

// ---------------------------------------------------------------------------
// Verlauf – nach Tagen gruppiert, in Karten
// ---------------------------------------------------------------------------

@Composable
private fun RecentsScreen(
    recents: List<RecentCall>,
    missedOnly: Boolean,
    onFilter: (Boolean) -> Unit,
    blocked: List<BlockedEntry>,
    onToggleBlock: (String) -> Unit,
    onOpenSpam: () -> Unit,
    onOpenSettings: () -> Unit,
    notes: List<de.mackerts.telefon.CallNote>,
    onNotesChanged: () -> Unit,
    birthdays: List<Contact>,
    onOpenContact: (Long) -> Unit,
    onInfo: suspend (RecentCall) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val list = if (missedOnly) recents.filter { it.missed } else recents
    val grouped = remember(list) { list.groupBy { dayLabel(it.date) } }
    // Tap on a row = info sheet. Never call on a plain tap (too easy to do by accident).
    var infoFor by remember { mutableStateOf<RecentCall?>(null) }
    infoFor?.let { r ->
        CallInfoSheet(
            r, isBlocked = Blocklist.isBlocked(blocked, r.number),
            onDismiss = { infoFor = null },
            onOpenContact = { scope.launch { onInfo(r) } },
            onToggleBlock = { onToggleBlock(r.number) },
        )
    }

    Column(Modifier.fillMaxSize()) {
        Header("Verlauf") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIconButton(Icons.Filled.Shield, "Spam-Schutz", onClick = onOpenSpam)
                RoundIconButton(Icons.Filled.Settings, "Einstellungen", onClick = onOpenSettings)
            }
        }
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Alle", !missedOnly) { onFilter(false) }
            Chip("Verpasst", missedOnly, activeColor = UI.Missed) { onFilter(true) }
        }
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.History, if (missedOnly) "Keine verpassten Anrufe" else "Noch keine Anrufe", "Hier erscheinen deine letzten Anrufe.")
            return
        }
        LazyColumn(
            Modifier.padding(top = 10.dp).fadeTopEdge(),
            contentPadding = PaddingValues(top = 4.dp, bottom = NavBarSpace),
        ) {
            if (birthdays.isNotEmpty() && !missedOnly) item(key = "bday") { BirthdayCard(birthdays, onOpenContact) }
            grouped.forEach { (day, calls) ->
                item(key = "d_$day") { SectionLabel(day) }
                itemsIndexed(calls, key = { _, r -> "r_${r.date}_${r.number}" }, contentType = { _, _ -> "recent" }) { i, r ->
                    val messenger = LocalMessenger.current
                    Column(Modifier.cardSegment(i, calls.lastIndex)) {
                        SwipeRow(
                            enabled = r.number.isNotBlank(),
                            onSwipeRight = { Dialer.call(ctx, r.number) },
                            onSwipeLeft = { messenger(r.number) },
                        ) {
                        RecentRow(
                            r, isBlocked = Blocklist.isBlocked(blocked, r.number),
                            onTap = { infoFor = r },
                            onInfo = { scope.launch { onInfo(r) } },
                            onToggleBlock = { onToggleBlock(r.number) },
                            note = de.mackerts.telefon.CallNotes.find(notes, r.number, r.date)?.text,
                            onNotesChanged = onNotesChanged,
                            onDelete = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { runCatching { ContactRepo.deleteCalls(ctx, r.ids) } }
                                    onNotesChanged() // reloads the history
                                }
                            },
                        )
                        }
                        if (i < calls.lastIndex) Divider(78.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, active: Boolean, activeColor: Color = UI.Accent, onClick: () -> Unit) {
    // Active: soft milky white instead of a loud colour
    val bg by animateColorAsState(if (active) UI.Text.copy(alpha = 0.92f) else UI.Surface2, label = "chip")
    Text(
        text,
        color = if (active) UI.OnText else UI.Text2,
        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentRow(
    r: RecentCall, isBlocked: Boolean,
    onTap: () -> Unit, onInfo: () -> Unit, onToggleBlock: () -> Unit,
    note: String? = null, onNotesChanged: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val contactEditor = LocalContactEditor.current
    var menu by remember { mutableStateOf(false) }
    var editNote by remember { mutableStateOf(false) }
    if (editNote) NoteDialog(note ?: "", onDismiss = { editNote = false }) { t ->
        de.mackerts.telefon.CallNotes.set(ctx, r.number, r.date, t); editNote = false; onNotesChanged()
    }
    Box {
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(onClick = onTap, onLongClick = { if (r.number.isNotBlank()) menu = true })
            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(r.name ?: r.number, r.photoUri, 50.dp)
            val (icon, color) = when (r.type) {
                CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Filled.CallMissed to UI.Missed
                CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade to UI.Text2
                CallLog.Calls.REJECTED_TYPE, CallLog.Calls.BLOCKED_TYPE -> Icons.Filled.Close to UI.Text2
                else -> Icons.AutoMirrored.Filled.CallReceived to UI.Text2
            }
            Box(
                Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp).size(22.dp).clip(CircleShape)
                    .background(UI.Surface).padding(2.dp).clip(CircleShape).background(UI.Surface3),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = color, modifier = Modifier.size(12.dp)) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    r.name ?: r.number.ifBlank { "Unbekannt" }.let(::formatNumber),
                    color = if (r.missed) UI.Missed else UI.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (r.count > 1) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${r.count}", color = UI.Text2, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Surface3).padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isBlocked) {
                    Text(
                        "Blockiert", color = UI.Missed, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Missed.copy(alpha = 0.15f))
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                if (r.wifi) {
                    Icon(Icons.Filled.Wifi, "WLAN-Anruf", tint = UI.Text2, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                }
                val sub = listOfNotNull(if (r.name != null) r.label else null, timeOf(r.date)).joinToString(" · ")
                Text(sub, color = UI.Text2, fontSize = 14.sp, maxLines = 1)
            }
            if (note != null) NoteChip(note)
        }
        RoundIconButton(Icons.Outlined.Info, "Details", size = 40.dp, bg = Color.Transparent, tint = UI.Text2, onClick = onInfo)
    }
    androidx.compose.material3.DropdownMenu(menu, onDismissRequest = { menu = false }, offset = androidx.compose.ui.unit.DpOffset(70.dp, 0.dp)) {
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(if (isBlocked) "Blockierung aufheben" else "Nummer blockieren", color = if (isBlocked) UI.Text else UI.Missed) },
            leadingIcon = { Icon(Icons.Filled.Block, null, tint = if (isBlocked) UI.Text2 else UI.Missed) },
            onClick = { menu = false; onToggleBlock() },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(if (note == null) "Notiz hinzufügen" else "Notiz bearbeiten") },
            leadingIcon = { Icon(Icons.Filled.EditNote, null) },
            onClick = { menu = false; editNote = true },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text("Nummer kopieren") },
            leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
            onClick = {
                menu = false
                ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Nummer", r.number))
            },
        )
        if (r.name == null) androidx.compose.material3.DropdownMenuItem(
            text = { Text("Als Kontakt speichern") },
            leadingIcon = { Icon(Icons.Filled.PersonAdd, null) },
            onClick = { menu = false; contactEditor(null, null, r.number) },
        )
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(if (r.count > 1) "Aus Verlauf löschen (${r.count})" else "Aus Verlauf löschen", color = UI.Missed) },
            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = UI.Missed) },
            onClick = { menu = false; onDelete() },
        )
    }
    }
}

private fun timeOf(ms: Long) = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(ms))

private fun dayLabel(ms: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val days = ((startOfDay(now) - startOfDay(then)) / DateUtils.DAY_IN_MILLIS).toInt()
    return when {
        days == 0 -> "Heute"
        days == 1 -> "Gestern"
        days < 7 -> SimpleDateFormat("EEEE", Locale.GERMANY).format(Date(ms))
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) -> SimpleDateFormat("d. MMMM", Locale.GERMANY).format(Date(ms))
        else -> SimpleDateFormat("d. MMMM yyyy", Locale.GERMANY).format(Date(ms))
    }
}

private fun startOfDay(c: Calendar): Long = (c.clone() as Calendar).apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

// ---------------------------------------------------------------------------
// Kontakte
// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactsScreen(contacts: List<Contact>, onOpen: (Contact) -> Unit) {
    val ctx = LocalContext.current
    val contactEditor = LocalContactEditor.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts else contacts.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { c ->
            val ch = c.name.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch.isLetter()) ch.toString() else "#"
        }
    }

    Column(Modifier.fillMaxSize()) {
        Header("Kontakte", if (contacts.isEmpty()) null else "${contacts.size} Kontakte") {
            RoundIconButton(Icons.Filled.PersonAdd, "Neuer Kontakt") {
                contactEditor(null, null, null)
            }
        }
        SearchField(query) { query = it }
        if (contacts.isEmpty()) {
            EmptyState(Icons.Filled.Group, "Keine Kontakte", "Lege mit + deinen ersten Kontakt an.")
            return
        }
        LazyColumn(
            Modifier.padding(top = 10.dp).fadeTopEdge(),
            contentPadding = PaddingValues(top = 4.dp, bottom = NavBarSpace),
        ) {
            grouped.forEach { (letter, list) ->
                stickyHeader(key = "h_$letter") {
                    Text(
                        letter, color = UI.Text2, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().background(UI.Bg).padding(start = 26.dp, top = 12.dp, bottom = 6.dp),
                    )
                }
                itemsIndexed(list, key = { _, c -> c.id }, contentType = { _, _ -> "contact" }) { i, c ->
                    val messenger = LocalMessenger.current
                    val rowScope = rememberCoroutineScope()
                    // first number of the contact, loaded only when swiped
                    fun withNumber(action: (String) -> Unit) = rowScope.launch {
                        val n = withContext(Dispatchers.IO) { ContactRepo.numbers(ctx, c.id).firstOrNull()?.number }
                        if (n != null) action(n) else onOpen(c)
                    }
                    Column(Modifier.cardSegment(i, list.lastIndex)) {
                        SwipeRow(
                            onSwipeRight = { withNumber { Dialer.call(ctx, it) } },
                            onSwipeLeft = { withNumber { messenger(it) } },
                        ) {
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpen(c) }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Avatar(c.name, c.thumbUri, 42.dp)
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    c.name, color = UI.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                                )
                                if (c.starred) Icon(Icons.Filled.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                            }
                        }
                            if (i < list.lastIndex) Divider(70.dp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit) {
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp))
            .background(UI.Surface2).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = UI.Text2, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Kontakte durchsuchen", color = UI.Text3, fontSize = 16.sp)
            BasicTextField(
                value, onChange, singleLine = true,
                textStyle = TextStyle(color = UI.Text, fontSize = 16.sp),
                cursorBrush = SolidColor(UI.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(Icons.Filled.Close, "Leeren", tint = UI.Text2, modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") })
        }
    }
}

// ---------------------------------------------------------------------------
// Kontakt-Detail
// ---------------------------------------------------------------------------

@Composable
private fun ContactDetail(
    contact: Contact, onBack: () -> Unit, onChanged: () -> Unit,
    blocked: List<BlockedEntry>, onToggleBlock: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val contactEditor = LocalContactEditor.current
    val numbers by produceState(emptyList<PhoneNumber>(), contact.id) {
        value = withContext(Dispatchers.IO) { ContactRepo.numbers(ctx, contact.id) }
    }
    var starred by remember(contact.id) { mutableStateOf(contact.starred) }
    // Sharp caller photo (if set in this app) wins over the 720px contact photo
    var photoVersion by remember { mutableIntStateOf(0) }
    val hqFile = remember(contact.lookupKey, photoVersion) { de.mackerts.telefon.CallerPhotos.get(ctx, contact.lookupKey) }
    val hqPhoto by produceState(hqFile?.let { de.mackerts.telefon.CallerPhotos.cached(it) }, hqFile?.path, hqFile?.lastModified(), photoVersion) {
        value = hqFile?.let { f -> withContext(Dispatchers.IO) { de.mackerts.telefon.CallerPhotos.load(f) } }
    }
    val contactPhoto = rememberPhoto(contact.photoUri)
    val photo = hqPhoto ?: contactPhoto
    val photoPicker = rememberCallerPhotoPicker()
    val photoBusy = photoPicker.busy
    val launchPhotoPicker = { photoPicker.launch() }
    val first = numbers.firstOrNull()?.number
    val messenger = LocalMessenger.current
    val scope = rememberCoroutineScope()
    var videoVersion by remember { mutableIntStateOf(0) }
    val videoFile = remember(contact.lookupKey, videoVersion) { de.mackerts.telefon.CallerVideos.get(ctx, contact.lookupKey) }
    var mediaMode by remember(contact.lookupKey) { mutableIntStateOf(de.mackerts.telefon.CallerMedia.mode(ctx, contact.lookupKey)) }
    // What's shown (here and on the call screen): video unless "Bild" was chosen and a photo exists
    val video = videoFile.takeIf { mediaMode != de.mackerts.telefon.CallerMedia.PHOTO || photo == null }
    val videoThumb by produceState<android.graphics.Bitmap?>(null, videoFile, videoVersion) {
        value = videoFile?.let { withContext(Dispatchers.IO) { de.mackerts.telefon.CallerVideos.frame(it) } }
    }
    var videoBusy by remember { mutableStateOf(false) }
    val pickVideo = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) scope.launch {
            videoBusy = true
            withContext(Dispatchers.IO) { de.mackerts.telefon.CallerVideos.set(ctx, contact.lookupKey, uri) }
            videoBusy = false
            videoVersion++
        }
    }
    val launchPicker = {
        pickVideo.launch(
            androidx.activity.result.PickVisualMediaRequest(
                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.VideoOnly
            )
        )
    }

    Box(Modifier.fillMaxSize().background(UI.Bg)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                val hasMedia = photo != null || video != null
                Box(Modifier.fillMaxWidth().height(if (hasMedia) 580.dp else 456.dp)) {
                    if (video != null) {
                        key(videoVersion) { LoopingVideo(video, Modifier.fillMaxSize()) }
                    } else if (photo != null) {
                        Image(photo.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        // Soft coloured glow behind the initials
                        val (a, _) = de.mackerts.telefon.avatarPalette(contact.name)
                        // Glow centred on the avatar
                        Box(
                            Modifier.align(Alignment.TopCenter).offset(y = (-44).dp).size(420.dp).background(
                                Brush.radialGradient(listOf(Color(a).copy(alpha = 0.40f), Color(a).copy(alpha = 0.12f), Color.Transparent))
                            )
                        )
                        // Sits fully above the name, with a calm gap in between
                        Avatar(contact.name, null, 116.dp, Modifier.align(Alignment.TopCenter).padding(top = 108.dp))
                    }
                    if (hasMedia) Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(0.45f), 0.2f to Color.Transparent,
                                *(if (UI.light) arrayOf(
                                    // Light: melt into the background earlier so dark text/buttons sit on a calm, light area
                                    0.42f to Color.Transparent, 0.62f to UI.Bg.copy(alpha = 0.82f), 0.74f to UI.Bg.copy(alpha = 0.96f),
                                ) else arrayOf(0.5f to Color.Transparent, 0.82f to UI.Bg.copy(alpha = 0.75f))),
                                1f to UI.Bg,
                            )
                        )
                    )
                    // White text on photos/videos and in dark mode; dark text on the light, photo-less hero
                    val ink = if (UI.light) UI.Text else Color.White
                    androidx.compose.runtime.CompositionLocalProvider(LocalHeroInk provides ink) {
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            contact.name, color = ink, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, lineHeight = 38.sp, letterSpacing = (-0.5).sp,
                        )
                        numbers.firstOrNull()?.let {
                            Text("${it.label} · ${formatNumber(it.number)}", color = ink.copy(0.7f), fontSize = 15.sp)
                        }
                        Spacer(Modifier.height(22.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                    ActionPill(Icons.Filled.Call, "Anrufen", Modifier.weight(1f), primary = true, enabled = first != null) {
                        first?.let { Dialer.call(ctx, it) }
                    }
                    ActionPill(Icons.Outlined.ChatBubbleOutline, "Nachricht", Modifier.weight(1f), enabled = first != null) {
                        first?.let { messenger(it) }
                    }
                    ActionPill(if (starred) Icons.Filled.Star else Icons.Outlined.StarOutline, "Favorit", Modifier.weight(1f), highlight = starred) {
                        starred = !starred
                        ContactRepo.setStarred(ctx, contact.id, starred)
                        Thread { runCatching { de.mackerts.telefon.FavoritesWidget.update(ctx.applicationContext) } }.start()
                        onChanged()
                    }
                    val anyBlocked = numbers.any { Blocklist.isBlocked(blocked, it.number) }
                    ActionPill(
                        Icons.Filled.Block, if (anyBlocked) "Freigeben" else "Blockieren", Modifier.weight(1f),
                        enabled = numbers.isNotEmpty(), danger = !anyBlocked,
                    ) {
                        // block/unblock all numbers of this contact together
                        numbers.filter { Blocklist.isBlocked(blocked, it.number) == anyBlocked }.forEach { onToggleBlock(it.number) }
                    }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    }
                }
            }
            if (numbers.isNotEmpty()) {
                item { SectionLabel("Telefon") }
                item {
                    Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                        numbers.forEachIndexed { i, n ->
                            NumberRow(n)
                            if (i < numbers.lastIndex) Divider(18.dp)
                        }
                    }
                }
            }
            item { SectionLabel("Beim Anruf") }
            item(key = "callstyle") {
                Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(CardShape).background(UI.Surface)) {
                    RingtoneSection(contact.id)
                    Divider(56.dp)
                    CompactRow(
                        icon = Icons.Filled.AddAPhoto, title = "Anruferbild", thumb = hqPhoto,
                        value = when { photoBusy -> "Lädt …"; hqPhoto != null -> "Ändern"; else -> "Wählen" },
                        enabled = !photoBusy, onClick = launchPhotoPicker,
                        onRemove = if (hqPhoto != null) ({
                            de.mackerts.telefon.CallerPhotos.remove(ctx, contact.lookupKey)
                            photoVersion++
                        }) else null,
                    )
                    Divider(56.dp)
                    CompactRow(
                        icon = Icons.Filled.VideoLibrary, title = "Anrufervideo", thumb = videoThumb,
                        value = when { videoBusy -> "Speichert …"; videoFile != null -> "Ändern"; else -> "Hinzufügen" },
                        enabled = !videoBusy, onClick = { launchPicker() },
                        onRemove = if (videoFile != null && !videoBusy) ({
                            de.mackerts.telefon.CallerVideos.remove(ctx, contact.lookupKey)
                            videoVersion++
                        }) else null,
                    )
                    // Both set: choose what the call screen shows
                    if (videoFile != null && photo != null) {
                        Divider(56.dp)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 14.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(UI.Text.copy(alpha = 0.07f)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Visibility, null, tint = UI.Text, modifier = Modifier.size(17.dp)) }
                            Spacer(Modifier.width(12.dp))
                            Text("Zeigen", color = UI.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            val showsVideo = mediaMode != de.mackerts.telefon.CallerMedia.PHOTO
                            Row(Modifier.clip(RoundedCornerShape(50)).background(UI.Text.copy(alpha = 0.06f)).padding(3.dp)) {
                                listOf(true to "Video", false to "Bild").forEach { (isVideo, label) ->
                                    val active = showsVideo == isVideo
                                    Text(
                                        label, color = if (active) UI.Text else UI.Text2,
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clip(RoundedCornerShape(50))
                                            .then(if (active) Modifier.shadow(2.dp, RoundedCornerShape(50)).background(UI.Surface) else Modifier)
                                            .clickable {
                                                val m = if (isVideo) de.mackerts.telefon.CallerMedia.VIDEO else de.mackerts.telefon.CallerMedia.PHOTO
                                                mediaMode = m
                                                de.mackerts.telefon.CallerMedia.setMode(ctx, contact.lookupKey, m)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "Das Video läuft beim Klingeln, dein Klingelton bleibt.",
                    color = UI.Text3, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                )
            }
            item(key = "extras") { Column { ContactExtras(contact.id, numbers) } }
        }

        // Floating top buttons
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", bg = Color.Black.copy(0.4f), tint = Color.White, onClick = onBack)
            Spacer(Modifier.weight(1f))
            RoundIconButton(Icons.Filled.AddAPhoto, "Anruferbild", bg = Color.Black.copy(0.4f), tint = Color.White) {
                if (!photoBusy) launchPhotoPicker()
            }
            Spacer(Modifier.width(10.dp))
            RoundIconButton(Icons.Filled.Edit, "Bearbeiten", bg = Color.Black.copy(0.4f), tint = Color.White) {
                contactEditor(contact.id, contact.lookupKey, null)
            }
        }

        photoPicker.Host(contact.id, contact.lookupKey, contact.name) {
            photoVersion++
            onChanged() // contact photo (thumbnails) changed too
        }
    }
}

private val LocalHeroInk = androidx.compose.runtime.staticCompositionLocalOf { Color.White }

@Composable
private fun ActionPill(
    icon: ImageVector, label: String, modifier: Modifier,
    primary: Boolean = false, highlight: Boolean = false, enabled: Boolean = true, danger: Boolean = false,
    onClick: () -> Unit,
) {
    // Compact frosted-glass button, icon above label (like a 2026 contact card). Monochrome.
    val alpha = if (enabled) 1f else 0.4f
    val ink = LocalHeroInk.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.height(58.dp).graphicsLayer { this.alpha = alpha }
            .then(
                if (UI.light) Modifier
                    .clip(shape)
                    .background(if (highlight) Color.White else Color.White.copy(alpha = 0.72f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.9f), shape)
                else Modifier.clip(shape)
                    .background(ink.copy(alpha = if (highlight) 0.24f else 0.10f))
                    .border(0.8.dp, ink.copy(alpha = 0.14f), shape)
            )
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = ink.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberRow(n: PhoneNumber) {
    val ctx = LocalContext.current
    val messenger = LocalMessenger.current
    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(
                onClick = { Dialer.call(ctx, n.number) },
                onLongClick = {
                    ctx.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Nummer", n.number))
                },
            )
            .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(n.label, color = UI.Text2, fontSize = 13.sp)
            Text(formatNumber(n.number), color = UI.Text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
        RoundIconButton(Icons.Outlined.ChatBubbleOutline, "Nachricht", size = 42.dp, bg = UI.Surface3, tint = UI.Text) {
            messenger(n.number)
        }
        Spacer(Modifier.width(8.dp))
        RoundIconButton(Icons.Outlined.Call, "Anrufen", size = 42.dp, bg = UI.Surface3, tint = UI.Text) {
            Dialer.call(ctx, n.number)
        }
    }
}

// ---------------------------------------------------------------------------
// Wählen
// ---------------------------------------------------------------------------

@Composable
private fun KeypadScreen(number: String, index: List<DialEntry>, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val contactEditor = LocalContactEditor.current
    val tonesOn = remember {
        Settings.System.getInt(ctx.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 1
    }
    val tone = remember { if (tonesOn) runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 60) }.getOrNull() else null }
    DisposableEffect(Unit) { onDispose { tone?.release() } }

    val suggestions by produceState(emptyList<DialSuggestion>(), number, index) {
        value = withContext(Dispatchers.Default) { DialSearch.search(index, number, limit = 200) }
    }
    val exact = suggestions.firstOrNull { it.exact }

    // Codes like *#06# (IMEI) or *#*#…#*#* work right as you type them
    var imei by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(number) {
        when (val r = de.mackerts.telefon.SpecialCodes.check(ctx, number)) {
            is de.mackerts.telefon.SpecialCodes.Result.Imei -> { imei = r.values; onChange("") }
            de.mackerts.telefon.SpecialCodes.Result.Handled -> onChange("")
            null -> {}
        }
    }
    imei?.let { values ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { imei = null },
            containerColor = UI.Surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("IMEI", color = UI.Text) },
            text = {
                if (values.isNotEmpty()) Column {
                    values.forEachIndexed { i, v ->
                        if (values.size > 1) Text("SIM ${i + 1}", color = UI.Text2, fontSize = 13.sp)
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(v, color = UI.Text, fontSize = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
                        }
                        if (i < values.lastIndex) Spacer(Modifier.height(10.dp))
                    }
                } else Text(
                    "Android gibt die IMEI nur an System-Apps heraus. Du findest sie unter Einstellungen → Über das Telefon.",
                    color = UI.Text2,
                )
            },
            confirmButton = {
                if (values.isEmpty()) Text(
                    "Öffnen", color = UI.OnText, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Text).clickable {
                        imei = null
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)) }
                    }.padding(horizontal = 18.dp, vertical = 10.dp),
                ) else Text(
                    "OK", color = UI.OnText, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Text).clickable { imei = null }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                )
            },
            dismissButton = if (values.isEmpty()) ({
                Text(
                    "Schließen", color = UI.Text, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Surface2).clickable { imei = null }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }) else null,
        )
    }

    Column(
        Modifier.fillMaxSize().padding(bottom = NavBarSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Suggestions fill the free space above the number, growing upwards.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            androidx.compose.animation.AnimatedVisibility(
                visible = suggestions.isNotEmpty() && exact == null,
                enter = fadeIn() + androidx.compose.animation.expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    if (suggestions.size > 1) Text(
                        "${suggestions.size} Treffer",
                        color = UI.Text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                    )
                    // All matches, scrollable; the card hugs its content when there are few
                    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                    LaunchedEffect(number) { listState.scrollToItem(0) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.clip(CardShape).background(UI.Surface),
                    ) {
                        itemsIndexed(
                            suggestions,
                            key = { _, sug -> "${sug.entry.contactId}_${sug.entry.number}" },
                            contentType = { _, _ -> "sug" },
                        ) { i, sug ->
                            SuggestionRow(sug.entry, onPick = { onChange(sug.entry.number.filter { it.isDigit() || it == '+' }) })
                            if (i < suggestions.lastIndex) Divider(70.dp)
                        }
                    }
                }
            }
        }
        val shown = formatNumber(number)
        Spacer(Modifier.height(14.dp))
        Text(
            shown.ifEmpty { " " },
            color = UI.Text,
            fontSize = when {
                shown.length > 16 -> 28.sp
                shown.length > 12 -> 34.sp
                else -> 40.sp
            },
            fontWeight = FontWeight.Light,
            letterSpacing = 1.sp,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        // Hint below the number only takes space while it shows something
        val hasHint = exact != null || (suggestions.isEmpty() && number.length >= 3)
        Box(
            Modifier.animateContentSize().then(if (hasHint) Modifier.padding(top = 6.dp).height(40.dp) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when {
                exact != null -> Row(
                    Modifier.clip(RoundedCornerShape(50)).background(UI.Text.copy(alpha = 0.14f))
                        .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(exact.entry.name, exact.entry.photoUri, 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(exact.entry.name, color = UI.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(" · ${exact.entry.label}", color = UI.Text2, fontSize = 14.sp)
                }
                suggestions.isEmpty() && number.length >= 3 && number.none { it == '*' || it == '#' } -> Row(
                    Modifier.clip(RoundedCornerShape(50)).clickable { contactEditor(null, null, number) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, null, tint = UI.Text, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Als Kontakt speichern", color = UI.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(22.dp))

        Keypad(
            keyColor = UI.Surface2,
            pressedColor = UI.Surface3,
            keySize = 76.dp,
            hSpacing = 24.dp,
            vSpacing = 14.dp,
            digitWeight = FontWeight.Light,
            letterColor = UI.Text2,
            digitColor = UI.Text,
            onDown = { c ->
                onChange(number + c)
                tone?.startTone(dtmfTone(c), 120)
            },
            onLongPress = { c ->
                when {
                    c == '0' && number.endsWith("0") -> { onChange(number.dropLast(1) + "+"); true }
                    c == '1' && number == "1" -> { onChange(""); Dialer.callVoicemail(ctx); true }
                    c in '2'..'9' && number == c.toString() -> {
                        val e = de.mackerts.telefon.SpeedDial.get(ctx, c)
                        if (e != null) { onChange(""); Dialer.call(ctx, e.number); true }
                        else {
                            android.widget.Toast.makeText(ctx, "Kurzwahl $c ist frei – in den Einstellungen belegen", android.widget.Toast.LENGTH_SHORT).show()
                            false
                        }
                    }
                    else -> false
                }
            },
        )

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Spacer(Modifier.size(76.dp))
            Box(
                Modifier.size(76.dp)
                    .shadow(18.dp, CircleShape, ambientColor = UI.Accent, spotColor = UI.Accent)
                    .clip(CircleShape).background(UI.AccentGradient)
                    .clickable {
                        if (number.isEmpty()) Dialer.lastNumber(ctx)?.let(onChange)
                        else { Dialer.call(ctx, number); onChange("") }
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Call, "Anrufen", tint = Color.Black, modifier = Modifier.size(34.dp)) }
            Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                if (number.isNotEmpty()) {
                    @OptIn(ExperimentalFoundationApi::class)
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).combinedClickable(
                            onClick = { onChange(number.dropLast(1)) },
                            onLongClick = { onChange("") },
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, "Löschen", tint = UI.Text2, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(e: DialEntry, onPick: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onPick).padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(e.name, e.photoUri, 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${e.label} · ${formatNumber(e.number)}", color = UI.Text2, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RoundIconButton(Icons.Filled.Call, "Anrufen", size = 40.dp, bg = UI.Text.copy(alpha = 0.16f), tint = UI.Text) {
            Dialer.call(ctx, e.number)
        }
    }
}

private fun dtmfTone(c: Char) = when (c) {
    in '0'..'9' -> ToneGenerator.TONE_DTMF_0 + (c - '0')
    '*' -> ToneGenerator.TONE_DTMF_S
    '#' -> ToneGenerator.TONE_DTMF_P
    else -> ToneGenerator.TONE_DTMF_0
}


// ---------------------------------------------------------------------------
// Spam-Schutz
// ---------------------------------------------------------------------------

@Composable
private fun SpamScreen(blocked: List<BlockedEntry>, onBack: () -> Unit, onToggleBlock: (String) -> Unit) {
    val ctx = LocalContext.current
    var blockHidden by remember { mutableStateOf(SpamSettings.blockHidden(ctx)) }
    var silenceUnknown by remember { mutableStateOf(SpamSettings.silenceUnknown(ctx)) }
    var newNumber by remember { mutableStateOf("") }
    val available = remember { Blocklist.available(ctx) }
    val roleManager = remember { ctx.getSystemService(android.app.role.RoleManager::class.java) }
    var hasScreeningRole by remember { mutableStateOf(roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING)) }
    val roleLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { hasScreeningRole = roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING) }
    // The switches only work while we are the call screening app
    fun ensureRole() {
        if (!hasScreeningRole && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_CALL_SCREENING))
            roleLauncher.launch(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_CALL_SCREENING))
    }

    Box(Modifier.fillMaxSize().background(UI.Bg).statusBarsPadding()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", onClick = onBack)
                }
                Header("Spam-Schutz", "Unerwünschte Anrufe fernhalten")
            }

            item { SectionLabel("Automatisch") }
            item {
                Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                    SettingSwitch(
                        Icons.Filled.VisibilityOff, "Unterdrückte Nummern blockieren",
                        "Anrufe ohne Rufnummer werden abgewiesen", blockHidden,
                    ) { blockHidden = it; SpamSettings.setBlockHidden(ctx, it); if (it) ensureRole() }
                    Divider(70.dp)
                    SettingSwitch(
                        Icons.Filled.NotificationsOff, "Unbekannte stummschalten",
                        "Nummern, die nicht in deinen Kontakten sind, klingeln nicht – stehen aber im Verlauf",
                        silenceUnknown,
                    ) { silenceUnknown = it; SpamSettings.setSilenceUnknown(ctx, it); if (it) ensureRole() }
                }
            }
            if ((blockHidden || silenceUnknown) && !hasScreeningRole) item {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(UI.Missed.copy(alpha = 0.14f)).clickable { ensureRole() }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Damit die Schalter wirken, muss Telefon als Spam-App erlaubt sein. Tippen zum Erlauben.",
                        color = UI.Text, fontSize = 14.sp, modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Text(
                    "Zusätzlich prüft der Spamfilter der Google Telefon-App im Hintergrund weiter, " +
                        "sofern dort unter Einstellungen → Anrufer-ID & Spam „Spamanrufe filtern“ aktiv ist.",
                    color = UI.Text3, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp),
                )
            }

            item { SectionLabel("Spam-Warnung") }
            item {
                var pbOn by remember { mutableStateOf(de.mackerts.telefon.SpamCheck.enabled(ctx)) }
                var token by remember { mutableStateOf(de.mackerts.telefon.SpamCheck.token(ctx)) }
                var saved by remember { mutableStateOf(token.isNotEmpty()) }
                Column(Modifier.padding(horizontal = 14.dp).clip(CardShape).background(UI.Surface)) {
                    SettingSwitch(
                        Icons.Filled.Warning, "Mit PhoneBlock prüfen",
                        "Unbekannte Anrufer werden mit der kostenlosen Spam-Datenbank PhoneBlock geprüft. Es wird nur gewarnt, nie blockiert.",
                        pbOn,
                    ) { pbOn = it; de.mackerts.telefon.SpamCheck.setEnabled(ctx, it) }
                    if (pbOn) {
                        Divider(70.dp)
                        Row(
                            Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f)) {
                                if (token.isEmpty()) Text("Schlüssel (optional)", color = UI.Text3, fontSize = 15.sp)
                                BasicTextField(
                                    token, { token = it.trim(); saved = false },
                                    singleLine = true, textStyle = TextStyle(color = UI.Text, fontSize = 15.sp),
                                    cursorBrush = SolidColor(UI.Text),
                                    visualTransformation = if (saved) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Text(
                                if (saved && token.isNotEmpty()) "Gespeichert" else "Speichern",
                                color = if (saved) UI.Text2 else UI.OnText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clip(RoundedCornerShape(50))
                                    .background(if (saved) Color.Transparent else UI.Text)
                                    .clickable(enabled = !saved) {
                                        de.mackerts.telefon.SpamCheck.setToken(ctx, token); saved = true
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (pbOn) Text(
                    (if (token.isEmpty() || !saved) "Ohne Schlüssel wird die Nummer an PhoneBlock geschickt. " else "Mit Schlüssel wird nur ein Prüfwert statt der Nummer gesendet. ") +
                        "Den kostenlosen Schlüssel bekommst du nach Anmeldung auf phoneblock.net in den Einstellungen (API-Zugang). Tippen zum Öffnen.",
                    color = UI.Text3, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp).clickable {
                        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://phoneblock.net/phoneblock/"))) }
                    },
                )
            }

            item { SectionLabel("Blockierte Nummern") }
            item {
                Row(
                    Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(UI.Surface)
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (newNumber.isEmpty()) Text("Nummer eingeben", color = UI.Text3, fontSize = 16.sp)
                        BasicTextField(
                            newNumber, { v -> newNumber = v.filter { it.isDigit() || it == '+' || it == ' ' } },
                            singleLine = true, textStyle = TextStyle(color = UI.Text, fontSize = 16.sp),
                            cursorBrush = SolidColor(UI.Text),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    RoundIconButton(Icons.Filled.Block, "Blockieren", bg = UI.Missed.copy(alpha = 0.16f), tint = UI.Missed) {
                        if (newNumber.isNotBlank()) { onToggleBlock(newNumber.trim()); newNumber = "" }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (!available) item {
                Text("Blockieren ist nur möglich, solange diese App die Standard-Telefon-App ist.",
                    color = UI.Missed, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 26.dp))
            }
            if (blocked.isEmpty()) item {
                Text("Noch keine Nummern blockiert.\nTipp: Im Verlauf eine Zeile lange drücken → „Nummer blockieren“.",
                    color = UI.Text2, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp))
            }
            itemsIndexed(blocked, key = { _, e -> e.id }) { i, e ->
                Column(Modifier.cardSegment(i, blocked.lastIndex)) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Block, null, tint = UI.Missed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(formatNumber(e.number), color = UI.Text, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Text(
                            "Freigeben", color = UI.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onToggleBlock(e.number) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    if (i < blocked.lastIndex) Divider(52.dp)
                }
            }
        }
    }
}

@Composable
internal fun SettingSwitch(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(UI.Surface3), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = UI.Text, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = UI.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = UI.Text2, fontSize = 13.sp)
        }
        Spacer(Modifier.width(10.dp))
        androidx.compose.material3.Switch(
            checked = checked, onCheckedChange = onChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedTrackColor = UI.Text.copy(alpha = 0.9f), checkedThumbColor = UI.OnText,
                uncheckedTrackColor = UI.Surface3, uncheckedThumbColor = UI.Text2, uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}


@Composable
private fun BirthdayCard(people: List<Contact>, onOpen: (Long) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(horizontal = 14.dp).padding(bottom = 6.dp).clip(CardShape).background(UI.Surface)) {
        people.forEachIndexed { i, c ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(c.id) }.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Avatar(c.name, c.photoUri ?: c.thumbUri, 50.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp).size(22.dp).clip(CircleShape)
                            .background(UI.Surface).padding(2.dp).clip(CircleShape).background(UI.Surface3),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Cake, null, tint = UI.Text, modifier = Modifier.size(12.dp)) }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.name, color = UI.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Hat heute Geburtstag", color = UI.Text2, fontSize = 14.sp)
                }
                RoundIconButton(Icons.Filled.Call, "Gratulieren", size = 40.dp, bg = UI.Surface3) {
                    scope.launch {
                        val n = withContext(Dispatchers.IO) { ContactRepo.numbers(ctx, c.id) }.firstOrNull()
                        if (n != null) Dialer.call(ctx, n.number) else onOpen(c.id)
                    }
                }
            }
            if (i < people.lastIndex) Divider(78.dp)
        }
    }
}

@Composable
private fun NoteDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UI.Surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Notiz zum Anruf", color = UI.Text) },
        text = {
            Box(
                Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(18.dp)).background(UI.Surface2).padding(14.dp)
            ) {
                if (text.isEmpty()) Text("Was wurde besprochen?", color = UI.Text3, fontSize = 16.sp)
                BasicTextField(
                    text, { text = it }, textStyle = TextStyle(color = UI.Text, fontSize = 16.sp),
                    cursorBrush = SolidColor(UI.Text), modifier = Modifier.fillMaxSize(),
                )
            }
        },
        confirmButton = {
            Text(
                "Speichern", color = UI.OnText, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(UI.Text.copy(0.92f))
                    .clickable { onSave(text) }.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        },
        dismissButton = {
            Text(
                "Abbrechen", color = UI.Text2,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onDismiss).padding(horizontal = 16.dp, vertical = 10.dp),
            )
        },
    )
}


