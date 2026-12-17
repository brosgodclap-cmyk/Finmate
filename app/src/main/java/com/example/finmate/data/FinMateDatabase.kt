package com.example.finmate.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

@Database(
    entities = [
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class FinMateDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile private var INSTANCE: FinMateDatabase? = null
        @Volatile private var currentUid: String? = null

        // v1 -> v2: bỏ bảng "nợ & cho vay"
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS debts")
            }
        }

        // v2 -> v3: bỏ bảng "mục tiêu tiết kiệm"
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS savings_goals")
            }
        }

        fun getInstance(context: Context, uid: String): FinMateDatabase {
            val cached = INSTANCE
            if (cached != null && currentUid == uid) return cached

            return synchronized(this) {
                val again = INSTANCE
                if (again != null && currentUid == uid) {
                    again
                } else {
                    again?.close()
                    claimLegacyDatabase(context.applicationContext, uid)
                    Room.databaseBuilder(
                        context.applicationContext,
                        FinMateDatabase::class.java,
                        "finmate_$uid.db"
                    )
                        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                        .build().also {
                            INSTANCE = it
                            currentUid = uid
                        }
                }
            }
        }

        fun closeInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
                currentUid = null
            }
        }

        // Chuyển file database cũ (dùng chung) sang cho tài khoản đăng nhập đầu tiên
        private fun claimLegacyDatabase(context: Context, uid: String) {
            val flags = context.getSharedPreferences("finmate_migration", Context.MODE_PRIVATE)
            if (flags.getBoolean("legacy_claimed", false)) return

            val legacy = context.getDatabasePath("finmate_database")
            val target = context.getDatabasePath("finmate_$uid.db")
            if (legacy.exists() && !target.exists()) {
                listOf("", "-wal", "-shm").forEach { suffix ->
                    val src = File(legacy.path + suffix)
                    if (src.exists()) src.renameTo(File(target.path + suffix))
                }
            }
            flags.edit().putBoolean("legacy_claimed", true).apply()
        }
    }
}