package com.nearlink.features.profile.presentation.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.profile.domain.model.UserProfile
import com.nearlink.features.profile.presentation.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    userId: String? = null,
    onNavigateToEdit: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(userId) {
        viewModel.loadProfile(userId)
    }

    Scaffold(
        containerColor = Color(0xFF0A0A0F)
    ) { padding ->
        uiState.profile?.let { profile ->
            ProfileContent(
                profile = profile,
                isMe = uiState.isMyProfile,
                onEdit = onNavigateToEdit,
                onSettings = onNavigateToSettings,
                modifier = Modifier.padding(padding)
            )
        } ?: run {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF7C4DFF))
            }
        }
    }
}

@Composable
private fun ProfileContent(
    profile: UserProfile,
    isMe: Boolean,
    onEdit: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Header with Cover and Avatar
        Box(modifier = Modifier.height(280.dp).fillMaxWidth()) {
            AsyncImage(
                model = profile.coverImageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentScale = ContentScale.Crop
            )
            
            // Gradient Overlay
            Box(
                Modifier.fillMaxWidth().height(220.dp).background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF0A0A0F)))
                )
            )

            // Avatar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp)
                    .size(110.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color(0xFF0A0A0F), CircleShape)
                    .background(Color.Gray)
            ) {
                AsyncImage(
                    model = profile.profileImageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            
            if (isMe) {
                IconButton(
                    onClick = onSettings,
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(Color.Black.copy(0.4f), CircleShape)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                }
            }
        }

        // Profile Info
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        profile.fullName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text("@\${profile.username}", color = Color(0xFF7C4DFF), fontWeight = FontWeight.Medium)
                }
                
                if (isMe) {
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF161622))
                    ) {
                        Text("Edit Profile")
                    }
                } else {
                    Button(
                        onClick = {},
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))
                    ) {
                        Text("Connect")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            
            Text(profile.bio, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            
            Spacer(Modifier.height(20.dp))

            // Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                StatItem("Friends", profile.friendCount.toString())
                StatItem("Posts", profile.postCount.toString())
                StatItem("Age", profile.age.toString())
            }

            Spacer(Modifier.height(24.dp))

            // Details
            DetailItem(Icons.Default.LocationOn, profile.city)
            DetailItem(Icons.Default.Work, profile.collegeOrJob)
            DetailItem(Icons.Default.Favorite, profile.relationshipStatus.displayName)
            
            Spacer(Modifier.height(24.dp))
            
            // Interests
            Text("Interests", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profile.interests.forEach { interest ->
                    Surface(
                        color = Color(0xFF161622),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color(0xFF2A2A4A))
                    ) {
                        Text(
                            interest,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            // Gallery
            Text("Gallery", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(profile.galleryImages) { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier.size(150.dp).clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            
            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column {
        Text(value, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
        Text(label, color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun DetailItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    if (text.isNotBlank() && text != "Unspecified") {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
            Icon(icon, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}
