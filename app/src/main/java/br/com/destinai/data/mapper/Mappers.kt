package br.com.destinai.data.mapper

import br.com.destinai.data.local.entity.ActivityEntity
import br.com.destinai.data.local.entity.BookingEntity
import br.com.destinai.data.local.entity.ChecklistItemEntity
import br.com.destinai.data.local.entity.ExpenseEntity
import br.com.destinai.data.local.entity.ExpenseSplitEntity
import br.com.destinai.data.local.entity.ItineraryDayEntity
import br.com.destinai.data.local.entity.ReminderEntity
import br.com.destinai.data.local.entity.TravelerEntity
import br.com.destinai.data.local.entity.TripEntity
import br.com.destinai.domain.model.Activity
import br.com.destinai.domain.model.ActivityCategory
import br.com.destinai.domain.model.Booking
import br.com.destinai.domain.model.ChecklistItem
import br.com.destinai.domain.model.Expense
import br.com.destinai.domain.model.ExpenseCategory
import br.com.destinai.domain.model.ExpenseSplit
import br.com.destinai.domain.model.ItineraryDay
import br.com.destinai.domain.model.MemberRole
import br.com.destinai.domain.model.Reminder
import br.com.destinai.domain.model.Traveler
import br.com.destinai.domain.model.Trip
import br.com.destinai.domain.model.TripStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

fun TripEntity.toDomain(
    checklistDoneCount: Int = 0,
    checklistTotalCount: Int = 0
): Trip = Trip(
    id = id,
    title = title,
    destinationSummary = destinationSummary,
    startDate = LocalDate.parse(startDateIso),
    endDate = LocalDate.parse(endDateIso),
    travelerCount = travelerCount,
    totalBudgetCents = totalBudgetCents,
    currency = currency,
    coverUrl = coverUrl,
    status = TripStatus.fromDb(status),
    tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    checklistDoneCount = checklistDoneCount,
    checklistTotalCount = checklistTotalCount,
    version = version,
    updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis)
)

fun Trip.toEntity(createdAtMillis: Long = updatedAt.toEpochMilli()): TripEntity = TripEntity(
    id = id,
    title = title,
    destinationSummary = destinationSummary,
    startDateIso = startDate.toString(),
    endDateIso = endDate.toString(),
    travelerCount = travelerCount,
    totalBudgetCents = totalBudgetCents,
    currency = currency,
    coverUrl = coverUrl,
    status = status.dbValue,
    tagsCsv = tags.joinToString(","),
    version = version,
    createdAtEpochMillis = createdAtMillis,
    updatedAtEpochMillis = updatedAt.toEpochMilli()
)

fun ItineraryDayEntity.toDomain(activities: List<Activity> = emptyList()): ItineraryDay = ItineraryDay(
    id = id,
    tripId = tripId,
    dayNumber = dayNumber,
    date = LocalDate.parse(tripDateIso),
    title = title,
    activities = activities,
    version = version
)

fun ActivityEntity.toDomain(): Activity = Activity(
    id = id,
    tripId = tripId,
    dayId = dayId,
    title = title,
    locationName = locationName,
    notes = notes,
    category = ActivityCategory.fromDb(category),
    startTime = LocalTime.parse(startTimeIso),
    durationMinutes = durationMinutes,
    sortOrder = sortOrder,
    latitude = latitude,
    longitude = longitude,
    placeId = placeId,
    estimatedCostCents = estimatedCostCents,
    version = version
)

fun Activity.toEntity(nowMillis: Long = System.currentTimeMillis()): ActivityEntity = ActivityEntity(
    id = id,
    tripId = tripId,
    dayId = dayId,
    title = title,
    locationName = locationName,
    notes = notes,
    category = category.dbValue,
    startTimeIso = startTime.toString(),
    durationMinutes = durationMinutes,
    sortOrder = sortOrder,
    latitude = latitude,
    longitude = longitude,
    placeId = placeId,
    estimatedCostCents = estimatedCostCents,
    version = version,
    updatedAtEpochMillis = nowMillis
)

fun TravelerEntity.toDomain(): Traveler = Traveler(
    id = id,
    tripId = tripId,
    userId = userId,
    displayName = displayName,
    email = email,
    role = MemberRole.fromDb(role),
    version = version
)

fun ExpenseEntity.toDomain(splits: List<ExpenseSplit> = emptyList()): Expense = Expense(
    id = id,
    tripId = tripId,
    paidByTravelerId = paidByTravelerId,
    title = title,
    category = ExpenseCategory.fromDb(category),
    amountOriginalCents = amountOriginalCents,
    currency = currency,
    exchangeRateToBrl = exchangeRateToBrl,
    amountBrlCents = amountBrlCents,
    incurredDate = LocalDate.parse(incurredDateIso),
    splits = splits,
    version = version
)

fun ExpenseSplitEntity.toDomain(): ExpenseSplit = ExpenseSplit(
    id = id,
    expenseId = expenseId,
    travelerId = travelerId,
    shareAmountBrlCents = shareAmountBrlCents,
    isSettled = isSettled,
    version = version
)

fun ChecklistItemEntity.toDomain(): ChecklistItem = ChecklistItem(
    id = id,
    tripId = tripId,
    title = title,
    category = category,
    templateKey = templateKey,
    isChecked = isChecked,
    sortOrder = sortOrder,
    version = version
)

fun BookingEntity.toDomain(): Booking = Booking(
    id = id,
    tripId = tripId,
    bookingType = bookingType,
    providerName = providerName,
    confirmationCodeEncrypted = confirmationCodeEncrypted,
    checkInDateTime = Instant.ofEpochMilli(checkInEpochMillis),
    checkOutDateTime = checkOutEpochMillis?.let { Instant.ofEpochMilli(it) },
    priceBrlCents = priceBrlCents,
    notes = notes,
    attachmentId = attachmentId,
    version = version
)

fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    tripId = tripId,
    title = title,
    reminderType = reminderType,
    triggerAt = Instant.ofEpochMilli(triggerAtEpochMillis),
    isCompleted = isCompleted,
    version = version
)
