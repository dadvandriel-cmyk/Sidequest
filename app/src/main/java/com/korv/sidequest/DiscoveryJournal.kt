package com.korv.sidequest

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.io.File
import java.util.UUID

internal object JournalFiles{
    private fun directory(c:Context)=File(c.filesDir,"discoveries").apply{mkdirs()}
    fun list(c:Context)=directory(c).listFiles()?.filter{it.isFile&&it.name.endsWith(".jpg")}?.sortedByDescending{it.lastModified()}?:emptyList()
    fun import(c:Context,uri:Uri):File{
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        val input=c.contentResolver.openInputStream(uri)?:error("Image unavailable")
        input.use{BitmapFactory.decodeStream(it,null,options)}
        require(options.outWidth>0&&options.outHeight>0&&options.outWidth<=30000&&options.outHeight<=30000)
        var sample=1
        while(maxOf(options.outWidth,options.outHeight)/sample>1600)sample*=2
        val b=c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}?:error("Invalid image")
        return try{save(c,b)}finally{b.recycle()}
    }
    @Synchronized fun save(c:Context,b:Bitmap):File{
        require(list(c).size<50){"Journal is full"}
        val dir=directory(c);val file=File(dir,UUID.randomUUID().toString()+".jpg");val temp=File(dir,file.name+".tmp")
        val scale=(1600f/maxOf(b.width,b.height)).coerceAtMost(1f)
        val resized=if(scale<1f)Bitmap.createScaledBitmap(b,(b.width*scale).toInt().coerceAtLeast(1),(b.height*scale).toInt().coerceAtLeast(1),true)else b
        try{
            temp.outputStream().use{check(resized.compress(Bitmap.CompressFormat.JPEG,82,it))}
            check(temp.renameTo(file));return file
        }finally{temp.delete();if(resized!==b)resized.recycle()}
    }
}

@Composable internal fun DiscoveryJournal(){
    val c=LocalContext.current
    val app=c.applicationContext
    val scope=rememberCoroutineScope()
    var files by remember{mutableStateOf<List<File>>(emptyList())}
    var expanded by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
    var page by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var status by remember{mutableStateOf<String?>(null)}
    var deleting by remember{mutableStateOf<File?>(null)}
    var exportPhotoId by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf<String?>(null)}
    var confirmRestore by remember{mutableStateOf(false)}
    suspend fun refresh(){files=withContext(Dispatchers.IO){JournalFiles.list(app)};page=page.coerceIn(0,((files.size-1).coerceAtLeast(0))/6)}
    fun add(block:()->File){
        if(busy)return
        busy=true
        scope.launch{
            try{withContext(Dispatchers.IO){block()};refresh();status="Discovery saved privately."}
            catch(e:CancellationException){throw e}
            catch(e:Exception){status="Couldn't save photo. Check the image or available journal space."}
            finally{busy=false}
        }
    }
    fun archiveAction(action:suspend ()->String){
        if(busy)return
        busy=true
        scope.launch{
            try{status=withContext(Dispatchers.IO){action()};refresh()}
            catch(e:CancellationException){throw e}
            catch(e:Exception){status="Journal operation failed. Existing photos were kept."}
            finally{busy=false}
        }
    }
    val archiveExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->if(uri!=null)archiveAction{JournalArchive.export(app,uri);"Private photo backup exported."}}
    val archiveImport=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)archiveAction{"Restored ${JournalArchive.restore(app,uri)} photos."}}
    val photoExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")){uri->
        val name=exportPhotoId;exportPhotoId=null
        if(uri!=null&&name!=null)archiveAction{val source=JournalFiles.list(app).find{it.name==name}?:error("Photo missing");JournalArchive.exportPhoto(app,source,uri);"Photo exported."}
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){uri->if(uri!=null)add{JournalFiles.import(app,uri)}}
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()){bitmap->if(bitmap!=null)add{try{JournalFiles.save(app,bitmap)}finally{bitmap.recycle()}}}
    LaunchedEffect(Unit){refresh()}
    Surface(shape=SidequestDesign.card,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(SidequestDesign.cardPadding),verticalArrangement=Arrangement.spacedBy(SidequestDesign.space)){
            Text("Discovery journal",fontSize=19.sp,fontWeight=FontWeight.Bold)
            Text("${files.size}/50 private photos · no location metadata or cloud upload",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            if(!expanded)OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth()){Text("Open journal")}
            else{
                Text("Only add scenery or your own objects, without people, addresses or identifying details. Use the journal ZIP backup to preserve photos separately from progress.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Button(onClick={runCatching{camera.launch(null)}.onFailure{status="Camera unavailable."}},enabled=!busy&&files.size<50,modifier=Modifier.weight(1f)){Text("Camera")}
                    OutlinedButton(onClick={runCatching{picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}.onFailure{status="Photo picker unavailable."}},enabled=!busy&&files.size<50,modifier=Modifier.weight(1f)){Text("Choose photo")}
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedButton(onClick={archiveExport.launch("Sidequest-journal.zip")},enabled=!busy&&files.isNotEmpty(),modifier=Modifier.weight(1f)){Text("Backup photos")}
                    OutlinedButton(onClick={confirmRestore=true},enabled=!busy&&files.size<50,modifier=Modifier.weight(1f)){Text("Restore photos")}
                }
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                status?.let{Text(it,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                // Bound the thumbnail composition even on low-memory devices.
                files.drop(page*6).take(6).chunked(2).forEach{pair->
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        pair.forEach{f->Column(Modifier.weight(1f)){
                            val b by produceState<Bitmap?>(null,f){value=withContext(Dispatchers.IO){BitmapFactory.decodeFile(f.path,BitmapFactory.Options().apply{inSampleSize=4})}}
                            b?.let{Image(it.asImageBitmap(),"Private discovery photo",Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Crop)}
                            TextButton(onClick={exportPhotoId=f.name;photoExport.launch("Sidequest-discovery.jpg")},enabled=!busy){Text("Export")}
                            TextButton(onClick={deleting=f},enabled=!busy){Text("Delete")}
                        }}
                        if(pair.size==1)Spacer(Modifier.weight(1f))
                    }
                }
                if(files.size>6)Row(verticalAlignment=Alignment.CenterVertically){
                    TextButton(onClick={page--},enabled=page>0){Text("Previous")}
                    Text("${page+1} / ${(files.size+5)/6}",modifier=Modifier.weight(1f),fontSize=12.sp)
                    TextButton(onClick={page++},enabled=(page+1)*6<files.size){Text("Next")}
                }
                TextButton(onClick={expanded=false}){Text("Close journal")}
            }
        }
    }
    if(confirmRestore)AlertDialog(onDismissRequest={confirmRestore=false},title={Text("Restore photo archive?")},text={Text("Photos are added to your journal, up to 50 total. Keep backups private.")},confirmButton={TextButton(onClick={confirmRestore=false;archiveImport.launch(arrayOf("application/zip","application/octet-stream"))}){Text("Choose archive")}},dismissButton={TextButton(onClick={confirmRestore=false}){Text("Cancel")}})
    deleting?.let{file->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete this discovery?")},text={Text("This removes the local journal copy.")},confirmButton={TextButton(onClick={deleting=null;scope.launch{try{withContext(Dispatchers.IO){check(file.delete()||!file.exists())};refresh()}catch(e:CancellationException){throw e}catch(e:Exception){status="Couldn\u0027t delete photo."}}}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
