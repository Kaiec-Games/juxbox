package com.kaiec.juxbox.games.arcade

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Prefs
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.music.EndlessPiece
import com.kaiec.juxbox.music.MusicPlayer
import com.kaiec.juxbox.music.Song
import com.kaiec.juxbox.music.SongPiece
import com.kaiec.juxbox.music.Songs
import com.kaiec.juxbox.music.Style
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.FloatingExit
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerZones
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.RoundButton
import com.kaiec.juxbox.ui.barsPadding
import com.kaiec.juxbox.ui.bottomBarPadding
import com.kaiec.juxbox.ui.bouncyClick
import com.kaiec.juxbox.ui.topBarPadding
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class TileMode(@StringRes private val labelId: Int, val emoji: String, @StringRes private val textId: Int) {
    TURNS(R.string.tiles_turns, "🔄", R.string.tiles_turns_text),
    DUEL(R.string.tiles_duel, "⚔️", R.string.tiles_duel_text),
    DUET(R.string.tiles_duet, "🤝", R.string.tiles_duet_text);

    val label get() = tr(labelId)
    val text get() = tr(textId)
}

/** [song] null = endless. */
private class Pick(val song: Song?, val level: Level, val mode: TileMode?) {
    val seed = Random.nextInt()
    val facing get() = mode == TileMode.DUEL || mode == TileMode.DUET
    val key get() = "tiles_${song?.id ?: "endless"}_${level.name.lowercase()}"
}

/** Names of the levels and songs. They live here because [Level] and [Song] know nothing of Android. */
private val Level.label get() = when (this) { Level.EASY -> tr(R.string.easy); Level.NORMAL -> tr(R.string.normal); Level.HARD -> tr(R.string.fast) }
private val Song.label get() = when (id) {
    "insel" -> tr(R.string.song_insel)
    "freude" -> tr(R.string.song_freude)
    "neon" -> tr(R.string.song_neon)
    "elise" -> tr(R.string.song_elise)
    "brause" -> tr(R.string.song_brause)
    "gewitter" -> tr(R.string.song_gewitter)
    "rakete" -> tr(R.string.song_rakete)
    "troll" -> tr(R.string.song_troll)
    else -> title
}
private val Song.origin get() = if (id == "koro") tr(R.string.song_folk_russia) else by

private class Outcome(val score: Int, val stars: Int, val progress: Int, val survived: Boolean, val bestStreak: Int)

private val Song?.color get() = when (this?.style) {
    Style.SUMMER -> Jux.Sun; Style.DISCO -> Jux.Pink; Style.CLUB -> Jux.Sky; Style.TRAP -> Jux.Grape; Style.FUNK -> Jux.Orange
    Style.PIXEL -> Jux.Mint; Style.ROCK -> Jux.Coral; Style.POLKA -> Jux.Pink; Style.JUNGLE -> Jux.Sky; Style.HERO -> Jux.Coral
    null -> Jux.Mint
}

/** A second colour that mixes with [c] without turning grey. */
private fun neighbour(c: Color) = when (c) { Jux.Sky, Jux.Pink -> Jux.Grape; Jux.Mint -> Jux.Sky; Jux.Sun -> Jux.Coral; else -> Jux.Pink }

@Composable
fun TileGame(ctx: GameContext) {
    var level by remember { mutableStateOf(Level.entries.getOrElse(ctx.prefs.getInt("tiles_level", 0)) { Level.EASY }) }
    var mode by remember { mutableStateOf(TileMode.entries.getOrElse(ctx.prefs.getInt("tiles_mode", 0)) { TileMode.TURNS }) }
    var pick by remember { mutableStateOf<Pick?>(null) }
    val list = rememberLazyListState()

    val p = pick
    if (p == null) {
        SongMenu(ctx, level, mode, list,
            onLevel = { level = it; ctx.prefs.putInt("tiles_level", it.ordinal) },
            onMode = { mode = it; ctx.prefs.putInt("tiles_mode", it.ordinal) },
            onPick = { pick = Pick(it, level, if (ctx.players == 2) mode else null) })
    } else {
        BackHandler { pick = null }
        val menu = { pick = null }
        val again = { pick = Pick(p.song, p.level, p.mode) }
        key(p) { if (p.mode == TileMode.TURNS) Turns(ctx, p, again, menu) else SingleRun(ctx, p, again, menu) }
    }
}

