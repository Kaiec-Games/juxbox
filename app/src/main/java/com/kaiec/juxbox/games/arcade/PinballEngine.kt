package com.kaiec.juxbox.games.arcade

import androidx.compose.ui.graphics.Color
import com.kaiec.juxbox.ui.Jux
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/*
 * Small pinball physics engine. Everything is in "table units": the classic table is 100 wide and
 * 170 high, y points down (towards the player). The ball is a circle; walls, kickers and flippers are
 * capsules (segments with a thickness). Each frame is split into many sub-steps so that a fast ball
 * or a flipper swing can't tunnel through anything.
 */

internal const val BALL_R = 2.6f
private const val MAX_SPEED = 330f
private const val FLIP_UP_SPEED = 24f    // rad/s
private const val FLIP_DOWN_SPEED = 14f  // rad/s
/** Sub-steps per second, so that the ball behaves the same on 60 Hz and 120 Hz screens. */
private const val STEPS_PER_SECOND = 600f
/** Friction as a share of the force that presses the ball onto the surface. */
private const val FRICTION = 0.05f
/** Below this impact speed the bounce fades out, so that a rolling ball stays on the surface. */
private const val SOFT_IMPACT = 25f

internal class PinSeg(
    val ax: Float, val ay: Float, val bx: Float, val by: Float,
    val bounce: Float = 0.45f,
    /** Extra push away from the segment (slingshots). */
    val kick: Float = 0f,
    /** One-way gate at the top of the launch lane: only collides with balls that already left the lane. */
    val gate: Boolean = false,
    val glow: Boolean = false,
)

internal class PinBumper(val x: Float, val y: Float, val r: Float, val emoji: String, val color: Color) {
    var flash = 0f
}

internal class PinTarget(val x: Float, val y: Float, val letter: Char) {
    var lit = false
    var flash = 0f
}

internal class PinFlipper(
    val px: Float, val py: Float, val len: Float,
    val rest: Float, val up: Float,
    /** 0 = bottom player, 1 = top player (duel). */
    val owner: Int,
    /** True if this is the flipper on the screen's left side. */
    val screenLeft: Boolean,
) {
    var angle = rest
    var omega = 0f
    var pressed = false
    val thick = 1.9f
    val tipX get() = px + len * cos(angle)
    val tipY get() = py + len * sin(angle)

    fun step(h: Float) {
        val target = if (pressed) up else rest
        val diff = target - angle
        val speed = if (pressed) FLIP_UP_SPEED else FLIP_DOWN_SPEED
        val move = diff.coerceIn(-speed * h, speed * h)
        angle += move
        omega = move / h
    }
}

internal class PinBall(var x: Float, var y: Float, var vx: Float = 0f, var vy: Float = 0f) {
    /** Still inside the launch lane (gate not active yet). */
    var inLane = false
    var gone = false
    val trail = ArrayDeque<Pair<Float, Float>>()
}

internal enum class PinEv { BUMPER, KICKER, TARGET, ALL_TARGETS, FLIP, WALL, DRAIN_BOTTOM, DRAIN_TOP }

internal class PinEvent(val type: PinEv, val x: Float, val y: Float, val ball: PinBall? = null)

