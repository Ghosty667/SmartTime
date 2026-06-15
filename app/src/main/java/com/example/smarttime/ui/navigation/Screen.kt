package com.example.smarttime.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String? = null, val icon: ImageVector? = null) {
    // Auth screens
    object Login : Screen("login")
    object Register : Screen("register")

    // Main screens
    object TaskList : Screen("task_list", "Tasks", Icons.Default.List)
    object Timer : Screen("timer", "Timer", Icons.Default.Timer)
    object Scheduling : Screen("scheduling", "Schedule", Icons.Default.DateRange)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object AccountDetails : Screen("account_details")
    object Settings : Screen("settings")
    object Analytics : Screen("analytics", "Stats", Icons.Default.BarChart)
    object AIAssistant : Screen("ai_assistant")

    object AddEditTask : Screen("add_edit_task?taskId={taskId}") {
        fun createRoute(taskId: Int? = null): String {
            return if (taskId != null) "add_edit_task?taskId=$taskId" else "add_edit_task"
        }
    }
}