// ---------------------------------------------------------------------------------------------
// Song list

@Composable
private fun SongMenu(
    ctx: GameContext, level: Level, mode: TileMode, list: LazyListState,
    onLevel: (Level) -> Unit, onMode: (TileMode) -> Unit, onPick: (Song?) -> Unit,
) {
    GameScreen(tr(R.string.g_tiles), ctx.onExit) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (l in Level.entries) Pill("${l.emoji} ${l.label}", l == level, { onLevel(l) }, color = Jux.Mint)
            }
            if (ctx.players == 2) {
                Gap(10.dp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (m in TileMode.entries) Pill(m.label, m == mode, { onMode(m) }, color = Jux.Sun)
                }
                Gap(6.dp)
                Text("${mode.emoji} ${mode.text}", color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            if (!ctx.prefs.sound) {
                Gap(10.dp)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Jux.Coral).bouncyClick { ctx.prefs.sound = true }.padding(14.dp, 10.dp),
                ) { Text(tr(R.string.sound_is_off), style = MaterialTheme.typography.titleSmall) }
            }
            Gap(12.dp)
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp), state = list,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SongRow(null, tr(R.string.endless), tr(R.string.endless_text), "♾️", level, ctx.prefs) { onPick(null) } }
            items(Songs, key = { it.id }) { s -> SongRow(s, s.label, s.origin, s.emoji, level, ctx.prefs) { onPick(s) } }
            item { Gap(12.dp) }
        }
    }
}

@Composable
private fun SongRow(song: Song?, title: String, by: String, emoji: String, level: Level, prefs: Prefs, onClick: () -> Unit) {
    val id = Pick(song, level, null).key
    val best = prefs.getInt("best_$id"); val stars = prefs.getInt("${id}_stars")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(lerp(Jux.Surface, song.color, 0.22f)).bouncyClick(onClick = onClick).padding(14.dp, 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 32.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (best > 0) by + " · " + tr(R.string.record_x, best) else by, color = Jux.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (song != null) Row {
            for (i in 1..3) Text("★", fontSize = 20.sp, color = if (i <= stars) Jux.Sun else Jux.Faint.copy(alpha = 0.5f))
        }
        Spacer(Modifier.width(10.dp))
        RoundButton(Icons.Rounded.PlayArrow, onClick, color = song.color, tint = Jux.Bg, size = 40.dp, contentDescription = tr(R.string.play_x, title))
    }
}

// ---------------------------------------------------------------------------------------------
// Rounds and results

private fun record(prefs: Prefs, pick: Pick, o: Outcome): Boolean {
    val best = prefs.getInt("best_${pick.key}")
    if (o.stars > prefs.getInt("${pick.key}_stars")) prefs.putInt("${pick.key}_stars", o.stars)
    if (o.score > best) prefs.putInt("best_${pick.key}", o.score)
    return o.score > best
}

private val TO_MENU get() = tr(R.string.other_music)

