package com.korv.sidequest
import org.junit.Test
import org.junit.Assert.*
import kotlin.random.Random
class QuestEngineTest {
    private val a=Quest("a",Category.FUN,"a","a",5,Place.INDOOR,Energy.LOW)
    private val b=Quest("b",Category.FUN,"b","b",15,Place.OUTDOOR,Energy.MEDIUM,Company.SOCIAL,true)
    private val c=Quest("c",Category.BULLSHIT,"c","c",5,Place.ANY,Energy.LOW)
    @Test fun filters() { assertEquals(listOf(a),QuestEngine.eligible(listOf(a,b,c),Filters(category=Category.FUN,place=Place.INDOOR,maxMinutes=5,energy=Energy.LOW,company=Company.SOLO))) }
    @Test fun avoidsRecent() { assertEquals(c,QuestEngine.draw(listOf(a,b,c),Filters(),listOf(a.id),null,Random(1))) }
    @Test fun avoidsCurrent() { assertEquals(c,QuestEngine.draw(listOf(a,c),Filters(),emptyList(),a.id,Random(1))) }
    @Test fun fallback() { assertEquals(a,QuestEngine.draw(listOf(a),Filters(),listOf(a.id),a.id)) }
    @Test fun emptyPool() { assertNull(QuestEngine.draw(listOf(a),Filters(category=Category.ADVENTURE),emptyList(),null)) }
    @Test fun progression() { assertEquals(2,QuestEngine.level(100)); assertEquals(20,a.xp) }
}
