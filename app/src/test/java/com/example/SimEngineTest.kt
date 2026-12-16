package com.example

import com.example.game.BattleOutcome
import com.example.game.BattleRank
import com.example.game.CreateMatchOptions
import com.example.game.DEFAULT_TUNING
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.MAP_ORDER
import com.example.game.MapId
import com.example.game.OrderType
import com.example.game.PlayableFaction
import com.example.game.RewardRelicId
import com.example.game.SkirmishResources
import com.example.game.castDivineShield
import com.example.game.castPaladinLight
import com.example.game.castSunwardSlam
import com.example.game.createInitialProgression
import com.example.game.createM01GymState
import com.example.game.getHero
import com.example.game.isChapterUnlocked
import com.example.game.issueMoveOrder
import com.example.game.recordChapterVictory
import com.example.game.stepSim
import com.example.game.toggleDayNight
import com.example.i18n.LangCode
import com.example.i18n.getStrings
import com.example.styles.STYLE_DIRECTIONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimEngineTest {
    @Test
    fun allFiveMapsInitializeCleanlyForBothFactions() {
        for (mapId in MAP_ORDER) {
            for (faction in PlayableFaction.entries) {
                val state = createM01GymState(
                    seed = 1412,
                    tuning = DEFAULT_TUNING,
                    difficulty = Difficulty.TACTICIAN,
                    mapId = mapId,
                    options = CreateMatchOptions(playerFaction = faction, gameMode = GameMode.CAMPAIGN),
                )
                assertEquals(BattleOutcome.PLAYING, state.outcome)
                assertEquals(faction, state.playerFaction)
                assertNotNull("Expected a hero on $mapId for $faction", getHero(state))
                assertTrue("Expected buildings on $mapId", state.buildings.isNotEmpty())
                assertTrue("Expected units on $mapId", state.units.isNotEmpty())
            }
        }
    }

    @Test
    fun simulationStepMovesSquadAndShiftsDayNight() {
        val state = createM01GymState(
            seed = 42,
            mapId = MapId.DUSKWOOD_FORD,
            options = CreateMatchOptions(playerFaction = PlayableFaction.ALLIANCE),
        )
        val hero = getHero(state)!!
        val startX = hero.x
        val startY = hero.y
        issueMoveOrder(state, startX + 180f, startY)
        assertEquals(OrderType.MOVE, hero.order)

        repeat(40) {
            stepSim(state, 0.05f, DEFAULT_TUNING)
        }
        assertTrue("Hero should advance toward move target", hero.x > startX + 20f)
        assertEquals(2.0f, state.simTime, 0.01f)

        val beforeNight = state.targetNightMix
        toggleDayNight(state)
        assertTrue(state.targetNightMix != beforeNight)
        repeat(40) {
            stepSim(state, 0.05f, DEFAULT_TUNING)
        }
        assertTrue(state.nightMix > 0.5f)
    }

    @Test
    fun heroAbilitiesRespectCooldownAndLevelGates() {
        val state = createM01GymState(
            seed = 77,
            mapId = MapId.DUSKWOOD_FORD,
            options = CreateMatchOptions(
                playerFaction = PlayableFaction.ALLIANCE,
                gameMode = GameMode.SKIRMISH,
                startingResources = SkirmishResources.DEATHMATCH,
            ),
        )
        val hero = getHero(state)!!
        hero.hp = hero.maxHp * 0.6f
        hero.mana = hero.maxMana

        assertTrue(castPaladinLight(state, tuning = DEFAULT_TUNING))
        assertTrue(hero.qCooldown > 0f)
        assertFalse("Q cooldown prevents immediate recast", castPaladinLight(state, tuning = DEFAULT_TUNING))

        assertTrue(castSunwardSlam(state, DEFAULT_TUNING))
        assertTrue(hero.wCooldown > 0f)

        hero.mana = hero.maxMana
        assertFalse("Divine Shield locked below level 4", castDivineShield(state, DEFAULT_TUNING))
        hero.level = 4
        assertTrue(castDivineShield(state, DEFAULT_TUNING))
        assertTrue(hero.invulnTimer > 0f)
    }

    @Test
    fun campaignProgressionUnlocksChaptersAndAwardsRelics() {
        var prog = createInitialProgression()
        assertTrue(isChapterUnlocked(prog, MapId.DUSKWOOD_FORD, GameMode.CAMPAIGN))
        assertFalse(isChapterUnlocked(prog, MapId.MOONWELL_GLADE, GameMode.CAMPAIGN))
        assertTrue(isChapterUnlocked(prog, MapId.BLOODTUSK_CITADEL, GameMode.SKIRMISH))

        prog = recordChapterVictory(prog, MapId.DUSKWOOD_FORD, BattleRank.S, Difficulty.NIGHTMARE)
        assertTrue(isChapterUnlocked(prog, MapId.MOONWELL_GLADE, GameMode.CAMPAIGN))
        assertTrue(prog.rewards.contains(RewardRelicId.ELBE_SEAL))
        assertEquals(3, prog.records[MapId.DUSKWOOD_FORD]?.stars)
    }

    @Test
    fun allSixteenLanguagesAndFourStylesAreAvailable() {
        assertEquals(16, LangCode.entries.size)
        for (lang in LangCode.entries) {
            val s = getStrings(lang)
            assertTrue(s.playBattle.isNotBlank())
            assertTrue(s.chronicles.isNotEmpty())
        }
        assertTrue(LangCode.AR.rtl)
        assertTrue(LangCode.FA.rtl)
        assertFalse(LangCode.EN.rtl)
        assertEquals(4, STYLE_DIRECTIONS.size)
    }
}
