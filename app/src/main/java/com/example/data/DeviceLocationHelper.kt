package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DeviceGeoPoint(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float = 0f,
    val providerLabel: String = "GPS",
    val countryCode: String? = null
)

object DeviceLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): DeviceGeoPoint? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val providers = buildList {
            if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(0, LocationManager.FUSED_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.PASSIVE_PROVIDER)
            }
        }

        // 1. Check freshest cached last-known location across enabled providers
        val bestLastKnown: Location? = providers
            .mapNotNull { provider -> runCatching { lm.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        if (bestLastKnown != null && (System.currentTimeMillis() - bestLastKnown.time) < 2 * 60_000L) {
            return bestLastKnown.toDeviceGeoPoint()
        }

        // 2. Request a fresh fix from the best available active provider
        val activeProvider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
        if (activeProvider != null) {
            val fresh = requestSingleFix(context, lm, activeProvider)
            if (fresh != null) return fresh.toDeviceGeoPoint()
        }

        // 3. Fallback to older last-known location if fresh fix timed out
        return bestLastKnown?.toDeviceGeoPoint()
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        lm: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                lm.getCurrentLocation(
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { lm.removeUpdates(this) }
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
            runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /**
     * Starts foreground-only real-time location updates while the app UI is active.
     * Returns a stop callback that unregisters the listener immediately on dispose.
     */
    @SuppressLint("MissingPermission")
    fun startLiveLocationUpdates(
        context: Context,
        minTimeMs: Long = 8_000L,
        minDistanceM: Float = 25f,
        onLocationUpdate: (DeviceGeoPoint) -> Unit
    ): () -> Unit {
        if (!hasLocationPermission(context)) return {}
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return {}

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onLocationUpdate(location.toDeviceGeoPoint())
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        val targetProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            } else {
                if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                    add(LocationManager.GPS_PROVIDER)
                }
                if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                    add(LocationManager.NETWORK_PROVIDER)
                }
            }
        }

        targetProviders.forEach { provider ->
            runCatching {
                lm.requestLocationUpdates(
                    provider,
                    minTimeMs,
                    minDistanceM,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }

        return {
            runCatching { lm.removeUpdates(listener) }
        }
    }

    private fun Location.toDeviceGeoPoint(): DeviceGeoPoint {
        val label = when (provider) {
            LocationManager.GPS_PROVIDER -> "GPS"
            LocationManager.NETWORK_PROVIDER -> "Rete"
            else -> "Posizione"
        }
        return DeviceGeoPoint(
            lat = latitude,
            lng = longitude,
            accuracyMeters = accuracy,
            providerLabel = label
        )
    }

    /**
     * Resolves ISO-2 country code (e.g. IT, ES, PT, PL, RO, BR, MX) from real-time GPS coordinates.
     * Uses Android Geocoder on IO dispatcher with a fast timeout and geographic fallback so emulators
     * or offline areas still detect the country accurately.
     */
    suspend fun resolveCountryCode(context: Context, lat: Double, lng: Double): String? {
        val geocoded = withTimeoutOrNull(1800L) {
            withContext(Dispatchers.IO) {
                runCatching {
                    if (!Geocoder.isPresent()) return@runCatching null
                    val geocoder = Geocoder(context, Locale.US)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lng, 1) { addresses ->
                                val code = addresses.firstOrNull()?.countryCode?.uppercase(Locale.US)
                                if (cont.isActive) cont.resume(code)
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lng, 1)
                            ?.firstOrNull()
                            ?.countryCode
                            ?.uppercase(Locale.US)
                    }
                }.getOrNull()
            }
        }
        if (!geocoded.isNullOrBlank() && geocoded.length == 2) {
            return geocoded
        }
        return approximateSupportedCountry(lat, lng)
    }

    private fun approximateSupportedCountry(lat: Double, lng: Double): String? {
        // Portugal (mainland + Madeira + Azores)
        if ((lat in 36.8..42.2 && lng in -9.6..-6.15) ||
            (lat in 32.3..33.2 && lng in -17.5..-16.2) ||
            (lat in 36.9..39.9 && lng in -31.5..-24.8)
        ) return "PT"
        // Spain (mainland + Balearic + Canary Islands)
        if ((lat in 35.9..43.9 && lng in -9.4..4.4) ||
            (lat in 27.5..29.5 && lng in -18.3..-13.2)
        ) return "ES"
        // Italy
        if (lat in 36.4..47.2 && lng in 6.5..18.8) return "IT"
        // Poland
        if (lat in 49.0..54.9 && lng in 14.0..24.2) return "PL"
        // Romania
        if (lat in 43.6..48.3 && lng in 20.2..29.8) return "RO"
        // Brazil
        if (lat in -34.0..5.5 && lng in -74.0..-34.5) return "BR"
        // Mexico
        if (lat in 14.4..32.8 && lng in -118.5..-86.5) return "MX"
        return null
    }

    /** Haversine distance in kilometers between two WGS84 coordinates. */
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
