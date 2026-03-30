package br.com.destinai.presentation.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.destinai.R
import br.com.destinai.core.common.PtBrFormatters
import br.com.destinai.core.network.PlaceSearchItem
import br.com.destinai.domain.model.Activity
import br.com.destinai.domain.model.ActivityCategory
import br.com.destinai.domain.model.ExpenseCategory
import br.com.destinai.domain.model.Trip
import br.com.destinai.domain.model.TripStatus
import br.com.destinai.presentation.main.DestinaiUiEffect
import br.com.destinai.presentation.main.DestinaiUiEvent
import br.com.destinai.presentation.main.DestinaiUiState
import br.com.destinai.presentation.theme.DestinaiAmber
import br.com.destinai.presentation.theme.DestinaiBackground
import br.com.destinai.presentation.theme.DestinaiBlue
import br.com.destinai.presentation.theme.DestinaiBlueDark
import br.com.destinai.presentation.theme.DestinaiBlueLight
import br.com.destinai.presentation.theme.DestinaiBlueSurface
import br.com.destinai.presentation.theme.DestinaiBlueText
import br.com.destinai.presentation.theme.DestinaiBorder
import br.com.destinai.presentation.theme.DestinaiEmerald
import br.com.destinai.presentation.theme.DestinaiEmeraldSurface
import br.com.destinai.presentation.theme.DestinaiEmeraldText
import br.com.destinai.presentation.theme.DestinaiHandleGray
import br.com.destinai.presentation.theme.DestinaiIcons
import br.com.destinai.presentation.theme.DestinaiSkyBlue
import br.com.destinai.presentation.theme.DestinaiTextPrimary
import br.com.destinai.presentation.theme.DestinaiTextSecondary
import br.com.destinai.presentation.theme.DestinaiTrackGray
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun DestinaiRootScreen(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit,
    uiEffect: Flow<DestinaiUiEffect> = emptyFlow()
) {
    var bottomNavIndex by rememberSaveable { mutableIntStateOf(0) }
    var activeTripDetailTab by rememberSaveable { mutableIntStateOf(-1) }
    var editingTrip by remember { mutableStateOf<Trip?>(null) }
    var showCreateTripDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateActivityDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var showFullAuthScreen by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiEffect) {
        uiEffect.collect { effect ->
            when (effect) {
                is DestinaiUiEffect.ShowSnackbar -> snackbarHostState.showSnackbar(effect.messagePtBr)
            }
        }
    }

    if (showFullAuthScreen) {
        Scaffold(
            containerColor = DestinaiBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { authPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(authPadding)
            ) {
                DestinaiModernAuthScreen(
                    uiState = uiState,
                    onLogin = { email, password ->
                        onEvent(DestinaiUiEvent.LoginWithEmail(email, password))
                        showFullAuthScreen = false
                    },
                    onRegister = { fullName, email, password, _ ->
                        onEvent(DestinaiUiEvent.RegisterWithEmail(fullName, email, password))
                        showFullAuthScreen = false
                    },
                    onQuickDemoLogin = { email, password ->
                        onEvent(DestinaiUiEvent.LoginWithEmail(email, password))
                        showFullAuthScreen = false
                    },
                    onContinueOfflineOrClose = {
                        showFullAuthScreen = false
                    },
                    onLogout = {
                        onEvent(DestinaiUiEvent.LogoutAccount)
                    }
                )
            }
        }
        return
    }

    Scaffold(
        containerColor = DestinaiBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            DestinaiBottomBar(
                selectedIndex = bottomNavIndex,
                onSelect = { idx ->
                    bottomNavIndex = idx
                    if (idx != 0) activeTripDetailTab = -1
                }
            )
        },
        floatingActionButton = {
            when {
                bottomNavIndex == 0 && activeTripDetailTab == -1 -> {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingTrip = null
                            showCreateTripDialog = true
                        },
                        containerColor = DestinaiEmerald,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(DestinaiIcons.Plus, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.new_trip_fab),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
                bottomNavIndex == 0 && activeTripDetailTab == 0 && uiState.selectedActivityForDetail == null -> {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateActivityDialog = true },
                        containerColor = DestinaiEmerald,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(DestinaiIcons.Plus, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.new_activity_fab),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
                bottomNavIndex == 2 || (bottomNavIndex == 0 && activeTripDetailTab == 2) -> {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateExpenseDialog = true },
                        containerColor = DestinaiEmerald,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(DestinaiIcons.Plus, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.new_expense_fab),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (bottomNavIndex) {
                0 -> {
                    val detailActivity = uiState.selectedActivityForDetail
                    if (detailActivity != null) {
                        ActivityDetailScreen(
                            activity = detailActivity,
                            onBack = { onEvent(DestinaiUiEvent.OpenActivityDetail(null)) },
                            onSave = { title, loc, notes, cat, time, dur, cost ->
                                onEvent(
                                    DestinaiUiEvent.SaveActivity(
                                        id = detailActivity.id,
                                        title = title,
                                        locationName = loc,
                                        notes = notes,
                                        categoryDb = cat,
                                        startTimeIso = time,
                                        durationMinutes = dur,
                                        estimatedCostCents = cost
                                    )
                                )
                            },
                            onDelete = {
                                onEvent(DestinaiUiEvent.DeleteActivity(detailActivity.id))
                            }
                        )
                    } else if (activeTripDetailTab == -1) {
                        MinhasViagensScreen(
                            uiState = uiState,
                            onOpenTrip = { tripId ->
                                onEvent(DestinaiUiEvent.SelectTrip(tripId))
                                activeTripDetailTab = 0
                            },
                            onEditTrip = { trip ->
                                editingTrip = trip
                                showCreateTripDialog = true
                            },
                            onOpenAuthClick = { showFullAuthScreen = true },
                            onSyncClick = { onEvent(DestinaiUiEvent.SyncWithBackendCloud) }
                        )
                    } else {
                        TripDetailTabsScreen(
                            uiState = uiState,
                            selectedTab = activeTripDetailTab,
                            onSelectTab = { activeTripDetailTab = it },
                            onBack = { activeTripDetailTab = -1 },
                            onEditCurrentTrip = {
                                editingTrip = uiState.trips.firstOrNull { it.id == uiState.selectedTripId }
                                showCreateTripDialog = true
                            },
                            onEvent = onEvent
                        )
                    }
                }
                1 -> ExplorarScreen(
                    uiState = uiState,
                    onEvent = onEvent,
                    onOpenMapTabForTrip = {
                        bottomNavIndex = 0
                        activeTripDetailTab = 1
                    }
                )
                2 -> OrcamentoScreen(uiState = uiState, onEvent = onEvent)
                3 -> PerfilLgpdScreen(
                    uiState = uiState,
                    onEvent = onEvent,
                    onOpenAuthModal = { showFullAuthScreen = true }
                )
            }
        }
    }

    if (showCreateTripDialog) {
        CreateEditTripDialog(
            initialTrip = editingTrip,
            onDismiss = { showCreateTripDialog = false },
            onDelete = { tripId ->
                onEvent(DestinaiUiEvent.DeleteTrip(tripId))
                showCreateTripDialog = false
                activeTripDetailTab = -1
            },
            onConfirm = { id, title, dest, startIso, endIso, travelers, budgetCents, tags ->
                onEvent(
                    DestinaiUiEvent.SaveTrip(
                        id = id,
                        title = title,
                        destinationSummary = dest,
                        startDateIso = startIso,
                        endDateIso = endIso,
                        travelerCount = travelers,
                        budgetBrlCents = budgetCents,
                        tags = tags
                    )
                )
                showCreateTripDialog = false
            }
        )
    }

    if (showCreateActivityDialog) {
        CreateActivityDialog(
            onDismiss = { showCreateActivityDialog = false },
            onConfirm = { title, location, notes, cat, time, duration ->
                onEvent(
                    DestinaiUiEvent.SaveActivity(
                        id = null,
                        title = title,
                        locationName = location,
                        notes = notes,
                        categoryDb = cat,
                        startTimeIso = time,
                        durationMinutes = duration,
                        estimatedCostCents = 0L
                    )
                )
                showCreateActivityDialog = false
            }
        )
    }

    if (showCreateExpenseDialog) {
        CreateExpenseDialog(
            currencyRates = uiState.currencyRatesToBrl,
            onDismiss = { showCreateExpenseDialog = false },
            onConfirm = { title, cat, amountCents, currency ->
                onEvent(
                    DestinaiUiEvent.CreateExpense(
                        title = title,
                        categoryDb = cat,
                        amountOriginalCents = amountCents,
                        currency = currency
                    )
                )
                showCreateExpenseDialog = false
            }
        )
    }
}

