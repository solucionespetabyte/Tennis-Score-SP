package com.example.data.local

import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.MatchFormat
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import org.json.JSONArray
import org.json.JSONObject

data class BackupUserPreferences(
    val name: String?,
    val age: Long?,
    val dominantHand: DominantHand?,
    val language: AppLanguage?,
    val theme: AppTheme?,
    val defaultSurface: CourtSurface?,
)

data class TennisBackupPayload(
    val version: Int = BACKUP_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val userPreferences: BackupUserPreferences?,
    val opponents: List<OpponentEntity>,
    val matches: List<MatchEntity>,
) {
    companion object {
        const val BACKUP_SCHEMA_VERSION = 1
    }
}

data class BackupExportBundle(
    val json: String,
    val playerCount: Int,
    val matchCount: Int,
)

object TennisBackupManager {

    fun serializeBackup(
        userProfile: UserProfileEntity?,
        defaultSurface: CourtSurface,
        opponents: List<OpponentEntity>,
        matches: List<MatchEntity>,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): String {
        val root = JSONObject().apply {
            put("app", "TennisScoreSP")
            put("version", TennisBackupPayload.BACKUP_SCHEMA_VERSION)
            put("exportedAtMillis", exportedAtMillis)
            if (userProfile != null) {
                put(
                    "userProfile",
                    JSONObject().apply {
                        put("name", userProfile.name)
                        if (userProfile.age != null) put("age", userProfile.age) else put("age", JSONObject.NULL)
                        put("dominantHand", userProfile.dominantHand)
                        put("language", userProfile.language)
                        put("theme", userProfile.theme)
                        put("defaultSurface", defaultSurface.name)
                    },
                )
            }
            put(
                "opponents",
                JSONArray().apply {
                    opponents.forEach { opp ->
                        put(
                            JSONObject().apply {
                                put("id", opp.id)
                                put("firstName", opp.firstName)
                                put("lastName", opp.lastName)
                                putNullableString("club", opp.club)
                                putNullableString("notes", opp.notes)
                                putNullableLong("deletedAtMillis", opp.deletedAtMillis)
                                put("createdAtMillis", opp.createdAtMillis)
                                put("updatedAtMillis", opp.updatedAtMillis)
                            },
                        )
                    }
                },
            )
            put(
                "matches",
                JSONArray().apply {
                    matches.forEach { match ->
                        put(
                            JSONObject().apply {
                                put("id", match.id)
                                put("opponentId", match.opponentId)
                                put("opponentName", match.opponentName)
                                putNullableString("opponentClub", match.opponentClub)
                                putNullableString("teammateId", match.teammateId)
                                putNullableString("teammateName", match.teammateName)
                                putNullableString("opponent2Id", match.opponent2Id)
                                putNullableString("opponent2Name", match.opponent2Name)
                                put("sport", match.sport)
                                put("format", match.format)
                                put("surface", match.surface)
                                put("matchDateMillis", match.matchDateMillis)
                                put("durationMinutes", match.durationMinutes)
                                putNullableString("location", match.location)
                                put("result", match.result)
                                put("decidedByTieBreak", match.decidedByTieBreak)
                                put(
                                    "sets",
                                    JSONArray().apply {
                                        match.sets.sortedBy { it.setNumber }.forEach { setItem ->
                                            put(
                                                JSONObject().apply {
                                                    put("setNumber", setItem.setNumber)
                                                    put("userGames", setItem.userGames)
                                                    put("opponentGames", setItem.opponentGames)
                                                },
                                            )
                                        }
                                    },
                                )
                                putNullableString("notes", match.notes)
                                putNullableLong("rating", match.rating)
                                put("archived", match.archived)
                                putNullableLong("deletedAtMillis", match.deletedAtMillis)
                                put("createdAtMillis", match.createdAtMillis)
                                put("updatedAtMillis", match.updatedAtMillis)
                            },
                        )
                    }
                },
            )
        }
        return root.toString(2)
    }

