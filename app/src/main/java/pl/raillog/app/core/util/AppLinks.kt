package pl.raillog.app.core.util

const val PRIVACY_POLICY_URL =
    "https://github.com/mateuszsz3623/RailLog/blob/main/docs/polityka-prywatnosci.md"

const val GOOGLE_PLAY_MARKET_URL = "market://details?id=pl.raillog.app"
const val GOOGLE_PLAY_WEB_URL = "https://play.google.com/store/apps/details?id=pl.raillog.app"
const val CONTACT_EMAIL = "kontakt@nivemi.pl"
const val NIVEMI_URL = "https://nivemi.pl"

enum class FeedbackType(val label: String, val subject: String) {
    SUGGESTION("Sugestia", "sugestia"), BUG("Błąd", "błąd"), OTHER("Inne", "uwaga")
}

data class FeedbackMail(val to: String, val subject: String, val body: String) {
    companion object {
        fun build(type: FeedbackType, appVersion: String, versionCode: Int, androidRelease: String, sdkInt: Int, deviceModel: String) =
            FeedbackMail(CONTACT_EMAIL, "RailLog $appVersion — ${type.subject}", "\n\n---\nRailLog $appVersion ($versionCode)\nAndroid $androidRelease (API $sdkInt)\nUrządzenie: $deviceModel")
    }
}
