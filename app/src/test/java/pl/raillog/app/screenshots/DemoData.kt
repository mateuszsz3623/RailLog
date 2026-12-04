package pl.raillog.app.screenshots

import pl.raillog.app.core.database.entity.DutyEntity
import pl.raillog.app.core.util.DutyTimeCalculator
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate
import java.time.YearMonth

/** Deterministic, fictional duties used only by screenshot tests. */
object DemoData {
    private data class Route(
        val series: String,
        val vehicleNumber: String,
        val legs: List<DutyLeg>
    )

    private val routes = listOf(
        Route(
            "EU07", "055", listOf(
                DutyLeg("Warszawa Wschodnia", "Poznań Główny", "IC 4112", "EU07", "055", 305.0),
                DutyLeg("Poznań Główny", "Wrocław Główny", "IC 4610", "EU07", "055", 183.0)
            )
        ),
        Route(
            "EP09", "013", listOf(
                DutyLeg("Kraków Główny", "Katowice", "IC 4304", "EP09", "013", 78.0),
                DutyLeg("Katowice", "Wrocław Główny", "IC 4612", "EP09", "013")
            )
        ),
        // EU160 is the Griffin series.
        Route(
            "EU160", "004", listOf(
                DutyLeg("Gdynia Główna", "Warszawa Wschodnia", "IC 4510", "EU160", "004", 347.0)
            )
        ),
        Route(
            "ET22", "204", listOf(
                DutyLeg("Wrocław Główny", "Łódź Fabryczna", "TLK 6314", "ET22", "204", 214.0),
                DutyLeg("Łódź Fabryczna", "Warszawa Wschodnia", "TLK 1316", "ET22", "204", 133.0)
            )
        ),
        Route(
            "EP07", "134", listOf(
                DutyLeg("Poznań Główny", "Gdynia Główna", "TLK 3512", "EP07", "134", 308.0)
            )
        ),
        Route(
            "SM42", "332", listOf(
                DutyLeg("Katowice", "Kraków Główny", "IC 4308", "SM42", "332", 78.0),
                DutyLeg("Kraków Główny", "Warszawa Wschodnia", "IC 4106", "SM42", "332", 293.0)
            )
        )
    )

    fun duties(today: LocalDate = LocalDate.now()): List<DutyEntity> {
        val firstDay = today.minusMonths(2).withDayOfMonth(1)
        val dates = sortedSetOf<LocalDate>()
        var date = firstDay
        while (date < today) {
            dates += date
            date = date.plusDays(2)
        }
        dates += today

        // Keep each month populated even when a test runs at the start of the month.
        var month = YearMonth.from(firstDay)
        val lastMonth = YearMonth.from(today)
        while (month <= lastMonth) {
            dates += month.atDay(1)
            month = month.plusMonths(1)
        }

        return dates.mapIndexed { index, dutyDate ->
            val route = routes[index % routes.size]
            val nightShift = index % 5 == 2
            val startTime = if (nightShift) "21:42" else listOf("04:38", "06:12", "08:05", "10:24")[index % 4]
            val endTime = if (nightShift) "05:56" else listOf("13:48", "15:27", "17:36", "19:10")[index % 4]
            val duration = DutyTimeCalculator.calculateDurationMinutes(startTime, endTime) ?: 0
            val wholeDutyOvertime = index % 17 == 0
            val overtime = if (wholeDutyOvertime) duration else if (index % 4 == 0) 35 + (index % 3) * 25 else 0

            DutyEntity(
                date = dutyDate,
                vehicleSeries = route.series,
                vehicleNumber = route.vehicleNumber,
                startTime = startTime,
                endTime = endTime,
                dutyDurationMinutes = duration,
                legs = route.legs,
                overtimeMinutes = overtime,
                isWholeDutyOvertime = wholeDutyOvertime,
                notes = if (nightShift) "Służba nocna · pociąg dalekobieżny" else "Przejazd liniowy · obsługa pociągu IC/TLK",
                additionalNotes = when {
                    index % 17 == 0 -> "Cała służba w nadgodzinach"
                    overtime > 0 -> "Przedłużenie służby: ${overtime} min"
                    else -> null
                },
                createdAt = dutyDate.atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli() + index,
                updatedAt = dutyDate.atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli() + index
            )
        }
    }
}
