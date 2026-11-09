package com.hackidim.mobilajanda.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CustomerEntity::class, EmployerEntity::class, PersonEntity::class,
        WorkCategoryEntity::class, JobEntity::class, JobWorkCategoryCrossRef::class,
        JobPaymentEntity::class, JobPersonAssignmentEntity::class,
        SubcontractAgreementEntity::class, SubcontractorPaymentEntity::class,
        MaterialExpenseEntity::class, OtherExpenseEntity::class,
        DailyWageRecordEntity::class, DailyWageLineEntity::class,
        DailyWageWorkCategoryCrossRef::class, WageCollectionEntity::class,
        WageCollectionAllocationEntity::class, WageDistributionEntity::class,
        DailyWageCostPaymentEntity::class, AppSettingEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE material_expenses ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE other_expenses ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE daily_wage_records ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE wage_collections ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE wage_distributions ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE daily_wage_cost_payments ADD COLUMN isVoid INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE subcontractor_payments ADD COLUMN fundingSource TEXT NOT NULL DEFAULT 'UNSPECIFIED'")
                database.execSQL("ALTER TABLE subcontractor_payments ADD COLUMN linkedJobPaymentId TEXT")
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "mobil_ajanda.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { INSTANCE = it }
        }
    }
}