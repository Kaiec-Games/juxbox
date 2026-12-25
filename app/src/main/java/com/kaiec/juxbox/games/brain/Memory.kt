package com.kaiec.juxbox.games.brain

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.Display
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.bouncyClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MEMORY_EMOJI = listOf(
    "🐶", "🐱", "🐭", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🐧", "🐙", "🦄", "🐢", "🦋", "🐳",
    "🍎", "🍌", "🍇", "🍓", "🍉", "🍒", "🍍", "🥝", "🍑", "🍋",
)

private const val PAIRS = 10
private const val MEM_COLS = 4
private const val MEM_ROWS = 5

@Composable
fun MemoryGame(ctx: GameContext) {
    var game by remember { mutableIntStateOf(0) }
    key(game) { MemoryRound(ctx) { game++ } }
}

@Composable
private fun MemoryRound(ctx: GameContext, restart: () -> Unit) {
    val solo = ctx.players <= 1
    val players = ctx.players.coerceAtLeast(1)
    val faces = remember { MEMORY_EMOJI.shuffled().take(PAIRS).let { (it + it).shuffled() } }
    val faceUp = remember { mutableStateListOf<Int>() }
    val owner = remember { mutableStateListOf(*Array(PAIRS * 2) { -1 }) }
    val scores = remember { mutableStateListOf(*Array(players) { 0 }) }
    var current by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var moves by remember { mutableIntStateOf(0) }
    var startMs by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf<String?>(null) }
    var flashId by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    // Solo results are evaluated once when the board is cleared.
    var newRecord by remember { mutableStateOf(false) }
    var bestMoves by remember { mutableIntStateOf(ctx.prefs.getInt("best_memory_moves", 0)) }
    var bestTime by remember { mutableIntStateOf(ctx.prefs.getInt("best_memory_time", 0)) }

    val seconds = if (startMs == 0L) 0 else ((now - startMs) / 1000).toInt()

    LaunchedEffect(startMs, finished) {
        while (startMs != 0L && !finished) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }

    fun say(text: String) {
        flash = text
        val id = ++flashId
        scope.launch { delay(1100); if (flashId == id) flash = null }
    }

    fun finish() {
        finished = true
        now = System.currentTimeMillis()
        if (solo) {
            val secs = ((now - startMs) / 1000).toInt()
            if (bestMoves == 0 || moves < bestMoves || (moves == bestMoves && secs < bestTime)) {
                newRecord = true
                bestMoves = moves; bestTime = secs
                ctx.prefs.putInt("best_memory_moves", moves)
                ctx.prefs.putInt("best_memory_time", secs)
            }
        }
        scope.launch { delay(700); showResult = true }
    }

    fun flip(i: Int) {
        if (busy || finished || faceUp.size >= 2 || owner[i] >= 0 || i in faceUp) return
        if (startMs == 0L) { startMs = System.currentTimeMillis(); now = startMs }
        ctx.sfx.play(Sound.FLIP)
        faceUp.add(i)
        if (faceUp.size < 2) return
        moves++
        busy = true
        val a = faceUp[0]
        val b = faceUp[1]
        scope.launch {
            if (faces[a] == faces[b]) {
                delay(450)
                ctx.sfx.play(Sound.GOOD)
                ctx.sfx.buzz(40)
                owner[a] = current; owner[b] = current
                scores[current]++
                faceUp.clear()
                if (owner.all { it >= 0 }) finish()
                else say(if (solo) tr(R.string.pair_x, faces[a]) else tr(R.string.pair_again, PlayerColors.name(current)))
            } else {
                delay(1100)
                ctx.sfx.play(Sound.FLIP, 0.7f, rate = 0.75f)
                faceUp.clear()
                if (!solo) {
                    current = (current + 1) % players
                    ctx.sfx.buzz(25)
                }
            }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        GameScreen(tr(R.string.g_memory), ctx.onExit) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (solo) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatBlock(tr(R.string.stat_moves), "$moves")
                        StatBlock(tr(R.string.stat_time), formatTime(seconds))
                        StatBlock(tr(R.string.stat_record), if (bestMoves == 0) "–" else "$bestMoves")
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (p in 0 until players) {
                            PlayerBadge(
                                p, "${scores[p]}", p == current && !finished,
                                label = if (players > 2) playerSquare(p) else PlayerColors.name(p),
                            )
                        }
                    }
                    val c = PlayerColors[current]
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.22f))
                            .border(2.dp, c, RoundedCornerShape(50)).padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            flash ?: tr(R.string.x_turn_up, PlayerColors.name(current)),
                            color = c, fontFamily = Display, fontSize = 22.sp, maxLines = 1,
                        )
                    }
                }
                if (solo) {
                    Text(
                        flash ?: tr(R.string.find_all_pairs, PAIRS),
                        color = if (flash != null) Jux.Mint else Jux.Muted, fontFamily = Display, fontSize = 22.sp,
                        textAlign = TextAlign.Center, maxLines = 1,
                    )
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val gap = 8.dp
                    val byWidth = (maxWidth - gap * (MEM_COLS - 1)) / MEM_COLS
                    val byHeight = ((maxHeight - gap * (MEM_ROWS - 1)) / MEM_ROWS) / 1.2f
                    val cardW = minOf(byWidth, byHeight, 110.dp)
                    val emojiSize = with(LocalDensity.current) { (cardW * 0.52f).toSp() }
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (r in 0 until MEM_ROWS) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                for (c in 0 until MEM_COLS) {
                                    val i = r * MEM_COLS + c
                                    MemoryCard(
                                        face = faces[i],
                                        up = i in faceUp || owner[i] >= 0,
                                        ownerColor = when {
                                            owner[i] < 0 -> null
                                            solo -> Jux.Mint
                                            else -> PlayerColors[owner[i]]
                                        },
                                        emojiSize = emojiSize,
                                        modifier = Modifier.size(cardW, cardW * 1.2f),
                                        onClick = { flip(i) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showResult) {
            if (solo) {
                ResultOverlay(
                    title = if (newRecord) tr(R.string.new_record_cup) else tr(R.string.done_party),
                    color = if (newRecord) Jux.Sun else Jux.Mint,
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.moves_result, moves, formatTime(seconds), bestMoves, formatTime(bestTime)),
                )
            } else {
                val max = scores.max()
                val winners = scores.indices.filter { scores[it] == max }
                ResultOverlay(
                    title = winnersTitle(winners),
                    color = if (winners.size == 1) PlayerColors[winners[0]] else Jux.Sun,
                    onAgain = restart,
                    onExit = ctx.onExit,
                    sfx = ctx.sfx,
                    subtitle = tr(R.string.pairs_found),
                    scores = scoreEntries(scores),
                )
            }
        }
    }
}

