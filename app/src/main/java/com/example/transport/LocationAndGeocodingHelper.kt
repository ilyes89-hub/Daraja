package com.example.transport

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.i18n.AlgeriaWilayas
import com.example.security.EncryptedAcademicCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class StudentGpsLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val communeFr: String? = null,
    val communeAr: String? = null,
    val wilayaFr: String? = null,
    val wilayaAr: String? = null,
    val wilayaCode: String? = null,
    val provider: String = "gps"
)

data class CachedGeoPoint(
    val lat: Double,
    val lng: Double
)

/**
 * Zero-dependency GPS location, Android Geocoder reverse-geocoding, and polite
 * HTTPS Nominatim geocoding helper with AES-GCM encrypted local coordinate caching.
 */
object LocationAndGeocodingHelper {

    private const val NOMINATIM_HOST = "nominatim.openstreetmap.org"
    private const val USER_AGENT = "DarajaStudentApp/1.0"
    private const val MIN_NOMINATIM_SPACING_MS = 1_100L

    private val nominatimClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addNetworkInterceptor { chain ->
                val url = chain.request().url
                if (!url.isHttps || !url.host.equals(NOMINATIM_HOST, ignoreCase = true)) {
                    throw SecurityException("Blocked non-Nominatim host: ${url.host}")
                }
                chain.proceed(chain.request())
            }
            .build()
    }

    private val nominatimMutex = Mutex()
    @Volatile
    private var lastNominatimCallMs: Long = 0L

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Fetches the most accurate available GPS/Network location and reverse-geocodes
     * the exact Algerian Commune & Wilaya (AR + FR), falling back to the student's wilaya code.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocationAndPlace(
        context: Context,
        fallbackWilayaCode: String?
    ): StudentGpsLocation? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission(context)) return@withContext null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null

        val bestLastKnown = pickBestLastKnownLocation(context, lm)
        val fresh = withTimeoutOrNull(8_000L) {
            requestFreshSingleLocation(context, lm)
        }

        val chosen = when {
            fresh != null -> fresh
            bestLastKnown != null -> bestLastKnown
            else -> null
        } ?: return@withContext null

        val (communeFr, wilayaFr) = reverseGeocodePlace(context, chosen.latitude, chosen.longitude, Locale("fr", "DZ"))
        val (communeAr, wilayaAr) = reverseGeocodePlace(context, chosen.latitude, chosen.longitude, Locale("ar", "DZ"))

        val matchedWilayaCode = matchWilayaCode(wilayaFr, wilayaAr) ?: fallbackWilayaCode
        val resolvedFr = wilayaFr ?: AlgeriaWilayas.resolveName(matchedWilayaCode, isArabic = false)
        val resolvedAr = wilayaAr ?: AlgeriaWilayas.resolveName(matchedWilayaCode, isArabic = true)

        StudentGpsLocation(
            latitude = chosen.latitude,
            longitude = chosen.longitude,
            accuracyMeters = if (chosen.hasAccuracy()) chosen.accuracy else null,
            communeFr = communeFr,
            communeAr = communeAr,
            wilayaFr = resolvedFr,
            wilayaAr = resolvedAr,
            wilayaCode = matchedWilayaCode,
            provider = chosen.provider ?: "location"
        )
    }

    @SuppressLint("MissingPermission")
    private fun pickBestLastKnownLocation(context: Context, lm: LocationManager): Location? {
        val candidates = mutableListOf<Location>()
        val providers = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                add(LocationManager.GPS_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        for (p in providers) {
            try {
                if (lm.isProviderEnabled(p)) {
                    lm.getLastKnownLocation(p)?.let { candidates.add(it) }
                }
            } catch (_: Exception) {
                // Provider unavailable
            }
        }
        return candidates.maxWithOrNull(
            compareBy<Location> { it.time / 60_000L }.thenBy { -(it.accuracy.takeIf { a -> a > 0f } ?: 9999f) }
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshSingleLocation(context: Context, lm: LocationManager): Location? {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val preferredProvider = when {
            hasFine && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) -> LocationManager.GPS_PROVIDER
            runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) -> LocationManager.NETWORK_PROVIDER
            else -> return null
        }

        return suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancelSignal = CancellationSignal()
                cont.invokeOnCancellation { cancelSignal.cancel() }
                try {
                    lm.getCurrentLocation(
                        preferredProvider,
                        cancelSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { lm.removeUpdates(this) }
                        if (cont.isActive) cont.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
                cont.invokeOnCancellation {
                    runCatching { lm.removeUpdates(listener) }
                }
                try {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(preferredProvider, listener, Looper.getMainLooper())
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private suspend fun reverseGeocodePlace(
        context: Context,
        lat: Double,
        lng: Double,
        locale: Locale
    ): Pair<String?, String?> {
        if (!Geocoder.isPresent()) return null to null
        val geocoder = Geocoder(context, locale)
        val addresses: List<Address> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } ?: emptyList()
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1).orEmpty()
            }
        } catch (_: Exception) {
            emptyList()
        }

        val addr = addresses.firstOrNull() ?: return null to null
        val commune = addr.locality?.takeIf { it.isNotBlank() }
            ?: addr.subLocality?.takeIf { it.isNotBlank() }
            ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
        val wilaya = addr.adminArea?.takeIf { it.isNotBlank() }
            ?.replace(Regex("(?i)wilaya\\s+d[e'\\u2019]\\s*"), "")
            ?.replace(Regex("ولاية\\s+"), "")
            ?.trim()
        return commune to wilaya
    }

    private fun matchWilayaCode(wilayaFr: String?, wilayaAr: String?): String? {
        val frNorm = wilayaFr?.lowercase(Locale.ROOT)?.trim()
        val arNorm = wilayaAr?.trim()
        return AlgeriaWilayas.ALL.firstOrNull { w ->
            (!frNorm.isNullOrBlank() && (w.nameFr.lowercase(Locale.ROOT).contains(frNorm) || frNorm.contains(w.nameFr.lowercase(Locale.ROOT)))) ||
                (!arNorm.isNullOrBlank() && (w.nameAr.contains(arNorm) || arNorm.contains(w.nameAr)))
        }?.code?.toString()
    }

    /**
     * Nominatim OpenStreetMap geocoding with polite rate limiting, required User-Agent,
     * and AES-GCM encrypted local caching so repeated views are instant and offline-ready.
     */
    suspend fun geocodePlaceWithCache(
        cache: EncryptedAcademicCache,
        placeQuery: String,
        wilayaHint: String? = null
    ): CachedGeoPoint? = withContext(Dispatchers.IO) {
        val clean = placeQuery.trim()
        if (clean.length < 2) return@withContext null

        val fullQuery = buildString {
            append(clean)
            if (!wilayaHint.isNullOrBlank() && !clean.contains(wilayaHint, ignoreCase = true)) {
                append(", ").append(wilayaHint)
            }
            append(", Algeria")
        }
        val cacheKey = fullQuery.lowercase(Locale.ROOT)
        val cacheMap = loadGeocodeCache(cache)
        cacheMap[cacheKey]?.let { return@withContext it }

        val encoded = URLEncoder.encode(fullQuery, Charsets.UTF_8.name())
        val url = "https://$NOMINATIM_HOST/search?format=json&limit=1&countrycodes=dz&q=$encoded"

        val result = nominatimMutex.withLock {
            val freshMap = loadGeocodeCache(cache)
            freshMap[cacheKey]?.let { return@withLock it }

            val elapsed = System.currentTimeMillis() - lastNominatimCallMs
            if (elapsed in 0 until MIN_NOMINATIM_SPACING_MS) {
                delay(MIN_NOMINATIM_SPACING_MS - elapsed)
            }
            lastNominatimCallMs = System.currentTimeMillis()

            try {
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
                nominatimClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withLock null
                    val body = resp.body?.string().orEmpty()
                    val arr = JSONArray(body)
                    val first = arr.optJSONObject(0) ?: return@withLock null
                    val lat = first.optString("lat").toDoubleOrNull() ?: return@withLock null
                    val lng = first.optString("lon").toDoubleOrNull() ?: return@withLock null
                    if (!lat.isFinite() || !lng.isFinite()) return@withLock null
                    val point = CachedGeoPoint(lat, lng)
                    freshMap[cacheKey] = point
                    saveGeocodeCache(cache, freshMap)
                    point
                }
            } catch (_: Exception) {
                null
            }
        }
        result
    }

    private fun loadGeocodeCache(cache: EncryptedAcademicCache): MutableMap<String, CachedGeoPoint> {
        val raw = cache.getGeocodedLocationsJson() ?: return mutableMapOf()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, CachedGeoPoint>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val entry = obj.optJSONObject(k) ?: continue
                val lat = entry.optDouble("lat", Double.NaN)
                val lng = entry.optDouble("lng", Double.NaN)
                if (lat.isFinite() && lng.isFinite()) {
                    map[k] = CachedGeoPoint(lat, lng)
                }
            }
            map
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun saveGeocodeCache(cache: EncryptedAcademicCache, map: Map<String, CachedGeoPoint>) {
        // Cap cache to 120 entries
        val trimmed = map.entries.toList().takeLast(120)
        val obj = JSONObject()
        trimmed.forEach { (k, pt) ->
            obj.put(
                k,
                JSONObject().apply {
                    put("lat", pt.lat)
                    put("lng", pt.lng)
                }
            )
        }
        cache.saveGeocodedLocationsJson(obj.toString())
    }
}
