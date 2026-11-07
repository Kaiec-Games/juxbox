package com.kaiec.juxbox.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit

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

    /** Last chosen player count per game (start sheet). */
    fun lastPlayers(gameId: String, default: Int) = sp.getInt("players_$gameId", default)
    fun setLastPlayers(gameId: String, n: Int) = sp.edit { putInt("players_$gameId", n) }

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
