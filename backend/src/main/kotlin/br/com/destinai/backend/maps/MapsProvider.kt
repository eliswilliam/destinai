package br.com.destinai.backend.maps

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import redis.clients.jedis.JedisPool
import redis.clients.jedis.JedisPoolConfig
import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
data class PlacePredictionDto(
    val placeId: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val category: String = "passeio"
)

@Serializable
data class PlaceDetailDto(
    val placeId: String,
    val name: String,
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double,
    val rating: Double,
    val attribution: String = "Dados de localização: Google Maps / OpenStreetMap"
)

@Serializable
data class RouteEstimateRequest(
    val mode: String = "walking",
    val waypoints: List<WaypointDto>
)

@Serializable
data class WaypointDto(
    val title: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class RouteEstimateResponse(
    val mode: String,
    val totalDistanceMeters: Int,
    val totalDurationSeconds: Int,
    val formattedSummaryPtBr: String,
    val attribution: String = "Rotas calculadas com cache conforme diretrizes do provedor"
)

@Serializable
data class TimeZoneDto(
    val timeZoneId: String,
    val timeZoneNamePtBr: String,
    val rawOffsetSeconds: Int
)

interface MapsProvider {
    fun autocomplete(query: String, language: String = "pt-BR", region: String = "BR"): List<PlacePredictionDto>
    fun placeDetails(placeId: String, language: String = "pt-BR"): PlaceDetailDto
    fun geocode(address: String, language: String = "pt-BR"): PlaceDetailDto
    fun reverseGeocode(lat: Double, lng: Double, language: String = "pt-BR"): PlaceDetailDto
    fun computeRoute(request: RouteEstimateRequest): RouteEstimateResponse
    fun timeZone(lat: Double, lng: Double): TimeZoneDto
}

class CachedMapsService(
    redisHost: String,
    redisPort: Int,
    private val primaryProvider: MapsProvider,
    private val fallbackProvider: MapsProvider,
    private val dailyUserQuotaLimit: Long = 100L,
    private val cacheEnabledFlag: Boolean = true
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val jedisPool: JedisPool? = runCatching {
        JedisPool(JedisPoolConfig(), redisHost, redisPort)
    }.getOrNull()

    fun checkAndIncrementUserQuota(userId: String): Boolean {
        val pool = jedisPool ?: return true
        return runCatching {
            pool.resource.use { jedis ->
                val key = "destinai:quota:maps:$userId:${LocalDate.now()}"
                val count = jedis.incr(key)
                if (count == 1L) {
                    jedis.expire(key, 86400L)
                }
                count <= dailyUserQuotaLimit
            }
        }.getOrDefault(true)
    }

    fun autocomplete(userId: String, query: String): List<PlacePredictionDto> {
        val normKey = "destinai:maps:ac:${query.trim().lowercase()}"
        if (cacheEnabledFlag) {
            getCached(normKey)?.let { return json.decodeFromString(it) }
        }
        val result = runCatching {
            check(checkAndIncrementUserQuota(userId)) { "Cota diária excedida" }
            primaryProvider.autocomplete(query)
        }.getOrElse {
            fallbackProvider.autocomplete(query)
        }
        if (cacheEnabledFlag) {
            setCached(normKey, 86400L, json.encodeToString(result))
        }
        return result
    }

    fun placeDetails(userId: String, placeId: String): PlaceDetailDto {
        val normKey = "destinai:maps:place:${placeId.trim()}"
        if (cacheEnabledFlag) {
            getCached(normKey)?.let { return json.decodeFromString(it) }
        }
        val result = runCatching {
            check(checkAndIncrementUserQuota(userId)) { "Cota diária excedida" }
            primaryProvider.placeDetails(placeId)
        }.getOrElse {
            fallbackProvider.placeDetails(placeId)
        }
        if (cacheEnabledFlag) {
            setCached(normKey, 86400L, json.encodeToString(result))
        }
        return result
    }

    fun geocode(userId: String, address: String): PlaceDetailDto {
        val normKey = "destinai:maps:geo:${address.trim().lowercase()}"
        if (cacheEnabledFlag) {
            getCached(normKey)?.let { return json.decodeFromString(it) }
        }
        val result = runCatching {
            check(checkAndIncrementUserQuota(userId)) { "Cota diária excedida" }
            primaryProvider.geocode(address)
        }.getOrElse {
            fallbackProvider.geocode(address)
        }
        if (cacheEnabledFlag) {
            setCached(normKey, 86400L * 30L, json.encodeToString(result))
        }
        return result
    }

    fun reverseGeocode(userId: String, lat: Double, lng: Double): PlaceDetailDto {
        val normKey = "destinai:maps:revgeo:${"%.4f".format(lat)}:${"%.4f".format(lng)}"
        if (cacheEnabledFlag) {
            getCached(normKey)?.let { return json.decodeFromString(it) }
        }
        val result = runCatching {
            check(checkAndIncrementUserQuota(userId)) { "Cota diária excedida" }
            primaryProvider.reverseGeocode(lat, lng)
        }.getOrElse {
            fallbackProvider.reverseGeocode(lat, lng)
        }
        if (cacheEnabledFlag) {
            setCached(normKey, 86400L * 30L, json.encodeToString(result))
        }
        return result
    }

    fun computeRoute(userId: String, request: RouteEstimateRequest): RouteEstimateResponse {
        val coordsKey = request.waypoints.joinToString("|") { "${"%.4f".format(it.latitude)},${"%.4f".format(it.longitude)}" }
        val normKey = "destinai:maps:route:${request.mode.lowercase()}:$coordsKey"
        if (cacheEnabledFlag) {
            getCached(normKey)?.let { return json.decodeFromString(it) }
        }
        val result = runCatching {
            check(checkAndIncrementUserQuota(userId)) { "Cota diária excedida" }
            primaryProvider.computeRoute(request)
        }.getOrElse {
            fallbackProvider.computeRoute(request)
        }
        if (cacheEnabledFlag) {
            setCached(normKey, 3600L, json.encodeToString(result))
        }
        return result
    }

    fun timeZone(lat: Double, lng: Double): TimeZoneDto {
        return runCatching { primaryProvider.timeZone(lat, lng) }
            .getOrElse { fallbackProvider.timeZone(lat, lng) }
    }

    private fun getCached(key: String): String? {
        val pool = jedisPool ?: return null
        return runCatching { pool.resource.use { it.get(key) } }.getOrNull()
    }

    private fun setCached(key: String, ttlSeconds: Long, payload: String) {
        val pool = jedisPool ?: return
        runCatching { pool.resource.use { it.setex(key, ttlSeconds, payload) } }
    }
}

class DefaultPtBrMapsProvider : MapsProvider {
    private val catalog = listOf(
        PlacePredictionDto("place_jeronimos", "Mosteiro dos Jerónimos", "Praça do Império, Belém, Lisboa", 38.6979, -9.2067, "passeio"),
        PlacePredictionDto("place_pasteis_belem", "Pastéis de Belém", "Rua de Belém 84-92, Lisboa", 38.6975, -9.2032, "alimentacao"),
        PlacePredictionDto("place_torre_belem", "Torre de Belém", "Av. Brasília, Belém, Lisboa", 38.6916, -9.2160, "passeio"),
        PlacePredictionDto("place_castelo", "Castelo de São Jorge", "Alfama, Lisboa", 38.7139, -9.1334, "passeio"),
        PlacePredictionDto("place_cristo_redentor", "Cristo Redentor", "Parque Nacional da Tijuca, Rio de Janeiro, RJ", -22.9519, -43.2105, "passeio"),
        PlacePredictionDto("place_campeche", "Praia do Campeche", "Florianópolis, SC", -27.6897, -48.4816, "passeio"),
        PlacePredictionDto("place_lago_negro", "Lago Negro", "Gramado, RS", -29.3867, -50.8756, "passeio")
    )

    override fun autocomplete(query: String, language: String, region: String): List<PlacePredictionDto> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return catalog.take(5)
        val filtered = catalog.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
        return if (filtered.isNotEmpty()) filtered else catalog.take(3)
    }

    override fun placeDetails(placeId: String, language: String): PlaceDetailDto {
        val found = catalog.firstOrNull { it.placeId == placeId } ?: catalog.first()
        return PlaceDetailDto(
            placeId = found.placeId,
            name = found.title,
            formattedAddress = found.subtitle,
            latitude = found.latitude,
            longitude = found.longitude,
            rating = 4.8
        )
    }

    override fun geocode(address: String, language: String): PlaceDetailDto {
        val match = autocomplete(address, language).first()
        return placeDetails(match.placeId, language)
    }

    override fun reverseGeocode(lat: Double, lng: Double, language: String): PlaceDetailDto {
        val nearest = catalog.minByOrNull { haversineMeters(lat, lng, it.latitude, it.longitude) } ?: catalog.first()
        return placeDetails(nearest.placeId, language)
    }

    override fun computeRoute(request: RouteEstimateRequest): RouteEstimateResponse {
        var totalMeters = 0
        for (i in 0 until request.waypoints.size - 1) {
            val a = request.waypoints[i]
            val b = request.waypoints[i + 1]
            totalMeters += haversineMeters(a.latitude, a.longitude, b.latitude, b.longitude)
        }
        if (totalMeters == 0) totalMeters = 3400
        val speedMetersPerSec = when (request.mode.lowercase()) {
            "driving", "carro" -> 8.5
            "transit", "transporte" -> 4.5
            else -> 1.26
        }
        val durationSec = (totalMeters / speedMetersPerSec).roundToInt().coerceAtLeast(60)
        val kmFormatted = "%.1f".format(totalMeters / 1000.0).replace(".", ",")
        val minFormatted = (durationSec / 60).coerceAtLeast(1)
        val modePtBr = when (request.mode.lowercase()) {
            "driving", "carro" -> "de carro"
            "transit", "transporte" -> "de transporte"
            else -> "a pé"
        }
        return RouteEstimateResponse(
            mode = request.mode,
            totalDistanceMeters = totalMeters,
            totalDurationSeconds = durationSec,
            formattedSummaryPtBr = "${request.waypoints.size} paradas · $kmFormatted km · $minFormatted min $modePtBr"
        )
    }

    override fun timeZone(lat: Double, lng: Double): TimeZoneDto {
        return if (lng > -20.0) {
            TimeZoneDto("Europe/Lisbon", "Horário da Europa Ocidental (Lisboa)", 0)
        } else {
            TimeZoneDto("America/Sao_Paulo", "Horário de Brasília (BRT)", -10800)
        }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c * 1.35).roundToInt()
    }
}
