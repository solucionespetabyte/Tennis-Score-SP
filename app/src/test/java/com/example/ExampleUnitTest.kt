package com.example

import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.TennisAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
