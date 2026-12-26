package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Unwraps ContextWrapper (such as Compose dialogs or themed containers) safely to host Activity.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val REGISTERED_APK_SHA1 = "AC:A1:DD:E4:5C:D9:D3:B0:AA:24:F8:AB:A3:13:D6:3A:80:65:A8:14"

@Suppress("DEPRECATION")
private fun getInstalledApkSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            val sig = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.firstOrNull()
            } else {
                signingInfo.signingCertificateHistory.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
    }
}

private fun formatCredentialError(context: Context, e: Exception): String {
    val raw = e.message?.trim().orEmpty()
    val lower = raw.lowercase()
    val isReauthOrConfig = lower.contains("28444") ||
        lower.contains("developer console") ||
        lower.contains("not set up") ||
        lower.contains("reauth") ||
        (lower.contains("16") && (lower.contains("account") || lower.contains("cancel") || lower.contains("[16]")))
    if (isReauthOrConfig) {
        val installedSha1 = getInstalledApkSha1(context)
        if (!installedSha1.isNullOrBlank() && !installedSha1.equals(REGISTERED_APK_SHA1, ignoreCase = true)) {
            return "આ તમારા ઈમેલની ભૂલ નથી!\nઆ APK ની SHA-1 અલગ છે (GitHub પર ખોટું keystore વપરાયું છે).\nAPK SHA-1: $installedSha1\nજરૂરી SHA-1: $REGISTERED_APK_SHA1"
        }
        val shaNote = if (!installedSha1.isNullOrBlank()) " (APK SHA-1 સાચી છે)" else ""
        val detail = if (raw.isNotBlank()) "\n($raw)" else ""
        return "આ તમારા ઈમેલની ભૂલ નથી!$shaNote\nGoogle Play Services એ [16] આપ્યું.$detail\nFirebase/Google Cloud માં OAuth Consent Screen તપાસો."
    }
    return when {
        e is GetCredentialProviderConfigurationException || (lower.contains("provider") && lower.contains("config")) ->
            "આ ફોનમાં Google Credential સેવા ચાલુ નથી. Play Services અપડેટ કરો. ($raw)"
        e is GetCredentialUnsupportedException ->
            "આ ફોન વર્ઝન પર આ Google લોગિન પદ્ધતિ ઉપલબ્ધ નથી. બીજી રીત અજમાવો."
        e is NoCredentialException ->
            "આ ફોનમાં કોઈ Google એકાઉન્ટ મળ્યું નથી. પહેલા ફોનમાં Gmail લોગિન કરો."
        e is FirebaseAuthException ->
            "Firebase લોગિન નિષ્ફળ (${e.errorCode}): ${e.localizedMessage ?: raw}"
        lower.contains("network") || lower.contains("offline") || lower.contains("internet") ->
            "ઇન્ટરનેટ કનેક્શન તપાસો અને ફરી પ્રયાસ કરો."
        raw.isNotBlank() ->
            "Google લોગિન નિષ્ફળ: $raw"
        else ->
            "Google લોગિન નિષ્ફળ ગયું. ફરી પ્રયાસ કરો."
    }
}

private fun isDiagnosticCancellation(message: String?): Boolean {
    val lower = message?.lowercase().orEmpty()
    if (lower.isBlank()) return false
    return listOf(
        "28444", "developer", "not set up", "reauth", "[16]", "16]",
        "sha", "config", "provider", "mismatch", "cannot find", "failed", "error"
    ).any { lower.contains(it) }
}

/**
 * Silent startup Google Sign-In attempt using GetGoogleIdOption (one option per request).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private suspend fun completeCredentialSignIn(
    activity: Activity,
    credentialManager: CredentialManager,
    request: GetCredentialRequest,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String?) -> Unit
) {
    try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            FirebaseAuth.getInstance()
                .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .await()
            onAuthSuccess()
        } else {
            onAuthError("અમાન્ય Google એકાઉન્ટ મળ્યું (${credential.type}). ફરી પ્રયાસ કરો.")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
        if (isDiagnosticCancellation(e.message)) {
            onAuthError(formatCredentialError(activity, e))
        } else {
            val detail = e.message?.trim()?.takeIf { it.isNotBlank() }
            onAuthCancelled(detail)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Google Credential Manager error: ${e.type} - ${e.message}", e)
        onAuthError(formatCredentialError(activity, e))
    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        onAuthError(formatCredentialError(activity, e))
    }
}

/**
 * Interactive Google Sign-In triggered by user button tap using GetSignInWithGoogleOption.
 * Uses strictly one credential option per request.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String?) -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Google લોગિન શરૂ ન થઈ શક્યું. એપ ફરી ખોલો.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In ગોઠવણી અધૂરી છે (default_web_client_id મળ્યું નથી).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        completeCredentialSignIn(
            activity = activity,
            credentialManager = credentialManager,
            request = request,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
    }
}

/**
 * Alternate interactive Google Sign-In using GetGoogleIdOption (all accounts)
 * in its own single-option request, helpful on devices where GetSignInWithGoogleOption
 * returns a Play Services cancellation/reauth error.
 */
fun onGoogleIdPickerClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String?) -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Google લોગિન શરૂ ન થઈ શક્યું. એપ ફરી ખોલો.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In ગોઠવણી અધૂરી છે (default_web_client_id મળ્યું નથી).")
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        completeCredentialSignIn(
            activity = activity,
            credentialManager = credentialManager,
            request = request,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled
        )
    }
}

/**
 * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable.
 */
fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                FirebaseAuth.getInstance().signOut()
                onComplete()
            }
        }
    }
}
