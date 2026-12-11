package com.korv.sidequest

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate

class StatsAnalyticsTest {
    private val zone=ZoneId.of("Europe/Amsterdam")
    private val now=Instant.parse("2026-12-11T12:00:00Z").toEpochMilli()
    private fun record(id:String,at:String,status:String="Completed",xp:Int=20,category:Category=Category.FUN)=Record(id,id,category,status,xp,Instant.parse(at).toEpochMilli())
    @Test fun emptyHistory() {
        val s=StatsAnalytics.summarize(emptyList(),StatsRange.WEEK,now,zone)
        assertEquals(0,s.total);assertNull(s.completionRate);assertEquals(7,s.buckets.size)
        assertEquals(0,s.heat.flatten().sum());assertEquals(0,s.earnedXp)
    }
    @Test fun calendarBoundariesAndOutcomes() {
        val history=listOf(
            record("a","2026-12-04T22:59:59Z"),
            record("a","2026-12-04T23:00:00Z"),
            record("a","2026-12-05T10:00:00Z"),
            record("b","2026-12-11T11:00:00Z","Skipped",99,Category.GAMES),
            record("future","2026-12-11T12:00:01Z")
        )
        val s=StatsAnalytics.summarize(history,StatsRange.WEEK,now,zone)
        assertEquals(LocalDate.parse("2026-12-05"),s.start)
        assertEquals(2,s.completed);assertEquals(1,s.skipped);assertEquals(40,s.earnedXp)
        assertEquals(1,s.uniqueCompleted);assertEquals(2,s.activeDays)
        assertEquals(2.0/3.0,s.completionRate!!,0.0001)
        assertEquals(2,s.buckets.first().completed);assertEquals(1,s.buckets.last().skipped)
        assertEquals(1,s.heat[5][0]);assertEquals(1,s.heat[5][1]);assertEquals(1,s.heat[4][2])
        assertEquals(3,s.categories.sumOf{it.total});assertEquals("a" to 2,s.topQuests.first())
    }
    @Test fun monthBucketsIncludeZeroDaysAndFinalDate() {
        val s=StatsAnalytics.summarize(listOf(record("a","2026-12-11T00:00:00Z")),StatsRange.MONTH,now,zone)
        assertEquals(6,s.buckets.size);assertEquals(LocalDate.parse("2026-11-12"),s.start)
        assertEquals(s.end,s.buckets.last().through);assertEquals(1,s.buckets.sumOf{it.completed})
    }
    @Test fun allTimeBoundedChart() {
        val s=StatsAnalytics.summarize(listOf(record("a","2020-01-01T10:00:00Z"),record("b","2026-12-11T10:00:00Z")),StatsRange.ALL,now,zone)
        assertTrue(s.buckets.size in 1..8);assertEquals(2,s.completed);assertEquals(40,s.buckets.sumOf{it.xp})
        assertEquals(2,s.heat.flatten().sum())
    }
    @Test fun skippedOnlyDoesNotEarnXp() {
        val s=StatsAnalytics.summarize(listOf(record("a","2026-12-10T10:00:00Z","Skipped",100)),StatsRange.WEEK,now,zone)
        assertEquals(0.0,s.completionRate!!,0.0);assertEquals(0,s.earnedXp);assertTrue(s.topQuests.isEmpty())
    }
}
