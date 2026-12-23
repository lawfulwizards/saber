package com.hibernicus.saber.probe

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun ProbeScreen() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var json by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("idle") }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) status = "camera permission denied"
    }
    LaunchedEffect(Unit) { permission.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize().background(Color(0xFF0B0E13)).padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                scope.launch {
                    status = "probing..."
                    json = runCatching { FullProbe.run(owner) }
                        .onFailure { status = "failed: ${it.message}" }
                        .getOrDefault("")
                    if (json.isNotEmpty()) {
                        File(context.filesDir, "probe.json").writeText(json)
                        status = "done - ${json.length} bytes"
                    }
                }
            }) { Text("Run probe") }
            Button(onClick = {
                if (json.isNotEmpty()) {
                    File(context.filesDir, "probe.json").writeText(json)
                    status = "saved to files/probe.json"
                }
            }) { Text("Save") }
        }
        Spacer(Modifier.height(8.dp))
        Text(status, color = Color(0xFF9CA3AF), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BasicText(json, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = Color(0xFFCBD5E1)))
        }
    }
}
