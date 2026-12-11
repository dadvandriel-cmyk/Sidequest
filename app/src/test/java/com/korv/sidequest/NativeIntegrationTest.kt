package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test

class NativeIntegrationTest {
    @Test fun onlyKnownActionsAccepted(){
        assertTrue(NativeActions.valid(NativeActions.QUICK))
        assertTrue(NativeActions.valid(NativeActions.EXPLORE))
        assertTrue(NativeActions.valid(NativeActions.ACTIVE))
        assertTrue(NativeActions.valid(NativeActions.PROFILE))
        assertFalse(NativeActions.valid(null));assertFalse(NativeActions.valid("other"))
    }
    @Test fun widgetsNeverContainQuestTextOrLocation(){
        val q=Quest("example",Category.ADVENTURE,"Private title","Private objective",5,Place.OUTDOOR,Energy.LOW,steps=listOf("first","second"))
        val s=NativeSurfaces.snapshot(Progress(xp=150,checkedSteps=setOf(0,9)),q)
        assertEquals(NativeSnapshot(true,1,2,2,150,0),s)
        assertFalse(s.toString().contains("Private"))
        assertEquals(0,NativeSurfaces.snapshot(Progress(checkedSteps=setOf(0)),null).done)
    }
    @Test fun shareTextContainsObjectivesButNoProgressHistory(){
        val q=Quest("example",Category.ADVENTURE,"Color hunt","Look for colors",5,Place.INDOOR,Energy.LOW,steps=listOf("Red","Blue"))
        val text=NativeActions.shareText(q)
        assertTrue(text.contains("Color hunt"));assertTrue(text.contains("1. Red"));assertTrue(text.contains("2. Blue"))
        assertFalse(text.contains("example"))
    }
}
