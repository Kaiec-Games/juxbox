package com.kaiec.juxbox.music

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Plays a [Piece] live: one thread lets the [Band] play a few bars ahead, another mixes them with
 * the notes the players trigger and feeds the speaker with as little delay as possible.
 *
 * [time] tells which moment of the music can be *heard* right now, so tiles and taps line up with
 * the ear, whatever the delay of the device is.
 */
class MusicPlayer(private val piece: Piece, private val audible: Boolean, echo: Double) {
    /** Asked to sound at [due]; [from] is where it really began, which may be later. */
    private class Voice(val note: Note, val sound: Bus, val due: Long, val dull: Boolean) {
        var from = -1L
        /** Sample at which the finger let go; -1 = rings to its end. */
        var cutAt = -1L
        var lowL = 0f; var lowR = 0f
    }

    private val blocks = LinkedBlockingQueue<Block>(3)
    @Volatile private var written = false       // the band has played its last bar
    @Volatile private var closed = false
    @Volatile private var paused = false
    @Volatile private var started = false
    @Volatile private var stopping = false
    @Volatile private var duck = 1f
    private val lock = Object()

    private val triggers = ConcurrentLinkedQueue<Voice>()
    private val cuts = ConcurrentLinkedQueue<Note>()

    /** Next sample of the music to be mixed. */
    @Volatile private var pos = 0L
    /** nanoTime at which sample 0 was (or would have been) heard; 0 = not known. */
    @Volatile private var zero = 0L
    private var shown = 0.0

    /** True once enough is prepared to start without a gap. */
    val ready get() = blocks.size >= 2 || written
    /** Everything has been heard. */
    @Volatile var ended = false; private set

    private val composer = thread(name = "band", isDaemon = true) {
        try {
            val band = Band(); var i = 0
            while (!closed) blocks.put(band.play(piece.bar(i++) ?: break))
        } catch (_: InterruptedException) { }
        written = true
    }
    private val mixer = thread(name = "mixer", isDaemon = true) { mix(echo) }

    fun start() { synchronized(lock) { started = true; lock.notifyAll() } }
    fun pause() { paused = true }
    fun resume() { synchronized(lock) { paused = false; lock.notifyAll() } }

    /** Runs down like a record player whose plug was pulled. */
    fun runDown() { stopping = true }

    /** The backing ducks for a moment: something went wrong. */
    fun stumble() { duck = 0.35f }

    fun release() {
        closed = true
        composer.interrupt()
        synchronized(lock) { lock.notifyAll() }
    }

    /** Seconds of music that are heard at [nanos] (System.nanoTime). Never runs backwards while drawing. */
    fun time(nanos: Long): Double {
        val z = zero; val mixed = pos / RATE.toDouble()
        return if (z == 0L || paused || stopping) min(shown.coerceAtLeast(if (stopping) mixed - 0.05 else 0.0), mixed)
        else ((nanos - z) / 1e9).coerceIn(0.0, mixed)
    }

    /** The same for the picture, once per frame. */
    fun frame(nanos: Long): Double { shown = max(shown, time(nanos)); return shown }

    /**
     * Sounds [notes] for a tap at [tap]. A decent tap that is a little early is put right on the
     * beat, a late one sounds at once. A [sloppy] one is heard as it was: off the beat, and muffled.
     * A [perfect] one gets a little bell on top.
     */
    fun play(notes: List<Note>, tap: Double, perfect: Boolean, sloppy: Boolean) {
        val first = notes.firstOrNull() ?: return
        val shift = if (sloppy) tap - first.start else min(tap + 0.12 - first.start, 0.0)
        for (n in notes) n.sound?.let { triggers += Voice(n, it, ((n.start + shift) * RATE).toLong(), sloppy) }
        if (perfect) first.shine?.let { triggers += Voice(first, it, ((first.start + shift) * RATE).toLong(), false) }
    }

    fun cut(note: Note) { cuts += note }

    // ---- the mixer thread ------------------------------------------------------------------

