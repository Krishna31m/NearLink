package com.nearlink.features.nearby.domain.model

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

data class NearbyUserClusterItem(
    val user: NearbyUser
) : ClusterItem {
    override fun getPosition(): LatLng = LatLng(user.latitude, user.longitude)
    override fun getTitle(): String = user.displayName
    override fun getSnippet(): String = user.bio
    override fun getZIndex(): Float? = null
}
