package es.laloma729.mijornada

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFF101827)
private val Panel = Color(0xFF1B293B)
private val Mint = Color(0xFF4DE0B5)
private val Muted = Color(0xFF9AAABD)
private fun fecha(ms: Long) = SimpleDateFormat("EEE, d MMM · HH:mm", Locale("es", "ES")).format(Date(ms))
private fun duracion(ms: Long): String { val h=ms.coerceAtLeast(0)/3600000; val m=(ms.coerceAtLeast(0)/60000)%60; return "%02d:%02d".format(h,m) }
private fun tiempo(j: Jornada, now: Long): Long = ((j.fin ?: now)-j.inicio-j.pausaMs-(j.pausaInicio?.let { now-it } ?: 0L)).coerceAtLeast(0)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MiJornadaApp(JornadaDb(this)) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiJornadaApp(db: JornadaDb) {
 var activa by remember { mutableStateOf(db.activa()) }
 var lista by remember { mutableStateOf(db.todas()) }
 var servicio by remember { mutableStateOf("") }
 var cobro by remember { mutableStateOf("") }
 var notas by remember { mutableStateOf("") }
 var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
 var tab by remember { mutableIntStateOf(0) }
 var cierre by remember { mutableStateOf(false) }
 LaunchedEffect(Unit) { while (true) { ahora=System.currentTimeMillis(); delay(1000) } }
 fun actualizar() { activa=db.activa(); lista=db.todas() }
 val hoy=lista.filter { SimpleDateFormat("yyyyMMdd",Locale.getDefault()).format(Date(it.inicio))==SimpleDateFormat("yyyyMMdd",Locale.getDefault()).format(Date(ahora)) }
 val totalHoy=hoy.sumOf { tiempo(it,ahora) }
 val semana=lista.filter { ahora-it.inicio < 7L*86400000 }.sumOf { tiempo(it,ahora) }
 MaterialTheme(colorScheme=darkColorScheme(primary=Mint,background=Navy,surface=Panel,onSurface=Color.White)) {
  Scaffold(containerColor=Navy,bottomBar={
   NavigationBar(containerColor=Panel) {
    NavigationBarItem(tab==0,{tab=0},{Icon(Icons.Default.Timer,null)},label={Text("Jornada")})
    NavigationBarItem(tab==1,{tab=1},{Icon(Icons.Default.History,null)},label={Text("Historial")})
    NavigationBarItem(tab==2,{tab=2},{Icon(Icons.Default.BarChart,null)},label={Text("Resumen")})
   }
  }) { pad ->
   Column(Modifier.fillMaxSize().padding(pad).padding(horizontal=20.dp)) {
    Row(Modifier.fillMaxWidth().padding(top=22.dp,bottom=18.dp),verticalAlignment=Alignment.CenterVertically) {
     Column(Modifier.weight(1f)) {
      Text("MI JORNADA",color=Mint,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
      Text(listOf("Control diario","Historial","Tus números")[tab],color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold)
     }
     Icon(Icons.Default.CalendarMonth,null,tint=Muted,modifier=Modifier.size(28.dp))
    }
    when(tab) {
     0 -> {
      Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth()) {
       Column(Modifier.padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Text(if(activa==null) "TIEMPO TRABAJADO HOY" else if(activa?.pausaInicio!=null) "PAUSA EN CURSO" else "JORNADA EN CURSO",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(10.dp)); Text(duracion(totalHoy),color=Mint,fontSize=48.sp,fontWeight=FontWeight.Bold); Text(fecha(ahora),color=Muted,fontSize=13.sp)
        Spacer(Modifier.height(20.dp))
        if(activa==null) {
         OutlinedTextField(servicio,{servicio=it},Modifier.fillMaxWidth(),label={Text("Servicio o actividad")},placeholder={Text("Ej. Reparto, mantenimiento…")},singleLine=true)
         Spacer(Modifier.height(14.dp))
         Button(onClick={db.iniciar(servicio.trim());servicio="";actualizar()},modifier=Modifier.fillMaxWidth().height(54.dp),colors=ButtonDefaults.buttonColors(containerColor=Mint),shape=RoundedCornerShape(16.dp)) {
          Icon(Icons.Default.PlayArrow,null,tint=Navy); Spacer(Modifier.width(8.dp)); Text("INICIAR JORNADA",color=Navy,fontWeight=FontWeight.Bold)
         }
        } else {
         Text("Inicio: "+fecha(activa!!.inicio),color=Muted,fontSize=13.sp); Spacer(Modifier.height(16.dp))
         Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick={db.pausa(activa!!.id,activa!!.pausaInicio);actualizar()},modifier=Modifier.weight(1f)) {
           Icon(if(activa!!.pausaInicio==null) Icons.Default.Pause else Icons.Default.PlayArrow,null); Spacer(Modifier.width(6.dp)); Text(if(activa!!.pausaInicio==null) "Pausar" else "Reanudar")
          }
          Button(onClick={cierre=true},modifier=Modifier.weight(1f),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFFE36D75))) {
           Icon(Icons.Default.Stop,null); Spacer(Modifier.width(6.dp)); Text("Finalizar")
          }
         }
        }
       }
      }
      Spacer(Modifier.height(18.dp))
      Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { StatCard("HOY",duracion(totalHoy),Modifier.weight(1f)); StatCard("ÚLTIMOS 7 DÍAS",duracion(semana),Modifier.weight(1f)) }
      Spacer(Modifier.height(18.dp)); Text("ÚLTIMOS REGISTROS",color=Muted,fontSize=12.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.height(8.dp))
      if(lista.isEmpty()) Text("Tus jornadas aparecerán aquí al registrar la primera.",color=Muted) else lista.take(3).forEach { JornadaRow(it) }
     }
     1 -> if(lista.isEmpty()) Text("Todavía no hay jornadas guardadas.",color=Muted) else LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) { items(lista,key={it.id}) { JornadaRow(it) } }
     else -> {
      StatCard("HORAS · HOY",duracion(totalHoy),Modifier.fillMaxWidth()); Spacer(Modifier.height(12.dp))
      StatCard("HORAS · ÚLTIMOS 7 DÍAS",duracion(semana),Modifier.fillMaxWidth()); Spacer(Modifier.height(12.dp))
      StatCard("COBROS REGISTRADOS HOY","€ %.2f".format(hoy.sumOf { it.cobro }),Modifier.fillMaxWidth()); Spacer(Modifier.height(18.dp))
      Text("Los datos se guardan en el teléfono y funcionan sin conexión.",color=Muted,fontSize=13.sp)
     }
    }
   }
  }
  if(cierre && activa!=null) AlertDialog(onDismissRequest={cierre=false},title={Text("Cerrar jornada")},text={
   Column {
    Text("Registra el importe cobrado y alguna nota si lo necesitas."); Spacer(Modifier.height(8.dp))
    OutlinedTextField(cobro,{cobro=it},label={Text("Cobro (€)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
    Spacer(Modifier.height(8.dp)); OutlinedTextField(notas,{notas=it},label={Text("Notas")},minLines=2)
   }
  },confirmButton={TextButton(onClick={
   db.finalizar(activa!!.id,activa!!.pausaInicio,cobro.replace(",",".").toDoubleOrNull()?:0.0,notas)
   cobro="";notas="";cierre=false;actualizar()
  }) { Text("Guardar y finalizar") }},dismissButton={TextButton(onClick={cierre=false}) { Text("Cancelar") }})
 }
}
@Composable
private fun StatCard(label:String,value:String,modifier:Modifier=Modifier) {
 Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)) {
  Column(Modifier.padding(16.dp)) { Text(label,color=Muted,fontSize=10.sp,fontWeight=FontWeight.Bold); Spacer(Modifier.height(6.dp)); Text(value,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold) }
 }
}
@Composable
private fun JornadaRow(j:Jornada) {
 Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
  Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)) {
    Text(j.servicio.ifBlank { "Jornada" },color=Color.White,fontWeight=FontWeight.SemiBold)
    Text(fecha(j.inicio),color=Muted,fontSize=12.sp)
    if(j.fin!=null) Text("Fin: "+fecha(j.fin),color=Muted,fontSize=11.sp)
   }
   Column(horizontalAlignment=Alignment.End) {
    Text(duracion(tiempo(j,j.fin?:System.currentTimeMillis())),color=Mint,fontWeight=FontWeight.Bold)
    if(j.cobro>0) Text("€ %.2f".format(j.cobro),color=Muted,fontSize=12.sp)
   }
  }
 }
}
