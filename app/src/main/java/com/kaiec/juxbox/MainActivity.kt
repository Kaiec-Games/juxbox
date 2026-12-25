package com.kaiec.juxbox

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.Modifier
import com.kaiec.juxbox.core.GameContext
import com.kaiec.juxbox.ui.hideSystemBars
import com.kaiec.juxbox.core.AppText
import com.kaiec.juxbox.core.GameInfo
import com.kaiec.juxbox.core.Prefs
import com.kaiec.juxbox.core.Sfx
import com.kaiec.juxbox.ui.HomeScreen
import com.kaiec.juxbox.ui.Jux
import com.kaiec.juxbox.ui.JuxTheme

private data class Running(val game: GameInfo, val players: Int, val session: Long = System.nanoTime())

class MainActivity : ComponentActivity() {
    private lateinit var prefs: Prefs
    private lateinit var sfx: Sfx

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(0), navigationBarStyle = SystemBarStyle.dark(0))
        super.onCreate(savedInstanceState)
        AppText.resources = resources
        prefs = Prefs(this)
        sfx = Sfx(this, prefs)
        window.hideSystemBars()

        setContent {
            JuxTheme {
                var running by remember { mutableStateOf<Running?>(null) }
                val filter = rememberSaveable { mutableStateOf<String?>(null) }
                val grid = rememberLazyGridState()

                // Keep the display awake while a game is running (party games are passed around a lot).
                DisposableEffect(running != null) {
                    if (running != null) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    onDispose { }
                }

                AnimatedContent(
                    running,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() },
                    contentKey = { it?.session },
                    label = "screen",
                ) { r ->
                    Box(Modifier.fillMaxSize().background(Jux.Bg)) {
                        if (r == null) {
                            HomeScreen(prefs, filter, grid) { g, n -> running = Running(g, n) }
                        } else {
                            BackHandler { running = null }
                            val ctx = remember(r) { GameContext(r.players, { running = null }, sfx, prefs) }
                            r.game.content(ctx)
                        }
                    }
                }
            }
        }
    }

    // Some devices bring the bars back after another app or the shade had focus.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.hideSystemBars()
    }

    override fun onDestroy() {
        super.onDestroy()
        sfx.release()
    }
}