/** One player alone, or two facing each other. */
@Composable
private fun SingleRun(ctx: GameContext, pick: Pick, again: () -> Unit, menu: () -> Unit) {
    var result by remember { mutableStateOf<List<Outcome>?>(null) }
    var fresh by remember { mutableStateOf(false) }
    Stage(ctx, pick, 0, menu) { o -> if (pick.mode == null) fresh = record(ctx.prefs, pick, o[0]); result = o }
    val o = result ?: return
    when (pick.mode) {
        TileMode.DUEL -> {
            val w = when {
                pick.song == null && o[0].survived != o[1].survived -> if (o[0].survived) 0 else 1
                o[0].score == o[1].score -> -1
                else -> if (o[0].score > o[1].score) 0 else 1
            }
            ResultOverlay(
                if (w < 0) tr(R.string.tie) else tr(R.string.x_wins, PlayerColors.name(w)), if (w < 0) Jux.Sun else PlayerColors[w],
                again, menu, ctx.sfx, mirrored = true, subtitle = "${PlayerColors.name(0)} ${o[0].score} : ${o[1].score} ${PlayerColors.name(1)}", exitLabel = TO_MENU, exitEmoji = "🎵",
            )
        }
        else -> {
            val duet = pick.mode == TileMode.DUET
            val s = Outcome(o.sumOf { it.score }, o.minOf { it.stars }, o[0].progress, o[0].survived, o.maxOf { it.bestStreak })
            val title = when {
                pick.song == null -> tr(R.string.score_big, s.score)
                s.survived -> if (s.stars == 3) tr(R.string.great) else tr(R.string.done)
                else -> tr(R.string.too_bad)
            }
            val line = buildList {
                if (pick.song != null && s.survived) add("★".repeat(s.stars) + "☆".repeat(3 - s.stars))
                if (pick.song != null && !s.survived) add(tr(R.string.percent_of_song, s.progress))
                if (pick.song != null) add(tr(R.string.score_x, s.score))
                add(tr(R.string.best_streak, s.bestStreak))
            }.joinToString(" · ")
            ResultOverlay(
                title, if (s.survived || pick.song == null) Jux.Sun else Jux.Coral, again, menu, ctx.sfx, mirrored = duet,
                confetti = s.survived || pick.song == null, subtitle = if (fresh) tr(R.string.x_new_record, line) else line, exitLabel = TO_MENU, exitEmoji = "🎵",
            )
        }
    }
}

