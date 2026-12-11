package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class DirectorTest {
    @Test fun boardRespectsContext(){
        val request=DirectorRequest(place=Place.OUTDOOR,minutes=5,company=Company.SOLO,style=AdventureStyle.EXPLORATION,supplies=Supplies.NONE)
        val board=AdventureDirector.board(request,emptyList(),emptySet(),emptyList(),emptyMap(),Random(3))
        assertTrue(board.isNotEmpty());assertTrue(board.size<=3)
        assertEquals(board.size,board.map{it.id}.distinct().size)
        board.forEach{q->assertEquals(Place.OUTDOOR,q.place);assertEquals(Company.SOLO,q.company);assertEquals(Category.ADVENTURE,q.category);assertTrue(q.minutes<=5);assertFalse(q.paid)}
    }
    @Test fun campaignTreeHasFourDistinctEndings(){
        assertEquals(4,Campaigns.catalog.size)
        Campaigns.catalog.forEach{c->
            val start=Campaigns.resolve("campaign1:${c.key}:start")!!
            val branches=Campaigns.next(start.id);assertEquals(2,branches.size)
            val endings=branches.flatMap{Campaigns.next(it.id)}
            assertEquals(4,endings.map{it.id}.distinct().size)
            assertTrue(endings.all{Campaigns.isEnding(it.id)&&it.place==c.place})
        }
        assertNull(Campaigns.resolve("campaign1:artifact:missing"))
        assertTrue(Campaigns.next("campaign1:artifact").isEmpty())
    }
    @Test fun nearbyRankingRespectsContextAndExplicitFreeTags(){
        val park=NearbyPlace("1","Park",NearbyKind.PARK,true,true)
        val library=NearbyPlace("2","Library",NearbyKind.LIBRARY,true,true)
        val museum=NearbyPlace("3","Museum",NearbyKind.MUSEUM,false,true)
        val all=listOf(park,museum,library)
        assertEquals(library,NearbyActivities.ranked(all,Place.INDOOR).first())
        assertEquals(listOf(park,library),NearbyActivities.ranked(all,Place.OUTDOOR,true))
    }
    @Test fun quickWidgetPreviewDoesNotRepeatOrRequireTravel(){
        val q=NativeSurfaces.choosePreview(null,Random(9))!!
        val next=NativeSurfaces.choosePreview(q.id,Random(9))!!
        assertNotEquals(q.id,next.id)
        assertEquals(Place.INDOOR,next.place);assertEquals(Company.SOLO,next.company)
        assertTrue(next.minutes<=5&&next.steps.isEmpty())
        assertTrue(NativeActions.valid(NativeActions.WIDGET_PLAY))
        assertFalse(NativeActions.valid(NativeActions.WIDGET_SHUFFLE))
    }
    @Test fun archiveNamesAreBounded(){
        assertTrue(JournalArchive.validName("discovery-1.jpg"))
        assertFalse(JournalArchive.validName("../discovery-1.jpg"))
        assertFalse(JournalArchive.validName("/discovery-1.jpg"))
        assertFalse(JournalArchive.validName("discovery-1.jpg/other"))
    }
}
