package com.kaiec.juxbox.games.arcade

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Countdown
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.GameLoop
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.RoundButton
import com.kaiec.juxbox.ui.bouncyClick
import com.kaiec.juxbox.ui.luminance
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

private const val BALLS_PER_PLAYER = 3
private const val DUEL_LIVES = 3
private const val BALL_SAVE_SECONDS = 8f

private enum class PMode { CLASSIC, DUEL }
private enum class PPhase { MODE, READY, PLAY, OVER }

private class Popup(val x: Float, val y: Float, val text: String, val color: Color) { var age = 0f }

private class PinballState(val players: Int) {
    var mode by mutableStateOf(if (players == 2) null else PMode.CLASSIC)
    var phase by mutableStateOf(if (players == 2) PPhase.MODE else PPhase.READY)
    var table = classicTable()
    var time = 0f
    var frame by mutableLongStateOf(0L)

    // classic
    val scores = mutableStateListOf<Int>().apply { repeat(players) { add(0) } }
    val ballNo = IntArray(players) { 1 }
    var current by mutableIntStateOf(0)
    var charge by mutableFloatStateOf(0f)
    var charging = false
    var saveUntil = 0f
    var nudgeCooldown = 0f
    var resetTargetsAt = 0f

    // duel
    val lives = IntArray(2) { DUEL_LIVES }
    var serveAt = 0f
    var serveDown = true
    var duelWinner by mutableIntStateOf(-1)

    val popups = ArrayList<Popup>()

    // touch state (screen px)
    val pointers = HashMap<PointerId, Offset>()
    var screenW = 1f
    var screenH = 1f

    fun startMode(m: PMode) {
        mode = m
        table = if (m == PMode.CLASSIC) classicTable() else duelTable()
        phase = PPhase.READY
    }

    fun resetAll() {
        for (i in 0 until players) { scores[i] = 0; ballNo[i] = 1 }
        lives.fill(DUEL_LIVES)
        current = 0
        duelWinner = -1
        popups.clear()
        startMode(mode ?: PMode.CLASSIC)
    }

    /** Puts a fresh ball onto the plunger (classic). */
    fun newBallOnPlunger() {
        val t = table
        t.balls.clear()
        for (tg in t.targets) tg.lit = false
        t.balls += PinBall(t.plungerX!!, t.plungerY!!).apply { inLane = true }
        charge = 0f; charging = false
        saveUntil = 0f
    }

    fun popup(x: Float, y: Float, text: String, color: Color = Color.White) {
        popups += Popup(x, y, text, color)
        if (popups.size > 12) popups.removeAt(0)
    }
}

