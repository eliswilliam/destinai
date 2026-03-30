package br.com.destinai.data.repository

import br.com.destinai.data.local.dao.BookingDao
import br.com.destinai.data.local.dao.ChecklistDao
import br.com.destinai.data.local.dao.ExpenseDao
import br.com.destinai.data.local.dao.ItineraryDao
import br.com.destinai.data.local.dao.ReminderDao
import br.com.destinai.data.local.dao.TripDao
import br.com.destinai.data.local.entity.ChecklistItemEntity
import br.com.destinai.data.local.entity.DestinationEntity
import br.com.destinai.data.local.entity.ExpenseEntity
import br.com.destinai.data.local.entity.ExpenseSplitEntity
import br.com.destinai.data.local.entity.ItineraryDayEntity
import br.com.destinai.data.local.entity.TravelerEntity
import br.com.destinai.data.mapper.toDomain
import br.com.destinai.data.mapper.toEntity
import br.com.destinai.domain.model.Activity
import br.com.destinai.domain.model.Booking
import br.com.destinai.domain.model.ChecklistItem
import br.com.destinai.domain.model.Destination
import br.com.destinai.domain.model.Expense
import br.com.destinai.domain.model.GroupDebtSettlement
import br.com.destinai.domain.model.ItineraryDay
import br.com.destinai.domain.model.Reminder
import br.com.destinai.domain.model.Traveler
import br.com.destinai.domain.model.Trip
import br.com.destinai.domain.repository.BudgetRepository
import br.com.destinai.domain.repository.ExtrasRepository
import br.com.destinai.domain.repository.ItineraryRepository
import br.com.destinai.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

