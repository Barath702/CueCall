package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import com.example.service.AlarmService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Re-scheduling alarms...")
            val dao = AppDatabase.getDatabase(context).scheduledCallDao()
            val alarmService = AlarmService(context)
            
            CoroutineScope(Dispatchers.IO).launch {
                val now = System.currentTimeMillis()
                val pendingCalls = dao.getPendingCalls()
                
                pendingCalls.forEach { call ->
                    if (call.scheduledAt > now) {
                        alarmService.scheduleAlarm(call.id, call.scheduledAt)
                    } else {
                        // Missed
                        dao.updateCall(call.copy(status = "missed"))
                    }
                }
            }
        }
    }
}
