package com.example.ember.ui.screens.recording

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Sage
import com.example.ember.ui.theme.Taupe
import kotlinx.coroutines.delay

@Composable
fun SavedConfirmationScreen(onComplete: () -> Unit) {
    var visible by remember { mutableStateOf(value = false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "AlphaAnimation",
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1500)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        // Top Brand Lockup
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Eco, // Using Eco as a sprig placeholder
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Clay
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = "Ember",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 22.sp,
                    color = Clay
                )
            )
        }

        // Center Content
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .alpha(alpha)
                    .background(Sage, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = Ink
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "That's it — your thought is safe.",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Ink
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Transcribing quietly in the background…",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Taupe
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}
