package com.example

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MatchEntity
import com.example.data.local.OpponentEntity
import com.example.data.local.TennisBackupManager
import com.example.data.local.TennisDatabase
import com.example.data.local.UserProfileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.MatchFormat
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("TennisScoreSP", appName)
    }

    @Test
    fun `migration 3 to 4 drops phone column and preserves opponents`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS opponents (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        firstName TEXT NOT NULL,
                        lastName TEXT NOT NULL,
                        club TEXT,
                        phone TEXT,
                        notes TEXT,
                        deletedAtMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO opponents (id, userId, firstName, lastName, club, phone, notes, deletedAtMillis, createdAtMillis, updatedAtMillis)
                    VALUES ('opp-1', 'user-1', 'Carlos', 'Alcaraz', 'Club Central', '555-0100', 'Strong forehand', NULL, 1000, 2000)
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(callback)
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        try {
            TennisDatabase.MIGRATION_3_4.migrate(db)

            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info(opponents)").use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) {
                    columns.add(cursor.getString(nameIdx))
                }
            }
            assertFalse("phone column should be removed", "phone" in columns)
            assertTrue("firstName column should remain", "firstName" in columns)
            assertTrue("notes column should remain", "notes" in columns)

            db.query("SELECT id, firstName, lastName, club, notes FROM opponents WHERE id = 'opp-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Carlos", cursor.getString(1))
                assertEquals("Alcaraz", cursor.getString(2))
                assertEquals("Club Central", cursor.getString(3))
                assertEquals("Strong forehand", cursor.getString(4))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun `json backup serialize and parse round-trip preserves matches players and settings`() {
        val profile = UserProfileEntity(
            userId = "old-user",
            name = "Rafael",
            email = "rafa@example.com",
            avatarUrl = null,
            age = 38L,
            dominantHand = DominantHand.LEFT.name,
            language = AppLanguage.ES.name,
            theme = AppTheme.DARK.name,
            createdAtMillis = 1000L,
            updatedAtMillis = 2000L,
        )
        val opponents = listOf(
            OpponentEntity(
                id = "opp-1",
                userId = "old-user",
                firstName = "Roger",
                lastName = "Federer",
                club = "Basel Club",
                notes = "Slice backhand",
                deletedAtMillis = null,
                createdAtMillis = 1100L,
                updatedAtMillis = 1200L,
            ),
            OpponentEntity(
                id = "opp-2",
                userId = "old-user",
                firstName = "Novak",
                lastName = "",
                club = null,
                notes = null,
                deletedAtMillis = 5000L,
                createdAtMillis = 1300L,
                updatedAtMillis = 5000L,
            ),
        )
        val matches = listOf(
            MatchEntity(
                id = "match-1",
                userId = "old-user",
                opponentId = "opp-1",
                opponentName = "Roger Federer",
                opponentClub = "Basel Club",
                teammateId = "opp-2",
                teammateName = "Novak",
                opponent2Id = "opp-1",
                opponent2Name = "Roger Federer",
                sport = "TENNIS",
                format = MatchFormat.DOUBLES.name,
                surface = CourtSurface.CLAY.name,
                matchDateMillis = 1700000000000L,
                durationMinutes = 95L,
                location = "Court 1",
                result = MatchResult.WON.name,
                decidedByTieBreak = true,
                sets = listOf(MatchSetItem(1L, 7L, 6L), MatchSetItem(2L, 6L, 4L)),
                notes = "Great tiebreak",
                rating = 5L,
                archived = true,
                deletedAtMillis = null,
                createdAtMillis = 1700000000000L,
                updatedAtMillis = 1700000001000L,
            ),
        )

        val json = TennisBackupManager.serializeBackup(
            userProfile = profile,
            defaultSurface = CourtSurface.CLAY,
            opponents = opponents,
            matches = matches,
            exportedAtMillis = 99999L,
        )

        val restored = TennisBackupManager.parseBackup(json, targetUserId = "new-user")
        assertEquals(99999L, restored.exportedAtMillis)
        assertNotNull(restored.userPreferences)
        assertEquals("Rafael", restored.userPreferences?.name)
        assertEquals(38L, restored.userPreferences?.age)
        assertEquals(DominantHand.LEFT, restored.userPreferences?.dominantHand)
        assertEquals(AppLanguage.ES, restored.userPreferences?.language)
        assertEquals(AppTheme.DARK, restored.userPreferences?.theme)
        assertEquals(CourtSurface.CLAY, restored.userPreferences?.defaultSurface)

        assertEquals(2, restored.opponents.size)
        assertEquals("new-user", restored.opponents[0].userId)
        assertEquals("Roger", restored.opponents[0].firstName)
        assertEquals(5000L, restored.opponents[1].deletedAtMillis)

        assertEquals(1, restored.matches.size)
        val restoredMatch = restored.matches[0]
        assertEquals("new-user", restoredMatch.userId)
        assertEquals(MatchFormat.DOUBLES.name, restoredMatch.format)
        assertEquals(CourtSurface.CLAY.name, restoredMatch.surface)
        assertTrue(restoredMatch.decidedByTieBreak)
        assertTrue(restoredMatch.archived)
        assertEquals(2, restoredMatch.sets.size)
        assertEquals(7L, restoredMatch.sets[0].userGames)
        assertEquals(5L, restoredMatch.rating)
    }

    @Test(expected = Exception::class)
    fun `json backup parser rejects invalid json payload`() {
        TennisBackupManager.parseBackup("""{"unexpected":true}""", targetUserId = "user-1")
    }

    @Test
    fun `localized context preserves ActivityResultRegistryOwner for file launchers`() {
        val localized = createLocalizedContext(composeRule.activity, AppLanguage.ES)
        var launcherCreated = false
        composeRule.setContent {
            CompositionLocalProvider(LocalContext provides localized) {
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json"),
                ) {}
                launcherCreated = true
            }
        }
        composeRule.waitForIdle()
        assertTrue(launcherCreated)
        assertEquals("Perfil y Ajustes", localized.getString(R.string.profile_settings_title))
    }
}
