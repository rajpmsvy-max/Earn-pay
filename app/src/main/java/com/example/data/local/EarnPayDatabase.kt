package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.models.AppConfigEntity
import com.example.data.models.CampaignEntity
import com.example.data.models.NotificationEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TaskSubmissionEntity
import com.example.data.models.TransactionEntity
import com.example.data.models.UserEntity
import com.example.data.models.WithdrawalEntity

@Database(
    entities = [
        UserEntity::class,
        TaskEntity::class,
        CampaignEntity::class,
        TransactionEntity::class,
        WithdrawalEntity::class,
        NotificationEntity::class,
        AppConfigEntity::class,
        TaskSubmissionEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class EarnPayDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun taskDao(): TaskDao
    abstract fun campaignDao(): CampaignDao
    abstract fun transactionDao(): TransactionDao
    abstract fun withdrawalDao(): WithdrawalDao
    abstract fun notificationDao(): NotificationDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun taskSubmissionDao(): TaskSubmissionDao

    companion object {
        @Volatile
        private var INSTANCE: EarnPayDatabase? = null

        fun getDatabase(context: Context): EarnPayDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EarnPayDatabase::class.java,
                    "earn_pay_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
