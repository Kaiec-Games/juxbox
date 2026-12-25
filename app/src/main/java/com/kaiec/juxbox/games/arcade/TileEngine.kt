package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.music.Bar
import com.kaiec.juxbox.music.Note
import com.kaiec.juxbox.music.Piece
import kotlin.math.abs

// Rules of the rhythm game, without any UI or Android: which tiles a tune turns into, and what a tap is worth.

const val LANES = 4
const val MAX_HEARTS = 3

enum class Level(
    val emoji: String,
    /** Speed of the music, and seconds a tile is visible before it is due. */
    val tempo: Double, val ahead: Double,
    /** Notes closer together than this share a tile. */
    val minGap: Double,
    /** Width of the "perfect" window to either side; "good" is twice as wide. */
    val perfect: Double,
) {
    EASY("🐢", 0.9, 1.9, 0.36, 0.085),
    NORMAL("🐇", 1.0, 1.5, 0.185, 0.065),
    HARD("🐆", 1.15, 1.15, 0.12, 0.05),
}

enum class Grade(val points: Int) { PERFECT(3), GOOD(2), OK(1) }

enum class TileState { OPEN, HELD, HIT, MISSED, SKIPPED }

/** [hold] > 0: keep the finger down for that many seconds. [player] -1 = for everybody. */
class Tile(val at: Double, val lane: Int, val hold: Double, val player: Int, val notes: List<Note>) {
    val end get() = at + hold
    /** With two players only the first tap makes the sound. */
    var sounded = false
}

/**
 * Turns bars into tiles. Close notes are gathered on one tile, which then plays them all. Lanes
 * follow the tune (up = right), so the hand feels the melody, and a repeated phrase looks the same.
 */
class TileChart(private val piece: Piece, private val level: Level, private val duet: Boolean) {
    val tiles = ArrayList<Tile>()
    private var next = 0
    private var lane = 1
    private var pitch = 0
    private var section = -1

    /** Everything up to [time] seconds is laid out after this call. False once the piece is over and complete. */
    fun layUntil(time: Double): Boolean {
        while (true) {
            val b = piece.bar(next) ?: return false
            if (b.start > time) return true
            add(b); next++
        }
    }

    private fun add(b: Bar) {
        if (b.section != section) { section = b.section; lane = 1; pitch = 0 }
        // question and answer: two bars each, and the end of a section together
        val player = if (!duet || b.last || b.inSection >= b.ofSection - 1) -1 else (b.inSection / 2) % 2
        val groups = ArrayList<MutableList<Note>>()
        for (n in b.notes) {
            val g = groups.lastOrNull()
            // too close to the tile before, or to the next bar, which nearly always begins with a note
            if (g != null && minOf(n.start - g[0].start, b.end - n.start) < level.minGap - 0.002) g += n else groups += mutableListOf(n)
        }
        groups.forEachIndexed { i, g ->
            val n = g[0]; val until = groups.getOrNull(i + 1)?.get(0)?.start ?: b.end
            val move = n.pitch - pitch
            val from = lane
            val jump = if (abs(move) >= 5) 2 else 1
            lane = when {
                pitch == 0 -> 1
                move == 0 -> if (n.start - (tiles.lastOrNull()?.at ?: 0.0) > 0.3) lane else if (lane < LANES - 1) lane + 1 else lane - 1
                move > 0 -> lane + jump
                else -> lane - jump
            }
            if (lane >= LANES) lane = if (from == LANES - 1) LANES - 2 else LANES - 1
            if (lane < 0) lane = if (from == 0) 1 else 0
            pitch = n.pitch
            val room = until - n.start
            val hold = if (g.size == 1 && n.len >= 0.62) minOf(n.len, room) - 0.16 else 0.0
            tiles += Tile(n.start, lane, hold, player, g)
            // in a chorus the strong beats take two fingers
            val dense = if (level == Level.HARD) 0.6 else 0.84
            if (level != Level.EASY && b.energy >= dense && hold == 0.0 && n.step == 0 && room > 0.3 && !b.last)
                tiles += Tile(n.start, (lane + 2) % LANES, 0.0, player, emptyList())
        }
    }
}

/** Hearts, for one player or shared by two. */
class Life {
    var hearts = MAX_HEARTS
    private var charge = 0
    private var safeUntil = -1.0

    /** Good hits bring a heart back, perfect ones twice as fast, sloppy ones not at all. */
    fun hit(g: Grade) {
        charge += when (g) { Grade.PERFECT -> 2; Grade.GOOD -> 1; Grade.OK -> 0 }
        if (charge >= 40) { charge = 0; if (hearts in 1 until MAX_HEARTS) hearts++ }
    }

    /** True if it cost a heart; right after a mistake the next one is free. */
    fun miss(time: Double): Boolean {
        charge = 0
        if (time < safeUntil || hearts == 0) return false
        safeUntil = time + 0.8; hearts--
        return true
    }

    fun refill(time: Double) { hearts = MAX_HEARTS; safeUntil = time + 0.8 }
}

