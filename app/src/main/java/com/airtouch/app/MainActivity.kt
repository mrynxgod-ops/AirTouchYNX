package com.airtouch.app

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private val gestureActions = listOf(
    "Flashlight" to "torch",
    "Screenshot" to "screenshot",
    "Home" to "home",
    "Back" to "back",
    "Recent apps" to "recents",
    "Media play / pause" to "media",
    "Do nothing" to "none"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AirTouchSettings() }
    }
}

@Composable
private fun AirTouchSettings() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("airtouch", Context.MODE_PRIVATE) }
    var serviceEnabled by remember { mutableStateOf(isServiceEnabled(context)) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var showRestrictedHelp by remember { mutableStateOf(false) }
    var single by remember { mutableStateOf(prefs.getString("single", "torch") ?: "torch") }
    var double by remember { mutableStateOf(prefs.getString("double", "screenshot") ?: "screenshot") }
    var long by remember { mutableStateOf(prefs.getString("long", "recents") ?: "recents") }
    var left by remember { mutableStateOf(prefs.getString("left", "back") ?: "back") }
    var right by remember { mutableStateOf(prefs.getString("right", "home") ?: "home") }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted = it
    }
    fun save(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    val torchAssigned = listOf(single, double, long, left, right).contains("torch")

    if (showRestrictedHelp) {
        AlertDialog(
            onDismissRequest = { showRestrictedHelp = false },
            title = { Text("Allow AirTouch access") },
            text = {
                Text("Android has blocked Accessibility for this sideloaded app as a security measure. Follow these steps:\n\n1. Tap Open app info below.\n2. Tap the ⋮ menu in the top-right corner.\n3. Choose Allow restricted settings and confirm.\n4. Return to Accessibility > Downloaded apps > AirTouch Notch Actions and switch it ON.\n\nThis is an Android security setting. AirTouch cannot switch it on automatically.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestrictedHelp = false
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                }) { Text("Open app info") }
            },
            dismissButton = { TextButton(onClick = { showRestrictedHelp = false }) { Text("Later") } }
        )
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("AirTouch", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text("Your camera cutout. Your shortcuts.", color = Color(0xFFB8C3D8))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17233A))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ACCESSIBILITY SERVICE", color = Color(0xFF9DB4E4), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text(if (serviceEnabled) "ON" else "OFF", color = if (serviceEnabled) Color(0xFF69E6A6) else Color(0xFFFFB36B))
                    }
                    Text(
                        if (serviceEnabled) "Notch touch control is active. Try tapping the area around your front camera."
                        else "First allow Android's restricted setting, then enable AirTouch in Accessibility.",
                        color = Color.White
                    )
                    Button(
                        onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (serviceEnabled) "Open accessibility settings" else "Open accessibility settings") }
                    OutlinedButton(onClick = { showRestrictedHelp = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Can't turn it ON? Show fix")
                    }
                }
            }

            Text("CUSTOMISE GESTURES", color = Color(0xFF9DB4E4), style = MaterialTheme.typography.labelLarge)
            ActionPicker("Single tap", single) { single = it; save("single", it) }
            ActionPicker("Double tap", double) { double = it; save("double", it) }
            ActionPicker("Long press", long) { long = it; save("long", it) }
            ActionPicker("Swipe left", left) { left = it; save("left", it) }
            ActionPicker("Swipe right", right) { right = it; save("right", it) }

            if (torchAssigned && !cameraGranted) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2B19))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Flashlight permission needed", color = Color.White)
                        Text("Camera permission is requested only because one or more gestures are assigned to Flashlight.", color = Color(0xFFFFD9A8), style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Grant camera permission")
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17233A))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("HOW TO USE", color = Color(0xFF9DB4E4), style = MaterialTheme.typography.labelLarge)
                    Text("Touch the small invisible zone around the front camera cutout. Tap, double-tap, hold, or swipe to run the selected action.", color = Color.White)
                    Text("The current test build places the touch zone at the top centre. Exact alignment can vary by phone model and display settings.", color = Color(0xFF9BA9C2), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("AirTouch 0.3.0 • Touch-based notch controls", color = Color(0xFF72819D), style = MaterialTheme.typography.bodySmall)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            serviceEnabled = isServiceEnabled(context)
            cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            kotlinx.coroutines.delay(700)
        }
    }
}

@Composable
private fun ActionPicker(title: String, selected: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = gestureActions.firstOrNull { it.second == selected }?.first ?: "Do nothing"
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17233A))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White)
                Text(label, color = Color(0xFF9BA9C2), style = MaterialTheme.typography.bodySmall)
            }
            Box {
                OutlinedButton(onClick = { expanded = true }) { Text("Change") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    gestureActions.forEach { item ->
                        DropdownMenuItem(text = { Text(item.first) }, onClick = {
                            onSelected(item.second)
                            expanded = false
                        })
                    }
                }
            }
        }
    }
}

private fun isServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, NotchAccessibilityService::class.java)
    val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabled)
    return splitter.any { ComponentName.unflattenFromString(it) == expected }
}
