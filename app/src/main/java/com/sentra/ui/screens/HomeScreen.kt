package com.sentra.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sentra.service.EmergencyProtocolService

@Composable
fun HomeScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(200.dp)
                .background(Color.DarkGray, shape = androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = { 
                    val intent = Intent(context, EmergencyProtocolService::class.java).apply {
                        action = EmergencyProtocolService.ACTION_START
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(180.dp),
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text("SOS", style = MaterialTheme.typography.displayLarge, color = Color.White)
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        Text("Sentra is Active", style = MaterialTheme.typography.headlineMedium)
        Text("3 Volume Up presses to trigger silently", color = Color.Gray)
        
        Spacer(modifier = Modifier.height(48.dp))
        OutlinedButton(onClick = {
            val intent = Intent(context, EmergencyProtocolService::class.java).apply {
                action = EmergencyProtocolService.ACTION_STOP
            }
            context.startService(intent)
        }) {
            Text("Stop Current Emergency")
        }
    }
}
