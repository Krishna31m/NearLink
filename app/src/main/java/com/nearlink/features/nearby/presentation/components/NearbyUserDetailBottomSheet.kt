package com.nearlink.features.nearby.presentation.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nearlink.features.nearby.domain.model.NearbyUser
import com.nearlink.core.utils.GeoHashUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyUserDetailBottomSheet(
    user: NearbyUser,
    onDismiss: () -> Unit,
    onChat: (String) -> Unit,
    onProfile: (String) -> Unit,
    onAddFriend: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = Color(0xFF1A1A2E),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Image
            Box {
                AsyncImage(
                    model = user.profileImageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Color.Gray)
                        .clickable { onProfile(user.userId) },
                    contentScale = ContentScale.Crop
                )
                if (user.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00E676))
                            .border(3.dp, Color(0xFF1A1A2E), CircleShape)
                            .align(Alignment.BottomEnd)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "\${user.displayName}, \${user.age}",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            
            Text(
                text = "@\${user.username}",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color(0xFF7C4DFF)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "\${GeoHashUtils.formatDistance(user.distanceKm)} away",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "•",
                    color = Color.White.copy(alpha = 0.4f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (user.isOnline) "Active now" else "Active \${formatLastSeen(user.lastActive)}",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            if (user.bio.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = user.bio,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(Modifier.height(32.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { onChat(user.userId) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Chat")
                }
                
                OutlinedButton(
                    onClick = { onAddFriend(user.userId) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Friend")
                }
            }
        }
    }
}

private fun formatLastSeen(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000 -> "just now"
        diff < 3600_000 -> "\${diff / 60_000}m ago"
        diff < 86400_000 -> "\${diff / 3600_000}h ago"
        else -> "\${diff / 86400_000}d ago"
    }
}
