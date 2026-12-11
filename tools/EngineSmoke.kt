package com.korv.sidequest
import kotlin.random.Random

fun main() {
    val engine=ProceduralEngine
    val random=Random(42)
    val seen=mutableSetOf<String>()
    val total=engine.totalCount
    check(total==66560)
    check(engine.count(Filters(format=Format.SINGLE))==total/2)
    check(engine.count(Filters(format=Format.CHAIN))==total/2)
    check(Category.entries.sumOf { engine.count(Filters(category=it)) }==total)
    repeat(3000) {
        val q=checkNotNull(engine.draw(emptyList(),Filters(),seen,emptyList(),null,emptyMap(),random))
        check(seen.add(q.id)); check(q==engine.resolve(q.id))
        check(q.steps.isEmpty() || q.steps.size==3)
        check(q.description.isNotBlank() && '@' !in q.description && q.steps.none { '@' in it })
    }
    var combinations=0
    for(c in Category.entries) for(place in listOf(Place.INDOOR,Place.OUTDOOR)) for(energy in Energy.entries) for(company in Company.entries) for(format in Format.entries) for(supply in listOf(null)+Supplies.entries) {
        val f=Filters(category=c,place=place,energy=energy,company=company,format=format,supplies=supply,maxMinutes=15)
        val q=engine.draw(emptyList(),f,emptySet(),emptyList(),null,emptyMap(),random)
        check((q==null)==(engine.count(f)==0)); if(q!=null) {
            check(QuestEngine.eligible(listOf(q),f).size==1)
            check((q.steps.isNotEmpty())==(format==Format.CHAIN));check(engine.resolve(q.id)==q)
        }
        combinations++
    }
    val classic=Quest("classic",Category.FUN,"Original","Original",5,Place.INDOOR,Energy.LOW)
    check(engine.draw(listOf(classic),Filters(format=Format.CLASSIC),emptySet(),emptyList(),null,emptyMap())==classic)
    check(engine.draw(listOf(classic),Filters(format=Format.CLASSIC),setOf("classic"),listOf("classic"),"classic",emptyMap())==classic)
    check(engine.resolve("gen1:review:0:-1")==null);check(engine.resolve("gen1:review:0:999999")==null)
    check(engine.resolve("gen1:unknown:0:0")==null);check(engine.resolve("gen1:review:3:0")==null)
    val restricted=Filters(category=Category.BULLSHIT,format=Format.SINGLE,supplies=Supplies.NONE,energy=Energy.MEDIUM)
    val limited=mutableSetOf<String>(); val count=engine.count(restricted)
    repeat(count){check(limited.add(checkNotNull(engine.draw(emptyList(),restricted,limited,emptyList(),null,emptyMap(),random)).id))}
    check(engine.draw(emptyList(),restricted,limited,limited.take(50),null,emptyMap(),random)?.id in limited)
    fun favored(rating:Int):Int = (1..2000).count { engine.draw(emptyList(),Filters(category=Category.BULLSHIT,format=Format.SINGLE),emptySet(),emptyList(),null,mapOf("template:review" to rating),random)!!.id.startsWith("gen1:review:") }
    val positive=favored(2); val negative=favored(-2); check(positive>negative)
    println("PASS: $total combinations; 3000 non-repeating draws; $combinations filter combinations; $count restricted quests exhausted and reused; preference weighting ($positive vs $negative); stable IDs and original fallback.")
}
