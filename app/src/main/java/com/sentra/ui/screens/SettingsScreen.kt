package com.sentra.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sentra.ui.viewmodels.SentraViewModel

@Composable
fun SettingsScreen(viewModel: SentraViewModel) {
    val isStealthMode by viewModel.isStealthMode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Stealth Mode", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "When active, SOS runs silently with no screen changes or sounds. If disabled, loud alarms and flashing lights may trigger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = isStealthMode,
                onCheckedChange = { viewModel.toggleStealthMode(it) }
            )
        }
    }
}