class TripRepositoryImpl(
    private val tripDao: TripDao,
    private val itineraryDao: ItineraryDao,
    private val checklistDao: ChecklistDao
) : TripRepository {

    override fun observeAllActiveTrips(): Flow<List<Trip>> = combine(
        tripDao.observeAllActiveTrips(),
        checklistDao.observeAllChecklistItems()
    ) { trips, checklist ->
        val byTrip = checklist.groupBy { it.tripId }
        trips.map { entity ->
            val items = byTrip[entity.id].orEmpty()
            entity.toDomain(
                checklistDoneCount = items.count { it.isChecked },
                checklistTotalCount = items.size
            )
        }
    }

    override fun observeTripById(tripId: String): Flow<Trip?> = combine(
        tripDao.observeTripById(tripId),
        checklistDao.observeChecklistForTrip(tripId)
    ) { entity, checklist ->
        entity?.toDomain(
            checklistDoneCount = checklist.count { it.isChecked },
            checklistTotalCount = checklist.size
        )
    }

    override fun observeTravelersByTrip(tripId: String): Flow<List<Traveler>> =
        tripDao.observeTravelersByTrip(tripId).map { list -> list.map { it.toDomain() } }

    override suspend fun createOrUpdateTrip(
        trip: Trip,
        destinations: List<Destination>,
        ownerName: String
    ) {
        val now = System.currentTimeMillis()
        val existing = tripDao.getTripById(trip.id)
        val createdAt = existing?.createdAtEpochMillis ?: now
        val nextVersion = if (existing == null) 1L else existing.version + 1L

        tripDao.upsertTrip(
            trip.copy(version = nextVersion).toEntity(createdAtMillis = createdAt)
        )

        if (destinations.isNotEmpty()) {
            tripDao.upsertDestinations(
                destinations.mapIndexed { idx, dest ->
                    DestinationEntity(
                        id = dest.id,
                        tripId = trip.id,
                        cityName = dest.cityName,
                        stateOrCountry = dest.stateOrCountry,
                        latitude = dest.latitude,
                        longitude = dest.longitude,
                        placeId = dest.placeId,
                        sortOrder = idx + 1,
                        version = dest.version,
                        updatedAtEpochMillis = now
                    )
                }
            )
        }

        if (existing == null) {
            tripDao.upsertTravelers(
                listOf(
                    TravelerEntity(
                        id = "trav-${UUID.randomUUID()}",
                        tripId = trip.id,
                        userId = "user-owner",
                        displayName = ownerName,
                        email = null,
                        role = "dono",
                        version = 1L,
                        updatedAtEpochMillis = now
                    )
                )
            )
            val totalDays = ChronoUnit.DAYS.between(trip.startDate, trip.endDate)
                .toInt()
                .coerceIn(0, 30) + 1
            val days = (0 until totalDays).map { offset ->
                val date = trip.startDate.plusDays(offset.toLong())
                ItineraryDayEntity(
                    id = "day-${trip.id}-${offset + 1}",
                    tripId = trip.id,
                    dayNumber = offset + 1,
                    tripDateIso = date.toString(),
                    title = if (offset == 0) trip.title else "Dia ${offset + 1} em ${trip.title}",
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            }
            itineraryDao.upsertDays(days)
        }
    }

    override suspend fun deleteTrip(tripId: String) {
        tripDao.softDeleteTrip(tripId, System.currentTimeMillis())
    }
}

class ItineraryRepositoryImpl(
    private val itineraryDao: ItineraryDao
) : ItineraryRepository {

    override fun observeDaysWithActivities(tripId: String): Flow<List<ItineraryDay>> = combine(
        itineraryDao.observeDaysForTrip(tripId),
        itineraryDao.observeActivitiesForTrip(tripId)
    ) { days, activities ->
        val grouped = activities.map { it.toDomain() }
            .sortedWith(compareBy<Activity> { it.sortOrder }.thenBy { it.startTime })
            .groupBy { it.dayId }
        days.map { dayEntity ->
            dayEntity.toDomain(activities = grouped[dayEntity.id].orEmpty())
        }
    }

    override suspend fun saveActivity(activity: Activity) {
        val now = System.currentTimeMillis()
        itineraryDao.upsertActivity(activity.toEntity(nowMillis = now))
    }

    override suspend fun deleteActivity(activityId: String) {
        itineraryDao.softDeleteActivity(activityId, System.currentTimeMillis())
    }

    override suspend fun moveActivityOrder(dayId: String, activityId: String, moveUp: Boolean) {
        val current = itineraryDao.observeActivitiesForDay(dayId).first()
            .sortedWith(compareBy({ it.sortOrder }, { it.startTimeIso }))
            .toMutableList()
        val index = current.indexOfFirst { it.id == activityId }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in current.indices) return

        val item = current.removeAt(index)
        current.add(targetIndex, item)
        val now = System.currentTimeMillis()
        val updated = current.mapIndexed { idx, entity ->
            entity.copy(
                sortOrder = idx + 1,
                version = entity.version + 1,
                updatedAtEpochMillis = now
            )
        }
        itineraryDao.updateActivities(updated)
    }

    override suspend fun reorderActivities(dayId: String, orderedActivityIds: List<String>) {
        val current = itineraryDao.observeActivitiesForDay(dayId).first()
        val byId = current.associateBy { it.id }
        val now = System.currentTimeMillis()
        val reordered = orderedActivityIds.mapIndexedNotNull { index, id ->
            byId[id]?.copy(
                sortOrder = index + 1,
                version = (byId[id]?.version ?: 1L) + 1L,
                updatedAtEpochMillis = now
            )
        }
        if (reordered.isNotEmpty()) {
            itineraryDao.updateActivities(reordered)
        }
    }

    override suspend fun optimizeDayRoute2Opt(dayId: String) {
        val current = itineraryDao.observeActivitiesForDay(dayId).first()
        if (current.size <= 2) return

        val withCoords = current.filter { it.latitude != null && it.longitude != null }.toMutableList()
        val withoutCoords = current.filter { it.latitude == null || it.longitude == null }
        if (withCoords.size <= 2) return

        val route = mutableListOf(withCoords.removeAt(0))
        while (withCoords.isNotEmpty()) {
            val last = route.last()
            val nearestIdx = withCoords.indices.minByOrNull { idx ->
                val candidate = withCoords[idx]
                haversineKm(
                    last.latitude ?: 0.0,
                    last.longitude ?: 0.0,
                    candidate.latitude ?: 0.0,
                    candidate.longitude ?: 0.0
                )
            } ?: 0
            route.add(withCoords.removeAt(nearestIdx))
        }

        val combined = route + withoutCoords
        val now = System.currentTimeMillis()
        val updated = combined.mapIndexed { idx, entity ->
            entity.copy(
                sortOrder = idx + 1,
                version = entity.version + 1,
                updatedAtEpochMillis = now
            )
        }
        itineraryDao.updateActivities(updated)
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
}

class BudgetRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val tripDao: TripDao
) : BudgetRepository {

    override fun observeExpensesForTrip(tripId: String): Flow<List<Expense>> = combine(
        expenseDao.observeExpensesForTrip(tripId),
        expenseDao.observeSplitsForTrip(tripId)
    ) { expenses, splits ->
        val byExpense = splits.map { it.toDomain() }.groupBy { it.expenseId }
        expenses.map { it.toDomain(splits = byExpense[it.id].orEmpty()) }
    }

    override fun observeGroupSettlements(tripId: String): Flow<List<GroupDebtSettlement>> = combine(
        observeExpensesForTrip(tripId),
        tripDao.observeTravelersByTrip(tripId)
    ) { expenses, travelers ->
        val domainTravelers = travelers.map { it.toDomain() }
        computeSettlements(expenses, domainTravelers)
    }

    override suspend fun addExpenseEqualSplit(
        tripId: String,
        title: String,
        categoryDb: String,
        amountOriginalCents: Long,
        currency: String,
        exchangeRateToBrl: Double
    ) {
        val travelers = tripDao.observeTravelersByTrip(tripId).first()
        val payer = travelers.firstOrNull() ?: return
        val now = System.currentTimeMillis()
        val amountBrlCents = (amountOriginalCents * exchangeRateToBrl).roundToLong()
        val expenseId = "exp-${UUID.randomUUID()}"
        val expense = ExpenseEntity(
            id = expenseId,
            tripId = tripId,
            paidByTravelerId = payer.id,
            title = title,
            category = categoryDb,
            amountOriginalCents = amountOriginalCents,
            currency = currency,
            exchangeRateToBrl = exchangeRateToBrl,
            amountBrlCents = amountBrlCents,
            incurredDateIso = LocalDate.now().toString(),
            version = 1L,
            updatedAtEpochMillis = now
        )
        val count = travelers.size.coerceAtLeast(1)
        val share = amountBrlCents / count
        val splits = travelers.map { traveler ->
            ExpenseSplitEntity(
                id = "sp-${UUID.randomUUID()}",
                expenseId = expenseId,
                travelerId = traveler.id,
                shareAmountBrlCents = share,
                isSettled = false,
                version = 1L,
                updatedAtEpochMillis = now
            )
        }
        expenseDao.upsertExpenseWithSplits(expense, splits)
    }

    override suspend fun settleAllTripBalances(tripId: String) {
        expenseDao.settleAllSplitsForTrip(tripId, System.currentTimeMillis())
    }

    private fun computeSettlements(
        expenses: List<Expense>,
        travelers: List<Traveler>
    ): List<GroupDebtSettlement> {
        if (travelers.size < 2) return emptyList()
        val netBalance = mutableMapOf<String, Long>()
        travelers.forEach { netBalance[it.id] = 0L }

        expenses.forEach { expense ->
            val unsettled = expense.splits.filter { !it.isSettled }
            if (unsettled.isNotEmpty()) {
                val totalUnsettled = unsettled.sumOf { it.shareAmountBrlCents }
                netBalance[expense.paidByTravelerId] =
                    (netBalance[expense.paidByTravelerId] ?: 0L) + totalUnsettled
                unsettled.forEach { split ->
                    netBalance[split.travelerId] =
                        (netBalance[split.travelerId] ?: 0L) - split.shareAmountBrlCents
                }
            }
        }

        val debtors = netBalance.filter { it.value < 0L }.map { it.key to -it.value }.toMutableList()
        val creditors = netBalance.filter { it.value > 0L }.map { it.key to it.value }.toMutableList()
        val nameById = travelers.associate { it.id to it.displayName }

        val settlements = mutableListOf<GroupDebtSettlement>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtorId, debt) = debtors[i]
            val (creditorId, credit) = creditors[j]
            val amount = minOf(debt, credit)
            if (amount > 0L) {
                settlements.add(
                    GroupDebtSettlement(
                        fromTravelerId = debtorId,
                        fromTravelerName = nameById[debtorId] ?: "Viajante",
                        toTravelerId = creditorId,
                        toTravelerName = nameById[creditorId] ?: "Viajante",
                        amountBrlCents = amount
                    )
                )
            }
            debtors[i] = debtorId to (debt - amount)
            creditors[j] = creditorId to (credit - amount)
            if (debtors[i].second == 0L) i++
            if (creditors[j].second == 0L) j++
        }
        return settlements
    }
}

