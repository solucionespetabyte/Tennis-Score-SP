package com.example.ui.viewmodel

import android.content.res.Resources
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.local.BackupExportBundle
import com.example.data.local.TennisBackupPayload
import com.example.data.local.TennisRepository
import com.example.data.local.resolveTennisErrorResId
import com.example.data.model.AdvancedAnalytics
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.LightColorTheme
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.Opponent
import com.example.data.model.TennisAnalytics
import com.example.data.model.UserProfile
import com.example.data.preferences.AppPreferencesStore
import com.google.firebase.auth.FirebaseUser
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(@StringRes val messageResId: Int) : UiState<Nothing>
}

sealed interface UiBannerMessage {
    data class Resource(@StringRes val resId: Int) : UiBannerMessage
    data class Text(val text: String) : UiBannerMessage
}

class TennisViewModel(
    private val repository: TennisRepository,
    private val prefsStore: AppPreferencesStore,
    private val currentUserId: String,
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<UiBannerMessage?>(null)
    val statusBanner: StateFlow<UiBannerMessage?> = _statusBanner.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            logWarn("Error observing profile", error)
            emit(UiState.Error(resolveTennisErrorResId(error, R.string.error_load_profile)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val opponentsState: StateFlow<UiState<List<Opponent>>> = repository.observeOpponents(currentUserId)
        .map<List<Opponent>, UiState<List<Opponent>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            logWarn("Error observing opponents", error)
            emit(UiState.Error(resolveTennisErrorResId(error, R.string.error_load_players)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val deletedOpponentsState: StateFlow<List<Opponent>> = repository.observeDeletedOpponents(currentUserId)
        .catch { if (it is CancellationException) throw it else emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = repository.observeMatches(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            logWarn("Error observing matches", error)
            emit(UiState.Error(resolveTennisErrorResId(error, R.string.error_load_matches)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val deletedMatchesState: StateFlow<List<MatchRecord>> = repository.observeDeletedMatches(currentUserId)
        .catch { if (it is CancellationException) throw it else emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val analyticsState: StateFlow<AdvancedAnalytics> = combine(
        matchesState,
        opponentsState,
        prefsStore.preferences,
    ) { mState, oState, prefs ->
        val matches = (mState as? UiState.Success)?.data ?: emptyList()
        val opponents = (oState as? UiState.Success)?.data ?: emptyList()
        val systemLocales = Resources.getSystem().configuration.locales
        val systemLocale = if (!systemLocales.isEmpty) systemLocales[0] else Locale.getDefault()
        TennisAnalytics.computeAdvancedAnalytics(
            matches = matches,
            opponents = opponents,
            locale = prefs.language.toLocale(systemLocale),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TennisAnalytics.computeAdvancedAnalytics(emptyList(), emptyList()),
    )

    fun syncUserOnLogin(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserProfile(user)
        }
    }

    fun showStatusMessage(message: String) {
        _statusBanner.value = UiBannerMessage.Text(message)
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    suspend fun createOpponent(
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String? = null,
        notes: String?,
    ): Result<String> {
        val result = repository.createOpponent(
            firstName = firstName,
            lastName = lastName,
            club = club,
            nationality = nationality,
            notes = notes,
        )
        result.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_save_player))
        }
        return result
    }

    suspend fun updateOpponent(
        opponentId: String,
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String? = null,
        notes: String?,
    ): Result<Unit> {
        val result = repository.updateOpponent(
            opponentId = opponentId,
            firstName = firstName,
            lastName = lastName,
            club = club,
            nationality = nationality,
            notes = notes,
        )
        result.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_update_player))
        }
        return result
    }

    suspend fun deleteOpponent(opponentId: String): Result<Unit> {
        val result = repository.deleteOpponent(opponentId)
        result.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_player))
        }
        return result
    }

    suspend fun createMatch(
        opponentId: String,
        opponentName: String,
        opponentClub: String?,
        teammateId: String?,
        teammateName: String?,
        opponent2Id: String?,
        opponent2Name: String?,
        format: MatchFormat,
        surface: CourtSurface,
        matchDateMillis: Long,
        durationMinutes: Long,
        location: String?,
        result: MatchResult,
        decidedByTieBreak: Boolean,
        sets: List<MatchSetItem>,
        notes: String?,
        rating: Long?,
    ): Result<String> {
        val res = repository.createMatch(
            opponentId = opponentId,
            opponentName = opponentName,
            opponentClub = opponentClub,
            teammateId = teammateId,
            teammateName = teammateName,
            opponent2Id = opponent2Id,
            opponent2Name = opponent2Name,
            format = format,
            surface = surface,
            matchDateMillis = matchDateMillis,
            durationMinutes = durationMinutes,
            location = location,
            result = result,
            decidedByTieBreak = decidedByTieBreak,
            sets = sets,
            notes = notes,
            rating = rating,
        )
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_save_match))
        }
        return res
    }

    suspend fun updateMatch(
        matchId: String,
        opponentId: String,
        opponentName: String,
        opponentClub: String?,
        teammateId: String?,
        teammateName: String?,
        opponent2Id: String?,
        opponent2Name: String?,
        format: MatchFormat,
        surface: CourtSurface,
        matchDateMillis: Long,
        durationMinutes: Long,
        location: String?,
        result: MatchResult,
        decidedByTieBreak: Boolean,
        sets: List<MatchSetItem>,
        notes: String?,
        rating: Long?,
    ): Result<Unit> {
        val res = repository.updateMatch(
            matchId = matchId,
            opponentId = opponentId,
            opponentName = opponentName,
            opponentClub = opponentClub,
            teammateId = teammateId,
            teammateName = teammateName,
            opponent2Id = opponent2Id,
            opponent2Name = opponent2Name,
            format = format,
            surface = surface,
            matchDateMillis = matchDateMillis,
            durationMinutes = durationMinutes,
            location = location,
            result = result,
            decidedByTieBreak = decidedByTieBreak,
            sets = sets,
            notes = notes,
            rating = rating,
        )
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_update_match))
        }
        return res
    }

    fun setMatchArchived(matchId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setMatchArchived(matchId, archived)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_archive_match))
                }
        }
    }

    fun setMatchesArchived(matchIds: Collection<String>, archived: Boolean) {
        viewModelScope.launch {
            repository.setMatchesArchived(matchIds, archived)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_archive_match))
                }
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val res = repository.deleteMatch(matchId)
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_match))
        }
        return res
    }

    suspend fun deleteMatches(matchIds: Collection<String>): Result<Unit> {
        val res = repository.deleteMatches(matchIds)
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_match))
        }
        return res
    }

    fun restoreMatch(matchId: String) {
        viewModelScope.launch {
            repository.restoreMatch(matchId)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_restore_match))
                }
        }
    }

    fun deleteMatchPermanently(matchId: String) {
        viewModelScope.launch {
            repository.deleteMatchPermanently(matchId)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_match))
                }
        }
    }

    fun restoreOpponent(opponentId: String) {
        viewModelScope.launch {
            repository.restoreOpponent(opponentId)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_restore_player))
                }
        }
    }

    fun deleteOpponentPermanently(opponentId: String) {
        viewModelScope.launch {
            repository.deleteOpponentPermanently(opponentId)
                .onFailure {
                    _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_player))
                }
        }
    }

    suspend fun captureLocalRollback(uid: String): suspend () -> Unit {
        val dbSnapshot = repository.captureUserSnapshot(uid)
        val prefsSnapshot = try {
            prefsStore.preferences.first()
        } catch (_: Exception) {
            null
        }
        return {
            withContext(NonCancellable) {
                if (dbSnapshot != null) {
                    try {
                        repository.restoreUserSnapshot(dbSnapshot)
                    } catch (e: Exception) {
                        logWarn("Failed to restore DB snapshot during rollback", e)
                    }
                }
                if (prefsSnapshot != null) {
                    try {
                        prefsStore.setTheme(prefsSnapshot.theme)
                        prefsStore.setLightColorTheme(prefsSnapshot.lightColorTheme)
                        prefsStore.setLanguage(prefsSnapshot.language)
                        prefsStore.setDefaultSurface(prefsSnapshot.defaultSurface)
                    } catch (e: Exception) {
                        logWarn("Failed to restore preferences during rollback", e)
                    }
                }
            }
        }
    }

    suspend fun deleteLocalUserDataForUid(uid: String): Result<Unit> {
        val res = repository.deleteAllUserDataForUid(uid)
        if (res.isSuccess) {
            prefsStore.clear()
        } else {
            res.onFailure {
                _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_delete_account_data))
            }
        }
        return res
    }

    suspend fun updateProfileAndSettings(
        name: String,
        age: Long?,
        dominantHand: DominantHand,
        nationality: String? = null,
        language: AppLanguage,
        theme: AppTheme,
        lightColorTheme: LightColorTheme,
        defaultSurface: CourtSurface,
    ): Result<Unit> {
        prefsStore.setTheme(theme)
        prefsStore.setLightColorTheme(lightColorTheme)
        prefsStore.setLanguage(language)
        prefsStore.setDefaultSurface(defaultSurface)
        val res = repository.updateUserProfile(
            name = name,
            age = age,
            dominantHand = dominantHand,
            nationality = nationality,
            language = language,
            theme = theme,
        )
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(resolveTennisErrorResId(it, R.string.error_save_profile))
        }
        return res
    }

    fun syncLanguageToProfile(language: AppLanguage, currentProfile: UserProfile?) {
        val profile = currentProfile ?: return
        if (profile.languageEnum == language) return
        viewModelScope.launch {
            repository.updateUserProfile(
                name = profile.name.ifBlank { "Tennis Player" },
                age = profile.age,
                dominantHand = profile.handEnum,
                nationality = profile.nationality,
                language = language,
                theme = profile.themeEnum,
            )
        }
    }

    suspend fun exportBackupJson(defaultSurface: CourtSurface): Result<BackupExportBundle> {
        val res = repository.exportBackupJson(defaultSurface)
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(R.string.backup_export_error)
        }
        return res
    }

    fun parseBackupJson(rawJson: String): Result<TennisBackupPayload> {
        val res = repository.parseBackupJson(rawJson)
        res.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(R.string.backup_import_error)
        }
        return res
    }

    suspend fun importBackupPayload(payload: TennisBackupPayload): Result<Unit> {
        val res = repository.importBackupPayload(payload)
        res.onSuccess {
            payload.userPreferences?.let { prefs ->
                prefs.theme?.let { prefsStore.setTheme(it) }
                prefs.language?.let { prefsStore.setLanguage(it) }
                prefs.defaultSurface?.let { prefsStore.setDefaultSurface(it) }
            }
        }.onFailure {
            _statusBanner.value = UiBannerMessage.Resource(R.string.backup_import_error)
        }
        return res
    }

    private fun logWarn(message: String, error: Throwable? = null) {
        if (BuildConfig.DEBUG && error != null) {
            Log.w(TAG, message, error)
        } else {
            Log.w(TAG, message)
        }
    }

    private companion object {
        const val TAG = "TennisVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
