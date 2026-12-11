package com.korv.sidequest

import android.Manifest
import android.os.Build
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

internal object NativeFeedback {
    fun sound(c:android.content.Context,complete:Boolean){
        if(!NativePrefs(c).sounds)return
        runCatching{
            val tone=ToneGenerator(AudioManager.STREAM_MUSIC,25)
            tone.startTone(if(complete)ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,100)
            Handler(Looper.getMainLooper()).postDelayed({tone.release()},250)
        }
    }
}

@Composable internal fun AndroidSettings(p:Progress,dynamic:Boolean,onDynamic:(Boolean)->Unit){
    val c=LocalContext.current
    val prefs=remember(c){NativePrefs(c)}
    var notifications by remember{mutableStateOf(prefs.notifications)}
    var haptics by remember{mutableStateOf(prefs.haptics)}
    var sounds by remember{mutableStateOf(prefs.sounds)}
    var explorer by remember{mutableStateOf(LauncherIcons.current(c))}
    var status by remember{mutableStateOf<String?>(null)}
    fun notifyEnabled(v:Boolean){notifications=v;prefs.notifications=v;NativeSurfaces.notice(c)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        notifyEnabled(granted)
        if(!granted)status="Notification permission declined."
    }
    Surface(shape=SidequestDesign.card,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(SidequestDesign.cardPadding),verticalArrangement=Arrangement.spacedBy(SidequestDesign.space)){
            Text("Android integrations",fontSize=19.sp,fontWeight=FontWeight.Bold)
            SettingSwitch("Active quest notification","Private progress notification; no reminders or background tracking.",notifications){
                if(it&&Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(c,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else notifyEnabled(it)
            }
            SettingSwitch("Haptic feedback","Follow system vibration preferences.",haptics){haptics=it;prefs.haptics=it}
            SettingSwitch("Quest sounds","Short optional acceptance and completion sounds.",sounds){sounds=it;prefs.sounds=it}
            if(Build.VERSION.SDK_INT>=31)SettingSwitch("Material You","Use the system palette for Material controls.",dynamic,onDynamic)
            HorizontalDivider()
            Text("Launcher icon",fontWeight=FontWeight.SemiBold)
            Text("Explorer icon unlocks with your first outdoor explorer collectible. Launcher changes may briefly refresh the home screen.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=!explorer,onClick={runCatching{LauncherIcons.set(c,false)}.onSuccess{explorer=false}.onFailure{status="Couldn't change the icon."}},label={Text("Original")})
                FilterChip(selected=explorer,onClick={runCatching{LauncherIcons.set(c,true)}.onSuccess{explorer=true}.onFailure{status="Couldn't change the icon."}},enabled="fieldkit" in Collectibles.earned(p),label={Text("Explorer")})
            }
            HorizontalDivider()
            Text("Quick access",fontWeight=FontWeight.SemiBold)
            Text("Long-press the launcher icon for shortcuts. Add widgets from your launcher, or edit Quick Settings and add Quick quest.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick={status=if(NativeActions.plan(c))null else "No calendar app available."},modifier=Modifier.fillMaxWidth()){Text("Plan an adventure in Calendar")}
            status?.let{Text(it,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        }
    }
}
@Composable private fun SettingSwitch(title:String,detail:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.Medium);Text(detail,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        Switch(checked,onChange)
    }
}
