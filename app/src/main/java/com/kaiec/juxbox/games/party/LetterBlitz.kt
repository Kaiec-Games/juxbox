package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerNamesSetup
import com.kaiec.juxbox.ui.bouncyClick
import com.kaiec.juxbox.ui.luminance
import com.kaiec.juxbox.ui.rememberTimerProgress
import kotlinx.coroutines.delay

private enum class LbPhase { SETUP, PLAY, END }

private const val LB_CARDS = 15
private const val LB_SECONDS = 10

@Composable
fun LetterBlitzGame(ctx: GameContext) {
    var phase by remember { mutableStateOf(LbPhase.SETUP) }
    var names by remember { mutableStateOf(listOf<String>()) }
    val scores = remember { mutableStateListOf<Int>() }
    var timerOn by remember { mutableStateOf(ctx.prefs.getInt("letters_timer", 1) == 1) }
    var card by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf(' ') } // ' ' = none yet, so 'A' can be the first letter
    var timeUp by remember { mutableStateOf(false) }
    val deck = remember { ShuffleDeck(LetterCategories) }

    fun dealCard() {
        category = deck.next()
        var l: Char
        do { l = LetterPool.random() } while (l == letter)
        letter = l
        timeUp = false
        card++
        ctx.sfx.play(Sound.FLIP)
    }

    fun startGame(n: List<String>) {
        names = n
        scores.clear()
        scores.addAll(List(n.size) { 0 })
        card = 0
        dealCard()
        phase = LbPhase.PLAY
    }

    fun award(i: Int?) {
        if (i != null) {
            scores[i] = scores[i] + 1
            ctx.sfx.play(Sound.GOOD)
            ctx.sfx.buzz(50)
        } else {
            ctx.sfx.play(Sound.BAD)
        }
        if (card >= LB_CARDS) phase = LbPhase.END else dealCard()
    }

    GameScreen(tr(R.string.g_letters), ctx.onExit) {
        when (phase) {
            LbPhase.SETUP -> PlayerNamesSetup(
                ctx.prefs, min = 2, max = 12,
                onStart = {
                    ctx.prefs.putInt("letters_timer", if (timerOn) 1 else 0)
                    ctx.sfx.play(Sound.GO)
                    startGame(it)
                },
                extra = {
                    Gap(10.dp)
                    Pill(
                        if (timerOn) tr(R.string.timer_on) else tr(R.string.timer_off),
                        timerOn, { timerOn = !timerOn; ctx.sfx.play(Sound.TAP) }, color = Jux.Sun,
                    )
                    Text(
                        tr(R.string.letters_intro, LB_CARDS),
                        color = Jux.Faint, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                },
            )

            LbPhase.PLAY -> {
                val pop = remember(card) { Animatable(0.5f) }
                LaunchedEffect(card) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 350f)) }
                if (timerOn) {
                    LaunchedEffect(card) {
                        for (s in LB_SECONDS downTo 1) {
                            if (s <= 3) ctx.sfx.play(Sound.TICK)
                            delay(1000)
                        }
                        timeUp = true
                        ctx.sfx.play(Sound.BEEP)
                        ctx.sfx.buzz(300)
                    }
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr(R.string.card_of, card, LB_CARDS), color = Jux.Muted,
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                        )
                        Pill(tr(R.string.end_flag), false, { ctx.sfx.play(Sound.TAP); phase = LbPhase.END })
                    }
                    Gap(6.dp)
                    Row(
                        Modifier.fillMaxWidth().scale(pop.value).clip(RoundedCornerShape(28.dp))
                            .background(Jux.Surface).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr(R.string.category), color = Jux.Muted, style = MaterialTheme.typography.labelMedium)
                            Text(
                                category, color = Color.White,
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                            )
                            Gap(4.dp)
                            Text(tr(R.string.starting_with), color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.size(104.dp).clip(CircleShape).background(Jux.Sun),
                            contentAlignment = Alignment.Center,
                        ) { BigLabel("$letter", color = Jux.Bg, size = 66) }
                    }
                    Gap(8.dp)
                    if (timerOn) {
                        val p = rememberTimerProgress(card, LB_SECONDS * 1000)
                        PartyTimerBar(p, color = Jux.Sun)
                        Box(Modifier.fillMaxWidth().height(24.dp), contentAlignment = Alignment.Center) {
                            if (timeUp) Text(tr(R.string.time_up_who), color = Jux.Coral, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Gap(4.dp)
                    }
                    Text(
                        tr(R.string.who_was_first), color = Jux.Sun,
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Gap(8.dp)
                    LazyVerticalGrid(
                        GridCells.Fixed(2), Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(names.indices.toList()) { i ->
                            val c = PlayerColors[i]
                            val fg = if (c.luminance() > 0.55f) Jux.Bg else Color.White
                            Row(
                                Modifier.fillMaxWidth().height(58.dp).bouncyClick { award(i) }
                                    .clip(RoundedCornerShape(20.dp)).background(c).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    names[i], color = fg, style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                                )
                                Box(
                                    Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.2f))
                                        .padding(horizontal = 9.dp, vertical = 2.dp),
                                ) { Text("${scores.getOrElse(i) { 0 }}", color = fg, style = MaterialTheme.typography.titleMedium) }
                            }
                        }
                    }
                    Gap(8.dp)
                    ChunkyButton(
                        tr(R.string.nobody_knew), { award(null) },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "😶",
                    )
                    Gap(12.dp)
                }
            }

            LbPhase.END -> PartyWinnerScreen(
                names, scores.toList(), tr(R.string.pts), ctx.sfx, // number-neutral: PartyRanking has no singular form
                onAgain = { ctx.sfx.play(Sound.GO); startGame(names) },
                onExit = ctx.onExit,
            )
        }
    }
}
