package com.korv.sidequest

import kotlin.random.Random

enum class PlayMode(val label:String,val detail:String) {
    CLASSIC("Classic","The original random quest experience."),
    QUICK("Quick Play","Something fun in five minutes or less."),
    ROULETTE("Chaos Roulette","Spin for a random category."),
    MYSTERY("Mystery Mode","Reveal a surprise, then choose whether to play."),
    ADVENTURE("Adventure Mode","Three quests connected by your choices."),
    PARTY("Party Mode","Indoor or outdoor missions with a willing friend."),
    LAZY("Lazy Mode","Low-energy fun without leaving your room.")
}

object GameModes {
    const val adventureLength=3
    val bonusQuests:List<Quest> = listOf(
        Quest("quick-01",Category.BULLSHIT,"Breaking news in 60 seconds","Make up a news headline about a pencil. Deliver it like the world depends on it.",1,Place.INDOOR,Energy.LOW),
        Quest("quick-02",Category.FUN,"Three-song movie","Choose three songs for an imaginary movie about your day.",3,Place.INDOOR,Energy.LOW),
        Quest("quick-03",Category.CREATIVE,"One-minute creature","Draw or imagine a creature made of two random shapes.",1,Place.INDOOR,Energy.LOW),
        Quest("quick-04",Category.GAMES,"Word tornado","Name five things that start with the same letter. Make the last answer ridiculous.",2,Place.INDOOR,Energy.LOW),
        Quest("quick-05",Category.RANDOM,"Object personality","Pick an ordinary item and give it a fictional name and personality.",2,Place.INDOOR,Energy.LOW),
        Quest("quick-06",Category.ADVENTURE,"Tiny safari","From where you are, spot three interesting shapes or colors.",2,Place.INDOOR,Energy.LOW),
        Quest("party-01",Category.GAMES,"Doodle relay","With a willing friend, take turns adding a line to the same drawing. Give the result a ridiculous name.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL),
        Quest("party-02",Category.FUN,"Soundtrack showdown","Take turns picking a song for a fictional scene, then explain your funniest pick.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL),
        Quest("party-03",Category.BULLSHIT,"Object debate","Take turns making absurd arguments about which ordinary object deserves a fictional award.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL),
        Quest("party-04",Category.CREATIVE,"Story ping-pong","Take turns adding one sentence to a silly fictional story. End when you have a plot twist.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL),
        Quest("party-05",Category.RANDOM,"Mystery word","Each person invents a harmless made-up word. Guess its meaning and reveal your answers.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL),
        Quest("party-06",Category.GAMES,"Tiny quiz show","Take turns asking silly questions about fictional worlds or favorite games.",5,Place.INDOOR,Energy.LOW,Company.SOCIAL)
    )
    fun resolve(id:String?):Quest?=bonusQuests.find{it.id==id}
    fun filters(mode:PlayMode,base:Filters):Filters=when(mode){
        PlayMode.CLASSIC,PlayMode.ROULETTE,PlayMode.MYSTERY,PlayMode.ADVENTURE->base
        PlayMode.QUICK->base.copy(maxMinutes=minOf(base.maxMinutes?:5,5),format=Format.SINGLE)
        PlayMode.PARTY->base.copy(company=Company.SOCIAL,freeOnly=true,place=if(base.place==Place.OUTDOOR)Place.OUTDOOR else Place.INDOOR)
        PlayMode.LAZY->base.copy(place=Place.INDOOR,energy=Energy.LOW,company=Company.SOLO,freeOnly=true,format=Format.SINGLE)
    }
    fun choices(base:Filters,previous:Category?):List<Category> =
        if(base.category!=null)listOf(base.category) else Category.entries.filter{it!=previous}.ifEmpty{Category.entries}
    fun modeAllows(q:Quest,mode:PlayMode):Boolean = when(mode){
        PlayMode.PARTY->q.company==Company.SOCIAL && !q.custom && (q.id.startsWith("gen1:") || q.id.startsWith("gen2:") || q.id.startsWith("gen3:") || q.id.startsWith("party-"))
        PlayMode.LAZY->q.place!=Place.OUTDOOR && q.energy==Energy.LOW && q.company==Company.SOLO && !q.custom
        else->true
    }
    val totalCount:Long get()=ProceduralEngine.totalCount.toLong()+SmartQuestEngine.totalCount+ExpeditionEngine.totalCount
    fun count(library:List<Quest>,mode:PlayMode,base:Filters):Long {
        val f=filters(mode,base)
        return ExpeditionEngine.count(f)+SmartQuestEngine.count(f)+ProceduralEngine.count(f)+ProceduralEngine.classicEligible(library.filter{modeAllows(it,mode)},f).size
    }
    fun draw(library:List<Quest>,mode:PlayMode,base:Filters,seen:Set<String>,recent:List<String>,current:String?,ratings:Map<String,Int>,random:Random=Random.Default):Quest? {
        val f=filters(mode,base)
        val allowed=library.filter{modeAllows(it,mode)}
        val freshQuick=allowed.filter{it.id.startsWith("quick-") && it.id !in seen && it.id!=current && QuestEngine.eligible(listOf(it),f).isNotEmpty()}
        if(mode==PlayMode.QUICK && f.supplies==null && freshQuick.isNotEmpty() && random.nextInt(3)==0) return freshQuick.random(random)
        // Outdoor selection favors actual physical missions, not fictional prompts.
        // An unspecified location prefers indoor expeditions; outside is always optional.
        val expeditionFilters=if(f.place==null)f.copy(place=Place.INDOOR)else f
        val preferExpedition=f.place==Place.OUTDOOR || random.nextInt(3)==0
        if(preferExpedition)ExpeditionEngine.draw(expeditionFilters,seen,recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}?.let{return it}
        // Keep the original engine and handcrafted content in rotation.
        if(f.format!=Format.CLASSIC && random.nextInt(5)!=0) {
            SmartQuestEngine.draw(f,seen,recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}?.let{return it}
        }
        val q=ProceduralEngine.draw(allowed,f,seen,recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}
        if(q!=null && q.id !in seen && q.id!=current)return q
        return ExpeditionEngine.draw(expeditionFilters,seen,recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}
            ?: SmartQuestEngine.draw(f,seen,recent,current,ratings,random)?.takeIf{modeAllows(it,mode)} ?: q
            ?: SmartQuestEngine.draw(f,emptySet(),recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}
            ?: ExpeditionEngine.draw(expeditionFilters,emptySet(),recent,current,ratings,random)?.takeIf{modeAllows(it,mode)}
            ?: ExpeditionEngine.draw(f,emptySet(),emptyList(),null,ratings,random)?.takeIf{modeAllows(it,mode)}
    }
    fun available(library:List<Quest>,mode:PlayMode,base:Filters):List<Category> =
        Category.entries.filter { c ->
            (base.category==null || base.category==c) && count(library,mode,base.copy(category=c))>0L
        }
    fun nextAdventureOptions(library:List<Quest>,base:Filters,previous:Category?):List<Category> {
        val candidates=available(library,PlayMode.ADVENTURE,base)
        return candidates.filter{it!=previous}.ifEmpty{candidates}.take(3)
    }
}
