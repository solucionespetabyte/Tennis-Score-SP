package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.TennisAnalytics
import com.example.ui.components.formatMatchDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ExampleUnitTest {

    @Test
    fun tieBreakDisabledWhenSixSixOrTiedOrIncomplete() {
        val sixSix = listOf(MatchSetItem(1L, 6L, 6L))
        assertEquals(MatchResult.TIED, TennisAnalytics.determineResult(sixSix, forceIncomplete = false))
        assertFalse(TennisAnalytics.canDecideByTieBreak(sixSix, forceIncomplete = false))

        val tiedTwoSets = listOf(MatchSetItem(1L, 6L, 4L), MatchSetItem(2L, 4L, 6L))
        assertEquals(MatchResult.TIED, TennisAnalytics.determineResult(tiedTwoSets, forceIncomplete = false))
        assertFalse(TennisAnalytics.canDecideByTieBreak(tiedTwoSets, forceIncomplete = false))

        val splitWithSixSix = listOf(MatchSetItem(1L, 6L, 4L), MatchSetItem(2L, 6L, 6L))
        assertFalse(TennisAnalytics.canDecideByTieBreak(splitWithSixSix, forceIncomplete = false))

        val wonTieBreak = listOf(MatchSetItem(1L, 7L, 6L))
        assertEquals(MatchResult.WON, TennisAnalytics.determineResult(wonTieBreak, forceIncomplete = false))
        assertTrue(TennisAnalytics.canDecideByTieBreak(wonTieBreak, forceIncomplete = false))
        assertFalse(TennisAnalytics.canDecideByTieBreak(wonTieBreak, forceIncomplete = true))
    }

    @Test
    fun matchResultFromRawDefaultsToIncompleteWhenMissingOrUnrecognized() {
        assertEquals(MatchResult.INCOMPLETE, MatchResult.fromRaw(null))
        assertEquals(MatchResult.INCOMPLETE, MatchResult.fromRaw(""))
        assertEquals(MatchResult.INCOMPLETE, MatchResult.fromRaw("   "))
        assertEquals(MatchResult.INCOMPLETE, MatchResult.fromRaw("UNKNOWN_VALUE"))
        assertEquals(MatchResult.WON, MatchResult.fromRaw("WON"))
        assertEquals(MatchResult.LOST, MatchResult.fromRaw("lost"))
        assertEquals(MatchResult.INCOMPLETE, MatchRecord().resultEnum)
    }

    @Test
    fun analyticsAndDatesRespectSelectedSpanishLocaleOverEnglishSystemLocale() {
        val prevDefault = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            val cal = Calendar.getInstance().apply {
                clear()
                set(2026, Calendar.JANUARY, 15, 10, 30)
            }
            val millis = cal.timeInMillis
            val match = MatchRecord(
                id = "m1",
                userId = "u1",
                opponentId = "o1",
                opponentName = "Carlos Alcaraz",
                matchDateMillis = millis,
                result = MatchResult.WON.name,
            )

            val spanishLocale = AppLanguage.ES.toLocale(Locale.US)
            val analyticsEs = TennisAnalytics.computeAdvancedAnalytics(listOf(match), emptyList(), spanishLocale)
            val analyticsEn = TennisAnalytics.computeAdvancedAnalytics(listOf(match), emptyList(), Locale.US)

            val esMonthLabel = analyticsEs.monthlyActivity.first().label
            val enMonthLabel = analyticsEn.monthlyActivity.first().label
            assertTrue("Expected Spanish month label for January, got: $esMonthLabel", esMonthLabel.startsWith("Ene", ignoreCase = true))
            assertTrue("Expected English month label for January, got: $enMonthLabel", enMonthLabel.startsWith("Jan", ignoreCase = true))

            val esFormattedDate = formatMatchDate(millis, spanishLocale)
            val enFormattedDate = formatMatchDate(millis, Locale.US)
            assertNotEquals(enFormattedDate, esFormattedDate)
            assertTrue("Expected Spanish month in date, got: $esFormattedDate", esFormattedDate.contains("ene", ignoreCase = true))
        } finally {
            Locale.setDefault(prevDefault)
        }
    }
}
