package com.korv.sidequest

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

internal enum class StatsRange(val label:String,val days:Long?) {
    WEEK("7 days",7), MONTH("30 days",30), ALL("All time",null)
}
internal data class StatsBucket(val from:LocalDate,val through:LocalDate,val completed:Int,val skipped:Int,val xp:Int)
internal data class CategoryStats(val category:Category,val completed:Int,val skipped:Int,val xp:Int) {
    val total get()=completed+skipped
}
internal data class StatsSnapshot(
    val completed:Int,val skipped:Int,val earnedXp:Int,val uniqueCompleted:Int,
    val activeDays:Int,val buckets:List<StatsBucket>,val categories:List<CategoryStats>,
    val heat:List<List<Int>>,val topQuests:List<Pair<String,Int>>,
    val start:LocalDate,val end:LocalDate
) {
    val total get()=completed+skipped
    val completionRate get()=if(total==0) null else completed.toDouble()/total
}
internal object StatsAnalytics {
    fun summarize(history:List<Record>,range:StatsRange,now:Long=System.currentTimeMillis(),zone:ZoneId=ZoneId.systemDefault()):StatsSnapshot {
        val today=Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val valid=history.filter { it.at>=0 && it.at<=now && it.status in listOf("Completed","Skipped") }
        val dates=valid.map { it to Instant.ofEpochMilli(it.at).atZone(zone) }
        val start=range.days?.let { today.minusDays(it-1) } ?: (dates.minOfOrNull { it.second.toLocalDate() } ?: today)
        val filtered=dates.filter { !it.second.toLocalDate().isBefore(start) && !it.second.toLocalDate().isAfter(today) }
        val completed=filtered.filter { it.first.status=="Completed" }
        val skipped=filtered.filter { it.first.status=="Skipped" }
        val span=ChronoUnit.DAYS.between(start,today)+1
        val step=when(range){StatsRange.WEEK->1L;StatsRange.MONTH->5L;StatsRange.ALL->ceil(span/8.0).toLong().coerceAtLeast(1)}
        val size=ceil(span.toDouble()/step).toInt()
        val counts=Array(size){IntArray(3)}
        val categoryCounts=Category.entries.associateWith { IntArray(3) }
        val heat=List(7){MutableList(4){0}}
        filtered.forEach { (record,date) ->
            val idx=(ChronoUnit.DAYS.between(start,date.toLocalDate())/step).toInt()
            val n=counts[idx];val c=categoryCounts.getValue(record.category)
            if(record.status=="Completed"){n[0]++;c[0]++;n[2]+=record.xp.coerceAtLeast(0);c[2]+=record.xp.coerceAtLeast(0)}else{n[1]++;c[1]++}
            heat[date.dayOfWeek.value-1][date.hour/6]++
        }
        val buckets=counts.mapIndexed { i,n ->
            val from=start.plusDays(i*step)
            StatsBucket(from,minOf(today,from.plusDays(step-1)),n[0],n[1],n[2])
        }
        val categories=Category.entries.map { val c=categoryCounts.getValue(it);CategoryStats(it,c[0],c[1],c[2]) }.sortedWith(compareByDescending<CategoryStats>{it.total}.thenBy{it.category.ordinal})
        val top=completed.groupBy { it.first.id }.values.map { group -> group.maxByOrNull { it.first.at }!!.first.title to group.size }.sortedWith(compareByDescending<Pair<String,Int>>{it.second}.thenBy{it.first}).take(5)
        return StatsSnapshot(completed.size,skipped.size,completed.sumOf { it.first.xp.coerceAtLeast(0) },completed.map { it.first.id }.distinct().size,filtered.map { it.second.toLocalDate() }.distinct().size,buckets,categories,heat,top,start,today)
    }
}
