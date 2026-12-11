package com.korv.sidequest

import kotlin.random.Random

internal enum class AdventureStyle(val label:String,val category:Category?){
    MIXED("Surprise me",null),EXPLORATION("Explore",Category.ADVENTURE),HUNT("Scavenger hunt",Category.GAMES),ART("Creative",Category.CREATIVE),CHAOS("Something silly",Category.BULLSHIT)
}
internal data class DirectorRequest(val place:Place=Place.INDOOR,val minutes:Int=15,val company:Company=Company.SOLO,val style:AdventureStyle=AdventureStyle.MIXED,val supplies:Supplies=Supplies.NONE)
internal data class CampaignNode(val id:String,val title:String,val objective:String,val options:List<String> = emptyList())
internal data class Campaign(val key:String,val title:String,val place:Place,val nodes:List<CampaignNode>,val supplies:Supplies=Supplies.NONE){
    fun node(id:String)=nodes.find{it.id==id}
}
internal object AdventureDirector{
    fun board(request:DirectorRequest,library:List<Quest>,seen:Set<String>,recent:List<String>,ratings:Map<String,Int>,random:Random=Random.Default):List<Quest>{
        val base=Filters(category=request.style.category,place=request.place,maxMinutes=request.minutes,company=request.company,freeOnly=true,supplies=request.supplies)
        val chosen=mutableListOf<Quest>()
        repeat(5){
            val avoid=seen+chosen.map{it.id}
            val q=ExpeditionEngine.draw(base,avoid,recent,null,ratings,random)
                ?:GameModes.draw(library,PlayMode.CLASSIC,base,avoid,recent,null,ratings,random)
            if(q!=null&&chosen.none{it.id==q.id}&&QuestEngine.eligible(listOf(q),base).isNotEmpty())chosen.add(q)
        }
        // Prefer different activity families when a broad request permits it.
        return chosen.distinctBy{ExpeditionEngine.familyKey(it.id)?:it.id}.take(3)
    }
}
internal object Campaigns{
    private fun campaign(key:String,title:String,place:Place,first:String,leftTitle:String,left:String,rightTitle:String,right:String,leftEnd:String,rightEnd:String):Campaign{
        return Campaign(key,title,place,listOf(
            CampaignNode("start","The opening clue",first,listOf("left","right")),
            CampaignNode("left",leftTitle,left,listOf("left-a","left-b")),
            CampaignNode("right",rightTitle,right,listOf("right-a","right-b")),
            CampaignNode("left-a","The hidden connection",leftEnd),
            CampaignNode("left-b","The alternate discovery","Choose one more visible detail related to your previous clue. Give your discovery a fictional name."),
            CampaignNode("right-a","The final reveal",rightEnd),
            CampaignNode("right-b","A different ending","Find another visible example of your last clue. Decide which would be the better fictional collectible.")
        ))
    }
    val catalog=listOf(
        campaign("artifact","The lost artifact",Place.OUTDOOR,"From a familiar permitted path, spot an ordinary natural detail as your first fictional clue.","Color trail","Find two contrasting colors visible from the path.","Shape trail","Find two different visible geometric shapes.","Choose a third visible color that connects your discoveries. Invent a name for the fictional artifact.","Find a visible repeating shape. Decide how it connects the clues in your fictional story."),
        campaign("postcard","The forgotten postcard",Place.OUTDOOR,"From a safe stopping point on a familiar permitted route, choose an interesting scenery detail.","Nature route","Notice two different leaf shapes from the path.","Landmark route","Find two visible public features with distinct shapes.","Choose a third natural feature and imagine the scene as a postcard.","Choose one visible public feature and imagine a fictional postcard title."),
        campaign("patterns","The pattern mystery",Place.INDOOR,"Find a repeating pattern in your own permitted space.","Color case","Find two objects with contrasting colors.","Shape case","Find two objects with different shapes.","Choose a third object whose color connects the clues.","Find one object with a repeating geometric pattern."),
        campaign("museum","The miniature museum",Place.INDOOR,"Choose an ordinary object you own as your fictional exhibit.","Design wing","Find a second object with an interesting shape.","History wing","Choose another object you own and invent its fictional history.","Find one more object with a related shape; name your fictional exhibit.","Choose a final object and give the fictional collection a title.")
    )
    fun campaign(key:String?)=catalog.find{it.key==key}
    fun resolve(id:String?):Quest?{
        val b=id?.split(':')?:return null
        if(b.size!=3||b[0]!="campaign1")return null
        val c=campaign(b[1])?:return null
        val node=c.node(b[2])?:return null
        val guide=if(c.place==Place.OUTDOOR)" Stay on familiar permitted paths in safe conditions; only go outside with permission. Substitute a similar visible detail or skip." else " Stay in your permitted space; substitute a similar object or skip."
        return Quest(id,Category.ADVENTURE,node.title,node.objective+guide,5,c.place,Energy.LOW)
    }
    fun next(id:String):List<Quest>{
        val b=id.split(':');val c=campaign(b.getOrNull(1))?:return emptyList()
        if(resolve(id)==null)return emptyList()
        return c.node(b[2])?.options.orEmpty().mapNotNull{resolve("campaign1:${c.key}:$it")}
    }
    fun starts(place:Place)=catalog.filter{it.place==place||place==Place.ANY}.mapNotNull{resolve("campaign1:${it.key}:start")}
    fun isEnding(id:String)=resolve(id)!=null&&next(id).isEmpty()
}
