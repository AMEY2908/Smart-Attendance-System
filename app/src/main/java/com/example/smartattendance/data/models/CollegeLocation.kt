package com.example.smartattendance.data.models

data class CollegeLocation(
    val name: String,
    val building: String,
    val roomNumber: String? = null,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadius: Float = 50f  // 50 meters default
)

object CollegeLocations {
    val locations = listOf(
        CollegeLocation(
            name = "CS Building",
            building = "Computer Science Block",
            latitude = 28.6139,
            longitude = 77.2090,
            geofenceRadius = 100f
        ),
        CollegeLocation(
            name = "IT Building",
            building = "Information Technology Block",
            latitude = 28.6145,
            longitude = 77.2085,
            geofenceRadius = 100f
        ),
        CollegeLocation(
            name = "Main Library",
            building = "Central Library",
            latitude = 28.6135,
            longitude = 77.2095,
            geofenceRadius = 80f
        ),
        CollegeLocation(
            name = "Administrative Block",
            building = "Admin Office",
            latitude = 28.6140,
            longitude = 77.2080,
            geofenceRadius = 60f
        )
    )

    fun isWithinCampus(latitude: Double, longitude: Double): Boolean {
        return locations.any { location ->
            val distance = calculateDistance(
                latitude, longitude,
                location.latitude, location.longitude
            )
            distance <= location.geofenceRadius
        }
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        android.location.Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }
}