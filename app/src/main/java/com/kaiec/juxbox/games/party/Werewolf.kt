package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import android.speech.tts.TextToSpeech
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.core.Prefs
import com.kaiec.juxbox.core.Sound
import com.kaiec.juxbox.ui.BigLabel
import com.kaiec.juxbox.ui.Card
import com.kaiec.juxbox.ui.ChunkyButton
import com.kaiec.juxbox.ui.Gap
import com.kaiec.juxbox.ui.GameScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.PassScreen
import com.kaiec.juxbox.ui.Pill
import com.kaiec.juxbox.ui.PlayerColors
import com.kaiec.juxbox.ui.PlayerNamesSetup
import com.kaiec.juxbox.ui.ResultOverlay
import com.kaiec.juxbox.ui.RoundButton
import com.kaiec.juxbox.ui.bouncyClick
import com.kaiec.juxbox.core.appLang
import java.util.Locale

private enum class Role(@StringRes private val titleId: Int, val emoji: String, @StringRes private val descId: Int, val wolf: Boolean = false) {
    VILLAGER(R.string.role_villager, "🧑‍🌾", R.string.role_villager_desc),
    WOLF(R.string.g_werewolf, "🐺", R.string.role_wolf_desc, wolf = true),
    SEER(R.string.role_seer, "🔮", R.string.role_seer_desc),
    WITCH(R.string.role_witch, "🧙", R.string.role_witch_desc),
    HUNTER(R.string.role_hunter, "🏹", R.string.role_hunter_desc);

    val title get() = tr(titleId)
    val desc get() = tr(descId)
}

private fun defaultWolves(n: Int) = when { n >= 12 -> 3; n >= 8 -> 2; else -> 1 }

private enum class Step {
    SETUP, REVEAL_PASS, REVEAL_CARD, HANDOVER,
    NIGHT_START, WOLVES, SEER, SEER_RESULT, WITCH_HEAL, WITCH_POISON,
    MORNING, HUNTER, HUNTER_RESULT, DAY_VOTE, DAY_RESULT, OVER,
}

private class WolfGame(prefs: Prefs) {
    var step by mutableStateOf(Step.SETUP)
    var names: List<String> = emptyList()
    var roles: List<Role> = emptyList()
    val alive = mutableStateListOf<Boolean>()
    var revealIndex by mutableIntStateOf(0)
    var round by mutableIntStateOf(1)

    var wolfTarget: Int? = null
    var seerTarget: Int? = null
    var healed = false
    var poisonTarget: Int? = null
    var healUsed = false
    var poisonUsed = false
    var deaths: List<Int> = emptyList()      // who died in the last morning / vote
    var hunterResume = Step.DAY_VOTE
    var winnerWolves: Boolean? = null

    // settings; 0 wolves = as many as suit the group
    var wolves by prefs.intChoice("werewolf_wolves", 0)
    var useSeer by prefs.flagChoice("werewolf_seer", true)
    var useWitch by prefs.flagChoice("werewolf_witch", true)
    var useHunter by prefs.flagChoice("werewolf_hunter", false)

    fun isAlive(i: Int) = alive.getOrElse(i) { false }
    fun aliveWith(r: Role) = roles.indices.any { roles[it] == r && isAlive(it) }

    fun start(players: List<String>) {
        names = players
        val n = players.size
        val w = (if (wolves == 0) defaultWolves(n) else wolves).coerceIn(1, maxOf(1, n / 3))
        val list = ArrayList<Role>()
        repeat(w) { list += Role.WOLF }
        if (useSeer) list += Role.SEER
        if (useWitch) list += Role.WITCH
        if (useHunter) list += Role.HUNTER
        while (list.size < n) list += Role.VILLAGER
        roles = list.take(n).shuffled()
        alive.clear(); repeat(n) { alive += true }
        revealIndex = 0; round = 1
        healUsed = false; poisonUsed = false; winnerWolves = null
        step = Step.REVEAL_PASS
    }

    fun kill(i: Int) { if (i in alive.indices) alive[i] = false }

    fun checkWin(): Boolean {
        val wolvesAlive = roles.indices.count { roles[it].wolf && isAlive(it) }
        val othersAlive = roles.indices.count { !roles[it].wolf && isAlive(it) }
        winnerWolves = when {
            wolvesAlive == 0 -> false
            wolvesAlive >= othersAlive -> true
            else -> null
        }
        return winnerWolves != null
    }

