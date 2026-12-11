package com.korv.sidequest

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable internal fun NearbyAdventures(canStart:Boolean,preferred:Place?,onQuest:(Quest)->Unit){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var results by remember{mutableStateOf<List<NearbyPlace>>(emptyList())}
    var expanded by remember{mutableStateOf(false)}
    var loading by remember{mutableStateOf(false)}
    var searched by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf<String?>(null)}
    var kind by remember{mutableStateOf<NearbyKind?>(null)}
    var freeOnly by remember{mutableStateOf(false)}
    var limit by remember{mutableIntStateOf(8)}
    var job by remember{mutableStateOf<Job?>(null)}
    var lastRequest by remember{mutableLongStateOf(-60000L)}
    fun clear(){job?.cancel();job=null;results=emptyList();loading=false;searched=false;message=null;expanded=false}
    fun search(){
        if(loading)return
        val now=android.os.SystemClock.elapsedRealtime()
        if(now-lastRequest<60000L){message="Please wait a minute before searching again.";return}
        if(!NearbyService.permitted(context)){message="Location access was not granted. Offline quests still work.";return}
        lastRequest=now;loading=true;message=null;searched=false;results=emptyList()
        job=scope.launch{
            try{
                val area=NearbyService.approximateArea(context)
                if(area==null){message="Couldn't get an approximate location. Check location settings or use offline quests.";return@launch}
                results=NearbyService.find(area);searched=true
            }catch(e:CancellationException){throw e}
            catch(e:Exception){message="Nearby places are unavailable right now. Try again later or play offline."}
            finally{loading=false}
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(granted&&expanded)search()else if(expanded)message="Location permission declined. You can still play offline."
    }
    // Cancel search when leaving this screen or backgrounding the activity.
    DisposableEffect(context){
        val lifecycle=(context as? androidx.lifecycle.LifecycleOwner)?.lifecycle
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)clear()}
        lifecycle?.addObserver(observer)
        onDispose{lifecycle?.removeObserver(observer);job?.cancel()}
    }
    Surface(shape=SidequestDesign.card,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(SidequestDesign.cardPadding),verticalArrangement=Arrangement.spacedBy(SidequestDesign.space)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Icon(Icons.Default.LocationOn,null,tint=MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)){Text("Nearby adventures",fontWeight=FontWeight.Bold,fontSize=20.sp);Text("Discover public places and activity ideas",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            }
            if(!expanded){
                Text("Optional online discovery. No exact GPS, background tracking or saved location.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text("Explore nearby")}
            }else{
                Text("Searching sends a broad approximate area and your connection IP to the OpenStreetMap data provider (Private.coffee). Sidequest does not save your location or place names. Check that places are familiar, permitted, open and suitable before visiting.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Button(onClick={if(NearbyService.permitted(context))search()else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)},enabled=!loading,modifier=Modifier.weight(1f)){
                        Icon(Icons.Default.Refresh,null,modifier=Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(if(searched)"Refresh" else "Find places")
                    }
                    TextButton(onClick={clear()}){Text("Close")}
                }
                if(loading){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp);Text("Looking for public places…")}}
                message?.let{Text(it,fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                if(searched&&results.isEmpty())Text("No matching places in the search area. Try offline exploration instead.",fontSize=13.sp)
                if(results.isNotEmpty()){
                    Text("Places in your approximate area · not distance-ranked",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        FilterChip(selected=kind==null,onClick={kind=null},label={Text("All")})
                        NearbyKind.entries.forEach{k->FilterChip(selected=kind==k,onClick={kind=k},label={Text(k.label)})}
                    }
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Explicitly free in map data",modifier=Modifier.weight(1f),fontSize=12.sp);Switch(freeOnly,{freeOnly=it;limit=8})}
                    Text("Recommended by your indoor/outdoor preference and available map access tags; not distance-ranked.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    val shown=NearbyActivities.ranked(results.filter{kind==null||it.kind==kind},preferred,freeOnly)
                    if(shown.isEmpty())Text("No places of this type found.",fontSize=12.sp)
                    shown.take(limit).forEach{place->
                        HorizontalDivider()
                        Text(place.name,fontWeight=FontWeight.SemiBold)
                        Text(place.kind.label+if(place.knownFree)" · tagged free; verify access and hours" else " · verify access, hours and fees",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick={onQuest(NearbyActivities.quest(place.kind))},enabled=canStart,modifier=Modifier.fillMaxWidth()){
                            Icon(Icons.Default.Explore,null,modifier=Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Generate activity")
                        }
                    }
                    if(shown.size>limit)TextButton(onClick={limit+=8}){Text("Show more (${shown.size-limit})")}
                    Text("© OpenStreetMap contributors (ODbL) · openstreetmap.org/copyright",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
