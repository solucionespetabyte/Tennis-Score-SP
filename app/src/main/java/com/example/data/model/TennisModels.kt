package com.example.data.model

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
            entries.firstOrNull { it.name == raw } ?: WON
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
    val phone: String? = null,
    val birthYear: Long? = null,
    val sport: String = "TENNIS",
    val dominantHand: String = DominantHand.RIGHT.name,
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

    val handEnum: DominantHand get() = DominantHand.fromRaw(dominantHand)
}

data class MatchSetItem(
    val setNumber: Long = 1L,
    val userGames: Long = 0L,
    val opponentGames: Long = 0L,
)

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
    val result: String = MatchResult.WON.name,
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
            val uInit = userDisplayName.trim().firstOrNull()?.uppercaseChar() ?: 'Y'
            val tInit = teammateName?.trim()?.firstOrNull()?.uppercaseChar() ?: '?'
            val o1Init = opponentName.trim().firstOrNull()?.uppercaseChar() ?: '?'
            val o2Init = opponent2Name?.trim()?.firstOrNull()?.uppercaseChar() ?: '?'
            "$uInit/$tInit vs $o1Init/$o2Init"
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
