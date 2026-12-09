package com.pawroutine.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Pet(val id: Long, val name: String, val species: String, val breed: String, val birth: String, val notes: String)
data class Care(val id: Long, val petId: Long, val kind: String, val detail: String, val due: String, val repeat: String, val done: Boolean)
data class Visit(val id: Long, val petId: Long, val clinic: String, val date: String, val reason: String, val notes: String)

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("pawroutine_data", Context.MODE_PRIVATE) }
    private var russian = false
    private lateinit var content: LinearLayout
    private val navy = Color.rgb(25, 39, 57)
    private val teal = Color.rgb(35, 151, 137)
    private val coral = Color.rgb(236, 119, 105)
    private val ivory = Color.rgb(250, 248, 241)

    private fun s(en: String, ru: String) = if (russian) ru else en
    private fun pets(): MutableList<Pet> {
        val a = JSONArray(prefs.getString("pets", "[]"))
        return MutableList(a.length()) { i -> a.getJSONObject(i).let { Pet(it.getLong("id"), it.getString("name"), it.optString("species"), it.optString("breed"), it.optString("birth"), it.optString("notes")) } }
    }
    private fun cares(): MutableList<Care> {
        val a = JSONArray(prefs.getString("care", "[]"))
        return MutableList(a.length()) { i -> a.getJSONObject(i).let { Care(it.getLong("id"), it.getLong("petId"), it.getString("kind"), it.optString("detail"), it.optString("due"), it.optString("repeat"), it.optBoolean("done")) } }
    }
    private fun visits(): MutableList<Visit> {
        val a = JSONArray(prefs.getString("visits", "[]"))
        return MutableList(a.length()) { i -> a.getJSONObject(i).let { Visit(it.getLong("id"), it.getLong("petId"), it.optString("clinic"), it.optString("date"), it.optString("reason"), it.optString("notes")) } }
    }
    private fun savePets(list: List<Pet>) = prefs.edit().putString("pets", JSONArray().apply { list.forEach { put(JSONObject().put("id",it.id).put("name",it.name).put("species",it.species).put("breed",it.breed).put("birth",it.birth).put("notes",it.notes)) } }.toString()).apply()
    private fun saveCares(list: List<Care>) = prefs.edit().putString("care", JSONArray().apply { list.forEach { put(JSONObject().put("id",it.id).put("petId",it.petId).put("kind",it.kind).put("detail",it.detail).put("due",it.due).put("repeat",it.repeat).put("done",it.done)) } }.toString()).apply()
    private fun saveVisits(list: List<Visit>) = prefs.edit().putString("visits", JSONArray().apply { list.forEach { put(JSONObject().put("id",it.id).put("petId",it.petId).put("clinic",it.clinic).put("date",it.date).put("reason",it.reason).put("notes",it.notes)) } }.toString()).apply()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        russian = prefs.getBoolean("russian", false)
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(ivory) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 22, 22, 18); setBackgroundColor(navy) }
        header.addView(TextView(this).apply { text = "🐾 PawRoutine"; textSize = 27f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        header.addView(TextView(this).apply { text = s("Every paw. Every routine. Every day.","Каждой лапе. Каждый день. Каждая забота."); textSize = 13f; setTextColor(Color.rgb(216,230,228)) })
        val language = Button(this).apply { text = if (russian) "English" else "Русский"; setOnClickListener { russian = !russian; prefs.edit().putBoolean("russian",russian).apply(); render() } }
        header.addView(language)
        root.addView(header)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18,16,18,24) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)

        val allPets = pets()
        val due = cares().count { !it.done }
        val upcoming = visits().size
        content.addView(section(s("Today at a glance","Сегодня")))
        content.addView(infoCard("🐾  ${allPets.size}  "+s("pets in your family","питомцев в семье")+"     •     ⏰  $due "+s("care tasks","задач ухода")+"     •     🩺  $upcoming "+s("vet records","записей к ветеринару")))
        content.addView(section(s("Your pets","Ваши питомцы")))
        if (allPets.isEmpty()) content.addView(infoCard(s("No pets yet. Add your first companion to get started.","Питомцев пока нет. Добавьте первого друга.")))
        allPets.forEach { p ->
            content.addView(infoCard("🐾  ${p.name}  •  ${p.species}${if(p.breed.isBlank()) "" else " / ${p.breed}"}\n${if(p.birth.isBlank()) "" else s("Birthday: ","Дата рождения: ")+p.birth}\n${p.notes}"))
        }
        content.addView(actionButton(s("＋ Add a pet","＋ Добавить питомца"), teal) { addPet() })
        content.addView(section(s("Care planner","План ухода")))
        val petMap = allPets.associateBy { it.id }
        val tasks = cares().sortedBy { it.due }
        if (tasks.isEmpty()) content.addView(infoCard(s("No care tasks planned. Add feeding, walks, grooming or medication reminders.","Планов пока нет. Добавьте кормление, прогулки, груминг или лекарства.")))
        tasks.forEach { c ->
            val pet = petMap[c.petId]?.name ?: s("Unknown pet","Неизвестный питомец")
            content.addView(infoCard("${if(c.done) "✓" else "◷"}  ${c.kind} — $pet\n${c.detail}\n${s("Due: ","Срок: ")}${c.due}  •  ${c.repeat}"))
            if (!c.done) content.addView(actionButton(s("Mark complete","Отметить выполненным"), teal) { saveCares(cares().map { if(it.id==c.id) it.copy(done=true) else it }); render() })
        }
        content.addView(actionButton(s("＋ Add care reminder","＋ Добавить напоминание"), coral) { addCare() })
        content.addView(section(s("Veterinary records","Ветеринарные записи")))
        val visitsList = visits().sortedByDescending { it.date }
        if (visitsList.isEmpty()) content.addView(infoCard(s("Keep appointments, clinic details and visit notes together.","Храните даты приёмов, клиники и заметки в одном месте.")))
        visitsList.forEach { v -> content.addView(infoCard("🩺  ${petMap[v.petId]?.name ?: "—"} • ${v.date}\n${v.clinic}\n${v.reason}\n${v.notes}")) }
        content.addView(actionButton(s("＋ Add vet record","＋ Добавить запись ветеринара"), teal) { addVisit() })
        content.addView(section(s("Your data","Ваши данные")))
        content.addView(actionButton(s("Export backup","Экспорт резервной копии"), navy) { exportBackup() })
        content.addView(TextView(this).apply { text = s("Private, offline-first storage on this device. Export a backup before changing devices.","Личные данные хранятся на устройстве. Экспортируйте резервную копию перед сменой устройства."); textSize=12f; setTextColor(Color.DKGRAY); setPadding(8,12,8,12) })
    }

    private fun section(text: String) = TextView(this).apply { this.text=text; textSize=19f; setTextColor(navy); typeface=Typeface.DEFAULT_BOLD; setPadding(4,20,4,9) }
    private fun infoCard(text: String) = TextView(this).apply { this.text=text; textSize=15f; setTextColor(navy); setPadding(16,14,16,14); setBackgroundColor(Color.WHITE); elevation=2f; val lp=LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=9; layoutParams=lp }
    private fun actionButton(text: String, color: Int, click: () -> Unit) = Button(this).apply { this.text=text; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(color)); setOnClickListener { click() }; val lp=LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=7; layoutParams=lp }

    private fun field(hint: String) = EditText(this).apply { this.hint=hint; textSize=16f; setSingleLine(true) }
    private fun choosePet(): Pet? {
        val list=pets()
        if(list.isEmpty()) { AlertDialog.Builder(this).setMessage(s("Add a pet first.","Сначала добавьте питомца.")).setPositiveButton("OK",null).show(); return null }
        var selected=0
        AlertDialog.Builder(this).setTitle(s("Choose pet","Выберите питомца")).setSingleChoiceItems(list.map { it.name }.toTypedArray(),0) { _,which -> selected=which }.setNegativeButton(s("Cancel","Отмена"),null).setPositiveButton(s("Continue","Продолжить")) { _,_ -> }.show()
        return list[selected]
    }

    private fun addPet() {
        val name=field(s("Pet name *","Кличка *")); val species=field(s("Species (dog, cat, rabbit...)","Вид (собака, кошка, кролик...)")); val breed=field(s("Breed (optional)","Порода (необязательно)")); val birth=field(s("Birthday / adoption date","Дата рождения / усыновления")); val notes=field(s("Notes, allergies, preferences","Заметки, аллергии, особенности"))
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4); listOf(name,species,breed,birth,notes).forEach { addView(it) } }
        AlertDialog.Builder(this).setTitle(s("Add a pet","Добавить питомца")).setView(box).setNegativeButton(s("Cancel","Отмена"),null).setPositiveButton(s("Save","Сохранить")) { _,_ ->
            if(name.text.isNotBlank() && species.text.isNotBlank()) { savePets(pets().apply { add(Pet(System.currentTimeMillis(),name.text.toString().trim(),species.text.toString().trim(),breed.text.toString(),birth.text.toString(),notes.text.toString())) }); render() }
            else Toast.makeText(this,s("Name and species are required.","Укажите кличку и вид."),Toast.LENGTH_LONG).show()
        }.show()
    }

    private fun addCare() {
        val list=pets(); if(list.isEmpty()) { addPet(); return }
        val name=field(s("Task: Feeding / Walk / Grooming / Medication","Задача: Кормление / Прогулка / Груминг / Лекарство")); val detail=field(s("Details / amount / instructions","Подробности / количество / инструкции")); val due=field(s("Due date and time (e.g. 2026-12-10 08:00)","Дата и время (например, 2026-12-10 08:00)")); val repeat=field(s("Repeat (Once / Daily / Weekly)","Повтор (Один раз / Ежедневно / Еженедельно)"))
        var index=0
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4) }
        val spinner=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,list.map { it.name }); box.addView(this) }
        listOf(name,detail,due,repeat).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle(s("New care reminder","Новое напоминание")).setView(box).setNegativeButton(s("Cancel","Отмена"),null).setPositiveButton(s("Save","Сохранить")) { _,_ ->
            if(name.text.isNotBlank() && due.text.isNotBlank()) { saveCares(cares().apply { add(Care(System.currentTimeMillis(),list[spinner.selectedItemPosition].id,name.text.toString(),detail.text.toString(),due.text.toString(),repeat.text.toString().ifBlank { "Once" },false)) }); render() }
            else Toast.makeText(this,s("Task and due date are required.","Укажите задачу и срок."),Toast.LENGTH_LONG).show()
        }.show()
    }

    private fun addVisit() {
        val list=pets(); if(list.isEmpty()) { addPet(); return }
        val clinic=field(s("Clinic / veterinarian","Клиника / ветеринар")); val date=field(s("Appointment date","Дата приёма")); val reason=field(s("Reason / treatment","Причина / лечение")); val notes=field(s("Outcome / follow-up notes","Результат / дальнейшие рекомендации"))
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(20,4,20,4) }
        val spinner=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,list.map { it.name }); box.addView(this) }
        listOf(clinic,date,reason,notes).forEach { box.addView(it) }
        AlertDialog.Builder(this).setTitle(s("Veterinary record","Запись ветеринара")).setView(box).setNegativeButton(s("Cancel","Отмена"),null).setPositiveButton(s("Save","Сохранить")) { _,_ ->
            if(date.text.isNotBlank()) { saveVisits(visits().apply { add(Visit(System.currentTimeMillis(),list[spinner.selectedItemPosition].id,clinic.text.toString(),date.text.toString(),reason.text.toString(),notes.text.toString())) }); render() }
            else Toast.makeText(this,s("Appointment date is required.","Укажите дату приёма."),Toast.LENGTH_LONG).show()
        }.show()
    }

    private fun exportBackup() {
        val backup=JSONObject().put("format","PawRoutineBackup").put("version",1).put("exportedAt",SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ",Locale.US).format(Date())).put("pets",JSONArray(prefs.getString("pets","[]"))).put("care",JSONArray(prefs.getString("care","[]"))).put("visits",JSONArray(prefs.getString("visits","[]"))).toString(2)
        val intent=Intent(Intent.ACTION_SEND).apply { type="application/json"; putExtra(Intent.EXTRA_SUBJECT,"PawRoutine backup"); putExtra(Intent.EXTRA_TEXT,backup) }
        startActivity(Intent.createChooser(intent,s("Export backup","Экспорт резервной копии")))
    }
}
