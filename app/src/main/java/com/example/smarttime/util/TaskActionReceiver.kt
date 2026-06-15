package com.example.smarttime.util

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import com.example.smarttime.data.datastore.UserSessionManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra("TASK_ID", -1)
        if (taskId != -1 && intent.action == "MARK_AS_DONE") {
            val db = SmartTimeDatabase.getDatabase(context)
            val reminderManager = ReminderManager(context)

            CoroutineScope(Dispatchers.IO).launch {
                val userId = UserSessionManager(context).userId.firstOrNull()
                if (userId != null) {
                    val repository = TaskRepository(db.taskDao(), userId)
                    repository.updateCompletionStatus(taskId, true)
                    reminderManager.cancelReminder(taskId)
                    
                    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.cancel(taskId)
                }
            }
        }
    }
}
