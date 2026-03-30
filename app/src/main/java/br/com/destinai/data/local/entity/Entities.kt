package br.com.destinai.data.local.entity

data class TripEntity(
    val id: String,
    val title: String,
    val destinationSummary: String,
    val startDateIso: String,
    val endDateIso: String,
    val travelerCount: Int,
    val totalBudgetCents: Long,
    val currency: String,
    val coverUrl: String?,
    val status: String,
    val tagsCsv: String,
    val version: Long,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class DestinationEntity(
    val id: String,
    val tripId: String,
    val cityName: String,
    val stateOrCountry: String,
    val latitude: Double,
    val longitude: Double,
    val placeId: String?,
    val sortOrder: Int,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ItineraryDayEntity(
    val id: String,
    val tripId: String,
    val dayNumber: Int,
    val tripDateIso: String,
    val title: String,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ActivityEntity(
    val id: String,
    val tripId: String,
    val dayId: String,
    val title: String,
    val locationName: String,
    val notes: String,
    val category: String,
    val startTimeIso: String,
    val durationMinutes: Int,
    val sortOrder: Int,
    val latitude: Double?,
    val longitude: Double?,
    val placeId: String?,
    val estimatedCostCents: Long,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class TravelerEntity(
    val id: String,
    val tripId: String,
    val userId: String?,
    val displayName: String,
    val email: String?,
    val role: String,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ExpenseEntity(
    val id: String,
    val tripId: String,
    val paidByTravelerId: String,
    val title: String,
    val category: String,
    val amountOriginalCents: Long,
    val currency: String,
    val exchangeRateToBrl: Double,
    val amountBrlCents: Long,
    val incurredDateIso: String,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ExpenseSplitEntity(
    val id: String,
    val expenseId: String,
    val travelerId: String,
    val shareAmountBrlCents: Long,
    val isSettled: Boolean,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class BookingEntity(
    val id: String,
    val tripId: String,
    val bookingType: String,
    val providerName: String,
    val confirmationCodeEncrypted: String,
    val checkInEpochMillis: Long,
    val checkOutEpochMillis: Long?,
    val priceBrlCents: Long,
    val notes: String,
    val attachmentId: String?,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ChecklistItemEntity(
    val id: String,
    val tripId: String,
    val title: String,
    val category: String,
    val templateKey: String?,
    val isChecked: Boolean,
    val sortOrder: Int,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class AttachmentEntity(
    val id: String,
    val tripId: String,
    val fileName: String,
    val mimeType: String,
    val localEncryptedPath: String,
    val remoteObjectKey: String?,
    val sizeBytes: Long,
    val isSensitiveDocument: Boolean,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class ReminderEntity(
    val id: String,
    val tripId: String,
    val title: String,
    val reminderType: String,
    val triggerAtEpochMillis: Long,
    val isCompleted: Boolean,
    val version: Long,
    val updatedAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null
)

data class SavedPlaceEntity(
    val id: String,
    val name: String,
    val address: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val placeId: String,
    val savedAtEpochMillis: Long
)
