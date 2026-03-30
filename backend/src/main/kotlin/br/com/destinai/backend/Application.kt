package br.com.destinai.backend

import br.com.destinai.backend.config.BackendEnvConfig
import br.com.destinai.backend.config.DatabaseFactory
import br.com.destinai.backend.maps.DefaultPtBrMapsProvider
import br.com.destinai.backend.maps.PlacePredictionDto
import br.com.destinai.backend.maps.RouteEstimateRequest
import br.com.destinai.backend.maps.CachedMapsService
import br.com.destinai.backend.routes.ActivityDto
import br.com.destinai.backend.routes.ApiErrorResponse
import br.com.destinai.backend.routes.AuthTokensResponse
import br.com.destinai.backend.routes.ExpenseRequestDto
import br.com.destinai.backend.routes.ItineraryDayDto
import br.com.destinai.backend.routes.LgpdConsentRequest
import br.com.destinai.backend.routes.LgpdExportResponse
import br.com.destinai.backend.routes.LoginRequest
import br.com.destinai.backend.routes.MemberBalanceDto
import br.com.destinai.backend.routes.RefreshRequest
import br.com.destinai.backend.routes.RegisterRequest
import br.com.destinai.backend.routes.ReorderActivitiesRequest
import br.com.destinai.backend.routes.RouteOptimizeResponse
import br.com.destinai.backend.routes.SyncChangeItemDto
import br.com.destinai.backend.routes.SyncConflictDto
import br.com.destinai.backend.routes.SyncPullResponse
import br.com.destinai.backend.routes.SyncPushRequest
import br.com.destinai.backend.routes.SyncPushResponse
import br.com.destinai.backend.routes.TripDto
import br.com.destinai.backend.security.AuthTokenService
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import java.sql.Date
import java.sql.Time
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.sql.DataSource
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

fun main() {
    val config = BackendEnvConfig()
    val dataSource = DatabaseFactory.init(config)
    val tokenService = AuthTokenService(config.jwtSecret, config.jwtIssuer, config.jwtAudience)
    val mapsProvider = DefaultPtBrMapsProvider()
    val mapsService = CachedMapsService(
        redisHost = config.redisHost,
        redisPort = config.redisPort,
        primaryProvider = mapsProvider,
        fallbackProvider = mapsProvider
    )

    embeddedServer(Netty, port = config.port) {
        configureDestinaiModule(dataSource, tokenService, mapsService)
    }.start(wait = true)
}

