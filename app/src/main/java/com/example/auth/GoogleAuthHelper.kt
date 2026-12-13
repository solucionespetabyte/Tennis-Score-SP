package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AccountDeletionOutcome {
    data object Deleted : AccountDeletionOutcome
    data object ReauthRequired : AccountDeletionOutcome
    data object Cancelled : AccountDeletionOutcome
    data class Error(val message: String) : AccountDeletionOutcome
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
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
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    val launchScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    launchScope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

suspend fun deleteFirebaseAccountWithCleanup(
    context: Context,
    credentialManager: CredentialManager,
    onPrepareAuthTransition: () -> Unit,
    onDeleteLocalData: suspend (uid: String) -> Unit,
): AccountDeletionOutcome {
    val user = Firebase.auth.currentUser
        ?: return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
    val uid = user.uid
    return withContext(NonCancellable) {
        try {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state before delete: ${e.message}")
            }
            onPrepareAuthTransition()
            user.delete().await()
            onDeleteLocalData(uid)
            Firebase.auth.signOut()
            AccountDeletionOutcome.Deleted
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Log.i("Auth", "Recent login required before Firebase account deletion", e)
            AccountDeletionOutcome.ReauthRequired
        } catch (e: FirebaseNetworkException) {
            Log.w("Auth", "Network error deleting Firebase account", e)
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_network_error))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Failed to delete Firebase account", e)
            AccountDeletionOutcome.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.profile_delete_generic_error)
            )
        }
    }
}

suspend fun reauthenticateAndDeleteFirebaseAccount(
    context: Context,
    credentialManager: CredentialManager,
    onPrepareAuthTransition: () -> Unit,
    onDeleteLocalData: suspend (uid: String) -> Unit,
): AccountDeletionOutcome {
    val user = Firebase.auth.currentUser
        ?: return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
    val activity = context.findActivity()
        ?: return AccountDeletionOutcome.Error("Unable to launch Google Sign-In without an Activity context")
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return AccountDeletionOutcome.Error("Google Sign-In configuration missing: default_web_client_id not found")
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    val token = try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(cred.data).idToken
        } else {
            return AccountDeletionOutcome.Error("Unexpected credential type")
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google re-authentication cancelled: ${e.message}", e)
        return AccountDeletionOutcome.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Google re-authentication failed", e)
        return AccountDeletionOutcome.Error(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.profile_delete_generic_error)
        )
    }

    val uid = user.uid
    val authCredential = GoogleAuthProvider.getCredential(token, null)
    return withContext(NonCancellable) {
        try {
            user.reauthenticate(authCredential).await()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state after reauth: ${e.message}")
            }
            onPrepareAuthTransition()
            user.delete().await()
            onDeleteLocalData(uid)
            Firebase.auth.signOut()
            AccountDeletionOutcome.Deleted
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w("Auth", "Reauthentication credential mismatch", e)
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseAuthUserCollisionException) {
            Log.w("Auth", "Reauthentication user mismatch", e)
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w("Auth", "Firebase user invalid during reauthentication", e)
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseNetworkException) {
            Log.w("Auth", "Network error deleting Firebase account after reauth", e)
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_network_error))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Failed to reauthenticate and delete Firebase account", e)
            AccountDeletionOutcome.Error(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.profile_delete_generic_error)
            )
        }
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