    /** Continues after a death; detours via the hunter if he just died. */
    fun afterDeaths(next: Step) {
        val hunterDied = deaths.any { roles[it] == Role.HUNTER }
        when {
            hunterDied -> { hunterResume = next; step = Step.HUNTER } // the hunter always gets his shot first
            checkWin() -> step = Step.OVER
            else -> step = next
        }
    }

    fun nextNightStep(after: Step) {
        step = when (after) {
            Step.NIGHT_START -> Step.WOLVES
            Step.WOLVES -> if (aliveWith(Role.SEER)) Step.SEER else nextAfterSeer()
            Step.SEER_RESULT -> nextAfterSeer()
            Step.WITCH_HEAL -> if (!poisonUsed) Step.WITCH_POISON else Step.MORNING
            else -> Step.MORNING
        }
        if (step == Step.MORNING) resolveNight()
    }

    private fun nextAfterSeer(): Step = when {
        !aliveWith(Role.WITCH) -> Step.MORNING
        !healUsed && wolfTarget != null -> Step.WITCH_HEAL
        !poisonUsed -> Step.WITCH_POISON
        else -> Step.MORNING
    }

    private fun resolveNight() {
        val d = ArrayList<Int>()
        wolfTarget?.let { if (!healed) d += it }
        poisonTarget?.let { if (it !in d) d += it }
        d.forEach(::kill)
        deaths = d
    }

    fun beginNight() {
        wolfTarget = null; seerTarget = null; healed = false; poisonTarget = null
        step = Step.NIGHT_START
    }
}

