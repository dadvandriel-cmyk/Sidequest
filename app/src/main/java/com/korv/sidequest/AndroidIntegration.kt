package com.korv.sidequest

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.provider.CalendarContract
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

internal object NativeActions {
    const val QUICK="com.korv.sidequest.QUICK"
    const val EXPLORE="com.korv.sidequest.EXPLORE"
    const val ACTIVE="com.korv.sidequest.ACTIVE"
    const val PROFILE="com.korv.sidequest.PROFILE"
    const val WIDGET_PLAY="com.korv.sidequest.WIDGET_PLAY"
    const val WIDGET_SHUFFLE="com.korv.sidequest.WIDGET_SHUFFLE"
    fun valid(action:String?)=action in listOf(QUICK,EXPLORE,ACTIVE,PROFILE,WIDGET_PLAY)
    fun intent(context:Context,action:String)=Intent(context,MainActivity::class.java).setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    fun pending(context:Context,action:String,request:Int)=PendingIntent.getActivity(context,request,intent(context,action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun shareText(q:Quest)=buildString{
        append("Sidequest — ").append(q.title).append("\n").append(q.description)
        if(q.steps.isNotEmpty())q.steps.forEachIndexed{i,s->append("\n").append(i+1).append(". ").append(s)}
    }
    fun share(context:Context,text:String){
        runCatching{context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Share Sidequest"))}.onFailure{android.widget.Toast.makeText(context,"Sharing unavailable.",android.widget.Toast.LENGTH_SHORT).show()}
    }
    fun plan(context:Context):Boolean=runCatching{
        val begin=System.currentTimeMillis()+3600000
        context.startActivity(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE,"Sidequest adventure")
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME,begin+1800000))
        true
    }.getOrDefault(false)
}
internal class NativePrefs(context:Context){
    private val p=context.applicationContext.getSharedPreferences("sidequest-native",Context.MODE_PRIVATE)
    var notifications:Boolean get()=p.getBoolean("notifications",false);set(v){p.edit().putBoolean("notifications",v).apply()}
    var dynamic:Boolean get()=p.getBoolean("dynamic",false);set(v){p.edit().putBoolean("dynamic",v).apply()}
    var haptics:Boolean get()=p.getBoolean("haptics",true);set(v){p.edit().putBoolean("haptics",v).apply()}
    var sounds:Boolean get()=p.getBoolean("sounds",false);set(v){p.edit().putBoolean("sounds",v).apply()}
}
internal data class NativeSnapshot(val active:Boolean,val done:Int,val total:Int,val level:Int,val xp:Int,val collectibles:Int)
internal object NativeSurfaces{
    private const val CHANNEL="active_quest"
    private const val NOTICE=610
    private fun prefs(c:Context)=c.getSharedPreferences("sidequest-widget",Context.MODE_PRIVATE)
    fun choosePreview(previous:String?,random:kotlin.random.Random=kotlin.random.Random.Default):Quest? =
        ExpeditionEngine.draw(Filters(place=Place.INDOOR,maxMinutes=5,company=Company.SOLO,format=Format.SINGLE,supplies=Supplies.NONE),emptySet(),listOfNotNull(previous),previous,emptyMap(),random)
    fun preview(c:Context):Quest?=ExpeditionEngine.resolve(prefs(c).getString("quickPreview",null))?.takeIf{it.place==Place.INDOOR&&it.minutes<=5&&it.company==Company.SOLO&&it.steps.isEmpty()}
    fun shuffle(c:Context){
        val previous=preview(c)?.id
        val q=choosePreview(previous)?:return
        prefs(c).edit().putString("quickPreview",q.id).apply()
        val manager=AppWidgetManager.getInstance(c)
        val ids=manager.getAppWidgetIds(ComponentName(c,QuickQuestWidget::class.java))
        if(ids.isNotEmpty())manager.updateAppWidget(ids,views(c,QuickQuestWidget::class.java,read(c)))
    }
    fun read(c:Context):NativeSnapshot{
        val p=prefs(c)
        return NativeSnapshot(p.getBoolean("active",false),p.getInt("done",0),p.getInt("total",0),p.getInt("level",1),p.getInt("xp",0),p.getInt("collectibles",0))
    }
    fun snapshot(p:Progress,quest:Quest?):NativeSnapshot{
        val total=quest?.steps?.size?:0
        return NativeSnapshot(quest!=null,p.checkedSteps.count{it in 0 until total},total,QuestEngine.level(p.xp),p.xp,Collectibles.earned(p).size)
    }
    fun publish(c:Context,p:Progress,quest:Quest?){
        val s=snapshot(p,quest)
        if(s==read(c)){notice(c,s);return}
        prefs(c).edit().putBoolean("active",s.active).putInt("done",s.done).putInt("total",s.total).putInt("level",s.level).putInt("xp",s.xp).putInt("collectibles",s.collectibles).apply()
        refresh(c,s)
    }
    fun refresh(c:Context,s:NativeSnapshot=read(c)){
        val wm=AppWidgetManager.getInstance(c)
        listOf(QuickQuestWidget::class.java,ActiveQuestWidget::class.java,PlayerWidget::class.java).forEach{clazz->
            val ids=wm.getAppWidgetIds(ComponentName(c,clazz))
            if(ids.isNotEmpty())wm.updateAppWidget(ids,views(c,clazz,s))
        }
        notice(c,s)
    }
    fun views(c:Context,clazz:Class<*>,s:NativeSnapshot):RemoteViews{
        val v=RemoteViews(c.packageName,R.layout.sidequest_widget)
        val (title,subtitle,action)=when(clazz){
            ActiveQuestWidget::class.java->Triple(if(s.active)"Adventure active" else "No active quest",if(s.active && s.total>0)"${s.done}/${s.total} objectives" else if(s.active)"Open your mission" else "Find something fun",NativeActions.ACTIVE)
            PlayerWidget::class.java->Triple("Level ${s.level}","${s.xp} XP · ${s.collectibles} collectibles",NativeActions.PROFILE)
            else->if(s.active)Triple("Adventure active","Resume your quest",NativeActions.ACTIVE)else preview(c)?.let{Triple(it.title,"${it.minutes} min · indoor quest",NativeActions.WIDGET_PLAY)}?:Triple("Bored?","Tap for a quick quest",NativeActions.QUICK)
        }
        v.setTextViewText(R.id.widget_title,title);v.setTextViewText(R.id.widget_subtitle,subtitle)
        v.setOnClickPendingIntent(R.id.widget_root,NativeActions.pending(c,action,action.hashCode()))
        v.setTextViewText(R.id.widget_primary,if(clazz==PlayerWidget::class.java)"Profile" else if(s.active)"Resume" else "Open")
        v.setOnClickPendingIntent(R.id.widget_primary,NativeActions.pending(c,action,action.hashCode()))
        if(clazz==QuickQuestWidget::class.java&&!s.active){
            v.setTextViewText(R.id.widget_secondary,"Shuffle")
            val shuffle=PendingIntent.getBroadcast(c,741,Intent(c,QuickQuestWidget::class.java).setAction(NativeActions.WIDGET_SHUFFLE),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.widget_secondary,shuffle)
        }else{
            v.setTextViewText(R.id.widget_secondary,"Explore")
            v.setOnClickPendingIntent(R.id.widget_secondary,NativeActions.pending(c,NativeActions.EXPLORE,742))
        }
        return v
    }
    fun notice(c:Context,s:NativeSnapshot=read(c)){
        val manager=c.getSystemService(NotificationManager::class.java)
        if(!NativePrefs(c).notifications||!s.active||(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)){
            manager.cancel(NOTICE);return
        }
        manager.createNotificationChannel(NotificationChannel(CHANNEL,"Active adventure",NotificationManager.IMPORTANCE_LOW).apply{description="Optional, private active quest progress";setShowBadge(false);lockscreenVisibility=Notification.VISIBILITY_SECRET})
        val detail=if(s.total>0)"${s.done} of ${s.total} objectives" else "Tap to view your active mission."
        val n=Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle("Sidequest adventure").setContentText(detail)
            .setContentIntent(NativeActions.pending(c,NativeActions.ACTIVE,610)).setOnlyAlertOnce(true).setOngoing(true).setVisibility(Notification.VISIBILITY_SECRET).setShowWhen(false).build()
        runCatching{manager.notify(NOTICE,n)}
    }
}
open class SidequestWidget:AppWidgetProvider(){
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){
        val s=NativeSurfaces.read(context)
        ids.forEach{manager.updateAppWidget(it,NativeSurfaces.views(context,javaClass,s))}
    }
}
class QuickQuestWidget:SidequestWidget(){
    override fun onReceive(context:Context,intent:Intent){
        super.onReceive(context,intent)
        if(intent.action==NativeActions.WIDGET_SHUFFLE&&!NativeSurfaces.read(context).active)runCatching{NativeSurfaces.shuffle(context)}
    }
}
class ActiveQuestWidget:SidequestWidget()
class PlayerWidget:SidequestWidget()
class QuickQuestTile:TileService(){
    override fun onStartListening(){super.onStartListening();qsTile?.apply{label="Quick quest";state=Tile.STATE_INACTIVE;updateTile()}}
    override fun onClick(){
        super.onClick()
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(NativeActions.pending(this,NativeActions.QUICK,740))
        else startActivityAndCollapse(NativeActions.intent(this,NativeActions.QUICK))
    }
}
internal object LauncherIcons{
    private val names=listOf("DefaultLauncher","ExplorerLauncher")
    fun current(c:Context):Boolean=c.packageManager.getComponentEnabledSetting(ComponentName(c,c.packageName+".ExplorerLauncher"))==PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    fun set(c:Context,explorer:Boolean){
        val pm=c.packageManager;val wanted=if(explorer)names[1]else names[0]
        pm.setComponentEnabledSetting(ComponentName(c,c.packageName+"."+wanted),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP)
        names.filter{it!=wanted}.forEach{pm.setComponentEnabledSetting(ComponentName(c,c.packageName+"."+it),PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP)}
    }
}
