package es.laloma729.mijornada

import android.app.DatePickerDialog
import android.os.Build
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Bg = Color(0xFF1B100A)
private val Panel = Color(0xFF321A0D)
private val Panel2 = Color(0xFF4A260F)
private val Purple = Color(0xFFFF7A00)
private val ComicYellow = Color(0xFFFFD34E)
private val White = Color(0xFFFFF8EE)
private val Soft = Color(0xFFFFDDB8)
private val Green = Color(0xFFB9F6CA)
private val es = Locale("es", "ES")
private val displayDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", es)
private fun dateLabel(value: String): String = try { LocalDate.parse(value).format(displayDate) } catch (_: Exception) { value }
private fun todayIso(): String = LocalDate.now().toString()

data class ShiftRecord(val id: Long, val date: String, val entryDate: String, val place: String, val start1: String, val end1: String, val start2: String, val end2: String, val minutes: Int, val rate: Double, val advance: Double)
data class WorkNotice(val id: Long, val date: String, val planned: String, val actual: String, val place: String)

class WorkDb(context: Context) : SQLiteOpenHelper(context, "mi_jornada_v2.db", null, 2) {
    override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
        db.execSQL("CREATE TABLE shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL, entry_date TEXT NOT NULL, place TEXT NOT NULL, start1 TEXT NOT NULL, end1 TEXT NOT NULL, start2 TEXT NOT NULL, end2 TEXT NOT NULL, minutes INTEGER NOT NULL, rate REAL NOT NULL, advance REAL NOT NULL)")
        db.execSQL("CREATE TABLE notices(id INTEGER PRIMARY KEY AUTOINCREMENT, date TEXT NOT NULL UNIQUE, planned TEXT NOT NULL, actual TEXT NOT NULL DEFAULT '', place TEXT NOT NULL)")
    }
    override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE shifts ADD COLUMN entry_date TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE shifts SET entry_date = date WHERE entry_date = ''")
        }
    }
    fun saveShift(date:String, entryDate:String, place:String, s1:String, e1:String, s2:String, e2:String, minutes:Int, rate:Double, advance:Double) {
        val v=ContentValues().apply { put("date",date); put("entry_date",entryDate); put("place",place); put("start1",s1); put("end1",e1); put("start2",s2); put("end2",e2); put("minutes",minutes); put("rate",rate); put("advance",advance) }
        writableDatabase.insert("shifts",null,v)
    }
    fun shifts():List<ShiftRecord> = readableDatabase.rawQuery("SELECT id,date,place,start1,end1,start2,end2,minutes,rate,advance,entry_date FROM shifts ORDER BY date DESC,id DESC",null).use { c -> buildList { while(c.moveToNext()) add(ShiftRecord(c.getLong(0),c.getString(1),c.getString(10).ifBlank { c.getString(1) },c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getString(6),c.getInt(7),c.getDouble(8),c.getDouble(9))) } }
    fun saveNotice(date:String, planned:String, place:String) {
        val v=ContentValues().apply { put("date",date); put("planned",planned); put("place",place) }
        writableDatabase.insertWithOnConflict("notices",null,v,android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun updateActual(date:String, actual:String) { writableDatabase.update("notices",ContentValues().apply { put("actual",actual) },"date=?", arrayOf(date)) }
    fun notices():List<WorkNotice> = readableDatabase.rawQuery("SELECT * FROM notices ORDER BY date",null).use { c -> buildList { while(c.moveToNext()) add(WorkNotice(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4))) } }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 410)
        setContent { MiJornadaApp(WorkDb(this)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiJornadaApp(db: WorkDb) {
    var tab by remember { mutableIntStateOf(0) }
    var date by remember { mutableStateOf(todayIso()) }
    var entryDate by remember { mutableStateOf(todayIso()) }
    var place by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("10") }
    var advance by remember { mutableStateOf("0") }
    var h1i by remember { mutableStateOf("09") }; var m1i by remember { mutableStateOf("00") }
    var h1f by remember { mutableStateOf("17") }; var m1f by remember { mutableStateOf("00") }
    var h2i by remember { mutableStateOf("") }; var m2i by remember { mutableStateOf("00") }
    var h2f by remember { mutableStateOf("") }; var m2f by remember { mutableStateOf("00") }
    var noticeDate by remember { mutableStateOf(todayIso()) }
    var plannedH by remember { mutableStateOf("13") }; var plannedM by remember { mutableStateOf("00") }
    var noticePlace by remember { mutableStateOf("") }
    var actualH by remember { mutableStateOf("13") }; var actualM by remember { mutableStateOf("00") }
    var actualDate by remember { mutableStateOf(todayIso()) }
    var selectedDate by remember { mutableStateOf(todayIso()) }
    var records by remember { mutableStateOf(db.shifts()) }
    var notices by remember { mutableStateOf(db.notices()) }
    var message by remember { mutableStateOf("") }
    val context= LocalContext.current
    fun refresh() { records=db.shifts(); notices=db.notices() }
    val mins1=duration(h1i,m1i,h1f,m1f)
    val mins2=duration(h2i,m2i,h2f,m2f)
    val total=mins1+mins2
    val hourly=rate.replace(",",".").toDoubleOrNull() ?: 0.0
    val earned=total/60.0*hourly
    val advanceValue=advance.replace(",",".").toDoubleOrNull() ?: 0.0
    val monthPrefix=selectedDate.take(7)
    val monthRecords=records.filter { it.date.startsWith(monthPrefix) }
    val monthMinutes=monthRecords.sumOf { it.minutes }
    val monthEarned=monthRecords.sumOf { it.minutes/60.0*it.rate }
    val monthAdvance=monthRecords.sumOf { it.advance }
    val dayRecords=records.filter { it.date==selectedDate }
    MaterialTheme(colorScheme=darkColorScheme(primary=Purple,secondary=ComicYellow,background=Bg,surface=Panel,onSurface=White)) {
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.fondo_jornada),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.92f
            )
            Box(Modifier.fillMaxSize().background(Color(0x221B100A)))
            Scaffold(containerColor=Color.Transparent, bottomBar={
            NavigationBar(containerColor=Color(0xB8241209), tonalElevation=0.dp, modifier=Modifier.height(68.dp)) {
                listOf("Jornada","Avisos","Resumen","Historial").forEachIndexed { index, label ->
                    NavigationBarItem(selected=tab==index,onClick={tab=index;message=""},icon={},label={Text(label,fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1,color=White)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Color(0xFF1B100A),selectedTextColor=ComicYellow,unselectedTextColor=White,indicatorColor=ComicYellow))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal=12.dp, vertical=8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("MI JORNADA LABORAL",color=ComicYellow,fontSize=15.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp)
                Text("¡Tus horas, tus cuentas y todo bajo control! 💥",color=White,fontSize=13.sp,fontWeight=FontWeight.Bold)
                Text(listOf("¡A TRABAJAR! 💥","AVISOS Y ALARMAS ⏰","RESUMEN MENSUAL 🏆","MI HISTORIAL 📅")[tab],color=ComicYellow,fontSize=24.sp,fontWeight=FontWeight.Black)
                when(tab) {
                    0 -> {
                        CardBox {
                            Text("FECHA DE ENTRADA",color=ComicYellow,fontWeight=FontWeight.Black)
                            DateButton(entryDate) { pickDate(context,entryDate) { entryDate=it } }
                            Text("FECHA DEL TRABAJO",color=ComicYellow,fontWeight=FontWeight.Black)
                            DateButton(date) { pickDate(context,date) { date=it } }
                            Field("Restaurante",place,{place=it},"Nombre del restaurante")
                            Field("Precio por hora (€)",rate,{rate=it},"Ej. 10,50",true)
                            HorizontalLine()
                            Text("TURNO 1 💥",color=ComicYellow,fontSize=18.sp,fontWeight=FontWeight.Black)
                            TimePair("Entrada",h1i,m1i,{h1i=it},{m1i=it})
                            TimePair("Salida",h1f,m1f,{h1f=it},{m1f=it})
                            Text("Duración: ${durationLabel(mins1)}",color=White,fontWeight=FontWeight.SemiBold)
                            HorizontalLine()
                            Text("TURNO 2 · OPCIONAL",color=ComicYellow,fontSize=18.sp,fontWeight=FontWeight.Black)
                            Text("Déjalo vacío si haces turno corrido.",color=Soft,fontSize=12.sp)
                            TimePair("Segunda entrada",h2i,m2i,{h2i=it},{m2i=it},true)
                            TimePair("Segunda salida",h2f,m2f,{h2f=it},{m2f=it},true)
                            Text("Duración: ${durationLabel(mins2)}",color=White,fontWeight=FontWeight.SemiBold)
                            HorizontalLine()
                            Field("Dinero recibido a cuenta (€)",advance,{advance=it},"Ej. 20",true)
                        }
                        CardBox {
                            Text("RESULTADO DE LA JORNADA 🏆",color=ComicYellow,fontWeight=FontWeight.Black)
                            BigValue("Horas trabajadas",durationLabel(total))
                            BigValue("Dinero generado",money(earned))
                            BigValue("Anticipo",money(advanceValue))
                            BigValue("Pendiente de cobrar",money(earned-advanceValue))
                            Button(onClick={
                                if(total<=0 || (h2i.isNotBlank()!=h2f.isNotBlank())) message="Completa correctamente las entradas y salidas."
                                else {
                                    val savedDate = date
                                    val savedEntryDate = entryDate
                                    db.saveShift(savedDate,savedEntryDate,place.ifBlank{"Sin indicar"},time(h1i,m1i),time(h1f,m1f),if(h2i.isBlank()) "" else time(h2i,m2i),if(h2f.isBlank()) "" else time(h2f,m2f),total,hourly,advanceValue)
                                    refresh()
                                    selectedDate = savedDate
                                    tab = 2
                                    date = todayIso()
                                    entryDate = todayIso()
                                    place = ""
                                    advance = "0"
                                    h1i = "09"; m1i = "00"; h1f = "17"; m1f = "00"
                                    h2i = ""; m2i = "00"; h2f = ""; m2f = "00"
                                    message = ""
                                }
                            },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("GUARDAR JORNADA",color=White,fontWeight=FontWeight.Bold) }
                            if(message.isNotBlank()) Text(message,color=Green)
                        }
                    }
                    1 -> {
                        CardBox {
                            Text("MARCAR DÍA AVISADO ⏰",color=ComicYellow,fontWeight=FontWeight.Black,fontSize=18.sp)
                            Text("Elige el día y la hora prevista de entrada.",color=Soft,fontSize=13.sp)
                            DateButton(noticeDate) { pickDate(context,noticeDate) { noticeDate=it } }
                            Text("HORA PREVISTA DE ENTRADA",color=White,fontWeight=FontWeight.SemiBold)
                            TimePair("Entrada prevista",plannedH,plannedM,{plannedH=it},{plannedM=it})
                            Field("Restaurante",noticePlace,{noticePlace=it},"Nombre del restaurante")
                            Button(onClick={db.saveNotice(noticeDate,time(plannedH,plannedM),noticePlace);AlarmScheduler.schedule(context,noticeDate,time(plannedH,plannedM),noticePlace);refresh();message="Aviso guardado y alarma programada."},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("GUARDAR AVISO",color=White) }
                            if(message.isNotBlank()) Text(message,color=Green)
                        }
                        CardBox {
                            Text("REGISTRAR ENTRADA REAL",color=ComicYellow,fontSize=18.sp,fontWeight=FontWeight.Black)
                            Text("Selecciona el aviso y apunta cuándo has entrado realmente.",color=Soft,fontSize=13.sp)
                            if(notices.isEmpty()) Text("Todavía no tienes avisos guardados.",color=Soft)
                            else {
                                var expanded by remember { mutableStateOf(false) }
                                var chosen by remember { mutableStateOf(notices.first().date) }
                                ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}) {
                                    OutlinedTextField(value=dateLabel(chosen),onValueChange={},readOnly=true,label={Text("Día avisado")},modifier=Modifier.menuAnchor().fillMaxWidth(),colors=fieldColors())
                                    ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) { notices.forEach { n -> DropdownMenuItem(text={Text("${dateLabel(n.date)} · ${n.place}")},onClick={chosen=n.date;actualDate=n.date;expanded=false}) } }
                                }
                                val chosenNotice=notices.firstOrNull { it.date==chosen }
                                Text("Prevista: ${chosenNotice?.planned ?: "--:--"}",color=Soft)
                                TimePair("Hora real de entrada",actualH,actualM,{actualH=it},{actualM=it})
                                Button(onClick={db.updateActual(chosen,time(actualH,actualM));AlarmScheduler.cancel(context,chosen);refresh();message="Entrada real guardada."},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Purple)) { Text("GUARDAR ENTRADA REAL",color=White) }
                            }
                            notices.forEach { n ->
                                Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Text(dateLabel(n.date),color=White,fontWeight=FontWeight.Bold); Text("${n.place} · Prevista ${n.planned}",color=Soft,fontSize=12.sp) }
                                    Text(if(n.actual.isBlank()) "Pendiente" else "Entraste ${n.actual}",color=Green,fontSize=12.sp)
                                }
                            }
                        }
                    }
                    2 -> {
                        CardBox {
                            Text("RESUMEN DE ${monthPrefix.substring(5,7)}/${monthPrefix.substring(0,4)}",color=ComicYellow,fontWeight=FontWeight.Black)
                            BigValue("Días trabajados",monthRecords.map{it.date}.distinct().size.toString())
                            BigValue("Horas trabajadas",durationLabel(monthMinutes))
                            BigValue("Dinero generado",money(monthEarned))
                            BigValue("Anticipos",money(monthAdvance))
                            BigValue("Pendiente de cobrar",money(monthEarned-monthAdvance))
                        }
                        CardBox {
                            Text("CONSULTAR UN DÍA",color=ComicYellow,fontSize=18.sp,fontWeight=FontWeight.Black)
                            Text("Elige cualquier fecha para ver todos sus datos.",color=Soft,fontSize=13.sp)
                            DateButton(selectedDate) { pickDate(context,selectedDate) { selectedDate=it } }
                            if(dayRecords.isEmpty()) Text("No hay jornadas guardadas el ${dateLabel(selectedDate)}.",color=Soft)
                            else dayRecords.forEach { r ->
                                HorizontalLine()
                                Text(dateLabel(r.date)+" · "+r.place,color=White,fontWeight=FontWeight.Bold)
                                Text("Fecha de entrada: ${dateLabel(r.entryDate)}",color=Soft,fontSize=12.sp)
                                BigValue("Turno 1","${r.start1} – ${r.end1}")
                                if(r.start2.isNotBlank()) BigValue("Turno 2","${r.start2} – ${r.end2}")
                                BigValue("Horas trabajadas",durationLabel(r.minutes))
                                BigValue("Tarifa por hora",money(r.rate))
                                BigValue("Dinero generado",money(r.minutes/60.0*r.rate))
                                BigValue("Anticipo",money(r.advance))
                                BigValue("Pendiente",money(r.minutes/60.0*r.rate-r.advance))
                            }
                        }
                        CardBox {
                            Text("DÍAS REGISTRADOS · ACCESO RÁPIDO",color=ComicYellow,fontWeight=FontWeight.Black)
                            records.map{it.date}.distinct().sortedDescending().forEach { d ->
                                Row(Modifier.fillMaxWidth().clickable { selectedDate=d }.padding(vertical=9.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                                    Text(dateLabel(d),color=White,fontWeight=FontWeight.SemiBold)
                                    Text("Consultar  ›",color=Soft)
                                }
                                HorizontalLine()
                            }
                            if(records.isEmpty()) Text("Todavía no has guardado jornadas.",color=Soft)
                        }
                    }
                    3 -> {
                        CardBox {
                            Text("HISTORIAL DE JORNADAS",color=ComicYellow,fontWeight=FontWeight.Black,fontSize=19.sp)
                            Text("Pulsa un día para abrir su resumen completo.",color=Soft,fontSize=13.sp)
                            val historyDates = records.map { it.date }.distinct().sortedDescending()
                            if (historyDates.isEmpty()) Text("Todavía no tienes días registrados.",color=Soft)
                            historyDates.forEach { day ->
                                val dayTotal = records.filter { it.date == day }.sumOf { it.minutes }
                                Row(Modifier.fillMaxWidth().clickable { selectedDate=day; tab=2 }.padding(vertical=10.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(dateLabel(day),color=White,fontWeight=FontWeight.Black,fontSize=16.sp)
                                        Text("Entrada: ${dateLabel(records.first { it.date == day }.entryDate)} · ${records.count { it.date == day }} registro(s)",color=Soft,fontSize=12.sp)
                                    }
                                    Text(durationLabel(dayTotal) + "  ›",color=ComicYellow,fontWeight=FontWeight.Black,fontSize=13.sp)
                                }
                                HorizontalLine()
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable private fun CardBox(content:@Composable ColumnScope.()->Unit) {
    Card(
        colors=CardDefaults.cardColors(containerColor=Color(0x99321A0D)),
        shape=RoundedCornerShape(24.dp),
        modifier=Modifier.fillMaxWidth(),
        elevation=CardDefaults.cardElevation(defaultElevation=10.dp),
        border=androidx.compose.foundation.BorderStroke(1.8.dp, ComicYellow.copy(alpha=0.92f))
    ) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}
@Composable private fun HorizontalLine() { HorizontalDivider(color=ComicYellow.copy(alpha=0.42f), thickness=1.dp) }
@Composable private fun BigValue(label:String,value:String) { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) { Text(label,color=Soft,fontSize=13.sp,modifier=Modifier.weight(1f)); Text(value,color=White,fontWeight=FontWeight.Bold,fontSize=15.sp) } }
@Composable private fun Field(label:String,value:String,onChange:(String)->Unit,placeholder:String,numeric:Boolean=false) { OutlinedTextField(value=value,onValueChange=onChange,label={Text(label,color=Soft)},placeholder={Text(placeholder,color=Soft.copy(alpha=.65f))},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text),modifier=Modifier.fillMaxWidth(),colors=fieldColors()) }
@Composable private fun fieldColors() = OutlinedTextFieldDefaults.colors(focusedTextColor=White,unfocusedTextColor=White,focusedContainerColor=Color(0xAA321A0D),unfocusedContainerColor=Color(0xAA321A0D),focusedBorderColor=ComicYellow,unfocusedBorderColor=ComicYellow.copy(alpha=.72f),focusedLabelColor=Soft,unfocusedLabelColor=Soft,cursorColor=White)
@Composable private fun TimePair(label:String,hour:String,minute:String,onHour:(String)->Unit,onMinute:(String)->Unit,optional:Boolean=false) {
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(label,color=White,fontWeight=FontWeight.SemiBold)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TimeDropdown("Hora",hour,(0..23).map{it.toString().padStart(2,'0')},onHour,Modifier.weight(1f),optional)
            TimeDropdown("Minutos",minute,(0..59).map{it.toString().padStart(2,'0')},onMinute,Modifier.weight(1f),false)
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun TimeDropdown(label:String,value:String,options:List<String>,onSelect:(String)->Unit,modifier:Modifier,allowBlank:Boolean) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it},modifier=modifier) {
        OutlinedTextField(value=if(value.isBlank()) "--" else value,onValueChange={},readOnly=true,label={Text(label,color=Soft,fontSize=12.sp)},textStyle=androidx.compose.ui.text.TextStyle(fontSize=22.sp,fontWeight=FontWeight.ExtraBold,color=White),modifier=Modifier.menuAnchor().fillMaxWidth(),colors=fieldColors(),singleLine=true)
        ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            if(allowBlank) DropdownMenuItem(text={Text("Sin segundo turno")},onClick={onSelect("");expanded=false})
            options.forEach { v -> DropdownMenuItem(text={Text(v)},onClick={onSelect(v);expanded=false}) }
        }
    }
}
@Composable private fun DateButton(value:String,onClick:()->Unit) { OutlinedButton(onClick=onClick,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.outlinedButtonColors(contentColor=White)) { Text(dateLabel(value),fontSize=16.sp,fontWeight=FontWeight.Bold) } }
private fun pickDate(context:Context,current:String,onPicked:(String)->Unit) {
    val selected = try { LocalDate.parse(current) } catch (_:Exception) { LocalDate.now() }
    DatePickerDialog(context,{_,y,m,d ->
        onPicked(String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d))
    },selected.year,selected.monthValue-1,selected.dayOfMonth).show()
}
private fun time(h:String,m:String)= "${h.padStart(2,'0')}:${m.padStart(2,'0')}"
private fun duration(h1:String,m1:String,h2:String,m2:String):Int {
    if(h1.isBlank()||h2.isBlank()) return 0
    val a=(h1.toIntOrNull()?:0)*60+(m1.toIntOrNull()?:0)
    val b=(h2.toIntOrNull()?:0)*60+(m2.toIntOrNull()?:0)
    return (b-a+1440)%1440
}
private fun durationLabel(minutes:Int)="${minutes/60} h ${(minutes%60).toString().padStart(2,'0')} min"
private fun money(value:Double)="%.2f €".format(Locale("es","ES"),value)
