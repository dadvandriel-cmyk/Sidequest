package com.korv.sidequest

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Archive entries are never used as filesystem paths. All restored images are re-encoded. */
internal object JournalArchive{
    private const val MAX_ENTRY=8*1024*1024
    private const val MAX_TOTAL=100L*1024*1024
    private const val MAX_PHOTOS=50
    fun validName(name:String)=Regex("discovery-[0-9]{1,2}\\.jpg").matches(name)
    fun export(c:Context,uri:Uri){
        val photos=JournalFiles.list(c).take(MAX_PHOTOS)
        require(photos.sumOf{it.length()}<=MAX_TOTAL)
        val output=c.contentResolver.openOutputStream(uri,"wt")?:error("Output unavailable")
        ZipOutputStream(output.buffered()).use{zip->
            photos.forEachIndexed{i,file->
                require(file.length()<=MAX_ENTRY)
                zip.putNextEntry(ZipEntry("discovery-${i+1}.jpg"))
                file.inputStream().use{it.copyTo(zip)}
                zip.closeEntry()
            }
        }
    }
    fun exportPhoto(c:Context,source:File,uri:Uri){
        require(source in JournalFiles.list(c))
        val output=c.contentResolver.openOutputStream(uri,"wt")?:error("Output unavailable")
        output.use{out->source.inputStream().use{it.copyTo(out)}}
    }
    @Synchronized fun restore(c:Context,uri:Uri):Int{
        val existing=JournalFiles.list(c).size
        val stage=File(c.cacheDir,"journal-import-"+UUID.randomUUID()).apply{check(mkdirs())}
        val moved=mutableListOf<File>()
        var total=0L
        try{
            val input=c.contentResolver.openInputStream(uri)?:error("Input unavailable")
            ZipInputStream(input.buffered()).use{zip->
                val names=mutableSetOf<String>()
                while(true){
                    val entry=zip.nextEntry?:break
                    require(!entry.isDirectory&&validName(entry.name)&&names.add(entry.name))
                    require(names.size<=MAX_PHOTOS && names.size+existing<=MAX_PHOTOS)
                    val temp=File(stage,"input.tmp")
                    temp.outputStream().use{out->
                        val buffer=ByteArray(8192);var entryBytes=0L
                        while(true){val n=zip.read(buffer);if(n<0)break;entryBytes+=n;total+=n;require(entryBytes<=MAX_ENTRY&&total<=MAX_TOTAL);out.write(buffer,0,n)}
                    }
                    val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    BitmapFactory.decodeFile(temp.path,bounds)
                    require(bounds.outWidth in 1..1600&&bounds.outHeight in 1..1600)
                    val bitmap=BitmapFactory.decodeFile(temp.path)?:error("Invalid image")
                    val target=File(stage,UUID.randomUUID().toString()+".jpg")
                    try{target.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,82,it))}}finally{bitmap.recycle();temp.delete()}
                    zip.closeEntry()
                }
            }
            val staged=stage.listFiles()?.filter{it.extension=="jpg"}.orEmpty()
            require(staged.isNotEmpty())
            synchronized(JournalFiles){
                require(JournalFiles.list(c).size+staged.size<=MAX_PHOTOS)
                val dir=File(c.filesDir,"discoveries").apply{mkdirs()}
                for(file in staged){
                    val dest=File(dir,file.name)
                    check(!dest.exists()&&file.renameTo(dest))
                    moved.add(dest)
                }
            }
            return moved.size
        }catch(e:Exception){moved.forEach{it.delete()};throw e}
        finally{stage.deleteRecursively()}
    }
}
