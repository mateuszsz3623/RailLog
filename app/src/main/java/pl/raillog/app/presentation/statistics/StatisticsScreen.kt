package pl.raillog.app.presentation.statistics

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import pl.raillog.app.domain.model.SeriesStatItem
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel
) {
    val statisticsState by viewModel.statisticsState.collectAsState()
    val stats = statisticsState.statistics
    val planStats by viewModel.planStats.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val amberAccent = if (isDark) PantographAmber else PantographAmberDark
    val overtimeLegendColor = RailLogTheme.extendedColors.chartOvertime

    val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl"))
    val currentYm = YearMonth.now()
    val prevYm = currentYm.minusMonths(1)

    val periodTitle = when (val p = selectedPeriod) {
        is SelectedPeriod.Month -> p.yearMonth.format(monthFormatter).replaceFirstChar { it.uppercase() }
        is SelectedPeriod.AllTime -> "Cała historia (Wszystko)"
    }
    val chartEndMonth = (selectedPeriod as? SelectedPeriod.Month)?.yearMonth ?: currentYm
    val monthStats = stats.monthlyHistory.associateBy { it.yearMonth }
    val monthlyBars = (0 until 12).map { index ->
        val month = chartEndMonth.minusMonths((11 - index).toLong())
        val stat = monthStats[month.toString()]
        BarEntry(
            label = month.format(DateTimeFormatter.ofPattern("LLL", Locale.forLanguageTag("pl-PL")))
                .replace(".", "").take(3).replaceFirstChar { it.uppercase() },
            value = (stat?.workedMinutes ?: 0) / 60f,
            overtimeValue = (stat?.overtimeMinutes ?: 0) / 60f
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
                )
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
                                    contentDescription = "Poprzedni miesiąc",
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
                                    contentDescription = "Następny miesiąc",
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
                        }
                    }
                }
            }

            // Zachowaj podsumowanie importowanego planu również w pustym miesiącu.
            planStats?.let { plan ->
                item {
                    FormSectionHeader(title = "PLAN SŁUŻB")
                    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Plan: ${DutyTimeCalculator.formatDuration(plan.plannedMinutes)}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                            Text("Wymiar (Kodeks pracy): ${plan.normHours} h", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        }
                    }
                }

                if (selectedPeriod is SelectedPeriod.Month) {
                    val month = (selectedPeriod as SelectedPeriod.Month).yearMonth
                    val normHours = WorkingTimeNorm.normHours(month)
                    item {
                        FormSectionHeader(title = "CZAS PRACY WOBEC NORMY")
                        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                val (workedValue, workedUnit) = cockpitHoursMinutes(stats.totalWorkedMinutes)
                                RingGauge(
                                    progress = if (normHours > 0) stats.totalWorkedMinutes / (normHours * 60f) else 0f,
                                    centerText = "$workedValue${workedUnit?.let { " $it" } ?: ""}",
                                    label = "PRACA",
                                    modifier = Modifier.width(160.dp)
                                )
                                Text("Norma czasu pracy: $normHours h", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    FormSectionHeader(title = "GODZINY I NADGODZINY · 12 MIESIĘCY")
                    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("■ Czas pracy", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                Text("■ Nadgodziny (wliczone)", color = overtimeLegendColor, style = MaterialTheme.typography.labelSmall)
                            }
                            BarChart(monthlyBars, modifier = Modifier.fillMaxWidth().height(190.dp))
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
                                        Text("${route.count} razy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
                                            Text("${m.dutiesCount} służb" + if (m.overtimeMinutes > 0) " • +$ot" else "", style = MaterialTheme.typography.labelMedium, color = if (m.overtimeMinutes > 0) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant)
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
}

/** Minuty → para (wartość, jednostka) dla liczb kokpitowych: „8h"+"30m", „8h", „45"+"min", „0"+"min". */
private fun cockpitHoursMinutes(minutes: Int?): Pair<String, String?> = when {
    minutes == null -> "—" to null
    minutes <= 0 -> "0" to "min"
    minutes / 60 > 0 && minutes % 60 > 0 -> "${minutes / 60}h" to "${minutes % 60}m"
    minutes / 60 > 0 -> "${minutes / 60}h" to null
    else -> "$minutes" to "min"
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