    private fun mix(echo: Double) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val smallest = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(CHUNK * 8) / 4
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setBufferSizeInBytes(max(smallest, RATE / 8) * 4)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        try {
            var room = track.setBufferSizeInFrames(max(RATE / 50, CHUNK * 3)).coerceAtLeast(CHUNK)
            var gaps = 0
            waitUntil { started && !paused }
            track.play()

            val delay = Delay(echo, 0.3f); val hallL = Reverb(0.78, 0); val hallR = Reverb(0.78, 23)
            val voices = ArrayList<Voice>(); val out = ShortArray(CHUNK * 2)
            val backL = FloatArray(CHUNK); val backR = FloatArray(CHUNK); val ml = FloatArray(CHUNK); val mr = FloatArray(CHUNK)
            val stamp = AudioTimestamp()
            var frames = 0L                       // everything given to the track, silence included
            var block: Block? = null; var at = 0.0; var speed = 1.0; var gain = 1f; var after = 0
            var fresh = 0L                        // timestamps from before this moment are worthless
            var rounds = 0

            while (!closed) {
                if (paused) {
                    track.pause()
                    waitUntil { !paused }
                    if (closed) break
                    zero = 0; fresh = System.nanoTime(); track.play()
                }
                // ---- backing
                backL.fill(0f); backR.fill(0f)
                var moved = 0
                for (i in 0 until CHUNK) {
                    if (block == null) { block = blocks.poll(); at = 0.0 }
                    val b = block
                    if (b == null) { if (written && blocks.isEmpty()) moved++ ; continue }   // over, or the band is late
                    if (stopping) speed = max(0.0, speed - 1.0 / (0.9 * RATE))
                    val k = at.toInt(); val x = (at - k).toFloat(); val k1 = min(k + 1, b.l.size - 1)
                    backL[i] = b.l[k] + (b.l[k1] - b.l[k]) * x; backR[i] = b.r[k] + (b.r[k1] - b.r[k]) * x
                    at += speed
                    if (at >= b.l.size) block = null
                    if (speed == 1.0) moved++
                }
                if (block == null && written && blocks.isEmpty()) { after += CHUNK; if (after > RATE) ended = true }

                // ---- tapped notes
                while (true) voices += (triggers.poll() ?: break).also { it.from = max(it.due, pos) }
                while (true) { val n = cuts.poll() ?: break; for (v in voices) if (v.note === n) v.cutAt = pos }
                ml.fill(0f); mr.fill(0f)
                val it = voices.iterator()
                while (it.hasNext()) {
                    val v = it.next(); val from = v.from; val s = v.sound
                    for (i in max(0, (from - pos).toInt()) until CHUNK) {
                        val k = (pos + i - from).toInt(); if (k >= s.size) break
                        val g = if (v.cutAt >= 0) 1f - (pos + i - v.cutAt) / 3000f else 1f
                        if (g <= 0f) break
                        if (v.dull) {
                            v.lowL += (s.l[k] - v.lowL) * DULL; v.lowR += (s.r[k] - v.lowR) * DULL
                            ml[i] += v.lowL * g * 0.8f; mr[i] += v.lowR * g * 0.8f
                        } else { ml[i] += s.l[k] * g; mr[i] += s.r[k] * g }
                    }
                    if (pos + CHUNK - from >= s.size || v.cutAt >= 0 && pos > v.cutAt + 3000) it.remove()
                }

                // ---- together
                duck += (1f - duck) * 0.02f
                for (i in 0 until CHUNK) {
                    gain += (duck - gain) * 0.003f
                    delay.run(ml[i], mr[i])
                    val l = ml[i] * TUNE + delay.l * 0.55f; val r = mr[i] * TUNE + delay.r * 0.55f
                    out[i * 2] = pcm(backL[i] * BACK * gain + l + hallL.next(ml[i]) * 0.4f)
                    out[i * 2 + 1] = pcm(backR[i] * BACK * gain + r + hallR.next(mr[i]) * 0.4f)
                }
                if (!audible) out.fill(0)
                pos += if (stopping) (CHUNK * speed).toLong() else moved.toLong()
                if (track.write(out, 0, out.size) < 0) break
                frames += CHUNK

                // ---- where is the ear?
                val shift = frames - pos
                if (rounds++ % 16 == 0 || zero == 0L) {
                    val now = System.nanoTime()
                    var heard = frames - room                                  // a full buffer is waiting
                    if (track.getTimestamp(stamp) && stamp.nanoTime > fresh) {
                        val h = stamp.framePosition + (now - stamp.nanoTime) * RATE / 1_000_000_000L
                        if (h in frames - RATE..frames) heard = h
                    }
                    val z = now - (heard - shift) * 1_000_000_000L / RATE
                    val old = zero
                    zero = if (old == 0L || abs(z - old) > 60_000_000L) z else old + (z - old) / 8
                }
                // stutter: allow a little more buffer
                val u = track.underrunCount
                if (u > gaps) { gaps = u; room = track.setBufferSizeInFrames(room + CHUNK * 2).coerceAtLeast(room) }
            }
        } finally { runCatching { track.pause(); track.flush() }; track.release() }
    }

    private fun waitUntil(ok: () -> Boolean) = synchronized(lock) { while (!closed && !ok()) lock.wait(500) }

    private companion object {
        const val CHUNK = 240
        const val BACK = 0.68f
        const val TUNE = 1.25f
        /** Low-pass at about 500 Hz. */
        const val DULL = 0.065f

        /** Soft clipping instead of crackling when it gets loud. */
        fun pcm(x: Float): Short { val v = x.coerceIn(-1.5f, 1.5f); return ((v - v * v * v * (4f / 27f)) * 32000).toInt().toShort() }
    }
}