@Composable
private fun DestinaiBottomBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    NavigationBar(
        containerColor = Color.White,
        modifier = Modifier.border(width = 1.dp, color = DestinaiBorder)
    ) {
        val items = listOf(
            Triple(0, stringResource(R.string.nav_trips), DestinaiIcons.Suitcase),
            Triple(1, stringResource(R.string.nav_explore), DestinaiIcons.Compass),
            Triple(2, stringResource(R.string.nav_budget), DestinaiIcons.Wallet),
            Triple(3, stringResource(R.string.nav_profile), DestinaiIcons.User)
        )
        items.forEach { (index, label, icon) ->
            NavigationBarItem(
                selected = selectedIndex == index,
                onClick = { onSelect(index) },
                icon = { Icon(icon, contentDescription = label) },
                label = {
                    Text(
                        text = label,
                        fontWeight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 12.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DestinaiBlue,
                    selectedTextColor = DestinaiBlue,
                    unselectedIconColor = DestinaiTextSecondary,
                    unselectedTextColor = DestinaiTextSecondary,
                    indicatorColor = DestinaiBlueSurface
                )
            )
        }
    }
}

@Composable
fun MinhasViagensScreen(
    uiState: DestinaiUiState,
    onOpenTrip: (String) -> Unit,
    onEditTrip: (Trip) -> Unit = {},
    onOpenAuthClick: () -> Unit = {},
    onSyncClick: () -> Unit = {}
) {
    val heroTrip = uiState.trips.firstOrNull { it.id == "trip-lisboa-2027" } ?: uiState.trips.firstOrNull()
    val otherTrips = uiState.trips.filter { it.id != heroTrip?.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.greeting_user, uiState.userName),
                        color = DestinaiTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = stringResource(R.string.my_trips_title),
                        color = DestinaiTextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onSyncClick),
                        color = if (uiState.backendOnline) DestinaiEmeraldSurface else DestinaiBlueSurface,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (uiState.backendOnline) "Docker API · ON" else "Local · Offline",
                            color = if (uiState.backendOnline) DestinaiEmeraldText else DestinaiBlueText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenAuthClick),
                        color = if (uiState.isAuthenticated) DestinaiBlue else DestinaiBlueSurface,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = DestinaiIcons.User,
                                contentDescription = "Conta",
                                tint = if (uiState.isAuthenticated) Color.White else DestinaiBlue
                            )
                        }
                    }
                }
            }
        }

        if (heroTrip != null) {
            item {
                NextTripHeroCard(
                    trip = heroTrip,
                    onOpenItinerary = { onOpenTrip(heroTrip.id) }
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.all_trips_section),
                color = DestinaiTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp)
            )
        }

        items(otherTrips, key = { it.id }) { trip ->
            TripSummaryCard(
                trip = trip,
                onClick = { onOpenTrip(trip.id) },
                onEditClick = { onEditTrip(trip) }
            )
        }
    }
}

