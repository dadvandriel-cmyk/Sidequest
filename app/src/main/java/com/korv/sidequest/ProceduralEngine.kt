package com.korv.sidequest

import kotlin.random.Random

/** Versioned, deterministic IDs: existing saved quests can be reconstructed without storing the whole library. */
object ProceduralEngine {
    data class Template(val key: String, val category: Category, val title: String, val subjects: List<String>,
        val approaches: List<String>, val twists: List<String>, val place: Place, val energy: Energy,
        val minutes: Int, val supplies: Supplies, val action: String, val followUp: String,
        val company: Company = Company.SOLO) {
        fun count(): Int = subjects.size * approaches.size * twists.size
        fun quest(index: Int, chain: Boolean): Quest {
            require(index in 0 until count())
            val subject = subjects[index % subjects.size]
            val approach = approaches[index / subjects.size % approaches.size]
            val twist = twists[index / (subjects.size * approaches.size)]
            fun render(s: String) = s.replace("@", subject)
            val objective = render(action) + " " + approach
            val steps = if (chain) listOf("Choose or imagine $subject.", objective, render(followUp) + " " + twist) else emptyList()
            return Quest("gen1:$key:${if(chain) 1 else 0}:$index", category,
                "$title: ${subject.replaceFirstChar { it.uppercase() }}", if(chain) "Three connected objectives. Take them one at a time." else "$objective $twist",
                minutes + if(chain) 5 else 0, place, energy, company, steps = steps)
        }
    }
    private fun words(s: String) = s.split("|")
    private val objects = words("a spoon|a sock|a chair|a pencil|a pillow|a mug|an empty box|a notebook|a keyring|a paper clip|a ruler|a tissue box|a coaster|a bookmark|a backpack|a remote control|a water bottle|a small towel|a postcard|a pen")
    private val scenes = words("waiting for something|a misplaced pen|a squeaky chair|a blank page|a quiet room|a messy drawer|a new song|a folded shirt|an ordinary morning|a boring afternoon|a forgotten idea|a tiny mistake|a missing sock|a desk lamp|an unfinished drawing|a packed bag|a closed book|a neat shelf|a rainy day|a slow clock")
    private val abstract = words("a tiny library|a fictional cafe|a pocket museum|a pretend detective agency|a miniature hotel|an imaginary radio station|a fictional festival|a bookshop|a stationery company|a toy repair shop|a cloud observatory|a fictional village|a tiny train station|an imaginary newspaper|a fictional bakery|a design studio|a fictional game show|a miniature art gallery|a postcard shop|an imaginary space museum")
    private val indoorDetails = words("a repeating pattern|a curved shape|a straight line|a bright color|a muted color|a tiny detail|an interesting shadow|a smooth texture|a rough texture|a reflection|a familiar object|a geometric shape|a word on packaging|a pair of matching colors|an unusual outline|a contrast|a small decorative detail|a symmetrical shape|a change in light|a quiet sound")
    private val outsideDetails = words("a leaf shape|a repeating pattern|a cloud shape|a tree silhouette|a bird seen from a distance|a brick pattern|a patch of grass|a natural color|an interesting shadow|a curved line|a straight line|a flower seen from the path|a window shape|a familiar landmark|a quiet outdoor sound|a roof shape|a safe public sign|a contrast in colors|a stone texture seen from the path|a reflection seen from the path")
    private val skills = words("a familiar hobby|a favorite game mechanic|a simple word|a story idea|a small daily task|a keyboard shortcut you know|a favorite subject|a useful everyday object|a memorable fact|a fictional character|a simple drawing technique|a favorite music genre|a small project idea|a familiar place|a simple board game|a word in another language you know|a book you remember|a useful habit|a simple craft|an interesting question")
    private val comicStyles = words("Use the tone of a documentary narrator.|Act like a very confused expert.|Keep a completely straight face.|Make it sound like an important meeting.|Use a calm newsreader voice.|Treat it like a prestigious award ceremony.|Make it sound overly formal.|Use the tone of a fictional museum guide.")
    private val comicTwists = words("Finish with an absurd but harmless conclusion.|Include an unexpected compliment.|Add a fictional job title.|Invent a ridiculous slogan.|Give it a surprisingly ordinary ending.|Include one unnecessary statistic that is clearly made up.|End with a question nobody asked.|Add a tiny plot twist.")
    private val creativeStyles = words("Use only three colors or imagine them.|Keep the idea extremely simple.|Give it a retro feel.|Make it feel futuristic.|Use an unusual shape in the concept.|Give it a cozy atmosphere.|Make it comically formal.|Make it look or sound like a tiny museum exhibit.")
    private val creativeTwists = words("Give it a memorable name.|Add an unexpected feature.|Describe it in one sentence.|Invent a fictional customer for it.|Make a second contrasting version.|Add a playful motto.|Explain what makes it different.|Give it a surprising backstory.")
    private val observationStyles = words("Notice the smallest detail first.|Look for an unexpected contrast.|Describe the color or texture.|Try a different ordinary viewing angle without moving anything heavy.|Imagine explaining it to someone who has never seen it.|Notice what makes it familiar.|Look for a repeated feature.|Think of a word that captures its atmosphere.")
    private val observationTwists = words("Give your discovery a playful nickname.|Summarize what you noticed in one sentence.|Pick your favorite detail.|Imagine a tiny museum label for it.|Find a second similar example if available.|Compare it with something you already know.|Invent a harmless fictional explanation.|Remember one detail for later.")
    private val learningStyles = words("Explain it in plain language.|Start with what you already know.|Use a tiny example.|Imagine explaining it to a beginner.|Make a simple mental checklist.|Think of a common misunderstanding.|Try describing it in a different way.|Pick the most interesting part.")
    private val learningTwists = words("Name one thing you learned or remembered.|Think of one question you still have.|Summarize it in ten words or less.|Make up a useful analogy.|Think of a practical use.|Identify one small next step, if you want.|Name one detail worth remembering.|Explain why it interests you.")
    private fun t(key: String,c: Category,title: String,subjects: List<String>,styles: List<String>,twists: List<String>,place: Place,energy: Energy,mins: Int,s: Supplies,action: String,follow: String,company: Company = Company.SOLO) = Template(key,c,title,subjects,styles,twists,place,energy,mins,s,action,follow,company)
    private val templates = listOf(
        t("museum",Category.RANDOM,"Micro museum",objects,observationStyles,observationTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Find or imagine @ and describe it as a museum exhibit.","Give your exhibit a tiny label."),
        t("memory",Category.RANDOM,"Memory roulette",scenes,learningStyles,learningTwists,Place.ANY,Energy.LOW,5,Supplies.NONE,"Recall or imagine a moment involving @.","Describe what made that moment unusual."),
        t("rank",Category.RANDOM,"Pointless ranking",objects,comicStyles,comicTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Compare @ with two other ordinary objects and invent a ranking.","Announce the winner."),
        t("collection",Category.RANDOM,"Tiny collection",indoorDetails,observationStyles,observationTwists,Place.INDOOR,Energy.MEDIUM,5,Supplies.NONE,"Look around for @ and two similar details, or imagine them if unavailable.","Describe your favorite example."),
        t("commercial",Category.FUN,"Terrible commercial",objects,comicStyles,comicTwists,Place.INDOOR,Energy.MEDIUM,5,Supplies.OBJECTS,"Rehearse a pretend advertisement for @.","Give a short closing sales pitch."),
        t("poster",Category.FUN,"Poster challenge",abstract,creativeStyles,creativeTwists,Place.INDOOR,Energy.MEDIUM,10,Supplies.PAPER,"Sketch a fictional promotional poster for @.","Add one finishing detail to the poster."),
        t("photo",Category.FUN,"Fake product shoot",objects,creativeStyles,creativeTwists,Place.INDOOR,Energy.MEDIUM,10,Supplies.PHONE,"Take a photo of @ or another object you own, as a fictional product shot. Avoid private information and people.","Invent a caption for your private photo."),
        t("show",Category.FUN,"One-person variety show",objects,comicStyles,comicTwists,Place.INDOOR,Energy.HIGH,10,Supplies.OBJECTS,"Invent three short comedy segments starring @, then rehearse one at a comfortable volume.","Introduce the final segment as a show host."),
        t("guess",Category.FUN,"Guess the object",objects,comicStyles,comicTwists,Place.ANY,Energy.MEDIUM,5,Supplies.NONE,"With someone you know who wants to join, describe @ without naming it and let them guess.","Swap roles or invent a funny reveal.",Company.SOCIAL),
        t("review",Category.BULLSHIT,"Performance review",objects,comicStyles,comicTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Give @ an unnecessarily serious imaginary employee performance review.","Announce whether it earns a fictional promotion."),
        t("news",Category.BULLSHIT,"Breaking news",scenes,comicStyles,comicTwists,Place.ANY,Energy.MEDIUM,5,Supplies.NONE,"Narrate a clearly fictional news report about @.","Deliver your final news headline."),
        t("court",Category.BULLSHIT,"Object on trial",objects,comicStyles,comicTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Hold an imaginary courtroom hearing about @ and its harmless fictional offense.","Announce a silly fictional verdict."),
        t("meeting",Category.BULLSHIT,"Important meeting",abstract,comicStyles,comicTwists,Place.ANY,Energy.LOW,5,Supplies.NONE,"Pretend to chair an absurd meeting for @.","Announce one completely unnecessary decision."),
        t("window",Category.ADVENTURE,"Window expedition",outsideDetails,observationStyles,observationTwists,Place.INDOOR,Energy.LOW,5,Supplies.NONE,"From a safe indoor spot or a window, look for @; substitute an indoor detail if unavailable.","Describe the scene as a tiny expedition."),
        t("walk",Category.ADVENTURE,"Familiar explorer",outsideDetails,observationStyles,observationTwists,Place.OUTDOOR,Energy.MEDIUM,10,Supplies.NONE,"On an ordinary familiar permitted route, if allowed and conditions are safe, look for @. Skip if unavailable.","Recall another interesting detail before you finish."),
        t("map",Category.ADVENTURE,"Room cartographer",indoorDetails,observationStyles,observationTwists,Place.INDOOR,Energy.MEDIUM,10,Supplies.PAPER,"Sketch a simple map of a familiar room and mark @ if present.","Add a fictional place name to your map."),
        t("safari",Category.ADVENTURE,"Detail safari",outsideDetails,observationStyles,observationTwists,Place.OUTDOOR,Energy.LOW,5,Supplies.NONE,"From a safe permitted spot outdoors, notice @ without touching or disturbing anything. Skip if unavailable.","Describe one other detail nearby."),
        t("wordgame",Category.GAMES,"Word roulette",objects,comicStyles,comicTwists,Place.ANY,Energy.LOW,5,Supplies.NONE,"Invent five funny names for @, then choose the best one without repeating a word.","Announce the winning name."),
        t("doodleduel",Category.GAMES,"Doodle duel",abstract,creativeStyles,creativeTwists,Place.INDOOR,Energy.MEDIUM,5,Supplies.PAPER,"Draw two deliberately different tiny versions of @ and choose the funniest one.","Give the winner a ridiculous award."),
        t("memorymatch",Category.GAMES,"Memory match",objects,comicStyles,comicTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Pick @ or a similar object and four other small items. Look at them, then look away and try naming them all.","Invent a game-show title for your round."),
        t("charades",Category.GAMES,"Tiny charades",scenes,comicStyles,comicTwists,Place.ANY,Energy.MEDIUM,5,Supplies.NONE,"With someone you know who wants to join, act out @ using harmless gestures and let them guess.","Swap roles or make a fictional victory announcement.",Company.SOCIAL),
        t("brand",Category.CREATIVE,"Invent a brand",abstract,creativeStyles,creativeTwists,Place.ANY,Energy.LOW,5,Supplies.NONE,"Imagine a visual identity for @.","Pitch the idea in a single sentence."),
        t("lore",Category.CREATIVE,"Unnecessary lore",objects,creativeStyles,creativeTwists,Place.INDOOR,Energy.LOW,5,Supplies.OBJECTS,"Invent a fictional backstory for @.","Add a short scene from its imaginary history."),
        t("comic",Category.CREATIVE,"Three-panel comic",scenes,creativeStyles,creativeTwists,Place.INDOOR,Energy.MEDIUM,10,Supplies.PAPER,"Draw a tiny three-panel comic about @.","Give the comic a title."),
        t("studio",Category.CREATIVE,"Mini design studio",abstract,creativeStyles,creativeTwists,Place.INDOOR,Energy.HIGH,15,Supplies.PAPER,"Sketch three different designs for @ and pick your favorite.","Refine one detail of your favorite design."),
        t("story",Category.CREATIVE,"Plot twist",scenes,comicStyles,comicTwists,Place.ANY,Energy.LOW,5,Supplies.NONE,"Invent a short fictional story about @.","Tell the ending in a single sentence.")
    )
    private val byKey = templates.associateBy { it.key }
    val totalCount: Int get() = templates.sumOf { 2 * it.count() }
    fun resolve(id: String?): Quest? {
        val bits = id?.split(':') ?: return null
        if (bits.size != 4 || bits[0] != "gen1" || bits[2] !in listOf("0","1")) return null
        val template = byKey[bits[1]] ?: return null
        val index = bits[3].toIntOrNull() ?: return null
        val chain = bits[2] == "1"
        return if(index in 0 until template.count()) template.quest(index,chain) else null
    }
    fun preferenceKey(q: Quest): String = if(q.id.startsWith("gen3:")) ExpeditionEngine.preferenceKey(q) else if(q.id.startsWith("gen2:")) SmartQuestEngine.preferenceKey(q) else if(q.id.startsWith("gen1:")) "template:"+q.id.split(':')[1] else "category:"+q.category.name
    private fun slots(f: Filters): List<Pair<Template,Boolean>> = templates.flatMap { t ->
        listOf(false,true).mapNotNull { chain ->
            if(f.format == Format.CLASSIC || (f.format == Format.SINGLE && chain) || (f.format == Format.CHAIN && !chain) ||
                (f.supplies != null && t.supplies != Supplies.NONE && t.supplies != f.supplies) ||
                QuestEngine.eligible(listOf(t.quest(0,chain)),f).isEmpty()) null else t to chain
        }
    }
    fun count(f: Filters = Filters()): Int = slots(f).sumOf { (t,_) -> t.count() }
    fun classicEligible(library: List<Quest>, f: Filters): List<Quest> = if(f.format == Format.CHAIN || f.supplies != null) emptyList() else QuestEngine.eligible(library,f)
    private fun moodBonus(q: Quest, mood: Mood?): Int = when(mood) {
        Mood.LAZY -> if(q.energy == Energy.LOW) 5 else 0
        Mood.ENERGETIC -> if(q.energy != Energy.LOW) 5 else 0
        Mood.CREATIVE -> if(q.category == Category.CREATIVE) 5 else 0
        Mood.ADVENTUROUS -> if(q.category == Category.ADVENTURE) 5 else 0
        Mood.BORED -> if(q.category in listOf(Category.FUN,Category.BULLSHIT,Category.RANDOM,Category.GAMES)) 3 else 0
        null -> 0
    }
    private fun weight(q: Quest, f: Filters, ratings: Map<String,Int>) = (6 + moodBonus(q,f.mood) + 2*(ratings[preferenceKey(q)] ?: 0).coerceIn(-2,2)).coerceAtLeast(1)
    private fun <T> weighted(list: List<T>, random: Random, weight: (T)->Int): T {
        val weights = list.map(weight)
        var ticket = random.nextInt(weights.sum())
        list.forEachIndexed { index,item -> ticket -= weights[index]; if(ticket < 0) return item }
        return list.last()
    }
    fun draw(library: List<Quest>, f: Filters, seen: Set<String>, recent: List<String>, current: String?, ratings: Map<String,Int>, random: Random = Random.Default): Quest? {
        val slots = slots(f)
        val classics = classicEligible(library,f)
        val freshClassics = classics.filter { it.id != current && it.id !in seen }
        if(freshClassics.isNotEmpty() && (slots.isEmpty() || random.nextInt(8)==0)) return weighted(freshClassics,random){weight(it,f,ratings)}
        if(slots.isNotEmpty()) {
            repeat(80) {
                val (t,chain) = weighted(slots,random) { (t,c) -> weight(t.quest(0,c),f,ratings) * if(c && f.format==null) 1 else 3 }
                val q = t.quest(random.nextInt(t.count()),chain)
                if(q.id != current && q.id !in seen) return q
            }
            // Exhaustion fallback checks IDs without allocating every quest.
            for((t,chain) in slots.shuffled(random)) {
                val count = t.count(); val start = random.nextInt(count)
                repeat(count) { offset ->
                    val i = (start+offset)%count
                    val id = "gen1:${t.key}:${if(chain) 1 else 0}:$i"
                    if(id != current && id !in seen) return t.quest(i,chain)
                }
            }
        }
        if(freshClassics.isNotEmpty()) return weighted(freshClassics,random){weight(it,f,ratings)}
        // After all matching possibilities have been seen, allow older quests again.
        if(slots.isNotEmpty()) {
            repeat(80) {
                val (t,chain) = slots.random(random); val q=t.quest(random.nextInt(t.count()),chain)
                if(q.id != current && q.id !in recent) return q
            }
            for((t,chain) in slots) for(i in 0 until t.count()) {
                val q=t.quest(i,chain); if(q.id!=current && q.id !in recent) return q
            }
        }
        return QuestEngine.draw(classics,f,recent,current,random)
            ?: slots.firstOrNull()?.let { (t,c) -> t.quest(0,c) }
    }
}
