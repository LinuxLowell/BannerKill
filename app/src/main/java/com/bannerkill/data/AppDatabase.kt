package com.bannerkill.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bannerkill.data.dao.AllowlistEntryDao
import com.bannerkill.data.dao.DismissalLogDao
import com.bannerkill.data.dao.KeywordEntryDao
import com.bannerkill.data.dao.LearnedSignalDao
import com.bannerkill.data.dao.PendingReviewDao
import com.bannerkill.data.entity.AllowlistEntry
import com.bannerkill.data.entity.DismissalLog
import com.bannerkill.data.entity.KeywordEntry
import com.bannerkill.data.entity.LearnedSignal
import com.bannerkill.data.entity.PendingReview

@Database(
    entities = [
        DismissalLog::class,
        PendingReview::class,
        LearnedSignal::class,
        AllowlistEntry::class,
        KeywordEntry::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dismissalLogDao(): DismissalLogDao
    abstract fun pendingReviewDao(): PendingReviewDao
    abstract fun learnedSignalDao(): LearnedSignalDao
    abstract fun allowlistEntryDao(): AllowlistEntryDao
    abstract fun keywordEntryDao(): KeywordEntryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bannerkill_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }

        // MIGRATIONS SCAFFOLD
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // TODO: implement when schema changes require it
            }
        }
    }
}