@Composable
fun PinballGame(ctx: GameContext) {
    val n = ctx.players.coerceIn(1, 4)
    val st = remember { PinballState(n) }
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val context = LocalContext.current

    // Shake the phone = nudge the table (classic only, with a cooldown).
    DisposableEffect(st.mode) {
        if (st.mode != PMode.CLASSIC) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val acc = sm?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val a = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
                if (a > 11f && st.phase == PPhase.PLAY && st.nudgeCooldown <= 0f) {
                    st.nudgeCooldown = 1.2f
                    for (b in st.table.balls) if (!b.inLane) { b.vx += Random.nextFloat() * 50f - 25f; b.vy -= 55f }
                    st.table.balls.firstOrNull()?.let { st.popup(it.x, it.y - 6f, "Rempler!", Jux.Sky) }
                    ctx.sfx.buzz(40)
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (acc != null) sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }

    GameLoop(st.phase == PPhase.PLAY) { dt -> update(st, dt, ctx) }

    Box(
        Modifier.fillMaxSize().background(Jux.Bg2).pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    st.screenW = size.width.toFloat(); st.screenH = size.height.toFloat()
                    for (c in ev.changes) {
                        if (c.pressed) st.pointers[c.id] = c.position else st.pointers.remove(c.id)
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (st.mode == PMode.CLASSIC) ClassicHud(st, ctx)
            Canvas(Modifier.weight(1f).fillMaxWidth().padding(6.dp)) {
                if (st.frame < 0) return@Canvas
                drawTable(st, measurer)
            }
            if (st.mode == PMode.CLASSIC) {
                Text(
                    "◀ linker Flipper   ·   rechter Flipper ▶",
                    color = Jux.Faint, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
        }
        if (st.mode == PMode.DUEL) {
            DuelLives(st)
            // bottom-left corner: the one spot that is neither table nor a player's lives
            RoundButton(
                Icons.AutoMirrored.Rounded.ArrowBack, ctx.onExit,
                Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(10.dp),
                color = Color.Black.copy(alpha = 0.45f), size = 40.dp, contentDescription = "Zurück",
            )
        }

        when (st.phase) {
            PPhase.MODE -> ModeSelect(onPick = st::startMode, onExit = ctx.onExit)
            PPhase.READY -> if (st.mode == PMode.CLASSIC) ReadyCard(st) {
                st.newBallOnPlunger()
                st.phase = PPhase.PLAY
                ctx.sfx.play(Sound.GO, 0.6f)
            } else Countdown(ctx.sfx, onDone = {
                st.table.balls.clear()
                st.table.serve(towardsBottom = Random.nextBoolean())
                st.phase = PPhase.PLAY
            })
            PPhase.OVER -> GameOver(st, ctx)
            PPhase.PLAY -> {}
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Game logic per frame

private fun update(st: PinballState, dt: Float, ctx: GameContext) {
    val t = st.table
    st.time += dt
    st.nudgeCooldown -= dt

    // Which flippers are held? Classic: left/right half of the screen. Duel: each half belongs to one player.
    for (f in t.flippers) f.pressed = false
    for (p in st.pointers.values) {
        val left = p.x < st.screenW / 2
        val owner = if (st.mode == PMode.DUEL && p.y < st.screenH / 2) 1 else 0
        t.flippers.filter { it.owner == owner && it.screenLeft == left }.forEach { it.pressed = true }
    }

    if (st.mode == PMode.CLASSIC) {
        // plunger: hold anywhere to charge, let go to launch
        val onPlunger = t.balls.firstOrNull { it.inLane && it.y > 150f && hypot(it.vx, it.vy) < 10f }
        if (onPlunger != null) {
            if (st.pointers.isNotEmpty()) {
                st.charging = true
                st.charge = (st.charge + dt).coerceAtMost(1f)
            } else if (st.charging) {
                onPlunger.vy = -(205f + 115f * st.charge)
                onPlunger.vx = 0f
                st.charging = false
                st.charge = 0f
                if (st.saveUntil == 0f) st.saveUntil = st.time + BALL_SAVE_SECONDS
                ctx.sfx.play(Sound.GO, 0.5f, 0.8f)
                ctx.sfx.buzz(30)
            }
        } else if (st.charging) {
            st.charging = false; st.charge = 0f
        }
        if (st.resetTargetsAt > 0f && st.time >= st.resetTargetsAt) {
            st.resetTargetsAt = 0f
            for (tg in t.targets) tg.lit = false
        }
    } else if (st.serveAt > 0f && st.time >= st.serveAt) {
        st.serveAt = 0f
        t.serve(st.serveDown)
        ctx.sfx.play(Sound.GO, 0.5f)
    }

    for (e in t.step(dt)) handleEvent(st, e, ctx)

    for (p in st.popups) p.age += dt
    st.popups.removeAll { it.age > 1.1f }
    st.frame++
}

private fun handleEvent(st: PinballState, e: PinEvent, ctx: GameContext) {
    val classic = st.mode == PMode.CLASSIC
    fun score(points: Int, color: Color = Color.White) {
        if (!classic) return
        st.scores[st.current] += points
        st.popup(e.x, e.y, "+$points", color)
    }
    when (e.type) {
        PinEv.BUMPER -> { score(100, Jux.Sun); ctx.sfx.play(Sound.POP, 0.8f, 0.8f + Random.nextFloat() * 0.6f); ctx.sfx.buzz(15) }
        PinEv.KICKER -> { score(30, Jux.Mint); ctx.sfx.play(Sound.TAP, 0.7f, 1.3f) }
        PinEv.TARGET -> { score(250, Jux.Sun); ctx.sfx.play(Sound.GOOD, 0.7f) }
        PinEv.ALL_TARGETS -> {
            score(5000, Jux.Pink)
            st.popup(50f, 50f, "JUXBOX! Multiball!", Jux.Pink)
            ctx.sfx.play(Sound.WIN); ctx.sfx.buzz(200)
            // two extra balls drop in from the top, and a short ball save
            st.table.balls += PinBall(30f, 18f, 50f, 20f)
            st.table.balls += PinBall(70f, 18f, -50f, 20f)
            st.saveUntil = maxOf(st.saveUntil, st.time + 5f)
            st.resetTargetsAt = st.time + 1.2f
        }
        PinEv.FLIP -> ctx.sfx.play(Sound.TICK, 0.5f, 0.7f)
        PinEv.WALL -> ctx.sfx.play(Sound.TICK, 0.3f, 1.2f)
        PinEv.DRAIN_BOTTOM, PinEv.DRAIN_TOP -> if (classic) classicDrain(st, ctx) else duelDrain(st, e.type == PinEv.DRAIN_BOTTOM, ctx)
    }
}

private fun classicDrain(st: PinballState, ctx: GameContext) {
    val t = st.table
    if (t.balls.isNotEmpty()) return // multiball: keep playing with the others
    if (st.time < st.saveUntil) {
        // ball save: straight back onto the plunger
        st.saveUntil = -1f // only once per ball
        t.balls += PinBall(t.plungerX!!, t.plungerY!!).apply { inLane = true }
        st.popup(50f, 120f, "Kugel gerettet! 🛟", Jux.Mint)
        ctx.sfx.play(Sound.GOOD)
        return
    }
    ctx.sfx.play(Sound.BAD); ctx.sfx.buzz(250)
    st.ballNo[st.current]++
    // next player who still has balls left
    val next = (1..st.players).map { (st.current + it) % st.players }.firstOrNull { st.ballNo[it] <= BALLS_PER_PLAYER }
    if (next == null) {
        st.phase = PPhase.OVER
    } else {
        st.current = next
        st.phase = PPhase.READY
    }
}

private fun duelDrain(st: PinballState, bottom: Boolean, ctx: GameContext) {
    val loser = if (bottom) 0 else 1
    st.lives[loser]--
    ctx.sfx.play(Sound.BAD); ctx.sfx.buzz(250)
    st.popup(50f, if (bottom) 150f else 30f, "Autsch! 💥", PlayerColors[loser])
    if (st.lives[loser] <= 0) {
        st.duelWinner = 1 - loser
        st.phase = PPhase.OVER
    } else {
        st.serveDown = bottom // the player who just lost the ball gets the next serve
        st.serveAt = st.time + 1.2f
    }
}

// ---------------------------------------------------------------------------------------------
// Drawing

private fun DrawScope.drawTable(st: PinballState, measurer: TextMeasurer) {
    val t = st.table
    val s = minOf(size.width / t.w, size.height / t.h)
    val ox = (size.width - t.w * s) / 2
    // classic: sit at the bottom so the flippers are close to the thumbs; duel: centred
    val oy = if (st.mode == PMode.DUEL) (size.height - t.h * s) / 2 else size.height - t.h * s
    fun o(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)

    // playfield
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF2A1F6B), Color(0xFF16104A)), startY = oy, endY = oy + t.h * s),
        topLeft = Offset(ox, oy), size = Size(t.w * s, t.h * s), cornerRadius = CornerRadius(28f),
    )
    // dotted decoration
    for (gx in 0..10) for (gy in 0..17) {
        drawCircle(Color.White.copy(alpha = 0.04f), 0.5f * s, o(gx * 10f + 5f, gy * 10f + 5f))
    }

    // walls
    for (w in t.walls) {
        when {
            w.gate -> drawLine(
                Jux.Sky.copy(alpha = 0.5f), o(w.ax, w.ay), o(w.bx, w.by), 0.8f * s,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f * s, 1.5f * s)),
            )
            w.glow -> {
                drawLine(Jux.Mint.copy(alpha = 0.25f), o(w.ax, w.ay), o(w.bx, w.by), 3.5f * s, StrokeCap.Round)
                drawLine(Jux.Mint, o(w.ax, w.ay), o(w.bx, w.by), 1.4f * s, StrokeCap.Round)
            }
            else -> drawLine(Jux.Sky.copy(alpha = 0.85f), o(w.ax, w.ay), o(w.bx, w.by), 1.3f * s, StrokeCap.Round)
        }
    }

    // plunger + charge meter (classic)
    if (t.plungerX != null) {
        val px = t.plungerX
        val compress = st.charge * 4f
        val top = 165f + compress
        for (i in 0..3) {
            val y0 = top + i * (4.5f - compress) / 4f
            drawLine(Jux.Muted, o(px - 3f, y0), o(px + 3f, y0 + 0.8f), 0.7f * s)
        }
        drawRoundRect(Jux.Coral, o(px - 3.5f, top - 1f), Size(7f * s, 1.6f * s), CornerRadius(0.8f * s))
        if (st.charge > 0f) {
            drawRoundRect(Jux.Surface3, o(91f, 128f), Size(1.5f * s, 30f * s), CornerRadius(0.7f * s))
            drawRoundRect(
                if (st.charge > 0.8f) Jux.Coral else Jux.Sun,
                o(91f, 158f - 30f * st.charge), Size(1.5f * s, 30f * st.charge * s), CornerRadius(0.7f * s),
            )
        }
    }

    // targets
    for (tg in t.targets) {
        val c = o(tg.x, tg.y)
        val r = 2.8f * s
        if (tg.flash > 0f) drawCircle(Jux.Sun.copy(alpha = 0.5f * tg.flash), r * (1.6f + tg.flash), c)
        drawCircle(if (tg.lit) Jux.Sun else Jux.Surface3, r, c)
        drawCircle(if (tg.lit) Color.White else Jux.Faint, r, c, style = Stroke(0.4f * s))
        val lay = measurer.measure(
            tg.letter.toString(),
            TextStyle(fontFamily = Display, fontSize = (3.4f * s).toSp(), color = if (tg.lit) Jux.Bg else Color.White),
        )
        drawText(lay, topLeft = c - Offset(lay.size.width / 2f, lay.size.height / 2f))
    }

    // bumpers
    for (b in t.bumpers) {
        val c = o(b.x, b.y)
        val r = b.r * s * (1f + 0.12f * b.flash)
        drawCircle(b.color.copy(alpha = 0.25f + 0.35f * b.flash), r * 1.35f, c)
        drawCircle(b.color, r, c)
        drawCircle(Color.White.copy(alpha = 0.85f), r * 0.78f, c, style = Stroke(0.6f * s))
        val lay = measurer.measure(b.emoji, TextStyle(fontSize = (b.r * 1.2f * s).toSp()))
        drawText(lay, topLeft = c - Offset(lay.size.width / 2f, lay.size.height / 2f))
    }

    // flippers
    for (f in t.flippers) {
        val color = if (st.mode == PMode.DUEL) PlayerColors[f.owner] else PlayerColors[st.current]
        val a = o(f.px, f.py); val b = o(f.tipX, f.tipY)
        drawLine(Color.Black.copy(alpha = 0.35f), a + Offset(0f, 0.8f * s), b + Offset(0f, 0.8f * s), f.thick * 2f * s, StrokeCap.Round)
        drawLine(color, a, b, f.thick * 2f * s, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.35f), a, b, f.thick * 0.6f * s, StrokeCap.Round)
        drawCircle(Color.White, 0.9f * s, a)
    }

    // balls
    for (ball in t.balls) {
        ball.trail.forEachIndexed { i, (x, y) ->
            drawCircle(Color.White.copy(alpha = 0.10f * (6 - i) / 6f), BALL_R * s * (1f - i * 0.08f), o(x, y))
        }
        val c = o(ball.x, ball.y)
        drawCircle(Color.Black.copy(alpha = 0.3f), BALL_R * s, c + Offset(0.5f * s, 0.9f * s))
        drawCircle(
            Brush.radialGradient(listOf(Color.White, Color(0xFFC9CCE0), Color(0xFF7D8099)), center = c - Offset(BALL_R * s * 0.35f, BALL_R * s * 0.35f), radius = BALL_R * s * 1.4f),
            BALL_R * s, c,
        )
    }

    // score popups
    for (p in st.popups) {
        val lay = measurer.measure(
            p.text,
            TextStyle(fontFamily = Display, fontSize = 15.sp, color = p.color.copy(alpha = (1f - p.age).coerceIn(0f, 1f))),
        )
        val c = o(p.x, p.y - p.age * 10f)
        drawText(lay, topLeft = c - Offset(lay.size.width / 2f, lay.size.height / 2f))
    }
}

