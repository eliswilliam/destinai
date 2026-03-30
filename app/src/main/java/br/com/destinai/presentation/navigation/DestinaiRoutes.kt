package br.com.destinai.presentation.navigation

sealed interface DestinaiRoute {
    data object Trips : DestinaiRoute
    data object Explore : DestinaiRoute
    data class Budget(val tripId: String = "trip-lisboa-2027") : DestinaiRoute
    data object Profile : DestinaiRoute
    data class TripDetail(val tripId: String, val initialTab: Int = 0) : DestinaiRoute
}
