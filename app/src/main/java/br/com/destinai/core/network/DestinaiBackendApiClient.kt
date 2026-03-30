package br.com.destinai.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class AuthSessionDto(
    val userId: String,
    val fullName: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String
)

data class PlaceSearchItem(
    val placeId: String,
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val category: String
)

data class RouteSummaryResult(
    val mode: String,
    val totalDistanceMeters: Int,
    val totalDurationSeconds: Int,
    val formattedSummaryPtBr: String,
    val attribution: String
)

data class BackendHealthStatus(
    val isOnline: Boolean,
    val serviceName: String,
    val baseUrl: String
)

data class WaypointCoord(
    val title: String,
    val latitude: Double,
    val longitude: Double
)

class DestinaiBackendApiClient(
    private val baseUrl: String = "http://10.0.2.2:8080/v1"
) {

    suspend fun checkHealth(): BackendHealthStatus = withContext(Dispatchers.IO) {
        runCatching {
            val json = executeGet("$baseUrl/health", null)
            val obj = JSONObject(json)
            BackendHealthStatus(
                isOnline = obj.optString("status") == "UP",
                serviceName = obj.optString("service", "destinai-api-v1"),
                baseUrl = baseUrl
            )
        }.getOrElse {
            BackendHealthStatus(
                isOnline = false,
                serviceName = "Offline (Room Local)",
                baseUrl = baseUrl
            )
        }
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSessionDto> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("fullName", fullName)
                put("email", email)
                put("password", password)
                put("preferredCurrency", "BRL")
            }
            val resp = executePost("$baseUrl/auth/register", body.toString(), null)
            parseAuthSession(resp)
        }
    }

    suspend fun login(
        email: String,
        password: String
    ): Result<AuthSessionDto> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("email", email)
                put("password", password)
            }
            val resp = executePost("$baseUrl/auth/login", body.toString(), null)
            parseAuthSession(resp)
        }
    }

    suspend fun refresh(refreshToken: String): Result<AuthSessionDto> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("refreshToken", refreshToken)
            }
            val resp = executePost("$baseUrl/auth/refresh", body.toString(), null)
            parseAuthSession(resp)
        }
    }

    suspend fun autocompletePlaces(
        query: String,
        accessToken: String?
    ): List<PlaceSearchItem> = withContext(Dispatchers.IO) {
        runCatching {
            if (accessToken.isNullOrBlank()) error("Token ausente")
            val encoded = URLEncoder.encode(query, "UTF-8")
            val resp = executeGet("$baseUrl/places/autocomplete?q=$encoded", accessToken)
            val arr = JSONArray(resp)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        PlaceSearchItem(
                            placeId = obj.optString("placeId"),
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            latitude = obj.optDouble("latitude", 38.6979),
                            longitude = obj.optDouble("longitude", -9.2067),
                            category = obj.optString("category", "passeio")
                        )
                    )
                }
            }
        }.getOrElse {
            localFallbackPlaces(query)
        }
    }

    suspend fun computeRoute(
        modePtBr: String,
        waypoints: List<WaypointCoord>,
        accessToken: String?
    ): RouteSummaryResult? = withContext(Dispatchers.IO) {
        runCatching {
            if (accessToken.isNullOrBlank() || waypoints.isEmpty()) return@withContext null
            val apiMode = when (modePtBr) {
                "Transporte" -> "transit"
                "Carro" -> "driving"
                else -> "walking"
            }
            val wpArray = JSONArray()
            waypoints.forEach { wp ->
                wpArray.put(
                    JSONObject().apply {
                        put("title", wp.title)
                        put("latitude", wp.latitude)
                        put("longitude", wp.longitude)
                    }
                )
            }
            val body = JSONObject().apply {
                put("mode", apiMode)
                put("waypoints", wpArray)
            }
            val resp = executePost("$baseUrl/routes", body.toString(), accessToken)
            val obj = JSONObject(resp)
            RouteSummaryResult(
                mode = obj.optString("mode", apiMode),
                totalDistanceMeters = obj.optInt("totalDistanceMeters", 3400),
                totalDurationSeconds = obj.optInt("totalDurationSeconds", 2700),
                formattedSummaryPtBr = obj.optString("formattedSummaryPtBr"),
                attribution = obj.optString("attribution", "Google Maps Platform / Redis Cache")
            )
        }.getOrNull()
    }

    suspend fun fetchCurrencyRates(accessToken: String?): Map<String, Double> = withContext(Dispatchers.IO) {
        runCatching {
            if (accessToken.isNullOrBlank()) error("Sem token")
            val resp = executeGet("$baseUrl/currencies/rates", accessToken)
            val obj = JSONObject(resp)
            val map = mutableMapOf<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optDouble(k, 1.0)
            }
            map
        }.getOrElse {
            mapOf(
                "BRL" to 1.0,
                "EUR" to 6.18,
                "USD" to 5.82,
                "GBP" to 7.39
            )
        }
    }

    suspend fun pushSyncChanges(
        accessToken: String,
        changesCount: Int
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject().apply {
                put("changes", JSONArray())
            }
            val resp = executePost(
                urlStr = "$baseUrl/sync/push",
                jsonBody = body.toString(),
                accessToken = accessToken,
                extraHeaders = mapOf("Idempotency-Key" to UUID.randomUUID().toString())
            )
            val obj = JSONObject(resp)
            obj.optLong("latestCursor", System.currentTimeMillis() / 1000L)
        }
    }

    suspend fun exportLgpdData(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = executeGet("$baseUrl/lgpd/export", accessToken)
            val obj = JSONObject(resp)
            "Exportação LGPD concluída (${obj.optString("email")}): ${obj.optInt("tripsCount")} viagens e ${obj.optInt("consentsCount")} consentimentos auditados."
        }
    }

    suspend fun deleteAccountLgpd(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = executeDelete("$baseUrl/lgpd/account", accessToken)
            val obj = JSONObject(resp)
            obj.optString("mensagem", "Conta marcada para exclusão conforme LGPD.")
        }
    }

    private fun parseAuthSession(jsonStr: String): AuthSessionDto {
        val obj = JSONObject(jsonStr)
        return AuthSessionDto(
            userId = obj.getString("userId"),
            fullName = obj.getString("fullName"),
            email = obj.getString("email"),
            accessToken = obj.getString("accessToken"),
            refreshToken = obj.getString("refreshToken")
        )
    }

    private fun executeGet(urlStr: String, accessToken: String?): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
        }
        return readResponseOrThrow(conn)
    }

    private fun executeDelete(urlStr: String, accessToken: String?): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"
            connectTimeout = 4000
            readTimeout = 4000
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
        }
        return readResponseOrThrow(conn)
    }

    private fun executePost(
        urlStr: String,
        jsonBody: String,
        accessToken: String?,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        conn.outputStream.use { os ->
            os.write(jsonBody.toByteArray(Charsets.UTF_8))
        }
        return readResponseOrThrow(conn)
    }

    private fun readResponseOrThrow(conn: HttpURLConnection): String {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        } ?: ""
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optString("message") }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: "Erro HTTP $code"
            throw IllegalStateException(msg)
        }
        return text
    }

    private fun localFallbackPlaces(query: String): List<PlaceSearchItem> {
        val catalog = listOf(
            PlaceSearchItem("place_jeronimos", "Mosteiro dos Jerónimos", "Praça do Império, Belém, Lisboa", 38.6979, -9.2067, "passeio"),
            PlaceSearchItem("place_pasteis_belem", "Pastéis de Belém", "Rua de Belém 84-92, Lisboa", 38.6975, -9.2032, "alimentacao"),
            PlaceSearchItem("place_torre_belem", "Torre de Belém", "Av. Brasília, Belém, Lisboa", 38.6916, -9.2160, "passeio"),
            PlaceSearchItem("place_castelo", "Castelo de São Jorge", "Alfama, Lisboa", 38.7139, -9.1334, "passeio"),
            PlaceSearchItem("place_cristo_redentor", "Cristo Redentor", "Parque Nacional da Tijuca, Rio de Janeiro, RJ", -22.9519, -43.2105, "passeio"),
            PlaceSearchItem("place_campeche", "Praia do Campeche", "Florianópolis, SC", -27.6897, -48.4816, "passeio"),
            PlaceSearchItem("place_lago_negro", "Lago Negro", "Gramado, RS", -29.3867, -50.8756, "passeio")
        )
        val q = query.trim().lowercase()
        if (q.isEmpty()) return catalog
        val filtered = catalog.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
        return if (filtered.isNotEmpty()) filtered else catalog
    }
}
