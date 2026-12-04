package pl.raillog.app.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.SignalGreen
import pl.raillog.app.core.designsystem.component.BentoCard
import pl.raillog.app.core.designsystem.component.HeroCard
import pl.raillog.app.core.designsystem.component.CockpitNumber
import pl.raillog.app.core.designsystem.component.FormSectionHeader
import pl.raillog.app.core.designsystem.component.QuickChip
import pl.raillog.app.core.designsystem.component.RailLogHeroButton
import pl.raillog.app.core.designsystem.component.StatusBadge
import pl.raillog.app.core.designsystem.component.TechnicalCard
import pl.raillog.app.core.designsystem.component.AnimatedCounter
import pl.raillog.app.core.designsystem.component.EmptyState
import pl.raillog.app.core.designsystem.component.EmptyStateAction
import pl.raillog.app.core.designsystem.component.SkeletonCard
import pl.raillog.app.core.designsystem.component.pressScale
import pl.raillog.app.core.designsystem.component.charts.RingGauge
import pl.raillog.app.core.designsystem.component.charts.Sparkline
import pl.raillog.app.core.designsystem.component.illustrations.RailsIllustration
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.R
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.distance.KilometerAmounts
import pl.raillog.app.presentation.yearreview.yearReviewBannerYear
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToNewDuty: (String?) -> Unit,
    onNavigateToDutyDetail: (Long) -> Unit,
    onSaveFromPlan: (Long) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    distanceEnabled: Boolean = false,
    amountsEnabled: Boolean = false,
    rateGrosz: Long = 45,
    normMinutes: Int? = null,
    hiddenYearReview: Int? = null,
    onNavigateToYearReview: ((Int) -> Unit)? = null,
    onDismissYearReviewBanner: (Int) -> Unit = {},
    today: LocalDate = LocalDate.now()
) {
    val nextPlanned by viewModel.nextPlanned.collectAsState()
    val latestDuty by viewModel.latestDuty.collectAsState()
    val dashboardState by viewModel.dashboardState.collectAsState()
    val recentVehicles by viewModel.recentVehicles.collectAsState()
    val statistics = dashboardState.statistics
    val duties = dashboardState.duties
    val isLoading = dashboardState.isLoading

    val yearReviewYear = yearReviewBannerYear(today)?.takeIf { year ->
        year != hiddenYearReview && duties.any { it.date.year == year }
    }
    val polishDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("pl"))
    val formattedToday = today.format(polishDateFormatter).replaceFirstChar { it.uppercase() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Kafel „DZIŚ" — identyfikacja + status dnia
        item {
            Spacer(modifier = Modifier.height(4.dp))
            TodayBentoCard(
                formattedToday = formattedToday,
                hasDutyToday = duties.any { it.date == today },
                workedMinutes = statistics.currentMonthWorkedMinutes,
                normMinutes = normMinutes ?: viewModel.currentMonthNormHours * 60,
                nextPlanned = nextPlanned,
                onSaveFromPlan = { nextPlanned?.let { onSaveFromPlan(it.id) } }
            )
        }

        if (yearReviewYear != null && onNavigateToYearReview != null) {
            item {
                YearReviewBanner(
                    year = yearReviewYear,
                    onOpen = { onNavigateToYearReview(yearReviewYear) },
                    onDismiss = { onDismissYearReviewBanner(yearReviewYear) }
                )
            }
        }


        // Bento KPI — asymetryczny wiersz liczb kokpitowych
        if (isLoading || duties.isNotEmpty()) item {
            if (isLoading) SkeletonCard(Modifier.fillMaxWidth(), lines = 3)
            else DashboardKpiRow(statistics.currentMonthDuties, statistics.currentMonthOvertimeMinutes,
                viewModel.sixMonthWorkedMinutes(statistics), dashboardState.currentMonthKilometers, distanceEnabled,
                amountsEnabled, rateGrosz, dashboardState.duties.filter { java.time.YearMonth.from(it.date) == java.time.YearMonth.now() })
        }

        // Primary Hero CTA
        if (isLoading || duties.isNotEmpty()) item {
            RailLogHeroButton(
                text = "NOWA SŁUŻBA",
                onClick = { onNavigateToNewDuty(null) },
                icon = Icons.Default.Add,
                modifier = Modifier.pressScale()
            )
        }

        // Quick Vehicle Shortcuts
        if (recentVehicles.isNotEmpty()) {
            item {
                Column {
                    FormSectionHeader(title = "OSTATNIO PROWADZONE POJAZDY")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentVehicles) { vehicle ->
                            QuickChip(
                                text = vehicle,
                                leadingIcon = Icons.Default.Train,
                                onClick = { onNavigateToNewDuty(vehicle) }
                            )
                        }
                    }
                }
            }
        }

        // Latest Duty Card or high priority empty actions
        item {
            if (!isLoading && duties.isEmpty()) {
                DashboardEmptyState(onStartClick = { onNavigateToNewDuty(null) }, onSettingsClick = onNavigateToSettings)
            } else {
            FormSectionHeader(title = "OSTATNIA ZAREJESTROWANA SŁUŻBA")
            if (isLoading) SkeletonCard(Modifier.fillMaxWidth(), lines = 3)
            else if (latestDuty != null) {
                LatestDutyCard(
                    duty = latestDuty!!,
                    onClick = { onNavigateToDutyDetail(latestDuty!!.id) }
                )
            }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun YearReviewBanner(year: Int, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Twój rok $year na torach", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Otwórz roczne podsumowanie", style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Ukryj podsumowanie roku $year")
            }
        }
    }
}

