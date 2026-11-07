package com.kaiec.juxbox.games.party

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Confetti
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PassScreen
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerNamesSetup
import kotlinx.coroutines.delay

private enum class ImpPhase { SETUP, PASS, SHOW, DISCUSS, RESOLVE }

/** Sensible upper limit of impostors for a group size. */
private fun maxImpostors(players: Int) = when {
    players >= 8 -> 3
    players >= 5 -> 2
    else -> 1
}

@Composable
fun ImposterGame(ctx: GameContext) {
    val prefs = ctx.prefs
    var phase by remember { mutableStateOf(ImpPhase.SETUP) }
    var names by remember { mutableStateOf(listOf<String>()) }
    var impCount by remember { mutableIntStateOf(prefs.getInt("imp_count", 1).coerceIn(1, 3)) }
    var category by remember { mutableStateOf(prefs.getString("imp_cat", IMP_ALL) ?: IMP_ALL) }
    var hint by remember { mutableStateOf(prefs.getInt("imp_hint", 1) == 1) }

    var word by remember { mutableStateOf("") }
    var wordCat by remember { mutableStateOf("") }
    var impostors by remember { mutableStateOf(setOf<Int>()) }
    var current by remember { mutableIntStateOf(0) }
    var starter by remember { mutableIntStateOf(0) }
    var round by remember { mutableIntStateOf(0) }
    val decks = remember { HashMap<String, ShuffleDeck<Pair<String, String>>>() }

    fun newRound() {
        val deck = decks.getOrPut(category) {
            val cats = ImposterCategories.filter { category == IMP_ALL || it.name == category }
                .ifEmpty { ImposterCategories }
            ShuffleDeck(cats.flatMap { c -> c.words.map { c.name to it } })
        }
        val (c, w) = deck.next()
        wordCat = c
        word = w
        val n = impCount.coerceAtMost(maxImpostors(names.size))
        impostors = names.indices.shuffled().take(n).toSet()
        // The impostor shouldn't have to open the round without any clue.
        starter = (names.indices - impostors).randomOrNull() ?: names.indices.random()
        current = 0
        round++
        phase = ImpPhase.PASS
    }

    GameScreen("Imposter", ctx.onExit) {
        when (phase) {
            ImpPhase.SETUP -> PlayerNamesSetup(
                ctx.prefs, min = 3, max = 20,
                onStart = {
                    names = it
                    prefs.putInt("imp_count", impCount)
                    prefs.putString("imp_cat", category)
                    prefs.putInt("imp_hint", if (hint) 1 else 0)
                    ctx.sfx.play(Sound.GO)
                    newRound()
                },
                extra = { count ->
                    ImposterOptions(
                        count, impCount, { impCount = it; ctx.sfx.play(Sound.TAP) },
                        category, { category = it; ctx.sfx.play(Sound.TAP) },
                        hint, { hint = !hint; ctx.sfx.play(Sound.TAP) },
                    )
                },
            )

            ImpPhase.PASS -> PassScreen(
                names[current], PlayerColors[current],
                onReady = { ctx.sfx.play(Sound.POP); phase = ImpPhase.SHOW },
                hint = "Spieler ${current + 1} von ${names.size} – gib das Handy an",
            )

            ImpPhase.SHOW -> ImposterRevealCard(
                key = round * 100 + current,
                name = names[current],
                color = PlayerColors[current],
                isImpostor = current in impostors,
                word = word,
                hintCategory = if (hint) wordCat else null,
                isLast = current == names.size - 1,
                ctx = ctx,
                onNext = {
                    ctx.sfx.play(Sound.TAP)
                    if (current < names.size - 1) {
                        current++
                        phase = ImpPhase.PASS
                    } else {
                        ctx.sfx.play(Sound.GO)
                        phase = ImpPhase.DISCUSS
                    }
                },
            )

            ImpPhase.DISCUSS -> ImposterDiscussion(
                ctx, names[starter], PlayerColors[starter], round,
                onResolve = { phase = ImpPhase.RESOLVE },
            )

            ImpPhase.RESOLVE -> ImposterResolution(
                ctx, names, impostors.sorted(), word, wordCat,
                onAgain = { ctx.sfx.play(Sound.GO); newRound() },
                onSetup = { phase = ImpPhase.SETUP },
            )
        }
    }
}

