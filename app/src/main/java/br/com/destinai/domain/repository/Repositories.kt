package br.com.destinai.domain.repository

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
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    fun observeAllActiveTrips(): Flow<List<Trip>>
    fun observeTripById(tripId: String): Flow<Trip?>
    fun observeTravelersByTrip(tripId: String): Flow<List<Traveler>>
    suspend fun createOrUpdateTrip(
        trip: Trip,
        destinations: List<Destination>,
        ownerName: String
    )
    suspend fun deleteTrip(tripId: String)
}

interface ItineraryRepository {
    fun observeDaysWithActivities(tripId: String): Flow<List<ItineraryDay>>
    suspend fun saveActivity(activity: Activity)
    suspend fun deleteActivity(activityId: String)
    suspend fun moveActivityOrder(dayId: String, activityId: String, moveUp: Boolean)
    suspend fun reorderActivities(dayId: String, orderedActivityIds: List<String>)
    suspend fun optimizeDayRoute2Opt(dayId: String)
}

interface BudgetRepository {
    fun observeExpensesForTrip(tripId: String): Flow<List<Expense>>
    fun observeGroupSettlements(tripId: String): Flow<List<GroupDebtSettlement>>
    suspend fun addExpenseEqualSplit(
        tripId: String,
        title: String,
        categoryDb: String,
        amountOriginalCents: Long,
        currency: String,
        exchangeRateToBrl: Double
    )
    suspend fun settleAllTripBalances(tripId: String)
}

interface ExtrasRepository {
    fun observeChecklistForTrip(tripId: String): Flow<List<ChecklistItem>>
    fun observeBookingsForTrip(tripId: String): Flow<List<Booking>>
    fun observeRemindersForTrip(tripId: String): Flow<List<Reminder>>
    suspend fun toggleChecklistItem(itemId: String, checked: Boolean)
    suspend fun addChecklistItem(tripId: String, title: String, category: String)
    suspend fun applyChecklistTemplate(tripId: String, templateKey: String)
}
