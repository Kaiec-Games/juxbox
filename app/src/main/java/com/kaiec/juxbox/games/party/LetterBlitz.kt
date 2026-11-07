package com.kaiec.juxbox.games.party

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

/** Letters weighted by how easy they are in German; C, Q, X, Y, J, V are left out. */
private const val LB_LETTERS =
    "AAAA" + "BBBB" + "DDD" + "EEE" + "FFFF" + "GGGG" + "HHHH" + "II" + "KKKK" + "LLL" + "MMMM" + "NN" +
        "OO" + "PPP" + "RRR" + "SSSSS" + "TTTT" + "U" + "WWW" + "Z"

internal val LetterCategories: List<String> = lineList(
    """
    Tier
    Stadt
    Land
    Vorname
    Beruf
    Essen
    Obst oder Gemüse
    Getränk
    Etwas im Kinderzimmer
    Etwas in der Küche
    Etwas im Badezimmer
    Kleidungsstück
    Sportart
    Körperteil
    Pflanze
    Fahrzeug
    Spielzeug
    Süßigkeit
    Etwas Rundes
    Etwas Grünes
    Etwas Rotes
    Etwas, das fliegt
    Etwas aus dem Supermarkt
    Märchenfigur
    Berühmte Person
    Film oder Serie
    Etwas in der Schultasche
    Zootier
    Werkzeug
    Hobby
    Eigenschaft (Adjektiv)
    Tätigkeit (Verb)
    Etwas im Garten
    Etwas am Strand
    Etwas aus Holz
    Etwas Kaltes
    Etwas Weiches
    Gefühl
    Möbelstück
    Etwas Süßes
    Etwas im Wald
    Fantasiefigur
    Elektrogerät
    Etwas im Kühlschrank
    Spiel
    Name für ein Haustier
    Etwas, das Geräusche macht
    Etwas im Weltall
    Ort in der Stadt
    Etwas auf dem Bauernhof
    Etwas für den Urlaub
    Etwas im Auto
    Etwas Ekliges
    Etwas, das man sammeln kann
    Etwas mit Rädern
    Wort mit drei Silben
    Etwas Gelbes
    Etwas im Klassenzimmer
    """
)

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
        do { l = LB_LETTERS.random() } while (l == letter)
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

    GameScreen("Buchstabenblitz", ctx.onExit) {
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
                        if (timerOn) "⏱ 10-Sekunden-Timer: an" else "⏱ 10-Sekunden-Timer: aus",
                        timerOn, { timerOn = !timerOn; ctx.sfx.play(Sound.TAP) }, color = Jux.Sun,
                    )
                    Text(
                        "$LB_CARDS Karten pro Spiel. Wer zuerst etwas Passendes ruft, bekommt die Karte!",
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
                            "Karte $card von $LB_CARDS", color = Jux.Muted,
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                        )
                        Pill("🏁 Ende", false, { ctx.sfx.play(Sound.TAP); phase = LbPhase.END })
                    }
                    Gap(6.dp)
                    Row(
                        Modifier.fillMaxWidth().scale(pop.value).clip(RoundedCornerShape(28.dp))
                            .background(Jux.Surface).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Kategorie", color = Jux.Muted, style = MaterialTheme.typography.labelMedium)
                            Text(
                                category, color = Color.White,
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 30.sp),
                            )
                            Gap(4.dp)
                            Text("mit dem Anfangsbuchstaben …", color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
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
                            if (timeUp) Text("⏰ Zeit um! Wer war noch schnell genug?", color = Jux.Coral, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Gap(4.dp)
                    }
                    Text(
                        "Wer hat zuerst etwas Passendes gerufen?", color = Jux.Sun,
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
                        "Keiner wusste was", { award(null) },
                        Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "😶",
                    )
                    Gap(12.dp)
                }
            }

            LbPhase.END -> PartyWinnerScreen(
                names, scores.toList(), "Pkt.", ctx.sfx, // number-neutral: PartyRanking has no singular form
                onAgain = { ctx.sfx.play(Sound.GO); startGame(names) },
                onExit = ctx.onExit,
            )
        }
    }
}