fun Application.configureDestinaiModule(
    dataSource: DataSource,
    tokenService: AuthTokenService,
    mapsService: CachedMapsService
) {
    val jsonFormat = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    install(ContentNegotiation) {
        json(jsonFormat)
    }

    install(Compression) {
        gzip()
    }

    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ApiErrorResponse("VALIDACAO_INVALIDA", cause.message ?: "Dados de entrada inválidos.")
            )
        }
        exception<Throwable> { call, _ ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ApiErrorResponse("ERRO_INTERNO", "Ocorreu um erro inesperado no servidor Destinaí.")
            )
        }
    }

    install(Authentication) {
        jwt("auth-jwt") {
            verifier(tokenService.verifier)
            validate { credential ->
                val userId = credential.payload.subject
                if (!userId.isNullOrBlank()) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiErrorResponse("NAO_AUTORIZADO", "Sessão expirada ou token inválido.")
                )
            }
        }
    }

    routing {
        get("/v1/health") {
            call.respond(mapOf("status" to "UP", "service" to "destinai-api-v1"))
        }

        route("/v1/auth") {
            post("/register") {
                val req = call.receive<RegisterRequest>()
                require(req.email.contains("@")) { "Informe um e-mail válido." }
                require(req.password.length >= 8) { "A senha deve ter pelo menos 8 caracteres." }

                val userId = UUID.randomUUID()
                val familyId = UUID.randomUUID()
                val rawRefresh = tokenService.generateRawRefreshToken()
                val refreshHash = tokenService.sha256Hex(rawRefresh)
                val passwordHash = tokenService.hashPassword(req.password)

                dataSource.connection.use { conn ->
                    conn.autoCommit = false
                    try {
                        conn.prepareStatement(
                            "INSERT INTO app.users (id, email, full_name, preferred_currency) VALUES (?, ?, ?, ?)"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setString(2, req.email.trim().lowercase())
                            ps.setString(3, req.fullName.trim())
                            ps.setString(4, req.preferredCurrency)
                            ps.executeUpdate()
                        }

                        conn.prepareStatement(
                            "INSERT INTO app.auth_identities (user_id, provider, provider_subject, password_hash) VALUES (?, 'email_password', ?, ?)"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setString(2, req.email.trim().lowercase())
                            ps.setString(3, passwordHash)
                            ps.executeUpdate()
                        }

                        conn.prepareStatement(
                            "INSERT INTO app.refresh_tokens (user_id, token_hash, family_id, expires_at) VALUES (?, ?, ?, ?)"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setString(2, refreshHash)
                            ps.setObject(3, familyId)
                            ps.setTimestamp(4, Timestamp.from(Instant.now().plusSeconds(86400L * 30)))
                            ps.executeUpdate()
                        }
                        conn.commit()
                    } catch (e: Exception) {
                        conn.rollback()
                        throw IllegalArgumentException("Este e-mail já está cadastrado no Destinaí.")
                    }
                }

                val accessToken = tokenService.generateAccessToken(userId.toString(), req.email)
                call.respond(
                    HttpStatusCode.Created,
                    AuthTokensResponse(
                        userId = userId.toString(),
                        fullName = req.fullName.trim(),
                        email = req.email.trim().lowercase(),
                        accessToken = accessToken,
                        refreshToken = rawRefresh
                    )
                )
            }

            post("/login") {
                val req = call.receive<LoginRequest>()
                var foundUserId: UUID? = null
                var foundName = ""
                var passwordHash: String? = null

                dataSource.connection.use { conn ->
                    conn.prepareStatement(
                        """
                        SELECT u.id, u.full_name, ai.password_hash
                        FROM app.users u
                        JOIN app.auth_identities ai ON ai.user_id = u.id
                        WHERE u.email = ? AND u.deleted_at IS NULL AND ai.provider = 'email_password' AND ai.deleted_at IS NULL
                        """.trimIndent()
                    ).use { ps ->
                        ps.setString(1, req.email.trim().lowercase())
                        ps.executeQuery().use { rs ->
                            if (rs.next()) {
                                foundUserId = rs.getObject("id", UUID::class.java)
                                foundName = rs.getString("full_name")
                                passwordHash = rs.getString("password_hash")
                            }
                        }
                    }
                }

                val userId = foundUserId
                val hash = passwordHash
                if (userId == null || hash == null || !tokenService.verifyPassword(hash, req.password)) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ApiErrorResponse("CREDENCIAIS_INVALIDAS", "E-mail ou senha incorretos.")
                    )
                    return@post
                }

                val rawRefresh = tokenService.generateRawRefreshToken()
                val refreshHash = tokenService.sha256Hex(rawRefresh)
                dataSource.connection.use { conn ->
                    conn.prepareStatement(
                        "INSERT INTO app.refresh_tokens (user_id, token_hash, family_id, expires_at) VALUES (?, ?, ?, ?)"
                    ).use { ps ->
                        ps.setObject(1, userId)
                        ps.setString(2, refreshHash)
                        ps.setObject(3, UUID.randomUUID())
                        ps.setTimestamp(4, Timestamp.from(Instant.now().plusSeconds(86400L * 30)))
                        ps.executeUpdate()
                    }
                }

                call.respond(
                    AuthTokensResponse(
                        userId = userId.toString(),
                        fullName = foundName,
                        email = req.email.trim().lowercase(),
                        accessToken = tokenService.generateAccessToken(userId.toString(), req.email),
                        refreshToken = rawRefresh
                    )
                )
            }

            post("/refresh") {
                val req = call.receive<RefreshRequest>()
                val hash = tokenService.sha256Hex(req.refreshToken)
                val newRawRefresh = tokenService.generateRawRefreshToken()
                val newHash = tokenService.sha256Hex(newRawRefresh)

                var userId: UUID? = null
                var email = ""
                var fullName = ""

                dataSource.connection.use { conn ->
                    conn.autoCommit = false
                    var tokenId: UUID? = null
                    var familyId: UUID? = null
                    var revokedAt: Timestamp? = null

                    conn.prepareStatement(
                        """
                        SELECT rt.id, rt.user_id, rt.family_id, rt.revoked_at, rt.expires_at, u.email, u.full_name
                        FROM app.refresh_tokens rt
                        JOIN app.users u ON u.id = rt.user_id
                        WHERE rt.token_hash = ? AND u.deleted_at IS NULL
                        """.trimIndent()
                    ).use { ps ->
                        ps.setString(1, hash)
                        ps.executeQuery().use { rs ->
                            if (rs.next()) {
                                tokenId = rs.getObject("id", UUID::class.java)
                                userId = rs.getObject("user_id", UUID::class.java)
                                familyId = rs.getObject("family_id", UUID::class.java)
                                revokedAt = rs.getTimestamp("revoked_at")
                                email = rs.getString("email")
                                fullName = rs.getString("full_name")
                            }
                        }
                    }

                    if (tokenId == null || userId == null) {
                        conn.rollback()
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            ApiErrorResponse("TOKEN_INVALIDO", "Refresh token inválido.")
                        )
                        return@post
                    }

                    if (revokedAt != null) {
                        conn.prepareStatement("UPDATE app.refresh_tokens SET revoked_at = clock_timestamp() WHERE family_id = ?").use { ps ->
                            ps.setObject(1, familyId)
                            ps.executeUpdate()
                        }
                        conn.commit()
                        call.respond(
                            HttpStatusCode.Unauthorized,
                            ApiErrorResponse("TOKEN_REUTILIZADO", "Sessão revogada por segurança.")
                        )
                        return@post
                    }

                    val newTokenId = UUID.randomUUID()
                    conn.prepareStatement(
                        "INSERT INTO app.refresh_tokens (id, user_id, token_hash, family_id, expires_at) VALUES (?, ?, ?, ?, ?)"
                    ).use { ps ->
                        ps.setObject(1, newTokenId)
                        ps.setObject(2, userId)
                        ps.setString(3, newHash)
                        ps.setObject(4, familyId)
                        ps.setTimestamp(5, Timestamp.from(Instant.now().plusSeconds(86400L * 30)))
                        ps.executeUpdate()
                    }

                    conn.prepareStatement(
                        "UPDATE app.refresh_tokens SET revoked_at = clock_timestamp(), replaced_by_id = ? WHERE id = ?"
                    ).use { ps ->
                        ps.setObject(1, newTokenId)
                        ps.setObject(2, tokenId)
                        ps.executeUpdate()
                    }
                    conn.commit()
                }

                call.respond(
                    AuthTokensResponse(
                        userId = userId.toString(),
                        fullName = fullName,
                        email = email,
                        accessToken = tokenService.generateAccessToken(userId.toString(), email),
                        refreshToken = newRawRefresh
                    )
                )
            }
        }

        authenticate("auth-jwt") {
            route("/v1/places") {
                get("/autocomplete") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val q = call.request.queryParameters["q"] ?: ""
                    call.respond(mapsService.autocomplete(principal.payload.subject, q))
                }

                get("/nearby") {
                    val lat = call.request.queryParameters["lat"]?.toDoubleOrNull() ?: 38.6970
                    val lng = call.request.queryParameters["lng"]?.toDoubleOrNull() ?: -9.2050
                    val radius = call.request.queryParameters["radius"]?.toDoubleOrNull() ?: 3000.0
                    val categoria = call.request.queryParameters["categoria"]

                    val places = mutableListOf<PlacePredictionDto>()
                    dataSource.connection.use { conn ->
                        val sql = if (!categoria.isNullOrBlank()) {
                            """
                            SELECT place_id, name, address, category, latitude, longitude
                            FROM app.saved_places
                            WHERE deleted_at IS NULL
                              AND category = ?
                              AND ST_DWithin(coords, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?)
                            ORDER BY ST_Distance(coords, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography) ASC
                            LIMIT 25
                            """.trimIndent()
                        } else {
                            """
                            SELECT place_id, name, address, category, latitude, longitude
                            FROM app.saved_places
                            WHERE deleted_at IS NULL
                              AND ST_DWithin(coords, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography, ?)
                            ORDER BY ST_Distance(coords, ST_SetSRID(ST_MakePoint(?, ?), 4326)::geography) ASC
                            LIMIT 25
                            """.trimIndent()
                        }
                        conn.prepareStatement(sql).use { ps ->
                            var idx = 1
                            if (!categoria.isNullOrBlank()) {
                                ps.setString(idx++, categoria)
                            }
                            ps.setDouble(idx++, lng)
                            ps.setDouble(idx++, lat)
                            ps.setDouble(idx++, radius)
                            ps.setDouble(idx++, lng)
                            ps.setDouble(idx, lat)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    places.add(
                                        PlacePredictionDto(
                                            placeId = rs.getString("place_id"),
                                            title = rs.getString("name"),
                                            subtitle = rs.getString("address"),
                                            latitude = rs.getDouble("latitude"),
                                            longitude = rs.getDouble("longitude"),
                                            category = rs.getString("category")
                                        )
                                    )
                                }
                            }
                        }
                    }
                    call.respond(places)
                }

                get("/{placeId}") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val placeId = call.parameters["placeId"] ?: ""
                    call.respond(mapsService.placeDetails(principal.payload.subject, placeId))
                }
            }

            get("/v1/geocode") {
                val principal = call.principal<JWTPrincipal>()!!
                val address = call.request.queryParameters["address"] ?: ""
                call.respond(mapsService.geocode(principal.payload.subject, address))
            }

            get("/v1/reverse-geocode") {
                val principal = call.principal<JWTPrincipal>()!!
                val lat = call.request.queryParameters["lat"]?.toDoubleOrNull() ?: 38.7223
                val lng = call.request.queryParameters["lng"]?.toDoubleOrNull() ?: -9.1393
                call.respond(mapsService.reverseGeocode(principal.payload.subject, lat, lng))
            }

            post("/v1/routes") {
                val principal = call.principal<JWTPrincipal>()!!
                val req = call.receive<RouteEstimateRequest>()
                call.respond(mapsService.computeRoute(principal.payload.subject, req))
            }

            get("/v1/timezone") {
                val lat = call.request.queryParameters["lat"]?.toDoubleOrNull() ?: 38.7223
                val lng = call.request.queryParameters["lng"]?.toDoubleOrNull() ?: -9.1393
                call.respond(mapsService.timeZone(lat, lng))
            }

            get("/v1/currencies/rates") {
                val rates = mutableMapOf<String, Double>()
                dataSource.connection.use { conn ->
                    conn.prepareStatement("SELECT currency, rate_to_brl FROM app.currency_rates").use { ps ->
                        ps.executeQuery().use { rs ->
                            while (rs.next()) {
                                rates[rs.getString("currency").trim()] = rs.getBigDecimal("rate_to_brl").toDouble()
                            }
                        }
                    }
                }
                call.respond(rates)
            }

            route("/v1/trips") {
                get {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val trips = queryUserTrips(dataSource, userId)
                    call.respond(trips)
                }

                post {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val req = call.receive<TripDto>()
                    val tripId = req.id?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: UUID.randomUUID()
                    val startDate = LocalDate.parse(req.startDate)
                    val endDate = LocalDate.parse(req.endDate)

                    dataSource.connection.use { conn ->
                        conn.autoCommit = false
                        conn.prepareStatement(
                            """
                            INSERT INTO app.trips (id, owner_id, title, destination_summary, start_date, end_date,
                                                   traveler_count, total_budget, currency, status, tags)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.setObject(2, userId)
                            ps.setString(3, req.title)
                            ps.setString(4, req.destinationSummary)
                            ps.setDate(5, Date.valueOf(startDate))
                            ps.setDate(6, Date.valueOf(endDate))
                            ps.setInt(7, req.travelerCount)
                            ps.setBigDecimal(8, BigDecimal.valueOf(req.totalBudget))
                            ps.setString(9, req.currency)
                            ps.setString(10, req.status)
                            ps.setArray(11, conn.createArrayOf("text", req.tags.toTypedArray()))
                            ps.executeUpdate()
                        }

                        conn.prepareStatement(
                            "INSERT INTO app.trip_members (trip_id, user_id, display_name, role) VALUES (?, ?, 'Organizador', 'dono')"
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.setObject(2, userId)
                            ps.executeUpdate()
                        }
                        conn.commit()
                    }
                    call.respond(HttpStatusCode.Created, req.copy(id = tripId.toString()))
                }

                get("/{tripId}/itinerary") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val tripId = UUID.fromString(call.parameters["tripId"])

                    val days = mutableListOf<ItineraryDayDto>()
                    dataSource.connection.use { conn ->
                        if (!hasTripAccess(conn, tripId, userId)) {
                            call.respond(HttpStatusCode.Forbidden, ApiErrorResponse("ACESSO_NEGADO", "Você não faz parte desta viagem."))
                            return@get
                        }

                        val activitiesByDay = mutableMapOf<UUID, MutableList<ActivityDto>>()
                        conn.prepareStatement(
                            """
                            SELECT id, trip_id, day_id, title, location_name, notes, category, start_time,
                                   duration_minutes, sort_order, latitude, longitude, place_id, estimated_cost, version
                            FROM app.activities
                            WHERE trip_id = ? AND deleted_at IS NULL
                            ORDER BY sort_order ASC, start_time ASC
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    val dayId = rs.getObject("day_id", UUID::class.java)
                                    val act = ActivityDto(
                                        id = rs.getObject("id", UUID::class.java).toString(),
                                        tripId = tripId.toString(),
                                        dayId = dayId.toString(),
                                        title = rs.getString("title"),
                                        locationName = rs.getString("location_name"),
                                        notes = rs.getString("notes"),
                                        category = rs.getString("category"),
                                        startTime = rs.getTime("start_time").toLocalTime().toString(),
                                        durationMinutes = rs.getInt("duration_minutes"),
                                        sortOrder = rs.getInt("sort_order"),
                                        latitude = rs.getObject("latitude") as? Double,
                                        longitude = rs.getObject("longitude") as? Double,
                                        placeId = rs.getString("place_id"),
                                        estimatedCost = rs.getBigDecimal("estimated_cost").toDouble(),
                                        version = rs.getLong("version")
                                    )
                                    activitiesByDay.getOrPut(dayId) { mutableListOf() }.add(act)
                                }
                            }
                        }

                        conn.prepareStatement(
                            """
                            SELECT id, day_number, trip_date, title, version
                            FROM app.itinerary_days
                            WHERE trip_id = ? AND deleted_at IS NULL
                            ORDER BY day_number ASC
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    val dayId = rs.getObject("id", UUID::class.java)
                                    days.add(
                                        ItineraryDayDto(
                                            id = dayId.toString(),
                                            tripId = tripId.toString(),
                                            dayNumber = rs.getInt("day_number"),
                                            tripDate = rs.getDate("trip_date").toString(),
                                            title = rs.getString("title"),
                                            activities = activitiesByDay[dayId].orEmpty(),
                                            version = rs.getLong("version")
                                        )
                                    )
                                }
                            }
                        }
                    }
                    call.respond(days)
                }

                post("/{tripId}/days/{dayId}/optimize") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val tripId = UUID.fromString(call.parameters["tripId"])
                    val dayId = UUID.fromString(call.parameters["dayId"])

                    val activities = mutableListOf<ActivityDto>()
                    dataSource.connection.use { conn ->
                        if (!hasTripWriteAccess(conn, tripId, userId)) {
                            call.respond(HttpStatusCode.Forbidden, ApiErrorResponse("PERMISSAO_INSUFICIENTE", "Apenas editores ou donos podem otimizar o roteiro."))
                            return@post
                        }
                        conn.prepareStatement(
                            """
                            SELECT id, title, location_name, notes, category, start_time,
                                   duration_minutes, sort_order, latitude, longitude, place_id, estimated_cost, version
                            FROM app.activities
                            WHERE trip_id = ? AND day_id = ? AND deleted_at IS NULL
                            ORDER BY sort_order ASC
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.setObject(2, dayId)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    activities.add(
                                        ActivityDto(
                                            id = rs.getObject("id", UUID::class.java).toString(),
                                            tripId = tripId.toString(),
                                            dayId = dayId.toString(),
                                            title = rs.getString("title"),
                                            locationName = rs.getString("location_name"),
                                            notes = rs.getString("notes"),
                                            category = rs.getString("category"),
                                            startTime = rs.getTime("start_time").toLocalTime().toString(),
                                            durationMinutes = rs.getInt("duration_minutes"),
                                            sortOrder = rs.getInt("sort_order"),
                                            latitude = rs.getObject("latitude") as? Double ?: 38.6975,
                                            longitude = rs.getObject("longitude") as? Double ?: -9.2050,
                                            placeId = rs.getString("place_id"),
                                            estimatedCost = rs.getBigDecimal("estimated_cost").toDouble(),
                                            version = rs.getLong("version")
                                        )
                                    )
                                }
                            }
                        }

                        if (activities.size > 2) {
                            val pool = activities.toMutableList()
                            val route = mutableListOf(pool.removeAt(0))
                            while (pool.isNotEmpty()) {
                                val last = route.last()
                                val nearestIdx = pool.indices.minByOrNull { idx ->
                                    haversineKm(
                                        last.latitude ?: 0.0,
                                        last.longitude ?: 0.0,
                                        pool[idx].latitude ?: 0.0,
                                        pool[idx].longitude ?: 0.0
                                    )
                                } ?: 0
                                route.add(pool.removeAt(nearestIdx))
                            }
                            activities.clear()
                            activities.addAll(route.mapIndexed { i, a -> a.copy(sortOrder = i + 1) })

                            conn.prepareStatement("UPDATE app.activities SET sort_order = ? WHERE id = ?").use { ps ->
                                activities.forEach { act ->
                                    ps.setInt(1, act.sortOrder)
                                    ps.setObject(2, UUID.fromString(act.id))
                                    ps.addBatch()
                                }
                                ps.executeBatch()
                            }
                        }
                    }

                    var totalKm = 0.0
                    for (i in 0 until activities.size - 1) {
                        totalKm += haversineKm(
                            activities[i].latitude ?: 0.0,
                            activities[i].longitude ?: 0.0,
                            activities[i + 1].latitude ?: 0.0,
                            activities[i + 1].longitude ?: 0.0
                        )
                    }
                    call.respond(
                        RouteOptimizeResponse(
                            orderedActivities = activities,
                            totalDistanceKm = (totalKm * 100.0).roundToInt() / 100.0,
                            estimatedWalkingMinutes = (totalKm * 13.5).roundToInt().coerceAtLeast(15)
                        )
                    )
                }

                get("/{tripId}/balances") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val tripId = UUID.fromString(call.parameters["tripId"])
                    val balances = mutableListOf<MemberBalanceDto>()

                    dataSource.connection.use { conn ->
                        if (!hasTripAccess(conn, tripId, userId)) {
                            call.respond(HttpStatusCode.Forbidden, ApiErrorResponse("ACESSO_NEGADO", "Você não faz parte desta viagem."))
                            return@get
                        }
                        conn.prepareStatement(
                            """
                            SELECT member_id, display_name, total_paid_for_group_brl, total_share_owed_brl, net_balance_brl
                            FROM app.vw_trip_member_net_balances
                            WHERE trip_id = ?
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, tripId)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    balances.add(
                                        MemberBalanceDto(
                                            memberId = rs.getObject("member_id", UUID::class.java).toString(),
                                            displayName = rs.getString("display_name"),
                                            totalPaidBrl = rs.getBigDecimal("total_paid_for_group_brl").toDouble(),
                                            totalOwedBrl = rs.getBigDecimal("total_share_owed_brl").toDouble(),
                                            netBalanceBrl = rs.getBigDecimal("net_balance_brl").toDouble()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    call.respond(balances)
                }

                post("/{tripId}/expenses") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val tripId = UUID.fromString(call.parameters["tripId"])
                    val req = call.receive<ExpenseRequestDto>()
                    val expenseId = UUID.randomUUID()

                    dataSource.connection.use { conn ->
                        if (!hasTripWriteAccess(conn, tripId, userId)) {
                            call.respond(HttpStatusCode.Forbidden, ApiErrorResponse("PERMISSAO_INSUFICIENTE", "Sem permissão para criar despesas."))
                            return@post
                        }
                        conn.autoCommit = false
                        var rate = BigDecimal.ONE
                        conn.prepareStatement("SELECT rate_to_brl FROM app.currency_rates WHERE currency = ?").use { ps ->
                            ps.setString(1, req.currency.uppercase())
                            ps.executeQuery().use { rs ->
                                if (rs.next()) rate = rs.getBigDecimal("rate_to_brl")
                            }
                        }

                        conn.prepareStatement(
                            """
                            INSERT INTO app.expenses (id, trip_id, paid_by_member_id, title, category, amount, currency, exchange_rate_to_brl, incurred_date)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, expenseId)
                            ps.setObject(2, tripId)
                            ps.setObject(3, UUID.fromString(req.paidByMemberId))
                            ps.setString(4, req.title)
                            ps.setString(5, req.category)
                            ps.setBigDecimal(6, BigDecimal.valueOf(req.amount))
                            ps.setString(7, req.currency.uppercase())
                            ps.setBigDecimal(8, rate)
                            ps.setDate(9, Date.valueOf(LocalDate.parse(req.incurredDate)))
                            ps.executeUpdate()
                        }
                        conn.commit()
                    }
                    call.respond(HttpStatusCode.Created, mapOf("id" to expenseId.toString(), "status" to "CRIADA"))
                }
            }

            route("/v1/sync") {
                post("/push") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val idempotencyKey = call.request.header("Idempotency-Key") ?: UUID.randomUUID().toString()
                    val req = call.receive<SyncPushRequest>()
                    val requestHash = tokenService.sha256Hex(jsonFormat.encodeToString(req))

                    val conflicts = mutableListOf<SyncConflictDto>()
                    var latestCursor = 0L
                    var accepted = 0

                    dataSource.connection.use { conn ->
                        conn.prepareStatement(
                            "SELECT response_body FROM app.idempotency_keys WHERE user_id = ? AND idempotency_key = ?"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setString(2, idempotencyKey)
                            ps.executeQuery().use { rs ->
                                if (rs.next()) {
                                    val cached = jsonFormat.decodeFromString<SyncPushResponse>(rs.getString("response_body"))
                                    call.respond(cached)
                                    return@post
                                }
                            }
                        }

                        conn.autoCommit = false
                        for (item in req.changes) {
                            val tripId = UUID.fromString(item.tripId)
                            if (!hasTripWriteAccess(conn, tripId, userId)) continue

                            var serverMaxVersion = 0L
                            conn.prepareStatement(
                                "SELECT COALESCE(MAX(entity_version), 0) FROM app.sync_changes WHERE trip_id = ? AND entity_type = ? AND entity_id = ?"
                            ).use { ps ->
                                ps.setObject(1, tripId)
                                ps.setString(2, item.entityType)
                                ps.setObject(3, UUID.fromString(item.entityId))
                                ps.executeQuery().use { rs ->
                                    if (rs.next()) serverMaxVersion = rs.getLong(1)
                                }
                            }

                            if (item.entityVersion <= serverMaxVersion) {
                                conflicts.add(
                                    SyncConflictDto(
                                        entityType = item.entityType,
                                        entityId = item.entityId,
                                        clientVersion = item.entityVersion,
                                        serverVersion = serverMaxVersion,
                                        resolution = "SERVER_WINS_HIGHER_VERSION"
                                    )
                                )
                                continue
                            }

                            conn.prepareStatement(
                                """
                                INSERT INTO app.sync_changes (trip_id, entity_type, entity_id, operation, entity_version, changed_by_user_id, payload)
                                VALUES (?, ?, ?, ?, ?, ?, ?::jsonb)
                                RETURNING change_id
                                """.trimIndent()
                            ).use { ps ->
                                ps.setObject(1, tripId)
                                ps.setString(2, item.entityType)
                                ps.setObject(3, UUID.fromString(item.entityId))
                                ps.setString(4, item.operation)
                                ps.setLong(5, item.entityVersion)
                                ps.setObject(6, userId)
                                ps.setString(7, item.payloadJson)
                                ps.executeQuery().use { rs ->
                                    if (rs.next()) {
                                        latestCursor = maxOf(latestCursor, rs.getLong(1))
                                        accepted++
                                    }
                                }
                            }
                        }

                        val responseObj = SyncPushResponse(
                            acceptedCount = accepted,
                            latestCursor = latestCursor,
                            conflicts = conflicts
                        )
                        conn.prepareStatement(
                            """
                            INSERT INTO app.idempotency_keys (idempotency_key, user_id, request_hash, response_status, response_body)
                            VALUES (?, ?, ?, 200, ?::jsonb)
                            """.trimIndent()
                        ).use { ps ->
                            ps.setString(1, idempotencyKey)
                            ps.setObject(2, userId)
                            ps.setString(3, requestHash)
                            ps.setString(4, jsonFormat.encodeToString(responseObj))
                            ps.executeUpdate()
                        }
                        conn.commit()
                        call.respond(responseObj)
                    }
                }

                get("/pull") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val sinceCursor = call.request.queryParameters["since"]?.toLongOrNull() ?: 0L
                    val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 100).coerceIn(1, 500)

                    val changes = mutableListOf<SyncChangeItemDto>()
                    dataSource.connection.use { conn ->
                        conn.prepareStatement(
                            """
                            SELECT sc.change_id, sc.trip_id, sc.entity_type, sc.entity_id, sc.operation,
                                   sc.entity_version, sc.payload::text AS payload_text, sc.changed_at
                            FROM app.sync_changes sc
                            JOIN app.trip_members tm ON tm.trip_id = sc.trip_id
                            WHERE tm.user_id = ? AND tm.deleted_at IS NULL AND sc.change_id > ?
                            ORDER BY sc.change_id ASC
                            LIMIT ?
                            """.trimIndent()
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setLong(2, sinceCursor)
                            ps.setInt(3, limit)
                            ps.executeQuery().use { rs ->
                                while (rs.next()) {
                                    changes.add(
                                        SyncChangeItemDto(
                                            changeId = rs.getLong("change_id"),
                                            tripId = rs.getObject("trip_id", UUID::class.java).toString(),
                                            entityType = rs.getString("entity_type"),
                                            entityId = rs.getObject("entity_id", UUID::class.java).toString(),
                                            operation = rs.getString("operation"),
                                            entityVersion = rs.getLong("entity_version"),
                                            payloadJson = rs.getString("payload_text"),
                                            changedAt = rs.getTimestamp("changed_at").toInstant().toString()
                                        )
                                    )
                                }
                            }
                        }
                    }
                    val nextCursor = changes.maxOfOrNull { it.changeId } ?: sinceCursor
                    call.respond(
                        SyncPullResponse(
                            nextCursor = nextCursor,
                            hasMore = changes.size == limit,
                            changes = changes
                        )
                    )
                }
            }

            route("/v1/lgpd") {
                post("/consents") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    val req = call.receive<LgpdConsentRequest>()

                    dataSource.connection.use { conn ->
                        conn.prepareStatement(
                            "INSERT INTO app.consents (user_id, policy_version, purpose, granted) VALUES (?, ?, ?, ?)"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.setString(2, req.policyVersion)
                            ps.setString(3, req.purpose)
                            ps.setBoolean(4, req.granted)
                            ps.executeUpdate()
                        }
                    }
                    call.respond(HttpStatusCode.Created, mapOf("status" to "CONSENTIMENTO_REGISTRADO"))
                }

                get("/export") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)
                    var email = ""
                    var fullName = ""
                    var consentsCount = 0

                    dataSource.connection.use { conn ->
                        conn.prepareStatement("SELECT email, full_name FROM app.users WHERE id = ?").use { ps ->
                            ps.setObject(1, userId)
                            ps.executeQuery().use { rs ->
                                if (rs.next()) {
                                    email = rs.getString("email")
                                    fullName = rs.getString("full_name")
                                }
                            }
                        }
                        conn.prepareStatement("SELECT COUNT(*) FROM app.consents WHERE user_id = ?").use { ps ->
                            ps.setObject(1, userId)
                            ps.executeQuery().use { rs ->
                                if (rs.next()) consentsCount = rs.getInt(1)
                            }
                        }
                        conn.prepareStatement(
                            "INSERT INTO app.audit_log (actor_user_id, event_action) VALUES (?, 'LGPD_DATA_EXPORTED')"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.executeUpdate()
                        }
                    }
                    val trips = queryUserTrips(dataSource, userId)
                    call.respond(
                        LgpdExportResponse(
                            userId = userId.toString(),
                            email = email,
                            fullName = fullName,
                            exportedAt = Instant.now().toString(),
                            tripsCount = trips.size,
                            consentsCount = consentsCount,
                            trips = trips
                        )
                    )
                }

                delete("/account") {
                    val principal = call.principal<JWTPrincipal>()!!
                    val userId = UUID.fromString(principal.payload.subject)

                    dataSource.connection.use { conn ->
                        conn.autoCommit = false
                        conn.prepareStatement("UPDATE app.users SET deleted_at = clock_timestamp() WHERE id = ?").use { ps ->
                            ps.setObject(1, userId)
                            ps.executeUpdate()
                        }
                        conn.prepareStatement("UPDATE app.refresh_tokens SET revoked_at = clock_timestamp() WHERE user_id = ?").use { ps ->
                            ps.setObject(1, userId)
                            ps.executeUpdate()
                        }
                        conn.prepareStatement(
                            "INSERT INTO app.audit_log (actor_user_id, event_action, metadata) VALUES (?, 'LGPD_SOFT_DELETE_REQUESTED', '{\"purge_after_days\":30}'::jsonb)"
                        ).use { ps ->
                            ps.setObject(1, userId)
                            ps.executeUpdate()
                        }
                        conn.commit()
                    }
                    call.respond(
                        mapOf(
                            "status" to "CONTA_MARCADA_PARA_EXCLUSAO",
                            "mensagem" to "Seus dados foram desativados imediatamente e serão eliminados definitivamente em 30 dias conforme a LGPD."
                        )
                    )
                }
            }
        }
    }
}

