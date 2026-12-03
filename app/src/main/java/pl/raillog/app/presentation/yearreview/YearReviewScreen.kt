package pl.raillog.app.presentation.yearreview

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.component.AnimatedCounter
import pl.raillog.app.core.designsystem.contentWidth
import pl.raillog.app.core.share.ShareCardActionButton
import pl.raillog.app.core.share.yearShareCardContent
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.insights.YearInReview
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun YearReviewScreen(
    viewModel: YearReviewViewModel,
    distanceEnabled: Boolean,
    onNavigateBack: () -> Unit,
    initialPage: Int = 0
) {
    val state by viewModel.uiState.collectAsState()
    YearReviewContent(
        state = state,
        distanceEnabled = distanceEnabled,
        onSelectYear = viewModel::selectYear,
        onNavigateBack = onNavigateBack,
        initialPage = initialPage
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun YearReviewContent(
    state: YearReviewUiState,
    distanceEnabled: Boolean,
    onSelectYear: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    initialPage: Int = 0
) {
    val availableYears = state.availableYears
    val selectedYear = state.selectedYear
    val review = state.review
    val showDistanceCard = distanceEnabled && review?.kilometers != null
    val pageCount = if (showDistanceCard) 7 else 6
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    var hasAppliedInitialPage by remember { mutableStateOf(false) }
    LaunchedEffect(selectedYear, pageCount, initialPage) {
        if (selectedYear != null) {
            val page = if (hasAppliedInitialPage) {
                0
            } else {
                initialPage.coerceIn(0, pageCount - 1)
            }
            pagerState.scrollToPage(page)
            hasAppliedInitialPage = true
        }
    }
    val hasTimeData = state.duties.any { duty ->
        duty.date.year == selectedYear &&
            (duty.calculatedDurationMinutes != null || duty.dutyDurationMinutes > 0)
    }
    val shareContent = review?.let { currentReview ->
        val year = selectedYear ?: currentReview.year
        yearShareCardContent(
            year = year,
            page = pagerState.currentPage,
            review = currentReview,
            distanceEnabled = distanceEnabled
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rok na torach") },
                actions = {
                    ShareCardActionButton(
                        content = shareContent,
                        contentDescription = "Udostępnij kartę roku",
                        enabled = shareContent != null,
                        label = "Udostępnij"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.isLoading) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.weight(1f))
            } else if (availableYears.isEmpty()) {
                EmptyYearReview(modifier = Modifier.weight(1f))
            } else {
                YearSelector(
                    years = availableYears,
                    selectedYear = selectedYear ?: availableYears.first(),
                    onSelectYear = onSelectYear
                )
                Spacer(Modifier.height(12.dp))
                ReviewProgress(
                    currentPage = pagerState.currentPage,
                    pageCount = pageCount
                )
                Spacer(Modifier.height(12.dp))
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("year-review-pager"),
                    key = { page -> "${selectedYear}_$page" }
                ) { page ->
                    YearReviewCard(
                        year = selectedYear ?: availableYears.first(),
                        review = review,
                        page = page,
                        hasDistanceCard = showDistanceCard,
                        hasTimeData = hasTimeData,
                        onTapPrevious = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        onTapNext = {
                            if (pagerState.currentPage < pageCount - 1) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(12.dp))
                PagerControls(
                    currentPage = pagerState.currentPage,
                    pageCount = pageCount,
                    onPrevious = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    onNext = {
                        if (pagerState.currentPage < pageCount - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun YearSelector(
    years: List<Int>,
    selectedYear: Int,
    onSelectYear: (Int) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .contentWidth()
            .testTag("year-review-year-selector"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(years) { year ->
            FilterChip(
                selected = year == selectedYear,
                onClick = { onSelectYear(year) },
                label = { Text(year.toString()) },
                modifier = Modifier.semantics {
                    contentDescription = "Rok $year${if (year == selectedYear) ", wybrany" else ""}"
                }
            )
        }
    }
}

@Composable
private fun ReviewProgress(currentPage: Int, pageCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .contentWidth()
            .semantics { contentDescription = "Karta ${currentPage + 1} z $pageCount" },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(pageCount) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (index <= currentPage) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

@Composable
private fun PagerControls(
    currentPage: Int,
    pageCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().contentWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = currentPage > 0,
            modifier = Modifier.size(56.dp).semantics { contentDescription = "Poprzednia karta" }
        ) {
            Icon(Icons.Default.ChevronLeft, contentDescription = null)
        }
        Text(
            text = "${currentPage + 1} / $pageCount",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(
            onClick = onNext,
            enabled = currentPage < pageCount - 1,
            modifier = Modifier.size(56.dp).semantics { contentDescription = "Następna karta" }
        ) {
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun YearReviewCard(
    year: Int,
    review: YearInReview?,
    page: Int,
    hasDistanceCard: Boolean,
    hasTimeData: Boolean,
    onTapPrevious: () -> Unit,
    onTapNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = RailLogTheme.extendedColors
    Surface(
        modifier = modifier
            .contentWidth()
            .padding(bottom = 2.dp)
            .pointerInput(page) {
                detectTapGestures { tap ->
                    if (tap.x < size.width / 2f) onTapPrevious() else onTapNext()
                }
            },
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(extended.heroGradientStart, extended.heroGradientEnd)))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            when (page) {
                0 -> IntroCard(year)
                1 -> DutyHoursCard(review, hasTimeData)
                2 -> OvertimeNightsCard(review)
                3 -> CollectionCard(review)
                4 -> RecordsCard(review)
                5 -> if (hasDistanceCard) DistanceCard(review) else FinalCard(year, review, hasTimeData)
                else -> FinalCard(year, review, hasTimeData)
            }
        }
    }
}

@Composable
private fun IntroCard(year: Int) {
    Text(
        text = "Twój rok $year na torach",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = "Zobacz, jak wyglądał Twój kolejowy rok.",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun DutyHoursCard(review: YearInReview?, hasTimeData: Boolean) {
    ReviewHeading("W służbie")
    ReviewCountMetric(review?.dutyCount ?: 0, "ZAPISANE SŁUŻBY")
    Spacer(Modifier.height(20.dp))
    ReviewDurationMetric(
        minutes = review?.workedMinutes?.takeIf { hasTimeData },
        label = "CZAS PRACY"
    )
}

@Composable
private fun OvertimeNightsCard(review: YearInReview?) {
    ReviewHeading("Dodatkowy czas i noce")
    ReviewDurationMetric(minutes = review?.overtimeMinutes, label = "NADGODZINY")
    Spacer(Modifier.height(20.dp))
    ReviewCountMetric(review?.nightCount ?: 0, "SŁUŻBY NOCNE")
}

@Composable
private fun CollectionCard(review: YearInReview?) {
    ReviewHeading("Pojazdy i trasy")
    ReviewFact("Najczęstsza seria", review?.mostFrequentSeries ?: "Brak danych")
    ReviewFact("Unikalne pojazdy", review?.uniqueVehicleCount?.toString() ?: "Brak danych")
    ReviewFact("Odwiedzone stacje", review?.uniqueStationCount?.toString() ?: "Brak danych")
    ReviewFact("Najczęstsza trasa", review?.mostFrequentRoute ?: "Brak danych")
}

@Composable
private fun RecordsCard(review: YearInReview?) {
    ReviewHeading("Twoje rekordy")
    ReviewFact("Najdłuższa służba", review?.longestDutyMinutes?.hoursAndMinutes() ?: "Brak danych")
    ReviewFact("Najwcześniejszy start", review?.earliestStart?.formatTime() ?: "Brak danych")
    ReviewFact("Kolejne dni ze służbą", review?.longestDutyDayStreak?.toString() ?: "Brak danych")
}

@Composable
private fun DistanceCard(review: YearInReview?) {
    ReviewHeading("Dystans roku")
    review?.kilometers?.let { kilometers ->
        AnimatedCounter(
            value = KmFormat.format(kilometers).removeSuffix(" km"),
            suffix = " km",
            textStyle = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary
        )
    } ?: ReviewFact("Dystans", "Brak danych")
    Spacer(Modifier.height(20.dp))
    val longest = review?.longestLeg
    ReviewFact(
        label = "Najdłuższy odcinek",
        value = longest?.let {
            "${it.startStation} → ${it.endStation} · ${KmFormat.format(it.kilometers)}"
        } ?: "Brak danych"
    )
}

@Composable
private fun FinalCard(year: Int, review: YearInReview?, hasTimeData: Boolean) {
    ReviewHeading("Dziękuję za ten rok")
    Text(
        text = "$year za Tobą",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(14.dp))
    ReviewFact("Służby", review?.dutyCount?.toString() ?: "0")
    ReviewFact(
        "Czas pracy",
        if (hasTimeData) review?.workedMinutes?.hoursAndMinutes() ?: "Brak danych" else "Brak danych"
    )
    ReviewFact("Nadgodziny", review?.overtimeMinutes?.hoursAndMinutes() ?: "Brak danych")
    ReviewFact("Noce", review?.nightCount?.toString() ?: "0")
}

@Composable
private fun EmptyYearReview(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().contentWidth().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Nie masz jeszcze zarejestrowanych służb", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Gdy zapiszesz pierwszą służbę, podsumowanie roku pojawi się tutaj.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReviewHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun ReviewCountMetric(value: Int, label: String) {
    AnimatedCounter(
        value = value,
        textStyle = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.primary
    )
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ReviewDurationMetric(minutes: Int?, label: String) {
    if (minutes == null) {
        Text(
            text = "Brak danych",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        val hours = minutes / 60
        val remainingMinutes = minutes % 60
        val suffix = when {
            hours > 0 && remainingMinutes > 0 -> " h $remainingMinutes min"
            hours > 0 -> " h"
            else -> " min"
        }
        val value = if (hours > 0) hours else remainingMinutes
        AnimatedCounter(
            value = value,
            suffix = suffix,
            textStyle = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ReviewFact(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun Int.hoursAndMinutes(): String {
    val hours = this / 60
    val minutes = this % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

private fun LocalTime.formatTime(): String = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT).format(this)

fun yearReviewBannerYear(date: LocalDate): Int? = when (date.monthValue) {
    12 -> date.year
    1 -> date.year - 1
    else -> null
}
