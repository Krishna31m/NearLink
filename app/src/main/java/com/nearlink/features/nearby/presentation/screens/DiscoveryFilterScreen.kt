package com.nearlink.features.nearby.presentation.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nearlink.features.nearby.domain.model.DiscoveryRadius
import com.nearlink.features.nearby.presentation.viewmodel.DiscoveryFilterViewModel
import com.nearlink.features.nearby.presentation.viewmodel.FilterUiState
import com.nearlink.features.nearby.presentation.viewmodel.FilterAction
import com.nearlink.features.nearby.presentation.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoveryFilterScreen(
    onNavigateBack: () -> Unit,
    viewModel: DiscoveryFilterViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onNavigateBack()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A14))
            .statusBarsPadding()
    ) {
        // Top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
            Text("Discovery Filters", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            TextButton(
                onClick = { viewModel.onAction(FilterAction.ResetFilter) }
            ) {
                Text("Reset", color = Color(0xFF6C63FF))
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Radius section
            FilterSection(title = "Distance") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiscoveryRadius.values().forEach { radius ->
                        RadiusChip(
                            radius = radius,
                            selected = uiState.filter.radius == radius,
                            onClick = { viewModel.onAction(FilterAction.SetRadius(radius)) }
                        )
                    }
                }
            }

            Divider(color = Color(0xFF1E1E30), modifier = Modifier.padding(vertical = 16.dp))

            // Age range section
            FilterSection(title = "Age Range: ${uiState.filter.minAge} - ${uiState.filter.maxAge}") {
                RangeSlider(
                    value = uiState.filter.minAge.toFloat()..uiState.filter.maxAge.toFloat(),
                    onValueChange = { range ->
                        viewModel.onAction(FilterAction.SetMinAge(range.start.toInt()))
                        viewModel.onAction(FilterAction.SetMaxAge(range.endInclusive.toInt()))
                    },
                    valueRange = 18f..60f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF6C63FF),
                        activeTrackColor = Color(0xFF6C63FF),
                        inactiveTrackColor = Color(0xFF2A2A4A)
                    )
                )
            }

            Divider(color = Color(0xFF1E1E30), modifier = Modifier.padding(vertical = 16.dp))

            // Online only toggle
            FilterSection(title = "Online Status") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Show online only", color = Color.White, fontSize = 15.sp)
                        Text("Only see users currently active", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                    }
                    Switch(
                        checked = uiState.filter.showOnlineOnly,
                        onCheckedChange = { viewModel.onAction(FilterAction.ToggleOnlineOnly(it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF6C63FF),
                            uncheckedTrackColor = Color(0xFF2A2A4A)
                        )
                    )
                }
            }

            Divider(color = Color(0xFF1E1E30), modifier = Modifier.padding(vertical = 16.dp))

            // Interests section
            FilterSection(title = "Interests") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.availableInterests.forEach { interest ->
                        val selected = interest in uiState.filter.interests
                        InterestChip(
                            text = interest,
                            selected = selected,
                            onClick = { viewModel.onAction(FilterAction.ToggleInterest(interest)) }
                        )
                    }
                }
                if (uiState.filter.interests.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${uiState.filter.interests.size} selected",
                        color = Color(0xFF6C63FF),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(100.dp))
        }

        // Save button
        Box(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Button(
                onClick = { viewModel.onAction(FilterAction.SaveFilter) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF)),
                shape = RoundedCornerShape(18.dp),
                enabled = !uiState.isLoading
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Apply Filters", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            title,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
        Spacer(Modifier.height(12.dp))
        content()
    }
}
