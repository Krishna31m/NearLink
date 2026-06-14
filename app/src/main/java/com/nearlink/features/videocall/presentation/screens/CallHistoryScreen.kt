package com.nearlink.features.videocall.presentation.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

data class CallLog(
    val id: String,
    val userId: String,
    val userName: String,
    val userAvatar: String,
    val timestamp: Long,
    val duration: Long,
    val isVideo: Boolean,
    val isMissed: Boolean,
    val isIncoming: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallHistoryScreen(
    onNavigateToCall: (String, Boolean) -> Unit
) {
    // Mock data for now, should come from ViewModel/Room
    val callLogs = remember {
        listOf(
            CallLog("1", "u1", "Sarah Wilson", "", System.currentTimeMillis() - 3600000, 120, true, false, true),
            CallLog("2", "u2", "Alex Johnson", "", System.currentTimeMillis() - 86400000, 0, false, true, true),
            CallLog("3", "u1", "Sarah Wilson", "", System.currentTimeMillis() - 172800000, 300, true, false, false)
        )
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            TopAppBar(
                title = { Text("Calls", color = Color.White, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A0F))
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            items(callLogs) { log ->
                CallHistoryItem(log = log, onClick = { onNavigateToCall(log.userId, log.isVideo) })
            }
        }
    }
}

@Composable
private fun CallHistoryItem(log: CallLog, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { 
            Text(
                log.userName, 
                color = if (log.isMissed) Color(0xFFF44336) else Color.White,
                fontWeight = FontWeight.SemiBold
            ) 
        },
        supportingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (log.isIncoming) Icons.Default.CallReceived else Icons.Default.CallMade,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (log.duration > 0) formatDuration(log.duration) else "Missed",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        },
        leadingContent = {
            AsyncImage(
                model = log.userAvatar,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Gray)
            )
        },
        trailingContent = {
            IconButton(onClick = onClick) {
                Icon(
                    if (log.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                    contentDescription = null,
                    tint = Color(0xFF7C4DFF)
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

private fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins > 0) "\${mins}m \${secs}s" else "\${secs}s"
}
