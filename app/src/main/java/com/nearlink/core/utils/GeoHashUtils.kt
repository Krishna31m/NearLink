package com.nearlink.core.utils

import kotlin.math.*

object GeoHashUtils {

    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private val BITS = intArrayOf(16, 8, 4, 2, 1)

    fun encode(latitude: Double, longitude: Double, precision: Int = 9): String {
        var minLat = -90.0; var maxLat = 90.0
        var minLon = -180.0; var maxLon = 180.0
        val geohash = StringBuilder()
        var isEven = true
        var bit = 0
        var ch = 0

        while (geohash.length < precision) {
            val mid: Double
            if (isEven) {
                mid = (minLon + maxLon) / 2
                if (longitude > mid) { ch = ch or BITS[bit]; minLon = mid } else maxLon = mid
            } else {
                mid = (minLat + maxLat) / 2
                if (latitude > mid) { ch = ch or BITS[bit]; minLat = mid } else maxLat = mid
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                geohash.append(BASE32[ch])
                bit = 0; ch = 0
            }
        }
        return geohash.toString()
    }

    fun decode(geohash: String): Pair<Double, Double> {
        var minLat = -90.0; var maxLat = 90.0
        var minLon = -180.0; var maxLon = 180.0
        var isEven = true

        for (c in geohash) {
            val cd = BASE32.indexOf(c)
            for (i in 4 downTo 0) {
                val mask = BITS[4 - i]
                if (isEven) {
                    if (cd and mask != 0) minLon = (minLon + maxLon) / 2
                    else maxLon = (minLon + maxLon) / 2
                } else {
                    if (cd and mask != 0) minLat = (minLat + maxLat) / 2
                    else maxLat = (minLat + maxLat) / 2
                }
                isEven = !isEven
            }
        }
        return Pair((minLat + maxLat) / 2, (minLon + maxLon) / 2)
    }

    fun getNeighbors(geohash: String): List<String> {
        val (lat, lon) = decode(geohash)
        val precision = geohash.length
        val latErr = latError(precision)
        val lonErr = lonError(precision)

        val n = encode(lat + 2 * latErr, lon, precision)
        val s = encode(lat - 2 * latErr, lon, precision)
        val e = encode(lat, lon + 2 * lonErr, precision)
        val w = encode(lat, lon - 2 * lonErr, precision)
        val ne = encode(lat + 2 * latErr, lon + 2 * lonErr, precision)
        val nw = encode(lat + 2 * latErr, lon - 2 * lonErr, precision)
        val se = encode(lat - 2 * latErr, lon + 2 * lonErr, precision)
        val sw = encode(lat - 2 * latErr, lon - 2 * lonErr, precision)

        return listOf(geohash, n, s, e, w, ne, nw, se, sw)
    }

    fun getPrecisionForRadius(radiusKm: Double): Int = when {
        radiusKm <= 0.6 -> 6
        radiusKm <= 2.4 -> 5
        radiusKm <= 20.0 -> 4
        radiusKm <= 160.0 -> 3
        else -> 2
    }

    private fun latError(precision: Int): Double {
        val bits = precision * 5
        val latBits = bits / 2
        return 90.0 / (1L shl latBits)
    }

    private fun lonError(precision: Int): Double {
        val bits = precision * 5
        val lonBits = bits - bits / 2
        return 180.0 / (1L shl lonBits)
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
        distanceKm(lat1, lon1, lat2, lon2) * 1000.0

    fun formatDistance(distanceKm: Double): String = when {
        distanceKm < 0.1 -> "< 100m"
        distanceKm < 1.0 -> "${(distanceKm * 1000).toInt()}m"
        distanceKm < 10.0 -> String.format("%.1f km", distanceKm)
        else -> "${distanceKm.toInt()} km"
    }

    fun approximateDistance(distanceKm: Double): String = when {
        distanceKm < 0.5 -> "Very close"
        distanceKm < 1.0 -> "< 1 km"
        distanceKm < 2.0 -> "~ 1 km"
        distanceKm < 5.0 -> "2–5 km"
        distanceKm < 10.0 -> "5–10 km"
        distanceKm < 25.0 -> "10–25 km"
        else -> "> 25 km"
    }
}