// ---------------------------------------------------------------------------------------------
// UI pieces

@Composable
private fun ClassicHud(st: PinballState, ctx: GameContext) {
    val p = st.current
    val c = PlayerColors[p]
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, ctx.onExit, size = 42.dp, contentDescription = "Zurück")
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (st.players == 1) "Punkte" else PlayerColors.name(p),
                color = if (st.players == 1) Jux.Muted else c, style = MaterialTheme.typography.labelLarge,
            )
            Text("${st.scores[p]}", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp), color = Color.White)
        }
        if (st.players > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until st.players) if (i != p) {
                    Text(
                        "${st.scores[i]}", color = PlayerColors[i], style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(PlayerColors[i].copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        val ball = st.ballNo[p].coerceAtMost(BALLS_PER_PLAYER)
        Text(
            "🔵".repeat(BALLS_PER_PLAYER - ball + 1) + "⚪".repeat(ball - 1),
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun DuelLives(st: PinballState) {
    Box(Modifier.fillMaxSize().navigationBarsPadding().statusBarsPadding().padding(12.dp)) {
        if (st.frame >= 0) {
            Text(
                "❤️".repeat(st.lives[0].coerceAtLeast(0)), fontSize = 16.sp,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
            Text(
                "❤️".repeat(st.lives[1].coerceAtLeast(0)), fontSize = 16.sp,
                modifier = Modifier.align(Alignment.TopStart).rotate(180f),
            )
        }
    }
}

@Composable
private fun ReadyCard(st: PinballState, onGo: () -> Unit) {
    val p = st.current
    val c = PlayerColors[p]
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).bouncyClick { }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(28.dp).clip(RoundedCornerShape(28.dp)).background(Jux.Surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🕹️", fontSize = 56.sp)
            if (st.players > 1) {
                Text("Gib das Handy an", color = Jux.Muted, style = MaterialTheme.typography.titleMedium)
                BigLabel(PlayerColors.name(p), color = c, size = 44)
            }
            BigLabel("Kugel ${st.ballNo[p]} von $BALLS_PER_PLAYER", color = Jux.Sun, size = 28)
            Gap(10.dp)
            Text(
                "Gedrückt halten und loslassen = Kugel abschießen\nLinks / rechts tippen = Flipper\nHandy schütteln = Rempler",
                color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
            )
            Gap(18.dp)
            ChunkyButton("Los!", onGo, Modifier.fillMaxWidth(), color = if (st.players > 1) c else Jux.Mint, emoji = "🚀")
        }
    }
}

@Composable
private fun ModeSelect(onPick: (PMode) -> Unit, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Jux.Bg).statusBarsPadding().navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        BigLabel("Wie wollt ihr spielen?", Modifier.fillMaxWidth(), Jux.Sun, 32)
        Gap(20.dp)
        ModeCard("🕹️", "Klassisch", "Abwechselnd spielen – jeder hat 3 Kugeln. Wer macht die meisten Punkte?", Jux.Sky) { onPick(PMode.CLASSIC) }
        Gap(14.dp)
        ModeCard("⚔️", "Flipper-Duell", "Gegenübersitzen! Beide Enden haben Flipper. Wer die Kugel 3-mal durchlässt, verliert.", Jux.Coral) { onPick(PMode.DUEL) }
        Gap(24.dp)
        ChunkyButton("Zurück", onExit, Modifier.fillMaxWidth(), color = Jux.Surface3)
    }
}

@Composable
private fun ModeCard(emoji: String, title: String, text: String, color: Color, onClick: () -> Unit) {
    val on = if (color.luminance() > 0.55f) Jux.Bg else Color.White
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(color).bouncyClick(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 44.sp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = on, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Display))
            Text(text, color = on.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GameOver(st: PinballState, ctx: GameContext) {
    if (st.mode == PMode.DUEL) {
        val w = st.duelWinner.coerceAtLeast(0)
        ResultOverlay(
            "${PlayerColors.name(w)} gewinnt!", PlayerColors[w],
            onAgain = st::resetAll, onExit = ctx.onExit, sfx = ctx.sfx, mirrored = true,
        )
        return
    }
    if (st.players == 1) {
        val score = st.scores[0]
        val best = remember { ctx.prefs.getInt("best_pinball", 0) }
        remember { if (score > best) ctx.prefs.putInt("best_pinball", score); 0 }
        ResultOverlay(
            "$score Punkte!", Jux.Sun, onAgain = st::resetAll, onExit = ctx.onExit, sfx = ctx.sfx,
            subtitle = if (score > best) "Neuer Rekord! 🎉" else "Rekord: $best",
        )
    } else {
        val top = st.scores.max()
        val winners = st.scores.indices.filter { st.scores[it] == top }
        ResultOverlay(
            if (winners.size > 1) "Unentschieden!" else "${PlayerColors.name(winners[0])} gewinnt!",
            if (winners.size > 1) Color.White else PlayerColors[winners[0]],
            onAgain = st::resetAll, onExit = ctx.onExit, sfx = ctx.sfx,
            scores = st.scores.mapIndexed { i, s -> PlayerColors[i] to "$s" },
        )
    }
}
