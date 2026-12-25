package com.kaiec.juxbox.core

import android.content.res.Resources
import androidx.annotation.StringRes
import com.kaiec.juxbox.R

/**
 * Text in the app's language, usable everywhere (also in game logic outside of composables).
 * [MainActivity][com.kaiec.juxbox.MainActivity] sets [resources] and is recreated when the language
 * changes, so nothing may keep a text in a top-level `val`: use a getter or store the resource id.
 */
object AppText {
    lateinit var resources: Resources
}

fun tr(@StringRes id: Int, vararg args: Any): String =
    if (args.isEmpty()) AppText.resources.getString(id) else AppText.resources.getString(id, *args)

/** Language of the texts on screen ("de" or "en"), so that word lists and speech always match them. */
val appLang: String get() = tr(R.string.lang)

/** Picks the word list for the current language; English is the default like in `res/values`. */
fun <T> byLang(de: T, en: T): T = if (appLang == "de") de else en
