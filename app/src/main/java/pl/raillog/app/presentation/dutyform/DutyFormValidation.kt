package pl.raillog.app.presentation.dutyform

import pl.raillog.app.core.util.DutyTimeCalculator
import pl.raillog.app.domain.distance.KmFormat

enum class TimeField { START, END }

sealed interface FormError {
    val message: String

    data class InvalidTime(val field: TimeField, override val message: String) : FormError
    data class MissingTime(val field: TimeField, override val message: String) : FormError
    data class InvalidKm(val legIndex: Int, override val message: String = "Wpisz poprawną odległość, np. 48,5 km") : FormError
    data object MissingServiceDetails : FormError {
        override val message = "Podaj stację, numer pociągu lub pojazd na co najmniej jednym odcinku"
    }
}

/** Waliduje format godzin i minimalną zawartość służby bez efektów ubocznych. */
fun validateDutyForm(state: DutyFormState): List<FormError> {
    val errors = mutableListOf<FormError>()
    state.legs.forEachIndexed { index, leg ->
        if (!leg.isPassenger && leg.distanceKm.isNotBlank() && KmFormat.parse(leg.distanceKm) == null) {
            errors += FormError.InvalidKm(index)
        }
    }
    if (state.startTime.isNotBlank() && DutyTimeCalculator.normalizeTimeInput(state.startTime) == null) {
        errors += FormError.InvalidTime(TimeField.START, "Wpisz poprawną godzinę, np. 06:15")
    }
    if (state.endTime.isNotBlank() && DutyTimeCalculator.normalizeTimeInput(state.endTime) == null) {
        errors += FormError.InvalidTime(TimeField.END, "Wpisz poprawną godzinę, np. 06:15")
    }

    val hasBothTimes = state.startTime.isNotBlank() && state.endTime.isNotBlank()
    val hasAnyLegDetails = state.legs.any { leg ->
        leg.startStation.isNotBlank() || leg.endStation.isNotBlank() ||
            (!leg.isPassenger && (leg.trainNumber.isNotBlank() || leg.vehicle.isNotBlank()))
    }
    if (!hasBothTimes && !hasAnyLegDetails) {
        if (state.startTime.isBlank()) errors += FormError.MissingTime(TimeField.START, "Podaj godzinę rozpoczęcia albo szczegóły odcinka")
        if (state.endTime.isBlank()) errors += FormError.MissingTime(TimeField.END, "Podaj godzinę zakończenia albo szczegóły odcinka")
        errors += FormError.MissingServiceDetails
    }
    return errors
}
