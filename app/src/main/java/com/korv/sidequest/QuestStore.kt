package com.korv.sidequest

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

internal data class LoadedProgress(val progress:Progress,val recoveredEntries:Int=0)
internal class QuestStore(context:Context,dbName:String="sidequest-progress.db",prefsName:String="sidequest"):SQLiteOpenHelper(context.applicationContext,dbName,null,1,android.database.DatabaseErrorHandler{throw android.database.sqlite.SQLiteDatabaseCorruptException("Sidequest database is corrupt; original retained")}) {
    private val app=context.applicationContext
    private val prefs=app.getSharedPreferences(prefsName,Context.MODE_PRIVATE)
    val builtIn:List<Quest> by lazy {
        val a=JSONArray(app.assets.open("quests.json").bufferedReader().use{it.readText()})
        (0 until a.length()).map{ProgressCodec.decodeQuest(a.getJSONObject(it))}
    }
    private var last:Progress?=null
    override fun onCreate(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE state (id INTEGER PRIMARY KEY CHECK(id=1), body TEXT NOT NULL, recovered INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE history (seq INTEGER PRIMARY KEY AUTOINCREMENT, body TEXT NOT NULL)")
        db.execSQL("CREATE TABLE seen (id TEXT PRIMARY KEY NOT NULL)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){error("No migration from $oldVersion to $newVersion")}
    private fun <T> transaction(db:SQLiteDatabase,block:()->T):T{
        db.beginTransaction()
        try{val result=block();db.setTransactionSuccessful();return result}finally{db.endTransaction()}
    }
    @Synchronized fun load():LoadedProgress {
        val db=writableDatabase
        val existing=db.query("state",arrayOf("body","recovered"),"id=1",null,null,null,null).use{c->if(c.moveToFirst())c.getString(0) to c.getInt(1) else null}
        if(existing==null){
            // Preserve the original preferences unchanged, even if migration fails.
            val legacy=ProgressCodec.decode(prefs.getString("progress","{}")?:"{}")
            write(legacy.progress,legacy.skipped)
            return LoadedProgress(legacy.progress,legacy.skipped)
        }
        val decoded=ProgressCodec.decode(existing.first)
        var skipped=existing.second+decoded.skipped
        val history=db.query("history",arrayOf("body"),null,null,null,null,"seq DESC").use{c->buildList{
            while(c.moveToNext())try{add(ProgressCodec.decodeRecord(JSONObject(c.getString(0))))}catch(e:Exception){skipped++}
        }}
        val seen=db.query("seen",arrayOf("id"),null,null,null,null,null).use{c->buildSet{while(c.moveToNext())add(c.getString(0))}}
        val p=decoded.progress.copy(history=history,seen=seen+decoded.progress.recent+history.map{it.id})
        last=p
        return LoadedProgress(p,skipped)
    }
    @Synchronized fun save(p:Progress){write(p,null)}
    private fun write(p:Progress,recovered:Int?){
        val db=writableDatabase
        val before=last
        transaction(db){
            val recovery=recovered?:db.query("state",arrayOf("recovered"),"id=1",null,null,null,null).use{if(it.moveToFirst())it.getInt(0)else 0}
            val prior=before?.history
            if(prior==null || prior!=p.history){
                val added=p.history.size-(prior?.size?:0)
                val append=prior!=null && added>=0 && p.history.subList(added,p.history.size)==prior
                if(!append)db.delete("history",null,null)
                val records=if(append)p.history.take(added)else p.history
                records.asReversed().forEach{r->db.insertOrThrow("history",null,ContentValues().apply{put("body",ProgressCodec.encodeRecord(r).toString())})}
            }
            if(before==null || !p.seen.containsAll(before.seen)){
                db.delete("seen",null,null)
                p.seen.forEach{insertSeen(db,it)}
            }else if(before.seen!=p.seen)(p.seen-before.seen).forEach{insertSeen(db,it)}
            db.insertWithOnConflict("state",null,ContentValues().apply{put("id",1);put("body",ProgressCodec.encode(p,false));put("recovered",recovery)},SQLiteDatabase.CONFLICT_REPLACE).also{check(it!=-1L){"Could not save profile"}}
        }
        last=p
    }
    private fun insertSeen(db:SQLiteDatabase,id:String){
        db.insertWithOnConflict("seen",null,ContentValues().apply{put("id",id)},SQLiteDatabase.CONFLICT_IGNORE)
    }
}
