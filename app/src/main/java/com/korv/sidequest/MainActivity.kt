package com.korv.sidequest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.launch

private val Background = Color(0xFF0B0B0E)
private val Surface = Color(0xFF17171C)
private val Elevated = Color(0xFF222128)
private val Purple = Color(0xFFA78BFA)
private val Primary = Color(0xFF8B5CF6)
private val Muted = Color(0xFFAAA7B5)
private val White = Color(0xFFF3F0F9)
private val Outline = Color(0xFF302D38)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = QuestStore(this)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Purple, onPrimary = Background, secondary = Purple, background = Background, onBackground = White, surface = Surface, onSurface = White, surfaceVariant = Elevated, onSurfaceVariant = Muted, outline = Outline)) { Sidequest(store) } }
    }
}
private enum class Tab(val label: String, val icon: ImageVector) { QUESTS("Play", Icons.Default.AutoAwesome), CATEGORIES("Explore", Icons.Default.GridView), HISTORY("Library", Icons.Default.Bookmarks), PROFILE("Profile", Icons.Default.Person) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sidequest(store: QuestStore) {
    var p by remember { mutableStateOf(store.load()) }
    val quests = remember(p.custom) { store.builtIn + GameModes.bonusQuests + p.custom }
    fun resolve(id: String?): Quest? = quests.find { it.id == id } ?: SmartQuestEngine.resolve(id) ?: ProceduralEngine.resolve(id)
    val initial = remember { resolve(p.activeId) ?: if(p.adventureChoice || (p.mode==PlayMode.ROULETTE && p.displayedId==null)) null else resolve(p.displayedId) ?: GameModes.draw(quests,p.mode,if(p.mode==PlayMode.ADVENTURE) p.filters.copy(category=p.adventureCategory?:p.filters.category) else p.filters,p.seen,p.recent,null,p.ratings) }
    var currentId by remember { mutableStateOf(initial?.id) }
    val current = resolve(currentId)
    val active = resolve(p.activeId)
    LaunchedEffect(Unit) {
        val next = p.copy(activeId=active?.id, displayedId=currentId, seen=p.seen + listOfNotNull(currentId,active?.id))
        p=next; store.save(next)
    }
    var tab by remember { mutableStateOf(Tab.QUESTS) }
    var filterOpen by remember { mutableStateOf(false) }
    var modeOpen by remember { mutableStateOf(false) }
    var customOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var favoriteOnly by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun update(next: Progress) { p = next; store.save(next) }
    fun show(q: Quest?) {
        currentId=q?.id
        update(p.copy(displayedId=q?.id, seen=p.seen + listOfNotNull(q?.id), mode=PlayMode.CLASSIC, adventureStep=1, adventureChoice=false, mysteryRevealed=false))
    }
    fun draw(f: Filters = p.filters, library: List<Quest> = store.builtIn + GameModes.bonusQuests + p.custom, rouletteResult: Boolean = false) {
        val recent=(listOfNotNull(currentId)+p.recent).distinct().take(50)
        val effective=if(p.mode==PlayMode.ADVENTURE) f.copy(category=p.adventureCategory?:f.category) else f
        val q=if((p.mode==PlayMode.ROULETTE && !rouletteResult) || p.adventureChoice) null else GameModes.draw(library,p.mode,effective,p.seen,recent,currentId,p.ratings)
        currentId=q?.id
        update(p.copy(displayedId=q?.id, seen=p.seen + listOfNotNull(q?.id), recent=recent, mysteryRevealed=false))
    }
    fun roll() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        draw()
    }
    fun selectMode(mode:PlayMode) {
        if(p.activeId!=null) return
        if(p.mode==mode){modeOpen=false;return}
        currentId=null
        update(p.copy(mode=mode,filters=Filters(),displayedId=null,adventureStep=1,adventureChoice=false,mysteryRevealed=false,adventureCategory=null))
        draw()
        tab=Tab.QUESTS;modeOpen=false
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    fun applyFilters(f: Filters) { update(p.copy(filters=f,adventureCategory=if(p.activeId==null && f.category!=p.filters.category) null else p.adventureCategory)); if (p.activeId == null) draw(f); tab=Tab.QUESTS; filterOpen=false }
    fun pickCategory(c:Category){
        if(p.activeId==null){currentId=null;update(p.copy(mode=PlayMode.CLASSIC,adventureStep=1,adventureChoice=false,mysteryRevealed=false,adventureCategory=null,displayedId=null));applyFilters(Filters(category=c))}
        else tab=Tab.QUESTS
    }
    fun chooseAdventure(c:Category) {
        if(p.mode!=PlayMode.ADVENTURE || !p.adventureChoice || p.activeId!=null)return
        update(p.copy(adventureChoice=false,adventureCategory=c))
        draw()
    }
    fun finish(q: Quest, completed: Boolean) {
        if (p.activeId != q.id) return
        val reward = if (completed) q.xp else 0
        val advancing=p.mode==PlayMode.ADVENTURE && completed
        val ended=advancing && p.adventureStep==GameModes.adventureLength
        val choosing=advancing && !ended
        val before=p
        val record = Record(q.id,q.title,q.category,if(completed) "Completed" else "Skipped",reward,System.currentTimeMillis(),p.mode,ended)
        update(p.copy(
            xp=p.xp+reward,history=listOf(record)+p.history,recent=(listOf(q.id)+p.recent).distinct().take(50),
            activeId=null,displayedId=null,mysteryRevealed=false,
            adventureStep=if(ended)1 else if(choosing)p.adventureStep+1 else p.adventureStep,
            adventureChoice=choosing,
            adventureCategory=if(advancing)null else p.adventureCategory
        ))
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val unlocked=if(completed)Collectibles.newlyEarned(before,p) else emptyList()
        if(completed) scope.launch {
            snackbars.currentSnackbarData?.dismiss()
            val message=when{unlocked.isNotEmpty()->"Unlocked: "+unlocked.first().name+if(unlocked.size>1)" +${unlocked.size-1} more" else "";ended->"Adventure complete! Three chapters finished.";else->"Quest complete! +$reward XP"}
            snackbars.showSnackbar(message,duration=SnackbarDuration.Short)
        }
        if(choosing){currentId=null;return}
        draw()
    }
    fun toggleFavorite(q: Quest) { update(p.copy(favorites=if(q.id in p.favorites) p.favorites-q.id else p.favorites+q.id)) }
    fun rate(q: Quest, positive: Boolean) {
        val key=ProceduralEngine.preferenceKey(q)
        val score=((p.ratings[key] ?: 0)+if(positive) 1 else -1).coerceIn(-2,2)
        update(p.copy(ratings=p.ratings + (key to score)))
        if(p.activeId==null) draw()
    }
    Scaffold(containerColor=Background, snackbarHost={ SnackbarHost(snackbars) }, bottomBar={
        Surface(color=Background, modifier=Modifier.fillMaxWidth()) {
            Row(Modifier.navigationBarsPadding().padding(horizontal=20.dp,vertical=8.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Surface).border(1.dp,Outline,RoundedCornerShape(28.dp)).padding(5.dp), horizontalArrangement=Arrangement.SpaceEvenly) {
                Tab.entries.forEach { t -> NavItem(t, tab==t, Modifier.weight(1f)) { if(tab!=t) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); tab=t } } }
            }
        }
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal=20.dp,vertical=10.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) { Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF2C2042)),contentAlignment=Alignment.Center) { Icon(Icons.Default.AutoAwesome,null,tint=Purple,modifier=Modifier.size(23.dp)) }; Row { Text("side",fontSize=25.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp); Text("quest.",fontSize=25.sp,fontWeight=FontWeight.Black,color=Purple,letterSpacing=(-1).sp) } }
                Surface(color=Elevated,shape=RoundedCornerShape(18.dp)) { AnimatedContent(targetState=p.xp,transitionSpec={ (fadeIn(tween(160))+slideInVertically(tween(200)){it/2}) togetherWith (fadeOut(tween(100))+slideOutVertically(tween(180)){-it/2}) },label="xp") { xp -> Row(Modifier.padding(horizontal=12.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) { Icon(Icons.Default.Bolt,null,tint=Purple,modifier=Modifier.size(16.dp)); Text("$xp XP",color=Purple,fontWeight=FontWeight.Bold,fontSize=13.sp) } } }
            }
            AnimatedContent(targetState=tab,modifier=Modifier.weight(1f).fillMaxWidth(),transitionSpec={ (fadeIn(tween(200))+slideInVertically(tween(240)){it/16}) togetherWith fadeOut(tween(100)) },label="screen") { screen ->
              Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                when(screen) {
                Tab.QUESTS -> {
                    Row(verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) { Text(if(active!=null) "IN PLAY" else "BOREDOM MODE",color=Purple,fontSize=11.sp,fontWeight=FontWeight.SemiBold,letterSpacing=1.5.sp); Text(if(active!=null) "For the plot." else "Bored yet?",fontSize=34.sp,lineHeight=38.sp,fontWeight=FontWeight.Bold,letterSpacing=(-1.5).sp) }; Surface(onClick={filterOpen=true},shape=RoundedCornerShape(16.dp),color=Elevated,modifier=Modifier.size(50.dp)) { Box(contentAlignment=Alignment.Center) { Icon(Icons.Default.Tune,"Quest filters",tint=Purple) } } }
                    ModeSelector(p.mode,active==null){modeOpen=true}
                    if(p.mode==PlayMode.ADVENTURE) AdventureProgress(p.adventureStep)
                    if (active==null && !p.adventureChoice && p.mode!=PlayMode.ROULETTE) {
                        FlowFilterRow(p.filters) { applyFilters(it) }
                        val effective=GameModes.filters(p.mode,if(p.mode==PlayMode.ADVENTURE) p.filters.copy(category=p.adventureCategory?:p.filters.category) else p.filters)
                        val count=GameModes.count(quests,p.mode,effective)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) { Icon(Icons.Default.AllInclusive,null,tint=Muted,modifier=Modifier.size(16.dp)); Text(when(p.mode){PlayMode.PARTY->"Local play · invite a willing friend";PlayMode.QUICK->"1–5 minutes · $count quests";PlayMode.LAZY->"Indoor · low energy · solo";PlayMode.ADVENTURE->p.adventureCategory?.let{"Chapter choice: ${it.label}"}?:"$count possible quests";else->"$count possible quests"},fontSize=12.sp,color=Muted,modifier=Modifier.weight(1f)); if(p.filters.copy(category=null)!=Filters()) TextButton(onClick={applyFilters(Filters(category=p.filters.category))}) { Text("Clear filters",fontSize=12.sp) } }
                    }
                    if(active==null && p.adventureChoice && p.mode==PlayMode.ADVENTURE){
                        AdventureChoices(p.adventureStep,GameModes.nextAdventureOptions(quests,p.filters,p.history.firstOrNull()?.category),{chooseAdventure(it)},{selectMode(PlayMode.CLASSIC)})
                    }else if(active==null && p.mode==PlayMode.ROULETTE && current==null){
                        val options=remember(quests,p.filters){GameModes.available(quests,PlayMode.ROULETTE,p.filters)}
                        key(options){ RouletteCard(options){c->if(p.mode==PlayMode.ROULETTE && p.activeId==null && c in GameModes.available(quests,PlayMode.ROULETTE,p.filters))draw(p.filters.copy(category=c),rouletteResult=true)} }
                    }else if(active==null && p.mode==PlayMode.MYSTERY && current!=null && !p.mysteryRevealed){
                        MysteryCard({update(p.copy(mysteryRevealed=true))},{roll()})
                    }else{
                    val shown=active ?: current
                    AnimatedContent(targetState=shown,transitionSpec={ (fadeIn(tween(230))+slideInVertically(tween(280)){it/10}+scaleIn(tween(280),initialScale=.97f)) togetherWith (fadeOut(tween(110))+slideOutVertically(tween(170)){-it/12}+scaleOut(tween(170),targetScale=.98f)) },label="quest") { q ->
                        if(q==null) Panel { Text("No matching quests",fontWeight=FontWeight.Bold); Text("Try changing your filters.",color=Muted); TextButton(onClick={applyFilters(Filters())}) { Text("Reset filters") } }
                        else QuestCard(q,q.id in p.favorites,active?.id==q.id,{toggleFavorite(q)},{ if(p.activeId==null && currentId==q.id) update(p.copy(activeId=q.id)) },{finish(q,true)},{finish(q,false)},{if(currentId==q.id && p.activeId==null) roll()},{if(currentId==q.id || p.activeId==q.id) rate(q,it)})
                    }
                    }
                    if(active==null && p.mode==PlayMode.CLASSIC) Surface(onClick={selectMode(PlayMode.ROULETTE)},shape=RoundedCornerShape(22.dp),color=Surface,modifier=Modifier.fillMaxWidth(),border=androidx.compose.foundation.BorderStroke(1.dp,Outline)) { Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) { Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C2042)),contentAlignment=Alignment.Center) { Icon(Icons.Default.Shuffle,null,tint=Purple) }; Column(Modifier.weight(1f)) { Text("Chaos Roulette",fontWeight=FontWeight.SemiBold); Text("Spin for a random category.",color=Muted,fontSize=12.sp) }; Icon(Icons.Default.ArrowForward,null,tint=Muted,modifier=Modifier.size(19.dp)) } }
                }
                Tab.CATEGORIES -> {
                    Heading("Pick your chaos", "Six different ways to kill boredom.")
                    Category.entries.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            pair.forEach { c -> CategoryTile(c,Modifier.weight(1f).fillMaxHeight()) { pickCategory(c) } }
                            if(pair.size==1) Spacer(Modifier.weight(1f))
                        }
                    }
                    OutlinedButton(onClick={customOpen=true},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=RoundedCornerShape(18.dp)) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(8.dp)); Text("Create a quest") }
                    Heading("Your quests", "Personal missions you can draw again later.")
                    if(p.custom.isEmpty()) Text("No custom quests yet.",color=Muted) else p.custom.forEach { q -> Panel { Text(q.title,fontWeight=FontWeight.Bold); Text(q.description,color=Muted); Row { TextButton(onClick={ if(active==null){show(q);tab=Tab.QUESTS} }) { Text("View quest") }; TextButton(onClick={ if(p.activeId!=q.id) { update(p.copy(custom=p.custom.filterNot{it.id==q.id},favorites=p.favorites-q.id)); if(currentId==q.id) draw(library=quests.filterNot{it.id==q.id}) } },enabled=p.activeId!=q.id) { Text("Delete") } } } }
                }
                Tab.HISTORY -> {
                    Heading("Your library", "Keep the good ones.")
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) { LibraryTab("History",!favoriteOnly,Modifier.weight(1f)){favoriteOnly=false}; LibraryTab("Saved",favoriteOnly,Modifier.weight(1f)){favoriteOnly=true} }
                    if(favoriteOnly) {
                        val favorites=p.favorites.mapNotNull { resolve(it) }
                        if(favorites.isEmpty()) EmptyPanel(Icons.Default.FavoriteBorder,"Nothing saved yet","Tap the heart on a quest to keep it here.")
                        favorites.forEach { q -> Panel { Text(q.title,fontWeight=FontWeight.Bold); Text(q.description,color=Muted); if(q.steps.isNotEmpty()) Text(q.steps.joinToString("\n"),color=Muted,fontSize=12.sp); Row { TextButton(onClick={ if(active==null) { show(q);tab=Tab.QUESTS } },enabled=active==null) { Text("Open") }; TextButton(onClick={toggleFavorite(q)}) { Text("Remove") } } } }
                    } else {
                        if(p.history.isEmpty()) EmptyPanel(Icons.Default.History,"Nothing in the log yet","Your completed and skipped quests appear here.")
                        p.history.forEach { r -> Panel { Row(verticalAlignment=Alignment.CenterVertically) { Symbol(r.category.symbol); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(r.title,fontWeight=FontWeight.Bold); Text("${r.status} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(r.at))}",fontSize=12.sp,color=Muted) }; Text(if(r.xp>0) "+${r.xp} XP" else "Skipped",color=if(r.xp>0) Purple else Muted,fontSize=12.sp) } } }
                    }
                }
                Tab.PROFILE -> {
                    PlayerProfile(p){id->if(id==null || id in Collectibles.earned(p))update(p.copy(equippedCollectible=id))}
                    Panel { Text("Offline by design",fontWeight=FontWeight.Bold); Text("${GameModes.totalCount} procedural variations · ${p.seen.size} discovered",color=Purple,fontSize=13.sp); Text("No account, tracking, ads or internet permission. Your progress lives on this device.",color=Muted); Text("Sidequest · v0.1.6",fontSize=12.sp,color=Muted) }
                    OutlinedButton(onClick={confirmReset=true},modifier=Modifier.fillMaxWidth()) { Text("Reset progress") }
                }
            }
                Spacer(Modifier.height(8.dp))
              }
            }
        }
    }
    if(modeOpen) ModeSheet(p.mode,{modeOpen=false},{selectMode(it)})
    if(filterOpen) FilterDialog(p.filters,{filterOpen=false},{applyFilters(it)})
    if(customOpen) CustomDialog({customOpen=false}) { q -> update(p.copy(custom=p.custom+q)); customOpen=false }
    if(confirmReset) AlertDialog(onDismissRequest={confirmReset=false},title={Text("Reset progress?")},text={Text("XP, history, collectibles, equipped title, favorites, preferences, seen quests and the active quest will be cleared. Your custom quests will stay.")},confirmButton={TextButton(onClick={update(Progress(custom=p.custom));currentId=null;draw(Filters());confirmReset=false}){Text("Reset")}},dismissButton={TextButton(onClick={confirmReset=false}){Text("Cancel")}})
}
@Composable private fun NavItem(t:Tab,selected:Boolean,modifier:Modifier,onClick:()->Unit) {
    val fill by animateColorAsState(if(selected) Color(0xFF302448) else Color.Transparent,tween(220),label="nav fill")
    val tint by animateColorAsState(if(selected) Purple else Muted,tween(180),label="nav tint")
    val scale by animateFloatAsState(if(selected) 1.10f else 1f,spring(dampingRatio=.7f,stiffness=450f),label="nav icon")
    Column(modifier.clip(RoundedCornerShape(22.dp)).background(fill).selectable(selected=selected,role=Role.Tab,onClick=onClick).padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Icon(t.icon,t.label,tint=tint,modifier=Modifier.size(22.dp).graphicsLayer { scaleX=scale; scaleY=scale })
        Text(t.label,fontSize=11.sp,color=tint)
    }
}
@Composable private fun Panel(onClick: (() -> Unit)?=null, content: @Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Surface).border(1.dp,Outline,RoundedCornerShape(22.dp)).then(if(onClick!=null)Modifier.clickable(onClick=onClick) else Modifier).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable private fun Heading(title:String,subtitle:String){Column(verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontSize=30.sp,lineHeight=35.sp,letterSpacing=(-.8).sp,fontWeight=FontWeight.Bold);Text(subtitle,color=Muted,fontSize=14.sp)}}
@Composable private fun Symbol(symbol:String){Box(Modifier.size(48.dp).background(Color(0xFF302448),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center){Text(symbol,color=Purple,fontSize=25.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun PurpleButton(label:String,onClick:()->Unit){
    val interaction=remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed) .97f else 1f,spring(dampingRatio=.72f,stiffness=550f),label="button press")
    Button(onClick=onClick,interactionSource=interaction,modifier=Modifier.fillMaxWidth().height(54.dp).graphicsLayer { scaleX=scale;scaleY=scale },shape=RoundedCornerShape(18.dp),colors=ButtonDefaults.buttonColors(containerColor=Primary,contentColor=White)){
        Text(label,fontWeight=FontWeight.Bold,fontSize=15.sp)
    }
}
@Composable private fun LevelCard(p:Progress){Panel { Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("LEVEL ${QuestEngine.level(p.xp)}",color=Purple,fontSize=12.sp,letterSpacing=1.5.sp,fontWeight=FontWeight.Bold);Text(QuestEngine.title(p.xp),fontSize=17.sp,fontWeight=FontWeight.SemiBold)};Text("${p.xp%100}/100",color=Muted,fontSize=12.sp)};val progress by animateFloatAsState(p.xp%100/100f,tween(350),label="level progress");LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth().height(7.dp),color=Purple,trackColor=Elevated) }}
@Composable private fun Stat(label:String,value:String,modifier:Modifier){Column(modifier.background(Surface,RoundedCornerShape(20.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(value,fontSize=30.sp,color=Purple,fontWeight=FontWeight.Bold);Text(label,color=Muted,fontSize=13.sp)}}
private fun categoryIcon(c: Category): ImageVector = when(c) {
    Category.RANDOM -> Icons.Default.Shuffle
    Category.FUN -> Icons.Default.Celebration
    Category.BULLSHIT -> Icons.Default.PsychologyAlt
    Category.ADVENTURE -> Icons.Default.Explore
    Category.GAMES -> Icons.Default.SportsEsports
    Category.CREATIVE -> Icons.Default.Palette
}
@Composable private fun CategoryTile(c:Category,modifier:Modifier,onClick:()->Unit){
    val interaction=remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed) .96f else 1f,spring(dampingRatio=.7f,stiffness=500f),label="tile press")
    Column(modifier.graphicsLayer { scaleX=scale;scaleY=scale }.clip(RoundedCornerShape(24.dp)).background(Surface).border(1.dp,Outline,RoundedCornerShape(24.dp)).clickable(interactionSource=interaction,indication=null,role=Role.Button,onClick=onClick).padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF2C2042)),contentAlignment=Alignment.Center){ Icon(categoryIcon(c),null,tint=Purple,modifier=Modifier.size(25.dp)) }
        Text(c.label,fontSize=16.sp,fontWeight=FontWeight.Bold,lineHeight=20.sp)
        Text(c.description,fontSize=12.sp,lineHeight=17.sp,color=Muted)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Default.ArrowForward,null,tint=Purple,modifier=Modifier.size(17.dp))
    }
}
@Composable private fun LibraryTab(label:String,selected:Boolean,modifier:Modifier,onClick:()->Unit){
    val fill by animateColorAsState(if(selected) Elevated else Color.Transparent,tween(180),label="library tab")
    Box(modifier.clip(RoundedCornerShape(13.dp)).background(fill).selectable(selected=selected,role=Role.Tab,onClick=onClick).heightIn(min=44.dp),contentAlignment=Alignment.Center){Text(label,color=if(selected) White else Muted,fontWeight=FontWeight.Medium)}
}
@Composable private fun EmptyPanel(icon:ImageVector,title:String,description:String){
    Panel { Column(Modifier.fillMaxWidth().padding(vertical=28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){Box(Modifier.size(56.dp).clip(RoundedCornerShape(19.dp)).background(Elevated),contentAlignment=Alignment.Center){Icon(icon,null,tint=Purple,modifier=Modifier.size(28.dp))};Text(title,fontWeight=FontWeight.Bold);Text(description,color=Muted,fontSize=13.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)} }
}
@Composable private fun QuestArt(q:Quest,active:Boolean,onFavorite:()->Unit,favorite:Boolean){
    Box(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(21.dp)).background(Brush.linearGradient(listOf(Color(0xFF342052),Color(0xFF1E192A),Color(0xFF16151D))))){
        Canvas(Modifier.matchParentSize()){
            val center=Offset(size.width*.72f,size.height*.52f)
            for(i in 1..5){drawCircle(Purple.copy(alpha=.09f),radius=size.height*(.20f+i*.17f),center=center,style=Stroke(width=1.dp.toPx()))}
            drawCircle(Purple.copy(alpha=.08f),radius=size.height*.42f,center=center)
            for(i in 0..5){drawCircle(Purple.copy(alpha=.34f),radius=1.6.dp.toPx(),center=Offset(size.width*(.38f+i*.10f),size.height*(if(i%2==0).18f else .82f)))}
        }
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.56f).padding(15.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Text(if(active) "ACTIVE QUEST" else "SIDEQUEST",color=Purple,fontSize=10.sp,fontWeight=FontWeight.SemiBold,letterSpacing=1.4.sp)
            Text(q.category.label,fontSize=17.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text("+${q.xp} XP",fontSize=12.sp,color=Muted)
        }
        Icon(categoryIcon(q.category),null,tint=Color(0xFFD4C2FF),modifier=Modifier.align(Alignment.CenterEnd).padding(end=60.dp).size(47.dp))
        IconButton(onClick=onFavorite,modifier=Modifier.align(Alignment.TopEnd).padding(3.dp)){
            AnimatedContent(targetState=favorite,transitionSpec={ (scaleIn(spring(dampingRatio=.55f,stiffness=500f),initialScale=.65f)+fadeIn(tween(150))) togetherWith (scaleOut(tween(100),targetScale=.7f)+fadeOut(tween(100))) },label="favorite"){ saved -> Icon(if(saved)Icons.Default.Favorite else Icons.Default.FavoriteBorder,if(saved)"Remove favorite" else "Save quest",tint=Purple) }
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun QuestCard(q:Quest,favorite:Boolean,active:Boolean,onFavorite:()->Unit,onAccept:()->Unit,onComplete:()->Unit,onSkip:()->Unit,onReroll:()->Unit,onRate:(Boolean)->Unit){
    val borderColor by animateColorAsState(if(active) Purple.copy(alpha=.65f) else Outline,tween(250),label="quest border")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Surface).border(1.dp,borderColor,RoundedCornerShape(30.dp)).animateContentSize(tween(250)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        QuestArt(q,active,onFavorite,favorite)
        Column(Modifier.fillMaxWidth().padding(horizontal=7.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
            if(q.steps.isNotEmpty()) Text("QUEST CHAIN · ${q.steps.size} STEPS",color=Purple,fontSize=11.sp,fontWeight=FontWeight.SemiBold,letterSpacing=.7.sp)
            Text(q.title,fontSize=27.sp,lineHeight=32.sp,letterSpacing=(-.7).sp,fontWeight=FontWeight.Bold)
            Text(q.description,fontSize=15.sp,lineHeight=23.sp,color=White)
            q.steps.forEachIndexed { index,step -> Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(10.dp)){Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(Elevated),contentAlignment=Alignment.Center){Text("${index+1}",color=Purple,fontSize=12.sp,fontWeight=FontWeight.Bold)}; Text(step,fontSize=14.sp,lineHeight=20.sp,color=White,modifier=Modifier.weight(1f))} }
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Meta(Icons.Default.Schedule,"${q.minutes} min")
                Meta(if(q.place==Place.OUTDOOR) Icons.Default.Explore else Icons.Default.Home,q.place.label)
                Meta(if(q.company==Company.SOLO) Icons.Default.Person else Icons.Default.Groups,q.company.label)
            }
            if(q.paid) Text("May cost money",fontSize=12.sp,color=Muted)
            HorizontalDivider(color=Outline)
            if(active){
                PurpleButton("Complete quest",onComplete)
                TextButton(onClick=onSkip,modifier=Modifier.fillMaxWidth()){Text("Skip quest",color=Muted)}
            }else{
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Box(Modifier.weight(1f)){PurpleButton("Accept quest",onAccept)}
                    Surface(onClick=onReroll,shape=RoundedCornerShape(18.dp),color=Elevated,modifier=Modifier.size(54.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Outline)){Box(contentAlignment=Alignment.Center){Icon(Icons.Default.Casino,"Reroll quest",tint=Purple,modifier=Modifier.size(26.dp))}}
                }
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text("Not your vibe? Reroll anytime.",fontSize=11.sp,color=Muted,modifier=Modifier.weight(1f))
                    IconButton(onClick={onRate(true)}){Icon(Icons.Default.ThumbUp,"More like this",tint=Muted,modifier=Modifier.size(18.dp))}
                    IconButton(onClick={onRate(false)}){Icon(Icons.Default.ThumbDown,"Less like this",tint=Muted,modifier=Modifier.size(18.dp))}
                }
            }
        }
    }
}
@Composable private fun Meta(icon:ImageVector,label:String){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){Icon(icon,null,tint=Muted,modifier=Modifier.size(15.dp));Text(label,color=Muted,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}}
@Composable private fun FlowFilterRow(f:Filters,onChange:(Filters)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        QuestChip("Any",f.category==null){onChange(f.copy(category=null))}
        Category.entries.forEach{c->QuestChip(when(c){Category.RANDOM->"Random";Category.FUN->"Fun";Category.CREATIVE->"Creative";else->c.label},f.category==c){onChange(f.copy(category=if(f.category==c)null else c))}}
    }
}
@Composable private fun QuestChip(label:String,selected:Boolean,onClick:()->Unit){
    val fill by animateColorAsState(if(selected) Color(0xFF34254C) else Surface,tween(180),label="chip")
    val tint by animateColorAsState(if(selected) Purple else Muted,tween(180),label="chip text")
    Box(Modifier.clip(RoundedCornerShape(50)).background(fill).selectable(selected=selected,role=Role.Button,onClick=onClick).heightIn(min=44.dp).padding(horizontal=15.dp,vertical=10.dp),contentAlignment=Alignment.Center){
        Text(label,color=tint,fontSize=13.sp,fontWeight=FontWeight.Medium)
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun <T> Choices(label:String,values:List<T>,selected:T?,display:(T)->String,onSelect:(T?)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text(label,fontWeight=FontWeight.SemiBold,fontSize=14.sp,color=White)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            QuestChip("Any",selected==null){onSelect(null)}
            values.forEach{v->QuestChip(display(v),selected==v){onSelect(v)}}
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun FilterDialog(initial:Filters,onDismiss:()->Unit,onApply:(Filters)->Unit){
    var f by remember { mutableStateOf(initial) }
    val state=rememberModalBottomSheetState(skipPartiallyExpanded=true)
    ModalBottomSheet(onDismissRequest=onDismiss,sheetState=state,containerColor=Surface,contentColor=White,shape=RoundedCornerShape(topStart=30.dp,topEnd=30.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Text("Make it your vibe",fontSize=24.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.5).sp);Text("Narrow down your next quest.",fontSize=13.sp,color=Muted)}
                TextButton(onClick={f=Filters(category=f.category)}){Text("Reset")}
            }
            HorizontalDivider(color=Outline)
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(18.dp)){
                Choices("Mood",Mood.entries,f.mood,{it.label}){f=f.copy(mood=it)}
                Choices("Time available",listOf(5,10,15,30,60),f.maxMinutes,{"$it min"}){f=f.copy(maxMinutes=it)}
                Choices("Location",listOf(Place.INDOOR,Place.OUTDOOR),f.place,{it.label}){f=f.copy(place=it)}
                Choices("Energy",Energy.entries,f.energy,{it.label}){f=f.copy(energy=it)}
                Choices("Company",Company.entries,f.company,{it.label}){f=f.copy(company=it)}
                HorizontalDivider(color=Outline)
                Choices("Quest format",Format.entries,f.format,{it.label}){f=f.copy(format=it,supplies=if(it==Format.CLASSIC)null else f.supplies)}
                Choices("Available supplies",Supplies.entries,f.supplies,{it.label}){f=f.copy(supplies=it,format=if(it!=null&&f.format==Format.CLASSIC)null else f.format)}
                Row(verticalAlignment=Alignment.CenterVertically){Text("Free quests only",modifier=Modifier.weight(1f),fontWeight=FontWeight.Medium);Switch(f.freeOnly,{f=f.copy(freeOnly=it)})}
                Spacer(Modifier.height(8.dp))
            }
            PurpleButton("Apply filters"){onApply(f)}
        }
    }
}
@Composable private fun CustomDialog(onDismiss:()->Unit,onSave:(Quest)->Unit){
    var name by remember{mutableStateOf("")};var desc by remember{mutableStateOf("")};var minutes by remember{mutableStateOf("5")};var c by remember{mutableStateOf<Category?>(Category.RANDOM)};var place by remember{mutableStateOf<Place?>(Place.INDOOR)};var energy by remember{mutableStateOf<Energy?>(Energy.LOW)};var company by remember{mutableStateOf<Company?>(Company.SOLO)};var paid by remember{mutableStateOf(false)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Create a quest")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        OutlinedTextField(name,{name=it.take(60)},label={Text("Title")},singleLine=true);OutlinedTextField(desc,{desc=it.take(300)},label={Text("Description")},minLines=2);OutlinedTextField(minutes,{minutes=it.filter{ch->ch.isDigit()}.take(3)},label={Text("Minutes (1–120)")},singleLine=true)
        Choices("Category",Category.entries,c,{it.label}){c=it};Choices("Location",Place.entries,place,{it.label}){place=it};Choices("Energy",Energy.entries,energy,{it.label}){energy=it};Choices("Company",Company.entries,company,{it.label}){company=it};Row(verticalAlignment=Alignment.CenterVertically){Text("May cost money",modifier=Modifier.weight(1f));Switch(paid,{paid=it})}
    }},confirmButton={TextButton(enabled=name.isNotBlank()&&desc.isNotBlank()&&(minutes.toIntOrNull()?:0) in 1..120,onClick={onSave(Quest(UUID.randomUUID().toString(),c?:Category.RANDOM,name.trim(),desc.trim(),minutes.toInt(),place?:Place.ANY,energy?:Energy.LOW,company?:Company.SOLO,paid,true))}){Text("Save")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}
