package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ProceduralEngineTest {
    private val engine=ProceduralEngine
    @Test fun countAndChains() {
        assertEquals(66560,engine.totalCount)
        assertEquals(33280,engine.count(Filters(format=Format.CHAIN)))
        assertEquals(33280,engine.count(Filters(format=Format.SINGLE)))
        assertEquals(0,engine.count(Filters(format=Format.CLASSIC)))
    }
    @Test fun entertainmentCategoriesAndRetiredIds() {
        assertFalse(Category.entries.any { it.name == "GROWTH" })
        assertEquals(10240,engine.count(Filters(category=Category.GAMES)))
        for (key in listOf("teach","notes","organize","explain")) {
            assertNull(engine.resolve("gen1:$key:0:0"))
        }
        val random=Random(12)
        repeat(100) {
            val q=engine.draw(emptyList(),Filters(category=Category.GAMES),emptySet(),emptyList(),null,emptyMap(),random)!!
            assertEquals(Category.GAMES,q.category)
            assertEquals(q,engine.resolve(q.id))
        }
    }
    @Test fun noRepeatsAndStableIds() {
        val seen=mutableSetOf<String>(); val random=Random(42)
        repeat(3000) {
            val q=engine.draw(emptyList(),Filters(),seen,emptyList(),null,emptyMap(),random)!!
            assertTrue(seen.add(q.id)); assertEquals(q,engine.resolve(q.id))
            assertTrue(q.steps.isEmpty() || q.steps.size==3)
            assertFalse(q.description.contains('@')); assertTrue(q.steps.none { '@' in it })
        }
    }
    @Test fun filters() {
        val random=Random(3)
        for(c in Category.entries) for(place in listOf(Place.INDOOR,Place.OUTDOOR)) for(energy in Energy.entries) for(company in Company.entries) for(format in Format.entries) for(supply in listOf(null)+Supplies.entries) {
            val f=Filters(category=c,place=place,energy=energy,company=company,format=format,supplies=supply,maxMinutes=15)
            val q=engine.draw(emptyList(),f,emptySet(),emptyList(),null,emptyMap(),random)
            assertEquals(engine.count(f)==0,q==null)
            if(q!=null) { assertEquals(listOf(q),QuestEngine.eligible(listOf(q),f)); assertEquals(format==Format.CHAIN,q.steps.isNotEmpty()); assertEquals(q,engine.resolve(q.id)) }
        }
    }
    @Test fun classicAndInvalidIds() {
        val q=Quest("classic",Category.FUN,"Original","Original",5,Place.INDOOR,Energy.LOW)
        assertEquals(q,engine.draw(listOf(q),Filters(format=Format.CLASSIC),emptySet(),emptyList(),null,emptyMap()))
        assertEquals(q,engine.draw(listOf(q),Filters(format=Format.CLASSIC),setOf(q.id),listOf(q.id),q.id,emptyMap()))
        assertNull(engine.resolve("gen1:review:0:-1")); assertNull(engine.resolve("gen1:review:3:0")); assertNull(engine.resolve("gen1:review:0:99999"))
    }
    @Test fun exhaustion() {
        val f=Filters(category=Category.BULLSHIT,format=Format.SINGLE,supplies=Supplies.NONE,energy=Energy.MEDIUM)
        val seen=mutableSetOf<String>(); val random=Random(42)
        repeat(engine.count(f)) { assertTrue(seen.add(engine.draw(emptyList(),f,seen,emptyList(),null,emptyMap(),random)!!.id)) }
        val recent=seen.take(50); val q=engine.draw(emptyList(),f,seen,recent,null,emptyMap(),random)!!
        assertTrue(q.id in seen); assertFalse(q.id in recent)
    }
    @Test fun preferenceWeight() {
        fun favored(rating:Int):Int {
            val random=Random(9)
            return (1..2000).count { engine.draw(emptyList(),Filters(category=Category.BULLSHIT,format=Format.SINGLE),emptySet(),emptyList(),null,mapOf("template:review" to rating),random)!!.id.startsWith("gen1:review:") }
        }
        assertTrue(favored(2)>favored(-2))
    }
}
