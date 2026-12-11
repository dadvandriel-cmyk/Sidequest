package com.korv.sidequest

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.util.concurrent.Executors
import java.io.ByteArrayOutputStream

// One process-local worker orders database loads, saves and close operations.
// Pending saves are not cancelled simply because the Activity finishes.
private object ProgressIo {
    val dispatcher=Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    val scope=CoroutineScope(SupervisorJob()+dispatcher)
}
/** UI state survives Activity recreation. All disk writes are ordered on one IO worker. */
internal class SidequestViewModel(application:Application):AndroidViewModel(application){
    private val store=QuestStore(application)
    val progress=mutableStateOf(Progress())
    var builtIn by mutableStateOf<List<Quest>>(emptyList());private set
    var ready by mutableStateOf(false);private set
    var generating by mutableStateOf(false);private set
    var busy by mutableStateOf(false);private set
    var message by mutableStateOf<String?>(null);private set
    var loadError by mutableStateOf(false);private set
    var saveError by mutableStateOf(false);private set
    var recovered by mutableStateOf(0);private set
    var nativeAction by mutableStateOf<String?>(null);private set
    fun offerAction(action:String?){if(NativeActions.valid(action))nativeAction=action}
    fun consumeAction(){nativeAction=null}
    private var drawJob:Job?=null
    private var generation=0L
    private var loadJob:Job?=null
    private fun enqueue(next:Progress,result:CompletableDeferred<Boolean>?=null){
        ProgressIo.scope.launch{
            val ok=try{store.save(next);true}catch(e:Exception){false}
            if(ok)runCatching{NativeSurfaces.publish(getApplication<Application>(),next,resolve(next.activeId,store.builtIn+GameModes.bonusQuests+next.custom))}
            result?.complete(ok)
            viewModelScope.launch{saveError=!ok}
        }
    }
    init{load()}
    fun load(){
        if(loadJob?.isActive==true)return
        loadError=false
        loadJob=viewModelScope.launch{
            try{
                val (catalog,loaded)=withContext(ProgressIo.dispatcher){store.builtIn to store.load()}
                builtIn=catalog;recovered=loaded.recoveredEntries
                val p=loaded.progress
                val library=catalog+GameModes.bonusQuests+p.custom
                val active=resolve(p.activeId,library)
                val displayed=active ?: resolve(p.displayedId,library)
                progress.value=p.copy(activeId=active?.id,displayedId=displayed?.id,seen=p.seen+listOfNotNull(displayed?.id),checkedSteps=p.checkedSteps.filter{active!=null && it in active.steps.indices}.toSet())
                ready=true
                update(progress.value)
                if(displayed==null && !p.adventureChoice && p.campaignChoiceFrom==null && p.mode!=PlayMode.ROULETTE)draw()
            }catch(e:CancellationException){throw e}
            catch(e:Exception){loadError=true;ready=false}
        }
    }
    fun update(next:Progress){
        if(!ready||busy)return
        progress.value=next
        enqueue(next)
    }
    fun retrySave(){if(ready&&!busy)enqueue(progress.value)}
    fun cancelDraw(){generation++;drawJob?.cancel();drawJob=null;generating=false}
    fun draw(f:Filters=progress.value.filters,library:List<Quest> = builtIn+GameModes.bonusQuests+progress.value.custom,rouletteResult:Boolean=false){
        if(!ready||busy)return
        cancelDraw()
        val p=progress.value
        if(p.activeId!=null||p.campaignChoiceFrom!=null)return
        val recent=(listOfNotNull(p.displayedId)+p.recent).distinct().take(50)
        val effective=if(p.mode==PlayMode.ADVENTURE)f.copy(category=p.adventureCategory?:f.category)else f
        if((p.mode==PlayMode.ROULETTE&&!rouletteResult)||p.adventureChoice){
            update(p.copy(displayedId=null,recent=recent,mysteryRevealed=false));return
        }
        val ticket=generation
        generating=true
        drawJob=viewModelScope.launch{
            try{
                val q=withContext(Dispatchers.Default){GameModes.draw(library,p.mode,effective,p.seen,recent,p.displayedId,p.ratings)}
                if(ticket==generation && progress.value.activeId==null){
                    val latest=progress.value
                    update(latest.copy(displayedId=q?.id,seen=latest.seen+listOfNotNull(q?.id),recent=recent,mysteryRevealed=false))
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){if(ticket==generation)message="Couldn't generate a quest. Try again."}
            finally{if(ticket==generation)generating=false}
        }
    }
    fun resolve(id:String?,library:List<Quest> = builtIn+GameModes.bonusQuests+progress.value.custom):Quest? =
        library.find{it.id==id}?:Campaigns.resolve(id)?:NearbyActivities.resolve(id)?:ExpeditionEngine.resolve(id)?:SmartQuestEngine.resolve(id)?:ProceduralEngine.resolve(id)
    fun accept(id:String){val p=progress.value;if(!busy&&!generating&&p.activeId==null&&p.displayedId==id&&resolve(id)!=null&&(p.mode!=PlayMode.MYSTERY||p.mysteryRevealed))update(p.copy(activeId=id,checkedSteps=emptySet()))}
    fun toggleStep(id:String,index:Int){
        val p=progress.value
        val q=resolve(id)
        if(busy||p.activeId!=id||q==null||index !in q.steps.indices)return
        update(p.copy(checkedSteps=if(index in p.checkedSteps)p.checkedSteps-index else p.checkedSteps+index))
    }
    fun clearMessage(){message=null}
    fun exportTo(uri:Uri){
        if(!ready||busy)return
        val redraw=generating
        cancelDraw()
        val snapshot=progress.value
        viewModelScope.launch{
            busy=true
            try{
                withContext(Dispatchers.IO){
                    getApplication<Application>().contentResolver.openOutputStream(uri,"wt")?.use{it.write(ProgressCodec.encode(snapshot).toByteArray(Charsets.UTF_8))}?:error("Unable to open destination")
                }
                message="Backup exported. Keep this file private."
            }catch(e:CancellationException){throw e}catch(e:Exception){message="Backup export failed."}finally{busy=false;if(redraw)draw()}
        }
    }
    fun importFrom(uri:Uri){
        if(!ready||busy)return
        val wasGenerating=generating
        cancelDraw()
        viewModelScope.launch{
            busy=true
            try{
                val decoded=withContext(Dispatchers.IO){
                    val bytes=getApplication<Application>().contentResolver.openInputStream(uri)?.use{input->
                        val buffer=ByteArray(8192);val output=ByteArrayOutputStream()
                        while(true){val n=input.read(buffer);if(n<0)break;if(output.size()+n>16*1024*1024)error("Backup too large");output.write(buffer,0,n)}
                        output.toByteArray()
                    }?:error("Unable to open backup")
                    val raw=bytes.toString(Charsets.UTF_8)
                    ProgressCodec.decodeBackup(raw)
                }
                val library=builtIn+GameModes.bonusQuests+decoded.custom
                val active=resolve(decoded.activeId,library)
                val shown=active?:resolve(decoded.displayedId,library)
                val next=decoded.copy(activeId=active?.id,displayedId=shown?.id,checkedSteps=decoded.checkedSteps.filter{active!=null && it in active.steps.indices}.toSet())
                val done=CompletableDeferred<Boolean>()
                enqueue(next,done)
                check(done.await())
                progress.value=next
                recovered=0
                message="Backup restored."
                busy=false
                if(shown==null && !next.adventureChoice && next.campaignChoiceFrom==null && next.mode!=PlayMode.ROULETTE)draw()
            }catch(e:CancellationException){throw e}catch(e:Exception){message="Couldn't import this backup. Your current progress was kept.";busy=false;if(wasGenerating)draw()}finally{busy=false}
        }
    }
    override fun onCleared(){ProgressIo.scope.launch{store.close()};super.onCleared()}
}