/** Werwolf with the phone as the game master's assistant: deals roles and guides through every night and day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WerewolfGame(ctx: GameContext) {
    val g = remember { WolfGame(ctx.prefs) }
    var speak by remember { ctx.prefs.flagChoice("werewolf_tts", true) }
    var showRoles by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val tts = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.forLanguageTag(appLang)
                tts[0] = engine
            }
        }
        onDispose { engine?.stop(); engine?.shutdown() }
    }

    // after a "close your eyes" line the next narration is queued instead of cutting it off
    val queueNext = remember { booleanArrayOf(false) }
    fun say(text: String, keep: Boolean = false) {
        if (!speak) return
        val clean = text.filter { !Character.isSurrogate(it) && Character.getType(it) != Character.OTHER_SYMBOL.toInt() && it != '‍' && it != '️' }
        val mode = if (queueNext[0]) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
        queueNext[0] = keep
        tts[0]?.speak(clean, mode, null, "wolf")
    }

    GameScreen(
        tr(R.string.g_werewolf), ctx.onExit,
        background = Brush.verticalGradient(listOf(Color(0xFF0D0A26), Color(0xFF1E1650))),
        actions = {
            if (g.step >= Step.HANDOVER && g.step != Step.OVER) {
                RoundButton(Icons.Rounded.Groups, { showRoles = !showRoles }, color = if (showRoles) Jux.Grape else Jux.Surface2, contentDescription = tr(R.string.overview))
                Spacer(Modifier.width(8.dp))
                RoundButton(
                    if (speak) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    { speak = !speak; if (!speak) { tts[0]?.stop(); queueNext[0] = false } },
                    contentDescription = tr(R.string.read_aloud),
                )
            }
        },
    ) {
        if (showRoles && g.step >= Step.HANDOVER) {
            Overview(g)
            return@GameScreen
        }
        AnimatedContent(g.step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "step") { step ->
            Box(Modifier.fillMaxSize()) {
                when (step) {
                    Step.SETUP -> PlayerNamesSetup(ctx.prefs, min = 5, max = 20, onStart = { g.start(it) }, startLabel = tr(R.string.deal_roles)) { n ->
                        val maxW = maxOf(1, n / 3)
                        val shownW = (if (g.wolves == 0) defaultWolves(n) else g.wolves).coerceAtMost(maxW)
                        Gap(10.dp)
                        Text(tr(R.string.wolves_e), style = MaterialTheme.typography.titleMedium, color = Jux.Coral)
                        Gap(6.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (w in 1..4) if (w <= maxW || w == 1) Pill("$w", shownW == w, { g.wolves = w }, color = Jux.Coral)
                        }
                        Gap(8.dp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(tr(R.string.seer_e), g.useSeer, { g.useSeer = !g.useSeer }, color = Jux.Grape)
                            Pill(tr(R.string.witch_e), g.useWitch, { g.useWitch = !g.useWitch }, color = Jux.Grape)
                            Pill(tr(R.string.hunter_e), g.useHunter, { g.useHunter = !g.useHunter }, color = Jux.Grape)
                        }
                        Text(
                            tr(R.string.wolf_setup_hint),
                            color = Jux.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    Step.REVEAL_PASS -> PassScreen(g.names[g.revealIndex], PlayerColors[g.revealIndex], { g.step = Step.REVEAL_CARD })

                    Step.REVEAL_CARD -> RoleReveal(g.names[g.revealIndex], g.roles[g.revealIndex], g.roles.count { it.wolf }) {
                        // guard: a double tap would otherwise hit the fading-out card again and skip a player
                        if (g.step != Step.REVEAL_CARD) return@RoleReveal
                        if (g.revealIndex + 1 < g.names.size) { g.revealIndex++; g.step = Step.REVEAL_PASS }
                        else g.step = Step.HANDOVER
                    }

                    Step.HANDOVER -> Center {
                        Text("🎙️", fontSize = 64.sp)
                        BigLabel(tr(R.string.wolf_all_know), color = Jux.Sun, size = 34)
                        Gap(8.dp)
                        Text(
                            tr(R.string.wolf_give_narrator),
                            color = Jux.Muted, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                        )
                        Gap(24.dp)
                        ChunkyButton(tr(R.string.first_night), { g.beginNight() }, Modifier.fillMaxWidth(), color = Jux.Grape, emoji = "🌙")
                    }

                    Step.NIGHT_START -> Script(
                        "🌙", tr(R.string.night_x, g.round), tr(R.string.wolf_night_text),
                        ::say,
                    ) { ChunkyButton(tr(R.string.next), { g.nextNightStep(Step.NIGHT_START) }, Modifier.fillMaxWidth(), color = Jux.Grape) }

                    Step.WOLVES -> PickStep(
                        g, "🐺", tr(R.string.wolves), tr(R.string.wolf_wake),
                        ::say, candidates = g.roles.indices.filter { g.isAlive(it) && !g.roles[it].wolf },
                        confirm = tr(R.string.wolf_confirm), allowNone = false,
                    ) { pick ->
                        g.wolfTarget = pick
                        say(tr(R.string.wolf_sleep), keep = true)
                        g.nextNightStep(Step.WOLVES)
                    }

                    Step.SEER -> PickStep(
                        g, "🔮", tr(R.string.role_seer), tr(R.string.seer_wake),
                        ::say, candidates = g.roles.indices.filter { g.isAlive(it) && g.roles[it] != Role.SEER },
                        confirm = tr(R.string.seer_check), allowNone = false,
                    ) { pick -> g.seerTarget = pick; g.step = Step.SEER_RESULT }

                    Step.SEER_RESULT -> {
                        val t = g.seerTarget ?: 0
                        val wolf = g.roles[t].wolf
                        Center {
                            Text(tr(R.string.seer_show), color = Jux.Muted, style = MaterialTheme.typography.titleMedium)
                            Gap(16.dp)
                            BigLabel(g.names[t], color = PlayerColors[t], size = 40)
                            Text(if (wolf) "🐺" else "😇", fontSize = 90.sp)
                            BigLabel(if (wolf) tr(R.string.is_wolf) else tr(R.string.is_no_wolf), color = if (wolf) Jux.Coral else Jux.Mint, size = 34)
                            Gap(30.dp)
                            ChunkyButton(tr(R.string.seer_back_to_sleep), {
                                say(tr(R.string.seer_sleep), keep = true)
                                g.nextNightStep(Step.SEER_RESULT)
                            }, Modifier.fillMaxWidth(), color = Jux.Grape)
                        }
                    }

                    Step.WITCH_HEAL -> {
                        val v = g.wolfTarget!!
                        Script(
                            "🧙", tr(R.string.role_witch), tr(R.string.witch_wake),
                            ::say, highlight = g.names[v], highlightColor = PlayerColors[v],
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ChunkyButton(tr(R.string.heal), {
                                    g.healed = true; g.healUsed = true; ctx.sfx.play(Sound.GOOD)
                                    g.nextNightStep(Step.WITCH_HEAL)
                                }, Modifier.weight(1f), color = Jux.Mint, emoji = "🧪")
                                ChunkyButton(tr(R.string.no), { g.nextNightStep(Step.WITCH_HEAL) }, Modifier.weight(1f), color = Jux.Surface3)
                            }
                        }
                    }

                    Step.WITCH_POISON -> PickStep(
                        g, "☠️", tr(R.string.role_witch), tr(R.string.witch_poison_q),
                        ::say, candidates = g.roles.indices.filter { g.isAlive(it) && g.roles[it] != Role.WITCH },
                        confirm = tr(R.string.poison), allowNone = true, noneLabel = tr(R.string.no_poison),
                    ) { pick ->
                        if (pick != null) { g.poisonTarget = pick; g.poisonUsed = true }
                        say(tr(R.string.witch_sleep), keep = true)
                        g.nextNightStep(Step.WITCH_POISON)
                    }

                    Step.MORNING -> {
                        LaunchedEffect(Unit) { ctx.sfx.play(if (g.deaths.isEmpty()) Sound.GOOD else Sound.BAD) }
                        val text = if (g.deaths.isEmpty()) tr(R.string.morning_none)
                        else tr(R.string.morning_deaths, g.deaths.joinToString(" & ") { g.names[it] })
                        Script("☀️", tr(R.string.morning), text, ::say) {
                            DeathList(g, g.deaths)
                            Gap(14.dp)
                            ChunkyButton(tr(R.string.to_vote), { g.afterDeaths(Step.DAY_VOTE) }, Modifier.fillMaxWidth(), color = Jux.Sun)
                        }
                    }

                    Step.HUNTER -> PickStep(
                        g, "🏹", tr(R.string.role_hunter), tr(R.string.hunter_out),
                        ::say, candidates = g.roles.indices.filter { g.isAlive(it) },
                        confirm = tr(R.string.shoot), allowNone = false, showRoles = false,
                    ) { pick ->
                        g.kill(pick!!)
                        g.deaths = listOf(pick)
                        ctx.sfx.play(Sound.BOOM, 0.6f)
                        g.step = Step.HUNTER_RESULT
                    }

                    Step.HUNTER_RESULT -> Script(
                        "🎯", tr(R.string.hit), tr(R.string.hunter_took, g.deaths.joinToString { g.names[it] }), ::say,
                    ) {
                        DeathList(g, g.deaths)
                        Gap(14.dp)
                        ChunkyButton(tr(R.string.next), {
                            if (g.step != Step.HUNTER_RESULT) return@ChunkyButton
                            when {
                                g.checkWin() -> g.step = Step.OVER
                                g.hunterResume == Step.NIGHT_START -> g.beginNight()
                                else -> g.step = g.hunterResume
                            }
                        }, Modifier.fillMaxWidth(), color = Jux.Sun)
                    }

                    Step.DAY_VOTE -> PickStep(
                        g, "🗳️", tr(R.string.day_x, g.round), tr(R.string.day_text),
                        ::say, candidates = g.roles.indices.filter { g.isAlive(it) },
                        confirm = tr(R.string.vote_out), allowNone = true, noneLabel = tr(R.string.no_one), showRoles = false,
                    ) { pick ->
                        if (pick != null) g.kill(pick)
                        g.deaths = listOfNotNull(pick)
                        g.step = Step.DAY_RESULT
                    }

                    Step.DAY_RESULT -> {
                        val text = if (g.deaths.isEmpty()) tr(R.string.vote_none)
                        else tr(R.string.vote_leaves, g.names[g.deaths[0]])
                        Script("⚖️", tr(R.string.verdict), text, ::say) {
                            DeathList(g, g.deaths)
                            Gap(14.dp)
                            ChunkyButton(tr(R.string.night_falls), {
                                if (g.step != Step.DAY_RESULT) return@ChunkyButton // double tap on the fading card
                                g.round++
                                g.afterDeaths(Step.NIGHT_START)
                                if (g.step == Step.NIGHT_START) g.beginNight()
                            }, Modifier.fillMaxWidth(), color = Jux.Grape, emoji = "🌙")
                        }
                    }

                    Step.OVER -> {
                        val wolves = g.winnerWolves == true
                        LaunchedEffect(Unit) { say(if (wolves) tr(R.string.say_wolves_won) else tr(R.string.say_village_won)) }
                        Box(Modifier.fillMaxSize()) {
                            Overview(g)
                            ResultOverlay(
                                if (wolves) tr(R.string.wolves_win) else tr(R.string.village_wins),
                                if (wolves) Jux.Coral else Jux.Mint,
                                onAgain = { g.start(g.names) }, onExit = ctx.onExit, sfx = ctx.sfx,
                                subtitle = tr(R.string.wolves_colon) + g.roles.indices.filter { g.roles[it].wolf }.joinToString { g.names[it] },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) { content() }
}

/** A narrator card: the text the game master reads out (and optionally the phone speaks). */
@Composable
private fun Script(
    emoji: String, title: String, text: String, say: (String) -> Unit,
    highlight: String? = null, highlightColor: Color = Color.White,
    actions: @Composable () -> Unit,
) {
    LaunchedEffect(text) { say(text) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 72.sp)
        BigLabel(title, color = Jux.Sun, size = 34)
        Gap(12.dp)
        Card(Modifier.fillMaxWidth(), color = Jux.Surface) {
            Text(tr(R.string.read_out), color = Jux.Muted, style = MaterialTheme.typography.labelMedium)
            Gap(4.dp)
            Text(text, style = MaterialTheme.typography.titleLarge.copy(lineHeight = 30.sp))
            if (highlight != null) {
                Gap(10.dp)
                BigLabel(highlight, color = highlightColor, size = 32, modifier = Modifier.fillMaxWidth())
            }
        }
        Gap(18.dp)
        actions()
        Gap(16.dp)
    }
}