@Composable
private fun TodayBentoCard(
    formattedToday: String,
    hasDutyToday: Boolean,
    workedMinutes: Int,
    normMinutes: Int,
    nextPlanned: PlannedDuty?,
    onSaveFromPlan: () -> Unit
) {
    HeroCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp).clipToBounds()) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = "Zielony semafor RailLog",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.4f, scaleY = 1.4f)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text("DZIŚ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = "RAILLOG",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "DZIENNIK SŁUŻB MASZYNISTY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedToday,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (hasDutyToday) {
                    StatusBadge(text = "SŁUŻBA DZISIAJ", color = RailLogTheme.extendedColors.success)
                } else {
                    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
                    StatusBadge(
                        text = "DZIEŃ BEZ SŁUŻBY",
                        color = neutral,
                        backgroundColor = neutral.copy(alpha = 0.12f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("GODZINY W MIESIĄCU", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedCounter(value = workedMinutes / 60, suffix = " h ${workedMinutes % 60} min", textStyle = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(10.dp))
                    if (normMinutes > 0) RingGauge(workedMinutes / normMinutes.toFloat(),
                        "${(workedMinutes / normMinutes.toFloat() * 100).toInt().coerceAtMost(999)}%", "norma", Modifier.size(72.dp))
                }
                Text("${formatWorkMinutes(workedMinutes)} / norma ${formatWorkMinutes(normMinutes)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (nextPlanned != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("NAJBLIŻSZA SŁUŻBA: ${nextPlanned.displayName} · ${nextPlanned.timeRange()}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RailLogHeroButton("ZAPISZ Z PLANU", onSaveFromPlan, Modifier.fillMaxWidth().pressScale())
                }
            }
        }
    }
}

private fun formatWorkMinutes(minutes: Int): String {
    val hours = minutes / 60
    val remainder = minutes % 60
    return if (remainder == 0) "$hours h" else "$hours h ${remainder.toString().padStart(2, '0')} min"
}

