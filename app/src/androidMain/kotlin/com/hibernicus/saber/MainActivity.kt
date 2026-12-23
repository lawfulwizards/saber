package com.hibernicus.saber

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installContext(this)
        super.onCreate(savedInstanceState)
        setContent { SaberScreen() }
    }
}
