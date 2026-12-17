package com.example.smartattendance.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@javax.inject.Singleton
class LocationRepository @Inject constructor(@ApplicationContext private val context: Context) {
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): Location {
        check(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            "Allow precise location permission and retry."
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        check(LocationManagerCompat.isLocationEnabled(manager)) { "Turn on location services and retry." }
        val location = withTimeoutOrNull(20000L) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellation = CancellationTokenSource()
                continuation.invokeOnCancellation { cancellation.cancel() }
                LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
                    .addOnSuccessListener { if (continuation.isActive) continuation.resume(it) }
                    .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
                    .addOnCanceledListener { if (continuation.isActive) continuation.resume(null) }
            }
        } ?: error("Could not obtain your location. Move near a window or outdoors and retry with a fresh QR code.")
        check(location.latitude.isFinite() && location.longitude.isFinite() && location.latitude in -90.0..90.0 && location.longitude in -180.0..180.0) { "Invalid location fix. Please retry." }
        check(!androidx.core.location.LocationCompat.isMock(location)) { "Turn off mock locations and retry." }
        val age = android.os.SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        check(age in 0L..30_000_000_000L && System.currentTimeMillis() - location.time in -10000L..30000L) {
            "Location is out of date. Check device time and retry."
        }
        check(location.hasAccuracy() && location.accuracy > 0 && location.accuracy <= 50f) {
            "Location accuracy must be within 50 m. Move near a window and retry."
        }
        verifyMovement(location)
        return location
    }

    private var previous: Location? = null

    @Synchronized
    private fun verifyMovement(fix: Location) {
        previous?.let { last ->
            val seconds = (fix.elapsedRealtimeNanos - last.elapsedRealtimeNanos) / 1e9
            val allowance = last.accuracy + fix.accuracy + 80 * seconds
            check(seconds >= 0 && (seconds > 120 || last.distanceTo(fix) <= allowance)) {
                "Location changed unexpectedly. Wait for a stable reading and retry."
            }
        }
        previous = Location(fix)
    }
}
