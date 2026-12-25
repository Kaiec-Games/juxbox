package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.bouncyClick

private val NeverColors = listOf(Jux.Mint, Jux.Sky, Jux.Pink, Jux.Sun, Jux.Orange, Jux.Grape, Jux.Coral)

@Composable
fun NeverHaveGame(ctx: GameContext) {
    var teens by remember { mutableStateOf(ctx.prefs.getInt("never_level", 0) == 1) }
    val decks = remember { mapOf(false to ShuffleDeck(NeverKids), true to ShuffleDeck(NeverTeens)) }
    val history = remember { mutableStateListOf(decks.getValue(teens).next()) }
    var idx by remember { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }

    fun next() {
        if (idx < history.lastIndex) idx++ else {
            history.add(decks.getValue(teens).next())
            idx = history.lastIndex
        }
        forward = true
        ctx.sfx.play(Sound.FLIP)
        ctx.sfx.buzz(15)
    }

    fun back() {
        if (idx > 0) {
            idx--
            forward = false
            ctx.sfx.play(Sound.FLIP, 0.8f, 0.8f)
        }
    }

    fun setLevel(t: Boolean) {
        if (t == teens) return
        teens = t
        ctx.prefs.putInt("never_level", if (t) 1 else 0)
        history.clear()
        history.add(decks.getValue(t).next())
        idx = 0
        forward = true
    }

    GameScreen(tr(R.string.g_neverhave), ctx.onExit) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PartyPillRow(
                listOf(false, true), teens, { if (it) tr(R.string.teens) else tr(R.string.kids) },
                { setLevel(it); ctx.sfx.play(Sound.TAP) }, color = Jux.Mint,
            )
            Gap(10.dp)
            Text(
                tr(R.string.never_question),
                color = Jux.Sun, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            )
            Gap(10.dp)
            AnimatedContent(
                targetState = idx,
                transitionSpec = {
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(tween(260)) { it * dir } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(260)) { -it * dir } + fadeOut(tween(200)))
                },
                modifier = Modifier.fillMaxWidth().weight(1f),
                label = "card",
            ) { i ->
                val text = history.getOrNull(i) ?: ""
                val color = NeverColors[(i.coerceAtLeast(0)) % NeverColors.size]
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(32.dp))
                        .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.6f))))
                        .pointerInput(Unit) {
                            var dx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dx = 0f },
                                onDragEnd = {
                                    if (dx < -60f) next() else if (dx > 60f) back()
                                },
                            ) { _, amount -> dx += amount }
                        }
                        .bouncyClick { next() }
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🙋", fontSize = 56.sp)
                        Gap(14.dp)
                        Text(
                            text, color = Jux.Bg, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, lineHeight = 36.sp),
                        )
                    }
                    Text(
                        tr(R.string.card_x, i + 1), color = Jux.Bg.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
            Gap(8.dp)
            Text(
                tr(R.string.never_hint),
                color = Jux.Faint, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            )
            Gap(10.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton(
                    tr(R.string.back_small), ::back, Modifier.weight(1f), color = Jux.Surface3, emoji = "⬅️", enabled = idx > 0,
                )
                ChunkyButton(tr(R.string.next), ::next, Modifier.weight(1.4f), color = Jux.Mint, emoji = "👉")
            }
            Gap(16.dp)
        }
    }
}
