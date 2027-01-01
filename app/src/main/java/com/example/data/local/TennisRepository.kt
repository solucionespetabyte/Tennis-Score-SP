package com.example.data.local

import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.FieldLimits
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.MAX_POINTS_PER_SET
import com.example.data.model.MAX_SETS_PER_MATCH
import com.example.data.model.Opponent
import com.example.data.model.UserProfile
import com.example.data.model.normalizeCountryCode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed class TennisDomainException(
    @StringRes val messageResId: Int,
    debugMessage: String,
) : RuntimeException(debugMessage) {
    class SignInRequired : TennisDomainException(R.string.error_sign_in_required, "User must be signed in with Google.")
    class InvalidName : TennisDomainException(R.string.error_invalid_name, "Name must not be empty")
    class InvalidAge : TennisDomainException(R.string.error_invalid_age, "Age must be between 5 and 120")
    class OpponentRequired : TennisDomainException(R.string.match_validation_opponent, "Opponent required")
    class DoublesDuplicatePlayer : TennisDomainException(R.string.match_validation_doubles_duplicate, "Each player in doubles can only be selected once")
    class InvalidSets : TennisDomainException(R.string.match_validation_sets, "Between 1 and $MAX_SETS_PER_MATCH sets allowed")
    class EmptySetScore : TennisDomainException(R.string.error_empty_set_score, "Set score cannot be 0-0")
    class InvalidMatchDate : TennisDomainException(R.string.error_invalid_match_date, "Valid match date required")
    class InvalidDuration : TennisDomainException(R.string.error_invalid_duration, "Duration must be between 1 and 600 minutes")
    class InvalidRating : TennisDomainException(R.string.error_invalid_rating, "Rating must be 1..5")
    class WrongAccountRecord : TennisDomainException(R.string.error_record_wrong_account, "Record belongs to another account")
    class PlayerHasRelatedMatches(val matchCount: Int = 0) : TennisDomainException(
        R.string.error_delete_player_has_matches,
        "Cannot delete player because they have $matchCount related matches",
    )
    class InvalidUserId : TennisDomainException(R.string.error_generic_operation, "User ID must not be blank")
}

@StringRes
fun resolveTennisErrorResId(error: Throwable, @StringRes fallbackResId: Int): Int {
    return when (error) {
        is TennisDomainException -> error.messageResId
        is SecurityException -> R.string.error_record_wrong_account
        else -> fallbackResId
    }
}

data class LocalUserSnapshot(
    val profile: UserProfileEntity?,
    val opponents: List<OpponentEntity>,
    val matches: List<MatchEntity>,
)