/** What just happened, for sound and effects. */
sealed interface TileEvent {
    val lane: Int
    class Hit(val tile: Tile, val grade: Grade, val late: Boolean) : TileEvent { override val lane get() = tile.lane }
    class Miss(override val lane: Int, val cost: Boolean) : TileEvent
    class HoldDone(val tile: Tile) : TileEvent { override val lane get() = tile.lane }
    class LetGo(val tile: Tile) : TileEvent { override val lane get() = tile.lane }
}

/** One player at the tiles. All times are seconds of music as heard. */
class TilePlayer(private val chart: TileChart, private val level: Level, val index: Int, val life: Life) {
    private val states = ArrayList<TileState>()
    /** First tile that may still need attention. */
    var first = 0; private set
    private val held = arrayOfNulls<Tile>(LANES)
    private val heldIndex = IntArray(LANES)
    private val lastHit = DoubleArray(LANES) { -9.0 }

    var score = 0; private set
    var streak = 0; private set
    var bestStreak = 0; private set
    val grades = IntArray(Grade.entries.size)
    var missed = 0; private set
    /** Knocked out in the duel until this time. */
    var outUntil = -1.0

    /** Grows with perfect hits only; good ones keep it, sloppy ones cost a step, a mistake all of it. */
    private var heat = 0
    val multiplier get() = 1 + heat / HEAT
    /** How far it is to the next multiplier, 0..1; 1 = at the top. */
    val heatShare get() = if (heat == 3 * HEAT) 1f else heat % HEAT / HEAT.toFloat()
    /** Share of the possible points so far, 0..1. */
    val accuracy: Double get() {
        val n = grades.sum() + missed
        return if (n == 0) 0.0 else Grade.entries.sumOf { it.points * grades[it.ordinal] } / (3.0 * n)
    }

    fun state(i: Int) = states.getOrElse(i) { TileState.OPEN }
    fun mine(t: Tile) = t.player < 0 || t.player == index
    private fun set(i: Int, s: TileState) {
        while (states.size <= i) states += if (mine(chart.tiles[states.size])) TileState.OPEN else TileState.SKIPPED
        states[i] = s
    }

    fun press(lane: Int, time: Double): TileEvent? {
        if (time < outUntil) return null
        var near = -1
        for (i in first until chart.tiles.size) {
            val t = chart.tiles[i]; val d = t.at - time
            if (d > EARLY) break
            if (!mine(t) || state(i) != TileState.OPEN) continue
            if (t.lane == lane) return hit(i, t, d)
            if (d < 0.28 && (near < 0 || abs(d) < abs(chart.tiles[near].at - time))) near = i
        }
        // a bouncing finger, or tapping along while nothing is due, is no mistake
        if (near < 0 || time - lastHit[lane] < 0.16) return null
        set(near, TileState.MISSED)
        return miss(lane, time)
    }

    private fun hit(i: Int, t: Tile, early: Double): TileEvent {
        val off = abs(early)
        val g = when { off <= level.perfect -> Grade.PERFECT; off <= level.perfect * 2 -> Grade.GOOD; else -> Grade.OK }
        if (t.hold > 0) { set(i, TileState.HELD); held[t.lane] = t; heldIndex[t.lane] = i } else set(i, TileState.HIT)
        lastHit[t.lane] = t.at
        streak++; bestStreak = maxOf(bestStreak, streak)
        heat = when (g) { Grade.PERFECT -> minOf(3 * HEAT, heat + 1); Grade.GOOD -> heat; Grade.OK -> maxOf(0, heat - HEAT) }
        grades[g.ordinal]++; score += g.points * multiplier
        life.hit(g)
        return TileEvent.Hit(t, g, early < 0)
    }

    private fun miss(lane: Int, time: Double): TileEvent {
        streak = 0; heat = 0; missed++
        return TileEvent.Miss(lane, life.miss(time))
    }

    fun release(lane: Int, time: Double): TileEvent? {
        val t = held[lane] ?: return null
        held[lane] = null; set(heldIndex[lane], TileState.HIT); lastHit[lane] = time
        if (time >= t.end - 0.15) return done(t)
        return TileEvent.LetGo(t)
    }

    private fun done(t: Tile): TileEvent { score += 2 * multiplier; return TileEvent.HoldDone(t) }

    /** Call every frame: finds tiles that slipped through and holds that are complete. */
    fun tick(time: Double, sink: (TileEvent) -> Unit) {
        for (l in 0 until LANES) held[l]?.let { if (time >= it.end) { held[l] = null; set(heldIndex[l], TileState.HIT); lastHit[l] = time; sink(done(it)) } }
        for (i in first until chart.tiles.size) {
            val t = chart.tiles[i]
            if (t.at > time) break
            if (!mine(t) || state(i) != TileState.OPEN) continue
            if (t.at < outUntil) set(i, TileState.SKIPPED)
            else if (time - t.at > LATE) { set(i, TileState.MISSED); sink(miss(t.lane, time)) }
        }
        while (first < chart.tiles.size && chart.tiles[first].end < time - 1.5) first++
    }

    private companion object {
        /** How early and how late (seconds) a tile can still be hit. */
        const val EARLY = 0.34
        const val LATE = 0.2
        /** Perfect hits per step of the multiplier. */
        const val HEAT = 8
    }
}