/** Narrator card plus a grid of players to choose from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickStep(
    g: WolfGame, emoji: String, title: String, text: String, say: (String) -> Unit,
    candidates: List<Int>, confirm: String, allowNone: Boolean, noneLabel: String = tr(R.string.nobody),
    showRoles: Boolean = true,
    onPick: (Int?) -> Unit,
) {
    var sel by remember(title, text) { mutableStateOf<Int?>(null) }
    Script(emoji, title, text, say) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (i in candidates) {
                val c = PlayerColors[i]
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(if (sel == i) c else c.copy(alpha = 0.18f))
                        .border(2.dp, c, RoundedCornerShape(16.dp))
                        .bouncyClick { sel = i }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        if (showRoles) "${g.roles[i].emoji} ${g.names[i]}" else g.names[i],
                        color = Color.White, style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        if (showRoles) Text(
            tr(R.string.wolf_symbols_hint),
            color = Jux.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp),
        )
        Gap(14.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (allowNone) ChunkyButton(noneLabel, { onPick(null) }, Modifier.weight(1f), color = Jux.Surface3)
            ChunkyButton(confirm, { onPick(sel) }, Modifier.weight(1f), color = Jux.Coral, enabled = sel != null)
        }
    }
}

@Composable
private fun DeathList(g: WolfGame, deaths: List<Int>) {
    for (d in deaths) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Jux.Surface).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🪦", fontSize = 28.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(g.names[d], style = MaterialTheme.typography.titleLarge, color = PlayerColors[d])
                Text(tr(R.string.was_role, g.roles[d].title, g.roles[d].emoji), color = Jux.Muted, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Secret role card: press and hold to see it, so nobody else catches a glimpse. */