@Composable
private fun NextTripHeroCard(
    trip: Trip,
    onOpenItinerary: () -> Unit
) {
    val daysRemaining = PtBrFormatters.daysUntil(trip.startDate)
    val checklistDone = if (trip.checklistTotalCount > 0) trip.checklistDoneCount else 12
    val checklistTotal = if (trip.checklistTotalCount > 0) trip.checklistTotalCount else 20
    val progress = (checklistDone.toFloat() / checklistTotal.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = DestinaiBlue
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.next_trip_label),
                color = DestinaiBlueLight,
                fontSize = 13.sp
            )
            Text(
                text = trip.destinationSummary,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(
                    R.string.trip_dates_travelers_format,
                    PtBrFormatters.formatDateRangePtBr(trip.startDate, trip.endDate),
                    trip.travelerCount
                ),
                color = DestinaiBlueLight,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Row(
                modifier = Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(DestinaiBlueDark)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.days_remaining_badge, daysRemaining),
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
                Text(
                    text = stringResource(R.string.checklist_progress, checklistDone, checklistTotal),
                    color = DestinaiBlueLight,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DestinaiBlueDark)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                )
            }

            Button(
                onClick = onOpenItinerary,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = DestinaiBlue
                ),
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                Text(
                    text = stringResource(R.string.open_itinerary_button),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TripSummaryCard(
    trip: Trip,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DestinaiBlueSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = DestinaiIcons.Suitcase,
                    contentDescription = null,
                    tint = DestinaiBlue
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.destinationSummary,
                    color = DestinaiTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        R.string.trip_dates_travelers_format,
                        PtBrFormatters.formatDateRangePtBr(trip.startDate, trip.endDate),
                        trip.travelerCount
                    ),
                    color = DestinaiTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
                val subtitle = if (trip.status == TripStatus.DRAFT) {
                    stringResource(R.string.trip_status_draft)
                } else {
                    stringResource(R.string.trip_budget_format, PtBrFormatters.formatBrl(trip.totalBudgetCents))
                }
                Text(
                    text = subtitle,
                    color = DestinaiTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = DestinaiIcons.Edit,
                    contentDescription = stringResource(R.string.edit_trip_title),
                    tint = DestinaiTextSecondary
                )
            }
        }
    }
}

@Composable
fun TripDetailTabsScreen(
    uiState: DestinaiUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onEditCurrentTrip: () -> Unit = {},
    onEvent: (DestinaiUiEvent) -> Unit
) {
    val currentTrip = uiState.trips.firstOrNull { it.id == uiState.selectedTripId }
        ?: uiState.trips.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedTab != 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DestinaiBlue)
                    .padding(top = 16.dp, start = 20.dp, end = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.Back,
                            contentDescription = stringResource(R.string.back_content_description),
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onEditCurrentTrip,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.Edit,
                            contentDescription = stringResource(R.string.edit_trip_title),
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = currentTrip?.title ?: "Lisboa",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                if (currentTrip != null) {
                    Text(
                        text = stringResource(
                            R.string.trip_dates_travelers_format,
                            PtBrFormatters.formatDateRangePtBr(currentTrip.startDate, currentTrip.endDate),
                            currentTrip.travelerCount
                        ),
                        color = DestinaiBlueLight,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )
                }
                TripSubTabsRow(selectedTab = selectedTab, onSelectTab = onSelectTab)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> RoteiroTabContent(uiState = uiState, onEvent = onEvent)
                1 -> MapaTabContent(
                    uiState = uiState,
                    onEvent = onEvent,
                    onSwitchTab = onSelectTab
                )
                2 -> OrcamentoScreen(uiState = uiState, onEvent = onEvent, showTopHeader = false)
                3 -> ReservasTabContent(uiState = uiState)
                4 -> ChecklistTabContent(uiState = uiState, onEvent = onEvent)
            }
        }
    }
}