private fun queryUserTrips(dataSource: DataSource, userId: UUID): List<TripDto> {
    val trips = mutableListOf<TripDto>()
    dataSource.connection.use { conn ->
        conn.prepareStatement(
            """
            SELECT t.id, t.title, t.destination_summary, t.start_date, t.end_date,
                   t.traveler_count, t.total_budget, t.currency, t.status, t.tags, t.version
            FROM app.trips t
            JOIN app.trip_members tm ON tm.trip_id = t.id
            WHERE tm.user_id = ? AND tm.deleted_at IS NULL AND t.deleted_at IS NULL
            ORDER BY t.start_date ASC
            """.trimIndent()
        ).use { ps ->
            ps.setObject(1, userId)
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    val tagsArray = (rs.getArray("tags")?.array as? Array<*>)
                        ?.mapNotNull { it?.toString() } ?: emptyList()
                    trips.add(
                        TripDto(
                            id = rs.getObject("id", UUID::class.java).toString(),
                            title = rs.getString("title"),
                            destinationSummary = rs.getString("destination_summary"),
                            startDate = rs.getDate("start_date").toString(),
                            endDate = rs.getDate("end_date").toString(),
                            travelerCount = rs.getInt("traveler_count"),
                            totalBudget = rs.getBigDecimal("total_budget").toDouble(),
                            currency = rs.getString("currency").trim(),
                            status = rs.getString("status"),
                            tags = tagsArray,
                            version = rs.getLong("version")
                        )
                    )
                }
            }
        }
    }
    return trips
}

private fun hasTripAccess(conn: java.sql.Connection, tripId: UUID, userId: UUID): Boolean {
    conn.prepareStatement(
        "SELECT 1 FROM app.trip_members WHERE trip_id = ? AND user_id = ? AND deleted_at IS NULL"
    ).use { ps ->
        ps.setObject(1, tripId)
        ps.setObject(2, userId)
        ps.executeQuery().use { rs -> return rs.next() }
    }
}

private fun hasTripWriteAccess(conn: java.sql.Connection, tripId: UUID, userId: UUID): Boolean {
    conn.prepareStatement(
        "SELECT role FROM app.trip_members WHERE trip_id = ? AND user_id = ? AND deleted_at IS NULL"
    ).use { ps ->
        ps.setObject(1, tripId)
        ps.setObject(2, userId)
        ps.executeQuery().use { rs ->
            if (!rs.next()) return false
            val role = rs.getString("role")
            return role == "dono" || role == "editor"
        }
    }
}

private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}
