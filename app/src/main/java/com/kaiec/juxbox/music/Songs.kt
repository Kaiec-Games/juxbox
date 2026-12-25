package com.kaiec.juxbox.music

/** How the band accompanies, see [Band]. */
enum class Style { CLUB, SUMMER, PIXEL, FUNK, TRAP, HERO, DISCO, ROCK, POLKA, JUNGLE }

/** One note of the tune: step (sixteenth) within its bar, length in steps, MIDI pitch. */
class Melody(val step: Int, val steps: Int, val pitch: Int)

/** Pitches of a chord, root first, in root position. */
class Chord(val name: String) {
    val root: Int
    val notes: List<Int>

    init {
        val m = Regex("([A-G][#b]?)(m7|maj7|7|m|)").matchEntire(name) ?: error("Akkord $name")
        root = pitchClass(m.groupValues[1])
        notes = when (m.groupValues[2]) {
            "m" -> listOf(0, 3, 7); "m7" -> listOf(0, 3, 7, 10)
            "7" -> listOf(0, 4, 7, 10); "maj7" -> listOf(0, 4, 7, 11)
            else -> listOf(0, 4, 7)
        }.map { root + it }
    }
}

private fun pitchClass(s: String) = "C-D-EF-G-A-B".indexOf(s[0]) + when (s.getOrNull(1)) { '#' -> 1; 'b' -> -1; else -> 0 }

/**
 * A few bars of tune with chords, in a small text notation; '|' separates bars.
 *  - chords: one per bar, or two or four that share it equally: "Am | F G"
 *  - tune: "E5:3" is an E in octave 5 for three sixteenths, "r:4" a rest. Without a number: an eighth (2).
 * Every bar has 16 sixteenths.
 */
class Theme(val chords: List<List<Chord>>, val tune: List<List<Melody>>) {
    init { require(chords.size == tune.size) { "${chords.size} Takte Akkorde, ${tune.size} Takte Melodie" } }

    constructor(chords: String, tune: String) : this(
        chords.split('|').map { b -> words(b).map(::Chord) },
        tune.split('|').map { b ->
            var at = 0; val out = ArrayList<Melody>()
            for (w in words(b)) {
                val (n, len) = w.split(':').let { it[0] to (it.getOrNull(1)?.toInt() ?: 2) }
                if (n != "r") out += Melody(at, len, 12 * (n.last().digitToInt() + 1) + pitchClass(n.dropLast(1)))
                at += len
            }
            require(at == 16) { "Takt mit $at Sechzehnteln: $b" }
            out
        },
    )

    private companion object { fun words(s: String) = s.trim().split(Regex("\\s+")) }
}

/** [energy] 0..1 decides who of the band plays; [tempo] multiplies the song's bpm. */
class Section(val theme: Theme, val energy: Double, val lead: Lead, val tempo: Double = 1.0, val octave: Int = 0)

class Song(
    val id: String, val title: String, val by: String, val emoji: String,
    val style: Style, val bpm: Double, val sections: List<Section>,
    /** Last chord and the note the tune ends on. */
    val end: String, val endNote: Int, val sleigh: Boolean = false,
)

