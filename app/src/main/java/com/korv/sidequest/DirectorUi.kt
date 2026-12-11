package com.korv.sidequest

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

@Composable internal fun DirectorPanel(progress:Progress,library:List<Quest>,enabled:Boolean,onQuest:(Quest)->Unit){
    var expanded by rememberSaveable{mutableStateOf(false)}
    var place by rememberSaveable{mutableStateOf(Place.INDOOR)}
    var minutes by rememberSaveable{mutableIntStateOf(15)}
    var company by rememberSaveable{mutableStateOf(Company.SOLO)}
    var style by rememberSaveable{mutableStateOf(AdventureStyle.MIXED)}
    var supplies by rememberSaveable{mutableStateOf(Supplies.NONE)}
    var board by remember{mutableStateOf<List<Quest>?>(null)}
    var loading by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var request by remember{mutableIntStateOf(0)}
    val settings=DirectorRequest(place,minutes,company,style,supplies)
    LaunchedEffect(settings){board=null;loading=false;failed=false}
    LaunchedEffect(request,settings){
        if(request==0)return@LaunchedEffect
        val snapshot=progress
        loading=true;failed=false
        try{
            board=withContext(Dispatchers.Default){AdventureDirector.board(settings,library,snapshot.seen,snapshot.recent,snapshot.ratings)}
        }catch(e:CancellationException){throw e}catch(e:Exception){failed=true}finally{loading=false}
    }
    Surface(shape=SidequestDesign.card,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(SidequestDesign.cardPadding),verticalArrangement=Arrangement.spacedBy(SidequestDesign.space)){
            Text("Adventure Director",fontWeight=FontWeight.Bold,fontSize=20.sp)
            Text("Pick your vibe. Get a board of possible missions, not a random obligation.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            if(!expanded)Button(onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text("Open quest board")}
            else{
                DirectorChoices("Where",listOf(Place.INDOOR,Place.OUTDOOR),place,{it.label}){place=it}
                if(place==Place.OUTDOOR)Text("Choose outside only with permission, familiar permitted areas and safe conditions.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                DirectorChoices("Time available",listOf(5,15,30,60),minutes,{"$it min"}){minutes=it}
                DirectorChoices("Company",Company.entries,company,{it.label}){company=it}
                DirectorChoices("Activity",AdventureStyle.entries,style,{it.label}){style=it}
                DirectorChoices("Supplies",Supplies.entries,supplies,{it.label}){supplies=it}
                Text("Free missions only · no purchases or travel required",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick={request++},enabled=enabled&&!loading,modifier=Modifier.fillMaxWidth()){Text(if(board==null)"Generate quest board" else "Refresh quest board")}
                if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(failed)Text("Couldn't generate suggestions. Try again.")
                board?.let{qs->
                    if(qs.isEmpty())Text("No matching missions. Try changing your preferences.")
                    qs.forEach{q->
                        HorizontalDivider()
                        Text(q.title,fontWeight=FontWeight.SemiBold)
                        Text("${q.minutes} min · ${q.place.label} · ${q.company.label}",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(q.description,fontSize=13.sp)
                        OutlinedButton(onClick={onQuest(q)},enabled=enabled,modifier=Modifier.fillMaxWidth()){Text("Preview mission")}
                    }
                }
                if(minutes>=15&&company==Company.SOLO&&style in listOf(AdventureStyle.MIXED,AdventureStyle.EXPLORATION)){
                    HorizontalDivider()
                    Text("Branching campaigns",fontWeight=FontWeight.Bold)
                    Text("Three stages, decisions that change the ending. Preview each objective before accepting.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Campaigns.starts(place).forEach{q->
                        val title=Campaigns.campaign(q.id.split(':')[1])?.title?:q.title
                        OutlinedButton(onClick={onQuest(q)},enabled=enabled,modifier=Modifier.fillMaxWidth()){Text(title)}
                    }
                }
                TextButton(onClick={expanded=false}){Text("Close quest board")}
            }
        }
    }
}
@Composable private fun <T> DirectorChoices(label:String,values:List<T>,selected:T,display:(T)->String,choose:(T)->Unit){
    Text(label,fontWeight=FontWeight.Medium,fontSize=13.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        values.forEach{v->FilterChip(selected=v==selected,onClick={choose(v)},label={Text(display(v))})}
    }
}
@Composable internal fun CampaignChoicePanel(from:String,onChoose:(Quest)->Unit,onExit:()->Unit){
    val title=Campaigns.campaign(from.split(':').getOrNull(1))?.title?:"Campaign"
    Surface(shape=SidequestDesign.card,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(SidequestDesign.cardPadding),verticalArrangement=Arrangement.spacedBy(SidequestDesign.space)){
            Text(title,fontWeight=FontWeight.Bold,fontSize=20.sp)
            Text("Choose your next chapter",fontWeight=FontWeight.SemiBold)
            Campaigns.next(from).forEach{q->
                Text(q.title,fontWeight=FontWeight.Medium)
                Text(q.description,fontSize=13.sp)
                Button(onClick={onChoose(q)},modifier=Modifier.fillMaxWidth()){Text("Choose this path")}
            }
            TextButton(onClick=onExit){Text("End campaign")}
        }
    }
}
