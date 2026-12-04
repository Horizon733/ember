package com.example.ember.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe

/** Covers the whole app while it is locked. Opens the fingerprint/face/PIN sheet right away. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            // Swallow taps so nothing underneath can be pressed.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = Clay, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(24.dp))
        Text("Ember is locked", style = MaterialTheme.typography.headlineLarge, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text("Your journal stays private until you unlock it.", style = MaterialTheme.typography.labelLarge, color = Taupe)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onUnlock, colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Paper)) {
            Text("Unlock", style = MaterialTheme.typography.labelLarge)
        }
    }
}
