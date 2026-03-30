package br.com.destinai.data.local.dao

import br.com.destinai.data.local.entity.ActivityEntity
import br.com.destinai.data.local.entity.AttachmentEntity
import br.com.destinai.data.local.entity.BookingEntity
import br.com.destinai.data.local.entity.ChecklistItemEntity
import br.com.destinai.data.local.entity.DestinationEntity
import br.com.destinai.data.local.entity.ExpenseEntity
import br.com.destinai.data.local.entity.ExpenseSplitEntity
import br.com.destinai.data.local.entity.ItineraryDayEntity
import br.com.destinai.data.local.entity.ReminderEntity
import br.com.destinai.data.local.entity.SavedPlaceEntity
import br.com.destinai.data.local.entity.TravelerEntity
import br.com.destinai.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow

interface TripDao {
    fun observeAllActiveTrips(): Flow<List<TripEntity>>
    fun observeTripById(tripId: String): Flow<TripEntity?>
    suspend fun getTripById(tripId: String): TripEntity?
    suspend fun countActiveTrips(): Int
    suspend fun upsertTrip(trip: TripEntity)
    suspend fun upsertDestinations(destinations: List<DestinationEntity>)
    suspend fun upsertTravelers(travelers: List<TravelerEntity>)
    fun observeTravelersByTrip(tripId: String): Flow<List<TravelerEntity>>
    suspend fun softDeleteTrip(tripId: String, deletedAt: Long)
}

interface ItineraryDao {
    fun observeDaysForTrip(tripId: String): Flow<List<ItineraryDayEntity>>
    fun observeActivitiesForTrip(tripId: String): Flow<List<ActivityEntity>>
    fun observeActivitiesForDay(dayId: String): Flow<List<ActivityEntity>>
    suspend fun upsertDay(day: ItineraryDayEntity)
    suspend fun upsertDays(days: List<ItineraryDayEntity>)
    suspend fun upsertActivity(activity: ActivityEntity)
    suspend fun upsertActivities(activities: List<ActivityEntity>)
    suspend fun updateActivities(activities: List<ActivityEntity>)
    suspend fun softDeleteActivity(activityId: String, deletedAt: Long)
}

interface ExpenseDao {
    fun observeExpensesForTrip(tripId: String): Flow<List<ExpenseEntity>>
    fun observeSplitsForTrip(tripId: String): Flow<List<ExpenseSplitEntity>>
    suspend fun upsertExpense(expense: ExpenseEntity)
    suspend fun upsertSplits(splits: List<ExpenseSplitEntity>)
    suspend fun upsertExpenseWithSplits(expense: ExpenseEntity, splits: List<ExpenseSplitEntity>) {
        upsertExpense(expense)
        upsertSplits(splits)
    }
    suspend fun settleAllSplitsForTrip(tripId: String, now: Long)
}

interface ChecklistDao {
    fun observeChecklistForTrip(tripId: String): Flow<List<ChecklistItemEntity>>
    fun observeAllChecklistItems(): Flow<List<ChecklistItemEntity>>
    suspend fun upsertItems(items: List<ChecklistItemEntity>)
    suspend fun upsertItem(item: ChecklistItemEntity)
    suspend fun toggleChecked(itemId: String, checked: Boolean, now: Long)
}

interface BookingDao {
    fun observeBookingsForTrip(tripId: String): Flow<List<BookingEntity>>
    suspend fun upsertBooking(booking: BookingEntity)
    suspend fun upsertBookings(bookings: List<BookingEntity>)
    suspend fun upsertAttachment(attachment: AttachmentEntity)
    fun observeAttachmentsForTrip(tripId: String): Flow<List<AttachmentEntity>>
}

interface ReminderDao {
    fun observeRemindersForTrip(tripId: String): Flow<List<ReminderEntity>>
    suspend fun upsertReminder(reminder: ReminderEntity)
    suspend fun upsertReminders(reminders: List<ReminderEntity>)
}

interface SavedPlaceDao {
    fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>
    suspend fun upsertSavedPlace(place: SavedPlaceEntity)
}