/** Two players one after the other with exactly the same music. */
@Composable
private fun Turns(ctx: GameContext, pick: Pick, again: () -> Unit, menu: () -> Unit) {
    var turn by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    val done = remember { ArrayList<Outcome>() }
    when {
        playing -> key(turn) { Stage(ctx, pick, turn, menu) { o -> record(ctx.prefs, pick, o[0]); done += o[0]; turn++; playing = false } }
        turn < 2 -> Column(
            Modifier.fillMaxSize().background(Jux.Bg).barsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (turn == 1) {
                Text(tr(R.string.x_has_score, PlayerColors.name(0), done[0].score), color = PlayerColors[0], style = MaterialTheme.typography.headlineSmall)
                Gap(24.dp)
            }
            BigLabel(tr(R.string.x_turn, PlayerColors.name(turn)), color = PlayerColors[turn], size = 46)
            Gap(8.dp)
            Text(pick.song?.let { "${it.emoji} ${it.label}" } ?: ("♾️ " + tr(R.string.endless)), color = Jux.Muted, style = MaterialTheme.typography.titleLarge)
            Gap(28.dp)
            ChunkyButton(tr(R.string.lets_go), { playing = true }, Modifier.widthIn(min = 220.dp), color = Jux.Mint)
            Gap(10.dp)
            ChunkyButton(TO_MENU, menu, Modifier.widthIn(min = 220.dp), color = Jux.Surface3)
        }
        else -> {
            val (a, b) = done
            val w = if (a.score == b.score) -1 else if (a.score > b.score) 0 else 1
            Box(Modifier.fillMaxSize().background(Jux.Bg)) {
                ResultOverlay(
                    if (w < 0) tr(R.string.tie) else tr(R.string.x_wins, PlayerColors.name(w)), if (w < 0) Jux.Sun else PlayerColors[w], again, menu, ctx.sfx,
                    scores = listOf(PlayerColors[0] to "${PlayerColors.name(0)} ${a.score}", PlayerColors[1] to "${PlayerColors.name(1)} ${b.score}"), exitLabel = TO_MENU, exitEmoji = "🎵",
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The game itself

/** A short-lived effect on one lane. [grade] null = mistake. */
private class Spark(val lane: Int, val born: Double, val color: Color, val grade: Grade?, val late: Boolean = false)

/** What one side of the screen shows besides the tiles. */
private class Side(val player: TilePlayer, val color: Color, val color2: Color) {
    val sparks = ArrayList<Spark>()
    val down = HashMap<PointerId, Int>()
    fun pressed(lane: Int) = down.containsValue(lane)
}

private class Session(val ctx: GameContext, val pick: Pick, turn: Int) {
    val level = pick.level
    val piece = pick.song?.let { SongPiece(it, level.tempo) } ?: EndlessPiece(pick.seed, level.tempo)
    val music = MusicPlayer(piece, ctx.prefs.sound, piece.bar(0)!!.step * 3)
    val chart = TileChart(piece, level, pick.mode == TileMode.DUET)
    val sides: List<Side>
    /** Length of the song; nothing in endless mode. */
    val length = if (pick.song != null) { piece.bar(9999); piece.bar(piece.known - 1)!!.end } else 0.0
    var time = 0.0
    var bar = 0
    /** Music time at which the run was lost. */
    var lostAt = -1.0
    var lostNanos = 0L

    init {
        val shared = Life()
        sides = List(if (pick.facing) 2 else 1) { i ->
            val p = TilePlayer(chart, level, if (pick.facing) i else 0, if (pick.mode == TileMode.DUET) shared else Life())
            if (pick.mode == null) pick.song.color.let { Side(p, it, neighbour(it)) }
            else PlayerColors[if (pick.facing) i else turn].let { Side(p, it, lerp(it, Color.White, 0.25f)) }
        }
    }

    fun press(s: Side, id: PointerId, lane: Int, millis: Long) {
        s.down[id] = lane
        if (lostAt >= 0) return
        val t = music.time(millis * 1_000_000)
        s.player.press(lane, t)?.let { react(s, it, t) }
    }

    fun release(s: Side, id: PointerId, millis: Long) {
        val lane = s.down.remove(id) ?: return
        val t = music.time(millis * 1_000_000)
        if (!s.pressed(lane)) s.player.release(lane, t)?.let { react(s, it, t) }
    }

    private fun react(s: Side, e: TileEvent, t: Double) {
        when (e) {
            is TileEvent.Hit -> {
                if (!e.tile.sounded) { e.tile.sounded = true; music.play(e.tile.notes, t, e.grade == Grade.PERFECT, e.grade == Grade.OK) }
                s.sparks += Spark(e.lane, time, s.color, e.grade, e.late)
                if (e.grade == Grade.PERFECT) ctx.sfx.buzz(8)
            }
            is TileEvent.HoldDone -> s.sparks += Spark(e.lane, time, s.color2, Grade.PERFECT)
            is TileEvent.LetGo -> if (sides.size == 1 || e.tile.player >= 0) e.tile.notes.forEach(music::cut)
            is TileEvent.Miss -> {
                s.sparks += Spark(e.lane, time, Jux.Coral, null)
                music.stumble()
                if (e.cost) { ctx.sfx.play(Sound.BAD, 0.35f); ctx.sfx.buzz(60) }
                if (s.player.life.hearts == 0) out(s)
            }
        }
        if (s.sparks.size > 24) s.sparks.removeAt(0)
    }

    private fun out(s: Side) {
        if (pick.mode == TileMode.DUEL && pick.song != null) {
            // in the duel you sit out two bars, then you are back
            s.player.outUntil = time + (piece.bar(bar)?.seconds ?: 2.0) * 2
        } else { lostAt = time; music.runDown() }
    }

    fun frame(nanos: Long) {
        time = music.frame(nanos)
        chart.layUntil(time + level.ahead + 1)
        while (true) { val b = piece.bar(bar) ?: break; if (b.end > time) break; bar++ }
        if (lostAt >= 0) { if (lostNanos == 0L) lostNanos = nanos; return }
        for (s in sides) {
            s.player.tick(time) { react(s, it, time) }
            if (s.player.outUntil in 0.0..time) { s.player.outUntil = -1.0; s.player.life.refill(time) }
        }
    }

    fun outcome() = sides.map { s ->
        val p = s.player
        // in a duel over a song nobody drops out for good
        val alive = lostAt < 0 || (pick.mode == TileMode.DUEL && p.life.hearts > 0)
        val stars = if (!alive || pick.song == null) 0 else if (p.accuracy >= 0.88) 3 else if (p.accuracy >= 0.7) 2 else 1
        Outcome(p.score, stars, if (length > 0) (time / length * 100).roundToInt().coerceAtMost(99) else 0, alive, p.bestStreak)
    }
}

@Composable
private fun Stage(ctx: GameContext, pick: Pick, turn: Int, onQuit: () -> Unit, onDone: (List<Outcome>) -> Unit) {
    val s = remember { Session(ctx, pick, turn) }
    var frame by remember { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }
    var resuming by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }
    val measurer = rememberTextMeasurer(cacheSize = 96)

    // leaving the app pauses; coming back waits for a tap
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE && !over) { paused = true; resuming = false; s.music.pause() } }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o); s.music.release() }
    }
    LaunchedEffect(Unit) {
        while (!s.music.ready) withFrameNanos { }
        s.music.start()
        while (true) {
            val nanos = withFrameNanos { it }
            if (!paused) s.frame(nanos)
            frame = nanos
            if (s.lostNanos != 0L && nanos - s.lostNanos > 1_500_000_000L || s.music.ended) break
        }
        over = true
        s.music.release()
        onDone(s.outcome())
    }

    Box(Modifier.fillMaxSize().background(Jux.Bg2)) {
        if (pick.facing) {
            PlayerZones(2, Modifier.topBarPadding().bottomBarPadding(), gap = 6.dp) { i -> Lanes(s, s.sides[i], measurer) { frame } }
            FloatingExit(onQuit)
        } else {
            Lanes(s, s.sides[0], measurer) { frame }
            RoundButton(
                Icons.AutoMirrored.Rounded.ArrowBack, onQuit, Modifier.topBarPadding().padding(10.dp),
                color = Color.Black.copy(alpha = 0.45f), size = 40.dp, contentDescription = tr(R.string.back),
            )
        }
        if (resuming) Countdown(ctx.sfx, onDone = { resuming = false; if (paused) { paused = false; s.music.resume() } }, mirrored = pick.facing)
        else if (paused && !over) Column(
            Modifier.fillMaxSize().background(Jux.Bg2.copy(alpha = 0.85f)).clickable(enabled = false) { }.padding(horizontal = 40.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigLabel(tr(R.string.pause), color = Jux.Sun, size = 52)
            Gap(20.dp)
            ChunkyButton(tr(R.string.resume), { resuming = true }, Modifier.widthIn(min = 220.dp), color = Jux.Mint, emoji = "▶️")
            Gap(10.dp)
            ChunkyButton(TO_MENU, onQuit, Modifier.widthIn(min = 220.dp), color = Jux.Surface3, emoji = "🎵")
        }
    }
}

