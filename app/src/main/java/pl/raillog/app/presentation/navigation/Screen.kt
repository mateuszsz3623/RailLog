package pl.raillog.app.presentation.navigation

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object History : Screen("history")
    object Statistics : Screen("statistics") {
        const val deepLink = "raillog://statistics"
    }
    object Settings : Screen("settings")
    object Calendar : Screen("calendar") {
        const val deepLink = "raillog://calendar"
    }
    
    object DutyForm : Screen("duty_form?dutyId={dutyId}&prefilledVehicle={prefilledVehicle}&plannedId={plannedId}&date={date}&duplicateId={duplicateId}") {
        const val deepLink = "raillog://new"
        const val deepLinkWithArguments = "raillog://new?date={date}&plannedId={plannedId}"

        fun createRoute(dutyId: Long = 0L, date: String? = null): String = buildString {
            append("duty_form?dutyId=$dutyId")
            if (date != null) append("&date=$date")
        }
        fun createDuplicateRoute(sourceDutyId: Long): String = "duty_form?dutyId=0&duplicateId=$sourceDutyId"
    }

    object DutyDetail : Screen("duty_detail/{dutyId}") {
        fun createRoute(dutyId: Long) = "duty_detail/$dutyId"
    }
}
