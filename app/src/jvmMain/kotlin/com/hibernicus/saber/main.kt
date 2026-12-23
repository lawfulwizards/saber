package com.hibernicus.saber

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.singleWindowApplication

fun main() = singleWindowApplication(
    title = "Saber",
    state = rememberWindowState(size = DpSize(400.dp, 720.dp))
) { SaberScreen() }
