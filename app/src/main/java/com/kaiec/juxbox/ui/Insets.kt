package com.kaiec.juxbox.ui

import android.view.ViewParent
import android.view.Window
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

// The whole app runs fullscreen like other games: a swipe from the edge only peeks the bars
// instead of pulling down the notification shade right away.
fun Window.hideSystemBars() {
    val controller = WindowCompat.getInsetsController(this, decorView)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}

/**
 * Dialogs and bottom sheets get their own window, and focusing it would bring the system bars
 * back. Call this inside their content to keep them fullscreen too.
 */
@Composable
fun HideSystemBarsInDialog() {
    val view = LocalView.current
    DisposableEffect(view) {
        var p: ViewParent? = view.parent
        while (p != null && p !is DialogWindowProvider) p = p.parent
        (p as? DialogWindowProvider)?.window?.hideSystemBars()
        onDispose { }
    }
}

// The app runs in immersive mode (system bars hidden, see MainActivity), so the regular
// statusBars/navigationBars insets drop to zero there. These paddings keep the space of the
// bars even while they are hidden: the layout stays put when bars are swiped in transiently,
// and content stays clear of camera cutouts. Use them instead of
// statusBarsPadding() & co.

@OptIn(ExperimentalLayoutApi::class)
fun Modifier.topBarPadding(): Modifier = composed { windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility) }

@OptIn(ExperimentalLayoutApi::class)
fun Modifier.bottomBarPadding(): Modifier = composed { windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility) }

@OptIn(ExperimentalLayoutApi::class)
fun Modifier.barsPadding(): Modifier = composed { windowInsetsPadding(WindowInsets.systemBarsIgnoringVisibility) }