/** The four lanes of one player: takes the touches and draws everything. */
@Composable
private fun Lanes(s: Session, side: Side, measurer: TextMeasurer, frame: () -> Long) {
    Canvas(
        Modifier.fillMaxSize().pointerInput(side) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    for (c in ev.changes) {
                        if (c.changedToDownIgnoreConsumed()) s.press(side, c.id, (c.position.x / size.width * LANES).toInt().coerceIn(0, LANES - 1), c.uptimeMillis)
                        else if (c.changedToUpIgnoreConsumed() || !c.pressed) s.release(side, c.id, c.uptimeMillis)
                        c.consume()
                    }
                }
            }
        },
    ) { if (frame() >= 0) drawLanes(s, side, measurer) }
}

private fun DrawScope.drawLanes(s: Session, side: Side, measurer: TextMeasurer) {
    val solo = !s.pick.facing
    val p = side.player; val now = s.time
    val w = size.width; val h = size.height; val lw = w / LANES
    val line = h * (if (solo) 0.8f else 0.78f)
    // half a screen is short: tiles come later there, but don't race
    val ahead = s.level.ahead * (if (solo) 1.0 else 0.8)
    fun y(at: Double) = (line * (1 - (at - now) / ahead)).toFloat()
    val th = min((line * s.level.minGap * 0.9 / ahead).toFloat(), lw * 1.3f).coerceAtLeast(34.dp.toPx())
    val out = p.outUntil > now
    val b = s.piece.bar(s.bar)
    val beat = if (b == null || now <= 0) 0f else exp(-4.0 * (((now - b.start) / (b.step * 4)) % 1.0)).toFloat() * b.energy.toFloat()

    fun text(t: String, size: Float, color: Color, cx: Float, cy: Float, sc: Float = 1f) {
        val m = measurer.measure(t, TextStyle(fontFamily = Display, fontSize = size.sp, color = color))
        val o = Offset(cx - m.size.width / 2f, cy - m.size.height / 2f)
        if (sc == 1f) drawText(m, topLeft = o) else scale(sc, Offset(cx, cy)) { drawText(m, topLeft = o) }
    }

    // ---- stage: glows with the beat
    drawRect(Brush.verticalGradient(listOf(Jux.Bg2, lerp(Jux.Bg2, side.color, 0.16f + 0.1f * beat), Jux.Bg2), 0f, h))
    for (l in 0 until LANES) if (side.pressed(l) && !out)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, side.color.copy(alpha = 0.4f)), h * 0.25f, line), Offset(l * lw, 0f), Size(lw, line))
    for (l in 1 until LANES) drawLine(Color.White.copy(alpha = 0.1f), Offset(l * lw, 0f), Offset(l * lw, h), 1.5.dp.toPx())

    // ---- streak, big and faint behind the tiles
    if (p.streak >= 5 && !out) text("${p.streak}", if (solo) 84f else 52f, Color.White.copy(alpha = 0.16f), w / 2, line * 0.42f, 1f + 0.08f * beat)
    if (p.multiplier > 1 && !out) text("×${p.multiplier}", if (solo) 44f else 28f, Jux.Sun.copy(alpha = 0.75f), w / 2, line * (if (solo) 0.53f else 0.62f), 1f + 0.12f * beat)

    // ---- the line
    drawRect(side.color.copy(alpha = 0.10f + 0.1f * beat), Offset(0f, line - th / 2), Size(w, th))
    drawLine(lerp(side.color, Color.White, 0.55f), Offset(0f, line), Offset(w, line), 3.dp.toPx())
    // perfect hits fill it with gold until the next multiplier
    if (!out && p.heatShare > 0) (w / 2 * p.heatShare).let { drawLine(Jux.Sun, Offset(w / 2 - it, line), Offset(w / 2 + it, line), 6.dp.toPx()) }

    // ---- tiles, the next one on top
    val pad = 4.dp.toPx(); val round = CornerRadius(14.dp.toPx())
    val tiles = s.chart.tiles
    var last = p.first
    while (last < tiles.size && tiles[last].at < now + ahead * 1.1) last++
    for (i in last - 1 downTo p.first) {
        val t = tiles[i]; if (!p.mine(t)) continue
        val st = p.state(i)
        if (st == TileState.HIT) continue
        val x = t.lane * lw + pad
        val alpha = when { st == TileState.MISSED -> 0.3f; st == TileState.SKIPPED || t.at < p.outUntil -> 0.12f; else -> 1f }
        val base = if (st == TileState.MISSED) Jux.Coral else lerp(side.color, side.color2, t.lane / (LANES - 1f))
        val cy = if (st == TileState.HELD) line else y(t.at)
        val tw = lw - 2 * pad
        if (t.hold > 0) {
            val top = y(t.end)
            if (top < cy) {
                drawRoundRect(base.copy(alpha = alpha * (if (st == TileState.HELD) 0.75f else 0.4f)), Offset(x + tw * 0.14f, top), Size(tw * 0.72f, cy - top), round)
                drawLine(Color.White.copy(alpha = alpha * 0.5f), Offset(x + tw / 2, top + 12.dp.toPx()), Offset(x + tw / 2, cy), 3.dp.toPx())
            }
        }
        val top = cy - th / 2
        if (top > h || cy + th / 2 < 0) continue
        drawRoundRect(lerp(base, Color.Black, 0.35f).copy(alpha = alpha), Offset(x, top + 4.dp.toPx()), Size(tw, th), round)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(base, Color.White, if (st == TileState.HELD) 0.7f else 0.35f).copy(alpha = alpha), base.copy(alpha = alpha)), top, top + th),
            Offset(x, top), Size(tw, th), round,
        )
        drawRoundRect(Color.White.copy(alpha = 0.35f * alpha), Offset(x + 6.dp.toPx(), top + 5.dp.toPx()), Size(tw - 12.dp.toPx(), 5.dp.toPx()), CornerRadius(3.dp.toPx()))
        if (st == TileState.HELD) drawCircle(Color.White.copy(alpha = 0.35f + 0.3f * sin(now * 25).toFloat()), lw * 0.55f, Offset(x + tw / 2, line), style = Stroke(4.dp.toPx()))
    }

    // ---- sparks
    side.sparks.removeAll { now - it.born > 0.6 }
    for (k in side.sparks) {
        val a = ((now - k.born) / 0.45).toFloat(); if (a !in 0f..1f) continue
        val c = Offset((k.lane + 0.5f) * lw, line); val fade = 1 - a
        if (k.grade == null) { drawRect(k.color.copy(alpha = 0.45f * fade), Offset(k.lane * lw, 0f), Size(lw, h)); continue }
        drawRoundRect(Color.White.copy(alpha = 0.6f * fade * fade), Offset(c.x - lw / 2 * (1 + a * 0.25f), line - th / 2 * (1 + a)), Size(lw * (1 + a * 0.25f), th * (1 + a)), round)
        val n = if (k.grade == Grade.PERFECT) 10 else 5
        for (j in 0 until n) {
            val ang = j * 2 * PI / n + k.lane; val r = lw * (0.3f + 0.9f * a)
            drawCircle(lerp(k.color, Color.White, 0.4f).copy(alpha = fade), 5.dp.toPx() * fade, Offset(c.x + r * cos(ang).toFloat(), c.y + r * sin(ang).toFloat()))
        }
    }
    side.sparks.lastOrNull()?.let { k ->
        val a = ((now - k.born) / 0.6).toFloat().coerceIn(0f, 1f)
        val label = when (k.grade) { Grade.PERFECT -> tr(R.string.perfect); Grade.GOOD -> tr(R.string.good); Grade.OK -> tr(if (k.late) R.string.hit_late else R.string.hit_early); null -> tr(R.string.miss) }
        val color = when (k.grade) { Grade.PERFECT -> Jux.Sun; Grade.GOOD -> Jux.Mint; Grade.OK -> Jux.Sky; null -> Jux.Coral }
        text(label, if (solo) 30f else 24f, color.copy(alpha = 1 - a * a), w / 2, line + (h - line) * 0.45f, 1f + 0.35f * exp(-a * 9))
    }

    // ---- score and hearts
    val hearts = if (out) 0 else p.life.hearts
    val heartText = "❤️".repeat(hearts) + "🖤".repeat(MAX_HEARTS - hearts)
    if (solo) {
        // tiles come out from under the header
        drawRect(Brush.verticalGradient(0.7f to Jux.Bg2, 1f to Color.Transparent, endY = 118.dp.toPx()), size = Size(w, 118.dp.toPx()))
        val top = 34.dp.toPx() + 24.dp.toPx()
        text("${p.score}", 34f, Color.White, w / 2, top)
        text(heartText, 17f, Color.White, w - 52.dp.toPx(), top)
        if (s.length > 0) {
            val yy = 88.dp.toPx(); val x0 = 16.dp.toPx(); val len = w - 2 * x0
            drawRoundRect(Color.White.copy(alpha = 0.15f), Offset(x0, yy), Size(len, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
            drawRoundRect(side.color, Offset(x0, yy), Size(len * (now / s.length).toFloat().coerceIn(0f, 1f), 6.dp.toPx()), CornerRadius(3.dp.toPx()))
        }
    } else {
        // at the player's own edge, clear of the tiles
        val yy = h - 20.dp.toPx()
        text("${p.score}", 24f, Color.White, 44.dp.toPx(), yy)
        text(heartText, 15f, Color.White, w - 48.dp.toPx(), yy)
    }

    // ---- words before the first tile, and while knocked out
    if (out) {
        text(tr(R.string.time_out), if (solo) 48f else 40f, Jux.Coral, w / 2, line * 0.4f)
        text(tr(R.string.back_soon), 18f, Color.White, w / 2, line * 0.6f)
    }
    val begin = s.piece.bar(2)?.start ?: 0.0
    if (now < begin) {
        val a = ((begin - now) / 0.8).toFloat().coerceIn(0f, 1f)
        text(s.pick.song?.label ?: tr(R.string.endless), if (solo) 36f else 28f, Jux.Sun.copy(alpha = a), w / 2, line * 0.4f)
        val hint = when (s.pick.mode) { TileMode.DUET -> tr(R.string.duet_hint); TileMode.DUEL -> tr(R.string.who_hits_better); else -> tr(R.string.hit_on_line) }
        text(hint, 17f, Color.White.copy(alpha = a), w / 2, line * 0.4f + (if (solo) 44 else 34).dp.toPx())
    }
}
