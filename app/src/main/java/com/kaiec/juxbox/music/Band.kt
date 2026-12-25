package com.kaiec.juxbox.music

import kotlin.math.max
import kotlin.math.min
import kotlin.math.tanh
import kotlin.random.Random

/** Finished sound of one bar. */
class Block(val bar: Bar, val l: FloatArray, val r: FloatArray)

/**
 * Plays the accompaniment, bar by bar: drums, bass and chords. The tune is not in it; its notes
 * get their sounds ([Note.sound]) and are played by the tiles.
 *
 * Patterns are one character per sixteenth: 'x' = hit, 'o' = soft hit, '-' = rest. Every layer has
 * an energy from which on it joins in, so a section only needs a number to be quiet or full.
 */
class Band(seed: Int = 1) {
    private val kit = Kit(seed)
    private val rnd = Random(seed)
    // no sound begins before its bar or rings longer than this
    private val window = 9 * RATE
    private val dry = Bus(window); private val wet = Bus(window); private val duck = Bus(window)
    private val hallL = Reverb(0.8, 0); private val hallR = Reverb(0.8, 23)
    private val kicks = ArrayList<Pair<Int, Double>>()

    private fun edge(e: Double, x: Double) = ((e - x + 0.06) / 0.12).coerceIn(0.0, 1.0)
    private fun sample(seconds: Double) = (seconds * RATE).toInt()

    fun play(b: Bar): Block {
        for (n in b.notes) n.sound = kit.tune(n.lead, n.pitch, min(n.len * 0.95, 2.5))
        for (n in b.notes) n.shine = kit.shine(n.pitch)
        if (b.last) finale(b) else Player(b).run()
        return mix(b)
    }

    private fun mix(b: Bar): Block {
        val from = dry.start; val n = sample(b.end) - from
        // sidechain: pads and bass breathe with the kick
        val rel = (b.step * 3 * RATE).toInt(); val g = FloatArray(n) { 1f }
        for ((k, v) in kicks) for (i in max(0, from - k) until min(rel, from + n - k)) g[k - from + i] = min(g[k - from + i], (1 - 0.72 * v * (1 - i.toDouble() / rel)).toFloat())
        kicks.removeAll { it.first + rel <= from + n }
        val hall = when (b.style) { Style.HERO -> 0.6f; Style.PIXEL, Style.FUNK, Style.ROCK, Style.POLKA -> 0.2f; else -> 0.35f }
        val level = (LEVEL.getValue(b.style) * (0.72 + 0.28 * b.energy)).toFloat()
        val l = FloatArray(n); val r = FloatArray(n)
        for (i in 0 until n) {
            val dl = duck.l[i] * g[i]; val dr = duck.r[i] * g[i]
            val hl = hallL.next(wet.l[i] + dl * 0.4f); val hr = hallR.next(wet.r[i] + dr * 0.4f)
            l[i] = tanh((dry.l[i] + dl + wet.l[i] * 0.9f + hl * hall) * level)
            r[i] = tanh((dry.r[i] + dr + wet.r[i] * 0.9f + hr * hall) * level)
        }
        for (x in listOf(dry, wet, duck)) x.advance(n)
        return Block(b, l, r)
    }

    /** Everybody together on the last chord. */
    private fun finale(b: Bar) {
        val t = sample(b.start); val c = voiced(b.chords[0], b.key, 57); val beat = b.step * 4; val low = bass(b.chords[0], b.key)
        kit.kick(dry, t, 0.8); kit.crash(wet, t, 0.16)
        kit.bass(dry, t, low, beat * 3, 0.27, 600.0)
        for (n in c + (c[0] + 12)) when (b.style) {
            Style.ROCK -> { kit.organ(wet, t, n, beat * 3, 0.05) }
            Style.HERO -> { kit.brass(wet, t, n, beat * 3, 0.1); kit.strings(wet, t, n + 12, beat * 3, 0.06) }
            Style.PIXEL -> kit.chip(wet, t, n, beat * 2, 0.06)
            Style.POLKA, Style.FUNK -> kit.brass(wet, t, n, beat * 1.5, 0.09)
            else -> { kit.stab(wet, t, n, beat * 2, 0.07, 3000.0); kit.pad(wet, t, n, beat * 3, 0.03) }
        }
        if (b.style == Style.ROCK) kit.power(wet, t, low + 12, beat * 3, 0.16, false)
        if (b.sleigh) kit.sleigh(wet, t, 0.4)
    }

