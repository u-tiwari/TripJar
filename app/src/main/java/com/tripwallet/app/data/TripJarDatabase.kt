package com.tripwallet.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TripEntity::class,
        MemberEntity::class,
        CategoryEntity::class,
        CategoryBudgetEntity::class,
        PaymentMethodEntity::class,
        ContributionEntity::class,
        ExpenseEntity::class,
        ExpenseShareEntity::class,
        RefundEntity::class,
        SettlementEntity::class,
        AttachmentEntity::class,
        RevisionEntity::class,
        SuggestionMemoryEntity::class,
        AppSettingEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TripJarDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao
    abstract fun memberDao(): MemberDao
    abstract fun categoryDao(): CategoryDao
    abstract fun paymentMethodDao(): PaymentMethodDao
    abstract fun contributionDao(): ContributionDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun refundDao(): RefundDao
    abstract fun settlementDao(): SettlementDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun revisionDao(): RevisionDao
    abstract fun suggestionMemoryDao(): SuggestionMemoryDao
    abstract fun appSettingDao(): AppSettingDao
    abstract fun trashDao(): TrashDao

    companion object {
        @Volatile
        private var INSTANCE: TripJarDatabase? = null

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE members ADD COLUMN photoUri TEXT")
            }
        }

        fun getDatabase(context: Context): TripJarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TripJarDatabase::class.java,
                    "tripjar_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.let { database ->
                        seedInitialData(database)
                    }
                }
            }
        }

        suspend fun clearAllData(database: TripJarDatabase) {
            database.clearAllTables()
            seedInitialData(database)
        }

        suspend fun seedInitialData(database: TripJarDatabase) {
            val defaultCategories = listOf(
                CategoryEntity(name = "Food", emoji = "🍔", colorHex = "#F59E0B", sortOrder = 0),
                CategoryEntity(name = "Fuel", emoji = "⛽", colorHex = "#EF4444", sortOrder = 1),
                CategoryEntity(name = "Transport", emoji = "🚕", colorHex = "#3B82F6", sortOrder = 2),
                CategoryEntity(name = "Accommodation", emoji = "🏨", colorHex = "#8B5CF6", sortOrder = 3),
                CategoryEntity(name = "Tickets", emoji = "🎟️", colorHex = "#EC4899", sortOrder = 4),
                CategoryEntity(name = "Activities", emoji = "🏄", colorHex = "#10B981", sortOrder = 5),
                CategoryEntity(name = "Café", emoji = "☕", colorHex = "#F97316", sortOrder = 6),
                CategoryEntity(name = "Shopping", emoji = "🛍️", colorHex = "#06B6D4", sortOrder = 7),
                CategoryEntity(name = "Emergency", emoji = "🚨", colorHex = "#DC2626", sortOrder = 8),
                CategoryEntity(name = "Miscellaneous", emoji = "📦", colorHex = "#6B7280", sortOrder = 9)
            )
            database.categoryDao().insertAll(defaultCategories)

            val defaultMethods = listOf(
                PaymentMethodEntity(name = "Cash", sortOrder = 0),
                PaymentMethodEntity(name = "UPI", sortOrder = 1)
            )
            database.paymentMethodDao().insertAll(defaultMethods)
        }
    }
}