class ExtrasRepositoryImpl(
    private val checklistDao: ChecklistDao,
    private val bookingDao: BookingDao,
    private val reminderDao: ReminderDao
) : ExtrasRepository {

    override fun observeChecklistForTrip(tripId: String): Flow<List<ChecklistItem>> =
        checklistDao.observeChecklistForTrip(tripId).map { list -> list.map { it.toDomain() } }

    override fun observeBookingsForTrip(tripId: String): Flow<List<Booking>> =
        bookingDao.observeBookingsForTrip(tripId).map { list -> list.map { it.toDomain() } }

    override fun observeRemindersForTrip(tripId: String): Flow<List<Reminder>> =
        reminderDao.observeRemindersForTrip(tripId).map { list -> list.map { it.toDomain() } }

    override suspend fun toggleChecklistItem(itemId: String, checked: Boolean) {
        checklistDao.toggleChecked(itemId, checked, System.currentTimeMillis())
    }

    override suspend fun addChecklistItem(tripId: String, title: String, category: String) {
        val existingCount = checklistDao.observeChecklistForTrip(tripId).first().size
        val now = System.currentTimeMillis()
        checklistDao.upsertItem(
            ChecklistItemEntity(
                id = "chk-${UUID.randomUUID()}",
                tripId = tripId,
                title = title,
                category = category,
                templateKey = "personalizado",
                isChecked = false,
                sortOrder = existingCount + 1,
                version = 1L,
                updatedAtEpochMillis = now
            )
        )
    }

    override suspend fun applyChecklistTemplate(tripId: String, templateKey: String) {
        val templates = when (templateKey) {
            "praia" -> listOf(
                "Protetor solar FPS 50+" to "Saúde",
                "Roupa de banho e saída de praia" to "Roupas",
                "Chinelo e óculos de sol" to "Acessórios",
                "Repelente contra insetos" to "Saúde"
            )
            "frio" -> listOf(
                "Segunda pele térmica" to "Roupas",
                "Casaco impermeável / corta-vento" to "Roupas",
                "Luvas, gorro e cachecol" to "Acessórios",
                "Hidratante labial e corporal" to "Saúde"
            )
            else -> listOf(
                "Passaporte válido" to "Documentos",
                "Seguro viagem internacional" to "Documentos",
                "Adaptador universal de tomada" to "Eletrônicos",
                "Cartão multimoeda internacional" to "Finanças"
            )
        }
        val baseOrder = checklistDao.observeChecklistForTrip(tripId).first().size
        val now = System.currentTimeMillis()
        val entities = templates.mapIndexed { idx, (title, cat) ->
            ChecklistItemEntity(
                id = "chk-${UUID.randomUUID()}",
                tripId = tripId,
                title = title,
                category = cat,
                templateKey = templateKey,
                isChecked = false,
                sortOrder = baseOrder + idx + 1,
                version = 1L,
                updatedAtEpochMillis = now
            )
        }
        checklistDao.upsertItems(entities)
    }
}
