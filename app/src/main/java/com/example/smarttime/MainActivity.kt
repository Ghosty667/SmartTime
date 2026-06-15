package com.example.smarttime

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.smarttime.ui.navigation.Screen
import com.example.smarttime.ui.screens.analytics.AnalyticsScreen
import com.example.smarttime.ui.screens.ai.AIAssistantScreen
import com.example.smarttime.ui.screens.auth.LoginScreen
import com.example.smarttime.ui.screens.auth.RegisterScreen
import com.example.smarttime.ui.screens.scheduling.SchedulingScreen
import com.example.smarttime.ui.screens.task.AddEditTaskScreen
import com.example.smarttime.ui.screens.task.TaskListScreen
import com.example.smarttime.ui.screens.timer.TimerScreen
import com.example.smarttime.ui.screens.profile.AccountDetailsScreen
import com.example.smarttime.ui.screens.profile.ProfileScreen
import com.example.smarttime.ui.screens.profile.SettingsScreen
import com.example.smarttime.ui.theme.SmartTimeTheme
import com.example.smarttime.ui.viewmodel.AnalyticsViewModel
import com.example.smarttime.ui.viewmodel.AIAssistantViewModel
import com.example.smarttime.ui.viewmodel.AuthViewModel
import com.example.smarttime.ui.viewmodel.ProfileViewModel
import com.example.smarttime.ui.viewmodel.SchedulingViewModel
import com.example.smarttime.ui.viewmodel.TaskViewModel
import com.example.smarttime.ui.viewmodel.TimerViewModel

class MainActivity : AppCompatActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle permission result if needed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        checkPermissions()

        setContent {
            SmartTimeApp()
        }
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
        }
    }
}

