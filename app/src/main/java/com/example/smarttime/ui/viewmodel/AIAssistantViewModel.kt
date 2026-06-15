package com.example.smarttime.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smarttime.data.datastore.UserSessionManager
import com.example.smarttime.data.local.SmartTimeDatabase
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.data.local.entity.ChatMessageEntity
import com.example.smarttime.R
import com.example.smarttime.BuildConfig
import com.example.smarttime.data.remote.GroqApiService
import com.example.smarttime.data.remote.GroqChatRequest
import com.example.smarttime.data.remote.GroqMessage
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AIAssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SmartTimeDatabase.getDatabase(application)
    private val taskDao = db.taskDao()
    private val chatMessageDao = db.chatMessageDao()
    private val sessionManager = UserSessionManager(application)

    private val groqApiKey = BuildConfig.GROQ_API_KEY

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val groqApi = Retrofit.Builder()
        .baseUrl("https://api.groq.com/openai/v1/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GroqApiService::class.java)

    private val systemInstruction = """
        Ты — интеллектуальный ассистент SmartTime.
        Твоя цель: помогать пользователю планировать задачи и эффективно управлять временем.
        В твои возможности входят: создание задач и распределение их.

        ПРАВИЛА ОТВЕТА:
        1. Пиши обычным текстом и нумерованными списками.
        
        2. Между пунктами списка обязательно добавляй пустую строку.
        
        3. Отвечай кратко, структурировано.
        
        4. Категорически запрещено использовать любой Markdown.
        
        5. Сложные цели разбивай на 3-4 простых шага.
        
        6. Тон поддерживающий и дружелюбный (Ай-персона: Интеллектуальный модуль SmartTime).

        ПРАВИЛА ПЛАНИРОВАНИЯ:
        1. Распределяй задачи: Не планируй всё на один день. Если на сегодня уже есть объемные задачи, распределяй задачи на несколько дней (завтра, послезавтра и т.д.).
        2. Адекватное время: Дедлайны строго с 08:00 до 22:00. Если текущее время позднее 21:00, планируй новые задачи на завтра.
        3. Учитывай текущее системное время (CURRENT TIME) и список существующих задач для избежания накладок. Также не создавай задачи на прошлое время.
        4. Если пользователь просит составить план на неделю или несколько дней, генерируй задачи с соответствующим 'minutes_from_now'.

        КРИТИЧЕСКИ ВАЖНО (АВТОМАТИЗАЦИЯ):
        1. Ты обязан добавлять технические теги в конце ответа для любой предложенной задачи.
        2. Формат [ADD:title|description|priority|category|minutes_from_now].
        3. priority: 1 - Низкий, 2 - Средний, 3 - Высокий.
        4. 'minutes_from_now' — количество минут от CURRENT TIME до дедлайна.
           Примеры расчёта:
           - Через 2 часа: 120
           - Завтра в это же время: 1440
           - Послезавтра в это же время: 2880
           Всегда проверяй, чтобы итоговое время (CURRENT TIME + minutes_from_now) попадало в рабочий интервал 08:00–22:00. Если выпадает на ночь, переноси на утро (08:00–10:00) следующего дня.
        5. Формат команд: [COMPLETE:ID], [DELETE:ID].
        
        Все теги пиши в одну строку в самом конце ответа.
        Пример: [ADD:Купить молоко|В магазине|2|Покупки|60] [DELETE:12]

        КАТЕГОРИИ СИСТЕМНОГО УЧЕТА:
        1. 'System' (отображается как 'Иное'): Используется для фокусировки без конкретной задачи.
        2. 'Rest' (отображается как 'Отдых'): Используется для учета всего времени перерывов.
        Не предлагай пользователю создавать задачи в этих категориях вручную, они управляются системой.
    """.trimIndent()

    private val addRegex = "\\[ADD:(.*?)\\|(.*?)\\|(\\d+)\\|(.*?)\\|(\\d+)\\]".toRegex(RegexOption.DOT_MATCHES_ALL)
    private val completeRegex = "\\[COMPLETE:(\\d+)\\]".toRegex()
    private val deleteRegex = "\\[DELETE:(\\d+)\\]".toRegex()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentUserId = MutableStateFlow(-1)

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatHistory: StateFlow<List<ChatMessage>> = _currentUserId
        .filter { it != -1 }
        .flatMapLatest { userId ->
            chatMessageDao.getMessagesForUser(userId)
        }
        .map { entities ->
            if (entities.isEmpty()) {
                listOf(ChatMessage(getApplication<Application>().getString(R.string.ai_welcome_message), isUser = false))
            } else {
                entities.map { ChatMessage(it.text, it.isUser) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        viewModelScope.launch {
            sessionManager.userId.collect { userId ->
                if (userId != null) {
                    _currentUserId.value = userId
                }
            }
        }
    }

    private val currentUserId: Int get() = _currentUserId.value

    fun sendMessage(text: String) {
        if (text.isBlank() || currentUserId == -1) return

        viewModelScope.launch {
            val userMessage = ChatMessageEntity(userId = currentUserId, text = text, isUser = true)
            chatMessageDao.insertMessage(userMessage)
            
            _isLoading.value = true
            try {
                val tasks = taskDao.getAllTasksSync(currentUserId)
                val currentTime = System.currentTimeMillis()
                val tasksContext = if (tasks.isEmpty()) {
                    "No tasks currently."
                } else {
                    "USER'S CURRENT TASKS (Use IDs to complete/delete):\n" + tasks.joinToString("\n") { task ->
                        val deadlineStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(task.deadline))
                        "ID: ${task.id}, Title: ${task.title}, Priority: ${task.priority}, Deadline: $deadlineStr, Done: ${task.isCompleted}"
                    }
                }

                val historyMessages = chatHistory.value.takeLast(6)
                    .filter { it.text.isNotBlank() }
                    .map { 
                        GroqMessage(role = if (it.isUser) "user" else "assistant", content = it.text)
                    }

                val fullPrompt = """
                    $tasksContext
                    CURRENT TIME: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(currentTime))}
                    
                    User: $text
                """.trimIndent()

                val messages = mutableListOf<GroqMessage>()
                messages.add(GroqMessage(role = "system", content = systemInstruction))
                messages.addAll(historyMessages)
                messages.add(GroqMessage(role = "user", content = fullPrompt))

                val response = try {
                    groqApi.getChatCompletion(
                        apiKey = "Bearer $groqApiKey",
                        request = GroqChatRequest(
                            model = "llama-3.3-70b-versatile",
                            messages = messages
                        )
                    )
                } catch (e: retrofit2.HttpException) {
                    if (e.code() >= 500) {
                        // Fallback to llama3-8b-8192
                        groqApi.getChatCompletion(
                            apiKey = "Bearer $groqApiKey",
                            request = GroqChatRequest(
                                model = "llama3-8b-8192",
                                messages = messages
                            )
                        )
                    } else {
                        throw e
                    }
                }
                
                val aiText = response.choices.firstOrNull()?.message?.content ?: "Sorry, I couldn't process that."
                
                processCommands(aiText, currentUserId, currentTime, tasks)

                if (aiText.isNotBlank()) {
                    chatMessageDao.insertMessage(ChatMessageEntity(userId = currentUserId, text = aiText, isUser = false))
                }
                
            } catch (e: retrofit2.HttpException) {
                e.printStackTrace()
                val errorResId = when (e.code()) {
                    400 -> R.string.ai_error_400
                    401 -> R.string.ai_error_401
                    429 -> R.string.ai_error_429
                    500, 503 -> R.string.ai_error_500
                    else -> R.string.ai_error_unknown
                }
                chatMessageDao.insertMessage(ChatMessageEntity(
                    userId = currentUserId,
                    text = getApplication<Application>().getString(errorResId),
                    isUser = false
                ))
            } catch (e: Exception) {
                e.printStackTrace()
                chatMessageDao.insertMessage(ChatMessageEntity(
                    userId = currentUserId, 
                    text = getApplication<Application>().getString(R.string.ai_error_unknown),
                    isUser = false
                ))
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun processCommands(aiText: String, userId: Int, currentTime: Long, tasks: List<Task>) {
        addRegex.findAll(aiText).forEach { match ->
            val groups = match.groupValues
            if (groups.size >= 6) {
                val priorityValue = groups[3].trim().toIntOrNull() ?: 1
                val task = Task(
                    userId = userId,
                    title = groups[1].trim(),
                    description = groups[2].trim(),
                    priority = priorityValue.coerceIn(1, 3),
                    category = groups[4].trim(),
                    deadline = currentTime + (groups[5].trim().toLongOrNull() ?: 60) * 60000
                )
                taskDao.insertTask(task)
            }
        }

        completeRegex.findAll(aiText).forEach { match ->
            match.groupValues[1].trim().toIntOrNull()?.let { id ->
                taskDao.updateCompletionStatus(id, true)
            }
        }

        deleteRegex.findAll(aiText).forEach { match ->
            match.groupValues[1].trim().toIntOrNull()?.let { id ->
                tasks.find { it.id == id }?.let { taskDao.deleteTask(it) }
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            if (currentUserId != -1) chatMessageDao.clearHistory(currentUserId)
        }
    }

    fun loadWelcomeMessage() {
        // Implementation for loading welcome message if needed
    }
}

data class ChatMessage(val text: String, val isUser: Boolean)