@Composable
private fun TripSubTabsRow(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        stringResource(R.string.tab_itinerary),
        stringResource(R.string.tab_map),
        stringResource(R.string.tab_budget),
        stringResource(R.string.tab_bookings),
        stringResource(R.string.tab_checklist)
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, title ->
            val isSelected = selectedTab == index
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTab(index) }
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = if (isSelected) Color.White else DestinaiBlueLight,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(bottom = 11.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(if (isSelected) Color.White else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun RoteiroTabContent(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit
) {
    val currentDay = uiState.days.firstOrNull { it.dayNumber == uiState.selectedDayNumber }
        ?: uiState.days.firstOrNull()
    val activities = currentDay?.activities.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.days.forEach { day ->
                    val isSelected = day.dayNumber == (currentDay?.dayNumber ?: 1)
                    Surface(
                        modifier = Modifier
                            .width(76.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DestinaiBorder, RoundedCornerShape(14.dp))
                            .clickable { onEvent(DestinaiUiEvent.SelectDay(day.dayNumber)) },
                        color = if (isSelected) DestinaiBlue else Color.White,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.day_chip_title, day.dayNumber),
                                color = if (isSelected) Color.White else DestinaiTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = PtBrFormatters.formatDayChipSubtitle(day.date),
                                color = if (isSelected) Color.White else DestinaiTextPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        if (activities.size > 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { onEvent(DestinaiUiEvent.OptimizeCurrentDayRoute) }
                    ) {
                        Text(
                            text = stringResource(R.string.optimize_route_2opt),
                            color = DestinaiBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        itemsIndexed(activities, key = { _, item -> item.id }) { index, activity ->
            TimelineActivityRow(
                activity = activity,
                canMoveUp = index > 0,
                canMoveDown = index < activities.lastIndex,
                onClick = { onEvent(DestinaiUiEvent.OpenActivityDetail(activity)) },
                onMoveUp = { onEvent(DestinaiUiEvent.MoveActivityOrder(activity.id, true)) },
                onMoveDown = { onEvent(DestinaiUiEvent.MoveActivityOrder(activity.id, false)) }
            )
        }
    }
}

@Composable
private fun TimelineActivityRow(
    activity: Activity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = PtBrFormatters.formatTime(activity.startTime),
            color = DestinaiTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .width(44.dp)
                .padding(top = 14.dp)
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activity.title,
                        color = DestinaiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${activity.locationName} · ${PtBrFormatters.formatDurationPtBr(activity.durationMinutes)}",
                        color = DestinaiTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                    )
                    val isFood = activity.category == ActivityCategory.FOOD
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isFood) DestinaiEmeraldSurface else DestinaiBlueSurface)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = activity.category.labelPtBr,
                            color = if (isFood) DestinaiEmeraldText else DestinaiBlueText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.ChevronUp,
                            contentDescription = stringResource(R.string.move_up_description),
                            tint = if (canMoveUp) DestinaiTextSecondary else DestinaiBorder
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.ChevronDown,
                            contentDescription = stringResource(R.string.move_down_description),
                            tint = if (canMoveDown) DestinaiTextSecondary else DestinaiBorder
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityDetailScreen(
    activity: Activity,
    onBack: () -> Unit,
    onSave: (String, String, String, String, String, Int, Long) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(activity.id) { mutableStateOf(activity.title) }
    var location by remember(activity.id) { mutableStateOf(activity.locationName) }
    var notes by remember(activity.id) { mutableStateOf(activity.notes) }
    var categoryDb by remember(activity.id) { mutableStateOf(activity.category.dbValue) }
    var startTime by remember(activity.id) { mutableStateOf(PtBrFormatters.formatTime(activity.startTime)) }
    var duration by remember(activity.id) { mutableStateOf(activity.durationMinutes.toString()) }
    var costReais by remember(activity.id) { mutableStateOf((activity.estimatedCostCents / 100L).toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DestinaiBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DestinaiBlue)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = DestinaiIcons.Back,
                        contentDescription = stringResource(R.string.back_content_description),
                        tint = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.activity_detail_title),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = DestinaiIcons.Trash,
                    contentDescription = stringResource(R.string.delete_activity_action),
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título da atividade") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Local / Endereço") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Horário (HH:mm)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Duração (min)") },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryDb == cat.dbValue,
                        onClick = { categoryDb = cat.dbValue },
                        label = { Text(cat.labelPtBr) }
                    )
                }
            }
            OutlinedTextField(
                value = costReais,
                onValueChange = { costReais = it },
                label = { Text("Custo estimado (R$)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas, dicas e ingresso") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Button(
                onClick = {
                    onSave(
                        title.ifBlank { activity.title },
                        location.ifBlank { activity.locationName },
                        notes,
                        categoryDb,
                        startTime,
                        duration.toIntOrNull() ?: 60,
                        (costReais.toLongOrNull() ?: 0L) * 100L
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DestinaiBlue)
            ) {
                Text("Salvar alterações", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun MapaTabContent(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit,
    onSwitchTab: (Int) -> Unit
) {
    val context = LocalContext.current
    val currentTrip = uiState.trips.firstOrNull { it.id == uiState.selectedTripId }
    val currentDay = uiState.days.firstOrNull { it.dayNumber == uiState.selectedDayNumber }
        ?: uiState.days.firstOrNull()
    val activities = currentDay?.activities.orEmpty()
    var showPlacesSearchDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.useRealGoogleMapTiles) {
            RealInteractiveMapWebView(
                activities = activities,
                destinationName = currentTrip?.destinationSummary ?: "Lisboa, Portugal",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(530.dp)
            )
        } else {
            InteractiveRouteMapCanvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(530.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(999.dp))
                    .clickable { showPlacesSearchDialog = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSwitchTab(0) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = DestinaiIcons.Back,
                        contentDescription = stringResource(R.string.back_content_description),
                        tint = DestinaiTextSecondary
                    )
                }
                Icon(
                    imageVector = DestinaiIcons.Search,
                    contentDescription = null,
                    tint = DestinaiBlue
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiState.mapSearchQuery.isBlank()) {
                        stringResource(R.string.search_places_hint, currentTrip?.title ?: "Lisboa")
                    } else {
                        "Google Places: ${uiState.mapSearchQuery}"
                    },
                    color = DestinaiTextPrimary,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, DestinaiBorder, RoundedCornerShape(999.dp))
                        .clickable {
                            onEvent(DestinaiUiEvent.ToggleGoogleMapMode(!uiState.useRealGoogleMapTiles))
                        },
                    color = Color.White,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (uiState.useRealGoogleMapTiles) {
                            "Mapa Real (Google Maps / Leaflet) · Trocar p/ Vetorial"
                        } else {
                            "Mapa Vetorial Offline · Trocar p/ Google Maps Real"
                        },
                        color = DestinaiBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .border(1.dp, DestinaiBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(DestinaiHandleGray)
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dia ${currentDay?.dayNumber ?: 1} · ${currentDay?.title ?: "Belém"}",
                        color = DestinaiTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showPlacesSearchDialog = true }) {
                        Text("+ Buscar lugar (API)", color = DestinaiEmerald, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                val durationLabel = uiState.computedRouteSummaryPtBr ?: when (uiState.selectedTransportMode) {
                    "Transporte" -> "${activities.size.coerceAtLeast(3)} paradas · 3,4 km · 18 min de elétrico"
                    "Carro" -> "${activities.size.coerceAtLeast(3)} paradas · 3,4 km · 11 min de carro"
                    else -> "${activities.size.coerceAtLeast(3)} paradas · 3,4 km · 45 min a pé"
                }
                Text(
                    text = durationLabel,
                    color = DestinaiTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        stringResource(R.string.mode_walking),
                        stringResource(R.string.mode_transit),
                        stringResource(R.string.mode_driving)
                    )
                    modes.forEach { mode ->
                        val isSelected = uiState.selectedTransportMode == mode
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSelected) DestinaiBlue else Color.White)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) DestinaiBlue else DestinaiHandleGray,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { onEvent(DestinaiUiEvent.SelectTransportMode(mode)) }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode,
                                color = if (isSelected) Color.White else DestinaiTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                val nextStop = activities.getOrNull(1) ?: activities.firstOrNull()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.next_stop_format, "450 m"),
                                color = DestinaiTextSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = nextStop?.title ?: "Almoço em Belém",
                                color = DestinaiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                val lat = nextStop?.latitude ?: 38.6975
                                val lng = nextStop?.longitude ?: -9.2032
                                val label = Uri.encode(nextStop?.title ?: "Pastéis de Belém")
                                val gmmIntentUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                runCatching { context.startActivity(mapIntent) }
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DestinaiBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(
                                text = "Google Maps",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlacesSearchDialog) {
        GooglePlacesAutocompleteDialog(
            query = uiState.mapSearchQuery,
            results = uiState.mapSearchResults,
            backendOnline = uiState.backendOnline,
            onQueryChange = { onEvent(DestinaiUiEvent.SearchPlacesOnMap(it)) },
            onSelectPlace = { place ->
                onEvent(DestinaiUiEvent.AddPlaceFromMapToDay(place))
                showPlacesSearchDialog = false
            },
            onDismiss = { showPlacesSearchDialog = false }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RealInteractiveMapWebView(
    activities: List<Activity>,
    destinationName: String,
    modifier: Modifier = Modifier
) {
    val stops = if (activities.isNotEmpty()) {
        activities.mapIndexed { idx, act ->
            val lat = act.latitude ?: (38.6979 - idx * 0.003)
            val lng = act.longitude ?: (-9.2067 - idx * 0.004)
            val safeTitle = act.title.replace("'", "\\'")
            val safeLoc = act.locationName.replace("'", "\\'")
            "{num:${idx + 1}, title:'$safeTitle', sub:'$safeLoc', lat:$lat, lng:$lng}"
        }.joinToString(",")
    } else {
        "{num:1, title:'Mosteiro dos Jerónimos', sub:'Belém', lat:38.6979, lng:-9.2067}," +
            "{num:2, title:'Pastéis de Belém', sub:'Rua de Belém 84', lat:38.6975, lng:-9.2032}," +
            "{num:3, title:'Torre de Belém', sub:'Av. Brasília', lat:38.6916, lng:-9.2160}"
    }

    val html = remember(stops, destinationName) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <style>
                html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #E8EEF5; font-family: sans-serif; }
                .destinai-pin {
                    background: #1B5E91;
                    color: #fff;
                    border: 2.5px solid #fff;
                    border-radius: 50%;
                    width: 28px;
                    height: 28px;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    font-weight: bold;
                    font-size: 13px;
                    box-shadow: 0 2px 6px rgba(0,0,0,0.35);
                }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script>
                const stops = [$stops];
                const centerLat = stops.length > 0 ? stops[0].lat : 38.6975;
                const centerLng = stops.length > 0 ? stops[0].lng : -9.2067;
                const map = L.map('map', { zoomControl: false }).setView([centerLat, centerLng], 15);
                L.control.zoom({ position: 'bottomright' }).addTo(map);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19,
                    attribution: 'Google Maps API / OSM'
                }).addTo(map);

                const latlngs = [];
                stops.forEach(s => {
                    latlngs.push([s.lat, s.lng]);
                    const icon = L.divIcon({
                        className: '',
                        html: '<div class="destinai-pin">' + s.num + '</div>',
                        iconSize: [28, 28],
                        iconAnchor: [14, 14]
                    });
                    L.marker([s.lat, s.lng], { icon: icon })
                        .addTo(map)
                        .bindPopup('<b>' + s.num + '. ' + s.title + '</b><br/>' + s.sub);
                });
                if (latlngs.length > 1) {
                    const poly = L.polyline(latlngs, { color: '#1B5E91', weight: 4, dashArray: '8, 10' }).addTo(map);
                    map.fitBounds(poly.getBounds(), { padding: [55, 55] });
                }
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                webViewClient = WebViewClient()
                loadDataWithBaseURL("https://maps.destinai.com.br/", html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL("https://maps.destinai.com.br/", html, "text/html", "UTF-8", null)
        }
    )
}

@Composable
private fun GooglePlacesAutocompleteDialog(
    query: String,
    results: List<PlaceSearchItem>,
    backendOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectPlace: (PlaceSearchItem) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Google Places & PostGIS Search", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    text = if (backendOnline) "Conectado ao Backend Docker (/v1/places/autocomplete + Redis Cache)" else "Catálogo Offline Local",
                    color = if (backendOnline) DestinaiEmerald else DestinaiTextSecondary,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Buscar atração, restaurante ou cidade...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    results.take(5).forEach { item ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, DestinaiBorder, RoundedCornerShape(12.dp))
                                .clickable { onSelectPlace(item) },
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = DestinaiTextPrimary)
                                    Text(item.subtitle, fontSize = 12.sp, color = DestinaiTextSecondary)
                                    Text(
                                        text = "Coords: ${"%.4f".format(item.latitude)}, ${"%.4f".format(item.longitude)}",
                                        fontSize = 11.sp,
                                        color = DestinaiBlue
                                    )
                                }
                                Text(
                                    text = "+ Roteiro",
                                    color = DestinaiEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun InteractiveRouteMapCanvas(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / 390f
            val sy = size.height / 520f

            drawRect(color = Color(0xFFE8EEF5))

            drawRoundRect(
                color = Color(0xFFD3E8D8),
                topLeft = Offset(30f * sx, 270f * sy),
                size = Size(100f * sx, 70f * sy),
                cornerRadius = CornerRadius(10f * sx, 10f * sy)
            )

            val riverPath = Path().apply {
                moveTo(0f, 410f * sy)
                cubicTo(100f * sx, 385f * sy, 220f * sx, 440f * sy, 390f * sx, 395f * sy)
                lineTo(390f * sx, 520f * sy)
                lineTo(0f, 520f * sy)
                close()
            }
            drawPath(path = riverPath, color = Color(0xFFBFD9F2))

            val strokeRoad = 10f * sx
            drawLine(Color.White, Offset(0f, 110f * sy), Offset(390f * sx, 110f * sy), strokeRoad)
            drawLine(Color.White, Offset(0f, 330f * sy), Offset(390f * sx, 330f * sy), strokeRoad)
            drawLine(Color.White, Offset(150f * sx, 0f), Offset(150f * sx, 420f * sy), strokeRoad)
            drawLine(Color.White, Offset(310f * sx, 0f), Offset(310f * sx, 420f * sy), strokeRoad)
            drawLine(Color.White, Offset(0f, 220f * sy), Offset(390f * sx, 160f * sy), strokeRoad)

            val routePath = Path().apply {
                moveTo(90f * sx, 165f * sy)
                lineTo(190f * sx, 245f * sy)
                lineTo(300f * sx, 215f * sy)
            }
            drawPath(
                path = routePath,
                color = DestinaiBlue,
                style = Stroke(
                    width = 4f * sx,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * sx, 18f * sx), 0f)
                )
            )

            val stops = listOf(
                Offset(90f * sx, 165f * sy),
                Offset(190f * sx, 245f * sy),
                Offset(300f * sx, 215f * sy)
            )
            stops.forEach { center ->
                drawCircle(color = Color.White, radius = 19f * sx, center = center)
                drawCircle(color = DestinaiBlue, radius = 16f * sx, center = center)
            }
        }
    }
}