    fun parseBackup(rawJson: String, targetUserId: String): TennisBackupPayload {
        require(rawJson.isNotBlank()) { "Backup file is empty" }
        val root = JSONObject(rawJson)
        require(root.has("opponents") || root.has("matches")) { "Invalid TennisScoreSP backup format" }

        val version = root.optInt("version", 1)
        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val prefs = root.optJSONObject("userProfile")?.let { obj ->
            BackupUserPreferences(
                name = obj.optNullableString("name")?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                age = obj.optNullableLong("age")?.takeIf { it in 5L..120L },
                dominantHand = obj.optNullableString("dominantHand")?.let { DominantHand.fromRaw(it) },
                language = obj.optNullableString("language")?.let { AppLanguage.fromRaw(it) },
                theme = obj.optNullableString("theme")?.let { AppTheme.fromRaw(it) },
                defaultSurface = obj.optNullableString("defaultSurface")?.let { CourtSurface.fromRaw(it) },
            )
        }

        val now = System.currentTimeMillis()

        val opponentsArr = root.optJSONArray("opponents") ?: JSONArray()
        val opponents = buildList {
            for (i in 0 until opponentsArr.length()) {
                val obj = opponentsArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val firstName = obj.optString("firstName", "").trim().take(50)
                if (id.isEmpty() || firstName.isEmpty()) continue
                add(
                    OpponentEntity(
                        id = id,
                        userId = targetUserId,
                        firstName = firstName,
                        lastName = obj.optString("lastName", "").trim().take(50),
                        club = obj.optNullableString("club")?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                        notes = obj.optNullableString("notes")?.trim()?.takeIf { it.isNotEmpty() }?.take(2000),
                        deletedAtMillis = obj.optNullableLong("deletedAtMillis"),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                    ),
                )
            }
        }

        val matchesArr = root.optJSONArray("matches") ?: JSONArray()
        val matches = buildList {
            for (i in 0 until matchesArr.length()) {
                val obj = matchesArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val oppId = obj.optString("opponentId", "").trim()
                val oppName = obj.optString("opponentName", "").trim().take(105)
                if (id.isEmpty() || oppId.isEmpty() || oppName.isEmpty()) continue

                val setsArr = obj.optJSONArray("sets") ?: JSONArray()
                val parsedSets = buildList {
                    for (j in 0 until setsArr.length()) {
                        val sObj = setsArr.optJSONObject(j) ?: continue
                        add(
                            MatchSetItem(
                                setNumber = sObj.optLong("setNumber", (j + 1).toLong()).coerceAtLeast(1L),
                                userGames = sObj.optLong("userGames", 0L).coerceIn(0L, 99L),
                                opponentGames = sObj.optLong("opponentGames", 0L).coerceIn(0L, 99L),
                            ),
                        )
                    }
                }.ifEmpty { listOf(MatchSetItem(1L, 0L, 0L)) }

                val format = MatchFormat.fromRaw(obj.optString("format", MatchFormat.SINGLES.name)).name
                val surface = CourtSurface.fromRaw(obj.optString("surface", CourtSurface.HARD.name)).name
                val result = MatchResult.fromRaw(obj.optString("result", MatchResult.WON.name)).name

                add(
                    MatchEntity(
                        id = id,
                        userId = targetUserId,
                        opponentId = oppId,
                        opponentName = oppName,
                        opponentClub = obj.optNullableString("opponentClub")?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                        teammateId = obj.optNullableString("teammateId")?.trim()?.takeIf { it.isNotEmpty() },
                        teammateName = obj.optNullableString("teammateName")?.trim()?.takeIf { it.isNotEmpty() }?.take(105),
                        opponent2Id = obj.optNullableString("opponent2Id")?.trim()?.takeIf { it.isNotEmpty() },
                        opponent2Name = obj.optNullableString("opponent2Name")?.trim()?.takeIf { it.isNotEmpty() }?.take(105),
                        sport = obj.optString("sport", "TENNIS").ifBlank { "TENNIS" },
                        format = format,
                        surface = surface,
                        matchDateMillis = obj.optLong("matchDateMillis", now),
                        durationMinutes = obj.optLong("durationMinutes", 60L).coerceIn(1L, 600L),
                        location = obj.optNullableString("location")?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                        result = result,
                        decidedByTieBreak = obj.optBoolean("decidedByTieBreak", false),
                        sets = parsedSets,
                        notes = obj.optNullableString("notes")?.trim()?.takeIf { it.isNotEmpty() }?.take(2000),
                        rating = obj.optNullableLong("rating")?.takeIf { it in 1L..5L },
                        archived = obj.optBoolean("archived", false),
                        deletedAtMillis = obj.optNullableLong("deletedAtMillis"),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                    ),
                )
            }
        }

        return TennisBackupPayload(
            version = version,
            exportedAtMillis = exportedAt,
            userPreferences = prefs,
            opponents = opponents,
            matches = matches,
        )
    }

    private fun JSONObject.putNullableString(key: String, value: String?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.putNullableLong(key: String, value: Long?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it != "null" }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key)
    }
}
