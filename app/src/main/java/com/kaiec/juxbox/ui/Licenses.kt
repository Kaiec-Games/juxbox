package com.kaiec.juxbox.ui

import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kaiec.juxbox.R

/** A third-party component bundled in the app, with its copyright line and license. */
private class Component(
    val name: String,
    val what: String,
    val copyright: String,
    val license: String,
    @RawRes val text: Int,
)

private val COMPONENTS = listOf(
    Component(
        "Fredoka", "Schrift (Fließtext)",
        "Copyright 2016 The Fredoka Project Authors (https://github.com/hafontia/Fredoka-One)",
        "SIL Open Font License 1.1", R.raw.license_ofl,
    ),
    Component(
        "Luckiest Guy", "Schrift (Überschriften)",
        "Copyright (c) 2010 by Brian J. Bonislawsky DBA Astigmatic (AOETI). Luckiest Guy is a trademark of Astigmatic (AOETI).",
        "Apache License 2.0", R.raw.license_apache2,
    ),
    Component(
        "Android Jetpack (AndroidX)",
        "Jetpack Compose (UI, Foundation, Material 3, Material Icons), Activity, Core",
        "Copyright The Android Open Source Project",
        "Apache License 2.0", R.raw.license_apache2,
    ),
    Component(
        "Kotlin & kotlinx.coroutines", "Programmiersprache und Laufzeitbibliotheken",
        "Copyright JetBrains s.r.o. and Kotlin Programming Language contributors",
        "Apache License 2.0", R.raw.license_apache2,
    ),
)

/** Full-screen list of open-source components with their license texts. */
@Composable
fun LicensesDialog(onDismiss: () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        HideSystemBarsInDialog()
        GameScreen("Lizenzen", onDismiss) {
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
            ) {
                item {
                    Text(
                        "Juxbox verwendet diese Open-Source-Komponenten. Vielen Dank an alle, die sie entwickeln! 💛\n" +
                            "Emojis werden von der Systemschrift deines Handys dargestellt und sind nicht in der App enthalten. " +
                            "Alle Töne erzeugt die App selbst.",
                        color = Jux.Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                items(COMPONENTS) { c -> ComponentCard(c) }
                item { Gap(24.dp) }
            }
        }
    }
}

@Composable
private fun ComponentCard(c: Component) {
    var open by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val text = remember(open) {
        if (open) context.resources.openRawResource(c.text).bufferedReader().use { it.readText() } else ""
    }
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp))
            .background(Jux.Surface).padding(16.dp),
    ) {
        Text(c.name, style = MaterialTheme.typography.titleLarge)
        Text(c.what, color = Jux.Muted, style = MaterialTheme.typography.bodyMedium)
        Gap(6.dp)
        Text(c.copyright, style = MaterialTheme.typography.bodySmall, color = Jux.Muted)
        Gap(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.license, color = Jux.Sun, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Pill(if (open) "Ausblenden" else "Lizenztext", open, { open = !open }, color = Jux.Sky)
        }
        if (open) {
            Gap(10.dp)
            Text(
                text,
                fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                softWrap = false,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Jux.Bg2)
                    .horizontalScroll(rememberScrollState()).padding(10.dp),
            )
        }
    }
}
