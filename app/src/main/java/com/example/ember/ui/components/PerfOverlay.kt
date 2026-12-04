package com.example.ember.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ember.system.PerfMonitor

/** Small live pill: "CPU 34% · GPU 12% · 1.4 GB". Turned on in You → Settings. */
@Composable
fun PerfOverlay(modifier: Modifier = Modifier) {
    val sample by remember { PerfMonitor.samples() }.collectAsState(initial = null)
    val s = sample ?: return
    Text(
        text = "CPU ${s.cpuPercent}% · GPU ${s.gpuPercent?.let { "$it%" } ?: "n/a"} · " +
            "%.1f GB".format(s.ramMb / 1024f),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
