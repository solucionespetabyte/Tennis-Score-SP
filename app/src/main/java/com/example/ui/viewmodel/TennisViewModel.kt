package com.example.ui.viewmodel

import android.content.res.Resources
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BackupExportBundle
import com.example.data.local.TennisBackupPayload
import com.example.data.local.TennisRepository
import com.example.data.model.AdvancedAnalytics
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TennisViewModel(
    private val repository: TennisRepository,
    private val prefsStore: AppPreferencesStore,
    private val currentUserId: String,
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", error)
            emit(UiState.Error(error.message ?: "Failed to load profile"))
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
            Log.w(TAG, "Error observing opponents", error)
            emit(UiState.Error(error.message ?: "Failed to load players"))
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
            Log.w(TAG, "Error observing matches", error)
            emit(UiState.Error(error.message ?: "Failed to load matches"))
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
        _statusBanner.value = message
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    suspend fun createOpponent(
        firstName: String,
        lastName: String,
        club: String?,
        notes: String?,
    ): Result<String> {
        val result = repository.createOpponent(
            firstName = firstName,
            lastName = lastName,
            club = club,
            notes = notes,
        )
        result.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save player" }
        return result
    }

    suspend fun updateOpponent(
        opponentId: String,
        firstName: String,
        lastName: String,
        club: String?,
        notes: String?,
    ): Result<Unit> {
        val result = repository.updateOpponent(
            opponentId = opponentId,
            firstName = firstName,
            lastName = lastName,
            club = club,
            notes = notes,
        )
        result.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update player" }
        return result
    }

    suspend fun deleteOpponent(opponentId: String): Result<Unit> {
        val result = repository.deleteOpponent(opponentId)
        result.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete player" }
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
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save match" }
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
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update match" }
        return res
    }

    fun setMatchArchived(matchId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setMatchArchived(matchId, archived)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update archive state" }
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val res = repository.deleteMatch(matchId)
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete match" }
        return res
    }

    fun restoreMatch(matchId: String) {
        viewModelScope.launch {
            repository.restoreMatch(matchId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to restore match" }
        }
    }

    fun deleteMatchPermanently(matchId: String) {
        viewModelScope.launch {
            repository.deleteMatchPermanently(matchId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete match" }
        }
    }

    fun restoreOpponent(opponentId: String) {
        viewModelScope.launch {
            repository.restoreOpponent(opponentId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to restore player" }
        }
    }

    fun deleteOpponentPermanently(opponentId: String) {
        viewModelScope.launch {
            repository.deleteOpponentPermanently(opponentId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete player" }
        }
    }

    suspend fun deleteLocalUserDataForUid(uid: String): Result<Unit> {
        val res = repository.deleteAllUserDataForUid(uid)
        if (res.isSuccess) {
            prefsStore.clear()
        } else {
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete account data" }
        }
        return res
    }

    suspend fun updateProfileAndSettings(
        name: String,
        age: Long?,
        dominantHand: DominantHand,
        language: AppLanguage,
        theme: AppTheme,
        defaultSurface: CourtSurface,
    ): Result<Unit> {
        prefsStore.setTheme(theme)
        prefsStore.setLanguage(language)
        prefsStore.setDefaultSurface(defaultSurface)
        val res = repository.updateUserProfile(
            name = name,
            age = age,
            dominantHand = dominantHand,
            language = language,
            theme = theme,
        )
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save profile" }
        return res
    }

    suspend fun exportBackupJson(defaultSurface: CourtSurface): Result<BackupExportBundle> {
        val res = repository.exportBackupJson(defaultSurface)
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to export backup" }
        return res
    }

    fun parseBackupJson(rawJson: String): Result<TennisBackupPayload> {
        val res = repository.parseBackupJson(rawJson)
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Invalid backup file" }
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
            _statusBanner.value = it.localizedMessage ?: "Failed to import backup"
        }
        return res
    }

    private companion object {
        const val TAG = "TennisVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
