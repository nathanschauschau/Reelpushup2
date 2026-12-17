package com.nathan.reelpushups

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) {
            val s = Store.state(c)
            if (s.left > 0) Notif.show(c, "Abend-Check 🔥", "Heute noch ${s.left} Liegestütze offen (${s.reels} Reels).", 2)
            else Notif.show(c, "Alles erledigt 💪", "Heute keine Schulden. Stark!", 2)
        }
        schedule(c)
    }

    companion object {
        fun schedule(c: Context) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            val pi = PendingIntent.getBroadcast(c, 7, Intent(c, AlarmReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            c.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        }
    }
}
