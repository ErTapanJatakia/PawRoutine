package com.pawroutine.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CareSchedule {
    fun parseDue(value:String):Long? {
        val formats=listOf("yyyy-MM-dd HH:mm","yyyy-MM-dd")
        for(pattern in formats) try {
            return SimpleDateFormat(pattern,Locale.US).apply { isLenient=false }.parse(value)?.time
        } catch (_:Exception) {}
        return null
    }
    fun formatDue(value:Long):String = SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date(value))
    fun nextDueMillis(value:String,repeat:String,now:Long):Long? {
        var due=parseDue(value) ?: return null
        val interval=when(repeat) { "Daily" -> 86_400_000L; "Weekly" -> 604_800_000L; else -> return null }
        while(due<=now) due+=interval
        return due
    }
}

object CareAlarmScheduler {
    private fun pendingIntent(context:Context,id:Long,kind:String,detail:String,pet:String,due:Long,repeat:String):PendingIntent {
        val intent=Intent(context,CareReminderReceiver::class.java).setData(Uri.parse("pawroutine://care/$id"))
            .putExtra("careId",id).putExtra("task",kind).putExtra("detail",detail).putExtra("pet",pet)
            .putExtra("dueMillis",due).putExtra("repeat",repeat)
        return PendingIntent.getBroadcast(context,id.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    fun cancelAll(context:Context,oldCare:List<Care>) {
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        oldCare.forEach { c ->
            val pi=pendingIntent(context,c.id,c.kind,c.detail,"Pet",0L,c.repeat)
            alarm.cancel(pi); pi.cancel()
        }
    }
    fun scheduleOne(context:Context,row:JSONObject) {
        if(row.optBoolean("done")) return
        val id=row.optLong("id",-1L); if(id<=0) return
        val dueText=row.optString("due"); val now=System.currentTimeMillis()
        var whenAt=CareSchedule.parseDue(dueText) ?: return
        if(whenAt<=now) {
            whenAt=CareSchedule.nextDueMillis(dueText,row.optString("repeat","Once"),now) ?: return
        }
        val prefs=context.getSharedPreferences("pawroutine_data",Context.MODE_PRIVATE)
        val pets=JSONArray(prefs.getString("pets","[]")); var petName="Pet"
        for(i in 0 until pets.length()) { val p=pets.getJSONObject(i); if(p.optLong("id")==row.optLong("petId")) { petName=p.optString("name","Pet"); break } }
        val pi=pendingIntent(context,id,row.optString("kind","Care reminder"),row.optString("detail"),petName,whenAt,row.optString("repeat","Once"))
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,whenAt,pi)
    }
    fun scheduleAll(context:Context) {
        val prefs=context.getSharedPreferences("pawroutine_data",Context.MODE_PRIVATE)
        val rows=JSONArray(prefs.getString("care","[]"))
        val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for(i in 0 until rows.length()) {
            val row=rows.getJSONObject(i); val id=row.optLong("id",-1L)
            if(id>0) {
                val pi=pendingIntent(context,id,row.optString("kind"),row.optString("detail"),"Pet",0L,row.optString("repeat","Once"))
                alarm.cancel(pi); pi.cancel()
            }
        }
        for(i in 0 until rows.length()) scheduleOne(context,rows.getJSONObject(i))
    }
}
