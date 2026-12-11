package com.korv.sidequest

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.random.Random

private val modeSurface=Color(0xFF17171C)
private val modeElevated=Color(0xFF24212C)
private val modeOutline=Color(0xFF302D38)
private val modeAccent=Color(0xFFA78BFA)
private val modeMuted=Color(0xFFAAA7B5)
private val modeWhite=Color(0xFFF3F0F9)

private fun modeIcon(mode:PlayMode):ImageVector=when(mode){
    PlayMode.CLASSIC->Icons.Default.AutoAwesome
    PlayMode.QUICK->Icons.Default.Bolt
    PlayMode.ROULETTE->Icons.Default.Casino
    PlayMode.MYSTERY->Icons.Default.CardGiftcard
    PlayMode.ADVENTURE->Icons.Default.Explore
    PlayMode.PARTY->Icons.Default.Groups
    PlayMode.LAZY->Icons.Default.Weekend
}
@Composable internal fun ModeSelector(mode:PlayMode,enabled:Boolean,onClick:()->Unit){
    Surface(onClick=onClick,enabled=enabled,shape=RoundedCornerShape(20.dp),color=modeSurface,border=androidx.compose.foundation.BorderStroke(1.dp,modeOutline),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF302448)),contentAlignment=Alignment.Center){Icon(modeIcon(mode),null,tint=modeAccent)}
            Column(Modifier.weight(1f)){Text("GAME MODE",fontSize=9.sp,letterSpacing=1.1.sp,color=modeMuted);Text(mode.label,fontSize=16.sp,fontWeight=FontWeight.Bold)}
            Icon(Icons.Default.KeyboardArrowDown,if(enabled)"Choose game mode" else "Finish or skip active quest to switch",tint=modeMuted)
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ModeSheet(selected:PlayMode,onDismiss:()->Unit,onSelect:(PlayMode)->Unit){
    ModalBottomSheet(onDismissRequest=onDismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=modeSurface,contentColor=modeWhite,shape=RoundedCornerShape(topStart=30.dp,topEnd=30.dp)){
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).verticalScroll(rememberScrollState()).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("Pick your game",fontSize=27.sp,fontWeight=FontWeight.Bold,letterSpacing=(-.7).sp)
            Text("Different ways to escape boredom.",fontSize=13.sp,color=modeMuted)
            PlayMode.entries.forEach{mode->
                Surface(onClick={onSelect(mode)},shape=RoundedCornerShape(18.dp),color=if(selected==mode) Color(0xFF302448) else modeElevated,modifier=Modifier.fillMaxWidth()){
                    Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Icon(modeIcon(mode),null,tint=modeAccent,modifier=Modifier.size(27.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(mode.label,fontWeight=FontWeight.Bold,fontSize=15.sp);Text(mode.detail,fontSize=12.sp,lineHeight=17.sp,color=modeMuted)}
                        if(selected==mode)Icon(Icons.Default.CheckCircle,"Selected",tint=modeAccent)
                    }
                }
            }
        }
    }
}
private val sectors=listOf(Color(0xFF6641A5),Color(0xFF3D2B5B),Color(0xFF7956C2),Color(0xFF46365F),Color(0xFF9168D8),Color(0xFF544178))
@Composable internal fun RouletteCard(categories:List<Category>,onResult:(Category)->Unit){
    val angle=remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<Category?>(null) }
    val scope=rememberCoroutineScope()
    val haptic=LocalHapticFeedback.current
    val currentResult by rememberUpdatedState(onResult)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(modeSurface).border(1.dp,modeOutline,RoundedCornerShape(26.dp)).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
        Text("Let fate decide.",fontSize=23.sp,fontWeight=FontWeight.Bold)
        if(categories.isEmpty()){Text("No matching categories. Change your filters.",color=modeMuted,fontSize=13.sp);return@Column}
        val sweep=360f/categories.size
        Box(Modifier.size(210.dp),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize().semantics{contentDescription=if(spinning)"Spinning category wheel" else "Category wheel: "+categories.joinToString{it.label}}){
                val margin=10.dp.toPx();val diameter=size.minDimension-margin*2;val top=Offset(margin,margin);val bounds=Size(diameter,diameter)
                categories.forEachIndexed{i,_->
                    val start=-90f-sweep/2+i*sweep+angle.value
                    drawArc(sectors[i%sectors.size],start,sweep,true,top,bounds)
                    drawArc(modeSurface,start,sweep,true,top,bounds,style=Stroke(2.dp.toPx()))
                }
                drawCircle(modeAccent.copy(alpha=.65f),diameter/2,style=Stroke(2.dp.toPx()))
                val pointer=Path().apply{moveTo(center.x-9.dp.toPx(),0f);lineTo(center.x+9.dp.toPx(),0f);lineTo(center.x,24.dp.toPx());close()}
                drawPath(pointer,modeWhite)
                drawCircle(modeSurface,28.dp.toPx());drawCircle(modeAccent,28.dp.toPx(),style=Stroke(2.dp.toPx()))
            }
            Icon(Icons.Default.Casino,null,tint=modeAccent,modifier=Modifier.size(28.dp))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            categories.forEachIndexed{i,c->Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(sectors[i%sectors.size]).padding(vertical=7.dp),contentAlignment=Alignment.Center){Text(c.symbol,color=modeWhite,fontSize=16.sp)}}
        }
        Text(if(spinning)"Spinning…" else last?.label?:"Spin for a random category",fontSize=15.sp,color=modeAccent,fontWeight=FontWeight.SemiBold)
        Button(enabled=!spinning,onClick={
            spinning=true
            val index=Random.nextInt(categories.size)
            val chosen=categories[index]
            scope.launch{
                try{
                    val current=angle.value%360f
                    val desired=((360f-index*sweep)%360f+360f)%360f
                    val delta=(desired-current+360f)%360f
                    angle.animateTo(angle.value+1080f+delta,tween(1600,easing=FastOutSlowInEasing))
                    last=chosen
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentResult(chosen)
                    angle.snapTo(desired)
                }finally{spinning=false}
            }
        },modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(17.dp)){Text(if(spinning)"Spinning…" else "Spin the wheel",fontWeight=FontWeight.Bold)}
    }
}
@Composable internal fun MysteryCard(onReveal:()->Unit,onReroll:()->Unit){
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(modeSurface).border(1.dp,modeOutline,RoundedCornerShape(26.dp)).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
        Box(Modifier.size(84.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF302448)),contentAlignment=Alignment.Center){Icon(Icons.Default.CardGiftcard,null,tint=modeAccent,modifier=Modifier.size(45.dp))}
        Text("Unknown objective",fontSize=25.sp,fontWeight=FontWeight.Bold)
        Text("Open the mystery quest to see what it is. You never have to accept it.",fontSize=14.sp,color=modeMuted,textAlign=TextAlign.Center)
        Button(onClick=onReveal,modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(17.dp)){Text("Reveal quest",fontWeight=FontWeight.Bold)}
        TextButton(onClick=onReroll){Text("Roll another mystery")}
    }
}
@Composable internal fun AdventureProgress(step:Int){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(modeSurface).padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.weight(1f)){Text("ADVENTURE",fontSize=10.sp,color=modeAccent,letterSpacing=1.sp);Text("Chapter $step of ${GameModes.adventureLength}",fontWeight=FontWeight.Bold)}
        repeat(GameModes.adventureLength){i->Box(Modifier.size(12.dp).clip(RoundedCornerShape(5.dp)).background(if(i<step)modeAccent else modeOutline))}
    }
}
@Composable internal fun AdventureChoices(step:Int,categories:List<Category>,onChoose:(Category)->Unit,onExit:()->Unit){
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(modeSurface).border(1.dp,modeOutline,RoundedCornerShape(24.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("Choose chapter $step",fontSize=22.sp,fontWeight=FontWeight.Bold)
        Text("Your choice determines what happens next.",fontSize=13.sp,color=modeMuted)
        categories.forEach{c->Surface(onClick={onChoose(c)},shape=RoundedCornerShape(15.dp),color=modeElevated,modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){Text(c.symbol,color=modeAccent,fontSize=22.sp);Spacer(Modifier.width(10.dp));Text(c.label,modifier=Modifier.weight(1f),fontWeight=FontWeight.SemiBold);Icon(Icons.Default.ArrowForward,null,tint=modeAccent)}}}
        if(categories.isEmpty())Text("No matching chapters. Try a new run.",color=modeMuted,fontSize=13.sp)
        TextButton(onClick=onExit,modifier=Modifier.fillMaxWidth()){Text("End adventure",color=modeMuted)}
    }
}
