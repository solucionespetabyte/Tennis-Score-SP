package com.example.data.local

import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.FieldLimits
import com.example.data.model.MAX_POINTS_PER_SET
import com.example.data.model.MAX_SETS_PER_MATCH
import com.example.data.model.MatchFormat
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.normalizeCountryCode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class BackupUserPreferences(
    val name: String?,
    val age: Long?,
    val dominantHand: DominantHand?,
    val nationality: String? = null,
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

    const val MAX_BACKUP_FILE_BYTES = 5 * 1024 * 1024
    private const val MAX_OPPONENTS = 5_000
    private const val MAX_MATCHES = 5_000
    private val ROUTE_SAFE_ID_REGEX = Regex("^[A-Za-z0-9._-]{1,128}$")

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
                        putNullableString("nationality", userProfile.nationality)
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
                                putNullableString("nationality", opp.nationality)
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
        require(rawJson.length <= MAX_BACKUP_FILE_BYTES) { "Backup file exceeds maximum allowed size" }

        val root = JSONObject(rawJson)
        require(root.has("opponents") || root.has("matches")) { "Invalid TennisScoreSP backup format" }

        val version = root.optInt("version", 1)
        val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

        val prefs = root.optJSONObject("userProfile")?.let { obj ->
            BackupUserPreferences(
                name = obj.optNullableString("name")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PROFILE_NAME),
                age = obj.optNullableLong("age")?.takeIf { it in 5L..120L },
                dominantHand = obj.optNullableString("dominantHand")?.let { DominantHand.fromRaw(it) },
                nationality = normalizeCountryCode(obj.optNullableString("nationality")),
                language = obj.optNullableString("language")?.let { AppLanguage.fromRaw(it) },
                theme = obj.optNullableString("theme")?.let { AppTheme.fromRaw(it) },
                defaultSurface = obj.optNullableString("defaultSurface")?.let { CourtSurface.fromRaw(it) },
            )
        }

        val now = System.currentTimeMillis()
        val opponentIdRemap = HashMap<String, String>()
        val usedOpponentIds = HashSet<String>()

        fun mapPlayerId(rawId: String): String {
            opponentIdRemap[rawId]?.let { return it }
            val candidate = if (isRouteSafeId(rawId) && rawId !in usedOpponentIds) {
                rawId
            } else {
                var generated: String
                do {
                    generated = UUID.randomUUID().toString()
                } while (generated in usedOpponentIds)
                generated
            }
            opponentIdRemap[rawId] = candidate
            usedOpponentIds.add(candidate)
            return candidate
        }

        val opponentsArr = root.optJSONArray("opponents") ?: JSONArray()
        require(opponentsArr.length() <= MAX_OPPONENTS) { "Backup exceeds maximum player count" }
        val seenRawOpponentIds = HashSet<String>()
        val opponents = buildList {
            for (i in 0 until opponentsArr.length()) {
                val obj = opponentsArr.optJSONObject(i) ?: continue
                val rawId = obj.optString("id", "").trim()
                val firstName = obj.optString("firstName", "").trim().take(FieldLimits.PLAYER_FIRST_NAME)
                if (rawId.isEmpty() || firstName.isEmpty() || !seenRawOpponentIds.add(rawId)) continue

                val safeId = mapPlayerId(rawId)
                add(
                    OpponentEntity(
                        id = safeId,
                        userId = targetUserId,
                        firstName = firstName,
                        lastName = obj.optString("lastName", "").trim().take(FieldLimits.PLAYER_LAST_NAME),
                        club = obj.optNullableString("club")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB),
                        nationality = normalizeCountryCode(obj.optNullableString("nationality")),
                        notes = obj.optNullableString("notes")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
                        deletedAtMillis = obj.optNullableLong("deletedAtMillis"),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                    ),
                )
            }
        }

        val matchesArr = root.optJSONArray("matches") ?: JSONArray()
        require(matchesArr.length() <= MAX_MATCHES) { "Backup exceeds maximum match count" }
        val usedMatchIds = HashSet<String>()
        val matches = buildList {
            for (i in 0 until matchesArr.length()) {
                val obj = matchesArr.optJSONObject(i) ?: continue
                val rawId = obj.optString("id", "").trim()
                val rawOppId = obj.optString("opponentId", "").trim()
                val oppName = obj.optString("opponentName", "").trim().take(FieldLimits.PLAYER_FULL_NAME)
                if (rawId.isEmpty() || rawOppId.isEmpty() || oppName.isEmpty()) continue

                val safeMatchId = if (isRouteSafeId(rawId) && rawId !in usedMatchIds) {
                    rawId
                } else {
                    var generated: String
                    do {
                        generated = UUID.randomUUID().toString()
                    } while (generated in usedMatchIds)
                    generated
                }
                usedMatchIds.add(safeMatchId)

                val safeOppId = mapPlayerId(rawOppId)
                val rawTeammateId = obj.optNullableString("teammateId")?.trim()?.takeIf { it.isNotEmpty() }
                val rawOpp2Id = obj.optNullableString("opponent2Id")?.trim()?.takeIf { it.isNotEmpty() }

                val format = MatchFormat.fromRaw(obj.optString("format", MatchFormat.SINGLES.name)).name
                val mappedTeammateId = rawTeammateId?.let(::mapPlayerId)?.takeIf { it != safeOppId }
                val mappedOpp2Id = rawOpp2Id?.let(::mapPlayerId)?.takeIf {
                    it != safeOppId && it != mappedTeammateId
                }

                val setsArr = obj.optJSONArray("sets") ?: JSONArray()
                val rawSets = buildList {
                    val limit = minOf(setsArr.length(), MAX_SETS_PER_MATCH)
                    for (j in 0 until limit) {
                        val sObj = setsArr.optJSONObject(j) ?: continue
                        add(
                            MatchSetItem(
                                setNumber = sObj.optLong("setNumber", (j + 1).toLong()).coerceAtLeast(1L),
                                userGames = sObj.optLong("userGames", 0L).coerceIn(0L, MAX_POINTS_PER_SET),
                                opponentGames = sObj.optLong("opponentGames", 0L).coerceIn(0L, MAX_POINTS_PER_SET),
                            ),
                        )
                    }
                }.ifEmpty { listOf(MatchSetItem(1L, 0L, 0L)) }
                val parsedSets = rawSets.mapIndexed { idx, s -> s.copy(setNumber = (idx + 1).toLong()) }

                val surface = CourtSurface.fromRaw(obj.optString("surface", CourtSurface.HARD.name)).name
                val result = MatchResult.fromRaw(obj.optNullableString("result")).name
                val rawDateMillis = obj.optLong("matchDateMillis", now)
                val safeDateMillis = if (rawDateMillis > 0L) rawDateMillis else now

                add(
                    MatchEntity(
                        id = safeMatchId,
                        userId = targetUserId,
                        opponentId = safeOppId,
                        opponentName = oppName,
                        opponentClub = obj.optNullableString("opponentClub")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.CLUB),
                        teammateId = mappedTeammateId,
                        teammateName = if (mappedTeammateId != null) {
                            obj.optNullableString("teammateName")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
                        } else {
                            null
                        },
                        opponent2Id = mappedOpp2Id,
                        opponent2Name = if (mappedOpp2Id != null) {
                            obj.optNullableString("opponent2Name")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.PLAYER_FULL_NAME)
                        } else {
                            null
                        },
                        sport = "TENNIS",
                        format = format,
                        surface = surface,
                        matchDateMillis = safeDateMillis,
                        durationMinutes = obj.optLong("durationMinutes", 60L).coerceIn(1L, 600L),
                        location = obj.optNullableString("location")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.LOCATION),
                        result = result,
                        decidedByTieBreak = obj.optBoolean("decidedByTieBreak", false),
                        sets = parsedSets,
                        notes = obj.optNullableString("notes")?.trim()?.takeIf { it.isNotEmpty() }?.take(FieldLimits.NOTES),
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

    private fun isRouteSafeId(id: String): Boolean {
        if (id == "." || id == "..") return false
        return ROUTE_SAFE_ID_REGEX.matches(id)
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
