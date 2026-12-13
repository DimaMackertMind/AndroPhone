package de.mackerts.telefon

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Snapshot of one call, safe to render in Compose. */
data class CallInfo(
    val call: Call,
    val state: Int,
    val number: String,
    val connectTimeMillis: Long,
    val canHold: Boolean,
    /** Part of a conference (shown via its parent, not on its own). */
    val isChild: Boolean = false,
    val isConference: Boolean = false,
    val childCount: Int = 0,
    val canMerge: Boolean = false,
    val canSwap: Boolean = false,
    /** Runs over WLAN (WiFi calling) right now. */
    val isWifi: Boolean = false,
)

/** Central place that holds all current calls coming from [CallService]. */
object CallManager {
    private val _calls = MutableStateFlow<List<CallInfo>>(emptyList())
    val calls: StateFlow<List<CallInfo>> = _calls

    private val _audio = MutableStateFlow<CallAudioState?>(null)
    val audio: StateFlow<CallAudioState?> = _audio

    private val raw = mutableListOf<Call>()
    var service: CallService? = null

    /** True while [CallActivity] is in the foreground. */
    var callUiVisible = false
        set(value) {
            if (field != value) { field = value; service?.onCallsChanged(force = true) }
        }

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish()
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
        override fun onParentChanged(call: Call, parent: Call?) = publish()
        override fun onChildrenChanged(call: Call, children: MutableList<Call>) = publish()
        override fun onConferenceableCallsChanged(call: Call, calls: MutableList<Call>) = publish()
    }

    fun add(call: Call) {
        raw += call
        call.registerCallback(callback)
        publish()
    }

    fun remove(call: Call) {
        call.unregisterCallback(callback)
        raw -= call
        publish()
    }

    fun setAudioState(state: CallAudioState?) {
        _audio.value = state
    }

    private fun publish() {
        _calls.value = raw.map { c ->
            val d = c.details
            CallInfo(
                call = c,
                state = d.state,
                number = d.handle?.schemeSpecificPart ?: "",
                connectTimeMillis = d.connectTimeMillis,
                canHold = d.can(Call.Details.CAPABILITY_HOLD),
                isChild = c.parent != null,
                isConference = d.hasProperty(Call.Details.PROPERTY_CONFERENCE),
                childCount = c.children.size,
                canMerge = d.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) || c.conferenceableCalls.isNotEmpty(),
                canSwap = d.can(Call.Details.CAPABILITY_SWAP_CONFERENCE),
                isWifi = d.hasProperty(Call.Details.PROPERTY_WIFI),
            )
        }
        service?.onCallsChanged()
    }

    /** The call the UI should focus on: ringing first, then live, then anything. */
    fun primary(all: List<CallInfo> = _calls.value): CallInfo? = all.filterNot { it.isChild }.let { list ->
        list.firstOrNull { it.state == Call.STATE_RINGING }
            ?: list.firstOrNull { it.state in LIVE_STATES }
            ?: list.firstOrNull { it.state == Call.STATE_HOLDING }
            ?: list.firstOrNull()
    }

    val LIVE_STATES = setOf(
        Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_CONNECTING,
        Call.STATE_PULLING_CALL, Call.STATE_NEW,
    )

    fun answer(call: Call? = primary()?.call) = call?.answer(VideoProfile.STATE_AUDIO_ONLY)
    fun decline(call: Call? = primary()?.call) = call?.reject(false, null)

    fun hangup(call: Call? = primary()?.call) {
        call ?: return
        if (call.details.state == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }

    fun toggleHold(info: CallInfo) {
        if (info.state == Call.STATE_HOLDING) info.call.unhold() else info.call.hold()
    }

    /** Joins the active call and the held one into a conference. */
    fun merge(active: CallInfo, held: CallInfo?) {
        val c = active.call
        when {
            c.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) -> c.mergeConference()
            c.conferenceableCalls.isNotEmpty() -> c.conference(c.conferenceableCalls.first())
            held != null -> c.conference(held.call)
        }
    }

    /** Switches between the active and the held call. */
    fun swap(active: CallInfo, held: CallInfo?) {
        if (active.call.details.can(Call.Details.CAPABILITY_SWAP_CONFERENCE)) active.call.swapConference()
        // Mobile network: resuming the held call puts the active one on hold automatically
        else held?.call?.unhold()
    }

    fun setMuted(muted: Boolean) = service?.setMuted(muted)
    fun setRoute(route: Int) = service?.setAudioRoute(route)
}
