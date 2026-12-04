package pl.raillog.app.presentation.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import pl.raillog.app.core.designsystem.PantographAmber
import pl.raillog.app.core.designsystem.component.FormSectionHeader
import pl.raillog.app.core.designsystem.component.RailLogSecondaryButton
import pl.raillog.app.core.designsystem.component.StatusBadge
import pl.raillog.app.core.designsystem.component.TechnicalCard
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.distance.KilometerAmounts
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MONTH_PAGER_BASE_PAGE = 1200
private const val MONTH_PAGER_PAGE_COUNT = 2401

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDutyDetail: (Long) -> Unit,
    onSaveFromPlan: (Long) -> Unit,
    onNavigateToNewDuty: (LocalDate) -> Unit = {},
    distanceEnabled: Boolean = false,
    amountsEnabled: Boolean = false,
    rateGrosz: Long = 45
) {
    val allDuties by viewModel.duties.collectAsState()
    val planned by viewModel.planned.collectAsState()
    val currentYearMonth by viewModel.yearMonth.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val pagerStartMonth = remember { YearMonth.now() }
    val initialPagerPage = MONTH_PAGER_BASE_PAGE + ChronoUnit.MONTHS.between(pagerStartMonth, currentYearMonth).toInt()
    val pagerState = rememberPagerState(initialPage = initialPagerPage, pageCount = { MONTH_PAGER_PAGE_COUNT })
    val targetPage = remember { mutableIntStateOf(initialPagerPage) }
    val pagerScope = rememberCoroutineScope()

    LaunchedEffect(pagerState, pagerStartMonth) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            targetPage.intValue = page
            viewModel.selectMonth(pagerStartMonth.plusMonths((page - MONTH_PAGER_BASE_PAGE).toLong()))
        }
    }
    val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl"))
    val displayMonth = currentYearMonth.format(monthFormatter).replaceFirstChar { it.uppercase() }

    val dutiesOnSelectedDate = allDuties.filter { it.date == selectedDate }
    val plannedOnSelectedDate = if (dutiesOnSelectedDate.isEmpty()) planned.filter { it.date == selectedDate } else emptyList()
    val plannedOnlyDates = remember(planned, allDuties) {
        val saved = allDuties.map { it.date }.toSet()
        planned.map { it.date }.filter { it !in saved }.toSet()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Kalendarz Służb",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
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
                .padding(horizontal = if (LocalConfiguration.current.screenWidthDp < 368) 0.dp else 16.dp)
        ) {
            // Month navigation header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    targetPage.intValue = (targetPage.intValue - 1).coerceAtLeast(0)
                    pagerScope.launch { pagerState.animateScrollToPage(targetPage.intValue) }
                }) {
                    Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Poprzedni miesiąc")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayMonth,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (distanceEnabled) {
                    val km = viewModel.distanceForMonth(currentYearMonth).kilometers
                    if (km > 0) Text("${KmFormat.format(km)} w miesiącu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (amountsEnabled) {
                        val fare = KilometerAmounts.forDuties(allDuties.filter { YearMonth.from(it.date) == currentYearMonth }, rateGrosz)
                        if (fare.countedLegs > 0) Text("${KilometerAmounts.format(fare.grosze)} w miesiącu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                }
                IconButton(onClick = {
                    targetPage.intValue = (targetPage.intValue + 1).coerceAtMost(MONTH_PAGER_PAGE_COUNT - 1)
                    pagerScope.launch { pagerState.animateScrollToPage(targetPage.intValue) }
                }) {
                    Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Następny miesiąc")
                }
            }

            // Days of week header
            Row(modifier = Modifier.fillMaxWidth()) {
                val daysOfWeek = listOf("Pn", "Wt", "Śr", "Cz", "Pt", "Sb", "Nd")
                daysOfWeek.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Month Grid
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().testTag("calendar-month-pager"),
                key = { page -> pagerStartMonth.plusMonths((page - MONTH_PAGER_BASE_PAGE).toLong()).toString() }
            ) { page ->
                MonthGrid(
                    yearMonth = pagerStartMonth.plusMonths((page - MONTH_PAGER_BASE_PAGE).toLong()),
                    selectedDate = selectedDate,
                    duties = allDuties,
                    plannedOnlyDates = plannedOnlyDates,
                    onDateSelected = viewModel::selectDate
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Duties for selected date
            val selectedDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl"))
            val formattedSelected = selectedDate.format(selectedDateFormatter).replaceFirstChar { it.uppercase() }

            FormSectionHeader(title = formattedSelected.uppercase())
            if (distanceEnabled) {
                val km = viewModel.distanceForDay(selectedDate).kilometers
                if (km > 0) Text("Razem: ${KmFormat.format(km)}", modifier = Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (amountsEnabled) {
                    val fare = KilometerAmounts.forDuties(dutiesOnSelectedDate, rateGrosz)
                    if (fare.countedLegs > 0) Text("Kwota: ${KilometerAmounts.format(fare.grosze)}", modifier = Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (plannedOnSelectedDate.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    plannedOnSelectedDate.forEach { item ->
                        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Z planu: ${item.displayName} · ${item.timeRange()} (${item.displayDuration})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                RailLogSecondaryButton(
                                    text = "ZAPISZ Z PLANU",
                                    onClick = { onSaveFromPlan(item.id) },
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
            if (dutiesOnSelectedDate.isEmpty()) {
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Brak zarejestrowanej służby w tym dniu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        RailLogSecondaryButton(
                            text = "DODAJ SŁUŻBĘ W TYM DNIU",
                            onClick = { onNavigateToNewDuty(selectedDate) },
                            contentColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(dutiesOnSelectedDate, key = { it.id }) { duty ->
                        TechnicalCard(
                            accentColor = if (duty.overtimeMinutes > 0 || duty.isWholeDutyOvertime) PantographAmber else null,
                            onClick = { onNavigateToDutyDetail(duty.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = listOfNotNull(duty.displayDutyCode, duty.displayRouteWithPassengers).joinToString(" · "),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (duty.overtimeMinutes > 0 || duty.isWholeDutyOvertime) {
                                        StatusBadge(text = duty.displayOvertime, color = PantographAmber)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (duty.displayVehicle != "—") {
                                        Text(
                                            text = "Pojazd: ${duty.displayVehicle}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (duty.displayTrains != "—") {
                                        Text(
                                            text = " • Poc. ${duty.displayTrains}",
                                            style = MaterialTheme.typography.bodySmall,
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
    }
}

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    duties: List<Duty>,
    plannedOnlyDates: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    val startDayOfWeek = firstDayOfMonth.dayOfWeek.value // 1..7 (Pn..Nd)

    val totalCells = 42
    val dates = (1..totalCells).map { cellIndex ->
        val dayNumber = cellIndex - (startDayOfWeek - 1)
        if (dayNumber in 1..daysInMonth) yearMonth.atDay(dayNumber) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        dates.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            val isSelected = date == selectedDate
                            val dayDuties = duties.filter { it.date == date }
                            val hasDuty = dayDuties.isNotEmpty()
                            val hasPlanOnly = date in plannedOnlyDates
                            val hasOvertime = dayDuties.any { it.overtimeMinutes > 0 || it.isWholeDutyOvertime }
                            val workedMinutes = dayDuties.sumOf {
                                (it.calculatedDurationMinutes ?: it.dutyDurationMinutes).coerceAtLeast(0)
                            }
                            val heatLevel = when {
                                workedMinutes >= 12 * 60 -> 4
                                workedMinutes >= 8 * 60 -> 3
                                workedMinutes >= 4 * 60 -> 2
                                workedMinutes > 0 -> 1
                                else -> 0
                            }
                            val isToday = date == LocalDate.now()
                            val heatAlphas = listOf(0f, .12f, .21f, .30f, .39f)

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    heatLevel > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = heatAlphas[heatLevel])
                                    else -> Color.Transparent
                                },
                                border = when {
                                    isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    isToday -> BorderStroke(1.25.dp, MaterialTheme.colorScheme.tertiary)
                                    hasPlanOnly -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    else -> null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable(role = Role.Button) { onDateSelected(date) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected || hasDuty || hasPlanOnly) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasDuty) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (hasOvertime) PantographAmber else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(5.dp)
                                        ) {}
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
