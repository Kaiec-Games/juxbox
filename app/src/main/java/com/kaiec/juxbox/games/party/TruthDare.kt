package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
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
import kotlin.random.Random

private enum class TdPhase { SETUP, CHOOSE, CARD }

private val TruthColor = Jux.Sky
private val DareColor = Jux.Coral

@Composable
fun TruthDareGame(ctx: GameContext) {
    var phase by remember { mutableStateOf(TdPhase.SETUP) }
    var names by remember { mutableStateOf(listOf<String>()) }
    var teens by remember { mutableStateOf(ctx.prefs.getInt("td_level", 0) == 1) }
    var player by remember { mutableIntStateOf(0) }
    var isTruth by remember { mutableStateOf(true) }
    var text by remember { mutableStateOf("") }
    var cardKey by remember { mutableIntStateOf(0) }
    val decks = remember {
        mapOf(
            "tk" to ShuffleDeck(TruthKids), "dk" to ShuffleDeck(DareKids),
            "tt" to ShuffleDeck(TruthTeens), "dt" to ShuffleDeck(DareTeens),
        )
    }

    fun draw(truth: Boolean) {
        isTruth = truth
        text = decks.getValue((if (truth) "t" else "d") + (if (teens) "t" else "k")).next()
        cardKey++
        phase = TdPhase.CARD
        ctx.sfx.play(Sound.FLIP)
        ctx.sfx.buzz(30)
    }

    GameScreen(tr(R.string.g_truthdare), ctx.onExit) {
        when (phase) {
            TdPhase.SETUP -> PlayerNamesSetup(
                ctx.prefs, min = 2, max = 16,
                onStart = {
                    names = it
                    if (player >= it.size) player = 0
                    ctx.prefs.putInt("td_level", if (teens) 1 else 0)
                    ctx.sfx.play(Sound.GO)
                    phase = TdPhase.CHOOSE
                },
                extra = {
                    Gap(10.dp)
                    PartyLabel(tr(R.string.age_group))
                    Gap(4.dp)
                    PartyPillRow(
                        listOf(false, true), teens, { if (it) tr(R.string.teens_age) else tr(R.string.kids_age) },
                        { teens = it; ctx.sfx.play(Sound.TAP) }, color = Jux.Grape,
                    )
                },
            )

            TdPhase.CHOOSE -> {
                val pop = remember(player, names) { Animatable(0.4f) }
                LaunchedEffect(player, names) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Gap(16.dp)
                    BigLabel(names[player], Modifier.scale(pop.value), PlayerColors[player], 48)
                    Text(tr(R.string.td_choose), color = Jux.Muted, style = MaterialTheme.typography.titleLarge)
                    Gap(20.dp)
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TdChoice(tr(R.string.truth), "😇", TruthColor, Modifier.weight(1f)) { draw(true) }
                        TdChoice(tr(R.string.dare), "😈", DareColor, Modifier.weight(1f)) { draw(false) }
                    }
                    Gap(14.dp)
                    ChunkyButton(
                        tr(R.string.random), { draw(Random.nextBoolean()) },
                        Modifier.fillMaxWidth(), color = Jux.Grape, emoji = "🎲",
                    )
                    Gap(10.dp)
                    Pill(
                        if (teens) tr(R.string.td_setup_teens) else tr(R.string.td_setup_kids), false,
                        { ctx.sfx.play(Sound.TAP); phase = TdPhase.SETUP },
                    )
                    Gap(16.dp)
                }
            }

            TdPhase.CARD -> {
                val rot = remember(cardKey) { Animatable(-90f) }
                LaunchedEffect(cardKey) { rot.animateTo(0f, tween(450)) }
                val color = if (isTruth) TruthColor else DareColor
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Gap(8.dp)
                    Text(names[player], color = PlayerColors[player], style = MaterialTheme.typography.headlineSmall)
                    Gap(10.dp)
                    Column(
                        Modifier.fillMaxWidth().weight(1f)
                            .graphicsLayer {
                                rotationY = rot.value
                                cameraDistance = 14f * density
                            }
                            .clip(RoundedCornerShape(32.dp))
                            .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.7f))))
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(if (isTruth) "😇" else "😈", fontSize = 64.sp)
                        BigLabel(if (isTruth) tr(R.string.truth) else tr(R.string.dare), color = Color.White, size = 38)
                        Gap(18.dp)
                        Text(
                            text, color = if (isTruth) Jux.Bg else Color.White, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 34.sp),
                        )
                    }
                    Gap(14.dp)
                    ChunkyButton(
                        if (isTruth) tr(R.string.answered_next) else tr(R.string.done_next), {
                            player = (player + 1) % names.size
                            ctx.sfx.play(Sound.GOOD)
                            phase = TdPhase.CHOOSE
                        },
                        Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "✅",
                    )
                    Gap(6.dp)
                    ChunkyButton(
                        tr(R.string.other_card), { draw(isTruth) },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🔄",
                    )
                    Gap(16.dp)
                }
            }
        }
    }
}

@Composable
private fun TdChoice(label: String, emoji: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxSize().bouncyClick(onClick = onClick)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.65f)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 72.sp)
            Gap(8.dp)
            BigLabel(label, color = Color.White, size = 28)
        }
    }
}
