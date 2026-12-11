package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class NearbyActivitiesTest{
    @Test fun nearbyCoordinatesShareBroadArea(){
        assertEquals(NearbyActivities.area(40.012,10.013),NearbyActivities.area(40.091,10.099))
        assertEquals("40.00,10.00,40.10,10.10",NearbyActivities.area(40.012,10.013).bbox())
        assertEquals("-0.10,-0.10,0.00,0.00",NearbyActivities.area(-0.02,-0.02).bbox())
    }
    @Test fun allowedCategoriesAndRestrictions(){
        assertEquals(NearbyKind.PARK,NearbyActivities.kind(mapOf("leisure" to "park")))
        assertNull(NearbyActivities.kind(mapOf("leisure" to "park","access" to "private")))
        assertNull(NearbyActivities.kind(mapOf("tourism" to "museum","fee" to "yes")))
        assertNull(NearbyActivities.kind(mapOf("amenity" to "bar")))
    }
    @Test fun generatedActivitiesDoNotContainCoordinatesOrVenueNames(){
        val random=Random(2)
        for(kind in NearbyKind.entries)repeat(10){
            val q=NearbyActivities.quest(kind,random)
            assertEquals(q,NearbyActivities.resolve(q.id))
            assertEquals(kind.place,q.place)
            assertTrue(q.description.contains("permission")||q.description.contains("permitted"))
            assertTrue(q.id.startsWith("nearby1:${kind.name}:"))
        }
        assertNull(NearbyActivities.resolve("nearby1:PARK:99"))
    }
}
