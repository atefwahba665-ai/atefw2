package com.example.data.remote

import com.example.util.DeliveryUtils
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

@JsonClass(generateAdapter = true)
data class NominatimPlace(
    @Json(name = "lat") val lat: String = "",
    @Json(name = "lon") val lon: String = "",
    @Json(name = "display_name") val displayName: String = ""
)

@JsonClass(generateAdapter = true)
data class NominatimReverseResponse(
    @Json(name = "display_name") val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class OsrmRouteResponse(
    @Json(name = "routes") val routes: List<OsrmRoute> = emptyList()
)

@JsonClass(generateAdapter = true)
data class OsrmRoute(
    @Json(name = "distance") val distanceMeters: Double = 0.0,
    @Json(name = "duration") val durationSeconds: Double = 0.0,
    @Json(name = "geometry") val geometry: OsrmGeometry? = null
)

@JsonClass(generateAdapter = true)
data class OsrmGeometry(
    @Json(name = "coordinates") val coordinates: List<List<Double>> = emptyList()
)

interface NominatimApi {
    @GET("search")
    suspend fun searchPlace(
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("accept-language") lang: String = "ar",
        @Query("countrycodes") countryCodes: String = "eg",
        @Query("limit") limit: Int = 5
    ): List<NominatimPlace>

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "json",
        @Query("accept-language") lang: String = "ar"
    ): NominatimReverseResponse
}

interface OsrmApi {
    @GET("route/v1/driving/{coords}")
    suspend fun getDrivingRoute(
        @Path("coords") coords: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson"
    ): OsrmRouteResponse
}

data class RouteCalculationResult(
    val distanceKm: Double,
    val durationMinutes: Int,
    val polylineLatLng: List<Pair<Double, Double>>,
    val isEstimated: Boolean
)

class RoutingRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "AtefWahbaDeliveryApp/1.0 (Android)")
                .build()
            chain.proceed(req)
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val nominatimApi: NominatimApi = Retrofit.Builder()
        .baseUrl("https://nominatim.openstreetmap.org/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(NominatimApi::class.java)

    private val osrmApi: OsrmApi = Retrofit.Builder()
        .baseUrl("https://router.project-osrm.org/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OsrmApi::class.java)

    suspend fun searchPlaces(query: String): Result<List<NominatimPlace>> = runCatching {
        nominatimApi.searchPlace(query.trim())
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): String? = runCatching {
        val full = nominatimApi.reverseGeocode(lat, lng).displayName
        full?.split(",")?.take(3)?.joinToString("،")?.trim()
    }.getOrNull()

    suspend fun calculateRoute(
        pickupLat: Double,
        pickupLng: Double,
        dropoffLat: Double,
        dropoffLng: Double
    ): RouteCalculationResult {
        val osrmAttempt = runCatching {
            val coordsParam = "$pickupLng,$pickupLat;$dropoffLng,$dropoffLat"
            val response = osrmApi.getDrivingRoute(coordsParam)
            val route = response.routes.firstOrNull() ?: error("No OSRM route")
            val km = DeliveryUtils.round2(route.distanceMeters / 1000.0)
            val mins = max(1, (route.durationSeconds / 60.0).roundToInt())
            val pts = route.geometry?.coordinates
                ?.mapNotNull { pair ->
                    if (pair.size >= 2) Pair(pair[1], pair[0]) else null
                } ?: emptyList()
            RouteCalculationResult(km, mins, pts, isEstimated = false)
        }
        return osrmAttempt.getOrElse {
            val approxKm = DeliveryUtils.round2(
                DeliveryUtils.haversineKm(pickupLat, pickupLng, dropoffLat, dropoffLng) * 1.25
            )
            val mins = max(2, (approxKm * 2.0).roundToInt())
            RouteCalculationResult(
                distanceKm = approxKm,
                durationMinutes = mins,
                polylineLatLng = listOf(pickupLat to pickupLng, dropoffLat to dropoffLng),
                isEstimated = true
            )
        }
    }
}
