package com.korv.sidequest

import kotlin.random.Random

/**
 * Versioned content, not random ID inflation. Every ID identifies actual prompt choices.
 * Never reorder gen2 lists; add new versioned families instead.
 */
object SmartQuestEngine {
    private fun words(s:String)=s.split("|")
    private val objects=words("a spoon|a sock|a mug|a pillow|a notebook|a pencil|an empty box|a chair|a backpack|a coaster|a bookmark|a ruler")
    private val scenes=words("a missing sock|a rainy afternoon|a squeaky chair|a very slow clock|a forgotten pen|a boring meeting|a closed book|a desk lamp|an empty box|a fictional cafe|a mysterious postcard|a fictional tiny hotel")
    private val worlds=words("an imaginary space station|a tiny village|a fictional museum|a pretend arcade|a pocket-sized kingdom|a fictional radio station|an imaginary library|a fictional train station|a miniature amusement park|a fictional bakery|a pretend detective office|an imaginary game show")
    private val details=words("a curved shape|a repeating pattern|a tiny detail|an unusual shadow|a bright color|a smooth texture|a straight line|a geometric shape|a familiar object|a reflection|a contrast|a symmetrical shape")
    private val letters=words("the letter A|the letter B|the letter C|the letter D|the letter E|the letter F|the letter G|the letter H|the letter L|the letter M|the letter P|the letter S")
    private val themes=words("a rainy city|a tiny planet|a sleepy dragon|a fictional beach|a mysterious library|a lost umbrella|an imaginary forest|a robot bakery|a miniature train|a pretend castle|a cloud village|a fictional music festival")
    private val outdoor=words("a cloud shape|a tree silhouette|a leaf shape|a repeating brick pattern|a natural color|an interesting shadow|a flower visible from the path|a roof shape|a familiar landmark|a stone texture visible from the path|a patch of grass|a bird seen from a distance")
    private val comicStyles=words("Make it sound like a serious news report.|Use an absurdly formal tone.|Imagine it is a documentary.|Give it a cheerful game-show vibe.|Make it sound like a fantasy adventure.|Keep a straight face.")
    private val comicEnd=words("Finish with a ridiculous fictional slogan.|Invent a completely unnecessary award.|Give it an unexpected but harmless ending.|Add an imaginary sound effect.|Name a fictional expert involved.|Finish with a one-line summary.")
    private val artStyles=words("Use or imagine three colors.|Make it feel retro.|Use a simple geometric style.|Make it look futuristic.|Give it a cozy mood.|Try a deliberately silly style.")
    private val artEnd=words("Give your creation a title.|Invent a fictional audience.|Add one surprising detail.|Make a tiny alternate version.|Describe the funniest part.|Give it a playful motto.")
    private val gameStyles=words("Play one short round.|Invent a silly game-show name first.|Use a relaxed pace.|Give imaginary points for funny answers.|Make the final answer deliberately surprising.|Pretend it is a tiny tournament.")
    private val gameEnd=words("Choose your favorite result.|Invent a fictional trophy.|Give the round a name.|Make up a funny tie-breaker.|Announce an imaginary winner.|Describe the funniest moment.")
    private val exploreStyles=words("Notice one tiny detail first.|Look for an interesting contrast.|Think of a funny nickname.|Describe the colors or shapes.|Imagine a fictional tour guide describing it.|Find a similar detail if available.")
    private val exploreEnd=words("Choose the most interesting detail.|Invent a harmless fictional explanation.|Describe it in one sentence.|Imagine a miniature museum label.|Give the discovery a playful title.|Compare it with something familiar.")
    private data class Family(val key:String,val category:Category,val name:String,val subjects:List<String>,val action:String,val styles:List<String>,val endings:List<String>,val minutes:Int=5,val place:Place=Place.INDOOR,val energy:Energy=Energy.LOW,val supplies:Supplies=Supplies.NONE,val company:Company=Company.SOLO){
        val count get()=subjects.size*styles.size*endings.size
        fun part(index:Int):Part{
            require(index in 0 until count)
            val subject=subjects[index%subjects.size]
            val style=styles[index/subjects.size%styles.size]
            val end=endings[index/(subjects.size*styles.size)]
            return Part("$name: ${subject.replaceFirstChar{it.uppercase()}}",action.replace("@",subject)+" "+style+" "+end)
        }
    }
    private data class Part(val title:String,val text:String)
    private fun f(key:String,c:Category,name:String,subjects:List<String>,action:String,styles:List<String>,ends:List<String>,minutes:Int=5,place:Place=Place.INDOOR,energy:Energy=Energy.LOW,supplies:Supplies=Supplies.NONE,company:Company=Company.SOLO)=Family(key,c,name,subjects,action,styles,ends,minutes,place,energy,supplies,company)
    private val families=listOf(
        f("auction",Category.RANDOM,"Imaginary auction",objects,"Pretend to auction off @ and describe why it deserves an absurd fictional price.",comicStyles,comicEnd),
        f("mashup",Category.RANDOM,"Genre swap",scenes,"Reimagine @ as a scene from an entirely different fictional genre.",comicStyles,comicEnd),
        f("survey",Category.RANDOM,"Pointless survey",objects,"Invent three silly survey questions about @ and answer them yourself.",gameStyles,gameEnd),
        f("prediction",Category.RANDOM,"Future forecast",worlds,"Predict what a perfectly ordinary day at @ would look like in a fictional future.",comicStyles,comicEnd),
        f("nameit",Category.RANDOM,"Random naming agency",objects,"Invent three wildly different nicknames for @.",gameStyles,gameEnd,2),
        f("strangefacts",Category.RANDOM,"Fake encyclopedia",worlds,"Invent a clearly fictional encyclopedia entry about @.",comicStyles,comicEnd),
        f("trailer",Category.FUN,"Movie trailer",scenes,"Create a short pretend movie trailer centered on @.",comicStyles,comicEnd),
        f("playlist",Category.FUN,"Soundtrack shuffle",themes,"Choose or imagine three songs for a fictional scene about @.",gameStyles,gameEnd),
        f("jingle",Category.FUN,"Jingle factory",objects,"Invent a short original jingle advertising @. Hum it quietly or just imagine it.",comicStyles,comicEnd,3),
        f("showcase",Category.FUN,"Tiny talent show",objects,"Pretend @ has a fictional talent and introduce it as a show host.",comicStyles,comicEnd),
        f("dub",Category.FUN,"Unofficial dub",scenes,"Imagine a silent movie about @ and invent a funny voice-over.",comicStyles,comicEnd),
        f("duo",Category.FUN,"Two-person game show",themes,"With someone you know who wants to join, take turns pitching fictional game-show ideas about @.",gameStyles,gameEnd,5,company=Company.SOCIAL),
        f("complaint",Category.BULLSHIT,"Complaint department",objects,"Pretend to file an absurd complaint about @ to a fictional company.",comicStyles,comicEnd),
        f("interview",Category.BULLSHIT,"Impossible interview",objects,"Interview @ as though it were a famous fictional celebrity, playing both roles.",comicStyles,comicEnd),
        f("apology",Category.BULLSHIT,"Public apology",scenes,"Invent a dramatic fictional apology for @.",comicStyles,comicEnd),
        f("sports",Category.BULLSHIT,"Commentator mode",objects,"Narrate an imaginary sporting event starring @ without throwing or damaging anything.",comicStyles,comicEnd),
        f("instruction",Category.BULLSHIT,"Useless manual",objects,"Make up an absurd fictional user manual for @.",comicStyles,comicEnd,3),
        f("press",Category.BULLSHIT,"Fake press conference",worlds,"Announce a completely pointless fictional update from @.",comicStyles,comicEnd),
        f("details",Category.ADVENTURE,"Indoor expedition",details,"From a safe permitted indoor spot, look for @ or imagine it if unavailable.",exploreStyles,exploreEnd),
        f("window",Category.ADVENTURE,"Window explorer",outdoor,"From a safe window or indoor spot, look for @, or imagine the scene if unavailable.",exploreStyles,exploreEnd),
        f("imaginarymap",Category.ADVENTURE,"Invisible map",worlds,"Imagine a tiny map of @ and describe three fictional landmarks.",artStyles,artEnd),
        f("museumroute",Category.ADVENTURE,"Museum tour",objects,"Choose @ or a similar object and pretend it is the first exhibit on a museum tour.",exploreStyles,exploreEnd),
        f("walkdetails",Category.ADVENTURE,"Familiar route scout",outdoor,"If allowed and conditions are safe, look for @ on a familiar permitted route. Skip if unavailable.",exploreStyles,exploreEnd,10,Place.OUTDOOR,Energy.MEDIUM),
        f("postcard",Category.ADVENTURE,"Postcard from nowhere",worlds,"Sketch or write a fictional postcard sent from @.",artStyles,artEnd,5,supplies=Supplies.PAPER),
        f("alphabet",Category.GAMES,"Letter lottery",letters,"Name five harmless things beginning with @. If you get stuck, invent a fictional word.",gameStyles,gameEnd,2),
        f("clues",Category.GAMES,"Clue machine",objects,"Invent three clues about @ without naming it, then reveal your imaginary puzzle's answer.",gameStyles,gameEnd),
        f("oddone",Category.GAMES,"Odd one out",objects,"Think of @ and three other objects. Invent a funny reason one does not belong.",gameStyles,gameEnd),
        f("drawing",Category.GAMES,"Doodle battle",themes,"Sketch two very different tiny doodles inspired by @.",artStyles,artEnd,5,supplies=Supplies.PAPER),
        f("guessing",Category.GAMES,"Guess the clue",objects,"With someone you know who wants to join, take turns describing @ without naming it.",gameStyles,gameEnd,5,company=Company.SOCIAL),
        f("wordrelay",Category.GAMES,"Word relay",letters,"With a willing friend, take turns naming things beginning with @. Stop whenever you want.",gameStyles,gameEnd,5,company=Company.SOCIAL),
        f("mascot",Category.CREATIVE,"Mascot maker",worlds,"Invent a fictional mascot for @ and describe its appearance and harmless hobby.",artStyles,artEnd),
        f("poster",Category.CREATIVE,"Poster studio",themes,"Sketch a tiny imaginary poster inspired by @.",artStyles,artEnd,5,supplies=Supplies.PAPER),
        f("cover",Category.CREATIVE,"Cover artist",objects,"Imagine a fictional album cover featuring @.",artStyles,artEnd),
        f("scene",Category.CREATIVE,"Mini screenplay",themes,"Invent a short original fictional scene about @ with a lighthearted plot twist.",comicStyles,comicEnd),
        f("concept",Category.CREATIVE,"Tiny concept designer",worlds,"Invent a fun fictional attraction at @ and describe how visitors would enjoy it.",artStyles,artEnd),
        f("photo",Category.CREATIVE,"Still-life studio",objects,"Photograph @ or a similar object you own, keeping people and private information out of the picture.",artStyles,artEnd,5,supplies=Supplies.PHONE)
    )
    private val byKey=families.associateBy{it.key}
    private data class Slot(val a:Family,val b:Family?=null){
        val count:Long get()=a.count.toLong()*(b?.count?:1)
        val minutes get()=a.minutes+(b?.minutes?:0)
        fun make(i:Int,j:Int?=null):Quest{
            val p=a.part(i)
            val next=b?.part(requireNotNull(j))
            val id=if(next==null)"gen2:${a.key}:$i" else "gen2:${a.key}:$i:${b!!.key}:$j"
            val title=if(next==null)p.title else "${a.name} × ${b!!.name}"
            return Quest(id,a.category,title,if(next==null)p.text else "Two linked challenges in the same theme. Give the adventure a silly name when you finish.",minutes,a.place,a.energy,a.company,steps=if(next==null)emptyList()else listOf(p.text,next.text))
        }
    }
    private val allSlots=buildList {
        families.forEach { a ->
            add(Slot(a))
            families.filter{b->a.key!=b.key && a.category==b.category && a.place==b.place && a.energy==b.energy && a.supplies==b.supplies && a.company==b.company}.forEach { b->add(Slot(a,b)) }
        }
    }
    private fun slots(f:Filters):List<Slot> {
        if(f.format==Format.CLASSIC)return emptyList()
        return allSlots.filter { s->
            (f.format!=Format.SINGLE || s.b==null) && (f.format!=Format.CHAIN || s.b!=null) &&
            (f.category==null || s.a.category==f.category) &&
            (f.place==null || f.place==Place.ANY || s.a.place==Place.ANY || s.a.place==f.place) &&
            (f.maxMinutes==null || s.minutes<=f.maxMinutes) &&
            (f.energy==null || s.a.energy==f.energy) &&
            (f.company==null || s.a.company==f.company) &&
            (f.supplies==null || s.a.supplies==Supplies.NONE || s.a.supplies==f.supplies)
        }
    }
    val totalCount:Long get()=allSlots.sumOf{it.count}
    val familyCount:Int get()=families.size
    fun count(f:Filters=Filters()):Long=slots(f).sumOf{it.count}
    fun resolve(id:String?):Quest?{
        val bits=id?.split(':')?:return null
        if(bits.firstOrNull()!="gen2" || bits.size !in listOf(3,5))return null
        val a=byKey[bits[1]]?:return null
        val i=bits[2].toIntOrNull()?.takeIf{it in 0 until a.count}?:return null
        if(bits.size==3)return Slot(a).make(i)
        val b=byKey[bits[3]]?:return null
        val j=bits[4].toIntOrNull()?.takeIf{it in 0 until b.count}?:return null
        return allSlots.firstOrNull{it.a==a && it.b==b}?.make(i,j)
    }
    fun familyKey(id:String):String?=id.split(':').takeIf{it.size>=3 && it[0]=="gen2"}?.get(1)
    fun preferenceKey(q:Quest)="smart:"+familyKey(q.id)
    fun draw(f:Filters,seen:Set<String>,recent:List<String>,current:String?,ratings:Map<String,Int>,random:Random=Random.Default):Quest? {
        val options=slots(f)
        if(options.isEmpty())return null
        val singles=options.filter{it.b==null}
        val chains=options.filter{it.b!=null}
        val recentIds=(listOfNotNull(current)+recent).distinct().take(24)
        val recentFamilies=recentIds.mapNotNull(::familyKey)
        val recentCategories=recentIds.take(8).mapNotNull{resolve(it)?.category ?: ProceduralEngine.resolve(it)?.category}
        fun sample():Quest{
            val pool=if(f.format==null && singles.isNotEmpty() && chains.isNotEmpty())if(random.nextInt(4)==0)chains else singles else options
            val slot=pool.random(random)
            return slot.make(random.nextInt(slot.a.count),slot.b?.let{random.nextInt(it.count)})
        }
        fun score(q:Quest):Int{
            val bits=q.id.split(':')
            val family=familyKey(q.id)
            val subject=family?.let{byKey[it]}?.let{a->bits[2].toInt()%a.subjects.size}
            val sameSubject=recentIds.take(12).count { id->
                val old=id.split(':');old.size>=3 && old[0]=="gen2" && old[1]==family && old[2].toIntOrNull()?.let{it% (family?.let{byKey[it]}?.subjects?.size?:1)}==subject
            }
            val mood=when(f.mood){Mood.LAZY->q.energy==Energy.LOW;Mood.ENERGETIC->q.energy!=Energy.LOW;Mood.CREATIVE->q.category==Category.CREATIVE;Mood.ADVENTUROUS->q.category==Category.ADVENTURE;Mood.BORED->q.category in listOf(Category.FUN,Category.BULLSHIT,Category.GAMES);null->false}
            return random.nextInt(12)+(ratings[preferenceKey(q)]?:0).coerceIn(-2,2)*4+(if(mood)5 else 0)-recentFamilies.take(8).count{it==family}*10-recentCategories.take(4).count{it==q.category}*3-sameSubject*8
        }
        var best:Quest?=null;var bestScore=Int.MIN_VALUE
        repeat(40){
            val q=sample()
            if(q.id!=current && q.id !in seen && q.id !in recentIds){
                val score=score(q);if(score>bestScore){best=q;bestScore=score}
            }
        }
        if(best!=null)return best
        // Search exhaustively only for bounded small pools. Large chains are sampled again
        // without allocating millions of quests or walking their full Cartesian product.
        repeat(160){val q=sample();if(q.id!=current && q.id !in seen && q.id !in recentIds)return q}
        for(slot in options.shuffled(random)){
            val n=slot.count
            if(slot.b!=null)continue
            val start=random.nextLong(n)
            for(offset in 0L until n){
                val index=(start+offset)%n
                val i=(index%slot.a.count).toInt(); val j=(index/slot.a.count).toInt()
                val id=if(slot.b==null)"gen2:${slot.a.key}:$i" else "gen2:${slot.a.key}:$i:${slot.b.key}:$j"
                if(id!=current && id !in seen && id !in recentIds)return slot.make(i,slot.b?.let{j})
            }
        }
        return null // caller falls back to original generator; no fake unique IDs
    }
}
