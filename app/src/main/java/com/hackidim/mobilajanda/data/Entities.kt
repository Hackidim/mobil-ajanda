package com.hackidim.mobilajanda.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "customers", indices = [Index(value = ["name"])])
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "employers", indices = [Index(value = ["name"])])
data class EmployerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "persons", indices = [Index(value = ["name"])])
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String? = null,
    val roleType: String = "WORKER",
    val isMe: Boolean = false,
    val notes: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "work_categories",
    indices = [Index(value = ["normalizedName"], unique = true), Index(value = ["sortOrder"])]
)
data class WorkCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val normalizedName: String,
    val groupName: String? = null,
    val colorHex: String? = null,
    val sortOrder: Int = 0,
    val isFavorite: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "jobs",
    foreignKeys = [ForeignKey(entity = CustomerEntity::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("customerId"), Index("status"), Index("startDate")]
)
data class JobEntity(
    @PrimaryKey val id: String,
    val name: String,
    val customerId: String? = null,
    val address: String? = null,
    val startDate: String? = null,
    val plannedEndDate: String? = null,
    val actualEndDate: String? = null,
    val status: String = "ACTIVE",
    val agreedAmountKurus: Long = 0,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "job_work_categories",
    primaryKeys = ["jobId", "categoryId"],
    foreignKeys = [
        ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = WorkCategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("categoryId")]
)
data class JobWorkCategoryCrossRef(val jobId: String, val categoryId: String, val note: String? = null)

@Entity(
    tableName = "job_payments",
    foreignKeys = [ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("jobId"), Index("paymentDate")]
)
data class JobPaymentEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val paymentDate: String,
    val amountKurus: Long,
    val method: String = "CASH",
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isVoid: Boolean = false
)

@Entity(
    tableName = "job_person_assignments",
    foreignKeys = [
        ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PersonEntity::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.RESTRICT)
    ], indices = [Index("jobId"), Index("personId")]
)
data class JobPersonAssignmentEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val personId: String,
    val assignmentRole: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val note: String? = null
)

@Entity(
    tableName = "subcontract_agreements",
    foreignKeys = [
        ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PersonEntity::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.RESTRICT)
    ], indices = [Index("jobId"), Index("personId")]
)
data class SubcontractAgreementEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val personId: String,
    val scopeType: String,
    val agreedAmountKurus: Long,
    val agreementDate: String? = null,
    val notes: String? = null,
    val status: String = "ACTIVE"
)

