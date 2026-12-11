package com.korv.sidequest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date
import java.util.UUID

private val Background = Color(0xFF0D0D10)
private val Surface = Color(0xFF1B1922)
private val Elevated = Color(0xFF292730)
private val Purple = Color(0xFFA78BFA)
private val Primary = Color(0xFF7C3AED)
private val Muted = Color(0xFFAAA7B5)
private val White = Color(0xFFF3F0F9)
private val Outline = Color(0xFF34303D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = QuestStore(this)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Purple, onPrimary = Background, secondary = Purple, background = Background, onBackground = White, surface = Surface, onSurface = White, surfaceVariant = Elevated, onSurfaceVariant = Muted, outline = Outline)) { Sidequest(store) } }
    }
}
private enum class Tab(val label: String, val icon: ImageVector) { QUESTS("Quests", Icons.Default.Home), CATEGORIES("Explore", Icons.Default.List), HISTORY("History", Icons.Default.DateRange), PROFILE("Profile", Icons.Default.Person) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sidequest(store: QuestStore) {
    var p by remember { mutableStateOf(store.load()) }
    val quests = remember(p.custom) { store.builtIn + p.custom }
    fun resolve(id: String?): Quest? = quests.find { it.id == id } ?: ProceduralEngine.resolve(id)
    val initial = remember { resolve(p.activeId) ?: resolve(p.displayedId) ?: ProceduralEngine.draw(quests,p.filters,p.seen,p.recent,null,p.ratings) }
    var currentId by remember { mutableStateOf(initial?.id) }
    val current = resolve(currentId)
    val active = resolve(p.activeId)
    LaunchedEffect(Unit) {
        val next = p.copy(activeId=active?.id, displayedId=currentId, seen=p.seen + listOfNotNull(currentId,active?.id))
        p=next; store.save(next)
    }
    var tab by remember { mutableStateOf(Tab.QUESTS) }
    var filterOpen by remember { mutableStateOf(false) }
    var customOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var favoriteOnly by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    fun update(next: Progress) { p = next; store.save(next) }
    fun show(q: Quest?) {
        currentId=q?.id
        update(p.copy(displayedId=q?.id, seen=p.seen + listOfNotNull(q?.id)))
    }
    fun draw(f: Filters = p.filters, library: List<Quest> = store.builtIn + p.custom) {
        val recent=(listOfNotNull(currentId)+p.recent).distinct().take(50)
        val q=ProceduralEngine.draw(library,f,p.seen,recent,currentId,p.ratings)
        currentId=q?.id
        update(p.copy(displayedId=q?.id, seen=p.seen + listOfNotNull(q?.id), recent=recent))
    }
    fun roll() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        draw()
    }
    fun applyFilters(f: Filters) { update(p.copy(filters=f)); if (p.activeId == null) draw(f); tab=Tab.QUESTS; filterOpen=false }
    fun finish(q: Quest, completed: Boolean) {
        if (p.activeId != q.id) return
        val reward = if (completed) q.xp else 0
        val record = Record(q.id,q.title,q.category,if(completed) "Completed" else "Skipped",reward,System.currentTimeMillis())
        update(p.copy(xp=p.xp+reward,history=listOf(record)+p.history,recent=(listOf(q.id)+p.recent).distinct().take(50),activeId=null))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        draw()
    }
    fun toggleFavorite(q: Quest) { update(p.copy(favorites=if(q.id in p.favorites) p.favorites-q.id else p.favorites+q.id)) }
    fun rate(q: Quest, positive: Boolean) {
        val key=ProceduralEngine.preferenceKey(q)
        val score=((p.ratings[key] ?: 0)+if(positive) 1 else -1).coerceIn(-2,2)
        update(p.copy(ratings=p.ratings + (key to score)))
        if(p.activeId==null) draw()
    }
    Scaffold(containerColor=Background, bottomBar={
        Surface(color=Background, modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.navigationBarsPadding().padding(horizontal=16.dp,vertical=8.dp).fillMaxWidth().background(Surface,RoundedCornerShape(26.dp)).padding(4.dp), horizontalArrangement=Arrangement.SpaceEvenly) {
                Tab.entries.forEach { t -> Column(Modifier.weight(1f).clipForNav(tab==t).clickable { tab=t }.padding(vertical=10.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Icon(t.icon, contentDescription=t.label, tint=if(tab==t) Purple else Muted, modifier=Modifier.size(22.dp)); Text(t.label,fontSize=11.sp,color=if(tab==t) Purple else Muted)
                } }
            }
        }
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=18.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Row { Text("side",fontSize=30.sp,fontWeight=FontWeight.Black); Text("quest.",fontSize=30.sp,fontWeight=FontWeight.Black,color=Purple) }; Text("LIFE HAS OPTIONAL OBJECTIVES",color=Muted,fontSize=10.sp,letterSpacing=1.6.sp) }
                Box(Modifier.background(Elevated,RoundedCornerShape(18.dp)).padding(horizontal=12.dp,vertical=9.dp)) { Text("${p.xp} XP",color=Purple,fontWeight=FontWeight.Bold,fontSize=13.sp) }
            }
            when(tab) {
                Tab.QUESTS -> {
                    LevelCard(p)
                    Row(verticalAlignment=Alignment.CenterVertically) { Text(if(active!=null) "Your active quest" else "Your next sidequest",fontSize=20.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f)); TextButton(onClick={filterOpen=true}) { Text("Filters",color=Purple) } }
                    if (active==null) {
                        FlowFilterRow(p.filters) { applyFilters(it) }
                        Text("${ProceduralEngine.count(p.filters) + ProceduralEngine.classicEligible(quests,p.filters).size} possible quests",fontSize=12.sp,color=Muted)
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            FilterChip(p.filters.format==Format.CHAIN,{applyFilters(p.filters.copy(format=if(p.filters.format==Format.CHAIN)null else Format.CHAIN))},label={Text("Quest chains")})
                            FilterChip(p.filters.format==Format.CLASSIC,{applyFilters(p.filters.copy(format=if(p.filters.format==Format.CLASSIC)null else Format.CLASSIC,supplies=null))},label={Text("Original quests")})
                        }
                    }
                    val shown=active ?: current
                    AnimatedContent(targetState=shown,transitionSpec={fadeIn() togetherWith fadeOut()},label="quest") { q ->
                        if(q==null) Panel { Text("No matching quests",fontWeight=FontWeight.Bold); Text("Try changing your filters.",color=Muted); TextButton(onClick={applyFilters(Filters())}) { Text("Reset filters") } }
                        else QuestCard(q,q.id in p.favorites,active?.id==q.id,{toggleFavorite(q)},{ if(p.activeId==null && currentId==q.id) update(p.copy(activeId=q.id)) },{finish(q,true)},{finish(q,false)},{if(currentId==q.id && p.activeId==null) roll()},{if(currentId==q.id || p.activeId==q.id) rate(q,it)})
                    }
                    if(active==null) OutlinedButton(onClick={applyFilters(Filters())},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)) { Text("✦  Chaos mode · surprise me") }
                    Text("No rush. Skip anything that doesn't suit your situation.",color=Muted,fontSize=12.sp)
                }
                Tab.CATEGORIES -> {
                    Heading("Pick your chaos", "Choose a category or create your own mission.")
                    Category.entries.forEach { c ->
                        Panel(onClick={applyFilters(Filters(category=c))}) { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) { Symbol(c.symbol); Column(Modifier.weight(1f)) { Text(c.label,fontWeight=FontWeight.Bold,fontSize=17.sp); Text(c.description,color=Muted,fontSize=13.sp); Text("${ProceduralEngine.count(Filters(category=c)) + quests.count { it.category==c }} possible quests",color=Purple,fontSize=11.sp) }; Icon(Icons.Default.KeyboardArrowRight,"Open ${c.label}",tint=Muted) } }
                    }
                    PurpleButton("+ Create custom quest") { customOpen=true }
                    Heading("Your quests", "Personal missions you can draw again later.")
                    if(p.custom.isEmpty()) Text("No custom quests yet.",color=Muted) else p.custom.forEach { q -> Panel { Text(q.title,fontWeight=FontWeight.Bold); Text(q.description,color=Muted); Row { TextButton(onClick={ if(active==null){show(q);tab=Tab.QUESTS} }) { Text("View quest") }; TextButton(onClick={ if(p.activeId!=q.id) { update(p.copy(custom=p.custom.filterNot{it.id==q.id},favorites=p.favorites-q.id)); if(currentId==q.id) draw(library=quests.filterNot{it.id==q.id}) } },enabled=p.activeId!=q.id) { Text("Delete") } } } }
                }
                Tab.HISTORY -> {
                    Heading("Your journey", "Every optional objective, in one place.")
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { FilterChip(!favoriteOnly,{favoriteOnly=false},label={Text("Activity")}); FilterChip(favoriteOnly,{favoriteOnly=true},label={Text("Favorites")}) }
                    if(favoriteOnly) {
                        val favorites=p.favorites.mapNotNull { resolve(it) }
                        if(favorites.isEmpty()) Panel { Text("No favorites yet.",color=Muted) }
                        favorites.forEach { q -> Panel { Text(q.title,fontWeight=FontWeight.Bold); Text(q.description,color=Muted); if(q.steps.isNotEmpty()) Text(q.steps.joinToString("\n"),color=Muted,fontSize=12.sp); Row { TextButton(onClick={ if(active==null) { show(q);tab=Tab.QUESTS } },enabled=active==null) { Text("Open") }; TextButton(onClick={toggleFavorite(q)}) { Text("Remove") } } } }
                    } else {
                        if(p.history.isEmpty()) Panel { Text("Nothing in the log yet."); Text("Your story starts with one quest.",color=Muted) }
                        p.history.forEach { r -> Panel { Row(verticalAlignment=Alignment.CenterVertically) { Symbol(r.category.symbol); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(r.title,fontWeight=FontWeight.Bold); Text("${r.status} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(r.at))}",fontSize=12.sp,color=Muted) }; Text(if(r.xp>0) "+${r.xp} XP" else "Skipped",color=if(r.xp>0) Purple else Muted,fontSize=12.sp) } } }
                    }
                }
                Tab.PROFILE -> {
                    Heading("Your character", "Progress is optional. Curiosity is the point.")
                    LevelCard(p)
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { Stat("Completed",p.history.count{it.status=="Completed"}.toString(),Modifier.weight(1f)); Stat("Favorites",p.favorites.size.toString(),Modifier.weight(1f)) }
                    Heading("Category progress", "Completed missions by category.")
                    Category.entries.forEach { c -> Panel { Row(verticalAlignment=Alignment.CenterVertically) { Text(c.symbol,color=Purple,fontSize=22.sp); Spacer(Modifier.width(12.dp)); Text(c.label,modifier=Modifier.weight(1f)); Text(p.history.count{it.category==c && it.status=="Completed"}.toString(),color=Purple) } } }
                    Panel { Text("Offline by design",fontWeight=FontWeight.Bold); Text("${ProceduralEngine.totalCount} procedural variations · ${p.seen.size} discovered",color=Purple,fontSize=13.sp); Text("No account, tracking, ads or internet permission. Your progress lives on this device.",color=Muted); Text("Sidequest · v0.1.1",fontSize=12.sp,color=Muted) }
                    OutlinedButton(onClick={confirmReset=true},modifier=Modifier.fillMaxWidth()) { Text("Reset progress") }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if(filterOpen) FilterDialog(p.filters,{filterOpen=false},{applyFilters(it)})
    if(customOpen) CustomDialog({customOpen=false}) { q -> update(p.copy(custom=p.custom+q)); customOpen=false }
    if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Reset progress?")},text={Text("XP, history, favorites, preferences, seen quests and the active quest will be cleared. Your custom quests will stay.")},confirmButton={TextButton(onClick={update(Progress(custom=p.custom));currentId=null;draw(Filters());confirmReset=false}){Text("Reset")}},dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
}
private fun Modifier.clipForNav(selected: Boolean)=if(selected) background(Color(0xFF302448),RoundedCornerShape(22.dp)) else this
@Composable private fun Panel(onClick: (() -> Unit)?=null, content: @Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().background(Surface,RoundedCornerShape(22.dp)).border(1.dp,Outline,RoundedCornerShape(22.dp)).then(if(onClick!=null)Modifier.clickable(onClick=onClick) else Modifier).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable private fun Heading(title:String,subtitle:String){Column(verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontSize=24.sp,fontWeight=FontWeight.Bold);Text(subtitle,color=Muted,fontSize=14.sp)}}
@Composable private fun Symbol(symbol:String){Box(Modifier.size(48.dp).background(Color(0xFF302448),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){Text(symbol,color=Purple,fontSize=25.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun PurpleButton(label:String,onClick:()->Unit){Button(onClick=onClick,modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(containerColor=Primary,contentColor=White)){Text(label,fontWeight=FontWeight.Bold,fontSize=15.sp)}}
@Composable private fun LevelCard(p:Progress){Panel { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("LEVEL ${QuestEngine.level(p.xp)}",color=Purple,fontSize=12.sp,letterSpacing=1.5.sp,fontWeight=FontWeight.Bold);Text(QuestEngine.title(p.xp),fontSize=17.sp,fontWeight=FontWeight.SemiBold)};Text("${p.xp%100}/100",color=Muted,fontSize=12.sp)};LinearProgressIndicator(progress={p.xp%100/100f},modifier=Modifier.fillMaxWidth().height(7.dp),color=Purple,trackColor=Elevated) }}
@Composable private fun Stat(label:String,value:String,modifier:Modifier){Column(modifier.background(Surface,RoundedCornerShape(20.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(value,fontSize=30.sp,color=Purple,fontWeight=FontWeight.Bold);Text(label,color=Muted,fontSize=13.sp)}}
@Composable private fun QuestCard(q:Quest,favorite:Boolean,active:Boolean,onFavorite:()->Unit,onAccept:()->Unit,onComplete:()->Unit,onSkip:()->Unit,onReroll:()->Unit,onRate:(Boolean)->Unit){
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF251A38),Surface,Surface)),RoundedCornerShape(28.dp)).border(1.dp,Color(0xFF433452),RoundedCornerShape(28.dp)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){Text(if(active)"ACTIVE QUEST" else q.category.label.uppercase(),color=Purple,letterSpacing=1.sp,fontSize=11.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text("+${q.xp} XP",color=Purple,fontSize=12.sp);IconButton(onClick=onFavorite){Icon(if(favorite)Icons.Default.Favorite else Icons.Default.FavoriteBorder,if(favorite)"Remove favorite" else "Add favorite",tint=Purple)}}
        Text(if(q.id.startsWith("gen1:")) if(q.steps.isEmpty()) "GENERATED QUEST" else "GENERATED CHAIN · ${q.steps.size} STEPS" else if(q.custom) "CUSTOM QUEST" else "ORIGINAL QUEST",color=Muted,fontSize=10.sp,letterSpacing=1.sp)
        Symbol(q.category.symbol);Text(q.title,fontSize=30.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold);Text(q.description,fontSize=16.sp,lineHeight=24.sp,color=White)
        q.steps.forEachIndexed { index,step -> Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { Text("${index+1}.",color=Purple,fontWeight=FontWeight.Bold); Text(step,fontSize=15.sp,color=White,modifier=Modifier.weight(1f)) } }
        Text("${q.minutes} min  •  ${q.place.label}  •  ${q.energy.label} energy",color=Muted,fontSize=12.sp);Text("${q.company.label}  •  ${if(q.paid)"May cost money" else "Free"}",color=Muted,fontSize=12.sp)
        if(active){PurpleButton("Complete quest",onComplete);OutlinedButton(onClick=onSkip,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){Text("Skip quest")}} else {PurpleButton("Accept quest",onAccept);OutlinedButton(onClick=onReroll,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){Text("↻  Reroll quest")}}
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            TextButton(onClick={onRate(true)},modifier=Modifier.weight(1f)){Text("More like this",fontSize=12.sp)}
            TextButton(onClick={onRate(false)},modifier=Modifier.weight(1f)){Text("Less like this",fontSize=12.sp)}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun FlowFilterRow(f:Filters,onChange:(Filters)->Unit){FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(f.category==null,{onChange(f.copy(category=null))},label={Text("Any")});Category.entries.forEach{c->FilterChip(f.category==c,{onChange(f.copy(category=if(f.category==c)null else c))},label={Text(c.label)})}}}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun <T> Choices(label:String,values:List<T>,selected:T?,display:(T)->String,onSelect:(T?)->Unit){Column{Text(label,fontWeight=FontWeight.Medium,color=White);FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(selected==null,{onSelect(null)},label={Text("Any")});values.forEach{v->FilterChip(selected==v,{onSelect(v)},label={Text(display(v))})}}}}
