package com.korv.sidequest

enum class CollectibleRarity(val label:String){COMMON("Common"),RARE("Rare"),EPIC("Epic")}
data class Collectible(val id:String,val name:String,val symbol:String,val description:String,val rarity:CollectibleRarity,val title:String)
object Collectibles {
    val catalog=listOf(
        Collectible("first","First sidequest","✦","Complete your first quest.",CollectibleRarity.COMMON,"Plot starter"),
        Collectible("random","Wildcard","?","Complete a Random quest.",CollectibleRarity.COMMON,"Wildcard"),
        Collectible("fun","Good vibes","☺","Complete a Fun quest.",CollectibleRarity.COMMON,"Vibe curator"),
        Collectible("bullshit","Certified nonsense","✣","Complete a Bullshit quest.",CollectibleRarity.COMMON,"Certified nonsense"),
        Collectible("adventure","Pocket compass","◇","Complete an Adventure category quest.",CollectibleRarity.COMMON,"Pocket explorer"),
        Collectible("games","Tiny trophy","♜","Complete a Mini Games quest.",CollectibleRarity.COMMON,"Mini-game champion"),
        Collectible("creative","Creative spark","✎","Complete a Creative quest.",CollectibleRarity.COMMON,"Idea machine"),
        Collectible("variety","Rainbow of chaos","◈","Complete a quest in every category.",CollectibleRarity.RARE,"Jack of all quests"),
        Collectible("quick","Lightning bolt","ϟ","Complete a Quick Play quest.",CollectibleRarity.COMMON,"Speedy sidequester"),
        Collectible("roulette","Lucky wheel","◎","Complete a Chaos Roulette quest.",CollectibleRarity.COMMON,"Wheel wanderer"),
        Collectible("mystery","Mystery key","◉","Complete a Mystery quest.",CollectibleRarity.COMMON,"Mystery solver"),
        Collectible("party","Party ticket","♫","Complete a Party Mode quest.",CollectibleRarity.COMMON,"Party starter"),
        Collectible("lazy","Cozy cloud","☁","Complete a Lazy Mode quest.",CollectibleRarity.COMMON,"Cozy legend"),
        Collectible("chapters","Adventure journal","▤","Finish an entire three-chapter adventure.",CollectibleRarity.RARE,"Chapter champion"),
        Collectible("gen2","Remix crystal","✧","Complete a newly generated quest.",CollectibleRarity.COMMON,"Reality remixer"),
        Collectible("chain","Double feature","∞","Complete a two-part remix chain or an original quest chain.",CollectibleRarity.RARE,"Double feature"),
        Collectible("ten","Quest postcard","▣","Complete 10 different quests.",CollectibleRarity.RARE,"Postcard collector"),
        Collectible("level5","Purple crown","♛","Reach level 5.",CollectibleRarity.EPIC,"Chaos royalty"),
        Collectible("fieldkit","Explorer patch","◇","Complete an outdoor expedition-engine mission.",CollectibleRarity.COMMON,"Field scout"),
        Collectible("fieldjournal","Field journal","▤","Complete an outdoor three-stage expedition.",CollectibleRarity.RARE,"Trail archivist"),
        Collectible("fieldvariety","Discovery map","✦","Complete outdoor missions from three different activity families.",CollectibleRarity.EPIC,"World explorer")
    )
    private val byCategory=mapOf(Category.RANDOM to "random",Category.FUN to "fun",Category.BULLSHIT to "bullshit",Category.ADVENTURE to "adventure",Category.GAMES to "games",Category.CREATIVE to "creative")
    private val byMode=mapOf(PlayMode.QUICK to "quick",PlayMode.ROULETTE to "roulette",PlayMode.MYSTERY to "mystery",PlayMode.PARTY to "party",PlayMode.LAZY to "lazy")
    fun earned(p:Progress):Set<String>{
        val done=p.history.filter{it.status=="Completed"}
        return buildSet{
            if(done.isNotEmpty())add("first")
            done.forEach{r->
                byCategory[r.category]?.let{add(it)}
                r.mode?.let{byMode[it]}?.let{add(it)}
                if(r.adventureFinished)add("chapters")
                if(r.id.startsWith("gen2:"))add("gen2")
                if((r.id.startsWith("gen2:") && r.id.split(':').size==5) || (r.id.startsWith("gen1:") && r.id.split(':').getOrNull(2)=="1"))add("chain")
            }
            val field=done.mapNotNull{ExpeditionEngine.resolve(it.id)}.filter{it.place==Place.OUTDOOR}
            if(field.isNotEmpty())add("fieldkit")
            if(field.any{it.steps.size==3})add("fieldjournal")
            if(field.mapNotNull{ExpeditionEngine.familyKey(it.id)}.distinct().size>=3)add("fieldvariety")
            if(done.map{it.category}.distinct().size==Category.entries.size)add("variety")
            if(done.map{it.id}.distinct().size>=10)add("ten")
            if(QuestEngine.level(p.xp)>=5)add("level5")
        }
    }
    fun equipped(p:Progress):Collectible?=catalog.find{it.id==p.equippedCollectible && it.id in earned(p)}
    fun newlyEarned(before:Progress,after:Progress):List<Collectible>{
        val fresh=earned(after)-earned(before)
        return catalog.filter{it.id in fresh}
    }
}