@Composable
fun SmartTimeApp() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()
    val taskViewModel: TaskViewModel = viewModel()
    val timerViewModel: TimerViewModel = viewModel()
    val schedulingViewModel: SchedulingViewModel = viewModel()
    val analyticsViewModel: AnalyticsViewModel = viewModel()
    val aiAssistantViewModel: AIAssistantViewModel = viewModel()
    val profileViewModel: ProfileViewModel = viewModel()

    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()
    val currentUser by profileViewModel.currentUser.collectAsState()
    val selectedLanguage by authViewModel.selectedLanguage.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Handle Language change using AppCompatDelegate for immediate UI update
    // We do this before the 'loggedIn == null' check to avoid race conditions during activity recreation
    LaunchedEffect(currentUser?.language, selectedLanguage) {
        val lang = currentUser?.language ?: selectedLanguage
        if (lang != null) {
            val currentLocales = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            if (currentLocales != lang) {
                val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(lang)
                AppCompatDelegate.setApplicationLocales(appLocale)
            }
        }
    }

    val loggedIn = isLoggedIn
    if (loggedIn == null) {
        // Show loading while checking session
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val darkTheme = when (currentUser?.theme) {
        "Dark" -> true
        "Light" -> false
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    val accentColor = currentUser?.accentColor?.let { androidx.compose.ui.graphics.Color(it) }

    SmartTimeTheme(darkTheme = darkTheme, accentColor = accentColor) {
        val bottomNavItems = listOf(
            Screen.TaskList,
            Screen.Timer,
            Screen.Scheduling,
            Screen.Profile
        )

        val pagerState = rememberPagerState(pageCount = { bottomNavItems.size })
        val coroutineScope = rememberCoroutineScope()
        
        // Check if we are on one of the main screens
        val isMainScreen = currentDestination?.route == "main_pager"

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isMainScreen) {
                    NavigationBar {
                        bottomNavItems.forEachIndexed { index, screen ->
                            val labelRes = when(screen) {
                                Screen.TaskList -> R.string.tasks_title
                                Screen.Timer -> R.string.timer_title
                                Screen.Scheduling -> R.string.schedule_title
                                Screen.Profile -> R.string.profile_title
                                else -> R.string.app_name
                            }

                            NavigationBarItem(
                                icon = { Icon(screen.icon!!, contentDescription = null) },
                                label = { Text(stringResource(labelRes)) },
                                selected = pagerState.targetPage == index,
                                onClick = {
                                    if (pagerState.currentPage != index) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(
                                                page = index,
                                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                NavHost(
                    navController = navController,
                    startDestination = if (isLoggedIn == true) "main_pager" else Screen.Login.route,
                    modifier = Modifier.padding(bottom = if (isMainScreen) innerPadding.calculateBottomPadding() else 0.dp),
                    enterTransition = { fadeIn(animationSpec = tween(250)) },
                    exitTransition = { fadeOut(animationSpec = tween(250)) }
                ) {
                    composable(Screen.Login.route) {
                        LoginScreen(
                            viewModel = authViewModel,
                            onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                            onLoginSuccess = {
                                navController.navigate("main_pager") {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    composable(Screen.Register.route) {
                        RegisterScreen(
                            viewModel = authViewModel,
                            onNavigateToLogin = { navController.popBackStack() },
                            onRegisterSuccess = {
                                navController.navigate("main_pager") {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            }
                        )
                    }

                    // Оптимизированный Pager: теперь он живет в одном composable
                    composable("main_pager") {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            beyondViewportPageCount = 1,
                            userScrollEnabled = true
                        ) { page ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        // Вычисляем смещение страницы относительно центра
                                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                                        
                                        // Плавное затухание (Fade) - более выраженное
                                        alpha = 1f - pageOffset.coerceIn(0f, 1f)
                                        
                                        // Легкое масштабирование (Scale)
                                        val scale = 0.95f + (1f - 0.95f) * (1f - pageOffset.coerceIn(0f, 1f))
                                        scaleX = scale
                                        scaleY = scale
                                        
                                        // Небольшой сдвиг по оси X для эффекта глубины (Parallax)
                                        translationX = pageOffset * size.width * 0.1f
                                    }
                            ) {
                                when (bottomNavItems[page]) {
                                    Screen.TaskList -> TaskListScreen(
                                        viewModel = taskViewModel,
                                        onAddTask = { navController.navigate(Screen.AddEditTask.createRoute()) },
                                        onEditTask = { taskId -> navController.navigate(Screen.AddEditTask.createRoute(taskId)) },
                                        onNavigateToAI = { navController.navigate(Screen.AIAssistant.route) }
                                    )
                                    Screen.Timer -> TimerScreen(
                                        timerViewModel = timerViewModel,
                                        taskViewModel = taskViewModel
                                    )
                                    Screen.Scheduling -> SchedulingScreen(
                                        schedulingViewModel = schedulingViewModel,
                                        taskViewModel = taskViewModel,
                                        onEditTask = { taskId -> navController.navigate(Screen.AddEditTask.createRoute(taskId)) },
                                        onNavigateToAI = { navController.navigate(Screen.AIAssistant.route) }
                                    )
                                    Screen.Profile -> ProfileScreen(
                                        authViewModel = authViewModel,
                                        profileViewModel = profileViewModel,
                                        onNavigateToAnalytics = { navController.navigate(Screen.Analytics.route) },
                                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                        onNavigateToAccountDetails = { navController.navigate(Screen.AccountDetails.route) },
                                        onNavigateToAIAssistant = { navController.navigate(Screen.AIAssistant.route) },
                                        onLogout = {
                                            navController.navigate(Screen.Login.route) {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }
                                    )
                                    else -> Unit
                                }
                            }
                        }
                    }

                    composable(Screen.Analytics.route) {
                        AnalyticsScreen(
                            viewModel = analyticsViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.AIAssistant.route) {
                        AIAssistantScreen(
                            viewModel = aiAssistantViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.Settings.route) {
                        SettingsScreen(
                            viewModel = profileViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(Screen.AccountDetails.route) {
                        AccountDetailsScreen(
                            viewModel = profileViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = Screen.AddEditTask.route,
                        arguments = listOf(
                            navArgument("taskId") {
                                type = NavType.IntType
                                defaultValue = -1
                            }
                        )
                    ) { backStackEntry ->
                        val taskId = backStackEntry.arguments?.getInt("taskId")?.takeIf { it != -1 }
                        AddEditTaskScreen(
                            viewModel = taskViewModel,
                            taskId = taskId,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }

    // Handle session expiration or manual logout if needed
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn == false && currentDestination?.route !in listOf(Screen.Login.route, Screen.Register.route)) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }
}