@Composable
private fun MemoryCard(
    face: String,
    up: Boolean,
    ownerColor: Color?,
    emojiSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val rot by animateFloatAsState(if (up) 180f else 0f, tween(380), label = "flip")
    val matchedScale by animateFloatAsState(
        if (ownerColor != null) 1.06f else 1f, spring(dampingRatio = 0.35f, stiffness = 500f), label = "match",
    )
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .graphicsLayer {
                rotationY = rot
                cameraDistance = 14f * density
                scaleX = if (rot > 90f) matchedScale else 1f
                scaleY = if (rot > 90f) matchedScale else 1f
            }
            .bouncyClick(enabled = !up, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (rot <= 90f) {
            // back side
            Box(
                Modifier.fillMaxSize().clip(shape)
                    .background(Brush.linearGradient(listOf(Jux.Grape, Jux.Pink)))
                    .border(3.dp, Color.White.copy(alpha = 0.25f), shape),
                contentAlignment = Alignment.Center,
            ) {
                Text("❓", fontSize = emojiSize * 0.7f, modifier = Modifier.graphicsLayer { alpha = 0.85f })
            }
        } else {
            // front side; counter-rotate so the emoji isn't mirrored
            Box(
                Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.clip(shape)
                    .background(if (ownerColor != null) ownerColor.copy(alpha = 0.3f).compositeOverWhiteish() else Color(0xFFFFF7E6))
                    .border(if (ownerColor != null) 4.dp else 0.dp, ownerColor ?: Color.Transparent, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(face, fontSize = emojiSize)
            }
        }
    }
}

/** Light pastel version of a colour for matched cards. */
private fun Color.compositeOverWhiteish(): Color {
    val base = Color(0xFFFFF7E6)
    val a = alpha
    return Color(red * a + base.red * (1 - a), green * a + base.green * (1 - a), blue * a + base.blue * (1 - a), 1f)
}
