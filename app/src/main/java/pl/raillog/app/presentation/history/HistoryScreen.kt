package pl.raillog.app.presentation.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsRailway
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.PantographAmber
import pl.raillog.app.core.designsystem.PantographAmberDark
import pl.raillog.app.core.designsystem.SignalGreen
import pl.raillog.app.core.designsystem.component.StatusBadge
import pl.raillog.app.core.designsystem.component.TechnicalCard
import pl.raillog.app.core.designsystem.component.EmptyState
import pl.raillog.app.core.designsystem.component.EmptyStateAction
import pl.raillog.app.core.designsystem.component.SkeletonCard
import pl.raillog.app.core.designsystem.component.illustrations.RailsIllustration
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.distance.KilometerAmounts
import pl.raillog.app.domain.model.DutyFilterType
import pl.raillog.app.domain.model.StationKnowledge
import pl.raillog.app.domain.model.VehicleKnowledge
import pl.raillog.app.domain.insights.CollectionCalculator
import pl.raillog.app.domain.insights.MilestonesCalculator
import pl.raillog.app.domain.insights.Milestone
import pl.raillog.app.domain.insights.MilestoneCategory
import pl.raillog.app.domain.insights.MilestoneProgress
import pl.raillog.app.domain.insights.SeriesCollection
import pl.raillog.app.domain.insights.StationCollection
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateToDutyDetail: (Long) -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToNewDuty: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    distanceEnabled: Boolean = false,
    amountsEnabled: Boolean = false,
    rateGrosz: Long = 45
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val filter by viewModel.filterState.collectAsState()
    val dutiesState by viewModel.dutiesState.collectAsState()
    val monthGroups = dutiesState.groups
    val isLoading = dutiesState.isLoading
    val knowledgeType by viewModel.knowledgeType.collectAsState()
    val knowledgeQuery by viewModel.knowledgeQuery.collectAsState()
    val stationKnowledge by viewModel.stationKnowledgeList.collectAsState()
    val vehicleKnowledge by viewModel.vehicleKnowledgeList.collectAsState()
    val allDuties by viewModel.allDuties.collectAsState()
    val collection = remember(allDuties) { CollectionCalculator.calculate(allDuties) }
    val milestones = remember(allDuties, distanceEnabled) {
        MilestonesCalculator.calculate(allDuties, distanceEnabled)
    }
    val milestoneCategories = remember(milestones) {
        (milestones.progress.map { it.category } + milestones.achieved.map { it.category })
            .distinct()
            .sortedBy { it.ordinal }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.deleteEvents.collect { event ->
            when (event) {
                is HistoryDeleteEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Usunięto służbę",
                        actionLabel = "Cofnij",
                        withDismissAction = true
                    )
                    if (result == SnackbarResult.ActionPerformed && viewModel.restoreDuty(event.duty).isFailure) {
                        snackbarHostState.showSnackbar("Nie udało się cofnąć usunięcia")
                    }
                }
                HistoryDeleteEvent.Failed -> snackbarHostState.showSnackbar("Nie udało się usunąć służby")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Dziennik & Karta Szlaku",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToCalendar) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Widok Kalendarza",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Main Top Tabs: [Dziennik Służb] | [Karta Szlaku i Taboru]
            TabRow(
                selectedTabIndex = if (currentTab == HistoryTab.DUTIES) 0 else 1,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[if (currentTab == HistoryTab.DUTIES) 0 else 1]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Tab(
                    selected = currentTab == HistoryTab.DUTIES,
                    onClick = { viewModel.setTab(HistoryTab.DUTIES) },
                    text = { Text("Dziennik Służb", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = currentTab == HistoryTab.KNOWLEDGE,
                    onClick = { viewModel.setTab(HistoryTab.KNOWLEDGE) },
                    text = { Text("Karta Szlaku i Taboru", fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (currentTab == HistoryTab.DUTIES) {
                // --- TAB 1: DZIENNIK SŁUŻB ---
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text("Szukaj pojazdu, trasy, pociągu...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Wyczyść")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = customSearchFieldColors()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = filter.filterType == DutyFilterType.ALL,
                            onClick = { viewModel.onFilterTypeChanged(DutyFilterType.ALL) },
                            label = { Text("Wszystkie") },
                            colors = customChipColors()
                        )
                    }
                    item {
                        FilterChip(
                            selected = filter.filterType == DutyFilterType.OVERTIME_ONLY,
                            onClick = { viewModel.onFilterTypeChanged(DutyFilterType.OVERTIME_ONLY) },
                            label = { Text("Z nadgodzinami") },
                            colors = customChipColors()
                        )
                    }
                    item {
                        FilterChip(
                            selected = filter.filterType == DutyFilterType.THIS_MONTH,
                            onClick = { viewModel.onFilterTypeChanged(DutyFilterType.THIS_MONTH) },
                            label = { Text("Ten miesiąc") },
                            colors = customChipColors()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) { SkeletonCard(Modifier.fillMaxWidth(), lines = 2) }
                    }
                } else if (monthGroups.isEmpty() && filter.query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nic nie znaleziono",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (monthGroups.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = 60.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            illustration = { RailsIllustration(Modifier.size(112.dp, 80.dp)) },
                            title = "Brak zarejestrowanych służb",
                            message = "Zapisane służby pojawią się tutaj.",
                            primaryAction = EmptyStateAction("Zapisz pierwszą służbę", onNavigateToNewDuty)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        monthGroups.forEach { group ->
                            item {
                                MonthHeader(group = group)
                            }

                            items(group.duties, key = { it.id }) { duty ->
                                val dismissState = rememberSwipeToDismissBoxState()
                                LaunchedEffect(dismissState, duty.id) {
                                    snapshotFlow { dismissState.settledValue }.collect { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            dismissState.reset()
                                            viewModel.deleteDuty(duty)
                                        }
                                    }
                                }
                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true,
                                    backgroundContent = {
                                        Box(
                                            Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.error),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onError,
                                                modifier = Modifier.padding(horizontal = 24.dp))
                                        }
                                    }
                                ) {
                                    HistoryDutyItem(
                                        duty = duty,
                                        kilometers = dutiesState.dutyKilometers[duty.id] ?: 0.0,
                                        amountGrosze = if (distanceEnabled && amountsEnabled) KilometerAmounts.forDuty(duty, rateGrosz).takeIf { it.countedLegs > 0 }?.grosze else null,
                                        amountsEnabled = amountsEnabled,
                                        distanceEnabled = distanceEnabled,
                                        onClick = { onNavigateToDutyDetail(duty.id) },
                                        onDelete = { viewModel.deleteDuty(duty) },
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            } else {
                // --- TAB 2: KARTA ZNAJOMOŚCI SZLAKU I TABORU ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = knowledgeType == KnowledgeType.STATIONS,
                        onClick = { viewModel.setKnowledgeType(KnowledgeType.STATIONS) },
                        label = { Text("Znajomość Stacji / Szlaku") },
                        colors = customChipColors(),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = knowledgeType == KnowledgeType.VEHICLES,
                        onClick = { viewModel.setKnowledgeType(KnowledgeType.VEHICLES) },
                        label = { Text("Historia Taboru") },
                        colors = customChipColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = knowledgeQuery,
                    onValueChange = viewModel::onKnowledgeQueryChanged,
                    placeholder = {
                        Text(if (knowledgeType == KnowledgeType.STATIONS) "Szukaj stacji (np. Gdynia, Piła)..." else "Szukaj pojazdu (np. EU160, EP09)...")
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (knowledgeQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onKnowledgeQueryChanged("") }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Wyczyść")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = customSearchFieldColors()
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize().testTag("history-knowledge-list")
                ) {
                    if (knowledgeQuery.isNotBlank()) {
                        knowledgeHistoryItems(knowledgeType, knowledgeQuery, stationKnowledge, vehicleKnowledge, onNavigateToDutyDetail)
                    }

                    item { SectionHeader("Kolekcja pojazdów") }
                    if (collection.series.isEmpty()) {
                        item { CollectionEmptyMessage("Pojazdy pojawią się po zapisaniu służby z serią.") }
                    } else {
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                maxItemsInEachRow = 2,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                collection.series.forEach { series ->
                                    VehicleSeriesCard(series, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item { SectionHeader("Stacje") }
                    if (collection.stations.isEmpty()) {
                        item { CollectionEmptyMessage("Odwiedzone stacje pojawią się tutaj.") }
                    } else {
                        items(collection.stations, key = { "collection-station-${it.station}" }) { item ->
                            StationCollectionCard(item)
                        }
                    }

                    item { SectionHeader("Kamienie milowe") }
                    if (allDuties.isEmpty()) {
                        item { CollectionEmptyMessage("Pierwsze osiągnięcia pojawią się po zapisaniu służb.") }
                    } else {
                        items(milestoneCategories, key = { "milestone-$it" }) { category ->
                            MilestoneCategoryCard(
                                category = category,
                                progress = milestones.progress.firstOrNull { it.category == category },
                                achieved = milestones.achieved.filter { it.category == category }
                            )
                        }
                    }
                    if (knowledgeQuery.isBlank()) {
                        knowledgeHistoryItems(knowledgeType, knowledgeQuery, stationKnowledge, vehicleKnowledge, onNavigateToDutyDetail)
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

private fun LazyListScope.knowledgeHistoryItems(
    knowledgeType: KnowledgeType,
    query: String,
    stationKnowledge: List<StationKnowledge>,
    vehicleKnowledge: List<VehicleKnowledge>,
    onDutyClick: (Long) -> Unit
) {
    item { SectionHeader(if (knowledgeType == KnowledgeType.STATIONS) "Ostatnie wizyty" else "Ostatnie prowadzenia") }
    if (knowledgeType == KnowledgeType.STATIONS) {
        if (stationKnowledge.isEmpty()) {
            item {
                CollectionEmptyMessage(
                    if (query.isNotEmpty()) "Brak stacji o nazwie \"$query\"" else "Brak zarejestrowanych stacji"
                )
            }
        } else {
            items(stationKnowledge, key = { "knowledge-station-${it.stationName}" }) { item ->
                StationKnowledgeCard(item = item, onDutyClick = onDutyClick)
            }
        }
    } else if (vehicleKnowledge.isEmpty()) {
        item {
            CollectionEmptyMessage(
                if (query.isNotEmpty()) "Brak pojazdu \"$query\"" else "Brak zarejestrowanych pojazdów"
            )
        }
    } else {
        items(vehicleKnowledge, key = { "knowledge-vehicle-${it.vehicleType}" }) { item ->
            VehicleKnowledgeCard(item = item, onDutyClick = onDutyClick)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun CollectionEmptyMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}

@Composable
private fun VehicleSeriesCard(series: SeriesCollection, modifier: Modifier = Modifier) {
    var expanded by remember(series.series) { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("pl")) }
    TechnicalCard(
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = { expanded = !expanded },
        modifier = modifier
            .semantics {
                stateDescription = if (expanded) "Rozwinięta lista numerów" else "Zwinięta lista numerów"
                customActions = listOf(
                    CustomAccessibilityAction(
                        if (expanded) "Zwiń serię ${series.series}" else "Pokaż numery serii ${series.series}"
                    ) {
                        expanded = !expanded
                        true
                    }
                )
            }
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = series.series,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (series.vehicles.isEmpty()) "Brak zapisanego numeru" else "${series.vehicles.size} ${polishPlural(series.vehicles.size, "egzemplarz", "egzemplarze", "egzemplarzy")}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Pierwsza służba: ${series.firstDuty.format(dateFormatter)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (series.vehicles.isEmpty()) {
                        Text("Nie zapisano numerów pojazdów w tej serii.", style = MaterialTheme.typography.labelSmall)
                    } else {
                        series.vehicles.forEach { vehicle ->
                            Column {
                                Text(
                                    text = "${series.series} ${vehicle.number}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pierwsza służba: ${vehicle.firstDuty.format(dateFormatter)} · ${vehicle.dutyCount} ${polishPlural(vehicle.dutyCount, "służba", "służby", "służb")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationCollectionCard(station: StationCollection) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("pl")) }
    TechnicalCard(accentColor = MaterialTheme.colorScheme.secondary, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(station.station, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Pierwsza wizyta: ${station.firstVisited.format(dateFormatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${station.dutyCount} ${polishPlural(station.dutyCount, "służba", "służby", "służb")}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MilestoneCategoryCard(
    category: MilestoneCategory,
    progress: MilestoneProgress?,
    achieved: List<Milestone>
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("pl")) }
    val unit = when (category) {
        MilestoneCategory.DUTIES -> "służb"
        MilestoneCategory.SERIES -> "serii"
        MilestoneCategory.NIGHTS -> "nocy"
        MilestoneCategory.HOURS -> "godz."
        MilestoneCategory.DISTANCE -> "km"
    }
    val title = when (category) {
        MilestoneCategory.DUTIES -> "Służby"
        MilestoneCategory.SERIES -> "Serie pojazdów"
        MilestoneCategory.NIGHTS -> "Nocne służby"
        MilestoneCategory.HOURS -> "Czas pracy"
        MilestoneCategory.DISTANCE -> "Dystans"
    }
    val achievedLines = achieved.sortedBy { it.threshold }.map { milestone ->
        "${milestoneQuantity(milestone.threshold, category, unit)} · ${milestone.achievedOn.format(dateFormatter)}"
    }
    TechnicalCard(accentColor = MaterialTheme.colorScheme.tertiary, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            if (achievedLines.isNotEmpty()) {
                Text("Zdobyto: ${achievedLines.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
            }
            val nextThreshold = progress?.nextThreshold
            if (progress != null && nextThreshold != null) {
                val next = nextThreshold
                val current = next * progress.progress
                Text(
                    "Następny próg: ${formatThreshold(next)} $unit · ${formatThreshold(current)} z ${formatThreshold(next)} $unit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { progress.progress.toFloat() },
                    modifier = Modifier.fillMaxWidth().semantics {
                        stateDescription = "${(progress.progress * 100).toInt()} procent do progu ${formatThreshold(next)} $unit"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            } else if (progress != null) {
                Text("Wszystkie dostępne progi zdobyte.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun formatThreshold(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.forLanguageTag("pl"), "%.1f", value)

private fun polishPlural(value: Int, one: String, few: String, many: String): String {
    val lastTwoDigits = value % 100
    val lastDigit = value % 10
    return when {
        value == 1 -> one
        lastDigit in 2..4 && lastTwoDigits !in 12..14 -> few
        else -> many
    }
}

private fun milestoneQuantity(value: Double, category: MilestoneCategory, unit: String): String {
    val count = formatThreshold(value)
    val exactCount = value.toInt()
    val noun = when (category) {
        MilestoneCategory.DUTIES -> polishPlural(exactCount, "służba", "służby", "służb")
        MilestoneCategory.SERIES -> polishPlural(exactCount, "seria", "serie", "serii")
        MilestoneCategory.NIGHTS -> polishPlural(exactCount, "noc", "noce", "nocy")
        else -> unit
    }
    return "$count $noun"
}

@Composable
private fun StationKnowledgeCard(
    item: StationKnowledge,
    onDutyClick: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val polishDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("pl"))
    val formattedDate = item.lastDate.format(polishDateFormatter)

    val daysText = when (item.daysAgo) {
        0L -> "Dzisiaj"
        1L -> "Wczoraj"
        else -> "${item.daysAgo} dni temu"
    }

    val badgeColor = when {
        item.daysAgo <= 90L -> SignalGreen
        item.daysAgo <= 180L -> MaterialTheme.colorScheme.primary
        else -> PantographAmber
    }

    TechnicalCard(
        accentColor = badgeColor,
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Rozwinięte" else "Zwinięte"
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.DirectionsRailway,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.stationName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StatusBadge(text = daysText, color = badgeColor)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ostatni przejazd: $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Łącznie: ${item.totalTrips} służb",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Ostatnie służby z tą stacją:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    item.duties.take(5).forEach { duty ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDutyClick(duty.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${duty.date} • ${duty.displayDutyCode?.let { "$it • " }.orEmpty()}${duty.displayRouteWithPassengers}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (duty.displayTrains != "—" || duty.displayVehicle != "—") {
                                        Text(
                                            text = "Pociąg: ${duty.displayTrains} • Pojazd: ${duty.displayVehicle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "Szczegóły ›",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleKnowledgeCard(
    item: VehicleKnowledge,
    onDutyClick: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val polishDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("pl"))
    val formattedDate = item.lastDate.format(polishDateFormatter)

    val daysText = when (item.daysAgo) {
        0L -> "Dzisiaj"
        1L -> "Wczoraj"
        else -> "${item.daysAgo} dni temu"
    }

    TechnicalCard(
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Rozwinięte" else "Zwinięte"
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Train,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.vehicleType,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StatusBadge(text = daysText, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ostatnio prowadziłeś ${item.vehicleType}: $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Łącznie: ${item.totalDuties} służb",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Ostatnie służby z tym pojazdem:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    item.duties.take(5).forEach { duty ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDutyClick(duty.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${duty.date} • ${duty.displayDutyCode?.let { "$it • " }.orEmpty()}${duty.displayRouteWithPassengers}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (duty.displayTrains != "—") {
                                        Text(
                                            text = "Pociągi: ${duty.displayTrains}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "Szczegóły ›",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(group: MonthGroup) {
    val hours = group.totalOvertimeMinutes / 60
    val mins = group.totalOvertimeMinutes % 60
    val overtimeText = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val amberAccent = if (isDark) PantographAmber else PantographAmberDark

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = group.displayMonth.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${group.duties.size} służb" + (if (group.totalOvertimeMinutes > 0) " • +$overtimeText" else ""),
            style = MaterialTheme.typography.labelMedium,
            color = if (group.totalOvertimeMinutes > 0) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistoryDutyItem(
    duty: Duty,
    kilometers: Double,
    amountGrosze: java.math.BigInteger?,
    amountsEnabled: Boolean,
    distanceEnabled: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
) {
    val dayFormatter = DateTimeFormatter.ofPattern("dd", Locale("pl"))
    val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEE", Locale("pl"))

    TechnicalCard(
        accentColor = if (duty.overtimeMinutes > 0 || duty.isWholeDutyOvertime) PantographAmber else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            customActions = listOf(
                CustomAccessibilityAction("Usuń służbę") {
                    onDelete()
                    true
                }
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(44.dp)
                    .padding(end = 6.dp)
                    .historySharedElement(sharedTransitionScope, animatedVisibilityScope, "duty-${duty.id}-date")
            ) {
                Text(
                    text = duty.date.format(dayFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = duty.date.format(dayOfWeekFormatter).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                modifier = Modifier
                    .width(1.dp)
                    .height(46.dp)
            ) {}

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Route as main duty identifier
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        duty.displayDutyCode?.let { code ->
                            Text(
                                text = code,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = duty.displayRouteWithPassengers,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (duty.overtimeMinutes > 0 || duty.isWholeDutyOvertime) {
                        StatusBadge(
                            text = duty.displayOvertime,
                            color = PantographAmber
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Compact and equal-weight row for all vehicles normalized to types
                if (duty.displayVehiclesSummary != "—") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (duty.vehicleTypes.size > 1) "Pojazdy: " else "Pojazd: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = duty.displayVehiclesSummary,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                // Train numbers & duration details
                val metaItems = mutableListOf<String>()
                if (duty.displayTrains != "—") {
                    metaItems.add("Poc. ${duty.displayTrains}")
                }
                if (duty.displayDuration != null) {
                    metaItems.add("Czas: ${duty.displayDuration}")
                }
                if (metaItems.isNotEmpty() || distanceEnabled && kilometers > 0 || distanceEnabled && amountsEnabled && amountGrosze != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (metaItems.isNotEmpty()) Text(
                            text = metaItems.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (distanceEnabled && kilometers > 0) StatusBadge(text = KmFormat.format(kilometers), color = MaterialTheme.colorScheme.primary)
                        if (distanceEnabled && amountsEnabled && amountGrosze != null) StatusBadge(text = KilometerAmounts.format(amountGrosze), color = MaterialTheme.colorScheme.primary)
                    }
                }
                val timeRange = if (!duty.startTime.isNullOrBlank() && !duty.endTime.isNullOrBlank()) {
                    "${duty.startTime} — ${duty.endTime}"
                } else duty.startTime ?: duty.endTime
                if (!timeRange.isNullOrBlank()) {
                    Text(
                        text = timeRange,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.historySharedElement(sharedTransitionScope, animatedVisibilityScope, "duty-${duty.id}-time")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.historySharedElement(
    scope: SharedTransitionScope?,
    visibilityScope: AnimatedVisibilityScope?,
    key: String
): Modifier = if (scope == null || visibilityScope == null) {
    this
} else {
    with(scope) { this@historySharedElement.sharedElement(rememberSharedContentState(key), visibilityScope) }
}

@Composable
private fun customSearchFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
)

@Composable
private fun customChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    selectedLabelColor = MaterialTheme.colorScheme.primary,
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
