package br.com.destinai.core.di

import android.content.Context
import br.com.destinai.core.database.DestinaiDatabase
import br.com.destinai.core.database.PrototypeSeedPrepopulator
import br.com.destinai.core.datastore.UserPreferencesDataStore
import br.com.destinai.core.network.DestinaiBackendApiClient
import br.com.destinai.data.repository.BudgetRepositoryImpl
import br.com.destinai.data.repository.ExtrasRepositoryImpl
import br.com.destinai.data.repository.ItineraryRepositoryImpl
import br.com.destinai.data.repository.TripRepositoryImpl
import br.com.destinai.domain.usecase.DeleteTripUseCase
import br.com.destinai.domain.usecase.ReorderDayActivitiesUseCase
import br.com.destinai.domain.usecase.SaveActivityUseCase
import br.com.destinai.domain.usecase.SaveTripUseCase
import br.com.destinai.presentation.main.DestinaiMainViewModel

class AppContainer(context: Context) {
    val database = DestinaiDatabase(context)
    val preferencesDataStore = UserPreferencesDataStore(context)
    val apiClient = DestinaiBackendApiClient()
    val tripDao = database.tripDao()
    val itineraryDao = database.itineraryDao()
    val expenseDao = database.expenseDao()
    val checklistDao = database.checklistDao()
    val bookingDao = database.bookingDao()
    val reminderDao = database.reminderDao()

    val prepopulator = PrototypeSeedPrepopulator(
        tripDao = tripDao,
        itineraryDao = itineraryDao,
        expenseDao = expenseDao,
        checklistDao = checklistDao,
        bookingDao = bookingDao,
        reminderDao = reminderDao
    )

    val tripRepository = TripRepositoryImpl(tripDao, itineraryDao, checklistDao)
    val itineraryRepository = ItineraryRepositoryImpl(itineraryDao)
    val budgetRepository = BudgetRepositoryImpl(expenseDao, tripDao)
    val extrasRepository = ExtrasRepositoryImpl(checklistDao, bookingDao, reminderDao)

    val saveTripUseCase = SaveTripUseCase(tripRepository)
    val deleteTripUseCase = DeleteTripUseCase(tripRepository)
    val saveActivityUseCase = SaveActivityUseCase(itineraryRepository)
    val reorderDayActivitiesUseCase = ReorderDayActivitiesUseCase(itineraryRepository)

    fun createMainViewModel(): DestinaiMainViewModel = DestinaiMainViewModel(
        prepopulator = prepopulator,
        preferencesDataStore = preferencesDataStore,
        apiClient = apiClient,
        tripRepository = tripRepository,
        itineraryRepository = itineraryRepository,
        budgetRepository = budgetRepository,
        extrasRepository = extrasRepository,
        saveTripUseCase = saveTripUseCase,
        deleteTripUseCase = deleteTripUseCase,
        saveActivityUseCase = saveActivityUseCase,
        reorderDayActivitiesUseCase = reorderDayActivitiesUseCase
    )
}
