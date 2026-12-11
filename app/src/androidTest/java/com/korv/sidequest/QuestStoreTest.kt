package com.korv.sidequest

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class QuestStoreTest {
    @Test fun migrateAppendResetAndReopen(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val name="test-"+UUID.randomUUID()
        val prefs=context.getSharedPreferences(name,0)
        val a=Record("a","A",Category.FUN,"Completed",20,1)
        val b=Record("b","B",Category.GAMES,"Completed",30,2)
        val old=Progress(xp=20,history=listOf(a),seen=setOf("a"),favorites=setOf("a"))
        val original=ProgressCodec.encode(old)
        prefs.edit().putString("progress",original).commit()
        try{
            QuestStore(context,name,name).use{store->
                assertEquals(old,store.load().progress)
                store.save(old.copy(xp=50,history=listOf(b,a),seen=setOf("a","b")))
                assertEquals(original,prefs.getString("progress",null))
            }
            QuestStore(context,name,name).use{store->
                val p=store.load().progress
                assertEquals(listOf(b,a),p.history);assertEquals(setOf("a","b"),p.seen)
                store.save(Progress())
            }
            QuestStore(context,name,name).use{assertEquals(Progress(),it.load().progress)}
        }finally{context.deleteDatabase(name);context.deleteSharedPreferences(name)}
    }
    @Test fun unreadableLegacyIsNotReplaced(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val name="test-"+UUID.randomUUID()
        val prefs=context.getSharedPreferences(name,0)
        prefs.edit().putString("progress","not-json").commit()
        try{
            QuestStore(context,name,name).use{store->
                assertTrue(runCatching{store.load()}.isFailure)
                assertEquals("not-json",prefs.getString("progress",null))
            }
        }finally{context.deleteDatabase(name);context.deleteSharedPreferences(name)}
    }
}
