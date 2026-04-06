package com.sentra.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Welcome to Sentra", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Sentra requires the following permissions to keep you safe:\n\n" +
                   "1. Location: To share your location in an emergency.\n" +
                   "2. SMS: To send emergency alerts.\n" +
                   "3. Phone: To call your master contact.\n" +
                   "4. Audio: To secretly record background sound.\n" +
                   "5. Accessibility: To detect volume button presses when the app is closed.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { 
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enable Accessibility Service")
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onComplete,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("I have granted permissions")
        }
    }
}
