package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthScreen
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.preferences.AppPreferencesStore
import com.example.data.preferences.LocalAppPreferences
import com.example.ui.TennisAppAuthenticatedRoot
import com.example.ui.theme.TennisScoreSPTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TennisScoreSPApp()
        }
    }
}

@Composable
fun TennisScoreSPApp() {
    val baseContext = LocalContext.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val backPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val prefsStore = remember(baseContext) { AppPreferencesStore(baseContext.applicationContext) }
    val localPrefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())

    val localizedContext = rememberLocalizedContext(baseContext, localPrefs.language)
    val darkTheme = when (localPrefs.theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var suppressAutoSignIn by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val providedValues = remember(
        localizedContext,
        activityResultRegistryOwner,
        backPressedDispatcherOwner,
    ) {
        buildList {
            add(LocalContext provides localizedContext)
            activityResultRegistryOwner?.let { add(LocalActivityResultRegistryOwner provides it) }
            backPressedDispatcherOwner?.let { add(LocalOnBackPressedDispatcherOwner provides it) }
        }.toTypedArray()
    }

    CompositionLocalProvider(*providedValues) {
        TennisScoreSPTheme(darkTheme = darkTheme) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    autoSignInEnabled = !suppressAutoSignIn,
                    onAuthSuccess = {
                        suppressAutoSignIn = false
                        currentUser = Firebase.auth.currentUser
                    },
                )
            } else {
                key(user.uid) {
                    TennisAppAuthenticatedRoot(
                        firebaseUser = user,
                        prefsStore = prefsStore,
                        currentTheme = localPrefs.theme,
                        currentLanguage = localPrefs.language,
                        currentDefaultSurface = localPrefs.defaultSurface,
                        onPrepareAuthTransition = { suppressAutoSignIn = true },
                        onSignedOut = {
                            suppressAutoSignIn = true
                            currentUser = null
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun rememberLocalizedContext(base: Context, language: AppLanguage): Context {
    return remember(base, language) {
        createLocalizedContext(base, language)
    }
}

fun createLocalizedContext(base: Context, language: AppLanguage): Context {
    val tag = language.tag ?: return base
    val locale = Locale.forLanguageTag(tag)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    val localizedResources = base.createConfigurationContext(config).resources
    return LocalizedContextWrapper(base, localizedResources)
}

private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}
