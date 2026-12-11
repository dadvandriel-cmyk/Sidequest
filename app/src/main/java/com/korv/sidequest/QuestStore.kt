package com.korv.sidequest

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Record(val id: String, val title: String, val category: Category, val status: String, val xp: Int, val at: Long, val mode: PlayMode? = null, val adventureFinished: Boolean = false)
data class Progress(val xp: Int = 0, val favorites: Set<String> = emptySet(), val history: List<Record> = emptyList(), val recent: List<String> = emptyList(), val custom: List<Quest> = emptyList(), val activeId: String? = null, val filters: Filters = Filters(), val seen: Set<String> = emptySet(), val ratings: Map<String,Int> = emptyMap(), val displayedId: String? = null, val mode: PlayMode = PlayMode.CLASSIC, val adventureStep: Int = 1, val adventureChoice: Boolean = false, val mysteryRevealed: Boolean = false, val adventureCategory: Category? = null, val equippedCollectible: String? = null)
class QuestStore(context: Context) {
    private val prefs = context.getSharedPreferences("sidequest", Context.MODE_PRIVATE)
    val builtIn = context.assets.open("quests.json").bufferedReader().use { reader -> array(JSONArray(reader.readText())).map(::decodeQuest) }
    private fun array(a: JSONArray) = (0 until a.length()).map { a.getJSONObject(it) }
    private fun strings(a: JSONArray) = (0 until a.length()).map { a.getString(it) }
    private fun decodeCategory(value: String): Category = if (value == "GROWTH") Category.RANDOM else Category.valueOf(value)
    private fun decodeQuest(o: JSONObject) = Quest(o.getString("id"), decodeCategory(o.getString("category")), o.getString("title"), o.getString("description"), o.getInt("minutes"), Place.valueOf(o.getString("place")), Energy.valueOf(o.getString("energy")), Company.valueOf(o.optString("company", "SOLO")), o.optBoolean("paid"), o.optBoolean("custom"))
    private fun encodeQuest(q: Quest) = JSONObject().put("id",q.id).put("category",q.category.name).put("title",q.title).put("description",q.description).put("minutes",q.minutes).put("place",q.place.name).put("energy",q.energy.name).put("company",q.company.name).put("paid",q.paid).put("custom",q.custom)
    private inline fun <reified T : Enum<T>> enumOrNull(value: String): T? = enumValues<T>().find { it.name == value }
    private fun retiredId(id: String): Boolean = id.startsWith("growth-") || listOf("teach","notes","organize","explain").any { id.startsWith("gen1:$it:") }
    fun load(): Progress = runCatching {
        val o = JSONObject(prefs.getString("progress", "{}") ?: "{}")
        val f = o.optJSONObject("filters") ?: JSONObject()
        Progress(o.optInt("xp"), strings(o.optJSONArray("favorites") ?: JSONArray()).filterNot(::retiredId).toSet(), array(o.optJSONArray("history") ?: JSONArray()).map { Record(it.getString("id"),it.getString("title"),decodeCategory(it.getString("category")),it.getString("status"),it.getInt("xp"),it.getLong("at"),enumOrNull<PlayMode>(it.optString("mode")),it.optBoolean("adventureFinished")) }, strings(o.optJSONArray("recent") ?: JSONArray()), array(o.optJSONArray("custom") ?: JSONArray()).map(::decodeQuest), o.optString("activeId").takeIf { it.isNotBlank() && it != "null" && !retiredId(it) }, Filters(enumOrNull<Category>(f.optString("category")), enumOrNull<Place>(f.optString("place")), f.optInt("minutes").takeIf { it > 0 }, enumOrNull<Energy>(f.optString("energy")), enumOrNull<Company>(f.optString("company")), f.optBoolean("freeOnly",true), enumOrNull<Mood>(f.optString("mood")), enumOrNull<Format>(f.optString("format")), enumOrNull<Supplies>(f.optString("supplies"))), strings(o.optJSONArray("seen") ?: JSONArray()).toSet() + strings(o.optJSONArray("recent") ?: JSONArray()) + array(o.optJSONArray("history") ?: JSONArray()).map { it.getString("id") }, (o.optJSONObject("ratings") ?: JSONObject()).let { r -> r.keys().asSequence().associateWith { r.optInt(it).coerceIn(-2,2) } }, o.optString("displayedId").takeIf { it.isNotBlank() && it != "null" && !retiredId(it) }, enumOrNull<PlayMode>(o.optString("mode")) ?: PlayMode.CLASSIC, o.optInt("adventureStep",1).coerceIn(1,GameModes.adventureLength), o.optBoolean("adventureChoice"), o.optBoolean("mysteryRevealed"), enumOrNull<Category>(o.optString("adventureCategory")), o.optString("equippedCollectible").takeIf{it.isNotBlank() && it!="null"})
    }.getOrElse { Progress() }
    fun save(p: Progress) {
        val f = p.filters
        val filters = JSONObject().put("category", f.category?.name ?: "").put("place", f.place?.name ?: "").put("minutes",f.maxMinutes ?: 0).put("energy",f.energy?.name ?: "").put("company",f.company?.name ?: "").put("freeOnly",f.freeOnly).put("mood",f.mood?.name ?: "").put("format",f.format?.name ?: "").put("supplies",f.supplies?.name ?: "")
        val o = JSONObject().put("xp",p.xp).put("favorites",JSONArray(p.favorites.toList())).put("history",JSONArray(p.history.map { JSONObject().put("id",it.id).put("title",it.title).put("category",it.category.name).put("status",it.status).put("xp",it.xp).put("at",it.at).put("mode",it.mode?.name ?: "").put("adventureFinished",it.adventureFinished) })).put("recent",JSONArray(p.recent)).put("custom",JSONArray(p.custom.map(::encodeQuest))).put("activeId", p.activeId ?: "").put("filters",filters).put("seen",JSONArray(p.seen.toList())).put("ratings",JSONObject(p.ratings)).put("displayedId",p.displayedId ?: "").put("mode",p.mode.name).put("adventureStep",p.adventureStep).put("adventureChoice",p.adventureChoice).put("mysteryRevealed",p.mysteryRevealed).put("adventureCategory",p.adventureCategory?.name ?: "").put("equippedCollectible",p.equippedCollectible ?: "")
        prefs.edit().putString("progress",o.toString()).apply()
    }
}