internal class PinTable(
    val w: Float,
    val h: Float,
    val walls: List<PinSeg>,
    val bumpers: List<PinBumper>,
    val targets: List<PinTarget>,
    val flippers: List<PinFlipper>,
    val gravity: Float,
    /** Plunger rest position for the classic table, or null (duel). */
    val plungerX: Float? = null,
    val plungerY: Float? = null,
    /** Duel: keeps the ball lively since there's no gravity. */
    val minSpeed: Float = 0f,
) {
    val balls = ArrayList<PinBall>()

    /** Advances the simulation by [dt] seconds and returns what happened (for score, sound and effects). */
    fun step(dt: Float): List<PinEvent> {
        val events = ArrayList<PinEvent>()
        val steps = ceil(dt * STEPS_PER_SECOND).toInt().coerceAtLeast(1)
        val hs = dt / steps
        repeat(steps) {
            for (f in flippers) {
                val before = f.angle
                f.step(hs)
                if (before == f.rest && f.angle != f.rest && it == 0) events += PinEvent(PinEv.FLIP, f.px, f.py)
            }
            for (b in balls) {
                if (b.gone) continue
                b.vy += gravity * hs
                b.x += b.vx * hs
                b.y += b.vy * hs
                collide(b, events)
            }
            // ball against ball (multiball)
            for (i in balls.indices) for (j in i + 1 until balls.size) ballBall(balls[i], balls[j])
        }
        for (b in balls) {
            if (b.gone) continue
            // speed limits
            val sp = hypot(b.vx, b.vy)
            if (sp > MAX_SPEED) { b.vx *= MAX_SPEED / sp; b.vy *= MAX_SPEED / sp }
            if (minSpeed > 0f) {
                if (sp < minSpeed && sp > 0.01f) { b.vx *= minSpeed / sp; b.vy *= minSpeed / sp }
                // a tiny drift, or the ball can fall into a loop that never reaches a flipper
                b.vx += Random.nextFloat() * 4f - 2f
                // no endless sideways ping-pong in the duel
                if (abs(b.vy) < 45f) b.vy = 45f * (if (b.vy == 0f) 1f else sign(b.vy))
            }
            b.trail.addFirst(b.x to b.y)
            while (b.trail.size > 6) b.trail.removeLast()
            if (b.y > h + 6) { b.gone = true; events += PinEvent(PinEv.DRAIN_BOTTOM, b.x, b.y, b) }
            if (b.y < -6) { b.gone = true; events += PinEvent(PinEv.DRAIN_TOP, b.x, b.y, b) }
        }
        balls.removeAll { it.gone }
        for (bu in bumpers) bu.flash = (bu.flash - dt * 4f).coerceAtLeast(0f)
        for (t in targets) t.flash = (t.flash - dt * 3f).coerceAtLeast(0f)
        return events
    }

    private fun collide(b: PinBall, events: MutableList<PinEvent>) {
        if (b.inLane && plungerX != null && b.x < plungerX - 5.5f) b.inLane = false
        for (s in walls) {
            if (s.gate && b.inLane) continue
            val impact = capsule(b, s.ax, s.ay, s.bx, s.by, 0f, s.bounce, 0f, 0f)
            if (impact > 0f && s.kick > 0f && impact > 12f) {
                val (nx, ny) = lastNormal
                b.vx += nx * s.kick; b.vy += ny * s.kick
                events += PinEvent(PinEv.KICKER, b.x, b.y)
            } else if (impact > 60f) events += PinEvent(PinEv.WALL, b.x, b.y)
        }
        for (f in flippers) {
            capsuleFlipper(b, f)
        }
        for (bu in bumpers) {
            val dx = b.x - bu.x; val dy = b.y - bu.y
            val d = hypot(dx, dy)
            val minD = bu.r + BALL_R
            if (d < minD && d > 0.0001f) {
                val nx = dx / d; val ny = dy / d
                b.x = bu.x + nx * minD; b.y = bu.y + ny * minD
                val vn = b.vx * nx + b.vy * ny
                if (vn < 0f) { b.vx -= 1.6f * vn * nx; b.vy -= 1.6f * vn * ny }
                b.vx += nx * 105f; b.vy += ny * 105f
                bu.flash = 1f
                events += PinEvent(PinEv.BUMPER, bu.x, bu.y - bu.r)
            }
        }
        for (t in targets) {
            if (t.lit) continue
            val dx = b.x - t.x; val dy = b.y - t.y
            val d = hypot(dx, dy)
            val minD = 2.8f + BALL_R
            if (d < minD && d > 0.0001f) {
                val nx = dx / d; val ny = dy / d
                b.x = t.x + nx * minD; b.y = t.y + ny * minD
                val vn = b.vx * nx + b.vy * ny
                if (vn < 0f) { b.vx -= 1.5f * vn * nx; b.vy -= 1.5f * vn * ny }
                t.lit = true; t.flash = 1f
                events += PinEvent(PinEv.TARGET, t.x, t.y)
                if (targets.all { it.lit }) events += PinEvent(PinEv.ALL_TARGETS, t.x, t.y)
            }
        }
    }

    private var lastNormal = 0f to 0f

    /**
     * Pushes the ball out of a capsule (segment a–b with [thick]) and reflects its velocity relative to
     * the surface velocity (svx, svy). Returns the impact speed, or -1 if there was no contact.
     */
    private fun capsule(
        b: PinBall, ax: Float, ay: Float, bx: Float, by: Float,
        thick: Float, bounce: Float, svx: Float, svy: Float,
    ): Float {
        val abx = bx - ax; val aby = by - ay
        val len2 = abx * abx + aby * aby
        val t = if (len2 == 0f) 0f else (((b.x - ax) * abx + (b.y - ay) * aby) / len2).coerceIn(0f, 1f)
        val qx = ax + abx * t; val qy = ay + aby * t
        val dx = b.x - qx; val dy = b.y - qy
        val minD = BALL_R + thick
        val d2 = dx * dx + dy * dy
        if (d2 >= minD * minD) return -1f
        var d = kotlin.math.sqrt(d2)
        var nx: Float; var ny: Float
        if (d < 0.0001f) { // centre exactly on the segment: use the segment normal
            val l = kotlin.math.sqrt(len2).coerceAtLeast(0.0001f)
            nx = -aby / l; ny = abx / l; d = 0f
        } else { nx = dx / d; ny = dy / d }
        b.x = qx + nx * minD; b.y = qy + ny * minD
        lastNormal = nx to ny
        val rvx = b.vx - svx; val rvy = b.vy - svy
        val vn = rvx * nx + rvy * ny
        if (vn < 0f) {
            val push = -(1f + bounce * (-vn / SOFT_IMPACT).coerceAtMost(1f)) * vn
            b.vx += push * nx
            b.vy += push * ny
            // Friction depends on how hard the ball is pressed on. A fixed share per contact would
            // brake a rolling ball hundreds of times a second, as if the slope were sticky.
            val tx = -ny; val ty = nx
            val vt = (b.vx - svx) * tx + (b.vy - svy) * ty
            val brake = (FRICTION * push).coerceAtMost(abs(vt)) * sign(vt)
            b.vx -= brake * tx; b.vy -= brake * ty
            return -vn
        }
        return 0f
    }

    private fun capsuleFlipper(b: PinBall, f: PinFlipper) {
        val ax = f.px; val ay = f.py; val bx = f.tipX; val by = f.tipY
        // surface velocity of the closest point on the (rotating) flipper
        val abx = bx - ax; val aby = by - ay
        val len2 = abx * abx + aby * aby
        val t = (((b.x - ax) * abx + (b.y - ay) * aby) / len2).coerceIn(0f, 1f)
        val rx = abx * t; val ry = aby * t
        val svx = -f.omega * ry; val svy = f.omega * rx
        capsule(b, ax, ay, bx, by, f.thick * (1f - 0.35f * t), 0.25f, svx, svy)
    }

    private fun ballBall(a: PinBall, c: PinBall) {
        if (a.gone || c.gone) return
        val dx = c.x - a.x; val dy = c.y - a.y
        val d = hypot(dx, dy)
        if (d >= 2 * BALL_R || d < 0.0001f) return
        val nx = dx / d; val ny = dy / d
        val overlap = (2 * BALL_R - d) / 2
        a.x -= nx * overlap; a.y -= ny * overlap
        c.x += nx * overlap; c.y += ny * overlap
        val rel = (a.vx - c.vx) * nx + (a.vy - c.vy) * ny
        if (rel > 0) {
            a.vx -= rel * nx; a.vy -= rel * ny
            c.vx += rel * nx; c.vy += rel * ny
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tables

private fun arc(cx: Float, cy: Float, rx: Float, ry: Float, from: Double, to: Double, n: Int, bounce: Float = 0.5f): List<PinSeg> =
    (0 until n).map { i ->
        val a0 = from + (to - from) * i / n
        val a1 = from + (to - from) * (i + 1) / n
        PinSeg(
            cx + rx * cos(a0).toFloat(), cy - ry * sin(a0).toFloat(),
            cx + rx * cos(a1).toFloat(), cy - ry * sin(a1).toFloat(), bounce,
        )
    }

/** Classic table: launch lane on the right, JUXBOX targets at the top, three bumpers, two slingshots. */
internal fun classicTable(): PinTable {
    // The funnels touch the flippers' round ends as tangents: any step there would catch the ball.
    val walls = ArrayList<PinSeg>()
    walls += arc(50f, 27f, 48f, 24f, PI, 0.0, 18, 0.4f)           // rounded top
    walls += PinSeg(2f, 27f, 2f, 118.2f)                                 // left wall
    walls += PinSeg(2f, 118.2f, 29.37f, 146.68f, 0.3f)                     // left funnel to the flipper
    walls += PinSeg(90f, 52f, 90f, 118.4f)                               // right playfield wall
    walls += PinSeg(90f, 118.4f, 60.68f, 146.63f, 0.3f)                    // right funnel
    walls += PinSeg(90f, 52f, 90f, 166f)                                 // lane inner wall
    walls += PinSeg(98f, 27f, 98f, 166f)                                 // lane outer wall
    walls += PinSeg(90f, 165f, 98f, 165f, 0.15f)                         // plunger
    walls += PinSeg(90f, 52f, 98f, 47f, 0.4f, gate = true)               // one-way gate
    walls += PinSeg(9f, 104f, 20f, 127f, 0.5f, kick = 95f, glow = true)  // left slingshot
    walls += PinSeg(9f, 104f, 9f, 116f)                                  // slingshot backs
    walls += PinSeg(83f, 104f, 72f, 127f, 0.5f, kick = 95f, glow = true) // right slingshot
    walls += PinSeg(83f, 104f, 83f, 116f)
    val bumpers = listOf(
        PinBumper(27f, 60f, 6.5f, "🎲", Jux.Coral),
        PinBumper(63f, 60f, 6.5f, "⭐", Jux.Sun),
        PinBumper(45f, 81f, 7f, "🍭", Jux.Pink),
    )
    val targets = "JUXBOX".mapIndexed { i, c -> PinTarget(20f + i * 10f, 34f, c) }
    val flippers = listOf(
        PinFlipper(28f, 148f, 14f, 0.50f, -0.45f, owner = 0, screenLeft = true),
        PinFlipper(62f, 148f, 14f, (PI - 0.50).toFloat(), (PI + 0.45).toFloat(), owner = 0, screenLeft = false),
    )
    return PinTable(100f, 170f, walls, bumpers, targets, flippers, gravity = 175f, plungerX = 94f, plungerY = 165f - BALL_R - 0.1f)
}

/** Duel table: flippers at both ends, no gravity – keep the ball away from your own drain. */
internal fun duelTable(): PinTable {
    val H = 180f
    val walls = ArrayList<PinSeg>()
    walls += PinSeg(2f, 22f, 2f, 158f)
    walls += PinSeg(98f, 22f, 98f, 158f)
    // bottom funnels, flush with the flippers (see classicTable)
    walls += PinSeg(2f, 136.1f, 31.16f, 158.49f, 0.3f)
    walls += PinSeg(98f, 136.1f, 68.84f, 158.49f, 0.3f)
    // top funnels (mirrored)
    walls += PinSeg(2f, H - 136.1f, 31.16f, H - 158.49f, 0.3f)
    walls += PinSeg(98f, H - 136.1f, 68.84f, H - 158.49f, 0.3f)
    // side slingshots in the middle
    walls += PinSeg(2f, 78f, 12f, 90f, 0.5f, kick = 70f, glow = true)
    walls += PinSeg(12f, 90f, 2f, 102f, 0.5f, kick = 70f, glow = true)
    walls += PinSeg(98f, 78f, 88f, 90f, 0.5f, kick = 70f, glow = true)
    walls += PinSeg(88f, 90f, 98f, 102f, 0.5f, kick = 70f, glow = true)
    val bumpers = listOf(
        PinBumper(32f, 90f, 6.5f, "🎲", Jux.Coral),
        PinBumper(68f, 90f, 6.5f, "⭐", Jux.Sun),
        PinBumper(50f, 68f, 5.5f, "🍭", Jux.Pink),
        PinBumper(50f, 112f, 5.5f, "🍬", Jux.Sky),
    )
    val flippers = listOf(
        PinFlipper(30f, 160f, 15f, 0.50f, -0.45f, owner = 0, screenLeft = true),
        PinFlipper(70f, 160f, 15f, (PI - 0.50).toFloat(), (PI + 0.45).toFloat(), owner = 0, screenLeft = false),
        PinFlipper(30f, H - 160f, 15f, -0.50f, 0.45f, owner = 1, screenLeft = true),
        PinFlipper(70f, H - 160f, 15f, (PI + 0.50).toFloat(), (PI - 0.45).toFloat(), owner = 1, screenLeft = false),
    )
    return PinTable(100f, H, walls, bumpers, emptyList(), flippers, gravity = 0f, minSpeed = 115f)
}

/** Serves a ball from the middle of the duel table towards [towardsBottom]. */
internal fun PinTable.serve(towardsBottom: Boolean) {
    val vx = Random.nextFloat() * 120f - 60f
    balls += PinBall(50f, h / 2, vx, if (towardsBottom) 140f else -140f)
}
