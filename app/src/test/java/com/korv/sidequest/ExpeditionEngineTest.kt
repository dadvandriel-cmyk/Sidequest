package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ExpeditionEngineTest {
    @Test fun catalogCountsAndFilters(){
        assertEquals(37,ExpeditionEngine.familyCount)
        assertEquals(12728L,ExpeditionEngine.totalCount)
        assertEquals(31L*344,ExpeditionEngine.count(Filters(place=Place.OUTDOOR)))
        assertEquals(6L*344,ExpeditionEngine.count(Filters(place=Place.INDOOR)))
        assertEquals(0L,ExpeditionEngine.count(Filters(format=Format.CLASSIC)))
    }
    @Test fun distinctOutdoorExpeditionsResolve(){
        val seen=mutableSetOf<String>();val recent=mutableListOf<String>();val random=Random(87)
        val f=Filters(place=Place.OUTDOOR,format=Format.CHAIN,maxMinutes=15,company=Company.SOLO,supplies=Supplies.NONE)
        repeat(300){
            val q=ExpeditionEngine.draw(f,seen,recent,null,emptyMap(),random)!!
            assertTrue(seen.add(q.id));assertEquals(q,ExpeditionEngine.resolve(q.id))
            assertEquals(Place.OUTDOOR,q.place);assertEquals(3,q.steps.distinct().size)
            assertEquals(Company.SOLO,q.company);assertTrue(q.minutes<=15);assertTrue(q.description.contains("permission"))
            recent.add(0,q.id);if(recent.size>24)recent.removeAt(recent.lastIndex)
        }
    }
    @Test fun outsideSelectionPrioritizesPhysicalMissions(){
        val f=Filters(place=Place.OUTDOOR,maxMinutes=5,format=Format.SINGLE,supplies=Supplies.NONE)
        val random=Random(5);val seen=mutableSetOf<String>()
        repeat(40){
            val q=GameModes.draw(emptyList(),PlayMode.CLASSIC,f,seen,emptyList(),null,emptyMap(),random)!!
            assertTrue(q.id.startsWith("gen3:"));assertEquals(Place.OUTDOOR,q.place)
            assertTrue(q.steps.isEmpty());assertTrue(seen.add(q.id))
        }
    }
    @Test fun outdoorPartyAndIndoorAlternative(){
        val q=GameModes.draw(emptyList(),PlayMode.PARTY,Filters(place=Place.OUTDOOR,category=Category.GAMES,supplies=Supplies.NONE),emptySet(),emptyList(),null,emptyMap(),Random(3))!!
        assertEquals(Place.OUTDOOR,q.place);assertEquals(Company.SOCIAL,q.company)
        assertEquals(Place.INDOOR,GameModes.filters(PlayMode.PARTY,Filters()).place)
        val indoor=ExpeditionEngine.draw(Filters(place=Place.INDOOR),emptySet(),emptyList(),null,emptyMap(),Random(4))!!
        assertEquals(Place.INDOOR,indoor.place)
    }
    @Test fun malformedIdsAndSupplies(){
        assertNull(ExpeditionEngine.resolve("gen3:naturehunt:0:0:1"))
        assertNull(ExpeditionEngine.resolve("gen3:naturehunt:8"))
        assertNull(ExpeditionEngine.resolve("gen3:nope:0"))
        assertEquals(0L,ExpeditionEngine.count(Filters(place=Place.OUTDOOR,company=Company.SOCIAL,category=Category.CREATIVE,supplies=Supplies.NONE)))
    }
    @Test fun explorerCollectiblesOnlyForCompletedOutsideMissions(){
        fun record(id:String,status:String="Completed")=Record(id,id,Category.ADVENTURE,status,20,1)
        val p=Progress(history=listOf(record("gen3:naturehunt:0:1:2"),record("gen3:colortrail:1"),record("gen3:landmark:0")))
        assertTrue(Collectibles.earned(p).containsAll(listOf("fieldkit","fieldjournal","fieldvariety")))
        assertFalse("fieldkit" in Collectibles.earned(Progress(history=listOf(record("gen3:roomhunt:0"),record("gen3:naturehunt:0","Skipped")))))
    }
}
