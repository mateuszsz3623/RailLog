package pl.raillog.app.presentation.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.raillog.app.core.designsystem.PantographAmber
import pl.raillog.app.core.designsystem.PantographAmberDark
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.component.BentoCard
import pl.raillog.app.core.designsystem.component.CockpitNumber
import pl.raillog.app.core.designsystem.component.FormSectionHeader
import pl.raillog.app.core.designsystem.component.EmptyState
import pl.raillog.app.core.designsystem.component.EmptyStateAction
import pl.raillog.app.core.designsystem.component.illustrations.RailsIllustration
import pl.raillog.app.core.designsystem.component.charts.BarChart
import pl.raillog.app.core.designsystem.component.charts.BarEntry
import pl.raillog.app.core.designsystem.component.charts.RingGauge
import pl.raillog.app.core.util.DutyTimeCalculator
import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.core.designsystem.component.TechnicalCard
import pl.raillog.app.core.share.ShareCardActionButton
import pl.raillog.app.core.share.monthShareCardContent
import pl.raillog.app.core.report.MonthlyReportExportButton
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.model.SeriesStatItem
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.distance.KilometerAmounts
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    distanceEnabled: Boolean = false,
    amountsEnabled: Boolean = false,
    rateGrosz: Long = 45,
    reportRepository: DutyRepository? = null,
    reportPreferences: AppPreferences? = null,
    onWorkingNormChanged: () -> Unit = {},
    onNavigateToYearReview: () -> Unit = {}
) {
    val statisticsState by viewModel.statisticsState.collectAsState()
    val stats = statisticsState.statistics
    val planStats by viewModel.planStats.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val normOverridesFlow = remember(reportPreferences) { reportPreferences?.workingTimeNormOverridesFlow ?: flowOf(emptyMap()) }
    val normOverrides by normOverridesFlow.collectAsState(initial = emptyMap())
    val selectedMonth = (selectedPeriod as? SelectedPeriod.Month)?.yearMonth
    val selectedNormMinutes = selectedMonth?.let { WorkingTimeNorm.resolveMinutes(it, normOverrides[it]) }
    val selectedNormIsCustom = selectedMonth?.let(normOverrides::containsKey) == true
    var normEditMonth by remember { mutableStateOf<YearMonth?>(null) }
    var normHoursDraft by remember { mutableStateOf("") }
    var normMinutesDraft by remember { mutableStateOf("") }
    var showNormError by remember { mutableStateOf(false) }
    fun openNormEditor(month: YearMonth) {
        val minutes = WorkingTimeNorm.resolveMinutes(month, normOverrides[month])
        normEditMonth = month
        normHoursDraft = (minutes / 60).toString()
        normMinutesDraft = (minutes % 60).toString()
        showNormError = false
    }
    val draftNormMinutes = normEditMonth?.let {
        WorkingTimeNorm.minutesFromFields(it, normHoursDraft.toIntOrNull(), normMinutesDraft.toIntOrNull())
    }
    val periodDuties = when (val p = statisticsState.period) {
        is SelectedPeriod.Month -> statisticsState.duties.filter { YearMonth.from(it.date) == p.yearMonth }
        is SelectedPeriod.Year -> statisticsState.duties.filter { it.date.year == p.year }
        is SelectedPeriod.AllTime -> statisticsState.duties
        null -> emptyList()
    }
    val periodFare = if (distanceEnabled && amountsEnabled && !statisticsState.isLoading && statisticsState.period == selectedPeriod) KilometerAmounts.forDuties(periodDuties, rateGrosz) else null
    val monthShareContent = (selectedPeriod as? SelectedPeriod.Month)
        ?.takeIf { statisticsState.period == it && !statisticsState.isLoading }
        ?.let { period ->
            monthShareCardContent(
                month = period.yearMonth,
                statistics = stats,
                distanceEnabled = distanceEnabled
            )
        }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val amberAccent = if (isDark) PantographAmber else PantographAmberDark
    val overtimeLegendColor = RailLogTheme.extendedColors.chartOvertime
    var showKilometers by remember { mutableStateOf(false) }
    LaunchedEffect(distanceEnabled, selectedPeriod) {
        if (!distanceEnabled) {
            showKilometers = false
            if (selectedPeriod is SelectedPeriod.Year) viewModel.selectAllTime()
        }
    }

    val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl"))
    val currentYm = YearMonth.now()
    val prevYm = currentYm.minusMonths(1)

    val periodTitle = when (val p = selectedPeriod) {
        is SelectedPeriod.Month -> p.yearMonth.format(monthFormatter).replaceFirstChar { it.uppercase() }
        is SelectedPeriod.AllTime -> "Cała historia (Wszystko)"
        is SelectedPeriod.Year -> "Rok ${p.year}"
    }
    val chartEndMonth = when (val period = selectedPeriod) {
        is SelectedPeriod.Month -> period.yearMonth
        is SelectedPeriod.Year -> YearMonth.of(period.year, 12)
        else -> currentYm
    }
    val monthStats = stats.monthlyHistory.associateBy { it.yearMonth }
    val monthlyBars = (0 until 12).map { index ->
        val month = chartEndMonth.minusMonths((11 - index).toLong())
        val stat = monthStats[month.toString()]
        BarEntry(
            label = month.format(DateTimeFormatter.ofPattern("LLL", Locale.forLanguageTag("pl-PL")))
                .replace(".", "").take(3).replaceFirstChar { it.uppercase() },
            value = if (showKilometers) (stat?.kilometers ?: 0.0).toFloat() else (stat?.workedMinutes ?: 0) / 60f,
            overtimeValue = if (showKilometers) 0f else (stat?.overtimeMinutes ?: 0) / 60f
        )
    }
    val weekdayLabels = listOf("Pn", "Wt", "Śr", "Cz", "Pt", "So", "Nd")
    val weekdayBars = weekdayLabels.mapIndexed { index, label ->
        BarEntry(label = label, value = stats.weekdayDistribution.getOrElse(index) { 0 }.toFloat())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Statystyki Pracy",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                actions = {
                    if (selectedPeriod is SelectedPeriod.Month) {
                        ShareCardActionButton(
                            content = monthShareContent,
                            contentDescription = "Udostępnij miesiąc",
                            enabled = monthShareContent != null,
                            label = "Udostępnij miesiąc"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("statistics-list")
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val newestDutyYear = stats.monthlyHistory
                .mapNotNull { it.yearMonth.take(4).toIntOrNull() }
                .maxOrNull()
            if (newestDutyYear != null) {
                item {
                    TechnicalCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateToYearReview)
                            .testTag("open-year-review")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("ROK NA TORACH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Podsumuj $newestDutyYear", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = "Otwórz rok na torach")
                        }
                    }
                }
            }
            // Month Selector Banner
            item {
                Spacer(modifier = Modifier.height(4.dp))
                TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = viewModel::selectPreviousMonth) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = if (selectedPeriod is SelectedPeriod.Year) "Poprzedni rok" else "Poprzedni miesiąc",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "WYBRANY OKRES",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = periodTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(onClick = viewModel::selectNextMonth) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = if (selectedPeriod is SelectedPeriod.Year) "Następny rok" else "Następny miesiąc",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick period chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                val isCur = selectedPeriod is SelectedPeriod.Month && (selectedPeriod as SelectedPeriod.Month).yearMonth == currentYm
                                FilterChip(
                                    selected = isCur,
                                    onClick = viewModel::selectCurrentMonth,
                                    label = { Text("Bieżący miesiąc") },
                                    colors = customChipColors()
                                )
                            }
                            item {
                                val isPrev = selectedPeriod is SelectedPeriod.Month && (selectedPeriod as SelectedPeriod.Month).yearMonth == prevYm
                                FilterChip(
                                    selected = isPrev,
                                    onClick = viewModel::selectPreviousMonth,
                                    label = { Text("Poprzedni miesiąc") },
                                    colors = customChipColors()
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedPeriod is SelectedPeriod.AllTime,
                                    onClick = viewModel::selectAllTime,
                                    label = { Text("Wszystko") },
                                    colors = customChipColors()
                                )
                            }
                            if (distanceEnabled) item {
                                FilterChip(
                                    selected = selectedPeriod is SelectedPeriod.Year,
                                    onClick = viewModel::selectCurrentYear,
                                    label = { Text("Bieżący rok") },
                                    colors = customChipColors()
                                )
                            }
                        }
                    }
                }
            }

            if (selectedPeriod is SelectedPeriod.Month && reportRepository != null && reportPreferences != null) {
                item {
                    MonthlyReportExportButton(
                        repository = reportRepository,
                        preferences = reportPreferences,
                        month = (selectedPeriod as SelectedPeriod.Month).yearMonth,
                        distanceEnabled = distanceEnabled,
                        amountsEnabled = amountsEnabled,
                        rateGrosz = rateGrosz,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Zachowaj podsumowanie importowanego planu również w pustym miesiącu.
            planStats?.let { plan ->
                item {
                    FormSectionHeader(title = "PLAN SŁUŻB")
                    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Plan: ${DutyTimeCalculator.formatDuration(plan.plannedMinutes)}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                            Text("Norma miesiąca: ${formatNormMinutes(selectedNormMinutes ?: plan.normHours * 60)} · ${if (selectedNormIsCustom) "Własna" else "Automatyczna"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Zapisane: ${DutyTimeCalculator.formatDuration(plan.savedMinutes)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (statisticsState.isLoading || statisticsState.period != selectedPeriod) {
                item {
                    Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (stats.totalDuties == 0) {
                if (selectedMonth != null && selectedNormMinutes != null) {
                    item {
                        MonthlyWorkingNormCard(
                            month = selectedMonth,
                            normMinutes = selectedNormMinutes,
                            isCustom = selectedNormIsCustom,
                            workedMinutes = 0,
                            showProgress = false,
                            onEdit = { openNormEditor(selectedMonth) }
                        )
                    }
                }
                item {
                    EmptyState(
                        illustration = { RailsIllustration(Modifier.width(100.dp).height(72.dp)) },
                        title = "Brak danych w tym okresie",
                        message = "Zapisane służby pojawią się tutaj.",
                        primaryAction = if (selectedPeriod is SelectedPeriod.AllTime) {
                            EmptyStateAction("Bieżący miesiąc", viewModel::selectCurrentMonth)
                        } else {
                            EmptyStateAction("Pokaż całą historię", viewModel::selectAllTime)
                        }
                    )
                }
            } else {
                item {
                    FormSectionHeader(title = "ZESTAWIENIE OKRESU")
                    val (workedValue, workedUnit) = cockpitHoursMinutes(stats.totalWorkedMinutes)
                    val (overtimeValue, overtimeUnit) = cockpitHoursMinutes(stats.totalOvertimeMinutes)
                    val (averageValue, averageUnit) = cockpitHoursMinutes(stats.averageDutyMinutes)
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                CockpitNumber(workedValue, workedUnit, "GODZINY PRACY", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                CockpitNumber("${stats.totalDuties}", if (stats.totalDuties == 1) "służba" else "służb", "SŁUŻBY", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                CockpitNumber(overtimeValue, overtimeUnit, "NADGODZINY", if (stats.totalOvertimeMinutes > 0) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                                CockpitNumber(averageValue, averageUnit, "ŚREDNIA DŁUGOŚĆ", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                            if (distanceEnabled) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(KmFormat.format(stats.totalKilometers), style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.primary)
                                        Text("KILOMETRY W OKRESIE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(KmFormat.format(stats.allTimeKilometers), style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.onSurface)
                                        Text("OGÓŁEM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (stats.legsWithoutDistance > 0) Text("${stats.legsWithoutDistance} odcinków bez km", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (periodFare != null && periodFare.countedLegs > 0) Text("Kwota w okresie: ${KilometerAmounts.format(periodFare.grosze)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (selectedMonth != null && selectedNormMinutes != null) {
                    item {
                        MonthlyWorkingNormCard(
                            month = selectedMonth,
                            normMinutes = selectedNormMinutes,
                            isCustom = selectedNormIsCustom,
                            workedMinutes = stats.totalWorkedMinutes,
                            showProgress = selectedNormMinutes > 0,
                            onEdit = { openNormEditor(selectedMonth) }
                        )
                    }
                }

                item {
                    FormSectionHeader(title = if (showKilometers) "KILOMETRY · 12 MIESIĘCY" else "GODZINY I NADGODZINY · 12 MIESIĘCY")
                    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (distanceEnabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = !showKilometers, onClick = { showKilometers = false }, label = { Text("Godziny") }, colors = customChipColors())
                                FilterChip(selected = showKilometers, onClick = { showKilometers = true }, label = { Text("Kilometry") }, colors = customChipColors())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (showKilometers) Text("■ Kilometry (km)", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall) else {
                                Text("■ Czas pracy", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                Text("■ Nadgodziny (wliczone)", color = overtimeLegendColor, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            BarChart(monthlyBars, modifier = Modifier.fillMaxWidth().height(190.dp), unit = if (showKilometers) "km" else "h", accessibilityLabel = if (showKilometers) "Kilometry w miesiącu" else "Godziny i nadgodziny w miesiącu")
                        }
                    }
                }

                item {
                    FormSectionHeader(title = "SŁUŻBY WEDŁUG DNIA TYGODNIA")
                    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                        BarChart(weekdayBars, modifier = Modifier.fillMaxWidth().height(180.dp).padding(12.dp))
                    }
                }

                if (stats.seriesRanking.isNotEmpty()) {
                    item {
                        FormSectionHeader(title = "UDZIAŁ SERII POJAZDÓW W OKRESIE")
                        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                stats.seriesRanking.forEach { SeriesProgressRow(item = it) }
                            }
                        }
                    }
                }

                if (stats.topRoutes.isNotEmpty()) {
                    item {
                        FormSectionHeader(title = "NAJCZĘSTSZE TRASY W OKRESIE")
                        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                stats.topRoutes.forEachIndexed { index, route ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${index + 1}. ${route.route}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                        Text("${route.count} razy" + if (distanceEnabled) " • ${KmFormat.format(route.kilometers)}" else "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                if (stats.monthlyHistory.isNotEmpty()) {
                    item {
                        FormSectionHeader(title = "HISTORIA ZESTAWIEŃ MIESIĘCZNYCH")
                        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                stats.monthlyHistory.forEach { m ->
                                    val ot = cockpitHoursMinutes(m.overtimeMinutes).let { (value, unit) -> "$value${unit?.let { " $it" } ?: ""}" }
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            runCatching { viewModel.selectMonth(YearMonth.parse(m.yearMonth)) }
                                        }
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(m.displayMonth, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                                            Text("${m.dutiesCount} służb" + (if (m.overtimeMinutes > 0) " • +$ot" else "") + (if (distanceEnabled && m.kilometers > 0) " • ${KmFormat.format(m.kilometers)}" else ""), style = MaterialTheme.typography.labelMedium, color = if (m.overtimeMinutes > 0) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
    val editingMonth = normEditMonth
    if (editingMonth != null) {
        val monthLabel = editingMonth.atDay(1)
            .format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl")))
            .replaceFirstChar { it.uppercase() }
        val existingCustom = normOverrides.containsKey(editingMonth)
        AlertDialog(
            onDismissRequest = { normEditMonth = null },
            title = { Text("Norma czasu pracy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(monthLabel)
                    OutlinedTextField(
                        value = normHoursDraft,
                        onValueChange = { value -> normHoursDraft = value; showNormError = false },
                        label = { Text("Godziny") },
                        suffix = { Text("h") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("working-norm-hours")
                    )
                    OutlinedTextField(
                        value = normMinutesDraft,
                        onValueChange = { value -> normMinutesDraft = value; showNormError = false },
                        label = { Text("Minuty") },
                        suffix = { Text("min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("working-norm-minutes")
                    )
                    if (showNormError) Text(
                        "Minuty muszą wynosić 0–59, a norma nie może przekraczać długości miesiąca.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = draftNormMinutes
                    if (value == null) showNormError = true else {
                        reportPreferences?.setCustomWorkingTimeNormMinutes(editingMonth, value)
                        onWorkingNormChanged()
                        normEditMonth = null
                    }
                }) { Text("Zapisz") }
            },
            dismissButton = {
                Row {
                    if (existingCustom) TextButton(onClick = {
                        reportPreferences?.restoreDefaultWorkingTimeNorm(editingMonth)
                        onWorkingNormChanged()
                        normEditMonth = null
                    }) { Text("Przywróć domyślną") }
                    TextButton(onClick = { normEditMonth = null }) { Text("Anuluj") }
                }
            }
        )
    }
}

/** Minuty → para (wartość, jednostka) dla liczb kokpitowych: „8h"+"30m", „8h", „45"+"min", „0"+"min". */
private fun cockpitHoursMinutes(minutes: Int?): Pair<String, String?> = when {
    minutes == null -> "—" to null
    minutes <= 0 -> "0" to "min"
    minutes / 60 > 0 && minutes % 60 > 0 -> "${minutes / 60}h" to "${minutes % 60}m"
    minutes / 60 > 0 -> "${minutes / 60}h" to null
    else -> "$minutes" to "min"
}

private fun formatNormMinutes(minutes: Int): String =
    if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60} min"

@Composable
private fun MonthlyWorkingNormCard(
    month: YearMonth,
    normMinutes: Int,
    isCustom: Boolean,
    workedMinutes: Int,
    showProgress: Boolean,
    onEdit: () -> Unit
) {
    FormSectionHeader(title = "CZAS PRACY WOBEC NORMY")
    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (showProgress && normMinutes > 0) {
                val (workedValue, workedUnit) = cockpitHoursMinutes(workedMinutes)
                RingGauge(
                    progress = workedMinutes / normMinutes.toFloat(),
                    centerText = "$workedValue${workedUnit?.let { " $it" } ?: ""}",
                    label = "PRACA",
                    modifier = Modifier.width(160.dp)
                )
            } else {
                Text("Przepracowano: ${formatNormMinutes(workedMinutes)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Norma czasu pracy: ${formatNormMinutes(normMinutes)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Źródło: ${if (isCustom) "Własna" else "Automatyczna"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onEdit, modifier = Modifier.testTag("edit-working-norm")) { Text("Edytuj normę") }
            }
        }
    }
}

@Composable
private fun SeriesProgressRow(item: SeriesStatItem) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.series,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            val percent = (item.percentage * 100).toInt()
            Text(
                text = "${item.count} służb ($percent%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        // Cienki pasek udziału — wzór MonthPaceBar z Dashboardu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(item.percentage.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun customChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    selectedLabelColor = MaterialTheme.colorScheme.primary,
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
