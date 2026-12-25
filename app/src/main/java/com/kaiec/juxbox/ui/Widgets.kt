package com.kaiec.juxbox.ui

import com.kaiec.juxbox.R
import com.kaiec.juxbox.core.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Scales without ever adding or removing a layer. The stock `scale(1f)` is no modifier at all, so an
 * animation that comes to rest at 1 drops its layer; a tapped pill could then vanish from the screen.
 */
fun Modifier.zoom(factor: Float): Modifier = graphicsLayer { scaleX = factor; scaleY = factor }

/** Same for transparency: the layer stays, also at 1. */
fun Modifier.fade(opacity: Float): Modifier = graphicsLayer { alpha = opacity }

/** Squishy press feedback – everything tappable bounces a little. */
@Composable
fun Modifier.bouncyClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.93f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "bounce")
    return this
        .zoom(s)
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

/**
 * The signature Juxbox button: a candy-coloured pill with a darker "3D" edge underneath that
 * squashes down when pressed.
 */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Jux.Sun,
    contentColor: Color = if (color == Jux.Sun || color == Jux.Mint || color == Jux.Sky || color == PlayerColors[3]) Jux.Bg else Color.White,
    icon: ImageVector? = null,
    emoji: String? = null,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 5.dp
    val push by animateFloatAsState(if (pressed && enabled) 1f else 0f, spring(stiffness = 900f), label = "push")
    Box(
        modifier
            .fade(if (enabled) 1f else 0.4f)
            .height(height + depth)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
    ) {
        Box(
            Modifier.fillMaxWidth().height(height).offset(y = depth)
                .clip(RoundedCornerShape(50)).background(color.shade())
        )
        Row(
            Modifier.fillMaxWidth().height(height).offset(y = depth * push)
                .clip(RoundedCornerShape(50)).background(color)
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (emoji != null) {
                Text(emoji, fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))
            }
            if (icon != null) {
                Icon(icon, null, tint = contentColor, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = contentColor, style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp))
        }
    }
}

/** Round icon button (back, help, settings …). */
@Composable
fun RoundButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Jux.Surface2,
    tint: Color = Color.White,
    size: Dp = 46.dp,
    contentDescription: String? = null,
) {
    Box(
        modifier.size(size).clip(CircleShape).background(color).bouncyClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

/** Small selectable pill, e.g. for picking categories or player counts. */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Jux.Sun,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) color else Jux.Surface)
            .border(2.dp, if (selected) color else Jux.Surface2, RoundedCornerShape(50))
            .bouncyClick(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, style = MaterialTheme.typography.labelLarge,
            color = if (selected) (if (color.luminance() > 0.5f) Jux.Bg else Color.White) else Jux.Muted,
        )
    }
}

fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Rounded content card. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    color: Color = Jux.Surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(color).padding(18.dp),
        content = content,
    )
}

/**
 * Standard screen frame for turn-based and party games: back button, title and optional
 * trailing actions in a top bar; content below. Handles status/navigation bar insets.
 */
@Composable
fun GameScreen(
    title: String,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    background: Brush = SolidColor(Jux.Bg),
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(background).topBarPadding().bottomBarPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, onExit, contentDescription = tr(R.string.back))
            Spacer(Modifier.width(12.dp))
            Text(
                title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineMedium.let { if (title.length > 13) it.copy(fontSize = 21.sp) else it },
            )
            actions()
        }
        Column(Modifier.fillMaxWidth().weight(1f), content = content)
    }
}

/**
 * Small floating back button for full-screen action games. Place it inside a Box; by default it
 * sits at the left edge, vertically centred – the one spot that no player zone needs.
 */
@Composable
fun BoxScope.FloatingExit(onExit: () -> Unit, modifier: Modifier = Modifier) {
    RoundButton(
        Icons.AutoMirrored.Rounded.ArrowBack, onExit,
        modifier.align(Alignment.CenterStart).padding(start = 8.dp),
        color = Color.Black.copy(alpha = 0.45f), size = 40.dp, contentDescription = tr(R.string.back),
    )
}

/**
 * Splits the screen into one zone per player for "everyone plays at once" games.
 *
 * Players sit around the phone: zone 0 is at the bottom (upright). With 2 players, zone 1 is the
 * top half, rotated by 180° so it faces the opposite player. With 3–4 players the screen is a
 * 2×2 grid; the top row is rotated. Touch coordinates inside a zone are in the zone's own
 * (rotated) coordinate system, so games can treat every zone as "upright".
 *
 * Seat order: bottom-left = 0, top-right (from below) = 1, bottom-right = 2, top-left = 3.
 */
@Composable
fun PlayerZones(
    players: Int,
    modifier: Modifier = Modifier,
    gap: Dp = 4.dp,
    zone: @Composable BoxScope.(player: Int) -> Unit,
) {
    @Composable
    fun Z(p: Int, m: Modifier, rotated: Boolean) {
        Box(m.then(if (rotated) Modifier.rotate(180f) else Modifier).clip(RoundedCornerShape(18.dp))) { zone(p) }
    }
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
        when (players) {
            1 -> Z(0, Modifier.fillMaxWidth().weight(1f), false)
            2 -> {
                Z(1, Modifier.fillMaxWidth().weight(1f), true)
                Z(0, Modifier.fillMaxWidth().weight(1f), false)
            }
            else -> {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    // rotated row: what is "left" on screen is the right hand side for those players
                    if (players >= 4) Z(3, Modifier.weight(1f).fillMaxSize(), true)
                    Z(1, Modifier.weight(1f).fillMaxSize(), true)
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Z(0, Modifier.weight(1f).fillMaxSize(), false)
                    Z(2, Modifier.weight(1f).fillMaxSize(), false)
                }
            }
        }
    }
}

/** Big centred message block, e.g. "Rot ist dran". */
@Composable
fun BigLabel(text: String, modifier: Modifier = Modifier, color: Color = Color.White, size: Int = 34) {
    Text(
        text, modifier = modifier, color = color, textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = size.sp, lineHeight = (size * 1.1).sp),
    )
}

/** Score bubble with a player's colour. */
@Composable
fun ScoreChip(player: Int, score: Int, modifier: Modifier = Modifier, active: Boolean = false) {
    val c = PlayerColors[player]
    Row(
        modifier.clip(RoundedCornerShape(50))
            .background(if (active) c else c.copy(alpha = 0.22f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$score", style = MaterialTheme.typography.headlineSmall,
            color = if (active) (if (c.luminance() > 0.55f) Jux.Bg else Color.White) else c,
        )
    }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

/** Placeholder for games that are not implemented yet. */
@Composable
fun ComingSoon(title: String, onExit: () -> Unit) {
    GameScreen(title, onExit) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BigLabel(tr(R.string.coming_soon), color = Jux.Sun)
        }
    }
}
