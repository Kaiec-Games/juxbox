package com.kaiec.juxbox.ui

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.Prefs

/**
 * Editable list of player names for party games. Names are remembered across games.
 * Calls [onStart] with the trimmed names once at least [min] are entered.
 * [extra] can add game-specific options (e.g. number of impostors) below the list.
 */
@Composable
fun PlayerNamesSetup(
    prefs: Prefs,
    min: Int,
    max: Int,
    onStart: (List<String>) -> Unit,
    startLabel: String = tr(R.string.lets_go),
    extra: @Composable ColumnScope.(count: Int) -> Unit = {},
) {
    val names = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.playerNames
            addAll(saved.take(max))
            while (size < min) add("") // always show at least [min] fields to fill in
        }
    }
    val valid = names.map { it.trim() }.filter { it.isNotEmpty() }
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        Text(tr(R.string.who_plays), style = MaterialTheme.typography.titleLarge)
        Text(tr(R.string.min_players, min), color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
        Gap(10.dp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(names) { i, name ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Jux.Surface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(PlayerColors[i]),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", color = Color.White, style = MaterialTheme.typography.labelLarge) }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (name.isEmpty()) Text(tr(R.string.player_x, i + 1), color = Jux.Faint, style = MaterialTheme.typography.titleMedium)
                        BasicTextField(
                            name, { names[i] = it.take(16) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Jux.Sun),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = if (i == names.lastIndex) ImeAction.Done else ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focus.moveFocus(FocusDirection.Down) },
                                onDone = { focus.clearFocus() },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (names.size > min) {
                        Icon(
                            Icons.Rounded.Close, tr(R.string.remove), tint = Jux.Muted,
                            modifier = Modifier.size(32.dp).clip(CircleShape).bouncyClick { names.removeAt(i) }.padding(4.dp),
                        )
                    }
                }
            }
            if (names.size < max) item(key = "add") {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Jux.Surface.copy(alpha = 0.5f))
                        .bouncyClick { names.add("") }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Jux.Sun)
                    Spacer(Modifier.width(6.dp))
                    Text(tr(R.string.add_player), color = Jux.Sun, style = MaterialTheme.typography.labelLarge)
                }
            }
            item(key = "extra") { Column { extra(valid.size) } }
        }
        Gap(10.dp)
        ChunkyButton(
            if (valid.size < min) tr(R.string.players_missing, min - valid.size) else startLabel,
            {
                prefs.playerNames = valid
                onStart(valid)
            },
            Modifier.fillMaxWidth(), color = Jux.Mint, enabled = valid.size >= min,
        )
        Gap(12.dp)
    }
}

/**
 * Full-screen "pass the phone" curtain, so the next player can take the phone without
 * anyone peeking. Shows the name big and a button to reveal.
 */
@Composable
fun PassScreen(
    name: String,
    color: Color,
    onReady: () -> Unit,
    hint: String = tr(R.string.pass_phone_to),
    button: String = tr(R.string.its_me),
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("📱", fontSize = 64.sp)
        Gap(12.dp)
        Text(hint, color = Jux.Muted, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Gap(6.dp)
        BigLabel(name, color = color, size = 52)
        Gap(40.dp)
        ChunkyButton(button, onReady, Modifier.fillMaxWidth(), color = color)
    }
}
