package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MatchEntity
import com.example.data.local.OpponentEntity
import com.example.data.local.TennisBackupManager
import com.example.data.local.TennisDatabase
import com.example.data.local.TennisDomainException
import com.example.data.local.UserProfileEntity
import com.example.data.local.resolveTennisErrorResId
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.DominantHand
import com.example.data.model.LightColorTheme
import com.example.data.model.MatchFormat
import com.example.data.model.MatchRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchSetItem
import com.example.data.model.TennisAnalytics
import com.example.data.model.countryCodeToFlagEmoji
import com.example.data.model.countryDisplayName
import com.example.data.model.formatFirstAndLastInitial
import com.example.data.model.normalizeCountryCode
import com.example.data.model.splitFirstAndLastInitialSuffix
import com.example.ui.components.formatMatchShareText
import com.example.ui.components.formatMatchesShareText
import com.example.ui.theme.LightThemePalettes
import com.example.ui.theme.resolveLightThemePalette
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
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
    fun `per-app language helper maps locales and preserves ActivityResultRegistryOwner`() {
        val controller = Robolectric.buildActivity(AppCompatActivity::class.java).create()
        try {
            applyAppLanguage(AppLanguage.ES)
            assertEquals(AppLanguage.ES, resolveCurrentAppLanguage())
            applyAppLanguage(AppLanguage.EN)
            assertEquals(AppLanguage.EN, resolveCurrentAppLanguage())
            applyAppLanguage(AppLanguage.SYSTEM)
            assertEquals(AppLanguage.SYSTEM, resolveCurrentAppLanguage())
        } finally {
            controller.destroy()
        }

        val spanishConfig = Configuration(composeRule.activity.resources.configuration).apply {
            setLocale(AppLanguage.ES.toLocale())
        }
        val spanishContext = composeRule.activity.createConfigurationContext(spanishConfig)
        assertEquals("Perfil y Ajustes", spanishContext.getString(R.string.profile_settings_title))

        var launcherCreated = false
        composeRule.setContent {
            rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) {}
            launcherCreated = true
        }
        composeRule.waitForIdle()
        assertTrue(launcherCreated)
    }

    @Test
    fun `json backup parser sanitizes unsafe route ids and caps excessive sets and points`() {
        val excessiveSetsJson = (1..10).joinToString(",") { idx ->
            val userPts = if (idx == 1) 95 else 6
            val oppPts = if (idx == 1) -3 else 4
            """{"setNumber":$idx,"userGames":$userPts,"opponentGames":$oppPts}"""
        }
        val maliciousBackup = """
            {
              "version": 1,
              "opponents": [
                {"id": "../bad/opp?admin=1", "firstName": "Carlos", "lastName": "Alcaraz"},
                {"id": "safe-teammate", "firstName": "Jannik", "lastName": "Sinner"}
              ],
              "matches": [
                {
                  "id": "match/1#fragment",
                  "opponentId": "../bad/opp?admin=1",
                  "opponentName": "Carlos Alcaraz",
                  "teammateId": "safe-teammate",
                  "teammateName": "Jannik Sinner",
                  "opponent2Id": "../bad/opp?admin=1",
                  "opponent2Name": "Carlos Alcaraz",
                  "sport": "PADEL",
                  "format": "DOUBLES",
                  "surface": "CLAY",
                  "matchDateMillis": 1700000000000,
                  "durationMinutes": 90,
                  "result": "WON",
                  "sets": [$excessiveSetsJson]
                }
              ]
            }
        """.trimIndent()

        val parsed = TennisBackupManager.parseBackup(maliciousBackup, targetUserId = "user-a")
        assertEquals(2, parsed.opponents.size)
        val remappedOppId = parsed.opponents[0].id
        assertNotEquals("../bad/opp?admin=1", remappedOppId)
        assertTrue(remappedOppId.matches(Regex("^[A-Za-z0-9._-]{1,128}$")))

        assertEquals(1, parsed.matches.size)
        val match = parsed.matches[0]
        assertNotEquals("match/1#fragment", match.id)
        assertTrue(match.id.matches(Regex("^[A-Za-z0-9._-]{1,128}$")))
        assertEquals(remappedOppId, match.opponentId)
        assertEquals("safe-teammate", match.teammateId)
        assertEquals(null, match.opponent2Id)
        assertEquals("TENNIS", match.sport)
        assertEquals(5, match.sets.size)
        assertEquals(1L, match.sets.first().setNumber)
        assertEquals(70L, match.sets.first().userGames)
        assertEquals(0L, match.sets.first().opponentGames)
        assertEquals(5L, match.sets.last().setNumber)
    }

    @Test
    fun `doubles displayTitle uses FirstName LastInitial format`() {
        val doublesMatch = MatchRecord(
            id = "m1",
            format = MatchFormat.DOUBLES.name,
            opponentName = "Juan Perez",
            teammateName = "Francesco Capasso",
            opponent2Name = "Tomás Alcaraz",
        )
        assertEquals(
            "Gilberto T. / Francesco C. vs Juan P. / Tomás A.",
            doublesMatch.displayTitle("Gilberto Torres"),
        )
        assertEquals("Carlos", formatFirstAndLastInitial("  carlos  "))
        assertEquals("Juan F.", formatFirstAndLastInitial("Juan Carlos Ferrero"))
        assertEquals("Gilberto T.", formatFirstAndLastInitial("Gilberto Tuñon"))
        assertEquals("Oscar A.", formatFirstAndLastInitial("Oscar A"))
        assertEquals("Gilberto" to " T.", splitFirstAndLastInitialSuffix("Gilberto T."))
        assertEquals("Oscar" to " A.", splitFirstAndLastInitialSuffix("Oscar A."))
        assertEquals("Maximiliano" to " Ñ.", splitFirstAndLastInitialSuffix("Maximiliano Ñ."))
        assertEquals("Carlos" to null, splitFirstAndLastInitialSuffix("Carlos"))
    }

    @Test
    fun `backup import transaction remaps colliding ids to protect other accounts`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TennisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tennisDao()
            dao.upsertOpponent(
                OpponentEntity(
                    id = "shared-opp-1",
                    userId = "account-a",
                    firstName = "Private",
                    lastName = "Player",
                    club = "Account A Club",
                    notes = "Secret notes A",
                    createdAtMillis = 100L,
                    updatedAtMillis = 100L,
                )
            )
            dao.upsertMatch(
                MatchEntity(
                    id = "shared-match-1",
                    userId = "account-a",
                    opponentId = "shared-opp-1",
                    opponentName = "Private Player",
                    opponentClub = null,
                    teammateId = null,
                    teammateName = null,
                    opponent2Id = null,
                    opponent2Name = null,
                    sport = "TENNIS",
                    format = MatchFormat.SINGLES.name,
                    surface = CourtSurface.HARD.name,
                    matchDateMillis = 1700000000000L,
                    durationMinutes = 60L,
                    location = null,
                    result = MatchResult.WON.name,
                    decidedByTieBreak = false,
                    sets = listOf(MatchSetItem(1L, 6L, 2L)),
                    notes = null,
                    rating = null,
                    archived = false,
                    deletedAtMillis = null,
                    createdAtMillis = 100L,
                    updatedAtMillis = 100L,
                )
            )

            val accountBPayload = TennisBackupManager.parseBackup(
                rawJson = """
                    {
                      "version": 1,
                      "opponents": [
                        {"id": "shared-opp-1", "firstName": "Imported", "lastName": "Rival"}
                      ],
                      "matches": [
                        {
                          "id": "shared-match-1",
                          "opponentId": "shared-opp-1",
                          "opponentName": "Imported Rival",
                          "format": "SINGLES",
                          "surface": "CLAY",
                          "matchDateMillis": 1710000000000,
                          "durationMinutes": 75,
                          "result": "LOST",
                          "sets": [{"setNumber": 1, "userGames": 4, "opponentGames": 6}]
                        }
                      ]
                    }
                """.trimIndent(),
                targetUserId = "account-b",
            )

            dao.importBackupTransaction(
                userId = "account-b",
                opponents = accountBPayload.opponents,
                matches = accountBPayload.matches,
                profileToSave = null,
            )

            val accountAOpp = dao.getOpponentOnce("account-a", "shared-opp-1")
            val accountAMatch = dao.getMatchOnce("account-a", "shared-match-1")
            assertNotNull("Account A opponent must not be overwritten", accountAOpp)
            assertEquals("Private", accountAOpp?.firstName)
            assertNotNull("Account A match must not be overwritten", accountAMatch)
            assertEquals(MatchResult.WON.name, accountAMatch?.result)

            val accountBOpps = dao.getAllOpponentsForUserOnce("account-b")
            val accountBMatches = dao.getAllMatchesForUserOnce("account-b")
            assertEquals(1, accountBOpps.size)
            assertEquals(1, accountBMatches.size)
            assertNotEquals("shared-opp-1", accountBOpps[0].id)
            assertNotEquals("shared-match-1", accountBMatches[0].id)
            assertEquals(accountBOpps[0].id, accountBMatches[0].opponentId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `json backup import defaults missing or unrecognized match result to INCOMPLETE`() {
        val payload = TennisBackupManager.parseBackup(
            rawJson = """
                {
                  "version": 1,
                  "opponents": [
                    {"id": "opp-1", "firstName": "Rafael", "lastName": "Nadal"}
                  ],
                  "matches": [
                    {
                      "id": "match-missing-result",
                      "opponentId": "opp-1",
                      "opponentName": "Rafael Nadal",
                      "format": "SINGLES",
                      "surface": "CLAY",
                      "matchDateMillis": 1710000000000,
                      "durationMinutes": 60,
                      "sets": [{"setNumber": 1, "userGames": 6, "opponentGames": 4}]
                    },
                    {
                      "id": "match-invalid-result",
                      "opponentId": "opp-1",
                      "opponentName": "Rafael Nadal",
                      "format": "SINGLES",
                      "surface": "CLAY",
                      "matchDateMillis": 1710000000000,
                      "durationMinutes": 60,
                      "result": "GARBAGE_VALUE",
                      "sets": [{"setNumber": 1, "userGames": 6, "opponentGames": 4}]
                    }
                  ]
                }
            """.trimIndent(),
            targetUserId = "user-1",
        )

        assertEquals(2, payload.matches.size)
        assertEquals(MatchResult.INCOMPLETE.name, payload.matches[0].result)
        assertEquals(MatchResult.INCOMPLETE.name, payload.matches[1].result)
    }

    @Test
    fun `updating opponent cascades name and club across singles and doubles matches`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TennisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tennisDao()
            val targetOpp = OpponentEntity(
                id = "opp-target",
                userId = "user-1",
                firstName = "Carlos",
                lastName = "Alcaras",
                club = "Old Club",
                notes = "Typo in surname",
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val otherUserOpp = targetOpp.copy(
                id = "opp-other",
                userId = "user-2",
                lastName = "Other",
            )
            dao.upsertOpponents(listOf(targetOpp, otherUserOpp))

            val singlesMatch = MatchEntity(
                id = "m-singles",
                userId = "user-1",
                opponentId = "opp-target",
                opponentName = "Carlos Alcaras",
                opponentClub = "Old Club",
                teammateId = null,
                teammateName = null,
                opponent2Id = null,
                opponent2Name = null,
                sport = "TENNIS",
                format = MatchFormat.SINGLES.name,
                surface = CourtSurface.CLAY.name,
                matchDateMillis = 1700000000000L,
                durationMinutes = 60L,
                location = null,
                result = MatchResult.WON.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 6L, 4L)),
                notes = null,
                rating = null,
                archived = true,
                deletedAtMillis = null,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val doublesTeammateMatch = singlesMatch.copy(
                id = "m-doubles-teammate",
                opponentId = "opp-other-local",
                opponentName = "Jannik Sinner",
                opponentClub = "Sinner Club",
                teammateId = "opp-target",
                teammateName = "Carlos Alcaras",
                opponent2Id = "opp-target",
                opponent2Name = "Carlos Alcaras",
                format = MatchFormat.DOUBLES.name,
                archived = false,
            )
            val otherUserMatch = singlesMatch.copy(
                id = "m-other-user",
                userId = "user-2",
                opponentId = "opp-target",
                opponentName = "Carlos Alcaras",
                opponentClub = "Old Club",
            )
            dao.upsertMatches(listOf(singlesMatch, doublesTeammateMatch, otherUserMatch))

            // 1. Editing only notes should NOT touch match updatedAtMillis
            dao.updateOpponentWithMatchesTransaction(
                targetOpp.copy(notes = "Updated private note", updatedAtMillis = 200L)
            )
            assertEquals(100L, dao.getMatchOnce("user-1", "m-singles")?.updatedAtMillis)

            // 2. Editing name and club cascades to all matching roles for user-1
            dao.updateOpponentWithMatchesTransaction(
                targetOpp.copy(
                    firstName = "Carlos",
                    lastName = "Alcaraz",
                    club = "Academy Club",
                    updatedAtMillis = 300L,
                )
            )

            val updatedSingles = dao.getMatchOnce("user-1", "m-singles")
            assertEquals("Carlos Alcaraz", updatedSingles?.opponentName)
            assertEquals("Academy Club", updatedSingles?.opponentClub)
            assertEquals(300L, updatedSingles?.updatedAtMillis)

            val updatedDoubles = dao.getMatchOnce("user-1", "m-doubles-teammate")
            assertEquals("Jannik Sinner", updatedDoubles?.opponentName)
            assertEquals("Sinner Club", updatedDoubles?.opponentClub)
            assertEquals("Carlos Alcaraz", updatedDoubles?.teammateName)
            assertEquals("Carlos Alcaraz", updatedDoubles?.opponent2Name)
            assertEquals(300L, updatedDoubles?.updatedAtMillis)

            val untouchedOtherUser = dao.getMatchOnce("user-2", "m-other-user")
            assertEquals("Carlos Alcaras", untouchedOtherUser?.opponentName)
            assertEquals("Old Club", untouchedOtherUser?.opponentClub)
            assertEquals(100L, untouchedOtherUser?.updatedAtMillis)

            // 3. Clearing club to null also cascades null to opponentClub
            dao.updateOpponentWithMatchesTransaction(
                targetOpp.copy(
                    firstName = "Carlos",
                    lastName = "Alcaraz",
                    club = null,
                    updatedAtMillis = 400L,
                )
            )
            val clearedClubSingles = dao.getMatchOnce("user-1", "m-singles")
            assertEquals("Carlos Alcaraz", clearedClubSingles?.opponentName)
            assertEquals(null, clearedClubSingles?.opponentClub)
            assertEquals(400L, clearedClubSingles?.updatedAtMillis)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 4 to 5 adds foreign key indices on matches and preserves rows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS matches (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        opponentId TEXT NOT NULL,
                        opponentName TEXT NOT NULL,
                        opponentClub TEXT,
                        teammateId TEXT,
                        teammateName TEXT,
                        opponent2Id TEXT,
                        opponent2Name TEXT,
                        sport TEXT NOT NULL,
                        format TEXT NOT NULL,
                        surface TEXT NOT NULL,
                        matchDateMillis INTEGER NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        location TEXT,
                        result TEXT NOT NULL,
                        decidedByTieBreak INTEGER NOT NULL,
                        setsJson TEXT NOT NULL,
                        notes TEXT,
                        rating INTEGER,
                        archived INTEGER NOT NULL,
                        deletedAtMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO matches (
                        id, userId, opponentId, opponentName, opponentClub, teammateId, teammateName,
                        opponent2Id, opponent2Name, sport, format, surface, matchDateMillis,
                        durationMinutes, location, result, decidedByTieBreak, setsJson, notes, rating,
                        archived, deletedAtMillis, createdAtMillis, updatedAtMillis
                    ) VALUES (
                        'm-1', 'u-1', 'opp-1', 'Rafael Nadal', 'Rafa Academy', NULL, NULL,
                        NULL, NULL, 'TENNIS', 'SINGLES', 'CLAY', 1700000000000,
                        90, NULL, 'WON', 0, '[]', NULL, 5,
                        0, NULL, 1000, 1000
                    )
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
            TennisDatabase.MIGRATION_4_5.migrate(db)

            val indexes = mutableSetOf<String>()
            db.query("PRAGMA index_list(matches)").use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) {
                    indexes.add(cursor.getString(nameIdx))
                }
            }
            assertTrue("opponentId index should exist", "index_matches_opponentId" in indexes)
            assertTrue("teammateId index should exist", "index_matches_teammateId" in indexes)
            assertTrue("opponent2Id index should exist", "index_matches_opponent2Id" in indexes)

            db.query("SELECT id, opponentId, opponentName FROM matches WHERE id = 'm-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("opp-1", cursor.getString(1))
                assertEquals("Rafael Nadal", cursor.getString(2))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun `delete and restore user snapshot preserves isolation and restores deleted data`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TennisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tennisDao()
            val profile1 = UserProfileEntity(
                userId = "u1",
                name = "Player One",
                email = "one@example.com",
                avatarUrl = null,
                age = 30L,
                dominantHand = DominantHand.RIGHT.name,
                language = AppLanguage.EN.name,
                theme = AppTheme.LIGHT.name,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val profile2 = profile1.copy(userId = "u2", name = "Player Two")
            dao.upsertUserProfile(profile1)
            dao.upsertUserProfile(profile2)

            val opp1 = OpponentEntity(
                id = "o1",
                userId = "u1",
                firstName = "Novak",
                lastName = "Djokovic",
                club = "Belgrade",
                notes = null,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val opp2 = opp1.copy(id = "o2", userId = "u2", firstName = "Andy", lastName = "Murray")
            dao.upsertOpponents(listOf(opp1, opp2))

            val match1 = MatchEntity(
                id = "m1",
                userId = "u1",
                opponentId = "o1",
                opponentName = "Novak Djokovic",
                opponentClub = "Belgrade",
                teammateId = null,
                teammateName = null,
                opponent2Id = null,
                opponent2Name = null,
                sport = "TENNIS",
                format = MatchFormat.SINGLES.name,
                surface = CourtSurface.HARD.name,
                matchDateMillis = 1700000000000L,
                durationMinutes = 80L,
                location = null,
                result = MatchResult.WON.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 6L, 4L)),
                notes = null,
                rating = 4L,
                archived = false,
                deletedAtMillis = null,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val match2 = match1.copy(id = "m2", userId = "u2", opponentId = "o2", opponentName = "Andy Murray")
            dao.upsertMatches(listOf(match1, match2))

            dao.deleteAllUserDataTransaction("u1")
            assertEquals(null, dao.getUserProfileOnce("u1"))
            assertTrue(dao.getAllOpponentsForUserOnce("u1").isEmpty())
            assertTrue(dao.getAllMatchesForUserOnce("u1").isEmpty())
            assertNotNull(dao.getUserProfileOnce("u2"))

            dao.restoreUserSnapshotTransaction(
                profile = profile1,
                opponents = listOf(opp1),
                matches = listOf(match1),
            )
            assertEquals("Player One", dao.getUserProfileOnce("u1")?.name)
            assertEquals(1, dao.getAllOpponentsForUserOnce("u1").size)
            assertEquals(1, dao.getAllMatchesForUserOnce("u1").size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `domain and security errors map to localized string resources`() {
        assertEquals(
            R.string.error_record_wrong_account,
            resolveTennisErrorResId(TennisDomainException.WrongAccountRecord(), R.string.error_generic_operation),
        )
        assertEquals(
            R.string.error_record_wrong_account,
            resolveTennisErrorResId(SecurityException("Match belongs to another account"), R.string.error_save_match),
        )
        assertEquals(
            R.string.error_save_match,
            resolveTennisErrorResId(IllegalStateException("Unexpected internal state"), R.string.error_save_match),
        )
    }

    @Test
    fun `migration 5 to 6 adds nationality column to opponents and user_profiles and preserves rows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callback = object : SupportSQLiteOpenHelper.Callback(5) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profiles (
                        userId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        email TEXT,
                        avatarUrl TEXT,
                        age INTEGER,
                        dominantHand TEXT NOT NULL,
                        language TEXT NOT NULL,
                        theme TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS opponents (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        firstName TEXT NOT NULL,
                        lastName TEXT NOT NULL,
                        club TEXT,
                        notes TEXT,
                        deletedAtMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO user_profiles (userId, name, email, avatarUrl, age, dominantHand, language, theme, createdAtMillis, updatedAtMillis)
                    VALUES ('u-1', 'Ana', 'ana@example.com', NULL, 27, 'RIGHT', 'ES', 'LIGHT', 1000, 1000)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO opponents (id, userId, firstName, lastName, club, notes, deletedAtMillis, createdAtMillis, updatedAtMillis)
                    VALUES ('opp-1', 'u-1', 'Paula', 'Badosa', 'Barcelona Club', NULL, NULL, 1000, 1000)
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
            TennisDatabase.MIGRATION_5_6.migrate(db)

            val profileColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(user_profiles)").use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) {
                    profileColumns.add(cursor.getString(nameIdx))
                }
            }
            assertTrue("nationality column should exist on user_profiles", "nationality" in profileColumns)

            val opponentColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(opponents)").use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) {
                    opponentColumns.add(cursor.getString(nameIdx))
                }
            }
            assertTrue("nationality column should exist on opponents", "nationality" in opponentColumns)

            db.query("SELECT name, nationality FROM user_profiles WHERE userId = 'u-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Ana", cursor.getString(0))
                assertTrue(cursor.isNull(1))
            }
            db.query("SELECT firstName, nationality FROM opponents WHERE id = 'opp-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Paula", cursor.getString(0))
                assertTrue(cursor.isNull(1))
            }
        } finally {
            db.close()
            helper.close()
        }
    }

    @Test
    fun `country catalog normalizes valid codes converts flags and rejects invalid codes`() {
        assertEquals("ES", normalizeCountryCode(" es "))
        assertEquals("AR", normalizeCountryCode("ar"))
        assertEquals(null, normalizeCountryCode(""))
        assertEquals(null, normalizeCountryCode("   "))
        assertEquals(null, normalizeCountryCode("XX"))
        assertEquals(null, normalizeCountryCode("123"))

        assertEquals("🇪🇸", countryCodeToFlagEmoji("es"))
        assertEquals("🇦🇷", countryCodeToFlagEmoji("AR"))
        assertEquals(null, countryCodeToFlagEmoji("XX"))

        val spanishLabel = countryDisplayName("ES", java.util.Locale("es"))
        assertTrue(!spanishLabel.isNullOrBlank())
        assertEquals(null, countryDisplayName("ZZ", java.util.Locale.ENGLISH))
    }

    @Test
    fun `json backup preserves valid nationality and drops invalid nationality`() {
        val profile = UserProfileEntity(
            userId = "u1",
            name = "Carlos",
            email = "carlos@example.com",
            avatarUrl = null,
            nationality = "es",
            age = 22L,
            dominantHand = DominantHand.RIGHT.name,
            language = AppLanguage.ES.name,
            theme = AppTheme.LIGHT.name,
            createdAtMillis = 100L,
            updatedAtMillis = 200L,
        )
        val opponents = listOf(
            OpponentEntity(
                id = "opp-1",
                userId = "u1",
                firstName = "Jannik",
                lastName = "Sinner",
                club = null,
                nationality = "IT",
                notes = null,
                deletedAtMillis = null,
                createdAtMillis = 100L,
                updatedAtMillis = 200L,
            ),
            OpponentEntity(
                id = "opp-2",
                userId = "u1",
                firstName = "Unknown",
                lastName = "Player",
                club = null,
                nationality = "INVALID",
                notes = null,
                deletedAtMillis = null,
                createdAtMillis = 100L,
                updatedAtMillis = 200L,
            ),
        )

        val json = TennisBackupManager.serializeBackup(
            userProfile = profile,
            defaultSurface = CourtSurface.CLAY,
            opponents = opponents,
            matches = emptyList(),
            exportedAtMillis = 5000L,
        )
        val restored = TennisBackupManager.parseBackup(json, targetUserId = "u2")

        assertEquals("ES", restored.userPreferences?.nationality)
        assertEquals("IT", restored.opponents[0].nationality)
        assertEquals(null, restored.opponents[1].nationality)
    }

    @Test
    fun `deleting player with related matches is blocked across all roles and error maps properly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TennisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tennisDao()
            val opp1 = OpponentEntity(
                id = "opp-1",
                userId = "u1",
                firstName = "Albert",
                lastName = "",
                club = null,
                notes = null,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            val teammate = opp1.copy(id = "team-1", firstName = "Francesco")
            val opp2 = opp1.copy(id = "opp-2", firstName = "René")
            val unusedPlayer = opp1.copy(id = "unused-1", firstName = "Unused")
            dao.upsertOpponents(listOf(opp1, teammate, opp2, unusedPlayer))

            val doublesMatch = MatchEntity(
                id = "m-doubles",
                userId = "u1",
                opponentId = "opp-1",
                opponentName = "Albert",
                opponentClub = null,
                teammateId = "team-1",
                teammateName = "Francesco",
                opponent2Id = "opp-2",
                opponent2Name = "René",
                sport = "TENNIS",
                format = MatchFormat.DOUBLES.name,
                surface = CourtSurface.HARD.name,
                matchDateMillis = 1700000000000L,
                durationMinutes = 30L,
                location = null,
                result = MatchResult.LOST.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 3L, 6L)),
                notes = null,
                rating = 2L,
                archived = false,
                deletedAtMillis = null,
                createdAtMillis = 100L,
                updatedAtMillis = 100L,
            )
            dao.upsertMatch(doublesMatch)

            // Every referenced role must block both soft-delete and permanent delete
            assertEquals(1, dao.softDeleteOpponentIfUnused("u1", "opp-1", 500L))
            assertEquals(1, dao.softDeleteOpponentIfUnused("u1", "team-1", 500L))
            assertEquals(1, dao.softDeleteOpponentIfUnused("u1", "opp-2", 500L))
            assertEquals(1, dao.deleteOpponentPermanentlyIfUnused("u1", "opp-1"))
            assertEquals(1, dao.deleteOpponentPermanentlyIfUnused("u1", "team-1"))
            assertEquals(1, dao.deleteOpponentPermanentlyIfUnused("u1", "opp-2"))

            assertEquals(null, dao.getOpponentOnce("u1", "opp-1")?.deletedAtMillis)
            assertEquals(null, dao.getOpponentOnce("u1", "team-1")?.deletedAtMillis)
            assertEquals(null, dao.getOpponentOnce("u1", "opp-2")?.deletedAtMillis)

            // Unused player can be soft-deleted and permanently deleted
            assertEquals(0, dao.softDeleteOpponentIfUnused("u1", "unused-1", 500L))
            assertEquals(500L, dao.getOpponentOnce("u1", "unused-1")?.deletedAtMillis)
            assertEquals(0, dao.deleteOpponentPermanentlyIfUnused("u1", "unused-1"))
            assertEquals(null, dao.getOpponentOnce("u1", "unused-1"))

            // Exception maps to localized error resource
            assertEquals(
                R.string.error_delete_player_has_matches,
                resolveTennisErrorResId(
                    TennisDomainException.PlayerHasRelatedMatches(1),
                    R.string.error_delete_player,
                ),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun `empty set score exception maps to localized error resource`() {
        assertEquals(
            R.string.error_empty_set_score,
            resolveTennisErrorResId(
                TennisDomainException.EmptySetScore(),
                R.string.error_save_match,
            ),
        )

        val singleZeroSet = listOf(MatchSetItem(1L, 0L, 0L))
        val mixedWithZeroSets = listOf(
            MatchSetItem(1L, 6L, 1L),
            MatchSetItem(2L, 0L, 0L),
            MatchSetItem(3L, 0L, 0L),
        )
        val validSets = listOf(
            MatchSetItem(1L, 6L, 4L),
            MatchSetItem(2L, 7L, 5L),
        )
        assertTrue(singleZeroSet.any { it.userGames == 0L && it.opponentGames == 0L })
        assertTrue(mixedWithZeroSets.any { it.userGames == 0L && it.opponentGames == 0L })
        assertFalse(validSets.any { it.userGames == 0L && it.opponentGames == 0L })
    }

    @Test
    fun `analytics returns all monthly and yearly entries and computes current year comparison`() {
        fun matchOn(id: String, year: Int, month: Int, result: MatchResult): MatchRecord {
            val cal = java.util.Calendar.getInstance().apply {
                clear()
                set(year, month, 15, 10, 0, 0)
            }
            return MatchRecord(
                id = id,
                userId = "u1",
                opponentId = "opp-1",
                opponentName = "Rival",
                opponentClub = null,
                teammateId = null,
                teammateName = null,
                opponent2Id = null,
                opponent2Name = null,
                sport = "TENNIS",
                format = MatchFormat.SINGLES.name,
                surface = CourtSurface.HARD.name,
                matchDateMillis = cal.timeInMillis,
                durationMinutes = 60L,
                location = null,
                result = result.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 6L, 4L)),
                notes = null,
                rating = 4L,
                archived = false,
                createdAtMillis = cal.timeInMillis,
                updatedAtMillis = cal.timeInMillis,
            )
        }

        // 10 distinct years (2017..2026) and 8 distinct months in 2026
        val matches = mutableListOf<MatchRecord>()
        for (year in 2017..2025) {
            matches.add(matchOn("y-$year", year, java.util.Calendar.JUNE, MatchResult.LOST))
        }
        // In 2026: 8 months, all WON (100% win rate in 2026 vs 8/17 = 47% all-time)
        for (month in 0..7) {
            matches.add(matchOn("m-2026-$month", 2026, month, MatchResult.WON))
        }

        val analytics = TennisAnalytics.computeAdvancedAnalytics(
            matches = matches,
            opponents = emptyList(),
            locale = java.util.Locale.ENGLISH,
            currentYear = 2026,
        )

        assertEquals(10, analytics.yearlyActivity.size)
        assertEquals(17, analytics.monthlyActivity.size)

        val comparison = analytics.currentYearComparison
        assertNotNull(comparison)
        assertEquals(2026, comparison!!.year)
        assertEquals(100, comparison.currentYearSummary.winRatePercent)
        assertEquals(47, comparison.allTimeSummary.winRatePercent)
        assertEquals(53, comparison.deltaPercent)
    }

    @Test
    fun `analytics omits current year comparison when two or fewer years exist`() {
        fun matchOn(id: String, year: Int, result: MatchResult): MatchRecord {
            val cal = java.util.Calendar.getInstance().apply {
                clear()
                set(year, java.util.Calendar.MAY, 10, 10, 0, 0)
            }
            return MatchRecord(
                id = id,
                userId = "u1",
                opponentId = "opp-1",
                opponentName = "Rival",
                opponentClub = null,
                teammateId = null,
                teammateName = null,
                opponent2Id = null,
                opponent2Name = null,
                sport = "TENNIS",
                format = MatchFormat.SINGLES.name,
                surface = CourtSurface.CLAY.name,
                matchDateMillis = cal.timeInMillis,
                durationMinutes = 45L,
                location = null,
                result = result.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 6L, 3L)),
                notes = null,
                rating = 3L,
                archived = false,
                createdAtMillis = cal.timeInMillis,
                updatedAtMillis = cal.timeInMillis,
            )
        }

        val twoYears = listOf(
            matchOn("a", 2025, MatchResult.LOST),
            matchOn("b", 2026, MatchResult.WON),
        )
        val analytics = TennisAnalytics.computeAdvancedAnalytics(
            matches = twoYears,
            opponents = emptyList(),
            locale = java.util.Locale.ENGLISH,
            currentYear = 2026,
        )
        assertNull(analytics.currentYearComparison)
    }

    @Test
    fun `light color theme registry defaults to Aqua Splash and resolves unknown values safely`() {
        assertEquals(LightColorTheme.AQUA_SPLASH, LightColorTheme.fromRaw("AQUA_SPLASH"))
        assertEquals(LightColorTheme.AQUA_SPLASH, LightColorTheme.fromRaw(null))
        assertEquals(LightColorTheme.AQUA_SPLASH, LightColorTheme.fromRaw("UNKNOWN_THEME"))
        assertTrue(LightThemePalettes.any { it.id == LightColorTheme.AQUA_SPLASH })
        val palette = resolveLightThemePalette(LightColorTheme.AQUA_SPLASH)
        assertEquals(R.string.light_theme_aqua_splash, palette.labelResId)
    }

    @Test
    fun `match share formatter outputs expected markdown lines and separator for multiple matches`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val singlesMatch = MatchRecord(
            id = "m1",
            opponentName = "Oscar A.",
            format = MatchFormat.SINGLES.name,
            surface = CourtSurface.HARD.name,
            matchDateMillis = 1_767_000_000_000L,
            durationMinutes = 90L,
            location = "Club Central Court 3",
            result = MatchResult.WON.name,
            decidedByTieBreak = false,
            sets = listOf(MatchSetItem(1L, 6L, 4L), MatchSetItem(2L, 7L, 5L)),
            notes = "Great serve",
            rating = 5L,
        )
        val doublesMatch = MatchRecord(
            id = "m2",
            opponentName = "Rival 1",
            opponent2Name = "Rival 2",
            teammateName = "Partner M.",
            format = MatchFormat.DOUBLES.name,
            surface = CourtSurface.CLAY.name,
            matchDateMillis = 1_766_900_000_000L,
            durationMinutes = 75L,
            location = null,
            result = MatchResult.LOST.name,
            decidedByTieBreak = true,
            sets = listOf(MatchSetItem(1L, 4L, 6L)),
            notes = null,
            rating = null,
        )

        val singleLines = formatMatchShareText(
            context = context,
            match = singlesMatch,
            userDisplayName = "Gilberto T.",
            locale = java.util.Locale.ENGLISH,
        ).lines()

        assertEquals("#TennisScoreSP - **WON**", singleLines[0])
        assertEquals("Gilberto T. vs", singleLines[1])
        assertEquals("Oscar A.", singleLines[2])
        assertEquals("Score: 6-4  7-5", singleLines[3])
        assertTrue(singleLines[4].startsWith("Hard · 90 min · "))
        assertTrue(singleLines[4].endsWith("· 🔥 · Great serve"))
        assertEquals("Location: Club Central Court 3", singleLines[5])

        val combined = formatMatchesShareText(
            context = context,
            matches = listOf(singlesMatch, doublesMatch),
            userDisplayName = "Gilberto T.",
            locale = java.util.Locale.ENGLISH,
        )
        assertTrue(combined.contains("\n\n---\n\n"))
        assertTrue(combined.contains("#TennisScoreSP - **LOST** (Tie-Break)"))
        assertTrue(combined.contains("Gilberto T. / Partner M. vs\nRival 1 / Rival 2"))
    }

    @Test
    fun `batch archive and soft delete only modify selected matches for the signed-in user`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TennisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tennisDao()
            fun entity(id: String, userId: String) = MatchEntity(
                id = id,
                userId = userId,
                opponentId = "opp-$id",
                opponentName = "Opp $id",
                opponentClub = null,
                teammateId = null,
                teammateName = null,
                opponent2Id = null,
                opponent2Name = null,
                sport = "TENNIS",
                format = MatchFormat.SINGLES.name,
                surface = CourtSurface.HARD.name,
                matchDateMillis = 1000L,
                durationMinutes = 60L,
                location = null,
                result = MatchResult.WON.name,
                decidedByTieBreak = false,
                sets = listOf(MatchSetItem(1L, 6L, 2L)),
                notes = null,
                rating = 4L,
                archived = false,
                createdAtMillis = 1000L,
                updatedAtMillis = 1000L,
            )
            dao.upsertMatches(
                listOf(
                    entity("m1", "u1"),
                    entity("m2", "u1"),
                    entity("m3", "u1"),
                    entity("m4", "u2"),
                )
            )

            dao.setMatchesArchivedTransaction("u1", listOf("m1", "m2", "m4"), archived = true, updatedAtMillis = 2000L)
            assertTrue(dao.getMatchOnce("u1", "m1")!!.archived)
            assertTrue(dao.getMatchOnce("u1", "m2")!!.archived)
            assertFalse(dao.getMatchOnce("u1", "m3")!!.archived)
            assertFalse(dao.getMatchOnce("u2", "m4")!!.archived)

            dao.softDeleteMatchesTransaction("u1", listOf("m2", "m4"), deletedAtMillis = 3000L)
            assertNull(dao.getMatchOnce("u1", "m1")!!.deletedAtMillis)
            assertEquals(3000L, dao.getMatchOnce("u1", "m2")!!.deletedAtMillis)
            assertNull(dao.getMatchOnce("u2", "m4")!!.deletedAtMillis)
        } finally {
            db.close()
        }
    }
}

