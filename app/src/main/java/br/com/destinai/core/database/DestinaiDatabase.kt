package br.com.destinai.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import br.com.destinai.data.local.dao.BookingDao
import br.com.destinai.data.local.dao.ChecklistDao
import br.com.destinai.data.local.dao.ExpenseDao
import br.com.destinai.data.local.dao.ItineraryDao
import br.com.destinai.data.local.dao.ReminderDao
import br.com.destinai.data.local.dao.SavedPlaceDao
import br.com.destinai.data.local.dao.TripDao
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class DestinaiDatabase(context: Context) : SQLiteOpenHelper(context, "destinai_offline.db", null, 1) {

    private val tripsState = MutableStateFlow<List<TripEntity>>(emptyList())
    private val travelersState = MutableStateFlow<List<TravelerEntity>>(emptyList())
    private val daysState = MutableStateFlow<List<ItineraryDayEntity>>(emptyList())
    private val activitiesState = MutableStateFlow<List<ActivityEntity>>(emptyList())
    private val expensesState = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    private val splitsState = MutableStateFlow<List<ExpenseSplitEntity>>(emptyList())
    private val checklistState = MutableStateFlow<List<ChecklistItemEntity>>(emptyList())
    private val bookingsState = MutableStateFlow<List<BookingEntity>>(emptyList())
    private val attachmentsState = MutableStateFlow<List<AttachmentEntity>>(emptyList())
    private val remindersState = MutableStateFlow<List<ReminderEntity>>(emptyList())
    private val savedPlacesState = MutableStateFlow<List<SavedPlaceEntity>>(emptyList())

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS trips (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                destination_summary TEXT NOT NULL,
                start_date TEXT NOT NULL,
                end_date TEXT NOT NULL,
                traveler_count INTEGER NOT NULL,
                total_budget_cents INTEGER NOT NULL,
                currency TEXT NOT NULL,
                cover_url TEXT,
                status TEXT NOT NULL,
                tags_csv TEXT NOT NULL,
                version INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                deleted_at INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun tripDao(): TripDao = object : TripDao {
        override fun observeAllActiveTrips(): Flow<List<TripEntity>> =
            tripsState.map { list -> list.filter { it.deletedAtEpochMillis == null }.sortedBy { it.startDateIso } }

        override fun observeTripById(tripId: String): Flow<TripEntity?> =
            tripsState.map { list -> list.firstOrNull { it.id == tripId && it.deletedAtEpochMillis == null } }

        override suspend fun getTripById(tripId: String): TripEntity? =
            tripsState.value.firstOrNull { it.id == tripId && it.deletedAtEpochMillis == null }

        override suspend fun countActiveTrips(): Int =
            tripsState.value.count { it.deletedAtEpochMillis == null }

        override suspend fun upsertTrip(trip: TripEntity) {
            writableDatabase.insertWithOnConflict(
                "trips",
                null,
                ContentValues().apply {
                    put("id", trip.id)
                    put("title", trip.title)
                    put("destination_summary", trip.destinationSummary)
                    put("start_date", trip.startDateIso)
                    put("end_date", trip.endDateIso)
                    put("traveler_count", trip.travelerCount)
                    put("total_budget_cents", trip.totalBudgetCents)
                    put("currency", trip.currency)
                    put("cover_url", trip.coverUrl)
                    put("status", trip.status)
                    put("tags_csv", trip.tagsCsv)
                    put("version", trip.version)
                    put("created_at", trip.createdAtEpochMillis)
                    put("updated_at", trip.updatedAtEpochMillis)
                    put("deleted_at", trip.deletedAtEpochMillis)
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
            tripsState.value = tripsState.value.filterNot { it.id == trip.id } + trip
        }

        override suspend fun upsertDestinations(destinations: List<DestinationEntity>) = Unit

        override suspend fun upsertTravelers(travelers: List<TravelerEntity>) {
            val ids = travelers.map { it.id }.toSet()
            travelersState.value = travelersState.value.filterNot { it.id in ids } + travelers
        }

        override fun observeTravelersByTrip(tripId: String): Flow<List<TravelerEntity>> =
            travelersState.map { list -> list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null } }

        override suspend fun softDeleteTrip(tripId: String, deletedAt: Long) {
            tripsState.value = tripsState.value.map {
                if (it.id == tripId) it.copy(deletedAtEpochMillis = deletedAt, updatedAtEpochMillis = deletedAt, version = it.version + 1)
                else it
            }
        }
    }

    fun itineraryDao(): ItineraryDao = object : ItineraryDao {
        override fun observeDaysForTrip(tripId: String): Flow<List<ItineraryDayEntity>> =
            daysState.map { list -> list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }.sortedBy { it.dayNumber } }

        override fun observeActivitiesForTrip(tripId: String): Flow<List<ActivityEntity>> =
            activitiesState.map { list ->
                list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .sortedWith(compareBy<ActivityEntity> { it.sortOrder }.thenBy { it.startTimeIso })
            }

        override fun observeActivitiesForDay(dayId: String): Flow<List<ActivityEntity>> =
            activitiesState.map { list ->
                list.filter { it.dayId == dayId && it.deletedAtEpochMillis == null }
                    .sortedWith(compareBy<ActivityEntity> { it.sortOrder }.thenBy { it.startTimeIso })
            }

        override suspend fun upsertDay(day: ItineraryDayEntity) {
            daysState.value = daysState.value.filterNot { it.id == day.id } + day
        }

        override suspend fun upsertDays(days: List<ItineraryDayEntity>) {
            val ids = days.map { it.id }.toSet()
            daysState.value = daysState.value.filterNot { it.id in ids } + days
        }

        override suspend fun upsertActivity(activity: ActivityEntity) {
            activitiesState.value = activitiesState.value.filterNot { it.id == activity.id } + activity
        }

        override suspend fun upsertActivities(activities: List<ActivityEntity>) {
            val ids = activities.map { it.id }.toSet()
            activitiesState.value = activitiesState.value.filterNot { it.id in ids } + activities
        }

        override suspend fun updateActivities(activities: List<ActivityEntity>) {
            upsertActivities(activities)
        }

        override suspend fun softDeleteActivity(activityId: String, deletedAt: Long) {
            activitiesState.value = activitiesState.value.map {
                if (it.id == activityId) it.copy(deletedAtEpochMillis = deletedAt) else it
            }
        }
    }

    fun expenseDao(): ExpenseDao = object : ExpenseDao {
        override fun observeExpensesForTrip(tripId: String): Flow<List<ExpenseEntity>> =
            expensesState.map { list ->
                list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .sortedByDescending { it.incurredDateIso }
            }

        override fun observeSplitsForTrip(tripId: String): Flow<List<ExpenseSplitEntity>> =
            splitsState.map { splits ->
                val tripExpenseIds = expensesState.value
                    .filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .map { it.id }
                    .toSet()
                splits.filter { it.expenseId in tripExpenseIds && it.deletedAtEpochMillis == null }
            }

        override suspend fun upsertExpense(expense: ExpenseEntity) {
            expensesState.value = expensesState.value.filterNot { it.id == expense.id } + expense
        }

        override suspend fun upsertSplits(splits: List<ExpenseSplitEntity>) {
            val ids = splits.map { it.id }.toSet()
            splitsState.value = splitsState.value.filterNot { it.id in ids } + splits
        }

        override suspend fun settleAllSplitsForTrip(tripId: String, now: Long) {
            val tripExpenseIds = expensesState.value
                .filter { it.tripId == tripId }
                .map { it.id }
                .toSet()
            splitsState.value = splitsState.value.map {
                if (it.expenseId in tripExpenseIds) it.copy(isSettled = true, updatedAtEpochMillis = now, version = it.version + 1)
                else it
            }
        }
    }

    fun checklistDao(): ChecklistDao = object : ChecklistDao {
        override fun observeChecklistForTrip(tripId: String): Flow<List<ChecklistItemEntity>> =
            checklistState.map { list ->
                list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .sortedBy { it.sortOrder }
            }

        override fun observeAllChecklistItems(): Flow<List<ChecklistItemEntity>> =
            checklistState.map { list -> list.filter { it.deletedAtEpochMillis == null } }

        override suspend fun upsertItems(items: List<ChecklistItemEntity>) {
            val ids = items.map { it.id }.toSet()
            checklistState.value = checklistState.value.filterNot { it.id in ids } + items
        }

        override suspend fun upsertItem(item: ChecklistItemEntity) {
            checklistState.value = checklistState.value.filterNot { it.id == item.id } + item
        }

        override suspend fun toggleChecked(itemId: String, checked: Boolean, now: Long) {
            checklistState.value = checklistState.value.map {
                if (it.id == itemId) it.copy(isChecked = checked, updatedAtEpochMillis = now, version = it.version + 1)
                else it
            }
        }
    }

    fun bookingDao(): BookingDao = object : BookingDao {
        override fun observeBookingsForTrip(tripId: String): Flow<List<BookingEntity>> =
            bookingsState.map { list ->
                list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .sortedBy { it.checkInEpochMillis }
            }

        override suspend fun upsertBooking(booking: BookingEntity) {
            bookingsState.value = bookingsState.value.filterNot { it.id == booking.id } + booking
        }

        override suspend fun upsertBookings(bookings: List<BookingEntity>) {
            val ids = bookings.map { it.id }.toSet()
            bookingsState.value = bookingsState.value.filterNot { it.id in ids } + bookings
        }

        override suspend fun upsertAttachment(attachment: AttachmentEntity) {
            attachmentsState.value = attachmentsState.value.filterNot { it.id == attachment.id } + attachment
        }

        override fun observeAttachmentsForTrip(tripId: String): Flow<List<AttachmentEntity>> =
            attachmentsState.map { list -> list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null } }
    }

    fun reminderDao(): ReminderDao = object : ReminderDao {
        override fun observeRemindersForTrip(tripId: String): Flow<List<ReminderEntity>> =
            remindersState.map { list ->
                list.filter { it.tripId == tripId && it.deletedAtEpochMillis == null }
                    .sortedBy { it.triggerAtEpochMillis }
            }

        override suspend fun upsertReminder(reminder: ReminderEntity) {
            remindersState.value = remindersState.value.filterNot { it.id == reminder.id } + reminder
        }

        override suspend fun upsertReminders(reminders: List<ReminderEntity>) {
            val ids = reminders.map { it.id }.toSet()
            remindersState.value = remindersState.value.filterNot { it.id in ids } + reminders
        }
    }

    fun savedPlaceDao(): SavedPlaceDao = object : SavedPlaceDao {
        override fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>> = savedPlacesState
        override suspend fun upsertSavedPlace(place: SavedPlaceEntity) {
            savedPlacesState.value = savedPlacesState.value.filterNot { it.id == place.id } + place
        }
    }
}
