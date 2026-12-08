package com.shizuku.aioperator.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.shizuku.aioperator.database.converters.Converters
import com.shizuku.aioperator.database.dao.ChatDao
import com.shizuku.aioperator.database.dao.OperationDao
import com.shizuku.aioperator.database.dao.ReportDao
import com.shizuku.aioperator.database.dao.SettingsDao
import com.shizuku.aioperator.database.entity.ChatEntity
import com.shizuku.aioperator.database.entity.OperationEntity
import com.shizuku.aioperator.database.entity.ReportEntity
import com.shizuku.aioperator.database.entity.SettingsEntity

@Database(
    entities = [
        ChatEntity::class,
        OperationEntity::class,
        ReportEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun chatDao(): ChatDao
    abstract fun operationDao(): OperationDao
    abstract fun reportDao(): ReportDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "shizuku_ai_operator.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun destroyInstance() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
