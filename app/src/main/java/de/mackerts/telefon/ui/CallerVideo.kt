package de.mackerts.telefon.ui

import android.view.LayoutInflater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import de.mackerts.telefon.R
import java.io.File

/** Silent, looping, screen-filling video (the ringtone keeps playing). */
@Composable
fun LoopingVideo(file: File, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val player = remember(file) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(file)))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    AndroidView(
        factory = { c ->
            (LayoutInflater.from(c).inflate(R.layout.caller_video, null) as PlayerView).also { it.player = player }
        },
        update = { it.player = player },
        // "zoom" makes the video view larger than its box – clip it, or it spills over other content
        modifier = modifier.clipToBounds(),
    )
}
