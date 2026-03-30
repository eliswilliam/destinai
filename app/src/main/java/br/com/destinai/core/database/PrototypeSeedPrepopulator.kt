package br.com.destinai.core.database

import br.com.destinai.data.local.dao.BookingDao
import br.com.destinai.data.local.dao.ChecklistDao
import br.com.destinai.data.local.dao.ExpenseDao
import br.com.destinai.data.local.dao.ItineraryDao
import br.com.destinai.data.local.dao.ReminderDao
import br.com.destinai.data.local.dao.TripDao
import br.com.destinai.data.local.entity.ActivityEntity
import br.com.destinai.data.local.entity.BookingEntity
import br.com.destinai.data.local.entity.ChecklistItemEntity
import br.com.destinai.data.local.entity.DestinationEntity
import br.com.destinai.data.local.entity.ExpenseEntity
import br.com.destinai.data.local.entity.ExpenseSplitEntity
import br.com.destinai.data.local.entity.ItineraryDayEntity
import br.com.destinai.data.local.entity.ReminderEntity
import br.com.destinai.data.local.entity.TravelerEntity
import br.com.destinai.data.local.entity.TripEntity

class PrototypeSeedPrepopulator(
    private val tripDao: TripDao,
    private val itineraryDao: ItineraryDao,
    private val expenseDao: ExpenseDao,
    private val checklistDao: ChecklistDao,
    private val bookingDao: BookingDao,
    private val reminderDao: ReminderDao
) {
    suspend fun ensureSeeded() {
        if (tripDao.countActiveTrips() > 0) return

        val now = System.currentTimeMillis()
        val lisboaTripId = "trip-lisboa-2027"
        val floripaTripId = "trip-floripa-2027"
        val gramadoTripId = "trip-gramado-2027"

        tripDao.upsertTrip(
            TripEntity(
                id = lisboaTripId,
                title = "Lisboa",
                destinationSummary = "Lisboa, Portugal",
                startDateIso = "2027-03-12",
                endDateIso = "2027-03-19",
                travelerCount = 2,
                totalBudgetCents = 800000L,
                currency = "BRL",
                coverUrl = null,
                status = "planejada",
                tagsCsv = "cultura,internacional,gastronomia",
                version = 1L,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now
            )
        )

        tripDao.upsertTrip(
            TripEntity(
                id = floripaTripId,
                title = "Florianópolis",
                destinationSummary = "Florianópolis, SC",
                startDateIso = "2027-01-03",
                endDateIso = "2027-01-10",
                travelerCount = 4,
                totalBudgetCents = 450000L,
                currency = "BRL",
                coverUrl = null,
                status = "planejada",
                tagsCsv = "praia,familia",
                version = 1L,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now
            )
        )

        tripDao.upsertTrip(
            TripEntity(
                id = gramadoTripId,
                title = "Gramado",
                destinationSummary = "Gramado, RS",
                startDateIso = "2027-07-18",
                endDateIso = "2027-07-22",
                travelerCount = 2,
                totalBudgetCents = 380000L,
                currency = "BRL",
                coverUrl = null,
                status = "rascunho",
                tagsCsv = "frio,casal",
                version = 1L,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now
            )
        )

        tripDao.upsertDestinations(
            listOf(
                DestinationEntity(
                    id = "dest-lisboa",
                    tripId = lisboaTripId,
                    cityName = "Lisboa",
                    stateOrCountry = "Portugal",
                    latitude = 38.7223,
                    longitude = -9.1393,
                    placeId = "ChIJO_PkYRozGQ0R0DaQ5L3rAAQ",
                    sortOrder = 1,
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            )
        )

        val marinaId = "trav-marina"
        val rafaelId = "trav-rafael"
        tripDao.upsertTravelers(
            listOf(
                TravelerEntity(
                    id = marinaId,
                    tripId = lisboaTripId,
                    userId = "user-marina",
                    displayName = "Marina",
                    email = "marina@destinai.com.br",
                    role = "dono",
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                TravelerEntity(
                    id = rafaelId,
                    tripId = lisboaTripId,
                    userId = "user-rafael",
                    displayName = "Rafael",
                    email = "rafael@destinai.com.br",
                    role = "editor",
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            )
        )

        val day1Id = "day-lisboa-1"
        val day2Id = "day-lisboa-2"
        val day3Id = "day-lisboa-3"
        val day4Id = "day-lisboa-4"

        itineraryDao.upsertDays(
            listOf(
                ItineraryDayEntity(day1Id, lisboaTripId, 1, "2027-03-12", "Belém", 1L, now),
                ItineraryDayEntity(day2Id, lisboaTripId, 2, "2027-03-13", "Alfama e Baixa", 1L, now),
                ItineraryDayEntity(day3Id, lisboaTripId, 3, "2027-03-14", "Sintra", 1L, now),
                ItineraryDayEntity(day4Id, lisboaTripId, 4, "2027-03-15", "Chiado e Bairro Alto", 1L, now)
            )
        )

        itineraryDao.upsertActivities(
            listOf(
                ActivityEntity(
                    id = "act-1",
                    tripId = lisboaTripId,
                    dayId = day1Id,
                    title = "Mosteiro dos Jerónimos",
                    locationName = "Belém",
                    notes = "Comprar ingresso antecipado online",
                    category = "passeio",
                    startTimeIso = "09:00",
                    durationMinutes = 120,
                    sortOrder = 1,
                    latitude = 38.6979,
                    longitude = -9.2067,
                    placeId = "place_jeronimos",
                    estimatedCostCents = 12000L,
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                ActivityEntity(
                    id = "act-2",
                    tripId = lisboaTripId,
                    dayId = day1Id,
                    title = "Almoço em Belém",
                    locationName = "Pastéis e peixe grelhado",
                    notes = "Pastéis de Belém tradicionais",
                    category = "alimentacao",
                    startTimeIso = "12:30",
                    durationMinutes = 60,
                    sortOrder = 2,
                    latitude = 38.6975,
                    longitude = -9.2032,
                    placeId = "place_pasteis_belem",
                    estimatedCostCents = 18000L,
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                ActivityEntity(
                    id = "act-3",
                    tripId = lisboaTripId,
                    dayId = day1Id,
                    title = "Torre de Belém",
                    locationName = "Belém",
                    notes = "Vista do rio Tejo ao pôr do sol",
                    category = "passeio",
                    startTimeIso = "15:00",
                    durationMinutes = 90,
                    sortOrder = 3,
                    latitude = 38.6916,
                    longitude = -9.2160,
                    placeId = "place_torre_belem",
                    estimatedCostCents = 9000L,
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                ActivityEntity(
                    id = "act-4",
                    tripId = lisboaTripId,
                    dayId = day2Id,
                    title = "Castelo de São Jorge",
                    locationName = "Alfama",
                    notes = "Miradouro panorâmico de Lisboa",
                    category = "passeio",
                    startTimeIso = "10:00",
                    durationMinutes = 120,
                    sortOrder = 1,
                    latitude = 38.7139,
                    longitude = -9.1334,
                    placeId = "place_castelo",
                    estimatedCostCents = 15000L,
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            )
        )

        val exp1 = ExpenseEntity(
            id = "exp-transporte",
            tripId = lisboaTripId,
            paidByTravelerId = marinaId,
            title = "Passagens aéreas São Paulo - Lisboa",
            category = "transporte",
            amountOriginalCents = 240000L,
            currency = "BRL",
            exchangeRateToBrl = 1.0,
            amountBrlCents = 240000L,
            incurredDateIso = "2026-11-15",
            version = 1L,
            updatedAtEpochMillis = now
        )
        val exp2 = ExpenseEntity(
            id = "exp-hospedagem",
            tripId = lisboaTripId,
            paidByTravelerId = rafaelId,
            title = "Hotel Baixa Chiado (7 noites)",
            category = "hospedagem",
            amountOriginalCents = 190000L,
            currency = "BRL",
            exchangeRateToBrl = 1.0,
            amountBrlCents = 190000L,
            incurredDateIso = "2026-11-18",
            version = 1L,
            updatedAtEpochMillis = now
        )
        val exp3 = ExpenseEntity(
            id = "exp-alimentacao",
            tripId = lisboaTripId,
            paidByTravelerId = marinaId,
            title = "Reserva restaurantes e degustação",
            category = "alimentacao",
            amountOriginalCents = 62000L,
            currency = "BRL",
            exchangeRateToBrl = 1.0,
            amountBrlCents = 62000L,
            incurredDateIso = "2026-11-20",
            version = 1L,
            updatedAtEpochMillis = now
        )
        val exp4 = ExpenseEntity(
            id = "exp-passeios",
            tripId = lisboaTripId,
            paidByTravelerId = rafaelId,
            title = "Ingressos museus e Lisboa Card",
            category = "passeios",
            amountOriginalCents = 40000L,
            currency = "BRL",
            exchangeRateToBrl = 1.0,
            amountBrlCents = 40000L,
            incurredDateIso = "2026-11-22",
            version = 1L,
            updatedAtEpochMillis = now
        )

        expenseDao.upsertExpenseWithSplits(
            exp1,
            listOf(
                ExpenseSplitEntity("sp-1a", exp1.id, marinaId, 120000L, false, 1L, now),
                ExpenseSplitEntity("sp-1b", exp1.id, rafaelId, 120000L, false, 1L, now)
            )
        )
        expenseDao.upsertExpenseWithSplits(
            exp2,
            listOf(
                ExpenseSplitEntity("sp-2a", exp2.id, marinaId, 95000L, false, 1L, now),
                ExpenseSplitEntity("sp-2b", exp2.id, rafaelId, 95000L, false, 1L, now)
            )
        )
        expenseDao.upsertExpenseWithSplits(
            exp3,
            listOf(
                ExpenseSplitEntity("sp-3a", exp3.id, marinaId, 31000L, false, 1L, now),
                ExpenseSplitEntity("sp-3b", exp3.id, rafaelId, 31000L, false, 1L, now)
            )
        )
        expenseDao.upsertExpenseWithSplits(
            exp4,
            listOf(
                ExpenseSplitEntity("sp-4a", exp4.id, marinaId, 20000L, false, 1L, now),
                ExpenseSplitEntity("sp-4b", exp4.id, rafaelId, 20000L, false, 1L, now)
            )
        )

        val checklistTitles = listOf(
            "Passaporte válido (mínimo 6 meses)" to true,
            "Seguro viagem Europa (Espaço Schengen)" to true,
            "Passagens aéreas impressas e no app" to true,
            "Comprovante de reserva do hotel" to true,
            "Cartão multimoeda internacional (EUR)" to true,
            "Adaptador de tomada padrão europeu (Tipo C/F)" to true,
            "Carregador portátil (Powerbank)" to true,
            "Casaco corta-vento para o fim de tarde" to true,
            "Tênis confortável para caminhar nas ladeiras" to true,
            "Kit de medicamentos pessoais e receitas" to true,
            "Óculos de sol e protetor solar" to true,
            "Chip eSIM internacional ativado" to true,
            "Cópia digital do passaporte criptografada" to false,
            "Euros em espécie para pequenas despesas" to false,
            "Garrafa térmica reutilizável" to false,
            "Mochila pequena para passeios diários" to false,
            "Câmera fotográfica e cartão SD" to false,
            "Guarda-chuva compacto" to false,
            "Necessaire com líquidos até 100ml" to false,
            "Etiquetas de identificação nas malas" to false
        )

        checklistDao.upsertItems(
            checklistTitles.mapIndexed { index, (title, checked) ->
                ChecklistItemEntity(
                    id = "chk-lisboa-${index + 1}",
                    tripId = lisboaTripId,
                    title = title,
                    category = if (index < 6) "Documentos" else "Bagagem",
                    templateKey = "internacional",
                    isChecked = checked,
                    sortOrder = index + 1,
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            }
        )

        bookingDao.upsertBookings(
            listOf(
                BookingEntity(
                    id = "bk-voo-tap",
                    tripId = lisboaTripId,
                    bookingType = "voo",
                    providerName = "TAP Air Portugal · Voo TP082 (GRU → LIS)",
                    confirmationCodeEncrypted = "TAP-9X4K2B",
                    checkInEpochMillis = now + 86400000L * 30,
                    checkOutEpochMillis = null,
                    priceBrlCents = 240000L,
                    notes = "Assentos 14A e 14B · Franquia 23kg inclusa",
                    attachmentId = null,
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                BookingEntity(
                    id = "bk-hotel-chiado",
                    tripId = lisboaTripId,
                    bookingType = "hospedagem",
                    providerName = "Hotel Baixa Chiado Boutique",
                    confirmationCodeEncrypted = "HTL-778291-PT",
                    checkInEpochMillis = now + 86400000L * 30,
                    checkOutEpochMillis = now + 86400000L * 37,
                    priceBrlCents = 190000L,
                    notes = "Café da manhã incluso · Check-in a partir das 15h",
                    attachmentId = null,
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            )
        )

        reminderDao.upsertReminders(
            listOf(
                ReminderEntity(
                    id = "rem-1",
                    tripId = lisboaTripId,
                    title = "Fazer check-in online do voo TAP TP082 (48h antes)",
                    reminderType = "checkin_online",
                    triggerAtEpochMillis = now + 86400000L * 28,
                    isCompleted = false,
                    version = 1L,
                    updatedAtEpochMillis = now
                ),
                ReminderEntity(
                    id = "rem-2",
                    tripId = lisboaTripId,
                    title = "Conferir validade do passaporte e seguro Schengen",
                    reminderType = "passaporte_visto",
                    triggerAtEpochMillis = now + 86400000L * 10,
                    isCompleted = true,
                    version = 1L,
                    updatedAtEpochMillis = now
                )
            )
        )
    }
}