@Composable
private fun RoleReveal(name: String, role: Role, wolfCount: Int, onNext: () -> Unit) {
    var holding by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(name, style = MaterialTheme.typography.headlineMedium)
        Gap(14.dp)
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(28.dp))
                .background(if (holding) (if (role.wolf) Color(0xFF5A1630) else Color(0xFF173F5A)) else Jux.Surface2)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        holding = true; seen = true
                        waitForUpOrCancellation()
                        holding = false
                    }
                }
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (holding) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(role.emoji, fontSize = 96.sp)
                    BigLabel(role.title, color = if (role.wolf) Jux.Coral else Jux.Sun, size = 40)
                    Gap(10.dp)
                    Text(role.desc, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    if (role.wolf && wolfCount > 1) {
                        Gap(8.dp)
                        Text(tr(R.string.wolf_count_hint, wolfCount), color = Jux.Muted, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🃏", fontSize = 80.sp)
                    Text(tr(R.string.hold_for_role), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, color = Jux.Muted)
                }
            }
        }
        Gap(20.dp)
        ChunkyButton(tr(R.string.next), onNext, Modifier.fillMaxWidth(), color = Jux.Mint, enabled = seen && !holding)
    }
}

/** Game master's overview of everyone's role and who's still in. */
@Composable
private fun Overview(g: WolfGame) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr(R.string.wolf_overview), style = MaterialTheme.typography.titleLarge)
        Gap(8.dp)
        for (i in g.names.indices) {
            val alive = g.isAlive(i)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (alive) Jux.Surface else Jux.Bg2).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(g.roles[i].emoji, fontSize = 24.sp)
                Spacer(Modifier.width(10.dp))
                Text(g.names[i], color = if (alive) PlayerColors[i] else Jux.Faint, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(if (alive) g.roles[i].title else "🪦 ${g.roles[i].title}", color = if (alive) Color.White else Jux.Faint)
            }
        }
        Gap(8.dp)
        Text(
            tr(R.string.witch_potions) + ":  🧪 " + (if (g.healUsed) tr(R.string.used) else tr(R.string.left)) + "  ☠️ " + (if (g.poisonUsed) tr(R.string.used) else tr(R.string.left)),
            color = Jux.Muted, style = MaterialTheme.typography.bodyMedium,
        )
    }
}
