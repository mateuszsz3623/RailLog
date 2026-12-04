package pl.raillog.app.core.drive

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import android.accounts.Account
import java.util.concurrent.TimeUnit

/** Google authorization for the private appDataFolder scope. */
class DriveAuth(context: Context) {
    private val client = Identity.getAuthorizationClient(context.applicationContext)
    private val request = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_APPDATA_SCOPE)))
        .build()

    fun authorize(): AuthorizationResult = Tasks.await(client.authorize(request), AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    fun token(result: AuthorizationResult): String? = result.accessToken
    fun resolution(result: AuthorizationResult): android.app.PendingIntent? = result.pendingIntent
    fun resultFromIntent(intent: Intent): AuthorizationResult = client.getAuthorizationResultFromIntent(intent)
    fun account(result: AuthorizationResult): Account? = result.toGoogleSignInAccount()?.account
    fun clearToken(token: String) = Tasks.await(client.clearToken(ClearTokenRequest.builder().setToken(token).build()), AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    fun revoke(account: Account? = null) = Tasks.await(client.revokeAccess(
        RevokeAccessRequest.builder().setScopes(listOf(Scope(DRIVE_APPDATA_SCOPE))).apply { account?.let { setAccount(it) } }.build()
    ), AUTH_TIMEOUT_SECONDS, TimeUnit.SECONDS)

    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val AUTH_TIMEOUT_SECONDS = 30L
    }
}