@Entity(
    tableName = "subcontractor_payments",
    foreignKeys = [ForeignKey(entity = SubcontractAgreementEntity::class, parentColumns = ["id"], childColumns = ["agreementId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("agreementId"), Index("paymentDate")]
)
data class SubcontractorPaymentEntity(
    @PrimaryKey val id: String,
    val agreementId: String,
    val paymentDate: String,
    val amountKurus: Long,
    val method: String = "CASH",
    val note: String? = null,
    val isVoid: Boolean = false,
    val fundingSource: String = "UNSPECIFIED",
    val linkedJobPaymentId: String? = null
)

@Entity(
    tableName = "material_expenses",
    foreignKeys = [
        ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SubcontractAgreementEntity::class, parentColumns = ["id"], childColumns = ["agreementId"], onDelete = ForeignKey.SET_NULL)
    ], indices = [Index("jobId"), Index("agreementId"), Index("purchaseDate")]
)
data class MaterialExpenseEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val agreementId: String? = null,
    val itemName: String,
    val quantity: Double? = null,
    val unit: String? = null,
    val unitPriceKurus: Long? = null,
    val amountKurus: Long,
    val purchaseDate: String,
    val accountingTreatment: String,
    val paidBy: String = "ME",
    val note: String? = null,
    val isVoid: Boolean = false
)

@Entity(
    tableName = "other_expenses",
    foreignKeys = [ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("jobId"), Index("expenseDate")]
)
data class OtherExpenseEntity(
    @PrimaryKey val id: String,
    val jobId: String? = null,
    val expenseDate: String,
    val category: String,
    val description: String,
    val amountKurus: Long,
    val note: String? = null,
    val isVoid: Boolean = false
)

@Entity(
    tableName = "daily_wage_records",
    foreignKeys = [
        ForeignKey(entity = EmployerEntity::class, parentColumns = ["id"], childColumns = ["employerId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = JobEntity::class, parentColumns = ["id"], childColumns = ["jobId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("recordDate"), Index("employerId"), Index("jobId")]
)
data class DailyWageRecordEntity(
    @PrimaryKey val id: String,
    val direction: String,
    val recordDate: String,
    val employerId: String? = null,
    val jobId: String? = null,
    val workLocation: String,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isVoid: Boolean = false
)

@Entity(
    tableName = "daily_wage_lines",
    foreignKeys = [
        ForeignKey(entity = DailyWageRecordEntity::class, parentColumns = ["id"], childColumns = ["recordId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = PersonEntity::class, parentColumns = ["id"], childColumns = ["personId"], onDelete = ForeignKey.RESTRICT)
    ], indices = [Index("recordId"), Index("personId")]
)
data class DailyWageLineEntity(
    @PrimaryKey val id: String,
    val recordId: String,
    val personId: String,
    val dayKind: String,
    val dayFactorBps: Int,
    val dailyRateKurus: Long,
    val earnedAmountKurus: Long,
    val isMeAtRecordTime: Boolean = false,
    val countsAsProjectCost: Boolean,
    val note: String? = null
)

@Entity(
    tableName = "daily_wage_work_categories",
    primaryKeys = ["recordId", "categoryId"],
    foreignKeys = [
        ForeignKey(entity = DailyWageRecordEntity::class, parentColumns = ["id"], childColumns = ["recordId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = WorkCategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT)
    ], indices = [Index("categoryId")]
)
data class DailyWageWorkCategoryCrossRef(val recordId: String, val categoryId: String)

@Entity(
    tableName = "wage_collections",
    foreignKeys = [ForeignKey(entity = DailyWageRecordEntity::class, parentColumns = ["id"], childColumns = ["recordId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recordId"), Index("paymentDate")]
)
data class WageCollectionEntity(
    @PrimaryKey val id: String,
    val recordId: String,
    val paymentMode: String,
    val paymentDate: String,
    val totalAmountKurus: Long,
    val note: String? = null,
    val isVoid: Boolean = false
)

@Entity(
    tableName = "wage_collection_allocations",
    foreignKeys = [
        ForeignKey(entity = WageCollectionEntity::class, parentColumns = ["id"], childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = DailyWageLineEntity::class, parentColumns = ["id"], childColumns = ["wageLineId"], onDelete = ForeignKey.CASCADE)
    ], indices = [Index("collectionId"), Index("wageLineId")]
)
data class WageCollectionAllocationEntity(
    @PrimaryKey val id: String,
    val collectionId: String,
    val wageLineId: String,
    val allocatedAmountKurus: Long
)

@Entity(
    tableName = "wage_distributions",
    foreignKeys = [ForeignKey(entity = WageCollectionAllocationEntity::class, parentColumns = ["id"], childColumns = ["collectionAllocationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("collectionAllocationId"), Index("paymentDate")]
)
data class WageDistributionEntity(
    @PrimaryKey val id: String,
    val collectionAllocationId: String,
    val paymentDate: String,
    val amountKurus: Long,
    val note: String? = null,
    val isVoid: Boolean = false
)

@Entity(
    tableName = "daily_wage_cost_payments",
    foreignKeys = [ForeignKey(entity = DailyWageLineEntity::class, parentColumns = ["id"], childColumns = ["wageLineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("wageLineId"), Index("paymentDate")]
)
data class DailyWageCostPaymentEntity(
    @PrimaryKey val id: String,
    val wageLineId: String,
    val paymentDate: String,
    val amountKurus: Long,
    val method: String = "CASH",
    val note: String? = null,
    val isVoid: Boolean = false
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis()
)