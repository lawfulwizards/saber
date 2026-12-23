package com.hibernicus.saber.probe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.hibernicus.saber.installContext

class ProbeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installContext(this)
        super.onCreate(savedInstanceState)
        setContent { ProbeScreen() }
    }
}