@Composable
private fun DashboardKpiRow(
    currentMonthDuties: Int,
    currentMonthOvertimeMinutes: Int,
    monthlyMinutes: List<Float>,
    currentMonthKilometers: Double,
    distanceEnabled: Boolean,
    amountsEnabled: Boolean,
    rateGrosz: Long,
    currentMonthDutiesList: List<pl.raillog.app.domain.model.Duty>
) {
    val amberAccent = RailLogTheme.extendedColors.chartOvertime
    val (overtimeValue, overtimeUnit) = cockpitHoursMinutes(currentMonthOvertimeMinutes)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BentoCard(modifier = Modifier.weight(1f)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("$currentMonthDuties", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                Text("SŁUŻBY W MIESIĄCU", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (distanceEnabled) BentoCard(modifier = Modifier.weight(1f)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                AnimatedCounter(value = KmFormat.format(currentMonthKilometers), textStyle = MaterialTheme.typography.titleLarge)
                Text("KILOMETRY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val fare = KilometerAmounts.forDuties(currentMonthDutiesList, rateGrosz)
                if (amountsEnabled && fare.countedLegs > 0) Text(KilometerAmounts.format(fare.grosze), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        BentoCard(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.padding(16.dp)) {
                CockpitNumberMedium(
                    value = overtimeValue,
                    unit = overtimeUnit,
                    label = "NADGODZINY MIESIĄCA",
                    accentColor = if (currentMonthOvertimeMinutes > 0) {
                        amberAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("OSTATNIE 6 MIESIĘCY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Sparkline(monthlyMinutes)
        }
    }
}

/** Cienki pasek „tempa miesiąca": wypełnienie = dzień miesiąca / liczba dni miesiąca. */
@Composable
private fun MonthPaceBar(monthFraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(monthFraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

/**
 * Mini-wariant [CockpitNumber] na displayMedium (34 sp, mono ze skali typografii) —
 * do ciaśniejszych kafli bento (nadgodziny, czas ostatniej służby).
 */
@Composable
private fun CockpitNumberMedium(
    value: String,
    unit: String? = null,
    label: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = accentColor,
                modifier = Modifier.alignByBaseline()
            )
            if (unit != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
private fun LatestDutyCard(
    duty: Duty,
    onClick: () -> Unit
) {
    val amberAccent = RailLogTheme.extendedColors.chartOvertime
    val polishDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("pl"))
    val formattedDate = duty.date.format(polishDateFormatter)

    val hasOvertime = duty.overtimeMinutes > 0 || duty.isWholeDutyOvertime
    val durationMinutes = duty.calculatedDurationMinutes
        ?: duty.dutyDurationMinutes.takeIf { it > 0 }
    val (durationValue, durationUnit) = cockpitHoursMinutes(durationMinutes)

    TechnicalCard(
        accentColor = if (hasOvertime) RailLogTheme.extendedColors.chartOvertime else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Lewa kolumna — treść służby
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listOfNotNull(formattedDate, duty.displayDutyCode).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = duty.displayRouteWithPassengers,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (duty.displayVehiclesSummary != "—") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Train,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${if (duty.vehicleTypes.size > 1) "Pojazdy" else "Pojazd"}: ${duty.displayVehiclesSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    if (duty.displayTrains != "—") {
                        Text(
                            text = "Pociąg: ${duty.displayTrains}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    if (!duty.notes.isNullOrBlank()) {
                        Text(
                            text = "\"${duty.notes}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                // Prawa kolumna — wyeksponowany czas trwania
                Column(horizontalAlignment = Alignment.End) {
                    CockpitNumberMedium(
                        value = durationValue,
                        unit = durationUnit,
                        accentColor = if (hasOvertime) amberAccent else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "CZAS SŁUŻBY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!duty.startTime.isNullOrBlank() && !duty.endTime.isNullOrBlank()) {
                        Text(
                            text = "${duty.startTime} - ${duty.endTime}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paszport służby",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DashboardEmptyState(onStartClick: () -> Unit, onSettingsClick: () -> Unit) {
    TechnicalCard(modifier = Modifier.fillMaxWidth()) {
        EmptyState(
            illustration = {
            RailsIllustration(Modifier.size(width = 100.dp, height = 72.dp))
            },
            title = "Brak zarejestrowanych służb",
            message = "Twój dziennik jest gotowy do drogi.",
            primaryAction = EmptyStateAction("Zapisz pierwszą służbę", onStartClick),
            secondaryAction = EmptyStateAction("Wczytaj plan .ics", onSettingsClick)
        )
    }
}

@Composable
private fun PlannedDutyCard(
    planned: PlannedDuty,
    onSaveFromPlan: () -> Unit
) {
    val today = LocalDate.now()
    val dayLabel = when (planned.date) {
        today -> "Dzisiaj"
        today.plusDays(1) -> "Jutro"
        else -> planned.date.format(DateTimeFormatter.ofPattern("EEEE dd.MM", Locale("pl")))
            .replaceFirstChar { it.uppercase() }
    }
    Column {
        FormSectionHeader(title = "NAJBLIŻSZA SŁUŻBA Z PLANU")
        TechnicalCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "$dayLabel · ${planned.displayName} · ${planned.timeRange()} (${planned.displayDuration})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                RailLogHeroButton(
                    text = "ZAPISZ Z PLANU",
                    onClick = onSaveFromPlan
                )
            }
        }
    }
}
