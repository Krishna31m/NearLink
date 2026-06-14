package com.nearlink.features.profile.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nearlink.core.ui.components.OnlineIndicator
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nearlink.features.profile.domain.model.UserProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileCard(
    profile: UserProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(100, easing = FastOutSlowInEasing),
        label = "card_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(NearLinkColors.GlassBorder, Color.Transparent)
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .background(NearLinkColors.SurfaceVariant)
            .clickable {
                pressed = true
                onClick()
            }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                if (profile.coverImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = profile.coverImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        NearLinkColors.Primary.copy(0.4f),
                                        NearLinkColors.Secondary.copy(0.3f)
                                    )
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, NearLinkColors.SurfaceVariant)
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .offset(y = (-24).dp)
            ) {
                AsyncImage(
                    model = profile.profileImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(2.dp, PrimaryGradient, CircleShape)
                )
                if (profile.isOnline) {
                    OnlineIndicator(
                        isOnline = true,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        size = 12.dp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .offset(y = (-18).dp)
            ) {
                Text(
                    text = profile.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NearLinkColors.OnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${profile.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NearLinkColors.Primary,
                    maxLines = 1
                )

                if (profile.bio.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearLinkColors.OnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }

                if (profile.city.isNotBlank() || profile.age > 0) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (profile.city.isNotBlank()) {
                            Text(
                                text = "📍 ${profile.city}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearLinkColors.OnSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        if (profile.age > 0) {
                            Text(
                                text = "${profile.age}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearLinkColors.OnSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (profile.hobbies.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        profile.hobbies.take(3).forEach { hobby ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NearLinkColors.Primary.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = hobby,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NearLinkColors.PrimaryVariant,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        if (profile.hobbies.size > 3) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NearLinkColors.SurfaceVariant)
                                    .border(1.dp, NearLinkColors.GlassBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "+${profile.hobbies.size - 3}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NearLinkColors.OnSurfaceVariant,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
