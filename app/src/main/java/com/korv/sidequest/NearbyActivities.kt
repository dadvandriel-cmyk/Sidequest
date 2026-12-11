package com.korv.sidequest

import kotlin.math.floor
import kotlin.random.Random

internal data class SearchArea(val south:Double,val west:Double,val north:Double,val east:Double){
    fun bbox():String=listOf(south,west,north,east).joinToString(","){String.format(java.util.Locale.US,"%.2f",it)}
}
internal enum class NearbyKind(val label:String,val place:Place){
    PARK("Park",Place.OUTDOOR), GARDEN("Garden",Place.OUTDOOR), SPORTS("Sports area",Place.OUTDOOR),
    LIBRARY("Library",Place.INDOOR), MUSEUM("Museum",Place.INDOOR), GALLERY("Gallery",Place.INDOOR)
}
internal data class NearbyPlace(val key:String,val name:String,val kind:NearbyKind,val knownFree:Boolean=false,val knownPublic:Boolean=false)
internal object NearbyActivities {
    // A broad 0.1-degree cell, not a radius centered on the user's actual position.
    fun area(lat:Double,lon:Double):SearchArea{
        require(lat.isFinite()&&lon.isFinite()&&lat in -90.0..90.0&&lon in -180.0..180.0)
        val s=floor(lat.coerceAtMost(89.999999)*10)/10
        val w=floor(lon.coerceAtMost(179.999999)*10)/10
        return SearchArea(s,w,(s+0.1).coerceAtMost(90.0),(w+0.1).coerceAtMost(180.0))
    }
    fun kind(tags:Map<String,String>):NearbyKind?{
        if(tags["access"] in listOf("private","no","customers","members","permit","destination","restricted") ||
           tags["disused"]=="yes"||tags["abandoned"]=="yes"||tags["fee"]=="yes")return null
        return when{
            tags["leisure"]=="park"->NearbyKind.PARK
            tags["leisure"]=="garden"->NearbyKind.GARDEN
            tags["leisure"]=="pitch"->NearbyKind.SPORTS
            tags["amenity"]=="library"->NearbyKind.LIBRARY
            tags["tourism"]=="museum"->NearbyKind.MUSEUM
            tags["tourism"]=="gallery"->NearbyKind.GALLERY
            else->null
        }
    }
    fun ranked(places:List<NearbyPlace>,preferred:Place?,freeOnly:Boolean=false):List<NearbyPlace>{
        val eligible=places.filter{!freeOnly||it.knownFree}
        val sorted=eligible.sortedWith(compareByDescending<NearbyPlace>{it.kind.place==preferred}
            .thenByDescending{it.knownPublic}.thenByDescending{it.knownFree}.thenBy{it.name.lowercase(java.util.Locale.ROOT)})
        val queue=sorted.toMutableList()
        val out=mutableListOf<NearbyPlace>()
        while(queue.isNotEmpty()){
            val previous=out.lastOrNull()?.kind
            val top=queue.first()
            val alternate=queue.indexOfFirst{it.kind!=previous && (it.kind.place==preferred)==(top.kind.place==preferred)}
            out.add(queue.removeAt(if(alternate>=0)alternate else 0))
        }
        return out
    }
    private val objectives=mapOf(
        NearbyKind.PARK to listOf("Spot three different leaf shapes from an established path.","Find two contrasting colors in the scenery.","Choose a familiar public view and notice three details."),
        NearbyKind.GARDEN to listOf("Look for three different flower colors from the allowed path without touching plants.","Find a repeating pattern in the garden scenery.","Observe a visible natural texture and a contrasting color."),
        NearbyKind.SPORTS to listOf("At a public sports area you are allowed to use, take turns with a willing friend spotting geometric markings from a safe spectator area.","Find three different shapes visible from a permitted spectator area without entering the playing surface.","Notice two different colors on public sports signs or markings from a safe spot."),
        NearbyKind.LIBRARY to listOf("With permission, browse a public library shelf and choose a book with an interesting cover.","Find three book titles containing the same letter.","Pick a fictional story setting you would like to explore."),
        NearbyKind.MUSEUM to listOf("If entry is allowed and free, choose one public exhibit and notice three visual details.","Find two contrasting colors in an accessible exhibit.","Choose a favorite public exhibit and privately give it a fictional game-item name."),
        NearbyKind.GALLERY to listOf("If entry is allowed and free, find an artwork containing a repeating pattern.","Choose two contrasting colors in an accessible artwork.","Look for three different shapes in the displayed art.")
    )
    fun resolve(id:String?):Quest?{
        val b=id?.split(':')?:return null
        if(b.size!=3||b[0]!="nearby1")return null
        val k=NearbyKind.entries.find{it.name==b[1]}?:return null
        val i=b[2].toIntOrNull()?:return null
        val objective=objectives[k]?.getOrNull(i)?:return null
        return Quest(id,Category.ADVENTURE,k.label+" discovery",objective+" Only choose a familiar, permitted venue in safe conditions. Check access, opening times and cost with a trusted adult if needed; skip freely if it doesn't fit.",10,k.place,Energy.LOW,if(k==NearbyKind.SPORTS&&i==0)Company.SOCIAL else Company.SOLO)
    }
    fun quest(kind:NearbyKind,random:Random=Random.Default):Quest =
        requireNotNull(resolve("nearby1:${kind.name}:${random.nextInt(objectives.getValue(kind).size)}"))
}
