package br.com.destinai.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class TripStatus(val dbValue: String, val labelPtBr: String) {
    DRAFT("rascunho", "Rascunho"),
    PLANNED("planejada", "Planejada"),
    ONGOING("em_andamento", "Em andamento"),
    COMPLETED("concluida", "Concluída");

    companion object {
        fun fromDb(value: String): TripStatus = entries.firstOrNull { it.dbValue == value } ?: PLANNED
    }
}

enum class MemberRole(val dbValue: String, val labelPtBr: String) {
    OWNER("dono", "Dono"),
    EDITOR("editor", "Editor"),
    VIEWER("leitor", "Leitor");

    companion object {
        fun fromDb(value: String): MemberRole = entries.firstOrNull { it.dbValue == value } ?: VIEWER
    }
}

enum class ActivityCategory(val dbValue: String, val labelPtBr: String) {
    TOUR("passeio", "Passeio"),
    FOOD("alimentacao", "Alimentação"),
    TRANSPORT("transporte", "Transporte"),
    LODGING("hospedagem", "Hospedagem"),
    SHOPPING("compras", "Compras"),
    OTHER("outros", "Outros");

    companion object {
        fun fromDb(value: String): ActivityCategory = entries.firstOrNull { it.dbValue == value } ?: TOUR
    }
}

enum class ExpenseCategory(val dbValue: String, val labelPtBr: String) {
    TRANSPORT("transporte", "Transporte"),
    LODGING("hospedagem", "Hospedagem"),
    FOOD("alimentacao", "Alimentação"),
    TOURS("passeios", "Passeios"),
    SHOPPING("compras", "Compras"),
    OTHER("outros", "Outros");

    companion object {
        fun fromDb(value: String): ExpenseCategory = entries.firstOrNull { it.dbValue == value } ?: OTHER
    }
}

data class Trip(
    val id: String,
    val title: String,
    val destinationSummary: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val travelerCount: Int,
    val totalBudgetCents: Long,
    val currency: String,
    val coverUrl: String?,
    val status: TripStatus,
    val tags: List<String>,
    val checklistDoneCount: Int = 0,
    val checklistTotalCount: Int = 0,
    val version: Long = 1L,
    val updatedAt: Instant = Instant.now()
)

data class Destination(
    val id: String,
    val tripId: String,
    val cityName: String,
    val stateOrCountry: String,
    val latitude: Double,
    val longitude: Double,
    val placeId: String?,
    val sortOrder: Int,
    val version: Long = 1L
)

data class ItineraryDay(
    val id: String,
    val tripId: String,
    val dayNumber: Int,
    val date: LocalDate,
    val title: String,
    val activities: List<Activity> = emptyList(),
    val version: Long = 1L
)

data class Activity(
    val id: String,
    val tripId: String,
    val dayId: String,
    val title: String,
    val locationName: String,
    val notes: String,
    val category: ActivityCategory,
    val startTime: LocalTime,
    val durationMinutes: Int,
    val sortOrder: Int,
    val latitude: Double?,
    val longitude: Double?,
    val placeId: String?,
    val estimatedCostCents: Long = 0L,
    val version: Long = 1L
)

data class Traveler(
    val id: String,
    val tripId: String,
    val userId: String?,
    val displayName: String,
    val email: String?,
    val role: MemberRole,
    val version: Long = 1L
)

data class Expense(
    val id: String,
    val tripId: String,
    val paidByTravelerId: String,
    val title: String,
    val category: ExpenseCategory,
    val amountOriginalCents: Long,
    val currency: String,
    val exchangeRateToBrl: Double,
    val amountBrlCents: Long,
    val incurredDate: LocalDate,
    val splits: List<ExpenseSplit> = emptyList(),
    val version: Long = 1L
)

data class ExpenseSplit(
    val id: String,
    val expenseId: String,
    val travelerId: String,
    val shareAmountBrlCents: Long,
    val isSettled: Boolean,
    val version: Long = 1L
)

data class GroupDebtSettlement(
    val fromTravelerId: String,
    val fromTravelerName: String,
    val toTravelerId: String,
    val toTravelerName: String,
    val amountBrlCents: Long
)

data class Booking(
    val id: String,
    val tripId: String,
    val bookingType: String,
    val providerName: String,
    val confirmationCodeEncrypted: String,
    val checkInDateTime: Instant,
    val checkOutDateTime: Instant?,
    val priceBrlCents: Long,
    val notes: String,
    val attachmentId: String?,
    val version: Long = 1L
)

data class ChecklistItem(
    val id: String,
    val tripId: String,
    val title: String,
    val category: String,
    val templateKey: String?,
    val isChecked: Boolean,
    val sortOrder: Int,
    val version: Long = 1L
)

data class Attachment(
    val id: String,
    val tripId: String,
    val fileName: String,
    val mimeType: String,
    val localEncryptedPath: String,
    val remoteObjectKey: String?,
    val sizeBytes: Long,
    val isSensitiveDocument: Boolean,
    val version: Long = 1L
)

data class Reminder(
    val id: String,
    val tripId: String,
    val title: String,
    val reminderType: String,
    val triggerAt: Instant,
    val isCompleted: Boolean,
    val version: Long = 1L
)

data class SavedPlace(
    val id: String,
    val name: String,
    val address: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val placeId: String,
    val savedAt: Instant
)
