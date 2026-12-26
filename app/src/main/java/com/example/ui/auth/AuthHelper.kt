package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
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

private fun formatCredentialError(e: Exception): String {
    val raw = e.message?.trim().orEmpty()
    val lower = raw.lowercase()
    return when {
        e is GetCredentialProviderConfigurationException || lower.contains("provider") && lower.contains("config") ->
            "આ ફોનમાં Google Credential સેવા ચાલુ નથી. Play Services અપડેટ કરો. ($raw)"
        e is GetCredentialUnsupportedException ->
            "આ ફોન વર્ઝન પર આ Google લોગિન પદ્ધતિ ઉપલબ્ધ નથી. બીજી રીત અજમાવો."
        e is NoCredentialException ->
            "આ ફોનમાં કોઈ Google એકાઉન્ટ મળ્યું નથી. પહેલા ફોનમાં Gmail લોગિન કરો."
        e is FirebaseAuthException ->
            "Firebase લોગિન નિષ્ફળ (${e.errorCode}): ${e.localizedMessage ?: raw}"
        lower.contains("28444") || lower.contains("developer console") || lower.contains("not set up") ->
            "Google Cloud / SHA-1 સેટિંગ અધૂરું છે [28444]. કૃપા કરીને આ મેસેજનો સ્ક્રીનશોટ મોકલો."
        lower.contains("16") && (lower.contains("reauth") || lower.contains("account")) || lower.contains("reauth") ->
            "Google એકાઉન્ટ ફરી ચકાસણી નિષ્ફળ [16]. નીચે 'બીજી રીતથી લોગિન કરો' દબાવો અથવા Play Services અપડેટ કરો."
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
            onAuthError(formatCredentialError(e))
        } else {
            val detail = e.message?.trim()?.takeIf { it.isNotBlank() }
            onAuthCancelled(detail)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Log.e("Auth", "Google Credential Manager error: ${e.type} - ${e.message}", e)
        onAuthError(formatCredentialError(e))
    } catch (e: Exception) {
        Log.e("Auth", "Google Sign-In failed", e)
        onAuthError(formatCredentialError(e))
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
