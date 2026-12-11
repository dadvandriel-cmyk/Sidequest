package com.korv.sidequest

import org.json.JSONArray
import org.json.JSONObject

data class Record(val id: String, val title: String, val category: Category, val status: String, val xp: Int, val at: Long, val mode: PlayMode? = null, val adventureFinished: Boolean = false)
data class Progress(val xp: Int = 0, val favorites: Set<String> = emptySet(), val history: List<Record> = emptyList(), val recent: List<String> = emptyList(), val custom: List<Quest> = emptyList(), val activeId: String? = null, val filters: Filters = Filters(), val seen: Set<String> = emptySet(), val ratings: Map<String,Int> = emptyMap(), val displayedId: String? = null, val mode: PlayMode = PlayMode.CLASSIC, val adventureStep: Int = 1, val adventureChoice: Boolean = false, val mysteryRevealed: Boolean = false, val adventureCategory: Category? = null, val equippedCollectible: String? = null, val checkedSteps:Set<Int> = emptySet(), val campaignChoiceFrom:String?=null)

internal data class DecodedProgress(val progress:Progress,val skipped:Int)
internal object ProgressCodec {
    private inline fun <reified T:Enum<T>> enumOrNull(s:String):T?=enumValues<T>().find{it.name==s}
    private fun category(s:String)=if(s=="GROWTH")Category.RANDOM else Category.valueOf(s)
    private fun retired(id:String)=id.startsWith("growth-")||listOf("teach","notes","organize","explain").any{id.startsWith("gen1:$it:")}
    private fun id(s:String)=s.takeIf{it.isNotBlank()&&it!="null"&&!retired(it)}
    fun decodeQuest(o:JSONObject):Quest=Quest(o.getString("id"),category(o.getString("category")),o.getString("title"),o.getString("description"),o.getInt("minutes").also{require(it in 1..120)},Place.valueOf(o.getString("place")),Energy.valueOf(o.getString("energy")),Company.valueOf(o.optString("company","SOLO")),o.optBoolean("paid"),o.optBoolean("custom"),strings(o.optJSONArray("steps")))
    fun encodeQuest(q:Quest)=JSONObject().put("id",q.id).put("category",q.category.name).put("title",q.title).put("description",q.description).put("minutes",q.minutes).put("place",q.place.name).put("energy",q.energy.name).put("company",q.company.name).put("paid",q.paid).put("custom",q.custom).put("steps",JSONArray(q.steps))
    fun decodeRecord(o:JSONObject)=Record(o.getString("id"),o.getString("title"),category(o.getString("category")),o.getString("status").also{require(it=="Completed"||it=="Skipped")},o.getInt("xp").coerceAtLeast(0),o.getLong("at").also{require(it>=0)},enumOrNull<PlayMode>(o.optString("mode")),o.optBoolean("adventureFinished"))
    fun encodeRecord(r:Record)=JSONObject().put("id",r.id).put("title",r.title).put("category",r.category.name).put("status",r.status).put("xp",r.xp).put("at",r.at).put("mode",r.mode?.name?:"").put("adventureFinished",r.adventureFinished)
    private fun strings(a:JSONArray?):List<String> = if(a==null)emptyList()else (0 until a.length()).mapNotNull{a.opt(it) as? String}.filter{it.isNotBlank()}
    fun decode(raw:String):DecodedProgress {
        val o=JSONObject(raw)
        require(o.optInt("schema",1) in 1..2){"Unsupported save version"}
        var skipped=0
        fun <T> entries(key:String,decode:(JSONObject)->T):List<T>{
            val a=o.optJSONArray(key)?:return emptyList()
            return (0 until a.length()).mapNotNull{i->try{decode(a.getJSONObject(i))}catch(e:Exception){skipped++;null}}
        }
        val f=o.optJSONObject("filters")?:JSONObject()
        val h=entries("history",::decodeRecord)
        val recent=strings(o.optJSONArray("recent")).distinct().take(50)
        val ratings=(o.optJSONObject("ratings")?:JSONObject()).let{r->r.keys().asSequence().associateWith{r.optInt(it).coerceIn(-2,2)}}
        return DecodedProgress(Progress(
            xp=o.optInt("xp").coerceAtLeast(0),favorites=strings(o.optJSONArray("favorites")).filterNot(::retired).toSet(),
            history=h,recent=recent,custom=entries("custom",::decodeQuest).distinctBy{it.id},
            activeId=id(o.optString("activeId")),filters=Filters(enumOrNull<Category>(f.optString("category")),enumOrNull<Place>(f.optString("place")),f.optInt("minutes").takeIf{it in 1..120},enumOrNull<Energy>(f.optString("energy")),enumOrNull<Company>(f.optString("company")),f.optBoolean("freeOnly",true),enumOrNull<Mood>(f.optString("mood")),enumOrNull<Format>(f.optString("format")),enumOrNull<Supplies>(f.optString("supplies"))),
            seen=strings(o.optJSONArray("seen")).toSet()+recent+h.map{it.id},ratings=ratings,
            displayedId=id(o.optString("displayedId")),mode=enumOrNull<PlayMode>(o.optString("mode"))?:PlayMode.CLASSIC,
            adventureStep=o.optInt("adventureStep",1).coerceIn(1,GameModes.adventureLength),adventureChoice=o.optBoolean("adventureChoice"),
            mysteryRevealed=o.optBoolean("mysteryRevealed"),adventureCategory=enumOrNull<Category>(o.optString("adventureCategory")),
            equippedCollectible=id(o.optString("equippedCollectible")),
            checkedSteps=(o.optJSONArray("checkedSteps")?:JSONArray()).let{a->(0 until a.length()).mapNotNull{(a.opt(it) as? Number)?.toInt()?.takeIf{n->n in 0..15}}.toSet()},
            campaignChoiceFrom=id(o.optString("campaignChoiceFrom"))?.takeIf{Campaigns.next(it).isNotEmpty()}
        ),skipped)
    }
    fun decodeBackup(raw:String):Progress {
        val o=JSONObject(raw)
        require(o.getInt("schema")==2){"Unsupported backup"}
        require(o.getInt("xp")>=0)
        for(key in listOf("history","seen","favorites","recent","custom"))require(o.optJSONArray(key)!=null){"Invalid $key"}
        require(o.optJSONObject("filters")!=null && o.optJSONObject("ratings")!=null)
        for(key in listOf("seen","favorites","recent")){
            val a=o.getJSONArray(key)
            require((0 until a.length()).all{a.opt(it) is String})
        }
        val value=decode(raw)
        require(value.skipped==0){"Invalid backup records"}
        return value.progress
    }
    fun encode(p:Progress,full:Boolean=true):String{
        val f=p.filters
        val filters=JSONObject().put("category",f.category?.name?:"").put("place",f.place?.name?:"").put("minutes",f.maxMinutes?:0).put("energy",f.energy?.name?:"").put("company",f.company?.name?:"").put("freeOnly",f.freeOnly).put("mood",f.mood?.name?:"").put("format",f.format?.name?:"").put("supplies",f.supplies?.name?:"")
        val o=JSONObject().put("schema",2).put("xp",p.xp).put("favorites",JSONArray(p.favorites.toList())).put("recent",JSONArray(p.recent)).put("custom",JSONArray(p.custom.map(::encodeQuest))).put("activeId",p.activeId?:"").put("filters",filters).put("ratings",JSONObject(p.ratings)).put("displayedId",p.displayedId?:"").put("mode",p.mode.name).put("adventureStep",p.adventureStep).put("adventureChoice",p.adventureChoice).put("mysteryRevealed",p.mysteryRevealed).put("adventureCategory",p.adventureCategory?.name?:"").put("equippedCollectible",p.equippedCollectible?:"").put("checkedSteps",JSONArray(p.checkedSteps.toList())).put("campaignChoiceFrom",p.campaignChoiceFrom?:"")
        if(full){o.put("history",JSONArray(p.history.map(::encodeRecord)));o.put("seen",JSONArray(p.seen.toList()))}
        return o.toString()
    }
}
