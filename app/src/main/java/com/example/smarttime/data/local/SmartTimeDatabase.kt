package com.example.smarttime.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.smarttime.data.local.dao.ChatMessageDao
import com.example.smarttime.data.local.dao.TaskDao
import com.example.smarttime.data.local.dao.UserDao
import com.example.smarttime.data.local.entity.ChatMessageEntity
import com.example.smarttime.data.local.entity.Task
import com.example.smarttime.data.local.entity.User

@Database(entities = [Task::class, User::class, ChatMessageEntity::class], version = 8, exportSchema = false)
abstract class SmartTimeDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun userDao(): UserDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: SmartTimeDatabase? = null

        fun getDatabase(context: Context): SmartTimeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SmartTimeDatabase::class.java,
                    "smart_time_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
