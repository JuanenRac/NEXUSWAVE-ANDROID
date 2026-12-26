// NEXUSWAVE-ANDROID - plays on this phone the pieces of one point of the audio path, one after another. One point at a time,
// and nothing keeps sounding once the application leaves the screen.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import es.electrohobby3d.nexuswave.model.*
import es.electrohobby3d.nexuswave.network.*

/** Under full scale, so that a level put at the top does not clip. */
private const val LOUDEST = 0.8f
private const val SLICE = 4_096

object ListenPlayer {
    /** The point that sounds; null when nothing does. */
    var playing by mutableStateOf<ListenPoint?>(null)
        private set
    var failed by mutableStateOf(false)
        private set

    /** The readings on the screen are made up: the mark in the corner says it. */
    var simulated by mutableStateOf(false)

    @Volatile
    private var turn = 0

    @Synchronized
    fun stop() {
        turn++
        playing = null
    }

    @Synchronized
    fun start(session: Session, point: ListenPoint) {
        val mine = ++turn
        playing = point
        failed = false
        Thread({ run(session, point, mine) }, "listen").apply { isDaemon = true }.start()
    }

    @Synchronized
    private fun fail(mine: Int) {
        if (mine != turn) return
        playing = null
        failed = true
    }

    private fun run(session: Session, point: ListenPoint, mine: Int) {
        var track: AudioTrack? = null
        var from: Long? = null
        try {
            while (mine == turn) {
                val piece = http.download(session.target, listenRoute(point, from), session.token, PIECE_LIMIT)
                // The moment asked for was left behind, as after the phone slept: begin again from now.
                if (piece?.status == 400 && from != null) {
                    from = null
                    continue
                }
                val start = piece?.from
                val sound = piece?.takeIf { it.status == 200 }?.let { soundOf(it.bytes) }
                if (piece == null || sound == null || start == null) return fail(mine)
                val out = track ?: trackOf(sound).also {
                    track = it
                    it.play()
                }
                var at = sound.offset
                val end = sound.offset + sound.length
                while (at < end && mine == turn) {
                    val written = out.write(piece.bytes, at, minOf(SLICE, end - at))
                    if (written <= 0) return fail(mine)
                    at += written
                }
                from = start + PIECE_MS
            }
        } catch (_: RuntimeException) {
            fail(mine)
        } finally {
            track?.let {
                it.pause()
                it.flush()
                it.release()
            }
        }
    }

    /** About a second is queued: the next piece is asked for while it sounds. */
    private fun trackOf(sound: Sound): AudioTrack {
        val mask = if (sound.channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
        return AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sound.rate).setChannelMask(mask).build())
            .setBufferSizeInBytes(sound.rate * sound.channels * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
            .also { it.setVolume(LOUDEST) }
    }
}
