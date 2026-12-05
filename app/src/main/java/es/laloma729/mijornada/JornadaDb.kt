package es.laloma729.mijornada

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Jornada(val id: Long, val inicio: Long, val fin: Long?, val pausaMs: Long, val pausaInicio: Long?, val servicio: String, val cobro: Double, val notas: String)

class JornadaDb(context: Context) : SQLiteOpenHelper(context, "mi_jornada.db", null, 1) {
 override fun onCreate(db: SQLiteDatabase) {
  db.execSQL("CREATE TABLE jornadas (id INTEGER PRIMARY KEY AUTOINCREMENT, inicio INTEGER NOT NULL, fin INTEGER, pausa_ms INTEGER NOT NULL DEFAULT 0, pausa_inicio INTEGER, servicio TEXT NOT NULL DEFAULT '', cobro REAL NOT NULL DEFAULT 0, notas TEXT NOT NULL DEFAULT '')")
 }
 override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
 fun activa(): Jornada? = readableDatabase.rawQuery("SELECT * FROM jornadas WHERE fin IS NULL ORDER BY id DESC LIMIT 1", null).use { c ->
  if (!c.moveToFirst()) null else Jornada(c.getLong(0), c.getLong(1), null, c.getLong(3), if (c.isNull(4)) null else c.getLong(4), c.getString(5), c.getDouble(6), c.getString(7))
 }
 fun todas(): List<Jornada> = readableDatabase.rawQuery("SELECT * FROM jornadas ORDER BY inicio DESC", null).use { c ->
  buildList { while (c.moveToNext()) add(Jornada(c.getLong(0), c.getLong(1), if (c.isNull(2)) null else c.getLong(2), c.getLong(3), if (c.isNull(4)) null else c.getLong(4), c.getString(5), c.getDouble(6), c.getString(7))) }
 }
 fun iniciar(servicio: String) { val v = ContentValues().apply { put("inicio", System.currentTimeMillis()); put("servicio", servicio) }; writableDatabase.insert("jornadas", null, v) }
 fun pausa(id: Long, pausaActual: Long?) {
  val v = ContentValues()
  if (pausaActual == null) v.put("pausa_inicio", System.currentTimeMillis()) else {
   v.putNull("pausa_inicio"); v.put("pausa_ms", (activa()?.pausaMs ?: 0L) + System.currentTimeMillis() - pausaActual)
  }
  writableDatabase.update("jornadas", v, "id=?", arrayOf(id.toString()))
 }
 fun finalizar(id: Long, pausaActual: Long?, cobro: Double, notas: String) {
  val now = System.currentTimeMillis(); val v = ContentValues().apply { put("fin", now); put("cobro", cobro); put("notas", notas) }
  if (pausaActual != null) { v.putNull("pausa_inicio"); v.put("pausa_ms", (activa()?.pausaMs ?: 0L) + now - pausaActual) }
  writableDatabase.update("jornadas", v, "id=?", arrayOf(id.toString()))
 }
}
