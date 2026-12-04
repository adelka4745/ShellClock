package com.sova.shellclock

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val alarms = AlarmStorage.loadAlarms(context)
            alarms.filter { it.isEnabled }.forEach { alarm ->
                setSystemAlarm(context, alarmManager, alarm)
            }
        }
    }
}