@Composable
private fun ColumnScope.ImposterOptions(
    count: Int,
    impCount: Int,
    onImpCount: (Int) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    hint: Boolean,
    onHint: () -> Unit,
) {
    val maxImp = maxImpostors(count)
    Gap(10.dp)
    PartyLabel("🕵️ Anzahl Imposter")
    Gap(4.dp)
    PartyPillRow(
        listOf(1, 2, 3), impCount.coerceAtMost(maxImp), { "$it" }, onImpCount,
        color = Jux.Coral, enabled = { it <= maxImp },
    )
    if (maxImp < 3) {
        Text(
            if (maxImp == 1) "2 Imposter ab 5 Spielern, 3 ab 8" else "3 Imposter ab 8 Spielern",
            color = Jux.Faint, style = MaterialTheme.typography.bodySmall,
        )
    }
    Gap(8.dp)
    PartyLabel("📚 Kategorie")
    Gap(4.dp)
    val cats = listOf(IMP_ALL) + ImposterCategories.map { it.name }
    PartyPillRow(
        cats, category,
        { c -> if (c == IMP_ALL) "🎲 Alle" else ImposterCategories.first { it.name == c }.emoji + " " + c },
        onCategory, color = Jux.Sky,
    )
    Gap(8.dp)
    Pill(
        if (hint) "💡 Imposter bekommt Hinweis: an" else "💡 Imposter bekommt Hinweis: aus",
        hint, onHint, color = Jux.Sun,
    )
}

@Composable
private fun ImposterRevealCard(
    key: Int,
    name: String,
    color: Color,
    isImpostor: Boolean,
    word: String,
    hintCategory: String?,
    isLast: Boolean,
    ctx: GameContext,
    onNext: () -> Unit,
) {
    var pressed by remember(key) { mutableStateOf(false) }
    var seen by remember(key) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 1.03f else 1f, spring(dampingRatio = 0.5f), label = "card")
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Gap(8.dp)
        BigLabel(name, color = color, size = 40)
        Text(
            "Halte die Karte gedrückt – aber pass auf, dass niemand mitschaut! 👀",
            color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        Gap(16.dp)
        val cardColor = when {
            !pressed -> Jux.Surface2
            // Same colour for everyone – otherwise onlookers could spot the impostor by colour alone.
            else -> Jux.Sky
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).scale(scale)
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(listOf(cardColor, cardColor.copy(alpha = 0.75f))))
                .border(3.dp, if (pressed) Color.White.copy(alpha = 0.6f) else Jux.Surface3, RoundedCornerShape(32.dp))
                .pointerInput(key) {
                    detectTapGestures(onPress = {
                        pressed = true
                        val t0 = SystemClock.uptimeMillis()
                        ctx.sfx.play(Sound.FLIP)
                        ctx.sfx.buzz(25)
                        tryAwaitRelease()
                        pressed = false
                        // a split-second tap barely renders the card – only count a real look
                        if (SystemClock.uptimeMillis() - t0 >= 400) seen = true
                    })
                }
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!pressed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🤫", fontSize = 72.sp)
                    Gap(10.dp)
                    BigLabel("Gedrückt halten", color = Color.White, size = 30)
                    Gap(6.dp)
                    Text(
                        if (seen) "Nochmal anschauen? Einfach wieder drücken." else "Dann siehst du dein geheimes Wort.",
                        color = Jux.Muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    )
                }
            } else if (isImpostor) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🕵️", fontSize = 72.sp)
                    Gap(8.dp)
                    BigLabel("Du bist der Imposter 🤫", color = Color.White, size = 34)
                    Gap(12.dp)
                    if (hintCategory != null) {
                        Text("Hinweis – Kategorie:", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleMedium)
                        BigLabel(hintCategory, color = Jux.Sun, size = 30)
                        Gap(8.dp)
                    }
                    Text(
                        "Tu so, als ob du das Wort kennst!",
                        color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Dein geheimes Wort:", color = Jux.Bg, style = MaterialTheme.typography.titleMedium)
                    Gap(10.dp)
                    BigLabel(word, color = Jux.Bg, size = if (word.length > 12) 34 else 46)
                    Gap(12.dp)
                    Text(
                        "Nicht verraten! 🤐", color = Jux.Bg.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Gap(16.dp)
        ChunkyButton(
            if (isLast) "Alle bereit – los geht's!" else "Weiter",
            onNext, Modifier.fillMaxWidth(), color = if (isLast) Jux.Mint else Jux.Sun,
            emoji = if (isLast) "🎤" else "👉", enabled = seen && !pressed,
        )
        Gap(16.dp)
    }
}

