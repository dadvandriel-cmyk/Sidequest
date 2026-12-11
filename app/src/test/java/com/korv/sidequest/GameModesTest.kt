package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameModesTest {
    private val library=GameModes.bonusQuests + listOf(
        Quest("custom-social",Category.FUN,"Custom","Custom",5,Place.INDOOR,Energy.LOW,Company.SOCIAL,custom=true),
        Quest("custom-lazy",Category.FUN,"Custom","Custom",5,Place.INDOOR,Energy.LOW,custom=true),
        Quest("long",Category.RANDOM,"Long","Long",60,Place.OUTDOOR,Energy.HIGH),
        Quest("paid",Category.FUN,"Paid","Paid",5,Place.INDOOR,Energy.LOW,Company.SOCIAL,paid=true)
    )
    private fun draw(mode:PlayMode,f:Filters=Filters(),random:Random=Random(5),seen:Set<String> = emptySet())=
        GameModes.draw(library,mode,f,seen,emptyList(),null,emptyMap(),random)

    @Test fun quickIsAtMostFiveMinutesAndSingle() {
        val random=Random(5)
        val seen=mutableSetOf<String>()
        repeat(300){
            val q=draw(PlayMode.QUICK,random=random,seen=seen)!!
            assertTrue(q.minutes in 1..5);assertTrue(q.steps.isEmpty());assertTrue(seen.add(q.id))
        }
        assertTrue(seen.any{it.startsWith("quick-")})
    }
    @Test fun partyRequiresLocalSocialActivities() {
        val random=Random(9)
        repeat(200){
            val q=draw(PlayMode.PARTY,Filters(company=Company.SOLO,place=Place.OUTDOOR,freeOnly=false),random)!!
            assertEquals(Company.SOCIAL,q.company);assertNotEquals(Place.OUTDOOR,q.place);assertFalse(q.paid);assertFalse(q.custom)
        }
    }
    @Test fun lazyIsIndoorSoloLowEnergy() {
        val random=Random(13)
        repeat(200){
            val q=draw(PlayMode.LAZY,Filters(place=Place.OUTDOOR,energy=Energy.HIGH,company=Company.SOCIAL),random)!!
            assertNotEquals(Place.OUTDOOR,q.place);assertEquals(Energy.LOW,q.energy);assertEquals(Company.SOLO,q.company)
            assertFalse(q.paid);assertFalse(q.custom);assertTrue(q.steps.isEmpty())
        }
    }
    @Test fun rouletteOnlyOffersEligibleCategories() {
        val f=Filters(category=Category.FUN,maxMinutes=5)
        assertEquals(listOf(Category.FUN),GameModes.available(library,PlayMode.ROULETTE,f))
        assertTrue(GameModes.available(library,PlayMode.ROULETTE,f.copy(maxMinutes=1,supplies=Supplies.PAPER)).isEmpty())
    }
    @Test fun adventureChoicesRespectFiltersAndAvoidPreviousWhenPossible() {
        val options=GameModes.nextAdventureOptions(library,Filters(),Category.RANDOM)
        assertTrue(options.isNotEmpty());assertFalse(Category.RANDOM in options);assertTrue(options.size<=3)
        assertEquals(listOf(Category.FUN),GameModes.nextAdventureOptions(library,Filters(category=Category.FUN),Category.FUN))
        options.forEach{assertEquals(it,draw(PlayMode.ADVENTURE,Filters(category=it))!!.category)}
    }
    @Test fun bonusIdsAreStableAndDistinct() {
        assertEquals(12,GameModes.bonusQuests.map{it.id}.distinct().size)
        GameModes.bonusQuests.forEach{assertEquals(it,GameModes.resolve(it.id))}
        assertNull(GameModes.resolve("missing"))
    }
}
