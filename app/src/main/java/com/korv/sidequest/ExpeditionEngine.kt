package com.korv.sidequest

import kotlin.random.Random

/**
 * Stable gen3 IDs identify actual objectives, not arbitrary seeds.
 * Each expedition uses distinct targets from a curated family.
 */
object ExpeditionEngine {
    private fun targets(s:String)=s.split("|")
    private val colors=targets("red|orange|yellow|green|blue|purple|white|grey")
    private val shapes=targets("a circle|a triangle|a rectangle|a spiral|a curved line|a zigzag|a repeating pattern|a symmetrical shape")
    private val nature=targets("a leaf shape|a cloud shape|a tree silhouette|a bird seen from a distance|a patch of grass|a flower visible from the path|a natural shadow|a tree bark pattern")
    private val streets=targets("a public bench|a public sign with an icon|an interesting roof shape|a brick pattern|a public path sign|a public flower bed|a public bin|a familiar landmark")
    private val photo=targets("a bold color|an interesting shadow|a repeated pattern|a symmetrical object|a natural texture|a curved shape|a close-up of an object you own|a wide view of familiar scenery")
    private val senses=targets("a gentle sound|a color contrast|a moving shadow|a repeating shape|a texture you can see|a change in light|a small visual detail|a familiar landmark")
    private val indoor=targets("a round object|a soft-looking object|a blue object|an object with a pattern|a small object|a rectangular object|an object with a label|an object made of paper")
    private data class Family(val key:String,val category:Category,val name:String,val subjects:List<String>,val action:String,val minutes:Int,val place:Place=Place.OUTDOOR,val energy:Energy=Energy.LOW,val supplies:Supplies=Supplies.NONE,val company:Company=Company.SOLO,val chain:Boolean=true){
        fun objective(i:Int)=action.replace("@",subjects[i])
    }
    private fun f(key:String,c:Category,name:String,subjects:List<String>,action:String,minutes:Int=5,place:Place=Place.OUTDOOR,energy:Energy=Energy.LOW,supplies:Supplies=Supplies.NONE,company:Company=Company.SOLO,chain:Boolean=true)=Family(key,c,name,subjects,action,minutes,place,energy,supplies,company,chain)
    private val families=listOf(
        f("colortrail",Category.ADVENTURE,"Color trail",colors,"Spot something @ along a familiar permitted path."),
        f("naturehunt",Category.ADVENTURE,"Nature field notes",nature,"Observe @ from a safe place on the path."),
        f("landmark",Category.ADVENTURE,"Landmark scout",streets,"Find @ if it is visible from a familiar permitted route. If absent, choose a similar public feature."),
        f("detailwalk",Category.ADVENTURE,"Detail detective",senses,"Notice @ on a familiar permitted route; stop and stand safely before looking closely."),
        f("shapemap",Category.ADVENTURE,"Shape explorer",shapes,"Find @ in scenery visible from the path."),
        f("snapshot",Category.CREATIVE,"Loading screen",photo,"From a safe stationary spot, take a scenery-only photo featuring @. Keep people, addresses and license plates out of frame.",5,supplies=Supplies.PHONE),
        f("postcard",Category.CREATIVE,"Postcard collection",nature,"Sketch @ or note its appearance while seated or standing safely away from traffic.",5,supplies=Supplies.PAPER),
        f("palette",Category.CREATIVE,"Outdoor palette",colors,"Find a visible example of @ and choose a second color that contrasts with it."),
        f("texture",Category.CREATIVE,"Texture archive",photo,"Spot @ and describe the visual texture without touching or moving anything."),
        f("framing",Category.CREATIVE,"Frame hunter",shapes,"Find a view containing @ and choose a framing that would make it look like a game screenshot."),
        f("bingo",Category.GAMES,"World bingo",streets,"Mark @ as found if you can see it on your familiar route. If not available, mark a similar feature instead."),
        f("match",Category.GAMES,"Pattern match",shapes,"Spot two different visible examples of @."),
        f("memory",Category.GAMES,"Scene memory",senses,"At a safe stopping point, observe @, look away, and recall one detail."),
        f("colorpairs",Category.GAMES,"Color pairs",colors,"Find two different visible objects colored @ without moving or collecting them."),
        f("friendhunt",Category.GAMES,"Co-op scavenger hunt",nature,"With a willing friend, take turns pointing out @ from a familiar permitted path.",5,company=Company.SOCIAL),
        f("friendcolor",Category.FUN,"Co-op color quest",colors,"With a willing friend, each find a different visible example of @.",5,company=Company.SOCIAL),
        f("friendphoto",Category.CREATIVE,"Co-op photo mission",photo,"With a willing friend, choose a safe stationary spot and each frame @ as scenery. No people or identifying details in photos.",5,supplies=Supplies.PHONE,company=Company.SOCIAL),
        f("findtwo",Category.FUN,"Double discovery",nature,"Find two different visible examples of @ or two related natural details."),
        f("scenery",Category.FUN,"Screenshot hunt",photo,"Find @ in a scene that would fit a video game level. Observe it from a safe permitted spot."),
        f("tinyworld",Category.FUN,"Tiny worlds",shapes,"Find @ and look for the smallest visible example you can spot from the path."),
        f("soundspot",Category.FUN,"Ambient scout",senses,"Pause in a safe spot and notice @ without recording strangers or private conversations."),
        f("collectible",Category.RANDOM,"Real-world collectible",streets,"Spot @ as a fictional collectible. Leave it exactly where it is."),
        f("oddpattern",Category.RANDOM,"Unexpected pattern",shapes,"Look for @ somewhere you might normally overlook on your familiar path."),
        f("contrasts",Category.RANDOM,"Contrast hunt",colors,"Find something @ beside a different visible color."),
        f("localdetail",Category.RANDOM,"Random discovery",senses,"Look for @ on your familiar route and remember one detail."),
        f("npc",Category.BULLSHIT,"NPC scenery scout",streets,"Spot @ and privately decide what ridiculous fictional shop name would suit it. Do not approach or film people."),
        f("loading",Category.BULLSHIT,"Game glitch detective",shapes,"Find @ in scenery and privately imagine a silly visual game glitch."),
        f("rareloot",Category.BULLSHIT,"Imaginary rare loot",nature,"Spot @ as a fictional loot item without taking, touching or disturbing it."),
        f("museum",Category.BULLSHIT,"Open-air museum",streets,"Find @ and give it a ridiculous fictional museum label just for yourself."),
        f("roomhunt",Category.ADVENTURE,"Indoor discovery",indoor,"Find @ in your own permitted space; observe it without moving anyone else's belongings.",place=Place.INDOOR),
        f("roomcolor",Category.GAMES,"Indoor color bingo",colors,"Spot a visible object colored @ in your permitted indoor space.",place=Place.INDOOR),
        f("roomphoto",Category.CREATIVE,"Indoor photo challenge",indoor,"Photograph @ that belongs to you, without including people or private details.",place=Place.INDOOR,supplies=Supplies.PHONE),
        f("roommatch",Category.FUN,"Indoor matching hunt",shapes,"Find two visible examples of @ in your permitted space.",place=Place.INDOOR),
        f("roomloot",Category.RANDOM,"Room collectible",indoor,"Spot @ that belongs to you and give it an imaginary collectible name.",place=Place.INDOOR),
        f("roommuseum",Category.BULLSHIT,"Tiny exhibit",indoor,"Find @ in your permitted space and privately invent a silly museum label for it.",place=Place.INDOOR),
        f("parkroute",Category.ADVENTURE,"Familiar park expedition",nature,"If you have permission to visit a familiar public park, observe @ from its established path. Otherwise use a familiar permitted outdoor area.",10,energy=Energy.MEDIUM),
        f("fieldsketch",Category.CREATIVE,"Field sketchbook",shapes,"At a safe resting spot, sketch a visible example of @.",10,energy=Energy.MEDIUM,supplies=Supplies.PAPER)
    )
    private val byKey=families.associateBy{it.key}
    private data class Slot(val family:Family,val chain:Boolean){
        val minutes get()=family.minutes*(if(chain)3 else 1)
        val count:Long get(){val n=family.subjects.size.toLong();return if(chain)n*(n-1)*(n-2) else n}
        fun make(indices:List<Int>):Quest{
            val f=family
            val id="gen3:${f.key}:"+indices.joinToString(":")
            val guide=if(f.place==Place.OUTDOOR)"Only go outside with permission, in safe conditions, on familiar public or permitted paths. If a target is missing, choose a similar visible detail or skip." else "Stay in your permitted space. Substitute a similar visible detail or skip if needed."
            return Quest(id,f.category,if(chain)f.name+" expedition" else f.name+": "+f.subjects[indices.first()],if(chain)guide else f.objective(indices.first())+" "+guide,minutes,f.place,f.energy,f.company,steps=if(chain)indices.map(f::objective)else emptyList())
        }
        fun random(random:Random)=make(if(chain)family.subjects.indices.shuffled(random).take(3) else listOf(random.nextInt(family.subjects.size)))
        fun variants():Sequence<Quest> = sequence {
            val n=family.subjects.indices
            if(!chain){for(i in n)yield(make(listOf(i)))}
            else for(i in n)for(j in n)if(j!=i)for(k in n)if(k!=i&&k!=j)yield(make(listOf(i,j,k)))
        }
    }
    private val allSlots=families.flatMap{f->listOf(Slot(f,false))+if(f.chain&&f.subjects.size>=3)listOf(Slot(f,true))else emptyList()}
    private fun slots(f:Filters)=if(f.format==Format.CLASSIC)emptyList()else allSlots.filter{s->
        val a=s.family
        (f.format!=Format.SINGLE||!s.chain)&&(f.format!=Format.CHAIN||s.chain)&&
        (f.category==null||f.category==a.category)&&(f.place==null||f.place==Place.ANY||f.place==a.place)&&
        (f.energy==null||f.energy==a.energy)&&(f.company==null||f.company==a.company)&&
        (f.maxMinutes==null||s.minutes<=f.maxMinutes)&&(f.supplies==null||a.supplies==Supplies.NONE||f.supplies==a.supplies)
    }
    val familyCount get()=families.size
    val totalCount:Long get()=allSlots.sumOf{it.count}
    fun count(f:Filters)=slots(f).sumOf{it.count}
    fun familyKey(id:String)=id.split(':').takeIf{it.firstOrNull()=="gen3"&&it.size in listOf(3,5)}?.get(1)
    fun preferenceKey(q:Quest)="expedition:"+familyKey(q.id)
    fun resolve(id:String?):Quest?{
        val bits=id?.split(':')?:return null
        if(bits.firstOrNull()!="gen3"||bits.size !in listOf(3,5))return null
        val f=byKey[bits[1]]?:return null
        val indices=bits.drop(2).map{it.toIntOrNull()?:return null}
        if(indices.any{it !in f.subjects.indices}||indices.distinct().size!=indices.size)return null
        val slot=allSlots.find{it.family==f&&it.chain==(indices.size==3)}?:return null
        return slot.make(indices)
    }
    fun draw(f:Filters,seen:Set<String>,recent:List<String>,current:String?,ratings:Map<String,Int>,random:Random=Random.Default):Quest?{
        val options=slots(f)
        if(options.isEmpty())return null
        val last=(listOfNotNull(current)+recent).distinct().take(24)
        val lastFamilies=last.mapNotNull(::familyKey)
        val lastTargets=last.flatMap{id->val b=id.split(':');if(b.firstOrNull()=="gen3")b.drop(2).map{"${b[1]}:$it"}else emptyList()}
        val singles=options.filter{!it.chain};val chains=options.filter{it.chain}
        fun score(q:Quest):Int{
            val family=familyKey(q.id)
            val repeated=q.id.split(':').drop(2).count{"$family:$it" in lastTargets}
            val mood=when(f.mood){Mood.LAZY->q.energy==Energy.LOW;Mood.ENERGETIC->q.energy!=Energy.LOW;Mood.CREATIVE->q.category==Category.CREATIVE;Mood.ADVENTUROUS->q.category==Category.ADVENTURE;Mood.BORED->q.category in listOf(Category.FUN,Category.RANDOM,Category.GAMES);null->false}
            return random.nextInt(10)+(ratings[preferenceKey(q)]?:0).coerceIn(-2,2)*4+(if(mood)5 else 0)-lastFamilies.take(8).count{it==family}*9-repeated*6
        }
        var best:Quest?=null;var bestScore=Int.MIN_VALUE
        repeat(40){
            val pool=if(singles.isNotEmpty()&&chains.isNotEmpty())if(random.nextInt(3)==0)chains else singles else options
            val q=pool.random(random).random(random)
            if(q.id !in seen && q.id !in last){val value=score(q);if(value>bestScore){best=q;bestScore=value}}
        }
        if(best!=null)return best
        return options.shuffled(random).asSequence().flatMap{it.variants()}.firstOrNull{it.id !in seen&&it.id !in last}
    }
}
