package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface TennisDao {

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeUserProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getUserProfileOnce(userId: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM opponents WHERE userId = :userId AND deletedAtMillis IS NULL ORDER BY firstName COLLATE NOCASE ASC, lastName COLLATE NOCASE ASC")
    fun observeOpponents(userId: String): Flow<List<OpponentEntity>>

    @Query("SELECT * FROM opponents WHERE userId = :userId AND deletedAtMillis IS NOT NULL ORDER BY deletedAtMillis DESC")
    fun observeDeletedOpponents(userId: String): Flow<List<OpponentEntity>>

    @Query("SELECT * FROM opponents WHERE userId = :userId")
    suspend fun getAllOpponentsForUserOnce(userId: String): List<OpponentEntity>

    @Query("SELECT * FROM opponents WHERE userId = :userId AND id = :opponentId LIMIT 1")
    suspend fun getOpponentOnce(userId: String, opponentId: String): OpponentEntity?

    @Query("SELECT userId FROM opponents WHERE id = :opponentId LIMIT 1")
    suspend fun getOpponentOwnerUserId(opponentId: String): String?

    @Query("SELECT id FROM opponents WHERE userId != :userId")
    suspend fun getOtherUsersOpponentIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpponent(opponent: OpponentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpponents(opponents: List<OpponentEntity>)

    @Query(
        "UPDATE matches SET opponentName = :fullName, opponentClub = :club, updatedAtMillis = :updatedAtMillis " +
            "WHERE userId = :userId AND opponentId = :opponentId " +
            "AND (opponentName != :fullName OR opponentClub IS NOT :club)"
    )
    suspend fun cascadePrimaryOpponentToMatches(
        userId: String,
        opponentId: String,
        fullName: String,
        club: String?,
        updatedAtMillis: Long,
    )

    @Query(
        "UPDATE matches SET teammateName = :fullName, updatedAtMillis = :updatedAtMillis " +
            "WHERE userId = :userId AND teammateId = :opponentId " +
            "AND teammateName IS NOT :fullName"
    )
    suspend fun cascadeTeammateToMatches(
        userId: String,
        opponentId: String,
        fullName: String,
        updatedAtMillis: Long,
    )

    @Query(
        "UPDATE matches SET opponent2Name = :fullName, updatedAtMillis = :updatedAtMillis " +
            "WHERE userId = :userId AND opponent2Id = :opponentId " +
            "AND opponent2Name IS NOT :fullName"
    )
    suspend fun cascadeSecondOpponentToMatches(
        userId: String,
        opponentId: String,
        fullName: String,
        updatedAtMillis: Long,
    )

    @Transaction
    suspend fun updateOpponentWithMatchesTransaction(opponent: OpponentEntity) {
        upsertOpponent(opponent)
        val fullName = opponent.fullName
        cascadePrimaryOpponentToMatches(
            userId = opponent.userId,
            opponentId = opponent.id,
            fullName = fullName,
            club = opponent.club,
            updatedAtMillis = opponent.updatedAtMillis,
        )
        cascadeTeammateToMatches(
            userId = opponent.userId,
            opponentId = opponent.id,
            fullName = fullName,
            updatedAtMillis = opponent.updatedAtMillis,
        )
        cascadeSecondOpponentToMatches(
            userId = opponent.userId,
            opponentId = opponent.id,
            fullName = fullName,
            updatedAtMillis = opponent.updatedAtMillis,
        )
    }

    @Query(
        "SELECT COUNT(*) FROM matches WHERE userId = :userId " +
            "AND (opponentId = :opponentId OR teammateId = :opponentId OR opponent2Id = :opponentId)"
    )
    suspend fun countMatchesReferencingOpponent(userId: String, opponentId: String): Int

    @Query("UPDATE opponents SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE userId = :userId AND id = :opponentId")
    suspend fun softDeleteOpponent(userId: String, opponentId: String, deletedAtMillis: Long)

    @Transaction
    suspend fun softDeleteOpponentIfUnused(
        userId: String,
        opponentId: String,
        deletedAtMillis: Long,
    ): Int {
        val count = countMatchesReferencingOpponent(userId, opponentId)
        if (count > 0) return count
        softDeleteOpponent(userId, opponentId, deletedAtMillis)
        return 0
    }

    @Query("UPDATE opponents SET deletedAtMillis = NULL, updatedAtMillis = :updatedAtMillis WHERE userId = :userId AND id = :opponentId")
    suspend fun restoreOpponent(userId: String, opponentId: String, updatedAtMillis: Long)

    @Query("DELETE FROM opponents WHERE userId = :userId AND id = :opponentId")
    suspend fun deleteOpponentPermanently(userId: String, opponentId: String)

    @Transaction
    suspend fun deleteOpponentPermanentlyIfUnused(
        userId: String,
        opponentId: String,
    ): Int {
        val count = countMatchesReferencingOpponent(userId, opponentId)
        if (count > 0) return count
        deleteOpponentPermanently(userId, opponentId)
        return 0
    }

    @Query("DELETE FROM opponents WHERE userId = :userId AND deletedAtMillis IS NOT NULL AND deletedAtMillis < :cutoffMillis")
    suspend fun purgeExpiredOpponents(userId: String, cutoffMillis: Long)

    @Query("SELECT * FROM matches WHERE userId = :userId AND deletedAtMillis IS NULL ORDER BY matchDateMillis DESC, createdAtMillis DESC")
    fun observeMatches(userId: String): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE userId = :userId AND deletedAtMillis IS NOT NULL ORDER BY deletedAtMillis DESC")
    fun observeDeletedMatches(userId: String): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE userId = :userId")
    suspend fun getAllMatchesForUserOnce(userId: String): List<MatchEntity>

    @Query("SELECT * FROM matches WHERE userId = :userId AND id = :matchId LIMIT 1")
    suspend fun getMatchOnce(userId: String, matchId: String): MatchEntity?

    @Query("SELECT userId FROM matches WHERE id = :matchId LIMIT 1")
    suspend fun getMatchOwnerUserId(matchId: String): String?

    @Query("SELECT id FROM matches WHERE userId != :userId")
    suspend fun getOtherUsersMatchIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatch(match: MatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatches(matches: List<MatchEntity>)

    @Query("UPDATE matches SET archived = :archived, updatedAtMillis = :updatedAtMillis WHERE userId = :userId AND id = :matchId")
    suspend fun setMatchArchived(userId: String, matchId: String, archived: Boolean, updatedAtMillis: Long)

    @Query("UPDATE matches SET archived = :archived, updatedAtMillis = :updatedAtMillis WHERE userId = :userId AND id IN (:matchIds)")
    suspend fun setMatchesArchivedBatch(userId: String, matchIds: List<String>, archived: Boolean, updatedAtMillis: Long)

    @Transaction
    suspend fun setMatchesArchivedTransaction(userId: String, matchIds: List<String>, archived: Boolean, updatedAtMillis: Long) {
        matchIds.distinct().chunked(500).forEach { chunk ->
            setMatchesArchivedBatch(userId, chunk, archived, updatedAtMillis)
        }
    }

    @Query("UPDATE matches SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE userId = :userId AND id = :matchId")
    suspend fun softDeleteMatch(userId: String, matchId: String, deletedAtMillis: Long)

    @Query("UPDATE matches SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE userId = :userId AND id IN (:matchIds)")
    suspend fun softDeleteMatchesBatch(userId: String, matchIds: List<String>, deletedAtMillis: Long)

    @Transaction
    suspend fun softDeleteMatchesTransaction(userId: String, matchIds: List<String>, deletedAtMillis: Long) {
        matchIds.distinct().chunked(500).forEach { chunk ->
            softDeleteMatchesBatch(userId, chunk, deletedAtMillis)
        }
    }

    @Query("UPDATE matches SET deletedAtMillis = NULL, updatedAtMillis = :updatedAtMillis WHERE userId = :userId AND id = :matchId")
    suspend fun restoreMatch(userId: String, matchId: String, updatedAtMillis: Long)

    @Query("DELETE FROM matches WHERE userId = :userId AND id = :matchId")
    suspend fun deleteMatchPermanently(userId: String, matchId: String)

    @Query("DELETE FROM matches WHERE userId = :userId AND deletedAtMillis IS NOT NULL AND deletedAtMillis < :cutoffMillis")
    suspend fun purgeExpiredMatches(userId: String, cutoffMillis: Long)

    @Query("DELETE FROM matches WHERE userId = :userId")
    suspend fun deleteAllMatchesForUser(userId: String)

    @Query("DELETE FROM opponents WHERE userId = :userId")
    suspend fun deleteAllOpponentsForUser(userId: String)

    @Query("DELETE FROM user_profiles WHERE userId = :userId")
    suspend fun deleteUserProfile(userId: String)

    @Transaction
    suspend fun ensureUserProfileTransaction(
        userId: String,
        cutoffMillis: Long,
        defaultProfile: UserProfileEntity,
    ) {
        purgeExpiredOpponents(userId, cutoffMillis)
        purgeExpiredMatches(userId, cutoffMillis)
        if (getUserProfileOnce(userId) == null) {
            upsertUserProfile(defaultProfile)
        }
    }

    @Transaction
    suspend fun deleteAllUserDataTransaction(userId: String) {
        deleteAllMatchesForUser(userId)
        deleteAllOpponentsForUser(userId)
        deleteUserProfile(userId)
    }

    @Transaction
    suspend fun restoreUserSnapshotTransaction(
        profile: UserProfileEntity?,
        opponents: List<OpponentEntity>,
        matches: List<MatchEntity>,
    ) {
        if (profile != null) {
            upsertUserProfile(profile)
        }
        if (opponents.isNotEmpty()) {
            upsertOpponents(opponents)
        }
        if (matches.isNotEmpty()) {
            upsertMatches(matches)
        }
    }

    @Transaction
    suspend fun importBackupTransaction(
        userId: String,
        opponents: List<OpponentEntity>,
        matches: List<MatchEntity>,
        profileToSave: UserProfileEntity?,
    ) {
        val otherOpponentIds = getOtherUsersOpponentIds(userId).toHashSet()
        val otherMatchIds = getOtherUsersMatchIds(userId).toHashSet()
        val usedOpponentIds = HashSet(otherOpponentIds)
        val opponentIdRemap = HashMap<String, String>()

        val safeOpponents = opponents.map { opp ->
            val targetId = if (opp.id in usedOpponentIds) {
                var generated: String
                do {
                    generated = UUID.randomUUID().toString()
                } while (generated in usedOpponentIds)
                opponentIdRemap[opp.id] = generated
                generated
            } else {
                opp.id
            }
            usedOpponentIds.add(targetId)
            opp.copy(id = targetId, userId = userId)
        }

        fun resolveOpponentId(rawId: String): String {
            opponentIdRemap[rawId]?.let { return it }
            if (rawId !in otherOpponentIds) return rawId
            var generated: String
            do {
                generated = UUID.randomUUID().toString()
            } while (generated in usedOpponentIds)
            usedOpponentIds.add(generated)
            opponentIdRemap[rawId] = generated
            return generated
        }

        val usedMatchIds = HashSet(otherMatchIds)
        val safeMatches = matches.map { match ->
            val targetMatchId = if (match.id in usedMatchIds) {
                var generated: String
                do {
                    generated = UUID.randomUUID().toString()
                } while (generated in usedMatchIds)
                generated
            } else {
                match.id
            }
            usedMatchIds.add(targetMatchId)

            match.copy(
                id = targetMatchId,
                userId = userId,
                opponentId = resolveOpponentId(match.opponentId),
                teammateId = match.teammateId?.let(::resolveOpponentId),
                opponent2Id = match.opponent2Id?.let(::resolveOpponentId),
            )
        }

        if (safeOpponents.isNotEmpty()) {
            upsertOpponents(safeOpponents)
        }
        if (safeMatches.isNotEmpty()) {
            upsertMatches(safeMatches)
        }
        for (opp in safeOpponents) {
            val fullName = opp.fullName
            cascadePrimaryOpponentToMatches(
                userId = userId,
                opponentId = opp.id,
                fullName = fullName,
                club = opp.club,
                updatedAtMillis = opp.updatedAtMillis,
            )
            cascadeTeammateToMatches(
                userId = userId,
                opponentId = opp.id,
                fullName = fullName,
                updatedAtMillis = opp.updatedAtMillis,
            )
            cascadeSecondOpponentToMatches(
                userId = userId,
                opponentId = opp.id,
                fullName = fullName,
                updatedAtMillis = opp.updatedAtMillis,
            )
        }
        if (profileToSave != null) {
            upsertUserProfile(profileToSave)
        }
    }
}
