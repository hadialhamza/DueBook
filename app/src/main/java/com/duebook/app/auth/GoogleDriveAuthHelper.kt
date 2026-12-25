package com.duebook.app.auth

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

data class GoogleAccountInfo(
    val email: String,
    val name: String,
    val photoUrl: String?
)

sealed interface DriveAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val accountInfo: GoogleAccountInfo?
    ) : DriveAuthOutcome

    data class NeedsUserConsent(
        val pendingIntent: PendingIntent
    ) : DriveAuthOutcome

    data class Error(
        val message: String
    ) : DriveAuthOutcome
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

object GoogleDriveAuthHelper {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

    private val requestedScopes = listOf(
        Scope(DRIVE_APPDATA_SCOPE),
        Scope("email"),
        Scope("profile")
    )

    private fun client(context: Context): AuthorizationClient =
        Identity.getAuthorizationClient(context.applicationContext)

    private fun buildRequest(accountEmail: String?): AuthorizationRequest {
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
        if (!accountEmail.isNullOrBlank()) {
            builder.setAccount(Account(accountEmail, "com.google"))
        }
        return builder.build()
    }

    /**
     * Requests a Google Drive appDataFolder access token.
     * - For interactive sign-in, pass accountEmail = null so Google lets the user pick an account.
     * - For silent auto-backup, pass the connected accountEmail so Play Services refreshes silently.
     */
    suspend fun authorize(
        context: Context,
        accountEmail: String? = null,
        fetchProfileIfAuthorized: Boolean = false
    ): DriveAuthOutcome {
        return try {
            val result = client(context).authorize(buildRequest(accountEmail)).awaitResult()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                    ?: return DriveAuthOutcome.Error("Google sign-in prompt could not be opened.")
                DriveAuthOutcome.NeedsUserConsent(pendingIntent)
            } else {
                processAuthorizedResult(result, fetchProfile = fetchProfileIfAuthorized)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google authorization failed (${e.statusCode}).")
        } catch (e: Exception) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Could not connect to Google Drive.")
        }
    }

    /**
     * Completes authorization after the user finishes Google's consent/account-picker IntentSender.
     */
    suspend fun handleConsentResult(
        context: Context,
        data: Intent?
    ): DriveAuthOutcome {
        if (data == null) {
            return DriveAuthOutcome.Error("Google sign-in was cancelled.")
        }
        return try {
            val result = client(context).getAuthorizationResultFromIntent(data)
            processAuthorizedResult(result, fetchProfile = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google sign-in failed (${e.statusCode}).")
        } catch (e: Exception) {
            DriveAuthOutcome.Error(e.localizedMessage ?: "Google sign-in failed.")
        }
    }

    private suspend fun processAuthorizedResult(
        result: AuthorizationResult,
        fetchProfile: Boolean
    ): DriveAuthOutcome {
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return DriveAuthOutcome.Error("Google did not return an access token.")
        }

        val signInAccount = result.toGoogleSignInAccount()
        var info: GoogleAccountInfo? = signInAccount?.email?.takeIf { it.isNotBlank() }?.let { email ->
            GoogleAccountInfo(
                email = email,
                name = signInAccount.displayName.orEmpty(),
                photoUrl = signInAccount.photoUrl?.toString()
            )
        }

        if (fetchProfile && info == null) {
            info = fetchUserInfo(token)
        }
        return DriveAuthOutcome.Authorized(
            accessToken = token,
            accountInfo = info
        )
    }

    private suspend fun fetchUserInfo(accessToken: String): GoogleAccountInfo? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://www.googleapis.com/oauth2/v3/userinfo")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Accept", "application/json")
                }
                if (connection.responseCode !in 200..299) {
                    return@withContext null
                }
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = JSONObject(body)
                val email = json.optString("email").trim()
                if (email.isEmpty()) return@withContext null
                GoogleAccountInfo(
                    email = email,
                    name = json.optString("name").trim(),
                    photoUrl = json.optString("picture").trim().takeIf { it.isNotEmpty() }
                )
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
}
