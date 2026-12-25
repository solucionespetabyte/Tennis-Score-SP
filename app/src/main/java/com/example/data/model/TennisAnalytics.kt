package com.example.data.model

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class RecordSummary(
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val tiesOrIncomplete: Int = 0,
    val winRatePercent: Int = 0,
)

data class HeadToHeadSummary(
    val opponent: Opponent,
    val totalMatches: Int,
    val wins: Int,
    val losses: Int,
    val ties: Int,
    val winRatePercent: Int,
    val lastMatchMillis: Long?,
    val currentStreakLabel: String,
) {
    val leadDiff: Int get() = wins - losses
    val recordText: String get() = "$wins - $losses"
}

data class SurfacePerformance(
    val surface: CourtSurface,
    val matches: Int,
    val wins: Int,
    val losses: Int,
    val winRatePercent: Int,
)

data class PeriodActivity(
    val label: String,
    val matches: Int,
    val wins: Int,
)

data class CurrentYearComparison(
    val year: Int,
    val currentYearSummary: RecordSummary,
    val allTimeSummary: RecordSummary,
    val deltaPercent: Int,
)

data class AdvancedAnalytics(
    val summary: RecordSummary,
    val recentForm: List<MatchResult>,
    val surfaceStats: List<SurfacePerformance>,
    val currentWinStreak: Int,
    val longestWinStreak: Int,
    val mostPlayedOpponent: HeadToHeadSummary?,
    val mostDefeatedOpponent: HeadToHeadSummary?,
    val toughestOpponent: HeadToHeadSummary?,
    val bestSurface: SurfacePerformance?,
    val worstSurface: SurfacePerformance?,
    val averageDurationMinutes: Int,
    val monthlyActivity: List<PeriodActivity>,
    val yearlyActivity: List<PeriodActivity>,
    val currentYearComparison: CurrentYearComparison? = null,
)

object TennisAnalytics {

    fun determineResult(sets: List<MatchSetItem>, forceIncomplete: Boolean): MatchResult {
        if (forceIncomplete) return MatchResult.INCOMPLETE
        if (sets.isEmpty()) return MatchResult.INCOMPLETE
        var userSets = 0
        var oppSets = 0
        for (s in sets) {
            if (s.userGames > s.opponentGames) userSets++
            else if (s.opponentGames > s.userGames) oppSets++
        }
        return when {
            userSets > oppSets -> MatchResult.WON
            oppSets > userSets -> MatchResult.LOST
            else -> MatchResult.TIED
        }
    }

    fun canDecideByTieBreak(sets: List<MatchSetItem>, forceIncomplete: Boolean): Boolean {
        if (forceIncomplete) return false
        val result = determineResult(sets, forceIncomplete = false)
        if (result != MatchResult.WON && result != MatchResult.LOST) return false
        return sets.none { it.userGames == 6L && it.opponentGames == 6L }
    }

    fun computeRecordSummary(matches: List<MatchRecord>): RecordSummary {
        val active = matches.filter { !it.archived }
        val wins = active.count { it.resultEnum == MatchResult.WON }
        val losses = active.count { it.resultEnum == MatchResult.LOST }
        val tiesOrIncomplete = active.size - wins - losses
        val decided = wins + losses
        val winRate = if (decided > 0) ((wins.toFloat() / decided.toFloat()) * 100f).roundToInt() else 0
        return RecordSummary(
            totalMatches = active.size,
            wins = wins,
            losses = losses,
            tiesOrIncomplete = tiesOrIncomplete,
            winRatePercent = winRate,
        )
    }

    fun computeHeadToHead(opponent: Opponent, allMatches: List<MatchRecord>): HeadToHeadSummary {
        val vsMatches = allMatches
            .filter { !it.archived && (it.opponentId == opponent.id || it.opponent2Id == opponent.id) }
            .sortedByDescending { it.matchDateMillis }
        return computeHeadToHeadFromSorted(opponent, vsMatches)
    }

    private fun computeHeadToHeadFromSorted(
        opponent: Opponent,
        vsMatches: List<MatchRecord>,
    ): HeadToHeadSummary {
        var wins = 0
        var losses = 0
        var streakCount = 0
        var streakType: MatchResult? = null
        var streakClosed = false

        for (m in vsMatches) {
            val res = m.resultEnum
            if (res == MatchResult.WON) wins++
            else if (res == MatchResult.LOST) losses++

            if (!streakClosed && res != MatchResult.TIED && res != MatchResult.INCOMPLETE) {
                if (streakType == null) {
                    streakType = res
                    streakCount = 1
                } else if (streakType == res) {
                    streakCount++
                } else {
                    streakClosed = true
                }
            }
        }

        val ties = vsMatches.size - wins - losses
        val decided = wins + losses
        val winRate = if (decided > 0) ((wins.toFloat() / decided.toFloat()) * 100f).roundToInt() else 0
        val lastMillis = vsMatches.firstOrNull()?.matchDateMillis
        val streakLabel = when (streakType) {
            MatchResult.WON -> "W$streakCount"
            MatchResult.LOST -> "L$streakCount"
            else -> "-"
        }

        return HeadToHeadSummary(
            opponent = opponent,
            totalMatches = vsMatches.size,
            wins = wins,
            losses = losses,
            ties = ties,
            winRatePercent = winRate,
            lastMatchMillis = lastMillis,
            currentStreakLabel = streakLabel,
        )
    }

