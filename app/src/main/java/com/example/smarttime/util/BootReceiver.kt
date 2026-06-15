package com.example.smarttime.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import com.example.smarttime.data.datastore.UserSessionManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.firstOrNull

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            val db = SmartTimeDatabase.getDatabase(context)
            val reminderManager = ReminderManager(context)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val userId = UserSessionManager(context).userId.firstOrNull()
                    if (userId != null) {
                        val repository = TaskRepository(db.taskDao(), userId)
                        val tasks = repository.getAllTasksSync()
                        tasks.forEach { task ->
                            if (!task.isCompleted && task.reminderTime != null) {
                                reminderManager.scheduleReminder(task)
                            }
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
