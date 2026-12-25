package com.kaiec.juxbox.music

import kotlin.math.abs
import kotlin.random.Random

/** One note of the tune at its place in the piece. [start] and [len] in seconds. */
class Note(val start: Double, val len: Double, val pitch: Int, val step: Int, val lead: Lead) {
    /** Its sound; the band puts it here when it plays the bar, long before the note is due. */
    @Volatile var sound: Bus? = null
    /** A small bell on top, the reward for a perfect hit. */
    @Volatile var shine: Bus? = null
}

/** One bar with everything the band and the tiles need to know about it. */
class Bar(
    val index: Int, val start: Double, val step: Double, val style: Style,
    val chords: List<Chord>, val energy: Double, val nextEnergy: Double,
    /** Position within its section and the section's length, in bars. */
    val inSection: Int, val ofSection: Int,
    val section: Int, val lead: Lead, val swing: Double, val sleigh: Boolean, val key: Int,
    melody: List<Melody>, octave: Int, val last: Boolean = false,
) {
    val seconds get() = step * 16
    val end get() = start + seconds
    val notes = melody.map {
        val late = if (it.step % 2 == 1) swing else 0.0
        Note(start + (it.step + late) * step, it.steps * step, it.pitch + 12 * octave + key, it.step, lead)
    }
    fun chord(step: Int) = chords[step * chords.size / 16]
}

/** The bars of a piece, one after the other. Safe to use from several threads. */
abstract class Piece {
    private val bars = ArrayList<Bar>()
    private var complete = false
    protected var time = 0.0

    /** The next few bars, or null after the end. */
    protected abstract fun more(): List<Bar>?

    @Synchronized fun bar(i: Int): Bar? {
        while (i >= bars.size && !complete) more()?.let { bars += it } ?: run { complete = true }
        return bars.getOrNull(i)
    }

    /** Number of bars so far; everything of a [SongPiece]. */
    @get:Synchronized val known get() = bars.size

    protected fun lay(
        s: Section, style: Style, bpm: Double, number: Int, nextEnergy: Double,
        key: Int = 0, sleigh: Boolean = false, tune: Boolean = true, bars: IntRange = s.theme.chords.indices,
    ): List<Bar> {
        val step = 15 / (bpm * s.tempo)
        val swing = when (style) { Style.FUNK -> 0.14; else -> 0.0 }
        return bars.mapIndexed { n, i ->
            Bar(
                count++, time, step, style, s.theme.chords[i], s.energy, if (n == bars.count() - 1) nextEnergy else s.energy,
                n, bars.count(), number, s.lead, swing, sleigh, key, if (tune) s.theme.tune[i] else emptyList(), s.octave,
            ).also { time = it.end }
        }
    }
    protected var count = 0
}

/** A song from the list: two bars of band alone, all sections, final chord. */
class SongPiece(private val song: Song, private val tempo: Double) : Piece() {
    private var done = false

    override fun more(): List<Bar>? {
        if (done) return null
        done = true
        val bpm = song.bpm * tempo; val out = ArrayList<Bar>()
        val first = song.sections.first()
        out += lay(Section(first.theme, maxOf(0.5, first.energy), first.lead, first.tempo), song.style, bpm, 0, first.energy, 0, song.sleigh, false, 0..1)
        song.sections.forEachIndexed { i, s ->
            out += lay(s, song.style, bpm, i, song.sections.getOrNull(i + 1)?.energy ?: 1.0, 0, song.sleigh)
        }
        val step = 15 / (bpm * song.sections.last().tempo)
        out += Bar(
            count++, time, step, song.style, listOf(Chord(song.end)), 1.0, 1.0, 0, 1, song.sections.size - 1, song.sections.last().lead, 0.0, song.sleigh, 0,
            listOf(Melody(0, 12, song.endNote)), 0, last = true,
        ).also { time = it.end }
        return out
    }
}

/**
 * Music without an end, new every time: a verse and a chorus in one style, then the next style in
 * another key and a little faster.
 */
class EndlessPiece(seed: Int, private val tempo: Double) : Piece() {
    private val rnd = Random(seed)
    private var block = 0
    private var styles = emptyList<Style>()

