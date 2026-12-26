package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefsStore: AppPreferencesStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefsStore = AppPreferencesStore(applicationContext)
        setContent {
            TennisScoreSPApp(prefsStore = prefsStore)
        }
    }

    override fun onResume() {
        super.onResume()
        val osLanguage = resolveCurrentAppLanguage()
        lifecycleScope.launch {
            val saved = prefsStore.preferences.first().language
            if (osLanguage != saved) {
                prefsStore.setLanguage(osLanguage)
            }
        }
    }
}

@Composable
fun TennisScoreSPApp(prefsStore: AppPreferencesStore? = null) {
    val context = LocalContext.current
    val resolvedPrefsStore = remember(context, prefsStore) {
        prefsStore ?: AppPreferencesStore(context.applicationContext)
    }
    val localPrefs by resolvedPrefsStore.preferences.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())

    LaunchedEffect(localPrefs.language) {
        applyAppLanguage(localPrefs.language)
    }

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

    TennisScoreSPTheme(
        darkTheme = darkTheme,
        lightColorTheme = localPrefs.lightColorTheme,
    ) {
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
                    prefsStore = resolvedPrefsStore,
                    currentTheme = localPrefs.theme,
                    currentLightColorTheme = localPrefs.lightColorTheme,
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

fun applyAppLanguage(language: AppLanguage) {
    val target = language.tag?.let { LocaleListCompat.forLanguageTags(it) }
        ?: LocaleListCompat.getEmptyLocaleList()
    if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != target.toLanguageTags()) {
        AppCompatDelegate.setApplicationLocales(target)
    }
}

fun resolveCurrentAppLanguage(): AppLanguage {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return AppLanguage.SYSTEM
    val primary = locales[0] ?: return AppLanguage.SYSTEM
    return when (primary.language.lowercase(Locale.ROOT)) {
        "es" -> AppLanguage.ES
        "en" -> AppLanguage.EN
        else -> AppLanguage.SYSTEM
    }
}
