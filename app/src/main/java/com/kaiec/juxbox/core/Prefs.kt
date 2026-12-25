package com.kaiec.juxbox.core

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

/** Compose state that is saved the moment it changes, so a choice stays even if no game follows. */
class Choice<T>(start: T, private val save: (T) -> Unit) : MutableState<T> {
    private val state = mutableStateOf(start)
    override var value: T
        get() = state.value
        set(new) { state.value = new; save(new) }
    override fun component1() = value
    override fun component2(): (T) -> Unit = { value = it }
}

/** Small persistent settings store (SharedPreferences). Everything stays on the device. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("juxbox", Context.MODE_PRIVATE)

    private var _sound by mutableStateOf(sp.getBoolean("sound", true))
    private var _vibration by mutableStateOf(sp.getBoolean("vibration", true))

    var sound: Boolean
        get() = _sound
        set(on) { _sound = on; sp.edit { putBoolean("sound", on) } }
    var vibration: Boolean
        get() = _vibration
        set(on) { _vibration = on; sp.edit { putBoolean("vibration", on) } }

    /** Remembered player names for party games (shared between all games). */
    var playerNames: List<String>
        get() = sp.getString("names", null)?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
        set(v) = sp.edit { putString("names", v.joinToString("\n")) }

    /** Player count last chosen for this game, otherwise the one last chosen for any game. */
    fun lastPlayers(gameId: String, default: Int) = sp.getInt("players_$gameId", sp.getInt("players_last", default))
    fun setLastPlayers(gameId: String, n: Int) = sp.edit { putInt("players_$gameId", n); putInt("players_last", n) }

    /** Options the user picks: `var level by remember { prefs.intChoice("game_level", 1) }`. */
    fun intChoice(key: String, default: Int) = Choice(getInt(key, default)) { putInt(key, it) }
    fun flagChoice(key: String, default: Boolean) = Choice(getInt(key, if (default) 1 else 0) == 1) { putInt(key, if (it) 1 else 0) }
    fun textChoice(key: String, default: String) = Choice(getString(key) ?: default) { putString(key, it) }

    /** Highscores / bests, e.g. "best_reaction_ms". */
    fun getInt(key: String, default: Int = 0) = sp.getInt(key, default)
    fun putInt(key: String, value: Int) = sp.edit { putInt(key, value) }
    fun getString(key: String, default: String? = null) = sp.getString(key, default)
    fun putString(key: String, value: String) = sp.edit { putString(key, value) }

    fun recent(): List<String> = sp.getString("recent", "")!!.split(',').filter { it.isNotBlank() }
    fun markPlayed(gameId: String) {
        val r = (listOf(gameId) + recent().filter { it != gameId }).take(4)
        sp.edit { putString("recent", r.joinToString(",")) }
    }
}
