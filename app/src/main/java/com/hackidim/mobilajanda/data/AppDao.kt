package com.hackidim.mobilajanda.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class WageAllocationLedgerRow(
    val allocationId: String,
    val wageLineId: String,
    val paymentMode: String,
    val allocatedAmountKurus: Long
)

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

    @Query("SELECT name FROM customers WHERE id = :customerId LIMIT 1")
    fun observeCustomerName(customerId: String): Flow<String?>

    @Query("SELECT * FROM persons WHERE isActive = 1 ORDER BY isMe DESC, name COLLATE NOCASE")
    fun observePersons(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM persons WHERE isActive = 1 ORDER BY isMe DESC, name COLLATE NOCASE")
    suspend fun observePersonsSnapshot(): List<PersonEntity>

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

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM job_payments WHERE jobId = :jobId AND isVoid = 0 AND method != 'DIRECT_TO_CONTRACTOR'")
    fun observeJobCashReceivedTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM job_payments WHERE jobId = :jobId AND isVoid = 0 AND method = 'DIRECT_TO_CONTRACTOR'")
    fun observeJobDirectSettlementTotal(jobId: String): Flow<Long>

    @Query("SELECT * FROM subcontract_agreements WHERE jobId = :jobId ORDER BY agreementDate DESC")
    fun observeAgreements(jobId: String): Flow<List<SubcontractAgreementEntity>>

    @Query("SELECT * FROM subcontract_agreements WHERE id = :id LIMIT 1")
    suspend fun getAgreement(id: String): SubcontractAgreementEntity?

    @Query("SELECT * FROM persons WHERE id = :personId")
    fun observePerson(personId: String): Flow<PersonEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAgreement(agreement: SubcontractAgreementEntity)

    @Query("SELECT * FROM job_person_assignments WHERE jobId = :jobId ORDER BY startDate, id")
    fun observeJobAssignments(jobId: String): Flow<List<JobPersonAssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJobAssignment(assignment: JobPersonAssignmentEntity)

    @Query("DELETE FROM job_person_assignments WHERE id = :assignmentId")
    suspend fun deleteJobAssignment(assignmentId: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubcontractorPayment(payment: SubcontractorPaymentEntity)

    @Query("SELECT * FROM subcontractor_payments WHERE agreementId = :agreementId AND isVoid = 0 ORDER BY paymentDate DESC")
    fun observeSubcontractorPayments(agreementId: String): Flow<List<SubcontractorPaymentEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM subcontractor_payments WHERE agreementId = :agreementId AND isVoid = 0")
    fun observeSubcontractorPaidTotal(agreementId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(p.amountKurus), 0) FROM subcontractor_payments p INNER JOIN subcontract_agreements a ON a.id = p.agreementId WHERE a.jobId = :jobId AND p.isVoid = 0 AND p.fundingSource = :source")
    fun observeJobSubcontractorPaymentsBySource(jobId: String, source: String): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMaterial(material: MaterialExpenseEntity)

    @Query("SELECT * FROM material_expenses WHERE jobId = :jobId AND isVoid = 0 ORDER BY purchaseDate DESC")
    fun observeMaterials(jobId: String): Flow<List<MaterialExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM material_expenses WHERE agreementId = :agreementId AND accountingTreatment = 'DEDUCT_FROM_SUBCONTRACT' AND isVoid = 0")
    fun observeMaterialDeductionTotal(agreementId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM material_expenses WHERE jobId = :jobId AND accountingTreatment = 'SEPARATE_JOB_EXPENSE' AND isVoid = 0")
    fun observeSeparateMaterialExpenseTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM other_expenses WHERE jobId = :jobId AND isVoid = 0")
    fun observeOtherExpenseTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(agreedAmountKurus), 0) FROM subcontract_agreements WHERE jobId = :jobId AND status != 'CANCELLED'")
    fun observeSubcontractCostTotal(jobId: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM job_payments WHERE isVoid = 0")
    fun observeAllCollections(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmployer(employer: EmployerEntity)

    @Query("SELECT * FROM employers WHERE isActive = 1 ORDER BY name COLLATE NOCASE")
    fun observeEmployers(): Flow<List<EmployerEntity>>

    @Query("SELECT * FROM employers WHERE id = :id LIMIT 1")
    fun observeEmployer(id: String): Flow<EmployerEntity?>

    @Query("SELECT * FROM employers WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findEmployerByName(name: String): EmployerEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDailyWageRecord(record: DailyWageRecordEntity)

    @Query("SELECT * FROM daily_wage_records WHERE isVoid = 0 ORDER BY recordDate DESC, createdAt DESC")
    fun observeWageRecords(): Flow<List<DailyWageRecordEntity>>

    @Query("SELECT * FROM daily_wage_records WHERE id = :id LIMIT 1")
    fun observeWageRecord(id: String): Flow<DailyWageRecordEntity?>

    @Query("SELECT l.* FROM daily_wage_lines l INNER JOIN daily_wage_records r ON r.id = l.recordId WHERE r.isVoid = 0 ORDER BY l.id")
    fun observeAllWageLines(): Flow<List<DailyWageLineEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDailyWageLine(line: DailyWageLineEntity)

    @Query("SELECT * FROM daily_wage_lines WHERE recordId = :recordId ORDER BY id")
    fun observeWageLines(recordId: String): Flow<List<DailyWageLineEntity>>

    @Query("SELECT * FROM daily_wage_lines WHERE recordId = :recordId ORDER BY id")
    suspend fun getWageLines(recordId: String): List<DailyWageLineEntity>

    @Query("SELECT * FROM daily_wage_lines WHERE id = :lineId LIMIT 1")
    suspend fun getWageLine(lineId: String): DailyWageLineEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWageCategory(crossRef: DailyWageWorkCategoryCrossRef)

    @Query("SELECT * FROM daily_wage_work_categories WHERE recordId = :recordId")
    suspend fun getWageCategoryRefs(recordId: String): List<DailyWageWorkCategoryCrossRef>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWageCollection(collection: WageCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWageCollectionAllocation(allocation: WageCollectionAllocationEntity)

    @Query("SELECT * FROM wage_collections WHERE recordId = :recordId AND isVoid = 0 ORDER BY paymentDate DESC, id DESC")
    fun observeWageCollections(recordId: String): Flow<List<WageCollectionEntity>>

    @Query("SELECT * FROM wage_collection_allocations WHERE collectionId = :collectionId AND collectionId IN (SELECT id FROM wage_collections WHERE isVoid = 0) ORDER BY id")
    fun observeWageAllocations(collectionId: String): Flow<List<WageCollectionAllocationEntity>>

    @Query("SELECT a.id AS allocationId, a.wageLineId AS wageLineId, c.paymentMode AS paymentMode, a.allocatedAmountKurus AS allocatedAmountKurus FROM wage_collection_allocations a INNER JOIN wage_collections c ON c.id = a.collectionId WHERE c.recordId = :recordId AND c.isVoid = 0")
    fun observeWageAllocationsForRecord(recordId: String): Flow<List<WageAllocationLedgerRow>>

    @Query("SELECT d.* FROM wage_distributions d INNER JOIN wage_collection_allocations a ON a.id = d.collectionAllocationId INNER JOIN wage_collections c ON c.id = a.collectionId WHERE c.recordId = :recordId AND c.isVoid = 0 AND d.isVoid = 0")
    fun observeWageDistributionsForRecord(recordId: String): Flow<List<WageDistributionEntity>>

    @Query("SELECT p.* FROM daily_wage_cost_payments p INNER JOIN daily_wage_lines l ON l.id = p.wageLineId WHERE l.recordId = :recordId AND p.isVoid = 0")
    fun observeWageCostPaymentsForRecord(recordId: String): Flow<List<DailyWageCostPaymentEntity>>

    @Query("SELECT COALESCE(SUM(a.allocatedAmountKurus), 0) FROM wage_collection_allocations a INNER JOIN wage_collections c ON c.id = a.collectionId WHERE a.wageLineId = :wageLineId AND c.isVoid = 0")
    suspend fun getWageCollectedForLine(wageLineId: String): Long

    @Query("SELECT * FROM wage_collection_allocations WHERE id = :allocationId LIMIT 1")
    suspend fun getWageAllocation(allocationId: String): WageCollectionAllocationEntity?

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM wage_distributions WHERE collectionAllocationId = :allocationId AND isVoid = 0")
    suspend fun getWageDistributedForAllocation(allocationId: String): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWageDistribution(distribution: WageDistributionEntity)

    @Query("SELECT * FROM wage_distributions WHERE collectionAllocationId = :allocationId AND isVoid = 0 ORDER BY paymentDate DESC, id DESC")
    fun observeWageDistributions(allocationId: String): Flow<List<WageDistributionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDailyWageCostPayment(payment: DailyWageCostPaymentEntity)

    @Query("SELECT * FROM daily_wage_cost_payments WHERE wageLineId = :wageLineId AND isVoid = 0 ORDER BY paymentDate DESC, id DESC")
    fun observeWageCostPayments(wageLineId: String): Flow<List<DailyWageCostPaymentEntity>>

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM daily_wage_cost_payments WHERE wageLineId = :wageLineId AND isVoid = 0")
    suspend fun getWageCostPaidForLine(wageLineId: String): Long

    @Query("UPDATE job_payments SET paymentDate = :date, amountKurus = :amount, note = :note WHERE id = :id")
    suspend fun updateJobPayment(id: String, date: String, amount: Long, note: String?)

    @Query("UPDATE job_payments SET isVoid = 1 WHERE id = :id")
    suspend fun voidJobPayment(id: String)

    @Query("UPDATE subcontractor_payments SET paymentDate = :date, amountKurus = :amount, note = :note, fundingSource = :fundingSource, linkedJobPaymentId = :linkedJobPaymentId WHERE id = :id")
    suspend fun updateSubcontractorPayment(id: String, date: String, amount: Long, note: String?, fundingSource: String, linkedJobPaymentId: String?)

    @Query("SELECT * FROM subcontractor_payments WHERE id = :id LIMIT 1")
    suspend fun getSubcontractorPayment(id: String): SubcontractorPaymentEntity?

    @Query("UPDATE subcontractor_payments SET isVoid = 1 WHERE id = :id")
    suspend fun voidSubcontractorPayment(id: String)

    @Query("UPDATE material_expenses SET itemName = :name, amountKurus = :amount, purchaseDate = :date, note = :note WHERE id = :id")
    suspend fun updateMaterial(id: String, name: String, amount: Long, date: String, note: String?)

    @Query("UPDATE material_expenses SET isVoid = 1 WHERE id = :id")
    suspend fun voidMaterial(id: String)

    @Query("UPDATE wage_collections SET paymentDate = :date, totalAmountKurus = :amount, note = :note WHERE id = :id")
    suspend fun updateWageCollection(id: String, date: String, amount: Long, note: String?)

    @Query("UPDATE wage_collections SET isVoid = 1 WHERE id = :id")
    suspend fun voidWageCollection(id: String)

    @Query("UPDATE wage_distributions SET paymentDate = :date, amountKurus = :amount, note = :note WHERE id = :id")
    suspend fun updateWageDistribution(id: String, date: String, amount: Long, note: String?)

    @Query("UPDATE wage_distributions SET isVoid = 1 WHERE id = :id")
    suspend fun voidWageDistribution(id: String)

    @Query("UPDATE daily_wage_cost_payments SET paymentDate = :date, amountKurus = :amount, note = :note WHERE id = :id")
    suspend fun updateWageCostPayment(id: String, date: String, amount: Long, note: String?)

    @Query("UPDATE daily_wage_cost_payments SET isVoid = 1 WHERE id = :id")
    suspend fun voidWageCostPayment(id: String)


    @Query("SELECT * FROM job_payments WHERE isVoid = 1 ORDER BY paymentDate DESC")
    fun observeVoidedJobPayments(): Flow<List<JobPaymentEntity>>

    @Query("UPDATE job_payments SET isVoid = 0 WHERE id = :id")
    suspend fun restoreJobPayment(id: String)

    @Query("SELECT * FROM subcontractor_payments WHERE isVoid = 1 ORDER BY paymentDate DESC")
    fun observeVoidedSubcontractorPayments(): Flow<List<SubcontractorPaymentEntity>>

    @Query("UPDATE subcontractor_payments SET isVoid = 0 WHERE id = :id")
    suspend fun restoreSubcontractorPayment(id: String)

    @Query("SELECT * FROM wage_collections WHERE isVoid = 1 ORDER BY paymentDate DESC")
    fun observeVoidedWageCollections(): Flow<List<WageCollectionEntity>>

    @Query("UPDATE wage_collections SET isVoid = 0 WHERE id = :id")
    suspend fun restoreWageCollection(id: String)

    @Query("SELECT * FROM wage_distributions WHERE isVoid = 1 ORDER BY paymentDate DESC")
    fun observeVoidedWageDistributions(): Flow<List<WageDistributionEntity>>

    @Query("UPDATE wage_distributions SET isVoid = 0 WHERE id = :id")
    suspend fun restoreWageDistribution(id: String)

    @Query("SELECT * FROM daily_wage_cost_payments WHERE isVoid = 1 ORDER BY paymentDate DESC")
    fun observeVoidedWageCostPayments(): Flow<List<DailyWageCostPaymentEntity>>

    @Query("UPDATE daily_wage_cost_payments SET isVoid = 0 WHERE id = :id")
    suspend fun restoreWageCostPayment(id: String)

    @Query("SELECT * FROM wage_distributions WHERE id = :id LIMIT 1")
    suspend fun getWageDistribution(id: String): WageDistributionEntity?

    @Query("SELECT * FROM daily_wage_cost_payments WHERE id = :id LIMIT 1")
    suspend fun getWageCostPayment(id: String): DailyWageCostPaymentEntity?

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM wage_distributions WHERE collectionAllocationId = :allocationId AND isVoid = 0 AND id != :excludedId")
    suspend fun getOtherWageDistributedForAllocation(allocationId: String, excludedId: String): Long

    @Query("SELECT COALESCE(SUM(amountKurus), 0) FROM daily_wage_cost_payments WHERE wageLineId = :wageLineId AND isVoid = 0 AND id != :excludedId")
    suspend fun getOtherWageCostPaidForLine(wageLineId: String, excludedId: String): Long

    @Query("SELECT * FROM material_expenses WHERE isVoid = 1 ORDER BY purchaseDate DESC")
    fun observeVoidedMaterials(): Flow<List<MaterialExpenseEntity>>

    @Query("UPDATE material_expenses SET isVoid = 0 WHERE id = :id")
    suspend fun restoreMaterial(id: String)

    @Query("SELECT * FROM daily_wage_records WHERE isVoid = 1 ORDER BY recordDate DESC")
    fun observeVoidedWageRecords(): Flow<List<DailyWageRecordEntity>>

    @Query("UPDATE daily_wage_records SET isVoid = 0 WHERE id = :id")
    suspend fun restoreWageRecord(id: String)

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