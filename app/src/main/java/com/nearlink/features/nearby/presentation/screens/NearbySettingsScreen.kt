package com.nearlink.features.nearby.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nearlink.features.nearby.domain.model.VisibilityState
import com.nearlink.features.nearby.presentation.viewmodel.NearbyAction
import com.nearlink.features.nearby.presentation.viewmodel.NearbyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NearbyViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            TopAppBar(
                title = { Text("Location Settings", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A0F))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            Text(
                "Who can see my location?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            VisibilityOption(
                title = "Everyone",
                description = "All users nearby can see you on the map",
                icon = Icons.Default.Public,
                selected = uiState.visibilityState == VisibilityState.EVERYONE,
                onClick = { viewModel.onAction(NearbyAction.SetVisibility(VisibilityState.EVERYONE)) }
            )

            VisibilityOption(
                title = "Friends Only",
                description = "Only your friends can see your location",
                icon = Icons.Default.People,
                selected = uiState.visibilityState == VisibilityState.FRIENDS_ONLY,
                onClick = { viewModel.onAction(NearbyAction.SetVisibility(VisibilityState.FRIENDS_ONLY)) }
            )

            VisibilityOption(
                title = "Selected Friends",
                description = "Only friends you choose can see you",
                icon = Icons.Default.PersonSearch,
                selected = uiState.visibilityState == VisibilityState.SELECTED_FRIENDS,
                onClick = { viewModel.onAction(NearbyAction.SetVisibility(VisibilityState.SELECTED_FRIENDS)) }
            )

            VisibilityOption(
                title = "Ghost Mode",
                description = "Your location won't be shared with anyone",
                icon = Icons.Default.VisibilityOff,
                selected = uiState.visibilityState == VisibilityState.GHOST_MODE,
                onClick = { viewModel.onAction(NearbyAction.SetVisibility(VisibilityState.GHOST_MODE)) }
            )

            Spacer(Modifier.height(32.dp))

            Text(
                "Discovery Preferences",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            PreferenceSwitch(
                title = "Show Age",
                checked = uiState.preferences?.showAge ?: true,
                onCheckedChange = { /* Update logic */ }
            )

            PreferenceSwitch(
                title = "Show Distance",
                checked = uiState.preferences?.showDistance ?: true,
                onCheckedChange = { /* Update logic */ }
            )
        }
    }
}

@Composable
private fun VisibilityOption(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) Color(0xFF1E1E30) else Color.Transparent,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) Color(0xFF7C4DFF) else Color.Gray)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Color.White)
                Text(description, fontSize = 12.sp, color = Color.Gray)
            }
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF7C4DFF))
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF7C4DFF),
                checkedTrackColor = Color(0xFF7C4DFF).copy(alpha = 0.5f)
            )
        )
    }
}
