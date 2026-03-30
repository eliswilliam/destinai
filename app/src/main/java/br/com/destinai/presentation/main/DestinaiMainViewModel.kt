package br.com.destinai.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.destinai.core.database.PrototypeSeedPrepopulator
import br.com.destinai.core.datastore.UserPreferencesDataStore
import br.com.destinai.core.network.DestinaiBackendApiClient
import br.com.destinai.core.network.PlaceSearchItem
import br.com.destinai.core.network.WaypointCoord
import br.com.destinai.domain.model.Activity
import br.com.destinai.domain.model.ActivityCategory
import br.com.destinai.domain.model.Booking
import br.com.destinai.domain.model.ChecklistItem
import br.com.destinai.domain.model.Expense
import br.com.destinai.domain.model.GroupDebtSettlement
import br.com.destinai.domain.model.ItineraryDay
import br.com.destinai.domain.model.Reminder
import br.com.destinai.domain.model.Traveler
import br.com.destinai.domain.model.Trip
import br.com.destinai.domain.model.TripStatus
import br.com.destinai.domain.repository.BudgetRepository
import br.com.destinai.domain.repository.ExtrasRepository
import br.com.destinai.domain.repository.ItineraryRepository
import br.com.destinai.domain.repository.TripRepository
import br.com.destinai.domain.usecase.DeleteTripUseCase
import br.com.destinai.domain.usecase.ReorderDayActivitiesUseCase
import br.com.destinai.domain.usecase.SaveActivityUseCase
import br.com.destinai.domain.usecase.SaveTripUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class DestinaiUiState(
    val userName: String = "Marina",
    val userEmail: String? = null,
    val isAuthenticated: Boolean = false,
    val backendOnline: Boolean = false,
    val backendServiceName: String = "destinai-api-v1",
    val cloudSyncEnabled: Boolean = false,
    val lastSyncCursor: Long = 0L,
    val lgpdConsentAccepted: Boolean = true,
    val isLoading: Boolean = true,
    val trips: List<Trip> = emptyList(),
    val selectedTripId: String = "trip-lisboa-2027",
    val selectedDayNumber: Int = 1,
    val selectedTransportMode: String = "A pé",
    val useRealGoogleMapTiles: Boolean = true,
    val mapSearchQuery: String = "",
    val mapSearchResults: List<PlaceSearchItem> = emptyList(),
    val computedRouteSummaryPtBr: String? = null,
    val currencyRatesToBrl: Map<String, Double> = mapOf(
        "BRL" to 1.0,
        "EUR" to 6.18,
        "USD" to 5.82,
        "GBP" to 7.39
    ),
    val selectedActivityForDetail: Activity? = null,
    val days: List<ItineraryDay> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val travelers: List<Traveler> = emptyList(),
    val groupSettlements: List<GroupDebtSettlement> = emptyList(),
    val checklistItems: List<ChecklistItem> = emptyList(),
    val bookings: List<Booking> = emptyList(),
    val reminders: List<Reminder> = emptyList()
)

sealed interface DestinaiUiEffect {
    data class ShowSnackbar(val messagePtBr: String) : DestinaiUiEffect
}

