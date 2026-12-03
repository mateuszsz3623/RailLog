package pl.raillog.app.core.share

import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.insights.YearInReview
import pl.raillog.app.domain.model.StatisticsData
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ShareCardFormat(
    val widthPx: Int,
    val heightPx: Int,
    val label: String
) {
    STORY(widthPx = 1080, heightPx = 1920, label = "Relacja"),
    SQUARE(widthPx = 1080, heightPx = 1080, label = "Kwadrat")
}

data class ShareCardMetric(
    val label: String,
    val value: String
)

/** Values are deliberately aggregate-only; this model has no duty identifiers or service details. */
data class ShareCardContent(
    val title: String,
    val period: String,
    val metrics: List<ShareCardMetric>
)

fun yearShareCardContent(
    year: Int,
    page: Int,
    review: YearInReview,
    distanceEnabled: Boolean
): ShareCardContent {
    val km = review.kilometers?.takeIf { distanceEnabled }
    val hasDistanceCard = km != null
    val actualPage = if (!hasDistanceCard && page == 5) 6 else page
    val metrics = when (actualPage) {
        0 -> buildList {
            add(ShareCardMetric("Służby", review.dutyCount.toString()))
            add(ShareCardMetric("Czas pracy", review.workedMinutes.toShareDuration()))
            add(ShareCardMetric("Nadgodziny", review.overtimeMinutes.toShareDuration()))
            review.mostFrequentSeries?.let { add(ShareCardMetric("Najczęstsza seria", it)) }
        }
        1 -> listOf(
            ShareCardMetric("Służby", review.dutyCount.toString()),
            ShareCardMetric("Czas pracy", review.workedMinutes.toShareDuration())
        )
        2 -> listOf(
            ShareCardMetric("Nadgodziny", review.overtimeMinutes.toShareDuration()),
            ShareCardMetric("Służby nocne", review.nightCount.toString())
        )
        3 -> buildList {
            review.mostFrequentSeries?.let { add(ShareCardMetric("Najczęstsza seria", it)) }
            add(ShareCardMetric("Unikalne pojazdy", review.uniqueVehicleCount.toString()))
            add(ShareCardMetric("Odwiedzone stacje", review.uniqueStationCount.toString()))
            review.mostFrequentRoute?.let { add(ShareCardMetric("Najczęstsza trasa", it)) }
        }
        4 -> buildList {
            review.longestDutyMinutes?.let {
                add(ShareCardMetric("Najdłuższa służba", it.toShareDuration()))
            }
            review.earliestStart?.let {
                add(ShareCardMetric("Najwcześniejszy start", it.toShareTime()))
            }
            add(ShareCardMetric("Kolejne dni ze służbą", review.longestDutyDayStreak.toString()))
        }
        5 -> buildList {
            km?.let { add(ShareCardMetric("Dystans roku", KmFormat.format(it))) }
            review.longestLeg?.let {
                add(ShareCardMetric("Najdłuższy odcinek", KmFormat.format(it.kilometers)))
            }
        }
        else -> buildList {
            add(ShareCardMetric("Służby", review.dutyCount.toString()))
            add(ShareCardMetric("Czas pracy", review.workedMinutes.toShareDuration()))
            add(ShareCardMetric("Nadgodziny", review.overtimeMinutes.toShareDuration()))
            add(ShareCardMetric("Służby nocne", review.nightCount.toString()))
            review.mostFrequentSeries?.let { add(ShareCardMetric("Najczęstsza seria", it)) }
        }
    }.toMutableList()
    if (actualPage != 5 && km != null) {
        metrics += ShareCardMetric("Dystans roku", KmFormat.format(km))
    }

    val title = when (actualPage) {
        0 -> "Twój rok na torach"
        1 -> "Służby i godziny"
        2 -> "Nadgodziny i noce"
        3 -> "Pojazdy i trasy"
        4 -> "Rekordy roku"
        5 -> "Dystans roku"
        else -> "Podsumowanie roku"
    }
    return ShareCardContent(title = title, period = year.toString(), metrics = metrics)
}

fun monthShareCardContent(
    month: YearMonth,
    statistics: StatisticsData,
    distanceEnabled: Boolean
): ShareCardContent {
    val metrics = buildList {
        add(ShareCardMetric("Służby", statistics.totalDuties.toString()))
        add(ShareCardMetric("Czas pracy", statistics.totalWorkedMinutes.toShareDuration()))
        add(ShareCardMetric("Nadgodziny", statistics.totalOvertimeMinutes.toShareDuration()))
        statistics.seriesRanking.firstOrNull()?.let {
            add(ShareCardMetric("Najczęstsza seria", it.series))
        }
        if (distanceEnabled && statistics.totalKilometers > 0.0) {
            add(ShareCardMetric("Dystans", KmFormat.format(statistics.totalKilometers)))
        }
    }
    val monthLabel = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl")))
        .replaceFirstChar { it.uppercase() }
    return ShareCardContent(
        title = "Podsumowanie miesiąca",
        period = monthLabel,
        metrics = metrics
    )
}

private fun Int.toShareDuration(): String {
    val safeMinutes = coerceAtLeast(0)
    val hours = safeMinutes / 60
    val minutes = safeMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

private fun LocalTime.toShareTime(): String =
    DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT).format(this)
