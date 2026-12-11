package com.korv.sidequest

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

internal object NearbyService {
    private const val endpoint="https://overpass.private.coffee/api/interpreter"
    fun permitted(context:Context)=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
    @SuppressLint("MissingPermission")
    suspend fun approximateArea(context:Context):SearchArea?=withContext(Dispatchers.Main.immediate){
        if(!permitted(context))return@withContext null
        val manager=context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if(!manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))return@withContext null
        val cached=runCatching{manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)}.getOrNull()
        if(cached!=null && System.currentTimeMillis()-cached.time in 0..120000L)
            return@withContext NearbyActivities.area(cached.latitude,cached.longitude)
        withTimeoutOrNull(12000L){
            suspendCancellableCoroutine<SearchArea?>{continuation->
                val listener=object:LocationListener{
                    override fun onLocationChanged(location:Location){
                        manager.removeUpdates(this)
                        if(continuation.isActive)continuation.resume(runCatching{NearbyActivities.area(location.latitude,location.longitude)}.getOrNull())
                    }
                    override fun onProviderDisabled(provider:String){
                        manager.removeUpdates(this)
                        if(continuation.isActive)continuation.resume(null)
                    }
                    override fun onProviderEnabled(provider:String){}
                    @Deprecated("Legacy Android callback")
                    override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
                }
                continuation.invokeOnCancellation{runCatching{manager.removeUpdates(listener)}}
                try{manager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER,listener,Looper.getMainLooper())}
                catch(e:Exception){if(continuation.isActive)continuation.resume(null)}
            }
        }
    }
    fun query(area:SearchArea):String{
        val b=area.bbox()
        return "[out:json][timeout:15];(nwr[\"name\"][\"leisure\"~\"^(park|garden|pitch)$\"]($b);nwr[\"name\"][\"amenity\"=\"library\"]($b);nwr[\"name\"][\"tourism\"~\"^(museum|gallery)$\"]($b););out tags 120;"
    }
    fun parse(raw:String):List<NearbyPlace>{
        val obj=JSONObject(raw)
        require(!obj.has("remark")){"Incomplete provider response"}
        val items=obj.getJSONArray("elements")
        val results=mutableListOf<NearbyPlace>()
        for(i in 0 until minOf(items.length(),120)){
            val item=items.optJSONObject(i)?:continue
            val tags=item.optJSONObject("tags")?:continue
            val map=tags.keys().asSequence().associateWith{tags.optString(it)}
            val kind=NearbyActivities.kind(map)?:continue
            val name=map["name"]?.filterNot{it.isISOControl()}?.trim()?.take(100)?.takeIf{it.isNotBlank()}?:continue
            results.add(NearbyPlace(item.optString("type")+":"+item.optLong("id"),name,kind,map["fee"]=="no",map["access"]=="yes"||map["access"]=="public"))
        }
        return results.distinctBy{it.kind to it.name.lowercase()}.sortedWith(compareBy({it.kind.ordinal},{it.name.lowercase()})).take(60)
    }
    suspend fun find(area:SearchArea):List<NearbyPlace> = withContext(Dispatchers.IO){
        val connection=URL(endpoint).openConnection() as HttpURLConnection
        try{
            connection.requestMethod="POST"
            connection.instanceFollowRedirects=false
            connection.connectTimeout=10000
            connection.readTimeout=20000
            connection.doOutput=true
            connection.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8")
            connection.setRequestProperty("Accept","application/json")
            connection.setRequestProperty("User-Agent","Sidequest/0.2.1 (small personal Android app)")
            val payload="data="+URLEncoder.encode(query(area),"UTF-8")
            connection.outputStream.use{it.write(payload.toByteArray(Charsets.UTF_8))}
            check(connection.responseCode==200){"Place service unavailable"}
            val output=java.io.ByteArrayOutputStream()
            connection.inputStream.use{input->
                val buffer=ByteArray(8192)
                while(true){val n=input.read(buffer);if(n<0)break;check(output.size()+n<=512*1024){"Response too large"};output.write(buffer,0,n)}
            }
            parse(output.toString("UTF-8"))
        }finally{connection.disconnect()}
    }
}