    override fun more(): List<Bar> {
        if (styles.isEmpty()) styles = Style.entries.shuffled(rnd)
        val style = styles.first(); styles = styles.drop(1)
        val bpm = (when (style) {
            Style.CLUB -> 118.0; Style.SUMMER -> 104.0; Style.PIXEL -> 122.0; Style.FUNK -> 102.0; Style.TRAP -> 124.0
            Style.HERO -> 108.0; Style.DISCO -> 112.0; Style.ROCK -> 122.0; Style.POLKA -> 116.0; Style.JUNGLE -> 152.0
        }) * tempo * minOf(1.5, 1 + 0.035 * block)
        val leads = when (style) {
            Style.CLUB -> listOf(Lead.PLUCK, Lead.SYNTH, Lead.GRAND); Style.SUMMER -> listOf(Lead.STEEL, Lead.MARIMBA, Lead.FLUTE)
            Style.PIXEL -> listOf(Lead.CHIP, Lead.BELL); Style.FUNK -> listOf(Lead.ORGAN, Lead.BRASS, Lead.KEYS)
            Style.TRAP -> listOf(Lead.BELL, Lead.GRAND, Lead.FLUTE); Style.HERO -> listOf(Lead.STRINGS, Lead.BRASS)
            Style.DISCO -> listOf(Lead.GRAND, Lead.STRINGS, Lead.SYNTH); Style.ROCK -> listOf(Lead.ORGAN, Lead.SYNTH, Lead.GUITAR)
            Style.POLKA -> listOf(Lead.GRAND, Lead.BRASS, Lead.GLOCK); Style.JUNGLE -> listOf(Lead.SYNTH, Lead.BELL, Lead.GRAND)
        }.shuffled(rnd)
        val key = rnd.nextInt(-3, 4)
        val writer = HookWriter(rnd, minor = when (style) { Style.SUMMER, Style.POLKA -> false; Style.TRAP, Style.HERO, Style.JUNGLE -> true; else -> rnd.nextBoolean() })
        val verse = Section(writer.theme(chorus = false), if (block == 0) 0.55 else 0.62, leads[0])
        val chorus = Section(writer.theme(chorus = true), minOf(1.0, 0.88 + 0.03 * block), leads[1])
        val out = ArrayList<Bar>()
        if (block == 0) out += lay(verse, style, bpm, 0, verse.energy, key, tune = false, bars = 0..1)
        out += lay(verse, style, bpm, block * 2, chorus.energy, key)
        out += lay(chorus, style, bpm, block * 2 + 1, 0.62, key)
        block++
        return out
    }
}

/**
 * Invents tunes that stick: one short figure, moved along with the chords and repeated
 * (a a b c | a a b d), chord tones where the beat is strong, a long note to close each half.
 * Written in A minor or C major, the key is moved later.
 */
private class HookWriter(private val rnd: Random, private val minor: Boolean) {
    private val scale = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    private val roads = if (minor) listOf("Am F C G", "Am Dm F E", "Am G F G", "Am F Dm E", "Am C G Dm")
        else listOf("C G Am F", "C Am F G", "Am F C G", "C F Am G", "F G C Am")
    private var used = -1

    private fun pick(pool: List<String>) = pool[rnd.nextInt(pool.size)]
    private val figures = listOf("x--x--x-x--x--x-", "x-x-x---x-x-x---", "x---x-x-x---x-x-", "x--x--x-x---x---", "x-x-x-x-x---x---", "x---x---x-x-x-x-", "x--x--x---x-x---")
    private val closes = listOf("x---x---x-------", "x--x--x-x-------", "x-x-x-x-x-------")

    fun theme(chorus: Boolean): Theme {
        val road = (roads.indices - used).random(rnd); used = road
        val names = roads[road].split(' ')
        // the second half ends on the chord that pulls back to the beginning
        val chords = (names + names.take(3) + if (minor) "E" else "G").map(::Chord)
        val a = pick(figures); val b = pick(figures - a); val close = pick(closes)
        val steps = IntArray(12) { listOf(1, 1, -1, -1, 2, -2, 0, 1, -1)[rnd.nextInt(9)] }
        var home = if (chorus) 9 else 6            // in scale degrees above C4: 7 = C5
        val tune = chords.mapIndexed { i, c ->
            val rhythm = when (i % 4) { 0, 1 -> a; 2 -> b; else -> close }
            val hits = rhythm.indices.filter { rhythm[it] == 'x' }
            // the figure starts on the chord tone closest to where the last bar started
            home = tone(c, home.coerceIn(if (chorus) 8 else 5, if (chorus) 12 else 9))
            var pos = home
            hits.mapIndexed { n, s ->
                if (n > 0) pos += steps[(if (i % 4 == 2) 6 else 0) + (n - 1) % 6]
                pos = pos.coerceIn(4, 15)
                if (s % 8 == 0 || (i % 4 == 3 && n == hits.size - 1)) pos = tone(c, pos)
                Melody(s, (hits.getOrElse(n + 1) { 16 }) - s, pitch(pos, c))
            }
        }
        return Theme(chords.map { listOf(it) }, tune)
    }

    private fun pitch(degree: Int, c: Chord): Int {
        val p = 60 + 12 * Math.floorDiv(degree, 7) + scale[Math.floorMod(degree, 7)]
        // over E major the G becomes a G sharp, otherwise the two rub against each other
        return if (c.name == "E" && p % 12 == 7) p + 1 else p
    }

    /** The degree of the chord [c] nearest to [from]. */
    private fun tone(c: Chord, from: Int): Int {
        val tones = c.notes.take(3).map { Math.floorMod(it, 12) }
        return (0..14).filter { pitch(it, c) % 12 in tones }.minBy { abs(it - from) * 2 + if (it < from) 1 else 0 }
    }
}
