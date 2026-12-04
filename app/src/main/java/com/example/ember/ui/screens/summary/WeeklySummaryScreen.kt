package com.example.ember.ui.screens.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ember.R
import com.example.ember.ui.theme.*
import java.time.DayOfWeek

@Composable
fun WeeklySummaryScreen(
    onOpenSettings: () -> Unit = {},
    viewModel: WeeklySummaryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        WeeklySummaryTopBar(onOpenSettings)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 40.dp, bottom = 128.dp)
        ) {
            // Header
            Text(
                text = "YOUR WEEK",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.2.sp,
                    color = Taupe
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = uiState.dateRangeLabel,
                style = MaterialTheme.typography.headlineLarge,
                color = Ink
            )
            
            Spacer(modifier = Modifier.height(40.dp))

            // AI Reflection Card
            AIReflectionCard(uiState.reflectionText)

            Spacer(modifier = Modifier.height(24.dp))

            // Two Card Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                ConsistencyCard(uiState.daysWithEntries, modifier = Modifier.weight(1f))
                IntentionsSummaryCard(uiState.intentions, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Themes Section
            ThemesSection(uiState.themes)
        }
    }
}

@Composable
private fun WeeklySummaryTopBar(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(id = R.drawable.ember_app_icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Clay
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ember",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontFamily = MaterialTheme.typography.displayLarge.fontFamily
                ),
                color = Clay
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = "Settings",
                tint = DarkInkText,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun AIReflectionCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WarmCard)
            .padding(24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Clay,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "This week at a glance",
                    style = MaterialTheme.typography.labelLarge.copy(color = Clay)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 28.sp,
                    color = DarkInkText
                )
            )
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = OutlineVariant)
        }
    }
}

@Composable
private fun ConsistencyCard(days: Set<DayOfWeek>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ReflectionCardBg)
            .padding(24.dp)
    ) {
        Text(
            text = "Consistency",
            style = MaterialTheme.typography.labelLarge.copy(color = Taupe),
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")
            val dayOfWeeks = listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            )
            
            weekDays.forEachIndexed { index, label ->
                val isActive = days.contains(dayOfWeeks[index])
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = Taupe
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isActive) Clay else Color.Transparent)
                            .border(if (isActive) 0.dp else 0.5.dp, Taupe, CircleShape)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = if (days.isEmpty()) "A fresh week." else "${days.size} of 7 days.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Italic,
                color = Taupe
            )
        )
    }
}

@Composable
private fun IntentionsSummaryCard(intentions: List<IntentionSummary>, modifier: Modifier = Modifier) {
    val intention = intentions.firstOrNull() ?: IntentionSummary("No intentions set", "")
    
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ReflectionCardBg)
            .padding(24.dp)
    ) {
        Text(
            text = "Intentions",
            style = MaterialTheme.typography.labelLarge.copy(color = Taupe),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = intention.title,
            style = MaterialTheme.typography.titleMedium,
            color = Ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = intention.caption,
            style = MaterialTheme.typography.bodySmall.copy(
                fontStyle = FontStyle.Normal,
                color = DarkInkText
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.width(32.dp).height(1.dp).background(OutlineVariant))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemesSection(themes: List<ThemeChip>) {
    Column {
        Text(
            text = "THEMES THIS WEEK",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.1.sp,
                color = Taupe
            ),
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            themes.forEach { theme ->
                ThemePill(theme)
            }
        }
    }
}

@Composable
private fun ThemePill(theme: ThemeChip) {
    val bgColor = if (theme.isGratitude) SageContainer else WarmCard
    val textColor = if (theme.isGratitude) DarkSageText else DarkInkText
    
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (theme.isGratitude) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = theme.label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor
        )
    }
}
