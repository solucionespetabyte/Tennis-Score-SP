package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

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
}
