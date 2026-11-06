package com.hackidim.mobilajanda.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM jobs ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 WHEN status = 'PLANNED' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id")
    fun observeJob(id: String): Flow<JobEntity?>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getJob(id: String): JobEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJob(job: JobEntity)

    @Query("UPDATE jobs SET name = :name, customerId = :customerId, address = :address, startDate = :startDate, status = :status, agreedAmountKurus = :amount, notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateJob(id: String, name: String, customerId: String?, address: String?, startDate: String?, status: String, amount: Long, notes: String?, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findCustomerByName(name: String): CustomerEntity?

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM persons WHERE isActive = 1 ORDER BY isMe DESC, name COLLATE NOCASE")
    fun observePersons(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM persons WHERE id = :id")
    suspend fun getPerson(id: String): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPerson(person: PersonEntity)

    @Query("UPDATE persons SET isMe = 0 WHERE isMe = 1")
    suspend fun clearMeFlag()

    @Query("UPDATE persons SET isMe = 1 WHERE id = :id")
    suspend fun setMeFlag(id: String)

    @Query("SELECT * FROM work_categories WHERE isActive = 1 ORDER BY isFavorite DESC, sortOrder ASC, name COLLATE NOCASE")
    fun observeActiveCategories(): Flow<List<WorkCategoryEntity>>

    @Query("SELECT * FROM work_categories ORDER BY isActive DESC, isFavorite DESC, sortOrder ASC, name COLLATE NOCASE")
    fun observeAllCategories(): Flow<List<WorkCategoryEntity>>

    @Query("SELECT * FROM work_categories WHERE id = :id")
    suspend fun getCategory(id: String): WorkCategoryEntity?

    @Query("SELECT * FROM work_categories WHERE normalizedName = :normalized LIMIT 1")
    suspend fun findCategoryByNormalizedName(normalized: String): WorkCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(category: WorkCategoryEntity)

    @Query("UPDATE work_categories SET name = :name, normalizedName = :normalized, groupName = :groupName, colorHex = :colorHex, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameCategory(id: String, name: String, normalized: String, groupName: String?, colorHex: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE work_categories SET isActive = :active, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCategoryActive(id: String, active: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE work_categories SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCategoryFavorite(id: String, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE work_categories SET sortOrder = :order, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCategoryOrder(id: String, order: Int, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJobCategory(crossRef: JobWorkCategoryCrossRef)

    @Query("DELETE FROM job_work_categories WHERE jobId = :jobId")
    suspend fun clearJobCategories(jobId: String)

    @Query("SELECT categoryId FROM job_work_categories WHERE jobId = :jobId")
    suspend fun getJobCategoryIds(jobId: String): List<String>

    @Query("SELECT * FROM work_categories WHERE id IN (SELECT categoryId FROM job_work_categories WHERE jobId = :jobId) ORDER BY sortOrder")
    fun observeJobCategories(jobId: String): Flow<List<WorkCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJobPayment(payment: JobPaymentEntity)

    @Query("SELECT * FROM job_payments WHERE jobId = :jobId AND isVoid = 0 ORDER BY paymentDate DESC, createdAt DESC")
    fun observeJobPayments(jobId: String): Flow<List<JobPaymentEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM job_payments WHERE jobId = :jobId AND isVoid = 0")
    fun observeJobPaidTotal(jobId: String): Flow<Long>

    @Query("SELECT * FROM subcontract_agreements WHERE jobId = :jobId ORDER BY agreementDate DESC")
    fun observeAgreements(jobId: String): Flow<List<SubcontractAgreementEntity>>

    @Query("SELECT * FROM persons WHERE id = :personId")
    fun observePerson(personId: String): Flow<PersonEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAgreement(agreement: SubcontractAgreementEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubcontractorPayment(payment: SubcontractorPaymentEntity)

    @Query("SELECT * FROM subcontractor_payments WHERE agreementId = :agreementId AND isVoid = 0 ORDER BY paymentDate DESC")
    fun observeSubcontractorPayments(agreementId: String): Flow<List<SubcontractorPaymentEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM subcontractor_payments WHERE agreementId = :agreementId AND isVoid = 0")
    fun observeSubcontractorPaidTotal(agreementId: String): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMaterial(material: MaterialExpenseEntity)

    @Query("SELECT * FROM material_expenses WHERE jobId = :jobId ORDER BY purchaseDate DESC")
    fun observeMaterials(jobId: String): Flow<List<MaterialExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM material_expenses WHERE agreementId = :agreementId AND accountingTreatment = 'DEDUCT_FROM_SUBCONTRACT'")
    fun observeMaterialDeductionTotal(agreementId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM material_expenses WHERE jobId = :jobId AND accountingTreatment = 'SEPARATE_JOB_EXPENSE'")
    fun observeSeparateMaterialExpenseTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM other_expenses WHERE jobId = :jobId")
    fun observeOtherExpenseTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(agreedAmountKurus), 0) FROM subcontract_agreements WHERE jobId = :jobId AND status != 'CANCELLED'")
    fun observeSubcontractCostTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM job_payments WHERE isVoid = 0")
    fun observeAllCollections(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmployer(employer: EmployerEntity)

    @Query("SELECT * FROM employers WHERE isActive = 1 ORDER BY name COLLATE NOCASE")
    fun observeEmployers(): Flow<List<EmployerEntity>>

    @Transaction
    suspend fun mergeCategory(sourceId: String, targetId: String) {
        // Repoint both historical join tables without losing associations or creating duplicate pairs.
        insertJobCategoryRowsFrom(sourceId, targetId)
        insertWageCategoryRowsFrom(sourceId, targetId)
        deleteJobCategoryRows(sourceId)
        deleteWageCategoryRows(sourceId)
        deleteCategoryIfUnreferenced(sourceId)
    }

    @Query("INSERT OR IGNORE INTO job_work_categories(jobId, categoryId, note) SELECT jobId, :targetId, note FROM job_work_categories WHERE categoryId = :sourceId")
    suspend fun insertJobCategoryRowsFrom(sourceId: String, targetId: String)

    @Query("INSERT OR IGNORE INTO daily_wage_work_categories(recordId, categoryId) SELECT recordId, :targetId FROM daily_wage_work_categories WHERE categoryId = :sourceId")
    suspend fun insertWageCategoryRowsFrom(sourceId: String, targetId: String)

    @Query("DELETE FROM job_work_categories WHERE categoryId = :sourceId")
    suspend fun deleteJobCategoryRows(sourceId: String)

    @Query("DELETE FROM daily_wage_work_categories WHERE categoryId = :sourceId")
    suspend fun deleteWageCategoryRows(sourceId: String)

    @Query("UPDATE work_categories SET isActive = 0, updatedAt = :updatedAt WHERE id = :sourceId")
    suspend fun deleteCategoryIfUnreferenced(sourceId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun getSetting(key: String): AppSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: AppSettingEntity)
}