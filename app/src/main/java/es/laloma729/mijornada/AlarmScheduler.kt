package es.laloma729.mijornada

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    const val CHANNEL_ID = "mi_jornada_work_alarm"
    fun schedule(context: Context, date: String, time: String, place: String) {
        val d = date.split("-"); val t = time.split(":")
        if (d.size != 3 || t.size != 2) return
        val triggerAt = Calendar.getInstance().apply {
            set(Calendar.YEAR, d[0].toInt()); set(Calendar.MONTH, d[1].toInt() - 1)
            set(Calendar.DAY_OF_MONTH, d[2].toInt()); set(Calendar.HOUR_OF_DAY, t[0].toInt())
            set(Calendar.MINUTE, t[1].toInt()); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        if (triggerAt <= System.currentTimeMillis()) return
        val intent = Intent(context, WorkAlarmReceiver::class.java).apply {
            action = "es.laloma729.mijornada.WORK_ALARM"
            putExtra("date", date); putExtra("time", time); putExtra("place", place)
        }
        val pending = PendingIntent.getBroadcast(context, date.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.canScheduleExactAlarms()) {
            val show = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), pending)
        } else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
    fun cancel(context: Context, date: String) {
        val intent = Intent(context, WorkAlarmReceiver::class.java).apply { action = "es.laloma729.mijornada.WORK_ALARM" }
        val pending = PendingIntent.getBroadcast(context, date.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val channel = NotificationChannel(CHANNEL_ID, "Avisos de trabajo", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarmas de las horas previstas de entrada al trabajo"
                setSound(sound, attrs); enableVibration(true); vibrationPattern = longArrayOf(0, 700, 350, 700)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }
}

class WorkAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmScheduler.createChannel(context)
        val date = intent.getStringExtra("date") ?: ""
        val time = intent.getStringExtra("time") ?: ""
        val place = intent.getStringExtra("place").orEmpty()
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val placeText = if (place.isBlank()) "" else " · " + place
        val details = if (place.isBlank()) "" else " en " + place
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(context, AlarmScheduler.CHANNEL_ID) else Notification.Builder(context)
        val notification = builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("¡Hora de trabajar!")
            .setContentText("Entrada prevista a las " + time + placeText)
            .setStyle(Notification.BigTextStyle().bigText("Hoy, " + date + ", tienes prevista la entrada a las " + time + details + "."))
            .setCategory(Notification.CATEGORY_ALARM).setPriority(Notification.PRIORITY_MAX)
            .setAutoCancel(false).setOngoing(true).setContentIntent(open).build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(date.hashCode(), notification)
    }
}

class WorkAlarmBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        WorkDb(context).notices().filter { it.actual.isBlank() }
            .forEach { AlarmScheduler.schedule(context, it.date, it.planned, it.place) }
    }
}
