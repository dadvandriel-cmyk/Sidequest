package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SmartQuestEngineTest {
    @Test fun catalogCounts() {
        assertEquals(36,SmartQuestEngine.familyCount)
        assertEquals(15552L,SmartQuestEngine.count(Filters(format=Format.SINGLE)))
        assertEquals(20901888L,SmartQuestEngine.count(Filters(format=Format.CHAIN)))
        assertEquals(20984000L+ExpeditionEngine.totalCount,GameModes.totalCount)
        assertEquals(0L,SmartQuestEngine.count(Filters(format=Format.CLASSIC)))
    }
    @Test fun generatedIdsResolveAndAvoidExactDuplicates() {
        val seen=mutableSetOf<String>();val recent=mutableListOf<String>();val random=Random(42)
        val families=mutableSetOf<String>()
        repeat(500){
            val q=SmartQuestEngine.draw(Filters(),seen,recent,null,emptyMap(),random)!!
            assertTrue(seen.add(q.id));assertEquals(q,SmartQuestEngine.resolve(q.id))
            families.add(q.id.split(':')[1])
            assertTrue(q.steps.isEmpty() || q.steps.size==2)
            assertFalse(q.description.contains('@'));assertTrue(q.steps.none{'@' in it})
            recent.add(0,q.id);if(recent.size>24)recent.removeAt(recent.lastIndex)
        }
        assertTrue(families.size>=30)
    }
    @Test fun filtersAndCompatiblePairs() {
        val random=Random(9)
        for(c in Category.entries) for(place in listOf(Place.INDOOR,Place.OUTDOOR)) for(company in Company.entries) for(format in Format.entries) for(supply in listOf(null)+Supplies.entries){
            val f=Filters(category=c,place=place,company=company,format=format,supplies=supply,maxMinutes=10)
            val q=SmartQuestEngine.draw(f,emptySet(),emptyList(),null,emptyMap(),random)
            assertEquals(SmartQuestEngine.count(f)==0L,q==null)
            if(q!=null){
                assertEquals(listOf(q),QuestEngine.eligible(listOf(q),f))
                assertEquals(format==Format.CHAIN,q.steps.isNotEmpty())
                assertEquals(q,SmartQuestEngine.resolve(q.id))
                if(q.steps.isNotEmpty())assertNotEquals(q.id.split(':')[1],q.id.split(':')[3])
            }
        }
    }
    @Test fun invalidIds() {
        assertNull(SmartQuestEngine.resolve("gen2:auction:-1"))
        assertNull(SmartQuestEngine.resolve("gen2:auction:432"))
        assertNull(SmartQuestEngine.resolve("gen2:auction:0:walkdetails:0"))
        assertNull(SmartQuestEngine.resolve("gen2:auction:0:auction:0"))
    }
}