    fun computeAdvancedAnalytics(
        matches: List<MatchRecord>,
        opponents: List<Opponent>,
        locale: Locale = Locale.getDefault(),
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    ): AdvancedAnalytics {
        val active = matches.filter { !it.archived }.sortedByDescending { it.matchDateMillis }
        val summary = computeRecordSummary(active)
        val recentForm = active.take(10).map { it.resultEnum }

        val surfaceStats = CourtSurface.entries.mapNotNull { surface ->
            val onSurface = active.filter { it.surfaceEnum == surface }
            if (onSurface.isEmpty() && surface == CourtSurface.OTHER) return@mapNotNull null
            val w = onSurface.count { it.resultEnum == MatchResult.WON }
            val l = onSurface.count { it.resultEnum == MatchResult.LOST }
            val d = w + l
            val pct = if (d > 0) ((w.toFloat() / d.toFloat()) * 100f).roundToInt() else 0
            SurfacePerformance(
                surface = surface,
                matches = onSurface.size,
                wins = w,
                losses = l,
                winRatePercent = pct,
            )
        }

        val decidedMatches = active.filter {
            it.resultEnum == MatchResult.WON || it.resultEnum == MatchResult.LOST
        }
        var currentWinStreak = 0
        for (m in decidedMatches) {
            if (m.resultEnum == MatchResult.WON) currentWinStreak++ else break
        }
        var longestWinStreak = 0
        var running = 0
        for (m in decidedMatches.reversed()) {
            if (m.resultEnum == MatchResult.WON) {
                running++
                if (running > longestWinStreak) longestWinStreak = running
            } else {
                running = 0
            }
        }

        val matchesByOpponentId = HashMap<String, MutableList<MatchRecord>>(opponents.size)
        for (m in active) {
            if (m.opponentId.isNotEmpty()) {
                matchesByOpponentId.getOrPut(m.opponentId) { mutableListOf() }.add(m)
            }
            val opp2 = m.opponent2Id
            if (!opp2.isNullOrEmpty() && opp2 != m.opponentId) {
                matchesByOpponentId.getOrPut(opp2) { mutableListOf() }.add(m)
            }
        }
        val h2hList = opponents.mapNotNull { opp ->
            val vs = matchesByOpponentId[opp.id] ?: return@mapNotNull null
            computeHeadToHeadFromSorted(opp, vs)
        }
        val mostPlayed = h2hList.maxByOrNull { it.totalMatches }
        val mostDefeated = h2hList.filter { it.wins > 0 }.maxByOrNull { it.wins }
        val toughest = h2hList.filter { it.losses > 0 }.maxWithOrNull(
            compareBy<HeadToHeadSummary> { it.losses }.thenBy { it.winRatePercent }
        )

        val playedSurfaces = surfaceStats.filter { (it.wins + it.losses) > 0 }
        val bestSurface = playedSurfaces.maxWithOrNull(
            compareBy<SurfacePerformance> { it.winRatePercent }.thenBy { it.wins }
        )
        val worstSurface = if (playedSurfaces.size > 1) {
            playedSurfaces.minWithOrNull(
                compareBy<SurfacePerformance> { it.winRatePercent }.thenBy { -it.losses }
            )
        } else null

        val avgDuration = if (active.isNotEmpty()) {
            (active.sumOf { it.durationMinutes }.toDouble() / active.size.toDouble()).roundToInt()
        } else 0

        val cal = Calendar.getInstance()
        val monthBuckets = linkedMapOf<String, MutableList<MatchRecord>>()
        val yearBuckets = linkedMapOf<String, MutableList<MatchRecord>>()
        for (m in active) {
            cal.timeInMillis = m.matchDateMillis
            val monthName = (cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, locale) ?: "")
                .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
            val year = cal.get(Calendar.YEAR)
            val mKey = "$monthName $year"
            val yKey = year.toString()
            monthBuckets.getOrPut(mKey) { mutableListOf() }.add(m)
            yearBuckets.getOrPut(yKey) { mutableListOf() }.add(m)
        }

        val monthlyActivity = monthBuckets.entries.map { (label, list) ->
            PeriodActivity(label, list.size, list.count { it.resultEnum == MatchResult.WON })
        }
        val yearlyActivity = yearBuckets.entries.map { (label, list) ->
            PeriodActivity(label, list.size, list.count { it.resultEnum == MatchResult.WON })
        }
        val currentYearMatches = yearBuckets[currentYear.toString()].orEmpty()
        val currentYearComparison = if (yearBuckets.size > 2 && currentYearMatches.isNotEmpty()) {
            val yearSummary = computeRecordSummary(currentYearMatches)
            CurrentYearComparison(
                year = currentYear,
                currentYearSummary = yearSummary,
                allTimeSummary = summary,
                deltaPercent = yearSummary.winRatePercent - summary.winRatePercent,
            )
        } else {
            null
        }

        return AdvancedAnalytics(
            summary = summary,
            recentForm = recentForm,
            surfaceStats = surfaceStats,
            currentWinStreak = currentWinStreak,
            longestWinStreak = longestWinStreak,
            mostPlayedOpponent = mostPlayed,
            mostDefeatedOpponent = mostDefeated,
            toughestOpponent = toughest,
            bestSurface = bestSurface,
            worstSurface = worstSurface,
            averageDurationMinutes = avgDuration,
            monthlyActivity = monthlyActivity,
            yearlyActivity = yearlyActivity,
            currentYearComparison = currentYearComparison,
        )
    }
}