    /** Moves chord tones into one octave window so changes are smooth (simple voice leading). */
    private fun voiced(c: Chord, key: Int, low: Int) = c.notes.map { n -> low + Math.floorMod(n + key - low, 12) }.sorted()
    /** Phone speakers can't do much below 80 Hz, so the bass doesn't go lower than E1 plus overtones. */
    private fun bass(c: Chord, key: Int) = 31 + Math.floorMod(c.root + key - 31, 12)

    private inner class Player(val b: Bar) {
        val e = b.energy; val step = b.step; val beat = step * 4
        val t0 = at(0)
        val odd = b.index % 2 == 1
        val closing = b.inSection == b.ofSection - 1
        val lift = closing && b.nextEnergy >= e - 0.1
        val bright = 0.8 + 0.5 * e

        fun at(s: Int) = sample(b.start + (s + (if (s % 2 == 1) b.swing else 0.0)) * step)
        fun human() = rnd.nextInt(0, RATE / 220)
        fun layer(from: Double, to: Double = 9.0) = edge(e, from) * (1 - edge(e, to))
        fun pat(p: String, from: Double, to: Double = 9.0, hit: (s: Int, t: Int, v: Double) -> Unit) {
            val g = layer(from, to); if (g < 0.02) return
            for (s in p.indices) if (p[s] != '-') hit(s, at(s), g * if (p[s] == 'x') 1.0 else 0.5)
        }
        fun tones(s: Int, low: Int = 57) = voiced(b.chord(s), b.key, low)
        fun low(s: Int) = bass(b.chord(s), b.key)
        /** Once per chord, with its start and length in seconds. */
        fun hold(from: Double, to: Double = 9.0, hit: (s: Int, t: Int, len: Double, v: Double) -> Unit) {
            val g = layer(from, to); if (g < 0.02) return
            var s = 0
            while (s < 16) {
                var until = s + 4; while (until < 16 && b.chord(until) === b.chord(s)) until += 4
                hit(s, at(s), step * (until - s), g); s = until
            }
        }
        fun kick(p: String, from: Double, gain: Double, pump: Boolean = false, soft: Boolean = false) =
            pat(p, from) { _, t, v -> kit.kick(dry, t, gain * v, soft); if (pump) kicks += t to v }
        /** [p] as written, but at the end of a section a fill that leads on. */
        fun fill(p: String, f: String) = if (lift) f else p

        fun run() {
            when (b.style) {
                Style.CLUB -> club(); Style.SUMMER -> summer(); Style.PIXEL -> pixel(); Style.FUNK -> funk(); Style.TRAP -> trap()
                Style.HERO -> hero(); Style.DISCO -> disco(); Style.ROCK -> rock(); Style.POLKA -> polka(); Style.JUNGLE -> jungle()
            }
            if (b.sleigh) pat("x-o-x-o-x-o-x-o-", 0.3) { _, t, v -> kit.sleigh(wet, t, 0.22 * v) }
            if (b.inSection == 0 && b.index > 0 && e > 0.55) kit.crash(wet, t0, 0.13 * e)
            if (closing && b.nextEnergy - e > 0.12) kit.riser(wet, t0, step * 16, 0.6 * (b.nextEnergy - e))
        }

        fun club() {
            val open = (900 + 4200 * e) * bright
            hold(0.2, 0.75) { s, t, len, v -> for (n in tones(s)) kit.pad(duck, t, n, len, 0.045 * v, open * 0.5) }
            pat(if (b.index % 4 == 3) "x--x--x--x--x-x-" else "x--x--x---x--x--", 0.36) { s, t, v -> for (n in tones(s)) kit.stab(duck, t, n, step * 1.5, 0.085 * v, open) }
            kick(fill("x---x---x---x---", "x---x---x-x-xxxx"), 0.45, 0.8, pump = true)
            pat("--xx--xx--xx--xx", 0.4) { s, t, v -> kit.bass(duck, t, low(s), step * 0.9, 0.3 * v, 420 + 800 * e) }
            pat("--x---x---x---x-", 0.5) { _, t, v -> kit.hat(dry, t, 0.1 * v, open = true) }
            pat(fill("----x-------x---", "----x---x-x-xxxx"), 0.6) { _, t, v -> kit.clap(wet, t, 0.34 * v) }
            pat("xoxoxoxoxoxoxoxo", 0.72) { _, t, v -> kit.shaker(dry, t, 0.18 * v) }
            // in the chorus an arpeggio glitters above it
            pat("x-xx-xx-x-xx-xx-", 0.86) { s, t, v -> kit.pluck(wet, t, tones(s)[s % 3] + 24, step, 0.055 * v, if (s % 4 < 2) -0.4 else 0.4, 0.3) }
        }

        fun summer() {
            hold(0.25) { s, t, len, v -> for (n in tones(s)) kit.pad(duck, t, n, len, 0.035 * v, (700 + 1500 * e) * bright) }
            // the off-beat chords that make you sway
            pat("--x--x----x--x--", 0.3) { s, t, v -> tones(s).forEachIndexed { i, n -> kit.pluck(wet, t, n + 12, step * 1.6, 0.11 * v, (i - 1) * 0.35) } }
            kick("x---x---x---x---", 0.5, 0.72, pump = true)
            pat(if (odd) "x--x--x---x-x---" else "x-----x-x--x--x-", 0.4) { s, t, v -> kit.bass(duck, t, low(s) + (if (s == 6 || s == 14) 7 else 0), step * 1.8, 0.29 * v, 600 * bright) }
            pat("--x---x---x---x-", 0.45) { _, t, v -> kit.hat(dry, t, 0.08 * v, open = e > 0.65) }
            pat("x-oxx-oxx-oxx-ox", 0.42) { _, t, v -> kit.shaker(dry, t + human(), 0.15 * v) }
            pat(fill("----x-------x---", "----x---x-x-xxxx"), 0.62) { _, t, v -> kit.clap(wet, t, 0.3 * v) }
            pat(if (odd) "--x--xo---x--x-o" else "--x---xo--x---ox", 0.55) { s, t, v -> kit.conga(wet, t, 0.17 * v, s % 3 != 0) }
            hold(0.86) { s, t, len, v -> for (n in tones(s)) kit.brass(wet, t, n, min(len, beat * 0.5), 0.06 * v) }
        }

        fun pixel() {
            pat("xxxxxxxxxxxxxxxx", 0.3) { s, t, v -> val c = tones(s, 60); kit.chip(dry, t, c[s % 3] + (if (s % 6 >= 3) 12 else 0), step * 0.8, 0.042 * v, 0.125, if (s % 2 == 0) -0.4 else 0.4) }
            pat("x-x-x-x-x-x-x-x-", 0.36) { s, t, v -> kit.chip(dry, t, low(s) + (if (s % 4 == 2) 24 else 12), step * 1.5, 0.15 * v, 0.5) }
            kick(fill("x-------x-x-----", "x---x---x-x-x-x-"), 0.45, 0.6)
            pat("--x---x---x---x-", 0.42) { _, t, v -> kit.hat(dry, t, 0.08 * v) }
            pat(fill("----x-------x---", "----x---x-x-xxxx"), 0.55) { _, t, v -> kit.snare(dry, t, 0.32 * v) }
            pat("x-ooxxoox-ooxxoo", 0.78) { _, t, v -> kit.hat(dry, t, 0.05 * v, pan = -0.25) }
            hold(0.88) { s, t, len, v -> tones(s, 64).forEach { kit.chip(wet, t, it, len * 0.9, 0.03 * v, 0.5) } }
        }

        fun funk() {
            // the scratching guitar
            pat(if (odd) "--x--xo--xx---oo" else "--x--xo---x--xo-", 0.3) { s, t, v -> tones(s, 58).takeLast(3).forEachIndexed { i, n -> kit.pluck(dry, t + i * 90, n + 12, step * 0.55, 0.12 * v, 0.3, 0.3) } }
            pat(if (odd) "x--x---ox-o-x-x-" else "x--x--o---x-o-xo", 0.34) { s, t, v ->
                kit.slap(dry, t, low(s) + (when (s) { 6, 12 -> 12; 14 -> 10; 10 -> 7; else -> 0 }), step * (if (v > 0.6) 1.5 else 0.7), 0.27 * v)
            }
            kick(if (odd) "x--x---o--x---o-" else "x--x------x-----", 0.42, 0.66)
            pat(fill("----x--o-o--x--o", "----x--o-x--xxxx"), 0.5) { _, t, v -> kit.snare(wet, t, 0.36 * v) }
            pat("xoxoxoxoxoxoxoxo", 0.4) { _, t, v -> kit.hat(dry, t + human() / 2, 0.08 * v) }
            hold(0.5) { s, t, len, v -> for (n in tones(s, 58)) kit.organ(wet, t, n, len, 0.022 * v) }
            pat(if (b.index % 4 == 3) "----------x--x--" else "------x---------", 0.7) { s, t, v -> for (n in tones(s, 60)) kit.brass(wet, t, n, step * 1.6, 0.08 * v) }
            pat("o-xoo-xoo-xoo-xo", 0.8) { s, t, v -> kit.conga(dry, t, 0.13 * v, s % 3 != 0) }
        }

        /** Half as fast as it counts, with rattling hats and a bass that sings. */
        fun trap() {
            hold(0.15) { s, t, len, v -> for (n in tones(s, 50)) kit.pad(wet, t, n, len, 0.04 * v, (420 + 900 * e) * bright) }
            // in the quiet part a slow broken chord carries it
            pat("x---x---x---x---", 0.2, 0.75) { s, t, v -> val c = tones(s, 52); kit.keys(wet, t, (c + (c[0] + 12))[s / 4], beat * 1.2, 0.09 * v, if (s % 8 == 0) -0.3 else 0.3) }
            val low = if (odd) "x--x------x-----" else "x-----x---x-----"
            val hits = low.indices.filter { low[it] == 'x' }; val g = layer(0.36)
            if (g > 0.02) hits.forEachIndexed { i, s -> kit.sub(dry, at(s), low(s), (hits.getOrElse(i + 1) { 16 } - s) * step * 0.95, 0.36 * g) }
            kick(low, 0.45, 0.5)
            pat(fill("--------x-------", "--------x---x-xx"), 0.42) { _, t, v -> kit.snare(wet, t, 0.28 * v); kit.clap(wet, t, 0.3 * v) }
            pat("x-x-x-x-x-x-x-x-", 0.36) { _, t, v -> kit.hat(dry, t, 0.1 * v) }
            // rolls: quick ones between the others
            if (odd) { val v = layer(0.55); if (v > 0.02) for (r in 0 until 6) kit.hat(dry, at(12) + (r * step * 0.667 * RATE).toInt(), (0.05 + 0.01 * r) * v, pan = -0.3 + 0.12 * r) }
            pat("-------x-----x--", 0.68) { _, t, v -> kit.hat(dry, t, 0.07 * v, open = true) }
            hold(0.8) { s, t, len, v -> for (n in tones(s, 62)) kit.choir(wet, t, n, len, 0.06 * v) }
        }

        fun hero() {
            hold(0.6) { s, t, len, v -> for (n in tones(s, 52)) kit.strings(wet, t, n, len, 0.05 * v, 0.2) }
            // the bows drive it forward
            pat(if (e < 0.6) "x---x---x---x---" else "x-oxx-oxx-oxx-ox", 0.25) { s, t, v -> kit.strings(wet, t, low(s) + 12 + (if (s % 8 == 3) 12 else if (s % 8 == 7) 7 else 0), step * 0.7, 0.2 * v, 0.012) }
            pat("----x-------x---", 0.25, 0.72) { s, t, v -> for (n in tones(s, 57)) kit.pluck(wet, t, n, step, 0.1 * v, 0.2, 0.6) }
            pat(if (e < 0.7) "x-------x-------" else if (lift) "x-x-x-x-xxxxxxxx" else "x-----x-x---x---", 0.4) { _, t, v -> kit.tom(wet, t, 0.5 * v) }
            pat(fill("----x--o----x-oo", "x-ox-ox-xxxxxxxx"), 0.62) { _, t, v -> kit.snare(wet, t, 0.24 * v, true) }
            kick("x---x---x---x---", 0.74, 0.6)
            pat("--x---x---x---x-", 0.74) { _, t, v -> kit.hat(dry, t, 0.08 * v, open = true) }
            hold(0.8) { s, t, len, v -> for (n in tones(s, 50)) kit.brass(wet, t, n, len * 0.7, 0.05 * v) }
            hold(0.9) { s, t, len, v -> for (n in tones(s, 62)) kit.choir(wet, t, n, len, 0.06 * v) }
        }

        fun disco() {
            hold(0.4) { s, t, len, v -> for (n in tones(s, 60)) kit.strings(wet, t, n, len, 0.035 * v, 0.12) }
            pat(if (odd) "--x--x--x-x--x--" else "x--x--x---x--x--", 0.3) { s, t, v -> tones(s).forEachIndexed { i, n -> kit.piano(duck, t, n, step * 1.8, 0.11 * v, (i - 1) * 0.3) } }
            kick("x---x---x---x---", 0.42, 0.76, pump = true)
            // octaves up and down, that's the whole secret
            pat("x-x-x-x-x-x-x-x-", 0.36) { s, t, v -> kit.slap(duck, t, low(s) + (if (s % 4 == 2) 12 else 0), step * 1.5, 0.27 * v) }
            pat("--x---x---x---x-", 0.45) { _, t, v -> kit.hat(dry, t, 0.11 * v, open = true) }
            pat("xo-oxo-oxo-oxo-o", 0.62) { _, t, v -> kit.hat(dry, t, 0.06 * v, pan = -0.2) }
            pat(fill("----x-------x---", "----x--xx-x-xxxx"), 0.55) { _, t, v -> kit.clap(wet, t, 0.3 * v); if (e > 0.75) kit.snare(wet, t, 0.16 * v) }
            // strings running up at the end of every fourth bar
            if (b.index % 4 == 3) pat("--------x-x-x-x-", 0.7) { s, t, v -> val c = tones(s, 67); kit.strings(wet, t, c[(s - 8) / 2 % 3] + (if (s == 14) 12 else 0), step * 1.8, 0.08 * v, 0.02) }
        }

        fun rock() {
            val riff = if (odd) "x-xxx-xxx-xxx-x-" else "x-xxx-xxx-xx--x-"
            if (e < 0.55) hold(0.2) { s, t, len, v -> tones(s, 52).forEachIndexed { i, n -> kit.pluck(wet, t + i * RATE / 90, n, len, 0.13 * v, (i - 1) * 0.3) } }
            pat("x-x-x-x-x-x-x-x-", 0.5, 0.82) { s, t, v -> kit.power(dry, t, low(s) + 12, step * 1.2, 0.13 * v, true) }
            hold(0.82) { s, t, len, v -> kit.power(dry, t, low(s) + 12, len * 0.97, 0.12 * v, false) }
            pat(riff, 0.9) { s, t, v -> kit.power(dry, t, low(s) + 12, step * 0.8, 0.07 * v, true) }
            pat("x-x-x-x-x-x-x-x-", 0.36) { s, t, v -> kit.bass(dry, t, low(s), step * 1.8, 0.24 * v, 800.0) }
            kick(fill(if (odd) "x-----x-x-x-----" else "x-----x-x-------", "x---x---x---x---"), 0.42, 0.72)
            pat(fill("----x-------x---", "----x-x-xxxxxxxx"), 0.42) { _, t, v -> kit.snare(wet, t, 0.42 * v) }
            pat("x-x-x-x-x-x-x-x-", 0.36, 0.84) { _, t, v -> kit.hat(dry, t, 0.09 * v) }
            pat("x---x---x---x---", 0.84) { _, t, v -> kit.crash(wet, t, 0.055 * v) }
            hold(0.7) { s, t, len, v -> for (n in tones(s, 60)) kit.organ(wet, t, n, len, 0.022 * v) }
        }

        /** Oom-pah with brass, and a galloping snare once it gets going. */
        fun polka() {
            pat("x---x---x---x---", 0.25) { s, t, v -> kit.slap(dry, t, low(s) + (if (s % 8 == 4) 7 else 0), step * 2.2, 0.27 * v) }
            pat("--x---x---x---x-", 0.25) { s, t, v -> tones(s, 58).forEachIndexed { i, n -> if (e < 0.6) kit.pluck(wet, t, n, step * 1.2, 0.14 * v, (i - 1) * 0.3) else kit.brass(wet, t, n, step * 0.9, 0.085 * v) } }
            kick("x---x---x---x---", 0.42, 0.66)
            pat(fill("--x---x---x---x-", "--x---x-x-x-xxxx"), 0.5) { _, t, v -> kit.snare(wet, t, 0.27 * v) }
            pat("x-ooxxoox-ooxxoo", 0.78) { _, t, v -> kit.snare(dry, t, 0.09 * v, true) }
            pat("x-x-x-x-x-x-x-x-", 0.6) { _, t, v -> kit.hat(dry, t, 0.08 * v) }
            hold(0.85) { s, t, len, v -> for (n in tones(s, 64)) kit.strings(wet, t, n, len, 0.04 * v, 0.06) }
            pat("x---x---x---x---", 0.92) { _, t, v -> kit.crash(wet, t, 0.035 * v) }
        }

        /** Fast broken drums under slow chords. */
        fun jungle() {
            hold(0.2) { s, t, len, v -> for (n in tones(s, 55)) kit.pad(duck, t, n, len, 0.05 * v, (700 + 1800 * e) * bright) }
            pat("x---x---x---x---", 0.25, 0.62) { s, t, v -> val c = tones(s, 60); kit.keys(wet, t, (c + (c[0] + 12))[s / 4], beat, 0.08 * v, 0.2) }
            kick(if (odd) "x-x-------x--x--" else "x---------x-----", 0.42, 0.78, pump = true)
            pat(fill(if (odd) "----x--o-o--x--o" else "----x--o----x---", "----x--ox-xxxxxx"), 0.46) { _, t, v -> kit.snare(wet, t, 0.42 * v) }
            pat("x-x-x-x-x-x-x-x-", 0.36) { _, t, v -> kit.hat(dry, t, 0.09 * v) }
            pat("-o-o-o-o-o-o-o-o", 0.66) { _, t, v -> kit.shaker(dry, t, 0.22 * v) }
            hold(0.38) { s, t, len, v -> kit.bass(duck, t, low(s), len * 0.95, 0.26 * v, 340 + 500 * e); if (e > 0.75) kit.stab(duck, t, low(s) + 12, len * 0.9, 0.06, 1200.0) }
            pat("x--x--x-----x---", 0.78) { s, t, v -> for (n in tones(s, 60)) kit.stab(wet, t, n, step * 1.4, 0.06 * v, 3800.0) }
        }
    }

    private companion object {
        /** Makes the styles about equally loud. */
        val LEVEL = Style.entries.associateWith {
            when (it) { Style.HERO -> 0.95; Style.TRAP -> 1.0; Style.PIXEL, Style.FUNK -> 1.4; Style.SUMMER, Style.POLKA -> 1.25; else -> 1.12 }
        }
    }
}
