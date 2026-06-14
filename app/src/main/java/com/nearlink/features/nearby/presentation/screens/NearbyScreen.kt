package com.nearlink.features.nearby.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.model.LatLng
import com.nearlink.features.nearby.domain.model.*
import com.nearlink.features.nearby.presentation.viewmodel.NearbyViewModel
import com.nearlink.features.nearby.presentation.viewmodel.NearbyUiState
import com.nearlink.features.nearby.presentation.viewmodel.NearbyAction
import com.nearlink.features.nearby.presentation.viewmodel.NearbyEvent
import com.nearlink.features.nearby.presentation.components.*

@Composable
fun NearbyScreen(
    onNavigateToUserDetail: (String) -> Unit,
    onNavigateToChat: (String) -> Unit,
    onNavigateToFilter: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: NearbyViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    var selectedUser by remember { mutableStateOf<NearbyUser?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val bg = perms.getOrDefault(Manifest.permission.ACCESS_BACKGROUND_LOCATION, false)
        if (fine || coarse) viewModel.onAction(NearbyAction.PermissionsGranted(bg))
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            viewModel.onAction(NearbyAction.PermissionsGranted(false))
        }
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collect { event ->
            when (event) {
                is NearbyEvent.NavigateToProfile -> onNavigateToUserDetail(event.userId)
                is NearbyEvent.NavigateToChat -> onNavigateToChat(event.userId)
                else -> {}
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A14))
    ) {
        when (uiState.discoveryMode) {
            DiscoveryMode.MAP -> {
                NearbyMap(
                    nearbyUsers = uiState.nearbyUsers,
                    currentUserLocation = LatLng(uiState.currentUserLat, uiState.currentUserLon),
                    onUserClick = { selectedUser = it }
                )
            }
            DiscoveryMode.CARDS -> {
                LazyRow(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(uiState.nearbyUsers) { user ->
                        NearbyUserCard(
                            user = user,
                            onSendRequest = { viewModel.onAction(NearbyAction.SendFriendRequest(user.userId)) },
                            onQuickMessage = { viewModel.onAction(NearbyAction.OpenChat(user.userId)) },
                            onOpenProfile = { viewModel.onAction(NearbyAction.OpenProfile(user.userId)) }
                        )
                    }
                }
            }
            DiscoveryMode.GRID -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 180.dp, start = 16.dp, end = 16.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.nearbyUsers) { user ->
                        NearbyGridItem(
                            user = user,
                            onOpenProfile = { viewModel.onAction(NearbyAction.OpenProfile(user.userId)) }
                        )
                    }
                }
            }
        }

        NearbyTopBar(
            uiState = uiState,
            onAction = viewModel::onAction,
            onFilterClick = onNavigateToFilter,
            onSettingsClick = onNavigateToSettings,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        NearbyModeBar(
            selected = uiState.discoveryMode,
            onSelect = { viewModel.onAction(NearbyAction.SetDiscoveryMode(it)) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (selectedUser != null) {
            NearbyUserDetailBottomSheet(
                user = selectedUser!!,
                onDismiss = { selectedUser = null },
                onChat = {
                    selectedUser = null
                    viewModel.onAction(NearbyAction.OpenChat(it))
                },
                onProfile = {
                    selectedUser = null
                    viewModel.onAction(NearbyAction.OpenProfile(it))
                },
                onAddFriend = {
                    viewModel.onAction(NearbyAction.SendFriendRequest(it))
                }
            )
        }
    }
}

@Composable
private fun NearbyTopBar(
    uiState: NearbyUiState,
    onAction: (NearbyAction) -> Unit,
    onFilterClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xCC0A0A14), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "NearLink Map",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                )
                Text(
                    text = if (uiState.isLoading) "Refreshing map..." else "${uiState.nearbyUsers.size} users nearby",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E1E30))
                ) {
                    Icon(Icons.Default.Security, contentDescription = "Privacy", tint = Color.White)
                }
                IconButton(
                    onClick = onFilterClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E1E30))
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Filter", tint = Color.White)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Radius Quick Selection
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(DiscoveryRadius.values()) { radius ->
                RadiusChip(
                    radius = radius,
                    selected = uiState.filter.radius == radius,
                    onClick = { onAction(NearbyAction.SetRadius(radius)) }
                )
            }
        }
    }
}

@Composable
private fun NearbyModeBar(
    selected: DiscoveryMode,
    onSelect: (DiscoveryMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
            .padding(horizontal = 40.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF14142A).copy(alpha = 0.95f))
                .border(1.dp, Color(0xFF2A2A4A), RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DiscoveryModeTab(
                mode = DiscoveryMode.MAP,
                selected = selected == DiscoveryMode.MAP,
                label = "Map",
                icon = { Icon(Icons.Default.Map, contentDescription = null, tint = if (selected == DiscoveryMode.MAP) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp)) },
                onClick = { onSelect(DiscoveryMode.MAP) }
            )
            DiscoveryModeTab(
                mode = DiscoveryMode.CARDS,
                selected = selected == DiscoveryMode.CARDS,
                label = "Cards",
                icon = { Icon(Icons.Default.ViewCarousel, contentDescription = null, tint = if (selected == DiscoveryMode.CARDS) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp)) },
                onClick = { onSelect(DiscoveryMode.CARDS) }
            )
            DiscoveryModeTab(
                mode = DiscoveryMode.GRID,
                selected = selected == DiscoveryMode.GRID,
                label = "Grid",
                icon = { Icon(Icons.Default.GridView, contentDescription = null, tint = if (selected == DiscoveryMode.GRID) Color(0xFF6C63FF) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp)) },
                onClick = { onSelect(DiscoveryMode.GRID) }
            )
        }
    }
}
