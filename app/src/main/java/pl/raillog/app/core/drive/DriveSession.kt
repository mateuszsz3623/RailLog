package pl.raillog.app.core.drive

import android.content.Context
import java.io.IOException

/** Shared token refresh and request path for Worker and settings operations. */
class DriveSession(
    context: Context,
    private val onAuthorizationRequired: () -> Unit = {},
    private val beforeRequest: suspend () -> Unit = {}
) {
    private val auth = DriveAuth(context.applicationContext)

    fun client(): DriveClient = DriveClient(
        tokenProvider = { rejectedToken ->
            if (rejectedToken != null) auth.clearToken(rejectedToken)
            val result = auth.authorize()
            if (auth.resolution(result) != null) {
                onAuthorizationRequired()
                throw IOException("Ponowna zgoda na Dysk Google jest wymagana")
            }
            auth.token(result) ?: throw IOException("Brak tokenu Dysku Google")
        },
        beforeRequest = beforeRequest
    )

    fun authorization() = auth.authorize()
    fun token(result: com.google.android.gms.auth.api.identity.AuthorizationResult) = auth.token(result)
    fun account(result: com.google.android.gms.auth.api.identity.AuthorizationResult) = auth.account(result)
    fun resolution(result: com.google.android.gms.auth.api.identity.AuthorizationResult) = auth.resolution(result)
    fun resultFromIntent(intent: android.content.Intent) = auth.resultFromIntent(intent)
    fun revoke() {
        val result = auth.authorize()
        auth.revoke(auth.account(result))
    }
}
