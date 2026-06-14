package com.nearlink.features.nearby.presentation.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import com.nearlink.core.utils.BitmapUtils
import com.nearlink.features.nearby.domain.model.NearbyUser

@Composable
fun NearbyMap(
    nearbyUsers: List<NearbyUser>,
    currentUserLocation: LatLng?,
    onUserClick: (NearbyUser) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(currentUserLocation ?: LatLng(0.0, 0.0), 12f)
    }

    // Center on user location when first acquired
    var hasCentered by remember { mutableStateOf(false) }
    LaunchedEffect(currentUserLocation) {
        if (currentUserLocation != null && !hasCentered) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(currentUserLocation, 14f)
            hasCentered = true
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapStyleOptions = MapStyleOptions("[]") 
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = hasLocationPermission
        )
    ) {
        nearbyUsers.forEach { user ->
            UserMarker(
                user = user,
                onClick = { onUserClick(user) }
            )
        }
    }
}

@Composable
private fun UserMarker(
    user: NearbyUser,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var markerIcon by remember(user.userId) { mutableStateOf<com.google.android.gms.maps.model.BitmapDescriptor?>(null) }
    
    LaunchedEffect(user.profileImageUrl, user.isOnline) {
        markerIcon = BitmapUtils.getUserMarkerIcon(context, user.profileImageUrl, user.isOnline)
    }

    val markerState = remember(user.latitude, user.longitude) {
        MarkerState(position = LatLng(user.latitude, user.longitude))
    }

    if (markerIcon != null) {
        Marker(
            state = markerState,
            icon = markerIcon,
            onClick = {
                onClick()
                true
            }
        )
    }
}
