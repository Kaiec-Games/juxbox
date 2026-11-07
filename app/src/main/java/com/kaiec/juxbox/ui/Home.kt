package com.kaiec.juxbox.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.core.Category
import com.kaiec.juxbox.core.GameInfo
import com.kaiec.juxbox.core.Games
import com.kaiec.juxbox.core.Prefs

@Composable
fun HomeScreen(
    prefs: Prefs,
    filterState: MutableState<String?>,
    gridState: LazyGridState,
    onPlay: (GameInfo, Int) -> Unit,
) {
    var filter by filterState
    var selected by remember { mutableStateOf<GameInfo?>(null) }
    var settings by remember { mutableStateOf(false) }
    val cat = filter?.let { Category.valueOf(it) }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Jux.Bg2, Jux.Bg, Jux.Bg))
        )
    ) {
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp),
            Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.statusBarsPadding().padding(top = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Logo(Modifier.weight(1f))
                        RoundButton(Icons.Rounded.Settings, { settings = true }, contentDescription = "Einstellungen")
                    }
                    Text(
                        "${Games.size} Spiele für ein Handy · ohne Internet",
                        color = Jux.Muted, style = MaterialTheme.typography.bodyMedium,
                    )
                    Gap(14.dp)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Pill("Alle", cat == null, { filter = null })
                        for (c in Category.entries) {
                            Pill("${c.emoji} ${c.label}", cat == c, { filter = c.name })
                        }
                    }
                }
            }
            val shown = Category.entries.filter { cat == null || it == cat }
            for (c in shown) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "h_${c.name}") {
                    Text(
                        "${c.emoji}  ${c.label}", style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(Games.filter { it.category == c }, key = { it.id }) { g ->
                    GameTile(g) { selected = g }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(24.dp))
            }
        }
    }

    selected?.let { g ->
        StartSheet(g, prefs, onDismiss = { selected = null }) { n ->
            selected = null
            onPlay(g, n)
        }
    }
    if (settings) SettingsSheet(prefs) { settings = false }
}

@Composable
private fun Logo(modifier: Modifier = Modifier) {
    val colors = listOf(Jux.Sun, Jux.Coral, Jux.Pink, Jux.Grape, Jux.Sky, Jux.Mint)
    val text = buildAnnotatedString {
        "JUXBOX".forEachIndexed { i, ch -> withStyle(SpanStyle(color = colors[i])) { append(ch) } }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp))
        Text("🎲", fontSize = 34.sp, modifier = Modifier.padding(start = 6.dp).rotate(-12f))
    }
}

/** One line per word (max 2), so auto-sizing shrinks long words instead of splitting them. */
private fun titleLines(title: String) = title.trim().split(' ').count { it.isNotBlank() }.coerceIn(1, 2)

@Composable
private fun GameTile(g: GameInfo, onClick: () -> Unit) {
    val onColor = if (g.color.luminance() > 0.55f) Jux.Bg else Color.White
    Box(Modifier.fillMaxWidth().aspectRatio(0.92f).bouncyClick(onClick = onClick)) {
        // 3D edge
        Box(
            Modifier.fillMaxSize().padding(top = 6.dp).clip(RoundedCornerShape(26.dp)).background(g.color.shade())
        )
        Column(
            Modifier.fillMaxSize().padding(bottom = 6.dp).clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(g.color, g.color.shade(0.88f))))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center,
                ) { Text(g.emoji, fontSize = 32.sp) }
                Spacer(Modifier.weight(1f))
                Text(
                    "👤 ${g.playersLabel}",
                    color = onColor, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            // Shrink instead of breaking a long single word (e.g. "Buchstabenblitz") mid-word;
            // multi-word titles may still wrap at word boundaries onto two lines.
            BasicText(
                g.title, maxLines = titleLines(g.title),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Display, fontSize = 22.sp, lineHeight = 24.sp, color = onColor),
                autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 22.sp),
            )
            Text(
                g.tagline, color = onColor.copy(alpha = 0.82f), maxLines = 2,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartSheet(g: GameInfo, prefs: Prefs, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    val range = g.players
    var n by remember { mutableIntStateOf(range?.let { prefs.lastPlayers(g.id, maxOf(it.first, minOf(2, it.last))).coerceIn(it) } ?: 0) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Jux.Surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(g.color),
                    contentAlignment = Alignment.Center,
                ) { Text(g.emoji, fontSize = 36.sp) }
                Spacer(Modifier.width(14.dp))
                Column {
                    BasicText(
                        g.title, maxLines = titleLines(g.title),
                        style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
                        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
                    )
                    Text("${g.category.emoji} ${g.category.label} · ${g.playersLabel} Spieler", color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Gap(16.dp)
            Text("So geht's", style = MaterialTheme.typography.titleMedium, color = g.color)
            Gap(4.dp)
            Text(g.howTo, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.9f))
            if (range != null && range.first != range.last) {
                Gap(18.dp)
                Text("Wie viele spielen?", style = MaterialTheme.typography.titleMedium, color = g.color)
                Gap(8.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in range) {
                        Pill(if (i == 1 && g.soloLabel != null) g.soloLabel else "$i", n == i, { n = i }, color = g.color)
                    }
                }
            }
            Gap(22.dp)
            ChunkyButton(
                "Spielen", {
                    if (range != null) prefs.setLastPlayers(g.id, n)
                    prefs.markPlayed(g.id)
                    onStart(n)
                },
                Modifier.fillMaxWidth(), color = Jux.Mint, emoji = "▶️",
            )
        }
    }
}

private const val PRIVACY_URL = "https://kaiec-games.github.io/juxbox/privacy/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(prefs: Prefs, onDismiss: () -> Unit) {
    var licenses by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    if (licenses) LicensesDialog { licenses = false }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Jux.Surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 30.dp)) {
            Text("Einstellungen", style = MaterialTheme.typography.headlineMedium)
            Gap(12.dp)
            SettingRow("🔊", "Töne", prefs.sound, { prefs.sound = it })
            SettingRow("📳", "Vibration", prefs.vibration, { prefs.vibration = it })
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).bouncyClick { licenses = true }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("📜", fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Text("Lizenzen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("›", style = MaterialTheme.typography.headlineSmall, color = Jux.Muted)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).bouncyClick {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }
                }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔒", fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Text("Datenschutz", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("↗", style = MaterialTheme.typography.titleLarge, color = Jux.Muted)
            }
            Gap(16.dp)
            Text(
                "Juxbox braucht kein Internet, sammelt keine Daten und zeigt keine Werbung. " +
                    "Spielernamen werden nur auf diesem Handy gespeichert.\n\nJuxbox $version",
                color = Jux.Muted, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SettingRow(emoji: String, label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 24.sp)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(
            value, onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Jux.Mint, checkedThumbColor = Color.White),
        )
    }
}
