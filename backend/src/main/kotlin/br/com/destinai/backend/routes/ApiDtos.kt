package br.com.destinai.backend.routes

import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(
    val code: String,
    val message: String
)

@Serializable
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val password: String,
    val preferredCurrency: String = "BRL"
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RefreshRequest(
    val refreshToken: String
)

@Serializable
data class AuthTokensResponse(
    val userId: String,
    val fullName: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long = 900
)

@Serializable
data class TripDto(
    val id: String? = null,
    val title: String,
    val destinationSummary: String,
    val startDate: String,
    val endDate: String,
    val travelerCount: Int = 1,
    val totalBudget: Double = 0.0,
    val currency: String = "BRL",
    val status: String = "planejada",
    val tags: List<String> = emptyList(),
    val version: Long = 1
)

@Serializable
data class ItineraryDayDto(
    val id: String? = null,
    val tripId: String,
    val dayNumber: Int,
    val tripDate: String,
    val title: String,
    val activities: List<ActivityDto> = emptyList(),
    val version: Long = 1
)

@Serializable
data class ActivityDto(
    val id: String? = null,
    val tripId: String,
    val dayId: String,
    val title: String,
    val locationName: String = "",
    val notes: String = "",
    val category: String = "passeio",
    val startTime: String = "09:00",
    val durationMinutes: Int = 60,
    val sortOrder: Int = 1,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val placeId: String? = null,
    val estimatedCost: Double = 0.0,
    val version: Long = 1
)

@Serializable
data class ReorderActivitiesRequest(
    val orderedActivityIds: List<String>
)

@Serializable
data class RouteOptimizeResponse(
    val orderedActivities: List<ActivityDto>,
    val totalDistanceKm: Double,
    val estimatedWalkingMinutes: Int
)

@Serializable
data class ExpenseRequestDto(
    val paidByMemberId: String,
    val title: String,
    val category: String,
    val amount: Double,
    val currency: String = "BRL",
    val incurredDate: String
)

@Serializable
data class MemberBalanceDto(
    val memberId: String,
    val displayName: String,
    val totalPaidBrl: Double,
    val totalOwedBrl: Double,
    val netBalanceBrl: Double
)

@Serializable
data class SyncChangeItemDto(
    val changeId: Long = 0,
    val tripId: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val entityVersion: Long,
    val payloadJson: String,
    val changedAt: String = ""
)

@Serializable
data class SyncPushRequest(
    val changes: List<SyncChangeItemDto>
)

@Serializable
data class SyncConflictDto(
    val entityType: String,
    val entityId: String,
    val clientVersion: Long,
    val serverVersion: Long,
    val resolution: String
)

@Serializable
data class SyncPushResponse(
    val acceptedCount: Int,
    val latestCursor: Long,
    val conflicts: List<SyncConflictDto>
)

@Serializable
data class SyncPullResponse(
    val nextCursor: Long,
    val hasMore: Boolean,
    val changes: List<SyncChangeItemDto>
)

@Serializable
data class LgpdConsentRequest(
    val policyVersion: String = "2026.1",
    val purpose: String = "privacidade_lgpd",
    val granted: Boolean = true
)

@Serializable
data class LgpdExportResponse(
    val userId: String,
    val email: String,
    val fullName: String,
    val exportedAt: String,
    val tripsCount: Int,
    val consentsCount: Int,
    val trips: List<TripDto>
)