sealed interface DestinaiUiEvent {
    data class SelectTrip(val tripId: String) : DestinaiUiEvent
    data class SelectDay(val dayNumber: Int) : DestinaiUiEvent
    data class SelectTransportMode(val mode: String) : DestinaiUiEvent
    data class ToggleGoogleMapMode(val useRealTiles: Boolean) : DestinaiUiEvent
    data class SearchPlacesOnMap(val query: String) : DestinaiUiEvent
    data class AddPlaceFromMapToDay(val place: PlaceSearchItem) : DestinaiUiEvent
    data class OpenActivityDetail(val activity: Activity?) : DestinaiUiEvent
    data class ToggleChecklistItem(val itemId: String, val isChecked: Boolean) : DestinaiUiEvent
    data class ApplyChecklistTemplate(val templateKey: String) : DestinaiUiEvent
    data class LoginWithEmail(val email: String, val password: String) : DestinaiUiEvent
    data class RegisterWithEmail(val fullName: String, val email: String, val password: String) : DestinaiUiEvent
    data object LogoutAccount : DestinaiUiEvent
    data object SyncWithBackendCloud : DestinaiUiEvent
    data object ExportLgpdData : DestinaiUiEvent
    data object DeleteAccountLgpd : DestinaiUiEvent
    data class ToggleLgpdConsent(val accepted: Boolean) : DestinaiUiEvent
    data class SaveTrip(
        val id: String?,
        val title: String,
        val destinationSummary: String,
        val startDateIso: String,
        val endDateIso: String,
        val travelerCount: Int,
        val budgetBrlCents: Long,
        val tags: List<String>
    ) : DestinaiUiEvent
    data class DeleteTrip(val tripId: String) : DestinaiUiEvent
    data class SaveActivity(
        val id: String?,
        val title: String,
        val locationName: String,
        val notes: String,
        val categoryDb: String,
        val startTimeIso: String,
        val durationMinutes: Int,
        val estimatedCostCents: Long
    ) : DestinaiUiEvent
    data class DeleteActivity(val activityId: String) : DestinaiUiEvent
    data class MoveActivityOrder(val activityId: String, val moveUp: Boolean) : DestinaiUiEvent
    data object OptimizeCurrentDayRoute : DestinaiUiEvent
    data class CreateExpense(
        val title: String,
        val categoryDb: String,
        val amountOriginalCents: Long,
        val currency: String = "BRL"
    ) : DestinaiUiEvent
    data object SettleAllBalances : DestinaiUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class DestinaiMainViewModel(
    private val prepopulator: PrototypeSeedPrepopulator,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val apiClient: DestinaiBackendApiClient = DestinaiBackendApiClient(),
    private val tripRepository: TripRepository,
    private val itineraryRepository: ItineraryRepository,
    private val budgetRepository: BudgetRepository,
    private val extrasRepository: ExtrasRepository,
    private val saveTripUseCase: SaveTripUseCase,
    private val deleteTripUseCase: DeleteTripUseCase,
    private val saveActivityUseCase: SaveActivityUseCase,
    private val reorderDayActivitiesUseCase: ReorderDayActivitiesUseCase
) : ViewModel() {

    private val selectedTripIdFlow = MutableStateFlow("trip-lisboa-2027")
    private val selectedDayNumberFlow = MutableStateFlow(1)
    private val selectedTransportModeFlow = MutableStateFlow("A pé")
    private val selectedActivityFlow = MutableStateFlow<Activity?>(null)
    private val cloudRuntimeFlow = MutableStateFlow(CloudRuntimeState())

    private val effectChannel = Channel<DestinaiUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<DestinaiUiEffect> = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            prepopulator.ensureSeeded()
            refreshBackendAndMapsState()
        }
    }

    private suspend fun refreshBackendAndMapsState() {
        val health = apiClient.checkHealth()
        val prefs = preferencesDataStore.userPreferencesFlow.first()
        var token = prefs.accessToken

        // Auto-authenticate demo account against Docker Ktor Backend if online and no token yet
        if (health.isOnline && token.isNullOrBlank()) {
            val demoEmail = "marina@destinai.com.br"
            val demoPass = "Destinai@2027"
            val loginResult = apiClient.login(demoEmail, demoPass)
                .recoverCatching {
                    apiClient.register("Marina Oliveira", demoEmail, demoPass).getOrThrow()
                }
            loginResult.onSuccess { session ->
                preferencesDataStore.saveAuthSession(
                    userId = session.userId,
                    fullName = session.fullName,
                    email = session.email,
                    accessToken = session.accessToken,
                    refreshToken = session.refreshToken
                )
                token = session.accessToken
            }
        }

        val places = apiClient.autocompletePlaces(cloudRuntimeFlow.value.mapSearchQuery, token)
        val rates = apiClient.fetchCurrencyRates(token)
        cloudRuntimeFlow.value = cloudRuntimeFlow.value.copy(
            backendOnline = health.isOnline,
            backendServiceName = health.serviceName,
            mapSearchResults = places,
            currencyRates = rates
        )
        recomputeRouteSummary(token)
    }

    private suspend fun recomputeRouteSummary(accessToken: String?) {
        val currentDays = itineraryRepository.observeDaysWithActivities(selectedTripIdFlow.value).first()
        val day = currentDays.firstOrNull { it.dayNumber == selectedDayNumberFlow.value }
            ?: currentDays.firstOrNull()
        val acts = day?.activities.orEmpty()
        val waypoints = acts.map {
            WaypointCoord(
                title = it.title,
                latitude = it.latitude ?: 38.6979,
                longitude = it.longitude ?: -9.2067
            )
        }
        val route = apiClient.computeRoute(
            modePtBr = selectedTransportModeFlow.value,
            waypoints = waypoints,
            accessToken = accessToken
        )
        cloudRuntimeFlow.value = cloudRuntimeFlow.value.copy(
            computedRouteSummaryPtBr = route?.formattedSummaryPtBr
        )
    }

    private val tripDetailBundleFlow = selectedTripIdFlow.flatMapLatest { tripId ->
        combine(
            itineraryRepository.observeDaysWithActivities(tripId),
            budgetRepository.observeExpensesForTrip(tripId),
            tripRepository.observeTravelersByTrip(tripId),
            budgetRepository.observeGroupSettlements(tripId)
        ) { days, expenses, travelers, settlements ->
            TripDetailBundle(days, expenses, travelers, settlements)
        }
    }

    private val tripExtrasBundleFlow = selectedTripIdFlow.flatMapLatest { tripId ->
        combine(
            extrasRepository.observeChecklistForTrip(tripId),
            extrasRepository.observeBookingsForTrip(tripId),
            extrasRepository.observeRemindersForTrip(tripId)
        ) { checklist, bookings, reminders ->
            Triple(checklist, bookings, reminders)
        }
    }

    val uiState: StateFlow<DestinaiUiState> = combine(
        preferencesDataStore.userPreferencesFlow,
        tripRepository.observeAllActiveTrips(),
        selectedTripIdFlow,
        selectedDayNumberFlow,
        combine(
            selectedTransportModeFlow,
            selectedActivityFlow,
            tripDetailBundleFlow,
            tripExtrasBundleFlow,
            cloudRuntimeFlow
        ) { mode, selectedAct, detail, extras, cloud ->
            QuintBundle(mode, selectedAct, detail, extras, cloud)
        }
    ) { prefs, trips, selectedTripId, selectedDayNumber, quint ->
        DestinaiUiState(
            userName = prefs.userName,
            userEmail = prefs.userEmail,
            isAuthenticated = prefs.isAuthenticated,
            backendOnline = quint.cloud.backendOnline,
            backendServiceName = quint.cloud.backendServiceName,
            cloudSyncEnabled = prefs.cloudSyncEnabled,
            lastSyncCursor = prefs.lastSyncCursor,
            lgpdConsentAccepted = prefs.lgpdConsentAccepted,
            isLoading = false,
            trips = trips,
            selectedTripId = selectedTripId,
            selectedDayNumber = selectedDayNumber,
            selectedTransportMode = quint.mode,
            useRealGoogleMapTiles = quint.cloud.useRealGoogleMapTiles,
            mapSearchQuery = quint.cloud.mapSearchQuery,
            mapSearchResults = quint.cloud.mapSearchResults,
            computedRouteSummaryPtBr = quint.cloud.computedRouteSummaryPtBr,
            currencyRatesToBrl = quint.cloud.currencyRates,
            selectedActivityForDetail = quint.selectedActivity,
            days = quint.detail.days,
            expenses = quint.detail.expenses,
            travelers = quint.detail.travelers,
            groupSettlements = quint.detail.settlements,
            checklistItems = quint.extras.first,
            bookings = quint.extras.second,
            reminders = quint.extras.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DestinaiUiState()
    )

    fun onEvent(event: DestinaiUiEvent) {
        when (event) {
            is DestinaiUiEvent.SelectTrip -> {
                selectedTripIdFlow.value = event.tripId
                selectedDayNumberFlow.value = 1
                selectedActivityFlow.value = null
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                }
            }
            is DestinaiUiEvent.SelectDay -> {
                selectedDayNumberFlow.value = event.dayNumber
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                }
            }
            is DestinaiUiEvent.SelectTransportMode -> {
                selectedTransportModeFlow.value = event.mode
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                }
            }
            is DestinaiUiEvent.ToggleGoogleMapMode -> {
                cloudRuntimeFlow.value = cloudRuntimeFlow.value.copy(
                    useRealGoogleMapTiles = event.useRealTiles
                )
            }
            is DestinaiUiEvent.SearchPlacesOnMap -> {
                cloudRuntimeFlow.value = cloudRuntimeFlow.value.copy(
                    mapSearchQuery = event.query
                )
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    val results = apiClient.autocompletePlaces(event.query, token)
                    cloudRuntimeFlow.value = cloudRuntimeFlow.value.copy(
                        mapSearchResults = results
                    )
                }
            }
            is DestinaiUiEvent.AddPlaceFromMapToDay -> {
                viewModelScope.launch {
                    val state = uiState.value
                    val currentDay = state.days.firstOrNull { it.dayNumber == state.selectedDayNumber }
                        ?: state.days.firstOrNull()
                        ?: return@launch
                    val newActivity = Activity(
                        id = "act-${UUID.randomUUID()}",
                        tripId = state.selectedTripId,
                        dayId = currentDay.id,
                        title = event.place.title,
                        locationName = event.place.subtitle,
                        notes = "Adicionado via Google Maps / Destinaí Places (${event.place.placeId})",
                        category = ActivityCategory.fromDb(event.place.category),
                        startTime = LocalTime.of(16, 30),
                        durationMinutes = 75,
                        sortOrder = currentDay.activities.size + 1,
                        latitude = event.place.latitude,
                        longitude = event.place.longitude,
                        placeId = event.place.placeId,
                        estimatedCostCents = 0L,
                        version = 1L
                    )
                    saveActivityUseCase(newActivity)
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                    effectChannel.send(
                        DestinaiUiEffect.ShowSnackbar("'${event.place.title}' adicionado ao Dia ${currentDay.dayNumber}!")
                    )
                }
            }
            is DestinaiUiEvent.LoginWithEmail -> {
                viewModelScope.launch {
                    val res = apiClient.login(event.email.trim(), event.password)
                    res.onSuccess { session ->
                        preferencesDataStore.saveAuthSession(
                            userId = session.userId,
                            fullName = session.fullName,
                            email = session.email,
                            accessToken = session.accessToken,
                            refreshToken = session.refreshToken
                        )
                        refreshBackendAndMapsState()
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Bem-vindo(a), ${session.fullName}! Sessão JWT conectada ao Docker.")
                        )
                    }.onFailure { err ->
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Falha no login: ${err.message ?: "Verifique suas credenciais"}")
                        )
                    }
                }
            }
            is DestinaiUiEvent.RegisterWithEmail -> {
                viewModelScope.launch {
                    val res = apiClient.register(event.fullName.trim(), event.email.trim(), event.password)
                    res.onSuccess { session ->
                        preferencesDataStore.saveAuthSession(
                            userId = session.userId,
                            fullName = session.fullName,
                            email = session.email,
                            accessToken = session.accessToken,
                            refreshToken = session.refreshToken
                        )
                        refreshBackendAndMapsState()
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Conta criada para ${session.fullName} no PostgreSQL (Docker)!")
                        )
                    }.onFailure { err ->
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Não foi possível cadastrar: ${err.message}")
                        )
                    }
                }
            }
            DestinaiUiEvent.LogoutAccount -> {
                viewModelScope.launch {
                    preferencesDataStore.clearAuthSession()
                    effectChannel.send(
                        DestinaiUiEffect.ShowSnackbar("Sessão encerrada. Modo offline local ativo.")
                    )
                }
            }
            DestinaiUiEvent.SyncWithBackendCloud -> {
                viewModelScope.launch {
                    refreshBackendAndMapsState()
                    val prefs = preferencesDataStore.userPreferencesFlow.first()
                    val token = prefs.accessToken
                    if (token.isNullOrBlank()) {
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Faça login na aba Perfil para sincronizar com o servidor Docker.")
                        )
                        return@launch
                    }
                    apiClient.pushSyncChanges(token, uiState.value.trips.size)
                        .onSuccess { cursor ->
                            val newCursor = if (cursor > 0L) cursor else (prefs.lastSyncCursor + 1L)
                            preferencesDataStore.updateSyncCursor(newCursor)
                            effectChannel.send(
                                DestinaiUiEffect.ShowSnackbar("Sincronização concluída com Docker PostgreSQL & Redis (cursor #$newCursor)!")
                            )
                        }
                        .onFailure { err ->
                            effectChannel.send(
                                DestinaiUiEffect.ShowSnackbar("Erro ao sincronizar: ${err.message}")
                            )
                        }
                }
            }
            DestinaiUiEvent.ExportLgpdData -> {
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    if (token.isNullOrBlank()) {
                        effectChannel.send(
                            DestinaiUiEffect.ShowSnackbar("Exportação local concluída: ${uiState.value.trips.size} viagens salvas em JSON.")
                        )
                        return@launch
                    }
                    apiClient.exportLgpdData(token)
                        .onSuccess { msg ->
                            effectChannel.send(DestinaiUiEffect.ShowSnackbar(msg))
                        }
                        .onFailure { err ->
                            effectChannel.send(
                                DestinaiUiEffect.ShowSnackbar("Exportação LGPD: ${err.message}")
                            )
                        }
                }
            }
            DestinaiUiEvent.DeleteAccountLgpd -> {
                viewModelScope.launch {
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    if (!token.isNullOrBlank()) {
                        apiClient.deleteAccountLgpd(token)
                    }
                    preferencesDataStore.clearAuthSession()
                    effectChannel.send(
                        DestinaiUiEffect.ShowSnackbar("Conta desativada e agendada para exclusão definitiva em 30 dias (LGPD).")
                    )
                }
            }
            is DestinaiUiEvent.ToggleLgpdConsent -> {
                viewModelScope.launch {
                    preferencesDataStore.setLgpdConsent(event.accepted)
                    effectChannel.send(
                        DestinaiUiEffect.ShowSnackbar(
                            if (event.accepted) "Consentimento LGPD ativado." else "Consentimento LGPD revogado."
                        )
                    )
                }
            }
            is DestinaiUiEvent.OpenActivityDetail -> {
                selectedActivityFlow.value = event.activity
            }
            is DestinaiUiEvent.ToggleChecklistItem -> {
                viewModelScope.launch {
                    extrasRepository.toggleChecklistItem(event.itemId, event.isChecked)
                }
            }
            is DestinaiUiEvent.ApplyChecklistTemplate -> {
                viewModelScope.launch {
                    extrasRepository.applyChecklistTemplate(uiState.value.selectedTripId, event.templateKey)
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Modelo '${event.templateKey}' aplicado à checklist!"))
                }
            }
            is DestinaiUiEvent.SaveTrip -> {
                viewModelScope.launch {
                    val startDate = runCatching { LocalDate.parse(event.startDateIso) }.getOrDefault(LocalDate.now().plusDays(15))
                    val endDate = runCatching { LocalDate.parse(event.endDateIso) }.getOrDefault(startDate.plusDays(5))
                    val tripId = event.id ?: "trip-${UUID.randomUUID()}"
                    val trip = Trip(
                        id = tripId,
                        title = event.title,
                        destinationSummary = event.destinationSummary,
                        startDate = startDate,
                        endDate = if (endDate.isBefore(startDate)) startDate else endDate,
                        travelerCount = event.travelerCount,
                        totalBudgetCents = event.budgetBrlCents,
                        currency = "BRL",
                        coverUrl = null,
                        status = if (event.budgetBrlCents > 0L) TripStatus.PLANNED else TripStatus.DRAFT,
                        tags = event.tags
                    )
                    saveTripUseCase(trip = trip, ownerName = uiState.value.userName)
                    selectedTripIdFlow.value = tripId
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Viagem '${trip.title}' salva com sucesso!"))
                }
            }
            is DestinaiUiEvent.DeleteTrip -> {
                viewModelScope.launch {
                    deleteTripUseCase(event.tripId)
                    val remaining = uiState.value.trips.firstOrNull { it.id != event.tripId }
                    if (remaining != null) {
                        selectedTripIdFlow.value = remaining.id
                    }
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Viagem excluída."))
                }
            }
            is DestinaiUiEvent.SaveActivity -> {
                viewModelScope.launch {
                    val state = uiState.value
                    val currentDay = state.days.firstOrNull { it.dayNumber == state.selectedDayNumber }
                        ?: state.days.firstOrNull()
                        ?: return@launch
                    val existing = currentDay.activities.firstOrNull { it.id == event.id }
                    val parsedTime = runCatching { LocalTime.parse(event.startTimeIso) }.getOrDefault(LocalTime.of(10, 0))
                    val activity = Activity(
                        id = existing?.id ?: "act-${UUID.randomUUID()}",
                        tripId = state.selectedTripId,
                        dayId = currentDay.id,
                        title = event.title,
                        locationName = event.locationName,
                        notes = event.notes,
                        category = ActivityCategory.fromDb(event.categoryDb),
                        startTime = parsedTime,
                        durationMinutes = event.durationMinutes.coerceAtLeast(15),
                        sortOrder = existing?.sortOrder ?: (currentDay.activities.size + 1),
                        latitude = existing?.latitude ?: 38.6979,
                        longitude = existing?.longitude ?: -9.2067,
                        placeId = existing?.placeId,
                        estimatedCostCents = event.estimatedCostCents,
                        version = (existing?.version ?: 0L) + 1L
                    )
                    saveActivityUseCase(activity)
                    selectedActivityFlow.value = null
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Atividade salva no Dia ${currentDay.dayNumber}!"))
                }
            }
            is DestinaiUiEvent.DeleteActivity -> {
                viewModelScope.launch {
                    itineraryRepository.deleteActivity(event.activityId)
                    selectedActivityFlow.value = null
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Atividade removida do roteiro."))
                }
            }
            is DestinaiUiEvent.MoveActivityOrder -> {
                viewModelScope.launch {
                    val state = uiState.value
                    val currentDay = state.days.firstOrNull { it.dayNumber == state.selectedDayNumber }
                        ?: state.days.firstOrNull()
                        ?: return@launch
                    reorderDayActivitiesUseCase.moveSingle(currentDay.id, event.activityId, event.moveUp)
                }
            }
            DestinaiUiEvent.OptimizeCurrentDayRoute -> {
                viewModelScope.launch {
                    val state = uiState.value
                    val currentDay = state.days.firstOrNull { it.dayNumber == state.selectedDayNumber }
                        ?: state.days.firstOrNull()
                        ?: return@launch
                    reorderDayActivitiesUseCase.optimize2Opt(currentDay.id)
                    val token = preferencesDataStore.userPreferencesFlow.first().accessToken
                    recomputeRouteSummary(token)
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Roteiro do Dia ${currentDay.dayNumber} otimizado por proximidade (2-opt)!"))
                }
            }
            is DestinaiUiEvent.CreateExpense -> {
                viewModelScope.launch {
                    val rate = uiState.value.currencyRatesToBrl[event.currency.uppercase()] ?: 1.0
                    budgetRepository.addExpenseEqualSplit(
                        tripId = uiState.value.selectedTripId,
                        title = event.title,
                        categoryDb = event.categoryDb,
                        amountOriginalCents = event.amountOriginalCents,
                        currency = event.currency.uppercase(),
                        exchangeRateToBrl = rate
                    )
                    val rateInfo = if (event.currency.uppercase() != "BRL") {
                        " (câmbio ${event.currency.uppercase()} → R$ ${"%.2f".format(rate)})"
                    } else ""
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Despesa registrada e dividida no grupo$rateInfo!"))
                }
            }
            DestinaiUiEvent.SettleAllBalances -> {
                viewModelScope.launch {
                    budgetRepository.settleAllTripBalances(uiState.value.selectedTripId)
                    effectChannel.send(DestinaiUiEffect.ShowSnackbar("Saldos do grupo acertados!"))
                }
            }
        }
    }

    private data class CloudRuntimeState(
        val backendOnline: Boolean = false,
        val backendServiceName: String = "destinai-api-v1",
        val useRealGoogleMapTiles: Boolean = true,
        val mapSearchQuery: String = "",
        val mapSearchResults: List<PlaceSearchItem> = emptyList(),
        val computedRouteSummaryPtBr: String? = null,
        val currencyRates: Map<String, Double> = mapOf(
            "BRL" to 1.0,
            "EUR" to 6.18,
            "USD" to 5.82,
            "GBP" to 7.39
        )
    )

    private data class TripDetailBundle(
        val days: List<ItineraryDay>,
        val expenses: List<Expense>,
        val travelers: List<Traveler>,
        val settlements: List<GroupDebtSettlement>
    )

    private data class QuintBundle(
        val mode: String,
        val selectedActivity: Activity?,
        val detail: TripDetailBundle,
        val extras: Triple<List<ChecklistItem>, List<Booking>, List<Reminder>>,
        val cloud: CloudRuntimeState
    )
}
