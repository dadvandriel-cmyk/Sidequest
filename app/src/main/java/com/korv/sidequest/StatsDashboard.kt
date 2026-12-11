package com.korv.sidequest

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val chartSurface=Color(0xFF17171C)
private val chartTrack=Color(0xFF26232D)
private val chartOutline=Color(0xFF302D38)
private val violet=Color(0xFFA78BFA)
private val darkViolet=Color(0xFF7C3AED)
private val skippedColor=Color(0xFF777184)
private val muted=Color(0xFFAAA7B5)
private val light=Color(0xFFF3F0F9)

@Composable
internal fun StatsDashboard(progress:Progress){
    var range by rememberSaveable { mutableStateOf(StatsRange.WEEK.name) }
    val selected=StatsRange.valueOf(range)
    val snapshot=remember(progress.history,selected){StatsAnalytics.summarize(progress.history,selected)}
    Text("Activity overview",fontSize=19.sp,fontWeight=FontWeight.Bold)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(chartSurface).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        StatsRange.entries.forEach { period ->
            val active=period==selected
            Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if(active) Color(0xFF35264C) else Color.Transparent).selectable(selected=active,role=Role.Tab,onClick={range=period.name}).heightIn(min=44.dp),contentAlignment=Alignment.Center){
                Text(period.label,color=if(active)violet else muted,fontSize=13.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
    AnimatedContent(targetState=snapshot,transitionSpec={fadeIn(tween(220)) togetherWith fadeOut(tween(120))},label="stats range"){ data ->
        Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Metric("Completed",data.completed.toString(),Modifier.weight(1f))
                Metric("XP earned",data.earnedXp.toString(),Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Metric("Unique quests",data.uniqueCompleted.toString(),Modifier.weight(1f))
                Metric("Days played",data.activeDays.toString(),Modifier.weight(1f))
            }
            if(data.total==0){
                ChartPanel("Nothing to chart yet","Complete or skip a quest to see your activity here."){
                    Text("No recorded activity in this period.",fontSize=14.sp,color=muted)
                }
            }else{
                ChartPanel("Quest activity","Completed and skipped quests by date."){
                    Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){Legend("Completed",violet);Legend("Skipped",skippedColor)}
                    ActivityBars(data.buckets)
                }
                ChartPanel("XP earned over time","Cumulative XP from completed quests in this period."){
                    XpLine(data.buckets)
                }
                ChartPanel("Quest outcomes","A breakdown of recorded quest decisions. Skipping is always fine."){
                    OutcomeDonut(data)
                }
                ChartPanel("Category breakdown","Compare the number of completed and skipped quests."){
                    Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){Legend("Completed",violet);Legend("Skipped",skippedColor)}
                    CategoryBars(data.categories)
                }
                ChartPanel("When you play","Number of quest decisions by weekday and six-hour time block (local time)."){
                    ActivityHeatmap(data.heat)
                }
                if(data.topQuests.isNotEmpty())ChartPanel("Most replayed","Your top completed quests in this period."){
                    data.topQuests.forEachIndexed { index,item ->
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            Text((index+1).toString().padStart(2,'0'),color=violet,fontSize=12.sp,fontWeight=FontWeight.Bold)
                            Text(item.first,modifier=Modifier.weight(1f),fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text("${item.second}×",color=muted,fontSize=13.sp)
                        }
                    }
                }
            }
        }
    }
    ChartPanel("Lifetime collection","All-time totals on this device."){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Metric("Discovered",progress.seen.size.toString(),Modifier.weight(1f))
            Metric("Saved",progress.favorites.size.toString(),Modifier.weight(1f))
        }
        Text("Activity is based on completion and skip records, not actual time spent. No goals or streaks.",fontSize=12.sp,lineHeight=18.sp,color=muted)
    }
}
@Composable private fun Metric(label:String,value:String,modifier:Modifier){
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(chartSurface).border(1.dp,chartOutline,RoundedCornerShape(20.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Text(value,fontSize=27.sp,fontWeight=FontWeight.Bold,color=light,maxLines=1)
        Text(label,fontSize=12.sp,color=muted)
    }
}
@Composable private fun ChartPanel(title:String,subtitle:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(chartSurface).border(1.dp,chartOutline,RoundedCornerShape(24.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text(title,fontSize=18.sp,fontWeight=FontWeight.Bold,color=light)
        Text(subtitle,fontSize=12.sp,lineHeight=18.sp,color=muted)
        content()
    }
}
@Composable private fun Legend(label:String,color:Color){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label,fontSize=11.sp,color=muted)
    }
}
private fun bucketLabel(b:StatsBucket):String=b.from.format(DateTimeFormatter.ofPattern("d MMM"))
@Composable private fun AxisLabels(buckets:List<StatsBucket>){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        Text(bucketLabel(buckets.first()),fontSize=10.sp,color=muted)
        if(buckets.size>2)Text(bucketLabel(buckets[buckets.size/2]),fontSize=10.sp,color=muted)
        if(buckets.size>1)Text(buckets.last().through.format(DateTimeFormatter.ofPattern("d MMM")),fontSize=10.sp,color=muted)
    }
}
@Composable private fun ActivityBars(buckets:List<StatsBucket>){
    val max=buckets.maxOfOrNull { it.completed+it.skipped }?.coerceAtLeast(1)?:1
    val summary=buckets.joinToString("; "){ "${it.from} to ${it.through}: ${it.completed} completed, ${it.skipped} skipped" }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Column(Modifier.height(136.dp),verticalArrangement=Arrangement.SpaceBetween){Text(max.toString(),fontSize=10.sp,color=muted);Text("0",fontSize=10.sp,color=muted)}
        Canvas(Modifier.weight(1f).height(136.dp).semantics{contentDescription=summary}){
            for(i in 0..4){val y=size.height*i/4f;drawLine(chartOutline,Offset(0f,y),Offset(size.width,y),strokeWidth=1.dp.toPx())}
            val slot=size.width/buckets.size
            val bar=(slot*.56f).coerceAtMost(34.dp.toPx())
            buckets.forEachIndexed { i,b ->
                val x=slot*(i+.5f)-bar/2
                val completed=b.completed.toFloat()/max*size.height
                val skipped=b.skipped.toFloat()/max*size.height
                if(skipped>0f) drawRoundRect(skippedColor,Offset(x,size.height-completed-skipped),Size(bar,skipped),CornerRadius(3.dp.toPx()))
                if(completed>0f) drawRoundRect(violet,Offset(x,size.height-completed),Size(bar,completed),CornerRadius(3.dp.toPx()))
            }
        }
    }
    AxisLabels(buckets)
}
@Composable private fun XpLine(buckets:List<StatsBucket>){
    val cumulative=buckets.runningFold(0){acc,b->acc+b.xp}
    val peak=cumulative.last().coerceAtLeast(1)
    val summary=buckets.mapIndexed { i,b -> "${b.through}: ${cumulative[i+1]} cumulative XP" }.joinToString("; ")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Column(Modifier.height(142.dp),verticalArrangement=Arrangement.SpaceBetween){Text(peak.toString(),fontSize=10.sp,color=muted);Text("0",fontSize=10.sp,color=muted)}
        Canvas(Modifier.weight(1f).height(142.dp).semantics{contentDescription=summary}){
            for(i in 0..4){val y=size.height*i/4f;drawLine(chartOutline,Offset(0f,y),Offset(size.width,y),strokeWidth=1.dp.toPx())}
            val inset=5.dp.toPx()
            val points=cumulative.mapIndexed { i,v -> Offset(inset+(size.width-2*inset)*i/(cumulative.size-1),size.height-inset-(size.height-2*inset)*v/peak.toFloat()) }
            val line=Path().apply { moveTo(points.first().x,points.first().y);points.drop(1).forEach{lineTo(it.x,it.y)} }
            val area=Path().apply{moveTo(points.first().x,size.height);points.forEach{lineTo(it.x,it.y)};lineTo(points.last().x,size.height);close()}
            drawPath(area,Brush.verticalGradient(listOf(violet.copy(alpha=.28f),Color.Transparent)))
            drawPath(line,violet,style=Stroke(width=2.5.dp.toPx(),cap=StrokeCap.Round))
            points.drop(1).forEach{drawCircle(violet,3.dp.toPx(),it)}
        }
    }
    AxisLabels(buckets)
}
@Composable private fun OutcomeDonut(data:StatsSnapshot){
    val rate=data.completionRate?.toFloat()?:0f
    val fraction by animateFloatAsState(rate,tween(450),label="completion share")
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
        Box(Modifier.size(112.dp),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize().semantics{contentDescription="${data.completed} completed, ${data.skipped} skipped"}){
                val stroke=13.dp.toPx();val inset=stroke/2
                val rect=Size(size.width-stroke,size.height-stroke)
                drawArc(skippedColor,-90f,360f,false,Offset(inset,inset),rect,style=Stroke(stroke))
                if(fraction>0f)drawArc(violet,-90f,360f*fraction,false,Offset(inset,inset),rect,style=Stroke(stroke))
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally){Text("${(rate*100).roundToInt()}%",fontSize=22.sp,fontWeight=FontWeight.Bold,color=light);Text("completed",color=muted,fontSize=10.sp)}
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){Legend("Completed",violet);Spacer(Modifier.weight(1f));Text(data.completed.toString(),fontWeight=FontWeight.Bold)}
            Row(verticalAlignment=Alignment.CenterVertically){Legend("Skipped",skippedColor);Spacer(Modifier.weight(1f));Text(data.skipped.toString(),fontWeight=FontWeight.Bold)}
            HorizontalDivider(color=chartOutline)
            Row{Text("Total",fontSize=12.sp,color=muted);Spacer(Modifier.weight(1f));Text(data.total.toString(),fontWeight=FontWeight.Bold)}
        }
    }
}
@Composable private fun CategoryBars(categories:List<CategoryStats>){
    val max=categories.maxOfOrNull{it.total}?.coerceAtLeast(1)?:1
    categories.forEach{c->
        Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){Text(c.category.label,fontSize=13.sp,modifier=Modifier.weight(1f));Text("${c.completed} done · ${c.skipped} skipped",fontSize=11.sp,color=muted)}
            Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)).background(chartTrack).semantics{contentDescription="${c.category.label}: ${c.completed} completed and ${c.skipped} skipped"}){
                Row(Modifier.fillMaxWidth(c.total.toFloat()/max).fillMaxHeight()){
                    if(c.completed>0)Box(Modifier.weight(c.completed.toFloat()).fillMaxHeight().background(violet))
                    if(c.skipped>0)Box(Modifier.weight(c.skipped.toFloat()).fillMaxHeight().background(skippedColor))
                }
            }
        }
    }
}
@Composable private fun ActivityHeatmap(heat:List<List<Int>>){
    val max=heat.flatten().maxOrNull()?.coerceAtLeast(1)?:1
    val weekdays=listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
    val periods=listOf("00–06","06–12","12–18","18–24")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        Spacer(Modifier.width(32.dp));periods.forEach{Text(it,modifier=Modifier.weight(1f),fontSize=10.sp,color=muted,textAlign=androidx.compose.ui.text.style.TextAlign.Center)}
    }
    heat.forEachIndexed{day,values->
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
            Text(weekdays[day],modifier=Modifier.width(32.dp),fontSize=11.sp,color=muted)
            values.forEachIndexed{block,count->
                val strength=count.toFloat()/max
                val bg=if(count==0)chartTrack else androidx.compose.ui.graphics.lerp(Color(0xFF35264C),darkViolet,strength)
                Box(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(7.dp)).background(bg).semantics{contentDescription="${weekdays[day]} ${periods[block]}: $count decisions"},contentAlignment=Alignment.Center){Text(if(count==0)"–" else count.toString(),fontSize=11.sp,color=if(count>0)light else muted)}
            }
        }
    }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        Text("Less",fontSize=10.sp,color=muted)
        listOf(chartTrack,Color(0xFF35264C),Color(0xFF56368D),darkViolet).forEach{Box(Modifier.size(13.dp).clip(RoundedCornerShape(3.dp)).background(it))}
        Text("More",fontSize=10.sp,color=muted)
    }
}
