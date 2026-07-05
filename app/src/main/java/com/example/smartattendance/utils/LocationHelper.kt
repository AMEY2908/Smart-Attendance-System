package com.example.smartattendance.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    suspend fun getCurrentLocation(): Location? {
        return try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return null
            }

            // Fix: Use suspendCancellableCoroutine instead of await()
            suspendCancellableCoroutine { continuation ->
                fusedLocationClient.lastLocation
                    .addOnSuccessListener { location ->
                        continuation.resume(location)
                    }
                    .addOnFailureListener { exception ->
                        continuation.resume(null)
                    }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun isWithinGeofence(
        currentLat: Double,
        currentLng: Double,
        centerLat: Double = 28.6139,  // College coordinates
        centerLng: Double = 77.2090,
        radiusMeters: Float = 100f
    ): Boolean {
        val results = FloatArray(1)
        Location.distanceBetween(currentLat, currentLng, centerLat, centerLng, results)
        return results[0] <= radiusMeters
    }
}