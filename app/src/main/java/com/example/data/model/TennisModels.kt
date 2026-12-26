package com.example.data.model

import java.util.Locale

enum class DominantHand {
    RIGHT,
    LEFT,
    UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): DominantHand =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    EN("en"),
    ES("es");

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }

    fun toLocale(systemLocale: Locale = Locale.getDefault()): Locale =
        tag?.let { Locale.forLanguageTag(it) } ?: systemLocale
}

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): AppTheme =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class LightColorTheme {
    AQUA_SPLASH;

    companion object {
        fun fromRaw(raw: String?): LightColorTheme =
            entries.firstOrNull { it.name == raw } ?: AQUA_SPLASH
    }
}

enum class MatchFormat {
    SINGLES,
    DOUBLES;

    companion object {
        fun fromRaw(raw: String?): MatchFormat =
            entries.firstOrNull { it.name == raw } ?: SINGLES
    }
}

enum class CourtSurface {
    HARD,
    CLAY,
    GRASS,
    OTHER;

    companion object {
        fun fromRaw(raw: String?): CourtSurface =
            entries.firstOrNull { it.name == raw } ?: HARD
    }
}

enum class MatchResult {
    WON,
    LOST,
    TIED,
    INCOMPLETE;

    companion object {
        fun fromRaw(raw: String?): MatchResult =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: INCOMPLETE
    }
}

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val age: Long? = null,
    val dominantHand: String = DominantHand.RIGHT.name,
    val nationality: String? = null,
    val language: String = AppLanguage.SYSTEM.name,
    val theme: String = AppTheme.SYSTEM.name,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val handEnum: DominantHand get() = DominantHand.fromRaw(dominantHand)
    val languageEnum: AppLanguage get() = AppLanguage.fromRaw(language)
    val themeEnum: AppTheme get() = AppTheme.fromRaw(theme)
}

data class Opponent(
    val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val club: String? = null,
    val nationality: String? = null,
    val notes: String? = null,
    val deletedAtMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val fullName: String
        get() = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")

    val initials: String
        get() {
            val f = firstName.trim().firstOrNull()?.uppercaseChar()
            val l = lastName.trim().firstOrNull()?.uppercaseChar()
            return buildString {
                if (f != null) append(f)
                if (l != null) append(l)
            }.ifEmpty { "?" }
        }
}

data class MatchSetItem(
    val setNumber: Long = 1L,
    val userGames: Long = 0L,
    val opponentGames: Long = 0L,
)

const val MAX_SETS_PER_MATCH = 5
const val MAX_POINTS_PER_SET = 70L

fun formatFirstAndLastInitial(fullName: String, fallback: String = "?"): String {
    val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.isEmpty()) return fallback
    val first = parts.first().replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase() else ch.toString()
    }
    if (parts.size == 1) return first
    val lastInitial = parts.last().first().uppercaseChar()
    return "$first $lastInitial."
}

private val firstAndLastInitialSuffixRegex = Regex("^(.+?)(\\s+\\p{L}\\.)$")

fun splitFirstAndLastInitialSuffix(formattedName: String): Pair<String, String?> {
    val trimmed = formattedName.trim()
    val match = firstAndLastInitialSuffixRegex.matchEntire(trimmed)
    return if (match != null) {
        match.groupValues[1] to match.groupValues[2]
    } else {
        formattedName to null
    }
}

data class MatchRecord(
    val id: String = "",
    val userId: String = "",
    val opponentId: String = "",
    val opponentName: String = "",
    val opponentClub: String? = null,
    val teammateId: String? = null,
    val teammateName: String? = null,
    val opponent2Id: String? = null,
    val opponent2Name: String? = null,
    val sport: String = "TENNIS",
    val format: String = MatchFormat.SINGLES.name,
    val surface: String = CourtSurface.HARD.name,
    val matchDateMillis: Long = 0L,
    val durationMinutes: Long = 60L,
    val location: String? = null,
    val result: String = MatchResult.INCOMPLETE.name,
    val decidedByTieBreak: Boolean = false,
    val sets: List<MatchSetItem> = emptyList(),
    val notes: String? = null,
    val rating: Long? = null,
    val archived: Boolean = false,
    val deletedAtMillis: Long? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val formatEnum: MatchFormat get() = MatchFormat.fromRaw(format)
    val surfaceEnum: CourtSurface get() = CourtSurface.fromRaw(surface)
    val resultEnum: MatchResult get() = MatchResult.fromRaw(result)

    val scoreSummary: String
        get() = sets.sortedBy { it.setNumber }.joinToString("  ") { "${it.userGames}-${it.opponentGames}" }

    fun displayTitle(userDisplayName: String): String {
        return if (formatEnum == MatchFormat.DOUBLES) {
            val youShort = formatFirstAndLastInitial(userDisplayName, fallback = "You")
            val tShort = formatFirstAndLastInitial(teammateName.orEmpty(), fallback = "?")
            val o1Short = formatFirstAndLastInitial(opponentName, fallback = "?")
            val o2Short = formatFirstAndLastInitial(opponent2Name.orEmpty(), fallback = "?")
            "$youShort / $tShort vs $o1Short / $o2Short"
        } else {
            opponentName
        }
    }

    fun doublesDetailSubtitle(userDisplayName: String): String {
        val youName = userDisplayName.ifBlank { "You" }
        val team = listOfNotNull(youName, teammateName?.takeIf { it.isNotBlank() }).joinToString(" / ")
        val opps = listOfNotNull(opponentName.takeIf { it.isNotBlank() }, opponent2Name?.takeIf { it.isNotBlank() }).joinToString(" / ")
        return "$team vs $opps"
    }
}