/** The song list. Classics are all in the public domain; the arrangements and the other songs are our own. */
val Songs: List<Song> = listOf(
    run {
        val a = Theme(
            "C | G | Am | F | C | G | Am | F G",
            "E5 G5 r E5 C5:4 D5 E5 | D5 G5 r D5 B4:4 C5 D5 | C5 E5 r C5 A4:4 B4 C5 | A4 C5 F5 E5 C5:8 |" +
                "E5 G5 r E5 C5:4 D5 E5 | D5 G5 r D5 B4:4 C5 D5 | C5 E5 r E5 A5:4 G5 E5 | F5 E5 D5 C5 D5:8",
        )
        val b = Theme(
            "C | G | Am | F | C | G | Am | F G",
            "G5:3 G5:3 E5:2 G5:4 A5:4 | G5:3 D5:3 B4:2 D5:8 | E5:3 E5:3 C5:2 E5:4 G5:4 | F5:3 E5:3 D5:2 C5:8 |" +
                "G5:3 G5:3 E5:2 G5:4 A5:4 | G5:3 D5:3 B4:2 D5:4 G5:4 | A5:3 G5:3 E5:2 C5:4 E5:4 | F5 A5 G5 F5 D5:8",
        )
        Song("insel", "Inselradio", "Juxbox", "🏝️", Style.SUMMER, 108.0, listOf(
            Section(a, 0.55, Lead.STEEL), Section(b, 0.85, Lead.STEEL), Section(a, 0.45, Lead.MARIMBA, 1.02),
            Section(b, 0.9, Lead.STEEL, 1.04), Section(b, 1.0, Lead.BRASS, 1.06),
        ), "C", 72)
    },
    run {
        val a = Theme(
            "C | C C C G | C | C C G C | C | C C C G | C | C C G C",
            "E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 E5:3 D5:1 D5:4 | E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 D5:3 C5:1 C5:4 |" +
                "E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 E5:3 D5:1 D5:4 | E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 D5:3 C5:1 C5:4",
        )
        val b = Theme(
            "G C G C | G C Am G | G C G C | G C Am G | C | C C C G | C | C C G C",
            "D5 D5 E5 C5 D5 E5:1 F5:1 E5 C5 | D5 E5:1 F5:1 E5 D5 C5 D5 G4:4 | D5 D5 E5 C5 D5 E5:1 F5:1 E5 C5 | D5 E5:1 F5:1 E5 D5 C5 D5 G4:4 |" +
                "E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 E5:3 D5:1 D5:4 | E5 E5 F5 G5 G5 F5 E5 D5 | C5 C5 D5 E5 D5:3 C5:1 C5:4",
        )
        Song("freude", "Ode an die Freude", "Beethoven", "🎉", Style.DISCO, 108.0, listOf(
            Section(a, 0.5, Lead.GRAND), Section(b, 0.8, Lead.GRAND), Section(a, 0.95, Lead.BRASS, 1.04),
            Section(b, 0.6, Lead.PLUCK, 1.06), Section(a, 1.0, Lead.SYNTH, 1.1),
        ), "C", 72)
    },
    run {
        val a = Theme(
            "Am | F | C | G | Am | F | C | G",
            "A4:3 C5:3 D5:2 E5:3 C5:3 A4:2 | C5:3 A4:3 F4:2 A4:8 | G4:3 C5:3 D5:2 E5:3 C5:3 G4:2 | D5:3 B4:3 G4:2 B4:8 |" +
                "A4:3 C5:3 D5:2 E5:3 C5:3 A4:2 | C5:3 A4:3 F4:2 A4:4 C5:4 | C5:3 D5:3 E5:2 G5:3 E5:3 C5:2 | D5:8 B4:4 D5:4",
        )
        val b = Theme(
            "Am | F | C | G | Am | F | C | G",
            "E5:3 E5:3 A5:2 G5:3 E5:3 D5:2 | C5:3 C5:3 F5:2 E5:3 C5:3 A4:2 | G5:3 G5:3 D5:2 E5:3 C5:3 D5:2 | B4:3 D5:3 G5:2 D5:8 |" +
                "E5:3 E5:3 A5:2 G5:3 E5:3 D5:2 | C5:3 C5:3 F5:2 A5:3 G5:3 F5:2 | E5:3 G5:3 B5:2 C6:3 G5:3 E5:2 | D5:4 E5:4 G5:8",
        )
        Song("neon", "Neonlicht", "Juxbox", "🌃", Style.CLUB, 122.0, listOf(
            Section(a, 0.5, Lead.GRAND), Section(b, 0.9, Lead.SYNTH), Section(a, 0.35, Lead.PLUCK),
            Section(a, 0.7, Lead.PLUCK, 1.03), Section(b, 1.0, Lead.SYNTH, 1.05),
        ), "Am", 81)
    },
    run {
        val a = Theme(
            "Am | Am | E | Am | Am | Am | E | Am",
            "E5 D#5 E5 D#5 E5 B4 D5 C5 | A4:10 C4 E4 A4 | B4:10 E4 G#4 B4 | C5:12 E4:4 |" +
                "E5 D#5 E5 D#5 E5 B4 D5 C5 | A4:10 C4 E4 A4 | B4:10 E4 C5 B4 | A4:16",
        )
        val b = Theme(
            "C | G | Am | E | C | G | Am | E",
            "E5:10 G4 F5 E5 | D5:10 F4 E5 D5 | C5:10 E4 D5 C5 | B4:4 E4 E5 E5:4 D#5:4 |" +
                "E5:10 G4 F5 E5 | D5:10 F4 E5 D5 | C5:10 E4 D5 C5 | B4:8 E5 D#5 E5 D#5",
        )
        Song("elise", "Für Elise", "Beethoven", "🎹", Style.TRAP, 126.0, listOf(
            Section(a, 0.4, Lead.GRAND), Section(b, 0.65, Lead.GRAND), Section(a, 0.85, Lead.BELL, 1.04),
            Section(b, 0.7, Lead.GRAND, 1.06), Section(a, 1.0, Lead.SYNTH, 1.1),
        ), "Am", 69)
    },
    run {
        val a = Theme(
            "Em | A7 | Em | A7 | Em | A7 | C | D B",
            "E5 r E5 G5:3 E5:3 D5 r | E5 r C#5 E5:3 A4:3 r:4 | E5 r E5 G5:3 A5:3 B5:4 | A5 G5 E5 D5 E5:8 |" +
                "E5 r E5 G5:3 E5:3 D5 r | E5 r C#5 E5:3 A4:3 r:4 | G5:3 E5:3 C5:2 E5:4 G5:4 | F#5:3 A5:3 F#5:2 D#5:8",
        )
        val b = Theme(
            "C | D | Em | Em | C | D | Em | A B",
            "G5:4 E5 G5:4 E5 G5:4 | A5:4 F#5 A5:4 F#5 D5:4 | B5:3 A5:3 G5:2 E5:8 | E5 G5 A5 G5 B5:8 |" +
                "G5:4 E5 G5:4 E5 G5:4 | A5:4 F#5 A5:4 F#5 D5:4 | B5:3 D6:3 B5:2 A5:3 G5:3 E5:2 | E5 r A5 G5 F#5:4 D#5:4",
        )
        Song("brause", "Konfettibrause", "Juxbox", "🎊", Style.FUNK, 106.0, listOf(
            Section(a, 0.6, Lead.ORGAN), Section(b, 0.85, Lead.BRASS), Section(a, 0.45, Lead.KEYS, 1.02),
            Section(b, 0.9, Lead.BRASS, 1.04), Section(b, 1.0, Lead.SYNTH, 1.07),
        ), "Em", 76)
    },
    run {
        val a = Theme(
            "E | Am | E | Am | Dm | C | E | Am",
            "E5:4 B4 C5 D5:4 C5 B4 | A4:4 A4 C5 E5:4 D5 C5 | B4:6 C5 D5:4 E5:4 | C5:4 A4:4 A4:8 |" +
                "D5:6 F5 A5:4 G5 F5 | E5:6 C5 E5:4 D5 C5 | B4:4 B4 C5 D5:4 E5:4 | C5:4 A4:4 A4:8",
        )
        val b = Theme(
            "Am | E | Am | E | Am | E | Am | E",
            "E5:8 C5:8 | D5:8 B4:8 | C5:8 A4:8 | G#4:8 B4:8 | E5:8 C5:8 | D5:8 B4:8 | C5:4 E5:4 A5:8 | G#5:16",
        )
        Song("koro", "Korobeiniki", "Volkslied aus Russland", "🪆", Style.PIXEL, 134.0, listOf(
            Section(a, 0.5, Lead.CHIP), Section(a, 0.85, Lead.CHIP), Section(b, 0.6, Lead.BELL),
            Section(a, 0.9, Lead.CHIP, 1.06), Section(b, 0.75, Lead.SYNTH, 1.09), Section(a, 1.0, Lead.CHIP, 1.13),
        ), "Am", 69)
    },
    run {
        val a = Theme(
            "Em | C | G | D | Em | C | G | D B",
            "E5 E5 G5:4 F#5 E5 D5:4 | E5 E5 G5:4 E5:8 | D5 D5 G5:4 A5 G5 D5:4 | F#5 E5 D5:4 A4:8 |" +
                "E5 E5 G5:4 F#5 E5 D5:4 | E5 G5 C6:4 B5 G5 E5:4 | D5 G5 B5:4 A5 G5 B5:4 | F#5:4 A5:4 B5:8",
        )
        val b = Theme(
            "G | D | Em | C | G | D | Em C | D",
            "B5:6 A5 G5:4 D5:4 | A5:6 G5 F#5:4 D5:4 | G5:6 F#5 E5:4 B4:4 | E5 G5 E5 G5 C6:8 |" +
                "B5:6 A5 G5:4 D5:4 | A5:6 B5 A5:4 F#5:4 | G5 F#5 E5 G5 E5:4 G5:4 | F#5 E5 D5 F#5 A5:8",
        )
        Song("gewitter", "Gitarrengewitter", "Juxbox", "⛈️", Style.ROCK, 132.0, listOf(
            Section(a, 0.6, Lead.ORGAN), Section(b, 0.9, Lead.SYNTH), Section(a, 0.45, Lead.GRAND),
            Section(a, 0.75, Lead.GUITAR, 1.03), Section(b, 1.0, Lead.SYNTH, 1.05), Section(b, 1.0, Lead.BRASS, 1.07),
        ), "G", 79)
    },
    run {
        val a = Theme(
            "C G | C | G | C G | C G | C | G | G C",
            "C5:8 D5 F5 E5 D5 | G5:4 G5:4 G5 A5 E5 F5 | D5:4 D5:4 D5 F5 E5 D5 | C5 C6 B5 A5 G5 F5 E5 D5 |" +
                "C5:8 D5 F5 E5 D5 | G5:4 G5:4 G5 A5 E5 F5 | D5:4 D5:4 D5 F5 E5 D5 | C5 G5 D5 E5 C5:8",
        )
        val b = Theme(
            "C | G | C | G | C | G | Am F | G C",
            "G5 E5 G5 E5 G5:4 C6:4 | F5 D5 F5 D5 F5:4 B5:4 | E5 G5 C6 G5 E5:4 C5:4 | D5:4 G5:4 B4:8 |" +
                "G5 E5 G5 E5 G5:4 C6:4 | F5 D5 F5 D5 F5:4 B5:4 | C6 B5 A5 G5 F5 E5 D5 C5 | D5:4 B4:4 C5:8",
        )
        Song("cancan", "Can-Can", "Offenbach", "💃", Style.POLKA, 126.0, listOf(
            Section(a, 0.55, Lead.GRAND), Section(b, 0.7, Lead.BRASS), Section(a, 0.85, Lead.BRASS, 1.06),
            Section(b, 0.6, Lead.GLOCK, 1.08), Section(a, 0.95, Lead.GRAND, 1.13), Section(a, 1.0, Lead.BRASS, 1.2),
        ), "C", 72)
    },
    run {
        val a = Theme(
            "C | C F | F G | G C | C | C F | F G | G C",
            "G4 E5 D5 C5 G4:6 G4:2 | G4 E5 D5 C5 A4:8 | A4 F5 E5 D5 B4:8 | G5 G5 F5 D5 E5:8 |" +
                "G4 E5 D5 C5 G4:8 | G4 E5 D5 C5 A4:8 | A4 F5 E5 D5 G5 G5 G5 G5 | A5 G5 F5 D5 C5:4 G5:4",
        )
        val b = Theme(
            "C | C | F C | D G | C | C | F C | G C",
            "E5 E5 E5:4 E5 E5 E5:4 | E5 G5 C5:3 D5:1 E5:8 | F5 F5 F5:3 F5:1 F5 E5 E5:3 E5:1 | E5 D5 D5 E5 D5:4 G5:4 |" +
                "E5 E5 E5:4 E5 E5 E5:4 | E5 G5 C5:3 D5:1 E5:8 | F5 F5 F5:3 F5:1 F5 E5 E5:3 E5:1 | G5 G5 F5 D5 C5:8",
        )
        Song("jingle", "Jingle Bells", "Pierpont", "🛷", Style.SUMMER, 104.0, listOf(
            Section(a, 0.45, Lead.GRAND), Section(b, 0.8, Lead.GLOCK), Section(a, 0.65, Lead.PLUCK, 1.04),
            Section(b, 0.9, Lead.GRAND, 1.07), Section(b, 1.0, Lead.BRASS, 1.12),
        ), "C", 72, sleigh = true)
    },
    run {
        val a = Theme(
            "Dm | Bb | F | C | Dm | Bb | F | A",
            "D5:4 F5:4 A5:4 F5:4 | D5:4 F5:4 Bb5:8 | C5:4 F5:4 A5:4 C6:4 | G5:8 E5:4 C5:4 |" +
                "D5:4 F5:4 A5:4 F5:4 | D5:4 F5:4 Bb5:4 A5:4 | A5:6 G5 F5:4 A5:4 | E5:8 A5:8",
        )
        val b = Theme(
            "Bb | C | Dm | Dm C | Bb | C | Dm | A",
            "Bb5:3 A5:3 F5:2 D5:4 F5:4 | G5:3 F5:3 E5:2 C5:4 E5:4 | F5:3 E5:3 D5:2 A5:8 | F5:4 D5:4 C5:8 |" +
                "Bb5:3 A5:3 F5:2 D5:4 F5:4 | G5:3 F5:3 E5:2 G5:4 C6:4 | D6:3 C6:3 A5:2 F5:4 A5:4 | G5:4 E5:4 C#5:8",
        )
        Song("rakete", "Sternenrakete", "Juxbox", "🚀", Style.JUNGLE, 160.0, listOf(
            Section(a, 0.4, Lead.BELL), Section(b, 0.8, Lead.SYNTH), Section(a, 0.7, Lead.GRAND),
            Section(b, 0.95, Lead.SYNTH, 1.03), Section(a, 0.5, Lead.KEYS, 1.03), Section(b, 1.0, Lead.SYNTH, 1.06),
        ), "Dm", 74)
    },
    run {
        val a = Theme(
            "Am | B Bb | Am | C | Am | B Bb | Am | Am",
            "A4 B4 C5 D5 E5 C5 E5:4 | D#5 B4 D#5:4 D5 Bb4 D5:4 | A4 B4 C5 D5 E5 C5 E5 A5 | G5 E5 C5 E5 G5:8 |" +
                "A4 B4 C5 D5 E5 C5 E5:4 | D#5 B4 D#5:4 D5 Bb4 D5:4 | A4 B4 C5 D5 E5 C5 E5 A5 | G5 E5 C5 E5 A4:8",
        )
        val b = Theme(
            "E | Am E | E | Am E | E | Am E | E | E",
            "E5 F#5 G#5 A5 B5 G#5 B5:4 | C6 A5 C6:4 B5 G#5 B5:4 | E5 F#5 G#5 A5 B5 G#5 B5:4 | C6 A5 C6:4 B5:8 |" +
                "E5 F#5 G#5 A5 B5 G#5 B5:4 | C6 A5 C6:4 B5 G#5 B5:4 | E5 F#5 G#5 A5 B5 G#5 B5 E6 | D6 B5 G#5 B5 E5:8",
        )
        Song("troll", "Halle des Bergkönigs", "Grieg", "🧌", Style.HERO, 118.0, listOf(
            Section(a, 0.35, Lead.PLUCK, 0.84), Section(b, 0.5, Lead.PLUCK, 0.92), Section(a, 0.65, Lead.STRINGS, 1.0),
            Section(b, 0.78, Lead.STRINGS, 1.08), Section(a, 0.9, Lead.BRASS, 1.18), Section(b, 0.95, Lead.BRASS, 1.24), Section(a, 1.0, Lead.BRASS, 1.31),
        ), "Am", 81)
    },
)
