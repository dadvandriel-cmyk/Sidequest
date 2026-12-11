package com.korv.sidequest

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val pSurface=Color(0xFF17171C)
private val pElevated=Color(0xFF25212D)
private val pBorder=Color(0xFF302D38)
private val pPurple=Color(0xFFA78BFA)
private val pMuted=Color(0xFFAAA7B5)
private val pWhite=Color(0xFFF3F0F9)

@Composable internal fun PlayerProfile(progress:Progress,onEquip:(String?)->Unit){
    var section by rememberSaveable{mutableStateOf("Overview")}
    val earned=remember(progress.history,progress.xp){Collectibles.earned(progress)}
    val equipped=Collectibles.catalog.find{it.id==progress.equippedCollectible && it.id in earned}
    val level=QuestEngine.level(progress.xp)
    val completed=remember(progress.history){progress.history.count{it.status=="Completed"}}
    val bar by animateFloatAsState((progress.xp.coerceAtLeast(0)%100)/100f,tween(400),label="profile XP")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF34234E),pSurface))).border(1.dp,Color(0xFF49365E),RoundedCornerShape(28.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Box(Modifier.size(70.dp).clip(RoundedCornerShape(23.dp)).background(Color(0xFF4A316D)).border(1.dp,pPurple.copy(alpha=.6f),RoundedCornerShape(23.dp)),contentAlignment=Alignment.Center){Text(equipped?.symbol?:"✦",fontSize=35.sp,color=pWhite)}
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text("PLAYER PROFILE",fontSize=10.sp,color=pPurple,letterSpacing=1.5.sp)
                Text(equipped?.title?:QuestEngine.title(progress.xp),fontSize=23.sp,lineHeight=27.sp,fontWeight=FontWeight.Bold)
                Text("Level $level",fontSize=13.sp,color=pMuted)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("${progress.xp} total XP",fontSize=12.sp,color=pMuted);Text("${progress.xp.coerceAtLeast(0)%100}/100 XP",fontSize=12.sp,color=pPurple)}
        LinearProgressIndicator(progress={bar},modifier=Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),color=pPurple,trackColor=pElevated)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pSurface).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        listOf("Overview","Collection","Stats").forEach{label->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if(section==label)pElevated else Color.Transparent).selectable(selected=section==label,role=Role.Tab,onClick={section=label}).heightIn(min=44.dp),contentAlignment=Alignment.Center){
                Text(label,fontSize=13.sp,color=if(section==label)pPurple else pMuted,fontWeight=FontWeight.SemiBold)
            }
        }
    }
    AnimatedContent(targetState=section,transitionSpec={fadeIn(tween(200)) togetherWith fadeOut(tween(100))},label="profile tab"){tab->
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            when(tab){
                "Stats"->StatsDashboard(progress)
                "Collection"->{
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Collectibles",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text("${earned.size}/${Collectibles.catalog.size}",fontSize=13.sp,color=pPurple)}
                    Text("Earn these naturally by playing. Equip an unlocked collectible to use its icon and title.",fontSize=13.sp,color=pMuted)
                    Collectibles.catalog.chunked(2).forEach{pair->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            pair.forEach{item->CollectibleTile(item,item.id in earned,item.id==equipped?.id,Modifier.weight(1f)){onEquip(if(item.id==equipped?.id)null else item.id)}}
                            if(pair.size==1)Spacer(Modifier.weight(1f))
                        }
                    }
                }
                else->{
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        ProfileMetric("Quests done",completed.toString(),Modifier.weight(1f))
                        ProfileMetric("Collectibles","${earned.size}/${Collectibles.catalog.size}",Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        ProfileMetric("Discovered",progress.seen.size.toString(),Modifier.weight(1f))
                        ProfileMetric("Favorites",progress.favorites.size.toString(),Modifier.weight(1f))
                    }
                    Text("Your collection",fontSize=20.sp,fontWeight=FontWeight.Bold)
                    val unlocked=Collectibles.catalog.filter{it.id in earned}
                    if(unlocked.isEmpty())Text("Nothing unlocked yet. Just play whenever you feel like it.",color=pMuted,fontSize=13.sp)
                    else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        unlocked.take(4).forEach{item->
                            Box(Modifier.weight(1f).height(62.dp).clip(RoundedCornerShape(18.dp)).background(pSurface).border(1.dp,pBorder,RoundedCornerShape(18.dp)),contentAlignment=Alignment.Center){Text(item.symbol,color=pPurple,fontSize=28.sp)}
                        }
                    }
                    OutlinedButton(onClick={section="Collection"},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(17.dp)){Text("View collection")}
                    OutlinedButton(onClick={section="Stats"},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(17.dp)){Text("Detailed statistics")}
                }
            }
        }
    }
}
@Composable private fun ProfileMetric(label:String,value:String,modifier:Modifier){
    Column(modifier.clip(RoundedCornerShape(21.dp)).background(pSurface).border(1.dp,pBorder,RoundedCornerShape(21.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Text(value,fontSize=26.sp,color=pPurple,fontWeight=FontWeight.Bold,maxLines=1)
        Text(label,fontSize=12.sp,color=pMuted)
    }
}
@Composable private fun CollectibleTile(item:Collectible,earned:Boolean,equipped:Boolean,modifier:Modifier,onEquip:()->Unit){
    val tint=when(item.rarity){CollectibleRarity.COMMON->Color(0xFFC1B6DA);CollectibleRarity.RARE->Color(0xFFB69AFF);CollectibleRarity.EPIC->Color(0xFFE0BEFF)}
    Column(modifier.clip(RoundedCornerShape(23.dp)).background(if(earned)pElevated else pSurface).border(1.dp,if(equipped)pPurple else pBorder,RoundedCornerShape(23.dp)).padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Box(Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(15.dp)).background(if(earned)Color(0xFF38274E)else Color(0xFF202026)),contentAlignment=Alignment.Center){
            Text(if(earned)item.symbol else "◇",fontSize=30.sp,color=if(earned)tint else pMuted.copy(alpha=.6f))
        }
        Text(item.rarity.label.uppercase(),fontSize=9.sp,letterSpacing=.9.sp,color=if(earned)tint else pMuted)
        Text(item.name,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold)
        Text(item.description,color=pMuted,fontSize=11.sp,lineHeight=15.sp)
        if(earned)TextButton(onClick=onEquip,modifier=Modifier.fillMaxWidth()){Text(if(equipped)"Unequip" else "Equip",fontSize=12.sp)}else Text("Locked",color=pMuted,fontSize=11.sp,modifier=Modifier.padding(vertical=12.dp))
    }
}
