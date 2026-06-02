package com.example.ember.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MicNone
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ember.R
import com.example.ember.ui.theme.Clay
import com.example.ember.ui.theme.Ink
import com.example.ember.ui.theme.Oat
import com.example.ember.ui.theme.Paper
import com.example.ember.ui.theme.Taupe
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HowItWorksScreen(onContinue: () -> Unit) {
    val card1Alpha = remember { Animatable(0f) }
    val card1Offset = remember { Animatable(12f) }
    
    val card2Alpha = remember { Animatable(0f) }
    val card2Offset = remember { Animatable(12f) }
    
    val card3Alpha = remember { Animatable(0f) }
    val card3Offset = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        launch {
            card1Alpha.animateTo(1f, tween(300))
        }
        launch {
            card1Offset.animateTo(0f, tween(300))
        }
        
        delay(150)
        launch {
            card2Alpha.animateTo(1f, tween(300))
        }
        launch {
            card2Offset.animateTo(0f, tween(300))
        }
        
        delay(150)
        launch {
            card3Alpha.animateTo(1f, tween(300))
        }
        launch {
            card3Offset.animateTo(0f, tween(300))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            
            // Header
            Icon(
                painter = painterResource(id = R.drawable.ember_app_icon),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = Clay
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "How Ember works",
                style = MaterialTheme.typography.headlineLarge,
                color = Ink,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            // Cards
            StepCard(
                icon = Icons.Outlined.MicNone,
                title = "Just talk.",
                description = "Speak your mind whenever you have a thought. No need to type, just let it flow.",
                alpha = card1Alpha.value,
                offsetY = card1Offset.value
            )
            Spacer(modifier = Modifier.height(16.dp))
            StepCard(
                icon = Icons.Outlined.AutoAwesome,
                title = "Ember remembers.",
                description = "Our on-device intelligence finds the threads in your stories and helps you connect the dots.",
                alpha = card2Alpha.value,
                offsetY = card2Offset.value
            )
            Spacer(modifier = Modifier.height(16.dp))
            StepCard(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "Look back.",
                description = "See how your weekly themes and reflections evolve, with gentle summaries.",
                alpha = card3Alpha.value,
                offsetY = card3Offset.value
            )
            
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(48.dp))
            
            // Bottom Action
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Clay,
                    contentColor = Paper
                ),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Private and encrypted on your device.",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Taupe,
                    fontSize = 12.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StepCard(
    icon: ImageVector,
    title: String,
    description: String,
    alpha: Float,
    offsetY: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .offset { IntOffset(0, offsetY.dp.roundToPx()) }
            .background(Oat.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Oat, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Clay,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(24.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Ink.copy(alpha = 0.8f),
                        lineHeight = 24.sp
                    )
                )
            }
        }
    }
}
