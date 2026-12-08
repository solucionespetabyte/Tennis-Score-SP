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

    @Query("UPDATE opponents SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE userId = :userId AND id = :opponentId")
    suspend fun softDeleteOpponent(userId: String, opponentId: String, deletedAtMillis: Long)

    @Query("UPDATE opponents SET deletedAtMillis = NULL, updatedAtMillis = :updatedAtMillis WHERE userId = :userId AND id = :opponentId")
    suspend fun restoreOpponent(userId: String, opponentId: String, updatedAtMillis: Long)

    @Query("DELETE FROM opponents WHERE userId = :userId AND id = :opponentId")
    suspend fun deleteOpponentPermanently(userId: String, opponentId: String)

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

    @Query("UPDATE matches SET deletedAtMillis = :deletedAtMillis, updatedAtMillis = :deletedAtMillis WHERE userId = :userId AND id = :matchId")
    suspend fun softDeleteMatch(userId: String, matchId: String, deletedAtMillis: Long)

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

            val mappedOppId = opponentIdRemap[match.opponentId] ?: if (match.opponentId in otherOpponentIds) {
                opponentIdRemap.getOrPut(match.opponentId) {
                    var generated: String
                    do {
                        generated = UUID.randomUUID().toString()
                    } while (generated in usedOpponentIds)
                    usedOpponentIds.add(generated)
                    generated
                }
            } else {
                match.opponentId
            }

            val mappedTeammateId = match.teammateId?.let { tid ->
                opponentIdRemap[tid] ?: if (tid in otherOpponentIds) {
                    opponentIdRemap.getOrPut(tid) {
                        var generated: String
                        do {
                            generated = UUID.randomUUID().toString()
                        } while (generated in usedOpponentIds)
                        usedOpponentIds.add(generated)
                        generated
                    }
                } else {
                    tid
                }
            }

            val mappedOpp2Id = match.opponent2Id?.let { oid ->
                opponentIdRemap[oid] ?: if (oid in otherOpponentIds) {
                    opponentIdRemap.getOrPut(oid) {
                        var generated: String
                        do {
                            generated = UUID.randomUUID().toString()
                        } while (generated in usedOpponentIds)
                        usedOpponentIds.add(generated)
                        generated
                    }
                } else {
                    oid
                }
            }

            match.copy(
                id = targetMatchId,
                userId = userId,
                opponentId = mappedOppId,
                teammateId = mappedTeammateId,
                opponent2Id = mappedOpp2Id,
            )
        }

        if (safeOpponents.isNotEmpty()) {
            upsertOpponents(safeOpponents)
        }
        if (safeMatches.isNotEmpty()) {
            upsertMatches(safeMatches)
        }
        if (profileToSave != null) {
            upsertUserProfile(profileToSave)
        }
    }
}
