package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.data.model.FieldLimits
import com.example.data.model.MatchRecord
import com.example.data.model.MatchSetItem
import com.example.data.model.Opponent
import com.example.data.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val email: String,
    val avatarUrl: String?,
    val age: Long?,
    val dominantHand: String,
    val nationality: String? = null,
    val language: String,
    val theme: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        name = name,
        email = email,
        avatarUrl = avatarUrl,
        age = age,
        dominantHand = dominantHand,
        nationality = nationality,
        language = language,
        theme = theme,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(
    tableName = "opponents",
    indices = [Index(value = ["userId"])],
)
data class OpponentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val firstName: String,
    val lastName: String,
    val club: String?,
    val nationality: String? = null,
    val notes: String?,
    val deletedAtMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    val fullName: String
        get() = listOf(firstName.trim(), lastName.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .take(FieldLimits.PLAYER_FULL_NAME)

    fun toDomain(): Opponent = Opponent(
        id = id,
        userId = userId,
        firstName = firstName,
        lastName = lastName,
        club = club,
        nationality = nationality,
        notes = notes,
        deletedAtMillis = deletedAtMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

@Entity(
    tableName = "matches",
    indices = [
        Index(value = ["userId", "matchDateMillis"]),
        Index(value = ["opponentId"]),
        Index(value = ["teammateId"]),
        Index(value = ["opponent2Id"]),
    ],
)
data class MatchEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val opponentId: String,
    val opponentName: String,
    val opponentClub: String?,
    val teammateId: String?,
    val teammateName: String?,
    val opponent2Id: String?,
    val opponent2Name: String?,
    val sport: String,
    val format: String,
    val surface: String,
    val matchDateMillis: Long,
    val durationMinutes: Long,
    val location: String?,
    val result: String,
    val decidedByTieBreak: Boolean = false,
    val sets: List<MatchSetItem>,
    val notes: String?,
    val rating: Long?,
    val archived: Boolean,
    val deletedAtMillis: Long? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    fun toDomain(): MatchRecord = MatchRecord(
        id = id,
        userId = userId,
        opponentId = opponentId,
        opponentName = opponentName,
        opponentClub = opponentClub,
        teammateId = teammateId,
        teammateName = teammateName,
        opponent2Id = opponent2Id,
        opponent2Name = opponent2Name,
        sport = sport,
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
        archived = archived,
        deletedAtMillis = deletedAtMillis,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}

class MatchSetTypeConverter {
    @TypeConverter
    fun fromSetsList(sets: List<MatchSetItem>?): String {
        val arr = JSONArray()
        sets.orEmpty().forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("setNumber", s.setNumber)
                    put("userGames", s.userGames)
                    put("opponentGames", s.opponentGames)
                }
            )
        }
        return arr.toString()
    }

    @TypeConverter
    fun toSetsList(raw: String?): List<MatchSetItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        MatchSetItem(
                            setNumber = obj.optLong("setNumber", (i + 1).toLong()),
                            userGames = obj.optLong("userGames", 0L),
                            opponentGames = obj.optLong("opponentGames", 0L),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
