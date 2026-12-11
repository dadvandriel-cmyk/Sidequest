package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test

class CollectiblesTest {
    private fun record(id:String="one",category:Category=Category.FUN,mode:PlayMode?=null,finished:Boolean=false,status:String="Completed")=
        Record(id,id,category,status,20,1L,mode,finished)
    @Test fun emptyAndSkippedDoNotUnlock() {
        assertTrue(Collectibles.earned(Progress()).isEmpty())
        assertTrue(Collectibles.earned(Progress(history=listOf(record(status="Skipped")))).isEmpty())
    }
    @Test fun legacyHistoryEarnsCategoryAndFirst() {
        val p=Progress(history=listOf(record()))
        assertEquals(setOf("first","fun"),Collectibles.earned(p))
        assertEquals(2,Collectibles.newlyEarned(Progress(),p).size)
    }
    @Test fun modesAndChains() {
        val p=Progress(history=listOf(record("gen2:auction:0:mashup:0",Category.RANDOM,PlayMode.MYSTERY),record("two",Category.ADVENTURE,PlayMode.ADVENTURE,true)))
        assertTrue(Collectibles.earned(p).containsAll(listOf("first","random","adventure","mystery","chapters","chain","gen2")))
        assertNull(Collectibles.equipped(p.copy(equippedCollectible="party")))
        assertEquals("chain",Collectibles.equipped(p.copy(equippedCollectible="chain"))?.id)
    }
    @Test fun varietyAndLevel() {
        val p=Progress(xp=400,history=Category.entries.map{record(it.name,it)})
        assertTrue(Collectibles.earned(p).containsAll(listOf("variety","level5")))
        assertFalse("ten" in Collectibles.earned(p))
    }
}
