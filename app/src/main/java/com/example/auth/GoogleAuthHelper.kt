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
import com.example.BuildConfig
import com.example.R
import com.example.applyAppLanguage
import com.example.data.model.AppLanguage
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
        onAuthError(context.getString(R.string.auth_error_no_activity))
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(context.getString(R.string.auth_error_missing_config))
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
                onAuthError(context.getString(R.string.auth_error_unexpected_credential))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed")
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            logAuthWarn("Network error during Google Sign-In", e)
            onAuthError(context.getString(R.string.auth_error_network))
        } catch (e: Exception) {
            logAuthError("Google Sign-In failed", e)
            onAuthError(context.getString(R.string.auth_error_sign_in_failed))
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
                Log.w("Auth", "Failed to clear credential state")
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
    onCaptureRollback: suspend (uid: String) -> (suspend () -> Unit),
    onDeleteLocalData: suspend (uid: String) -> Result<Unit>,
): AccountDeletionOutcome {
    val user = Firebase.auth.currentUser
        ?: return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
    val uid = user.uid
    return withContext(NonCancellable) {
        var rollback: (suspend () -> Unit)? = null
        try {
            rollback = onCaptureRollback(uid)
            val localDeleteResult = onDeleteLocalData(uid)
            if (localDeleteResult.isFailure) {
                logAuthError("Failed to clear local user data before account deletion", localDeleteResult.exceptionOrNull())
                rollback.invoke()
                return@withContext AccountDeletionOutcome.Error(
                    context.getString(R.string.profile_delete_local_data_error)
                )
            }

            onPrepareAuthTransition()
            user.delete().await()

            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state after delete")
            }
            applyAppLanguage(AppLanguage.SYSTEM)
            Firebase.auth.signOut()
            AccountDeletionOutcome.Deleted
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Log.i("Auth", "Recent login required before Firebase account deletion")
            rollback?.invoke()
            AccountDeletionOutcome.ReauthRequired
        } catch (e: FirebaseNetworkException) {
            logAuthWarn("Network error deleting Firebase account", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_network_error))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logAuthError("Failed to delete Firebase account", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
        }
    }
}

suspend fun reauthenticateAndDeleteFirebaseAccount(
    context: Context,
    credentialManager: CredentialManager,
    onPrepareAuthTransition: () -> Unit,
    onCaptureRollback: suspend (uid: String) -> (suspend () -> Unit),
    onDeleteLocalData: suspend (uid: String) -> Result<Unit>,
): AccountDeletionOutcome {
    val user = Firebase.auth.currentUser
        ?: return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
    val activity = context.findActivity()
        ?: return AccountDeletionOutcome.Error(context.getString(R.string.auth_error_no_activity))
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return AccountDeletionOutcome.Error(context.getString(R.string.auth_error_missing_config))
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
            return AccountDeletionOutcome.Error(context.getString(R.string.auth_error_unexpected_credential))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google re-authentication cancelled")
        return AccountDeletionOutcome.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseNetworkException) {
        logAuthWarn("Network error during Google re-authentication", e)
        return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_network_error))
    } catch (e: Exception) {
        logAuthError("Google re-authentication failed", e)
        return AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
    }

    val uid = user.uid
    val authCredential = GoogleAuthProvider.getCredential(token, null)
    return withContext(NonCancellable) {
        var rollback: (suspend () -> Unit)? = null
        try {
            user.reauthenticate(authCredential).await()

            rollback = onCaptureRollback(uid)
            val localDeleteResult = onDeleteLocalData(uid)
            if (localDeleteResult.isFailure) {
                logAuthError("Failed to clear local user data after reauth", localDeleteResult.exceptionOrNull())
                rollback.invoke()
                return@withContext AccountDeletionOutcome.Error(
                    context.getString(R.string.profile_delete_local_data_error)
                )
            }

            onPrepareAuthTransition()
            user.delete().await()

            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state after delete")
            }
            applyAppLanguage(AppLanguage.SYSTEM)
            Firebase.auth.signOut()
            AccountDeletionOutcome.Deleted
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            logAuthWarn("Reauthentication credential mismatch", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseAuthUserCollisionException) {
            logAuthWarn("Reauthentication user mismatch", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseAuthInvalidUserException) {
            logAuthWarn("Firebase user invalid during reauthentication", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_wrong_account))
        } catch (e: FirebaseNetworkException) {
            logAuthWarn("Network error deleting Firebase account after reauth", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_network_error))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logAuthError("Failed to reauthenticate and delete Firebase account", e)
            rollback?.invoke()
            AccountDeletionOutcome.Error(context.getString(R.string.profile_delete_generic_error))
        }
    }
}

private fun logAuthWarn(message: String, error: Throwable? = null) {
    if (BuildConfig.DEBUG && error != null) {
        Log.w("Auth", message, error)
    } else {
        Log.w("Auth", message)
    }
}

private fun logAuthError(message: String, error: Throwable? = null) {
    if (BuildConfig.DEBUG && error != null) {
        Log.e("Auth", message, error)
    } else {
        Log.e("Auth", message)
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
