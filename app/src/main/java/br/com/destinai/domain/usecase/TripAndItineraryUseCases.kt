package br.com.destinai.domain.usecase

import br.com.destinai.domain.model.Activity
import br.com.destinai.domain.model.Destination
import br.com.destinai.domain.model.Trip
import br.com.destinai.domain.repository.ItineraryRepository
import br.com.destinai.domain.repository.TripRepository

class SaveTripUseCase(
    private val tripRepository: TripRepository
) {
    suspend operator fun invoke(
        trip: Trip,
        destinations: List<Destination> = emptyList(),
        ownerName: String = "Marina"
    ) {
        require(trip.title.isNotBlank()) { "O nome da viagem é obrigatório." }
        require(!trip.endDate.isBefore(trip.startDate)) { "A data final deve ser igual ou posterior à data inicial." }
        tripRepository.createOrUpdateTrip(trip, destinations, ownerName)
    }
}

class DeleteTripUseCase(
    private val tripRepository: TripRepository
) {
    suspend operator fun invoke(tripId: String) {
        tripRepository.deleteTrip(tripId)
    }
}

class SaveActivityUseCase(
    private val itineraryRepository: ItineraryRepository
) {
    suspend operator fun invoke(activity: Activity) {
        require(activity.title.isNotBlank()) { "O título da atividade é obrigatório." }
        itineraryRepository.saveActivity(activity)
    }
}

class ReorderDayActivitiesUseCase(
    private val itineraryRepository: ItineraryRepository
) {
    suspend fun moveSingle(dayId: String, activityId: String, moveUp: Boolean) {
        itineraryRepository.moveActivityOrder(dayId, activityId, moveUp)
    }

    suspend fun optimize2Opt(dayId: String) {
        itineraryRepository.optimizeDayRoute2Opt(dayId)
    }
}
