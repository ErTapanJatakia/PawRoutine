package com.pawroutine.app

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object BackupFormat {
    const val FORMAT = "PawRoutineBackup"
    const val VERSION = 1
}

data class Pet(val id: Long, val name: String, val species: String, val breed: String, val birth: String, val notes: String)
data class Care(val id: Long, val petId: Long, val kind: String, val detail: String, val due: String, val repeat: String, val done: Boolean)
data class Visit(val id: Long, val petId: Long, val clinic: String, val date: String, val reason: String, val notes: String)

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("pawroutine_data", MODE_PRIVATE) }
    private var ru = false
    private lateinit var body: LinearLayout
    private val navy = Color.rgb(25,39,57)
    private val teal = Color.rgb(35,151,137)
    private val coral = Color.rgb(236,119,105)
    private val ivory = Color.rgb(250,248,241)
    private fun tr(en:String, ruText:String) = if(ru) ruText else en
    private fun id() = System.currentTimeMillis()

    private fun readArray(key:String) = JSONArray(prefs.getString(key,"[]"))
    private fun pets() = MutableList(readArray("pets").length()) { i -> readArray("pets").getJSONObject(i).let { Pet(it.getLong("id"),it.getString("name"),it.getString("species"),it.optString("breed"),it.optString("birth"),it.optString("notes")) } }
    private fun cares() = MutableList(readArray("care").length()) { i -> readArray("care").getJSONObject(i).let { Care(it.getLong("id"),it.getLong("petId"),it.getString("kind"),it.optString("detail"),it.optString("due"),it.optString("repeat","Once"),it.optBoolean("done")) } }
    private fun visits() = MutableList(readArray("visits").length()) { i -> readArray("visits").getJSONObject(i).let { Visit(it.getLong("id"),it.getLong("petId"),it.optString("clinic"),it.optString("date"),it.optString("reason"),it.optString("notes")) } }
    private fun encodePets(v:List<Pet>) = JSONArray().apply { v.forEach { put(JSONObject().put("id",it.id).put("name",it.name).put("species",it.species).put("breed",it.breed).put("birth",it.birth).put("notes",it.notes)) } }
    private fun encodeCare(v:List<Care>) = JSONArray().apply { v.forEach { put(JSONObject().put("id",it.id).put("petId",it.petId).put("kind",it.kind).put("detail",it.detail).put("due",it.due).put("repeat",it.repeat).put("done",it.done)) } }
    private fun encodeVisits(v:List<Visit>) = JSONArray().apply { v.forEach { put(JSONObject().put("id",it.id).put("petId",it.petId).put("clinic",it.clinic).put("date",it.date).put("reason",it.reason).put("notes",it.notes)) } }
    private fun savePets(v:List<Pet>) { prefs.edit().putString("pets",encodePets(v).toString()).apply() }
    private fun saveCare(v:List<Care>) { CareAlarmScheduler.cancelAll(this,cares()); prefs.edit().putString("care",encodeCare(v).toString()).apply(); CareAlarmScheduler.scheduleAll(this) }
    private fun saveVisits(v:List<Visit>) { prefs.edit().putString("visits",encodeVisits(v).toString()).apply() }

    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); ru=prefs.getBoolean("ru",false); createChannel(); askNotificationPermission(); CareAlarmScheduler.scheduleAll(this); render() }
    private fun createChannel() {
        if(Build.VERSION.SDK_INT>=26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("care_reminders","Care reminders",NotificationManager.IMPORTANCE_DEFAULT).apply { description="Feeding, walking, grooming and medication reminders" })
    }
    private fun askNotificationPermission() {
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),41)
    }
    private fun scheduleAll() = CareAlarmScheduler.scheduleAll(this)
    private fun parseDate(v:String):Long? {
        val formats=listOf("yyyy-MM-dd HH:mm","yyyy-MM-dd")
        formats.forEach { f -> try { return SimpleDateFormat(f,Locale.US).apply { isLenient=false }.parse(v)?.time } catch (_:Exception) {} }
        return null
    }

    private fun render() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setBackgroundColor(ivory) }
        val header=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,18,20,14); setBackgroundColor(navy) }
        header.addView(TextView(this).apply { text="🐾 PawRoutine"; textSize=27f; setTextColor(Color.WHITE); typeface=Typeface.DEFAULT_BOLD })
        header.addView(TextView(this).apply { text=tr("Every paw. Every routine. Every day.","Каждой лапе. Каждый день. Каждая забота."); textSize=13f; setTextColor(Color.rgb(216,230,228)) })
        header.addView(Button(this).apply { text=tr("Switch to Русский","Switch to English"); setOnClickListener { ru=!ru; prefs.edit().putBoolean("ru",ru).apply(); render() } })
        root.addView(header)
        val scroll=ScrollView(this)
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,12,16,24) }
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        val ps=pets(); val cs=cares(); val vs=visits(); val petNames=ps.associate { it.id to it.name }
        body.addView(section(tr("Your family","Ваша семья")))
        body.addView(card("🐾  ${ps.size}  "+tr("pets","питомцев")+"     •     ⏰  ${cs.count{!it.done}} "+tr("open care tasks","задач ухода")+"     •     🩺  ${vs.size} "+tr("vet records","записей ветеринара")))
        if(ps.isEmpty()) body.addView(card(tr("Start by adding a pet. PawRoutine works offline and keeps your records on this device.","Начните с добавления питомца. PawRoutine работает офлайн и хранит данные на устройстве.")))
        ps.forEach { p ->
            body.addView(card("🐾  ${p.name}  •  ${p.species}${if(p.breed.isBlank()) "" else " / ${p.breed}"}\n${if(p.birth.isBlank()) "" else tr("Born / adopted: ","Рождение / adoption: ")+p.birth}\n${p.notes}"))
            rowActions(tr("Edit pet","Изменить питомца"),tr("Delete","Удалить"),{ editPet(p) },{ deletePet(p) })
        }
        body.addView(button(tr("＋ Add a pet","＋ Добавить питомца"),teal) { editPet(null) })
        body.addView(section(tr("Care routines","Режим ухода")))
        if(cs.isEmpty()) body.addView(card(tr("Create feeding, walking, grooming, medication or custom reminders.","Создайте напоминания о кормлении, прогулках, груминге, лекарствах или других задачах.")))
        cs.sortedBy { it.due }.forEach { c ->
            body.addView(card("${if(c.done) "✓" else "◷"}  ${c.kind} — ${petNames[c.petId] ?: "—"}\n${c.detail}\n${tr("Due: ","Срок: ")}${c.due}  •  ${c.repeat}${if(c.done) "  •  "+tr("Completed","Выполнено") else ""}"))
            val actions=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
            if(!c.done) actions.addView(smallButton(tr("Complete","Готово")) { saveCare(cares().map { if(it.id==c.id) it.copy(done=true) else it }); render() },LinearLayout.LayoutParams(0,-2,1f))
            actions.addView(smallButton(tr("Edit","Изменить")) { editCare(c) },LinearLayout.LayoutParams(0,-2,1f))
            actions.addView(smallButton(tr("Delete","Удалить")) { confirm(tr("Delete this task?","Удалить задачу?")) { saveCare(cares().filterNot { it.id==c.id }); render() } },LinearLayout.LayoutParams(0,-2,1f))
            body.addView(actions)
        }
        body.addView(button(tr("＋ Add care routine","＋ Добавить задачу ухода"),coral) { editCare(null) })
        body.addView(section(tr("Veterinary journal","Ветеринарный журнал")))
        if(vs.isEmpty()) body.addView(card(tr("Keep appointments, clinics, treatment and follow-up notes together.","Храните даты приёмов, клиники, лечение и рекомендации в одном месте.")))
        vs.sortedByDescending { it.date }.forEach { v ->
            body.addView(card("🩺  ${petNames[v.petId] ?: "—"}  •  ${v.date}\n${v.clinic}\n${v.reason}\n${v.notes}"))
            rowActions(tr("Edit record","Изменить запись"),tr("Delete","Удалить"),{ editVisit(v) },{ confirm(tr("Delete this veterinary record?","Удалить ветеринарную запись?")) { saveVisits(visits().filterNot { it.id==v.id }); render() } })
        }
        body.addView(button(tr("＋ Add veterinary record","＋ Добавить запись ветеринара"),teal) { editVisit(null) })
        body.addView(section(tr("Backup & privacy","Резервная копия и конфиденциальность")))
        body.addView(button(tr("Export backup file","Экспортировать резервную копию"),navy) { exportBackup() })
        body.addView(button(tr("Restore from backup file","Восстановить из файла"),navy) { importBackup() })
        body.addView(TextView(this).apply { text=tr("All records stay on this device. No account, tracking, ads or network access. Export a backup before changing devices.","Все записи остаются на этом устройстве. Нет аккаунта, отслеживания, рекламы или сетевого доступа. Перед сменой устройства экспортируйте резервную копию."); textSize=12f; setTextColor(Color.DKGRAY); setPadding(8,14,8,8) })
    }

    private fun section(t:String)=TextView(this).apply { text=t; textSize=19f; setTextColor(navy); typeface=Typeface.DEFAULT_BOLD; setPadding(3,18,3,8) }
    private fun card(t:String)=TextView(this).apply { text=t; textSize=15f; setTextColor(navy); setPadding(15,13,15,13); setBackgroundColor(Color.WHITE); elevation=2f; layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=8 } }
    private fun button(t:String,color:Int,action:()->Unit)=Button(this).apply { text=t; setTextColor(Color.WHITE); backgroundTintList=android.content.res.ColorStateList.valueOf(color); setOnClickListener { action() }; layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=7 } }
    private fun smallButton(t:String,action:()->Unit)=Button(this).apply { text=t; textSize=11f; setOnClickListener { action() } }
    private fun rowActions(a:String,b:String,left:()->Unit,right:()->Unit) { val r=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }; r.addView(smallButton(a,left),LinearLayout.LayoutParams(0,-2,1f)); r.addView(smallButton(b,right),LinearLayout.LayoutParams(0,-2,1f)); body.addView(r) }
    private fun input(h:String,value:String="")=EditText(this).apply { hint=h; setText(value); textSize=16f; setSingleLine(true) }
    private fun dialog(title:String,fields:List<EditText>,onSave:()->Unit) {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4); fields.forEach { addView(it) } }
        AlertDialog.Builder(this).setTitle(title).setView(box).setNegativeButton(tr("Cancel","Отмена"),null).setPositiveButton(tr("Save","Сохранить")) { _,_-> onSave() }.show()
    }
    private fun confirm(message:String,yes:()->Unit) { AlertDialog.Builder(this).setMessage(message).setNegativeButton(tr("Cancel","Отмена"),null).setPositiveButton(tr("Delete","Удалить")) { _,_->yes() }.show() }

    private fun editPet(p:Pet?) {
        val n=input(tr("Pet name *","Кличка *"),p?.name ?: ""); val sp=input(tr("Species * (dog, cat, rabbit, bird...)","Вид * (собака, кошка, кролик, птица...)"),p?.species ?: "")
        val br=input(tr("Breed / variety","Порода / разновидность"),p?.breed ?: ""); val bi=input(tr("Birthday / adoption date","Дата рождения / усыновления"),p?.birth ?: ""); val no=input(tr("Notes, allergies, preferences","Заметки, аллергии, особенности"),p?.notes ?: "")
        dialog(if(p==null) tr("Add pet","Добавить питомца") else tr("Edit pet","Изменить питомца"),listOf(n,sp,br,bi,no)) {
            if(n.text.isBlank() || sp.text.isBlank()) { toast(tr("Name and species are required.","Укажите кличку и вид.")); return@dialog }
            val v=Pet(p?.id ?: id(),n.text.toString().trim(),sp.text.toString().trim(),br.text.toString(),bi.text.toString(),no.text.toString())
            savePets(if(p==null) pets()+v else pets().map { if(it.id==p.id) v else it }); render()
        }
    }
    private fun deletePet(p:Pet) { confirm(tr("Delete ${p.name} and all related care and veterinary records?","Удалить ${p.name} и связанные записи ухода и ветеринара?")) { savePets(pets().filterNot { it.id==p.id }); saveCare(cares().filterNot { it.petId==p.id }); saveVisits(visits().filterNot { it.petId==p.id }); render() } }

    private fun petPicker(box:LinearLayout,selected:Long):Spinner {
        val list=pets(); val spinner=Spinner(this); spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,list.map { it.name })
        val ix=list.indexOfFirst { it.id==selected }; if(ix>=0) spinner.setSelection(ix); box.addView(spinner); return spinner
    }
    private fun editCare(c:Care?) {
        if(pets().isEmpty()) { editPet(null); return }
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4) }; val pet=petPicker(box,c?.petId ?: pets().first().id)
        val kind=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Feeding","Walking","Grooming","Medication","Veterinary","Custom")); setSelection(listOf("Feeding","Walking","Grooming","Medication","Veterinary","Custom").indexOf(c?.kind).coerceAtLeast(0)); box.addView(this) }
        val detail=input(tr("Amount, duration or instructions","Количество, продолжительность или инструкции"),c?.detail ?: "")
        val due=input(tr("Date/time: YYYY-MM-DD HH:mm","Дата/время: ГГГГ-ММ-ДД ЧЧ:ММ"),c?.due ?: "")
        val repeat=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Once","Daily","Weekly")); setSelection(listOf("Once","Daily","Weekly").indexOf(c?.repeat).coerceAtLeast(0)); box.addView(this) }
        listOf(detail,due).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle(if(c==null) tr("New care routine","Новая задача ухода") else tr("Edit care routine","Изменить задачу")).setView(box).setNegativeButton(tr("Cancel","Отмена"),null).setPositiveButton(tr("Save","Сохранить")) { _,_->
            if(due.text.isBlank() || parseDate(due.text.toString())==null) { toast(tr("Use YYYY-MM-DD or YYYY-MM-DD HH:mm.","Используйте формат YYYY-MM-DD или YYYY-MM-DD HH:mm.")); return@setPositiveButton }
            val v=Care(c?.id ?: id(),pets()[pet.selectedItemPosition].id,kind.selectedItem.toString(),detail.text.toString(),due.text.toString(),repeat.selectedItem.toString(),c?.done ?: false)
            saveCare(if(c==null) cares()+v else cares().map { if(it.id==c.id) v else it }); render()
        }.show()
    }
    private fun editVisit(v:Visit?) {
        if(pets().isEmpty()) { editPet(null); return }
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4) }; val pet=petPicker(box,v?.petId ?: pets().first().id)
        val clinic=input(tr("Clinic / veterinarian","Клиника / ветеринар"),v?.clinic ?: ""); val date=input(tr("Appointment date (YYYY-MM-DD)","Дата приёма (YYYY-MM-DD)"),v?.date ?: "")
        val reason=input(tr("Reason / treatment","Причина / лечение"),v?.reason ?: ""); val notes=input(tr("Outcome / follow-up notes","Результат / рекомендации"),v?.notes ?: "")
        listOf(clinic,date,reason,notes).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle(if(v==null) tr("Veterinary record","Запись ветеринара") else tr("Edit veterinary record","Изменить запись")).setView(box).setNegativeButton(tr("Cancel","Отмена"),null).setPositiveButton(tr("Save","Сохранить")) { _,_->
            if(date.text.isBlank()) { toast(tr("Appointment date is required.","Укажите дату приёма.")); return@setPositiveButton }
            val item=Visit(v?.id ?: id(),pets()[pet.selectedItemPosition].id,clinic.text.toString(),date.text.toString(),reason.text.toString(),notes.text.toString())
            saveVisits(if(v==null) visits()+item else visits().map { if(it.id==v.id) item else it }); render()
        }.show()
    }

    private fun exportBackup() {
        val json=JSONObject().put("format",BackupFormat.FORMAT).put("version",BackupFormat.VERSION).put("exportedAt",SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",Locale.US).format(Date())).put("pets",encodePets(pets())).put("care",encodeCare(cares())).put("visits",encodeVisits(visits())).toString(2)
        val i=Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"PawRoutine-backup.json"); startActivityForResult(i,51); pendingExport=json
    }
    private var pendingExport:String?=null
    private fun importBackup() { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),52) }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data); if(resultCode!=RESULT_OK || data?.data==null) return
        try {
            if(requestCode==51) { contentResolver.openOutputStream(data.data!!)?.use { it.write((pendingExport ?: return).toByteArray(Charsets.UTF_8)) }; toast(tr("Backup exported.","Резервная копия экспортирована.")); pendingExport=null }
            if(requestCode==52) {
                val raw=contentResolver.openInputStream(data.data!!)?.bufferedReader()?.use { it.readText() } ?: throw Exception("empty")
                require(raw.length<=5_000_000) { "backup too large" }
                val obj=JSONObject(raw)
                require(obj.getString("format")==BackupFormat.FORMAT && obj.getInt("version")==BackupFormat.VERSION)
                val newPets=obj.getJSONArray("pets"); val newCare=obj.getJSONArray("care"); val newVisits=obj.getJSONArray("visits")
                val petIds=mutableSetOf<Long>(); val careIds=mutableSetOf<Long>(); val visitIds=mutableSetOf<Long>()
                for(i in 0 until newPets.length()) {
                    val p=newPets.getJSONObject(i); val id=p.getLong("id")
                    require(id>0 && petIds.add(id) && p.getString("name").isNotBlank() && p.getString("species").isNotBlank())
                }
                for(i in 0 until newCare.length()) {
                    val c=newCare.getJSONObject(i); val id=c.getLong("id"); val petId=c.getLong("petId")
                    require(id>0 && careIds.add(id) && petId in petIds)
                    require(c.getString("kind").isNotBlank() && parseDate(c.getString("due"))!=null)
                    require(c.optString("repeat","Once") in listOf("Once","Daily","Weekly"))
                    require(c.has("done") && c.get("done") is Boolean)
                }
                for(i in 0 until newVisits.length()) {
                    val v=newVisits.getJSONObject(i); val id=v.getLong("id")
                    require(id>0 && visitIds.add(id) && v.getLong("petId") in petIds && v.getString("date").isNotBlank())
                }
                val editor=prefs.edit().putString("pets",newPets.toString()).putString("care",newCare.toString()).putString("visits",newVisits.toString())
                require(editor.commit()) { "could not persist backup" }
                CareAlarmScheduler.scheduleAll(this); render(); toast(tr("Backup restored.","Резервная копия восстановлена."))
            }
        } catch(e:Exception) { toast(tr("Could not read this backup file.","Не удалось прочитать файл резервной копии.")) }
    }
    private fun toast(t:String) { Toast.makeText(this,t,Toast.LENGTH_LONG).show() }
}

class CareReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val manager=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26) manager.createNotificationChannel(NotificationChannel("care_reminders","Care reminders",NotificationManager.IMPORTANCE_DEFAULT))
        val title=intent.getStringExtra("task") ?: "Care reminder"; val pet=intent.getStringExtra("pet") ?: "Pet"; val detail=intent.getStringExtra("detail") ?: ""
        val notification=if(Build.VERSION.SDK_INT>=26) Notification.Builder(context,"care_reminders") else Notification.Builder(context)
        val careId=intent.getLongExtra("careId",-1L)
        manager.notify(if(careId>0) careId.hashCode() else (System.currentTimeMillis()%Int.MAX_VALUE).toInt(),notification.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("$title • $pet").setContentText(detail.ifBlank { "Time for your pet's routine" }).setAutoCancel(true).build())
        if(careId>0) {
            val prefs=context.getSharedPreferences("pawroutine_data",Context.MODE_PRIVATE)
            val rows=JSONArray(prefs.getString("care","[]"))
            for(i in 0 until rows.length()) {
                val row=rows.getJSONObject(i)
                if(row.optLong("id")==careId && !row.optBoolean("done")) {
                    val repeat=row.optString("repeat","Once")
                    val next=CareSchedule.nextDueMillis(row.optString("due"),repeat,System.currentTimeMillis())
                    if(next!=null) {
                        row.put("due",CareSchedule.formatDue(next))
                        prefs.edit().putString("care",rows.toString()).apply()
                        CareAlarmScheduler.scheduleOne(context,row)
                    }
                    break
                }
            }
        }
    }
}

class CareBootReceiver : BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_MY_PACKAGE_REPLACED)
            CareAlarmScheduler.scheduleAll(context)
    }
}