@Composable
private fun ImposterDiscussion(
    ctx: GameContext,
    starterName: String,
    starterColor: Color,
    round: Int,
    onResolve: () -> Unit,
) {
    val pop = remember(round) { Animatable(0.4f) }
    LaunchedEffect(round) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Gap(12.dp)
        Text("🎤", fontSize = 64.sp, modifier = Modifier.scale(pop.value))
        BigLabel(starterName, Modifier.scale(pop.value), starterColor, 44)
        BigLabel("fängt an!", color = Jux.Sun, size = 30)
        Gap(14.dp)
        com.kaiec.juxbox.ui.Card(Modifier.fillMaxWidth()) {
            Text(
                "Reihum sagt jeder ein Wort, das zum geheimen Wort passt – aber nicht zu offensichtlich! " +
                    "Der Imposter muss gut bluffen. 😏",
                style = MaterialTheme.typography.bodyLarge, color = Color.White,
            )
            Gap(8.dp)
            Text(
                "Noch unsicher? Macht einfach noch eine Runde. Zum Abstimmen zählt ihr bis 3 – und alle zeigen gleichzeitig auf ihren Verdächtigen! 👉",
                style = MaterialTheme.typography.bodyMedium, color = Jux.Muted,
            )
        }
        Gap(24.dp)
        ChunkyButton(
            "Abgestimmt – auflösen!", { ctx.sfx.play(Sound.TAP); onResolve() },
            Modifier.fillMaxWidth(), color = Jux.Coral, emoji = "🗳",
        )
        Gap(16.dp)
    }
}

private enum class ResStep { DRUM, WHO, LAST_CHANCE, WORD_CHECK, END }

