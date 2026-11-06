package com.hackidim.mobilajanda.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "mobil_ajanda.db")
                .fallbackToDestructiveMigrationOnDowngrade()
                .build().also { INSTANCE = it }
        }
    }
}