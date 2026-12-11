package com.korv.sidequest

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

@RunWith(AndroidJUnit4::class)
class ProgressCodecTest {
    private val record=Record("gen2:auction:1","Auction",Category.RANDOM,"Completed",20,42,PlayMode.QUICK)
    private val custom=Quest("custom-1",Category.FUN,"Custom","Something fun",5,Place.INDOOR,Energy.LOW,custom=true)
    private val profile=Progress(xp=20,history=listOf(record),favorites=setOf(record.id),seen=setOf(record.id),custom=listOf(custom),displayedId=record.id,equippedCollectible="first",checkedSteps=setOf(0,2))
    @Test fun backupRoundTrip(){
        assertEquals(profile,ProgressCodec.decodeBackup(ProgressCodec.encode(profile)))
    }
    @Test fun malformedHistoryRecordIsIsolated(){
        val obj=JSONObject(ProgressCodec.encode(profile))
        obj.getJSONArray("history").put(JSONObject().put("id","broken"))
        val result=ProgressCodec.decode(obj.toString())
        assertEquals(1,result.skipped);assertEquals(listOf(record),result.progress.history)
        assertEquals(profile.xp,result.progress.xp);assertEquals(profile.custom,result.progress.custom)
    }
    @Test fun legacyDefaultsAndGrowthMigration(){
        val obj=JSONObject(ProgressCodec.encode(profile))
        obj.remove("schema");obj.remove("equippedCollectible");obj.remove("mode")
        obj.getJSONArray("history").getJSONObject(0).put("category","GROWTH").remove("mode")
        val p=ProgressCodec.decode(obj.toString()).progress
        assertEquals(Category.RANDOM,p.history.single().category);assertNull(p.history.single().mode)
        assertEquals(PlayMode.CLASSIC,p.mode);assertNull(p.equippedCollectible)
    }
    @Test fun metadataDoesNotRewriteHistoryOrSeen(){
        val o=JSONObject(ProgressCodec.encode(profile,false))
        assertFalse(o.has("history"));assertFalse(o.has("seen"));assertEquals(20,o.getInt("xp"))
    }
    @Test(expected=Exception::class) fun invalidBackupRejected(){
        val o=JSONObject(ProgressCodec.encode(profile)).put("history",JSONObject())
        ProgressCodec.decodeBackup(o.toString())
    }
    @Test(expected=Exception::class) fun futureSchemaRejected(){
        ProgressCodec.decode(JSONObject().put("schema",99).toString())
    }
    @Test(expected=Exception::class) fun invalidRecordBackupRejected(){
        val o=JSONObject(ProgressCodec.encode(profile))
        o.getJSONArray("history").put(JSONObject())
        ProgressCodec.decodeBackup(o.toString())
    }
}