class TennisRepository(
    private val dao: TennisDao,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw TennisDomainException.SignInRequired()

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        dao.observeUserProfile(userId).map { it?.toDomain() }

    fun observeOpponents(userId: String): Flow<List<Opponent>> =
        dao.observeOpponents(userId).map { list -> list.map { it.toDomain() } }

    fun observeDeletedOpponents(userId: String): Flow<List<Opponent>> =
        dao.observeDeletedOpponents(userId).map { list -> list.map { it.toDomain() } }

    fun observeMatches(userId: String): Flow<List<MatchRecord>> =
        dao.observeMatches(userId).map { list -> list.map { it.toDomain() } }

    fun observeDeletedMatches(userId: String): Flow<List<MatchRecord>> =
        dao.observeDeletedMatches(userId).map { list -> list.map { it.toDomain() } }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == user.uid)
        val cutoff = System.currentTimeMillis() - THIRTY_DAYS_MILLIS
        val now = System.currentTimeMillis()
        val cleanName = (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Tennis Player").take(FieldLimits.PROFILE_NAME)
        val cleanEmail = (user.email?.trim() ?: "").take(120)
        val cleanAvatar = user.photoUrl?.toString()?.take(500)
        dao.ensureUserProfileTransaction(
            userId = uid,
            cutoffMillis = cutoff,
            defaultProfile = UserProfileEntity(
                userId = uid,
                name = cleanName,
                email = cleanEmail,
                avatarUrl = cleanAvatar,
                age = null,
                dominantHand = DominantHand.RIGHT.name,
                language = AppLanguage.SYSTEM.name,
                theme = AppTheme.SYSTEM.name,
                createdAtMillis = now,
                updatedAtMillis = now,
            ),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateUserProfile(
        name: String,
        age: Long?,
        dominantHand: DominantHand,
        nationality: String? = null,
        language: AppLanguage,
        theme: AppTheme,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = name.trim().take(FieldLimits.PROFILE_NAME)
        if (cleanName.isEmpty()) throw TennisDomainException.InvalidName()
        if (age != null && age !in 5L..120L) throw TennisDomainException.InvalidAge()
        val existing = dao.getUserProfileOnce(uid)
        val now = System.currentTimeMillis()
        dao.upsertUserProfile(
            UserProfileEntity(
                userId = uid,
                name = cleanName,
                email = existing?.email ?: auth.currentUser?.email.orEmpty(),
                avatarUrl = existing?.avatarUrl ?: auth.currentUser?.photoUrl?.toString(),
                age = age,
                dominantHand = dominantHand.name,
                nationality = normalizeCountryCode(nationality),
                language = language.name,
                theme = theme.name,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createOpponent(
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String? = null,
        notes: String?,
    ): Result<String> = try {
        val uid = requireUserId()
        val cleanFirst = firstName.trim().take(FieldLimits.PLAYER_FIRST_NAME)
        val cleanLast = lastName.trim().take(FieldLimits.PLAYER_LAST_NAME)
        if (cleanFirst.isEmpty()) throw TennisDomainException.InvalidName()

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertOpponent(
            OpponentEntity(
                id = id,
                userId = uid,
                firstName = cleanFirst,
                lastName = cleanLast,
                club = club?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB),
                nationality = normalizeCountryCode(nationality),
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateOpponent(
        opponentId: String,
        firstName: String,
        lastName: String,
        club: String?,
        nationality: String? = null,
        notes: String?,
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (opponentId.isBlank()) throw TennisDomainException.OpponentRequired()
        val cleanFirst = firstName.trim().take(FieldLimits.PLAYER_FIRST_NAME)
        val cleanLast = lastName.trim().take(FieldLimits.PLAYER_LAST_NAME)
        if (cleanFirst.isEmpty()) throw TennisDomainException.InvalidName()

        val owner = dao.getOpponentOwnerUserId(opponentId)
        if (owner != null && owner != uid) {
            throw TennisDomainException.WrongAccountRecord()
        }
        val existing = dao.getOpponentOnce(uid, opponentId)
        val now = System.currentTimeMillis()
        dao.updateOpponentWithMatchesTransaction(
            OpponentEntity(
                id = opponentId,
                userId = uid,
                firstName = cleanFirst,
                lastName = cleanLast,
                club = club?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB),
                nationality = normalizeCountryCode(nationality),
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
                deletedAtMillis = existing?.deletedAtMillis,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteOpponent(opponentId: String): Result<Unit> = try {
        val uid = requireUserId()
        if (opponentId.isBlank()) throw TennisDomainException.OpponentRequired()
        val relatedCount = dao.softDeleteOpponentIfUnused(uid, opponentId, System.currentTimeMillis())
        if (relatedCount > 0) {
            throw TennisDomainException.PlayerHasRelatedMatches(relatedCount)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun restoreOpponent(opponentId: String): Result<Unit> = try {
        val uid = requireUserId()
        if (opponentId.isBlank()) throw TennisDomainException.OpponentRequired()
        dao.restoreOpponent(uid, opponentId, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteOpponentPermanently(opponentId: String): Result<Unit> = try {
        val uid = requireUserId()
        if (opponentId.isBlank()) throw TennisDomainException.OpponentRequired()
        val relatedCount = dao.deleteOpponentPermanentlyIfUnused(uid, opponentId)
        if (relatedCount > 0) {
            throw TennisDomainException.PlayerHasRelatedMatches(relatedCount)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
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
    ): Result<String> = try {
        val uid = requireUserId()
        if (opponentId.isBlank() || opponentName.isBlank()) throw TennisDomainException.OpponentRequired()
        if (sets.isEmpty() || sets.size > MAX_SETS_PER_MATCH) throw TennisDomainException.InvalidSets()
        if (sets.any { it.userGames == 0L && it.opponentGames == 0L }) throw TennisDomainException.EmptySetScore()
        if (matchDateMillis <= 0L) throw TennisDomainException.InvalidMatchDate()
        if (durationMinutes !in 1L..600L) throw TennisDomainException.InvalidDuration()
        if (rating != null && rating !in 1L..5L) throw TennisDomainException.InvalidRating()

        val cleanTeammateId = teammateId?.takeIf { it.isNotBlank() }
        val cleanOpp2Id = opponent2Id?.takeIf { it.isNotBlank() }
        if (format == MatchFormat.DOUBLES) {
            val selectedIds = listOfNotNull(opponentId, cleanTeammateId, cleanOpp2Id)
            if (selectedIds.size != selectedIds.toSet().size) {
                throw TennisDomainException.DoublesDuplicatePlayer()
            }
        }

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val opp1Entity = dao.getOpponentOnce(uid, opponentId)
        val teammateEntity = cleanTeammateId?.let { dao.getOpponentOnce(uid, it) }
        val opp2Entity = cleanOpp2Id?.let { dao.getOpponentOnce(uid, it) }
        val resolvedOpp1Name = (opp1Entity?.fullName ?: opponentName).trim().take(FieldLimits.PLAYER_FULL_NAME)
        val resolvedOpp1Club = if (opp1Entity != null) opp1Entity.club else opponentClub?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB)
        val resolvedTeammateName = if (cleanTeammateId != null) {
            (teammateEntity?.fullName ?: teammateName)?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
        } else null
        val resolvedOpp2Name = if (cleanOpp2Id != null) {
            (opp2Entity?.fullName ?: opponent2Name)?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
        } else null
        val normalizedSets = sets.mapIndexed { idx, s ->
            MatchSetItem(
                setNumber = (idx + 1).toLong(),
                userGames = s.userGames.coerceIn(0L, MAX_POINTS_PER_SET),
                opponentGames = s.opponentGames.coerceIn(0L, MAX_POINTS_PER_SET),
            )
        }
        dao.upsertMatch(
            MatchEntity(
                id = id,
                userId = uid,
                opponentId = opponentId,
                opponentName = resolvedOpp1Name,
                opponentClub = resolvedOpp1Club,
                teammateId = cleanTeammateId,
                teammateName = resolvedTeammateName,
                opponent2Id = cleanOpp2Id,
                opponent2Name = resolvedOpp2Name,
                sport = "TENNIS",
                format = format.name,
                surface = surface.name,
                matchDateMillis = matchDateMillis,
                durationMinutes = durationMinutes,
                location = location?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.LOCATION),
                result = result.name,
                decidedByTieBreak = decidedByTieBreak,
                sets = normalizedSets,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
                rating = rating,
                archived = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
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
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (matchId.isBlank() || opponentId.isBlank() || opponentName.isBlank()) {
            throw TennisDomainException.OpponentRequired()
        }
        if (sets.isEmpty() || sets.size > MAX_SETS_PER_MATCH) throw TennisDomainException.InvalidSets()
        if (sets.any { it.userGames == 0L && it.opponentGames == 0L }) throw TennisDomainException.EmptySetScore()
        if (matchDateMillis <= 0L) throw TennisDomainException.InvalidMatchDate()
        if (durationMinutes !in 1L..600L) throw TennisDomainException.InvalidDuration()
        if (rating != null && rating !in 1L..5L) throw TennisDomainException.InvalidRating()

        val cleanTeammateId = teammateId?.takeIf { it.isNotBlank() }
        val cleanOpp2Id = opponent2Id?.takeIf { it.isNotBlank() }
        if (format == MatchFormat.DOUBLES) {
            val selectedIds = listOfNotNull(opponentId, cleanTeammateId, cleanOpp2Id)
            if (selectedIds.size != selectedIds.toSet().size) {
                throw TennisDomainException.DoublesDuplicatePlayer()
            }
        }

        val owner = dao.getMatchOwnerUserId(matchId)
        if (owner != null && owner != uid) {
            throw TennisDomainException.WrongAccountRecord()
        }
        val existing = dao.getMatchOnce(uid, matchId)
        val now = System.currentTimeMillis()
        val opp1Entity = dao.getOpponentOnce(uid, opponentId)
        val teammateEntity = cleanTeammateId?.let { dao.getOpponentOnce(uid, it) }
        val opp2Entity = cleanOpp2Id?.let { dao.getOpponentOnce(uid, it) }
        val resolvedOpp1Name = (opp1Entity?.fullName ?: opponentName).trim().take(FieldLimits.PLAYER_FULL_NAME)
        val resolvedOpp1Club = if (opp1Entity != null) opp1Entity.club else opponentClub?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB)
        val resolvedTeammateName = if (cleanTeammateId != null) {
            (teammateEntity?.fullName ?: teammateName)?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
        } else null
        val resolvedOpp2Name = if (cleanOpp2Id != null) {
            (opp2Entity?.fullName ?: opponent2Name)?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
        } else null
        val normalizedSets = sets.mapIndexed { idx, s ->
            MatchSetItem(
                setNumber = (idx + 1).toLong(),
                userGames = s.userGames.coerceIn(0L, MAX_POINTS_PER_SET),
                opponentGames = s.opponentGames.coerceIn(0L, MAX_POINTS_PER_SET),
            )
        }
        dao.upsertMatch(
            MatchEntity(
                id = matchId,
                userId = uid,
                opponentId = opponentId,
                opponentName = resolvedOpp1Name,
                opponentClub = resolvedOpp1Club,
                teammateId = cleanTeammateId,
                teammateName = resolvedTeammateName,
                opponent2Id = cleanOpp2Id,
                opponent2Name = resolvedOpp2Name,
                sport = "TENNIS",
                format = format.name,
                surface = surface.name,
                matchDateMillis = matchDateMillis,
                durationMinutes = durationMinutes,
                location = location?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.LOCATION),
                result = result.name,
                decidedByTieBreak = decidedByTieBreak,
                sets = normalizedSets,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
                rating = rating,
                archived = existing?.archived ?: false,
                deletedAtMillis = existing?.deletedAtMillis,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setMatchArchived(matchId: String, archived: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        require(matchId.isNotBlank())
        dao.setMatchArchived(uid, matchId, archived, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setMatchesArchived(matchIds: Collection<String>, archived: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val cleanIds = matchIds.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        dao.setMatchesArchivedTransaction(uid, cleanIds, archived, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> = try {
        val uid = requireUserId()
        require(matchId.isNotBlank())
        dao.softDeleteMatch(uid, matchId, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMatches(matchIds: Collection<String>): Result<Unit> = try {
        val uid = requireUserId()
        val cleanIds = matchIds.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        dao.softDeleteMatchesTransaction(uid, cleanIds, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun restoreMatch(matchId: String): Result<Unit> = try {
        val uid = requireUserId()
        require(matchId.isNotBlank())
        dao.restoreMatch(uid, matchId, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteMatchPermanently(matchId: String): Result<Unit> = try {
        val uid = requireUserId()
        require(matchId.isNotBlank())
        dao.deleteMatchPermanently(uid, matchId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun captureUserSnapshot(uid: String): LocalUserSnapshot? = try {
        val currentUid = requireUserId()
        if (uid.isBlank() || currentUid != uid) null else LocalUserSnapshot(
            profile = dao.getUserProfileOnce(uid),
            opponents = dao.getAllOpponentsForUserOnce(uid),
            matches = dao.getAllMatchesForUserOnce(uid),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun restoreUserSnapshot(snapshot: LocalUserSnapshot) {
        val currentUid = requireUserId()
        if (snapshot.profile != null && snapshot.profile.userId != currentUid) {
            throw TennisDomainException.WrongAccountRecord()
        }
        if (snapshot.opponents.any { it.userId != currentUid } ||
            snapshot.matches.any { it.userId != currentUid }
        ) {
            throw TennisDomainException.WrongAccountRecord()
        }
        dao.restoreUserSnapshotTransaction(
            profile = snapshot.profile,
            opponents = snapshot.opponents,
            matches = snapshot.matches,
        )
    }

    suspend fun deleteAllUserDataForUid(uid: String): Result<Unit> = try {
        if (uid.isBlank()) throw TennisDomainException.InvalidUserId()
        val currentUid = requireUserId()
        if (currentUid != uid) throw TennisDomainException.WrongAccountRecord()
        dao.deleteAllUserDataTransaction(uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun exportBackupJson(defaultSurface: CourtSurface): Result<BackupExportBundle> = try {
        val uid = requireUserId()
        val profile = dao.getUserProfileOnce(uid)
        val opponents = dao.getAllOpponentsForUserOnce(uid)
        val matches = dao.getAllMatchesForUserOnce(uid)
        val json = TennisBackupManager.serializeBackup(
            userProfile = profile,
            defaultSurface = defaultSurface,
            opponents = opponents,
            matches = matches,
        )
        Result.success(
            BackupExportBundle(
                json = json,
                playerCount = opponents.size,
                matchCount = matches.size,
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun parseBackupJson(rawJson: String): Result<TennisBackupPayload> = try {
        val uid = requireUserId()
        Result.success(TennisBackupManager.parseBackup(rawJson, uid))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun importBackupPayload(payload: TennisBackupPayload): Result<Unit> = try {
        val uid = requireUserId()
        val profileToSave = payload.userPreferences?.let { prefs ->
            val existing = dao.getUserProfileOnce(uid)
            val now = System.currentTimeMillis()
            UserProfileEntity(
                userId = uid,
                name = prefs.name ?: existing?.name ?: auth.currentUser?.displayName ?: "Tennis Player",
                email = existing?.email ?: auth.currentUser?.email.orEmpty(),
                avatarUrl = existing?.avatarUrl ?: auth.currentUser?.photoUrl?.toString(),
                age = prefs.age ?: existing?.age,
                dominantHand = (prefs.dominantHand ?: existing?.let { DominantHand.fromRaw(it.dominantHand) } ?: DominantHand.RIGHT).name,
                nationality = prefs.nationality ?: existing?.nationality,
                language = (prefs.language ?: existing?.let { AppLanguage.fromRaw(it.language) } ?: AppLanguage.SYSTEM).name,
                theme = (prefs.theme ?: existing?.let { AppTheme.fromRaw(it.theme) } ?: AppTheme.SYSTEM).name,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            )
        }
        dao.importBackupTransaction(
            userId = uid,
            opponents = payload.opponents,
            matches = payload.matches,
            profileToSave = profileToSave,
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L
    }
}