@Composable
fun OrcamentoScreen(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit,
    showTopHeader: Boolean = true
) {
    val currentTrip = uiState.trips.firstOrNull { it.id == uiState.selectedTripId }
        ?: uiState.trips.firstOrNull()
    val totalBudgetCents = currentTrip?.totalBudgetCents ?: 800000L
    val totalSpentCents = uiState.expenses.sumOf { it.amountBrlCents }
    val remainingCents = (totalBudgetCents - totalSpentCents).coerceAtLeast(0L)
    val spentRatio = (totalSpentCents.toFloat() / totalBudgetCents.coerceAtLeast(1L)).coerceIn(0f, 1f)

    val byCategory = uiState.expenses.groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amountBrlCents } }

    val categoryRows = listOf(
        Triple(ExpenseCategory.TRANSPORT, byCategory[ExpenseCategory.TRANSPORT] ?: 0L, DestinaiBlue),
        Triple(ExpenseCategory.LODGING, byCategory[ExpenseCategory.LODGING] ?: 0L, DestinaiEmerald),
        Triple(ExpenseCategory.FOOD, byCategory[ExpenseCategory.FOOD] ?: 0L, DestinaiSkyBlue),
        Triple(ExpenseCategory.TOURS, byCategory[ExpenseCategory.TOURS] ?: 0L, DestinaiAmber)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        if (showTopHeader) {
            item {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 4.dp)) {
                    Text(
                        text = stringResource(R.string.nav_budget),
                        color = DestinaiTextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (currentTrip != null) {
                        Text(
                            text = "${currentTrip.title} · ${PtBrFormatters.formatDateRangePtBr(currentTrip.startDate, currentTrip.endDate)}",
                            color = DestinaiTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.budget_spent_so_far),
                        color = DestinaiTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = PtBrFormatters.formatBrl(totalSpentCents),
                        color = DestinaiTextPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.budget_remaining_format,
                            PtBrFormatters.formatBrl(totalBudgetCents),
                            PtBrFormatters.formatBrl(remainingCents)
                        ),
                        color = DestinaiTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(DestinaiTrackGray)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(spentRatio)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(DestinaiBlue)
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Câmbio Multimoeda (PostgreSQL /v1/currencies/rates)",
                        color = DestinaiTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        uiState.currencyRatesToBrl.entries.filter { it.key != "BRL" }.take(4).forEach { (curr, rate) ->
                            Column {
                                Text(curr, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DestinaiBlue)
                                Text("R$ ${"%.2f".format(rate).replace(".", ",")}", fontSize = 12.sp, color = DestinaiTextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.budget_by_category),
                        color = DestinaiTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    categoryRows.forEach { (category, amountCents, barColor) ->
                        val ratio = (amountCents.toFloat() / totalSpentCents.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = category.labelPtBr,
                                    color = DestinaiTextPrimary,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = PtBrFormatters.formatBrl(amountCents),
                                    color = DestinaiTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DestinaiTrackGray)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        val firstSettlement = uiState.groupSettlements.firstOrNull()
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.budget_group_split),
                            color = DestinaiTextSecondary,
                            fontSize = 13.sp
                        )
                        val text = if (firstSettlement != null) {
                            stringResource(
                                R.string.budget_owes_format,
                                firstSettlement.fromTravelerName,
                                PtBrFormatters.formatBrl(firstSettlement.amountBrlCents),
                                firstSettlement.toTravelerName
                            )
                        } else {
                            "Contas do grupo acertadas!"
                        }
                        Text(
                            text = text,
                            color = DestinaiTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (firstSettlement != null) {
                        OutlinedButton(
                            onClick = { onEvent(DestinaiUiEvent.SettleAllBalances) },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.budget_settle_button),
                                color = DestinaiBlue,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReservasTabContent(uiState: DestinaiUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp)
    ) {
        items(uiState.bookings, key = { it.id }) { booking ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DestinaiBlueSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = DestinaiIcons.Suitcase,
                            contentDescription = null,
                            tint = DestinaiBlue
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.providerName,
                            color = DestinaiTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Código (AES-256-GCM): ${booking.confirmationCodeEncrypted}",
                            color = DestinaiBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = booking.notes,
                            color = DestinaiTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistTabContent(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("praia" to "+ Modelo Praia", "frio" to "+ Modelo Frio", "internacional" to "+ Internacional").forEach { (key, label) ->
                    FilterChip(
                        selected = false,
                        onClick = { onEvent(DestinaiUiEvent.ApplyChecklistTemplate(key)) },
                        label = { Text(label) }
                    )
                }
            }
        }
        items(uiState.checklistItems, key = { it.id }) { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        onEvent(DestinaiUiEvent.ToggleChecklistItem(item.id, !item.isChecked))
                    },
                shape = RoundedCornerShape(14.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.isChecked,
                        onCheckedChange = { checked ->
                            onEvent(DestinaiUiEvent.ToggleChecklistItem(item.id, checked))
                        }
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = item.title,
                            color = DestinaiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = item.category,
                            color = DestinaiTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorarScreen(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit,
    onOpenMapTabForTrip: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_explore),
                color = DestinaiTextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DestinaiBlue
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Previsão em Lisboa (Open-Meteo) · Fuso Europe/Lisbon",
                        color = DestinaiBlueLight,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "19°C · Céu limpo em Belém",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = "Ideal para caminhadas ao ar livre no Dia 1 do roteiro.",
                        color = DestinaiBlueLight,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = onOpenMapTabForTrip,
                        modifier = Modifier.padding(top = 12.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = DestinaiBlue
                        )
                    ) {
                        Text("Abrir Mapa Interativo (Google Maps)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.mapSearchQuery,
                onValueChange = { onEvent(DestinaiUiEvent.SearchPlacesOnMap(it)) },
                label = { Text("Buscar lugares no Google Maps / PostGIS...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        items(uiState.mapSearchResults, key = { it.placeId }) { place ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = place.title,
                            color = DestinaiTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = place.subtitle,
                            color = DestinaiTextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            text = "Lat ${"%.4f".format(place.latitude)} · Lng ${"%.4f".format(place.longitude)}",
                            color = DestinaiBlue,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { onEvent(DestinaiUiEvent.AddPlaceFromMapToDay(place)) },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("+ Dia ${uiState.selectedDayNumber}", color = DestinaiEmerald, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        items(uiState.reminders, key = { it.id }) { reminder ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = DestinaiIcons.Compass,
                        contentDescription = null,
                        tint = DestinaiEmerald
                    )
                    Text(
                        text = reminder.title,
                        color = DestinaiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PerfilLgpdScreen(
    uiState: DestinaiUiState,
    onEvent: (DestinaiUiEvent) -> Unit,
    onOpenAuthModal: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_profile),
                color = DestinaiTextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(DestinaiBlueSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(DestinaiIcons.User, contentDescription = null, tint = DestinaiBlue)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.userName,
                                color = DestinaiTextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = uiState.userEmail ?: "Sessão local (não autenticada)",
                                color = DestinaiTextSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (uiState.isAuthenticated && uiState.backendOnline) {
                                    "Autenticado via JWT Argon2id · Docker Backend ON"
                                } else {
                                    stringResource(R.string.offline_mode_banner)
                                },
                                color = if (uiState.isAuthenticated) DestinaiEmerald else DestinaiBlue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenAuthModal,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DestinaiBlue)
                        ) {
                            Text(
                                text = if (uiState.isAuthenticated) "Trocar Conta / Auth" else "Entrar / Criar Conta",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        if (uiState.isAuthenticated) {
                            OutlinedButton(
                                onClick = { onEvent(DestinaiUiEvent.LogoutAccount) },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Sair", color = Color(0xFFB3261E), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sincronização Cloud & Docker Desktop",
                        color = DestinaiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Servidor: http://10.0.2.2:8080/v1 (${uiState.backendServiceName}) · PostgreSQL 17 PostGIS + Redis 7.4",
                        color = DestinaiTextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = "Último cursor sincronizado: #${uiState.lastSyncCursor}",
                        color = DestinaiBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = { onEvent(DestinaiUiEvent.SyncWithBackendCloud) },
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DestinaiEmerald)
                    ) {
                        Text("Sincronizar Agora (/v1/sync/push & pull)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DestinaiBorder, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.lgpd_consent_title),
                            color = DestinaiTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = uiState.lgpdConsentAccepted,
                            onCheckedChange = { onEvent(DestinaiUiEvent.ToggleLgpdConsent(it)) }
                        )
                    }
                    Text(
                        text = stringResource(R.string.lgpd_consent_body),
                        color = DestinaiTextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEvent(DestinaiUiEvent.ExportLgpdData) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Exportar Dados (JSON)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { onEvent(DestinaiUiEvent.DeleteAccountLgpd) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Excluir Conta (LGPD)", fontSize = 12.sp, color = Color(0xFFB3261E), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthAccountDialog(
    uiState: DestinaiUiState,
    onDismiss: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onLogout: () -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf(uiState.userName) }
    var email by remember { mutableStateOf(uiState.userEmail ?: "marina@destinai.com.br") }
    var password by remember { mutableStateOf("Destinai@2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isRegisterMode) "Criar Conta no Destinaí" else "Autenticação Destinaí (JWT)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = if (uiState.backendOnline) "Servidor Docker Ktor Conectado (Argon2id + Refresh Token)" else "Servidor offline",
                    fontSize = 12.sp,
                    color = if (uiState.backendOnline) DestinaiEmerald else DestinaiTextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isRegisterMode,
                        onClick = { isRegisterMode = false },
                        label = { Text("Login") }
                    )
                    FilterChip(
                        selected = isRegisterMode,
                        onClick = { isRegisterMode = true },
                        label = { Text("Cadastrar") }
                    )
                }
                if (isRegisterMode) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nome completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Senha (mín. 8 caracteres)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.isAuthenticated) {
                    TextButton(onClick = onLogout) {
                        Text("Encerrar sessão atual (${uiState.userEmail})", color = Color(0xFFB3261E))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isRegisterMode) {
                        onRegister(fullName.ifBlank { "Viajante Destinaí" }, email, password)
                    } else {
                        onLogin(email, password)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DestinaiBlue)
            ) {
                Text(if (isRegisterMode) "Cadastrar" else "Entrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateEditTripDialog(
    initialTrip: Trip?,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
    onConfirm: (String?, String, String, String, String, Int, Long, List<String>) -> Unit
) {
    var title by remember(initialTrip) { mutableStateOf(initialTrip?.title ?: "") }
    var destination by remember(initialTrip) { mutableStateOf(initialTrip?.destinationSummary ?: "") }
    var startDateIso by remember(initialTrip) { mutableStateOf(initialTrip?.startDate?.toString() ?: "2027-05-10") }
    var endDateIso by remember(initialTrip) { mutableStateOf(initialTrip?.endDate?.toString() ?: "2027-05-15") }
    var budgetReais by remember(initialTrip) {
        mutableStateOf(((initialTrip?.totalBudgetCents ?: 500000L) / 100L).toString())
    }
    var travelers by remember(initialTrip) { mutableStateOf((initialTrip?.travelerCount ?: 2).toString()) }
    val selectedTags = remember(initialTrip) {
        mutableStateListOf<String>().apply {
            addAll(initialTrip?.tags ?: listOf("cultura"))
        }
    }
    val availableTags = listOf("praia", "aventura", "cultura", "frio", "gastronomia", "internacional")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialTrip == null) stringResource(R.string.new_trip_fab) else stringResource(R.string.edit_trip_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome da viagem (ex: Salvador)") }
                )
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text("Destino (ex: Salvador, BA)") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startDateIso,
                        onValueChange = { startDateIso = it },
                        label = { Text("Início (AAAA-MM-DD)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endDateIso,
                        onValueChange = { endDateIso = it },
                        label = { Text("Fim (AAAA-MM-DD)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = travelers,
                        onValueChange = { travelers = it },
                        label = { Text("Viajantes") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = budgetReais,
                        onValueChange = { budgetReais = it },
                        label = { Text("Orçamento (R$)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableTags.forEach { tag ->
                        val isSelected = tag in selectedTags
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                            },
                            label = { Text(tag) }
                        )
                    }
                }
                if (initialTrip != null) {
                    TextButton(onClick = { onDelete(initialTrip.id) }) {
                        Text(stringResource(R.string.delete_trip_action), color = Color(0xFFB3261E))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanTitle = title.ifBlank { "Nova Viagem" }
                    val cleanDest = destination.ifBlank { cleanTitle }
                    val count = travelers.toIntOrNull()?.coerceAtLeast(1) ?: 2
                    val budgetCents = (budgetReais.toLongOrNull() ?: 0L) * 100L
                    onConfirm(
                        initialTrip?.id,
                        cleanTitle,
                        cleanDest,
                        startDateIso,
                        endDateIso,
                        count,
                        budgetCents,
                        selectedTags.toList()
                    )
                }
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CreateActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Belém") }
    var notes by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("17:30") }
    var duration by remember { mutableStateOf("60") }
    var categoryDb by remember { mutableStateOf("passeio") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova atividade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Atividade (ex: Padrão dos Descobrimentos)") }
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Bairro / Local") }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Horário (HH:mm)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text("Duração (min)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = categoryDb == cat.dbValue,
                            onClick = { categoryDb = cat.dbValue },
                            label = { Text(cat.labelPtBr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        title.ifBlank { "Passeio cultural" },
                        location.ifBlank { "Centro" },
                        notes,
                        categoryDb,
                        time.ifBlank { "17:30" },
                        duration.toIntOrNull() ?: 60
                    )
                }
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CreateExpenseDialog(
    currencyRates: Map<String, Double>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountValue by remember { mutableStateOf("50") }
    var selectedCurrency by remember { mutableStateOf("EUR") }
    var categoryDb by remember { mutableStateOf("alimentacao") }

    val currencies = listOf("BRL", "EUR", "USD", "GBP")
    val currentRate = currencyRates[selectedCurrency] ?: 1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova despesa multimoeda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Descrição (ex: Jantar em Alfama)") }
                )
                OutlinedTextField(
                    value = amountValue,
                    onValueChange = { amountValue = it },
                    label = { Text("Valor em $selectedCurrency (câmbio R$ ${"%.2f".format(currentRate)})") }
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currencies.forEach { curr ->
                        FilterChip(
                            selected = selectedCurrency == curr,
                            onClick = { selectedCurrency = curr },
                            label = { Text(curr) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = categoryDb == cat.dbValue,
                            onClick = { categoryDb = cat.dbValue },
                            label = { Text(cat.labelPtBr) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cents = (amountValue.toLongOrNull() ?: 50L) * 100L
                    onConfirm(title.ifBlank { "Despesa em $selectedCurrency" }, categoryDb, cents, selectedCurrency)
                }
            ) {
                Text("Registrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