@Composable private fun FilterDialog(initial:Filters,onDismiss:()->Unit,onApply:(Filters)->Unit){var f by remember{mutableStateOf(initial)};AlertDialog(onDismissRequest=onDismiss,title={Text("Quest filters")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){Choices("Mood (preference)",Mood.entries,f.mood,{it.label}){f=f.copy(mood=it)};Choices("Quest format",Format.entries,f.format,{it.label}){f=f.copy(format=it,supplies=if(it==Format.CLASSIC)null else f.supplies)};Choices("Available supplies",Supplies.entries,f.supplies,{it.label}){f=f.copy(supplies=it,format=if(it!=null && f.format==Format.CLASSIC)null else f.format)};Choices("Location",listOf(Place.INDOOR,Place.OUTDOOR),f.place,{it.label}){f=f.copy(place=it)};Choices("Maximum time",listOf(5,10,15,30,60),f.maxMinutes,{"$it min"}){f=f.copy(maxMinutes=it)};Choices("Energy",Energy.entries,f.energy,{it.label}){f=f.copy(energy=it)};Choices("Company",Company.entries,f.company,{it.label}){f=f.copy(company=it)};Row(verticalAlignment=Alignment.CenterVertically){Text("Free quests only",modifier=Modifier.weight(1f));Switch(f.freeOnly,{f=f.copy(freeOnly=it)})};TextButton(onClick={f=Filters()}){Text("Clear filters")}}},confirmButton={TextButton(onClick={onApply(f)}){Text("Apply")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})}
@Composable private fun CustomDialog(onDismiss:()->Unit,onSave:(Quest)->Unit){
    var name by remember{mutableStateOf("")};var desc by remember{mutableStateOf("")};var minutes by remember{mutableStateOf("5")};var c by remember{mutableStateOf<Category?>(Category.RANDOM)};var place by remember{mutableStateOf<Place?>(Place.INDOOR)};var energy by remember{mutableStateOf<Energy?>(Energy.LOW)};var company by remember{mutableStateOf<Company?>(Company.SOLO)};var paid by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Create a quest")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedTextField(name,{name=it.take(60)},label={Text("Title")},singleLine=true);OutlinedTextField(desc,{desc=it.take(300)},label={Text("Description")},minLines=2);OutlinedTextField(minutes,{minutes=it.filter{ch->ch.isDigit()}.take(3)},label={Text("Minutes (1–120)")},singleLine=true)
        Choices("Category",Category.entries,c,{it.label}){c=it};Choices("Location",Place.entries,place,{it.label}){place=it};Choices("Energy",Energy.entries,energy,{it.label}){energy=it};Choices("Company",Company.entries,company,{it.label}){company=it};Row(verticalAlignment=Alignment.CenterVertically){Text("May cost money",modifier=Modifier.weight(1f));Switch(paid,{paid=it})}
    }},confirmButton={TextButton(enabled=name.isNotBlank()&&desc.isNotBlank()&&(minutes.toIntOrNull()?:0) in 1..120,onClick={onSave(Quest(UUID.randomUUID().toString(),c?:Category.RANDOM,name.trim(),desc.trim(),minutes.toInt(),place?:Place.ANY,energy?:Energy.LOW,company?:Company.SOLO,paid,true))}){Text("Save")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