/**
 * Resolution in the order the rules need it: first only who the impostor was, then – if caught –
 * the impostor gets one last guess at the word before the word is revealed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImposterResolution(
    ctx: GameContext,
    names: List<String>,
    impostors: List<Int>,
    word: String,
    wordCat: String,
    onAgain: () -> Unit,
    onSetup: () -> Unit,
) {
    var step by remember { mutableStateOf(ResStep.DRUM) }
    var impostorWins by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    val pop = remember { Animatable(0.2f) }
    val many = impostors.size > 1
    val who = impostors.joinToString(" & ") { names[it] }

    LaunchedEffect(Unit) {
        repeat(8) {
            ctx.sfx.play(Sound.TICK, 0.9f, 0.8f + it * 0.05f)
            ctx.sfx.buzz(10)
            delay(140)
        }
        step = ResStep.WHO
        ctx.sfx.play(Sound.POP)
        ctx.sfx.buzz(150)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
    }

    fun finish(impWins: Boolean, why: String) {
        impostorWins = impWins
        reason = why
        step = ResStep.END
        ctx.sfx.play(Sound.WIN)
        ctx.sfx.buzz(150)
    }

    Box(Modifier.fillMaxSize()) {
        if (step == ResStep.END) Confetti()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Gap(12.dp)
            if (step == ResStep.DRUM) {
                Gap(120.dp)
                Text("🥁", fontSize = 90.sp)
                BigLabel("Trommelwirbel …", color = Jux.Sun, size = 34)
                return@Column
            }

            if (step == ResStep.END) {
                Text(if (impostorWins) "🕵️" else "🎉", fontSize = 72.sp)
                BigLabel(
                    if (impostorWins) (if (many) "Die Imposter gewinnen!" else "Der Imposter gewinnt!") else "Ihr habt gewonnen!",
                    color = if (impostorWins) Jux.Coral else Jux.Mint, size = 38,
                )
                Text(reason, color = Jux.Muted, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Gap(16.dp)
            }

            Text(
                if (many) "Die Imposter waren …" else "Der Imposter war …",
                color = Jux.Muted, style = MaterialTheme.typography.titleLarge,
            )
            Gap(8.dp)
            FlowRow(
                Modifier.fillMaxWidth().scale(pop.value),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (i in impostors) {
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(PlayerColors[i])
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) { BigLabel("🕵️ " + names[i], color = Color.White, size = 30) }
                }
            }
            Gap(24.dp)

            when (step) {
                ResStep.WHO -> {
                    BigLabel(if (many) "Habt ihr die Imposter erwischt?" else "Habt ihr den Imposter erwischt?", color = Color.White, size = 28)
                    Text(
                        "Haben die meisten auf den Imposter gezeigt?",
                        color = Jux.Muted, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    )
                    Gap(16.dp)
                    ChunkyButton("Ja, erwischt!", {
                        ctx.sfx.play(Sound.GOOD); step = ResStep.LAST_CHANCE
                    }, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "🎯")
                    Gap(6.dp)
                    ChunkyButton("Nein, entwischt", {
                        finish(true, if (many) "Ihr habt die Imposter nicht erwischt." else "Ihr habt den Imposter nicht erwischt.")
                    }, Modifier.fillMaxWidth(), color = Jux.Coral, emoji = "🙈")
                }
                ResStep.LAST_CHANCE -> {
                    com.kaiec.juxbox.ui.Card(Modifier.fillMaxWidth(), color = Jux.Surface2) {
                        Text("⏳ Letzte Chance!", color = Jux.Sun, style = MaterialTheme.typography.titleLarge)
                        Gap(6.dp)
                        Text(
                            "$who, welches Wort ist es? Sag es laut! Wenn du richtig rätst, " +
                                (if (many) "gewinnt ihr Imposter " else "gewinnst du ") + "trotzdem.",
                            style = MaterialTheme.typography.bodyLarge, color = Color.White,
                        )
                    }
                    Gap(16.dp)
                    ChunkyButton("Gesagt – Wort aufdecken", {
                        ctx.sfx.play(Sound.FLIP); step = ResStep.WORD_CHECK
                    }, Modifier.fillMaxWidth(), color = Jux.Sun, emoji = "👀")
                }
                ResStep.WORD_CHECK, ResStep.END -> {
                    Text("Das geheime Wort war:", color = Jux.Muted, style = MaterialTheme.typography.titleLarge)
                    Gap(4.dp)
                    BigLabel(word, Modifier.scale(pop.value), Jux.Sun, if (word.length > 12) 40 else 52)
                    Text("($wordCat)", color = Jux.Faint, style = MaterialTheme.typography.titleMedium)
                    Gap(16.dp)
                    if (step == ResStep.WORD_CHECK) {
                        BigLabel("Richtig geraten?", color = Color.White, size = 28)
                        Gap(12.dp)
                        ChunkyButton("Ja, richtig", {
                            finish(true, "$who hat das Wort erraten.")
                        }, Modifier.fillMaxWidth(), color = Jux.Coral, emoji = "😱")
                        Gap(6.dp)
                        ChunkyButton("Nein, falsch", {
                            finish(false, "Imposter erwischt und das Wort war falsch.")
                        }, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "🎉")
                    } else {
                        ChunkyButton("Nochmal (neues Wort)", onAgain, Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "🔁")
                        Gap(6.dp)
                        ChunkyButton("Spieler & Optionen", onSetup, Modifier.fillMaxWidth(), color = Jux.Sky, emoji = "👥")
                        Gap(6.dp)
                        ChunkyButton("Beenden", ctx.onExit, Modifier.fillMaxWidth(), color = Jux.Surface3, emoji = "🏠")
                    }
                }
                ResStep.DRUM -> {}
            }
            Gap(16.dp)
        }
    }
}
