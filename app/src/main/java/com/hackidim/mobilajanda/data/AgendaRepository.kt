package com.hackidim.mobilajanda.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.hackidim.mobilajanda.domain.Calculations
import com.hackidim.mobilajanda.domain.MoneyFormatter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class WageLineDraftInput(
    val personId: String,
    val dailyRateKurus: Long,
    val dayFactorBps: Int,
    val dayKind: String,
    val note: String? = null
)

class AgendaRepository(private val db: AppDatabase) {
    val dao = db.dao()


    suspend fun createDatabaseBackup(context: Context, destination: Uri) = withContext(Dispatchers.IO) {
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
            if (cursor.moveToFirst() && cursor.getInt(0) != 0) error("Veritabanı yedekleme için hazırlanamadı.")
        }
        val source = context.getDatabasePath("mobil_ajanda.db")
        require(source.exists()) { "Veritabanı dosyası bulunamadı." }
        context.contentResolver.openOutputStream(destination, "wt")?.use { output ->
            source.inputStream().use { input -> input.copyTo(output) }
        } ?: error("Seçilen yedek konumu açılamadı.")
    }

    suspend fun restoreDatabaseBackup(context: Context, sourceUri: Uri) = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "mobil-ajanda-restore.tmp")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            staging.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Yedek dosyası okunamadı.")
        require(staging.length() > 0L) { "Yedek dosyası boş." }

        val checkDb = SQLiteDatabase.openDatabase(staging.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val integrity = checkDb.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "no result"
            }
            require(integrity == "ok") { "Yedek dosyası sağlam değil; mevcut veriler korunuyor." }
            require(checkDb.version in 1..3) { "Bu yedek dosyasının veritabanı sürümü desteklenmiyor." }
        } finally {
            checkDb.close()
        }

        // The caller restarts the process after this returns; Room is intentionally closed
        // before the database file is replaced to prevent stale connections and WAL replay.
        db.close()
        val target = context.getDatabasePath("mobil_ajanda.db")
        File(target.absolutePath + "-wal").delete()
        File(target.absolutePath + "-shm").delete()
        staging.copyTo(target, overwrite = true)
        staging.delete()
    }

    suspend fun seedDefaults() = db.withTransaction {
        val defaults = listOf(
            "Alçıpan" to "Duvar & Tavan", "Asma Tavan" to "Duvar & Tavan", "LED Tavan" to "Aydınlatma",
            "Karopan Tavan" to "Duvar & Tavan", "Klipin Tavan" to "Duvar & Tavan", "Akustik Tavan" to "Duvar & Tavan",
            "Bölme Duvar" to "Duvar & Tavan", "TV Ünitesi" to "Dekorasyon", "Kartonpiyer" to "Dekorasyon",
            "Stropiyer" to "Dekorasyon", "Boya" to "Dekorasyon", "İç Mekan Tadilatı" to "Tadilat"
        )
        defaults.forEachIndexed { index, (name, group) ->
            val normalized = MoneyFormatter.normalizeCategoryName(name)
            if (dao.findCategoryByNormalizedName(normalized) == null) {
                dao.insertCategory(WorkCategoryEntity(UUID.randomUUID().toString(), name, normalized, group, sortOrder = index))
            }
        }
        if (dao.observePersonsSnapshot().none { it.isMe }) {
            dao.insertPerson(PersonEntity(UUID.randomUUID().toString(), "Ben", roleType = "OWNER", isMe = true))
        }
    }

    suspend fun addEmployer(name: String, phone: String? = null, address: String? = null): String {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "İşveren adı zorunludur." }
        val existing = dao.findEmployerByName(clean)
        if (existing != null) return existing.id
        val id = UUID.randomUUID().toString()
        dao.insertEmployer(EmployerEntity(id, clean, phone, address))
        return id
    }

    suspend fun addDailyWageRecord(
        direction: String,
        date: String,
        employerId: String?,
        jobId: String?,
        location: String,
        notes: String?,
        categoryIds: List<String>,
        lines: List<WageLineDraftInput>
    ): String = db.withTransaction {
        require(direction == "INCOME" || direction == "EXPENSE") { "Yevmiye türü geçersiz." }
        require(location.isNotBlank()) { "Çalışma yeri zorunludur." }
        require(lines.isNotEmpty()) { "En az bir kişi eklemelisin." }
        if (direction == "INCOME") require(!employerId.isNullOrBlank()) { "İşveren seçmelisin." }
        if (direction == "EXPENSE") require(!jobId.isNullOrBlank()) { "Kendi işlerinden birini seçmelisin." }
        val recordId = UUID.randomUUID().toString()
        dao.insertDailyWageRecord(DailyWageRecordEntity(recordId, direction, date, employerId, jobId, location.trim(), notes?.ifBlank { null }))
        categoryIds.distinct().forEach { dao.insertWageCategory(DailyWageWorkCategoryCrossRef(recordId, it)) }
        lines.forEach { draft ->
            require(draft.dailyRateKurus > 0) { "Günlük yevmiye sıfırdan büyük olmalı." }
            require(draft.dayFactorBps in 1..100_000) { "Gün katsayısı 0 ile 10 arasında olmalı." }
            val person = dao.getPerson(draft.personId) ?: error("Kişi kaydı bulunamadı.")
            val earned = Calculations.wageEarned(draft.dailyRateKurus, draft.dayFactorBps)
            val countsAsProjectCost = direction == "EXPENSE" && !person.isMe
            dao.insertDailyWageLine(
                DailyWageLineEntity(
                    id = UUID.randomUUID().toString(), recordId = recordId, personId = person.id,
                    dayKind = draft.dayKind, dayFactorBps = draft.dayFactorBps,
                    dailyRateKurus = draft.dailyRateKurus, earnedAmountKurus = earned,
                    isMeAtRecordTime = person.isMe, countsAsProjectCost = countsAsProjectCost,
                    note = draft.note?.ifBlank { null }
                )
            )
        }
        recordId
    }

    suspend fun addIncomeCollection(
        recordId: String,
        mode: String,
        date: String,
        allocations: List<Pair<String, Long>>,
        note: String?
    ) = db.withTransaction {
        require(mode == "DIRECT" || mode == "BULK_TO_ME") { "Ödeme yöntemi geçersiz." }
        require(allocations.isNotEmpty() && allocations.all { it.second > 0 }) { "Ödeme dağılımını gir." }
        require(allocations.map { it.first }.distinct().size == allocations.size) { "Aynı kişiyi iki kez seçemezsin." }
        allocations.forEach { (lineId, amount) ->
            val line = dao.getWageLine(lineId) ?: error("Yevmiye satırı bulunamadı.")
            val previouslyCollected = dao.getWageCollectedForLine(lineId)
            require(amount <= line.earnedAmountKurus - previouslyCollected) { "Ödeme, kişinin kalan yevmiyesini aşamaz." }
        }
        val total = allocations.sumOf { it.second }
        val collectionId = UUID.randomUUID().toString()
        dao.insertWageCollection(WageCollectionEntity(collectionId, recordId, mode, date, total, note?.ifBlank { null }))
        allocations.forEach { (lineId, amount) ->
            dao.insertWageCollectionAllocation(WageCollectionAllocationEntity(UUID.randomUUID().toString(), collectionId, lineId, amount))
        }
    }

    suspend fun distributeIncomeAllocation(allocationId: String, date: String, amountKurus: Long, note: String?) = db.withTransaction {
        require(amountKurus > 0) { "Dağıtılacak tutar sıfırdan büyük olmalı." }
        val allocation = dao.getWageAllocation(allocationId) ?: error("Dağıtım kaydı bulunamadı.")
        val already = dao.getWageDistributedForAllocation(allocationId)
        require(amountKurus <= allocation.allocatedAmountKurus - already) { "Dağıtım, elindeki tutarı aşamaz." }
        dao.insertWageDistribution(WageDistributionEntity(UUID.randomUUID().toString(), allocationId, date, amountKurus, note?.ifBlank { null }))
    }

    suspend fun addWageCostPayment(wageLineId: String, date: String, amountKurus: Long, note: String?) = db.withTransaction {
        require(amountKurus > 0) { "Ödeme sıfırdan büyük olmalı." }
        val line = dao.getWageLine(wageLineId) ?: error("Yevmiye satırı bulunamadı.")
        require(line.countsAsProjectCost) { "Kendi emeğin için ödeme borcu oluşturulmaz." }
        val already = dao.getWageCostPaidForLine(wageLineId)
        require(amountKurus <= line.earnedAmountKurus - already) { "Ödeme, kalan yevmiyeyi aşamaz." }
        dao.insertDailyWageCostPayment(DailyWageCostPaymentEntity(UUID.randomUUID().toString(), wageLineId, date, amountKurus, note = note?.ifBlank { null }))
    }

    suspend fun updateJobPayment(id: String, date: String, amountKurus: Long, note: String?) {
        require(amountKurus > 0) { "Tahsilat tutarı sıfırdan büyük olmalıdır." }
        dao.updateJobPayment(id, date, amountKurus, note?.ifBlank { null })
    }

    suspend fun voidJobPayment(id: String) = dao.voidJobPayment(id)

    suspend fun updateSubcontractorPayment(id: String, date: String, amountKurus: Long, note: String?, fundingSource: String) = db.withTransaction {
        require(amountKurus > 0) { "Ödeme tutarı sıfırdan büyük olmalıdır." }
        require(fundingSource in setOf("JOB_CASH", "PERSONAL", "CUSTOMER_DIRECT")) { "Ödeme kaynağı geçersiz." }
        val existing = dao.getSubcontractorPayment(id) ?: error("Taşeron ödeme kaydı bulunamadı.")
        require(!existing.isVoid) { "İptal edilen kayıt geri yüklenmeden düzenlenemez." }
        val cleanNote = note?.ifBlank { null }
        var linkedJobPaymentId = existing.linkedJobPaymentId
        if (fundingSource == "CUSTOMER_DIRECT") {
            if (linkedJobPaymentId == null) {
                val agreement = dao.getAgreement(existing.agreementId) ?: error("Taşeron anlaşması bulunamadı.")
                linkedJobPaymentId = UUID.randomUUID().toString()
                dao.insertJobPayment(JobPaymentEntity(
                    linkedJobPaymentId, agreement.jobId, date, amountKurus,
                    method = "DIRECT_TO_CONTRACTOR",
                    note = cleanNote?.let { "Müşteri doğrudan taşerona ödedi · $it" } ?: "Müşteri doğrudan taşerona ödedi"
                ))
            } else {
                dao.updateJobPayment(
                    linkedJobPaymentId, date, amountKurus,
                    cleanNote?.let { "Müşteri doğrudan taşerona ödedi · $it" } ?: "Müşteri doğrudan taşerona ödedi"
                )
                // Re-activate the linked settlement if it was previously voided independently.
                dao.restoreJobPayment(linkedJobPaymentId)
            }
        } else if (linkedJobPaymentId != null) {
            dao.voidJobPayment(linkedJobPaymentId)
            linkedJobPaymentId = null
        }
        dao.updateSubcontractorPayment(id, date, amountKurus, cleanNote, fundingSource, linkedJobPaymentId)
    }

    suspend fun voidSubcontractorPayment(id: String) = db.withTransaction {
        val payment = dao.getSubcontractorPayment(id) ?: return@withTransaction
        dao.voidSubcontractorPayment(id)
        payment.linkedJobPaymentId?.let { dao.voidJobPayment(it) }
    }

    suspend fun updateMaterial(id: String, name: String, date: String, amountKurus: Long, note: String?) {
        require(name.isNotBlank()) { "Malzeme adı zorunludur." }
        require(amountKurus > 0) { "Malzeme tutarı sıfırdan büyük olmalıdır." }
        dao.updateMaterial(id, name.trim(), amountKurus, date, note?.ifBlank { null })
    }

    suspend fun voidMaterial(id: String) = dao.voidMaterial(id)

    suspend fun updateWageDistribution(id: String, date: String, amountKurus: Long, note: String?) = db.withTransaction {
        require(amountKurus > 0) { "Dağıtım tutarı sıfırdan büyük olmalıdır." }
        val distribution = dao.getWageDistribution(id) ?: error("Dağıtım kaydı bulunamadı.")
        require(!distribution.isVoid) { "İptal edilen kayıt geri yüklenmeden düzenlenemez." }
        val allocation = dao.getWageAllocation(distribution.collectionAllocationId) ?: error("Tahsilat kaydı bulunamadı.")
        val otherDistributed = dao.getOtherWageDistributedForAllocation(allocation.id, id)
        require(amountKurus <= allocation.allocatedAmountKurus - otherDistributed) { "Dağıtım, toplanan tutarı aşamaz." }
        dao.updateWageDistribution(id, date, amountKurus, note?.ifBlank { null })
    }

    suspend fun voidWageDistribution(id: String) = db.withTransaction {
        dao.voidWageDistribution(id)
    }

    suspend fun updateWageCostPayment(id: String, date: String, amountKurus: Long, note: String?) = db.withTransaction {
        require(amountKurus > 0) { "Ödeme tutarı sıfırdan büyük olmalıdır." }
        val payment = dao.getWageCostPayment(id) ?: error("İşçi ödeme kaydı bulunamadı.")
        require(!payment.isVoid) { "İptal edilen kayıt geri yüklenmeden düzenlenemez." }
        val line = dao.getWageLine(payment.wageLineId) ?: error("Yevmiye satırı bulunamadı.")
        val otherPaid = dao.getOtherWageCostPaidForLine(line.id, id)
        require(amountKurus <= line.earnedAmountKurus - otherPaid) { "Ödeme, kişinin hak edişini aşamaz." }
        dao.updateWageCostPayment(id, date, amountKurus, note?.ifBlank { null })
    }

    suspend fun voidWageCostPayment(id: String) = dao.voidWageCostPayment(id)


    suspend fun restoreJobPayment(id: String) = dao.restoreJobPayment(id)
    suspend fun restoreSubcontractorPayment(id: String) = db.withTransaction {
        val payment = dao.getSubcontractorPayment(id) ?: error("Taşeron ödeme kaydı bulunamadı.")
        dao.restoreSubcontractorPayment(id)
        payment.linkedJobPaymentId?.let { dao.restoreJobPayment(it) }
    }
    suspend fun restoreMaterial(id: String) = dao.restoreMaterial(id)
    suspend fun restoreWageRecord(id: String) = db.withTransaction {
        dao.restoreWageRecord(id)
    }
    suspend fun restoreWageCollection(id: String) = dao.restoreWageCollection(id)
    suspend fun restoreWageDistribution(id: String) = dao.restoreWageDistribution(id)
    suspend fun restoreWageCostPayment(id: String) = dao.restoreWageCostPayment(id)

    suspend fun addJob(
        name: String, customerName: String?, address: String?, date: String?, status: String,
        agreedAmountKurus: Long, notes: String?, categoryIds: List<String>
    ): String = db.withTransaction {
        val customerId = customerName?.trim()?.takeIf { it.isNotEmpty() }?.let { label ->
            (dao.findCustomerByName(label) ?: CustomerEntity(UUID.randomUUID().toString(), label).also { dao.insertCustomer(it) }).id
        }
        val id = UUID.randomUUID().toString()
        dao.insertJob(
            JobEntity(
                id = id,
                name = name.trim(),
                customerId = customerId,
                address = address?.takeIf(String::isNotBlank),
                startDate = date,
                status = status,
                agreedAmountKurus = agreedAmountKurus,
                notes = notes?.ifBlank { null }
            )
        )
        categoryIds.distinct().forEach { dao.insertJobCategory(JobWorkCategoryCrossRef(id, it)) }
        id
    }

    suspend fun addCustomer(name: String, phone: String? = null, address: String? = null): String {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Müşteri adı zorunludur." }
        val existing = dao.findCustomerByName(clean)
        if (existing != null) return existing.id
        val id = UUID.randomUUID().toString()
        dao.insertCustomer(CustomerEntity(id, clean, phone, address))
        return id
    }

    suspend fun addPerson(name: String, phone: String? = null, isMe: Boolean = false, roleType: String = "WORKER"): String = db.withTransaction {
        require(name.isNotBlank()) { "Kişi adı zorunludur." }
        val id = UUID.randomUUID().toString()
        if (isMe) dao.clearMeFlag()
        dao.insertPerson(PersonEntity(id, name.trim(), phone, roleType, isMe))
        id
    }

    suspend fun setMe(personId: String) = db.withTransaction {
        dao.clearMeFlag()
        dao.setMeFlag(personId)
    }

    suspend fun addCategory(name: String, group: String? = null, colorHex: String? = null): String {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        require(clean.isNotEmpty()) { "İş kalemi adı zorunludur." }
        val normalized = MoneyFormatter.normalizeCategoryName(clean)
        require(dao.findCategoryByNormalizedName(normalized) == null) { "Bu iş kalemi zaten listede var." }
        val id = UUID.randomUUID().toString()
        dao.insertCategory(WorkCategoryEntity(id, clean, normalized, group?.trim()?.ifBlank { null }, colorHex))
        return id
    }

    suspend fun renameCategory(id: String, name: String, group: String?, colorHex: String?) {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        require(clean.isNotEmpty()) { "İş kalemi adı zorunludur." }
        val normalized = MoneyFormatter.normalizeCategoryName(clean)
        val duplicate = dao.findCategoryByNormalizedName(normalized)
        require(duplicate == null || duplicate.id == id) { "Bu isimde başka bir iş kalemi var." }
        dao.renameCategory(id, clean, normalized, group?.trim()?.ifBlank { null }, colorHex)
    }

    suspend fun archiveCategory(id: String) = dao.setCategoryActive(id, false)
    suspend fun restoreCategory(id: String) = dao.setCategoryActive(id, true)
    suspend fun favoriteCategory(id: String, favorite: Boolean) = dao.setCategoryFavorite(id, favorite)
    suspend fun reorderCategories(orderedIds: List<String>) {
        db.withTransaction { orderedIds.forEachIndexed { index, id -> dao.setCategoryOrder(id, index) } }
    }
    suspend fun mergeCategories(sourceId: String, targetId: String) {
        require(sourceId != targetId) { "Aynı kalemler birleştirilemez." }
        dao.mergeCategory(sourceId, targetId)
    }

    suspend fun addJobPayment(jobId: String, date: String, amountKurus: Long, note: String?) {
        require(amountKurus > 0) { "Ödeme tutarı sıfırdan büyük olmalıdır." }
        dao.insertJobPayment(JobPaymentEntity(UUID.randomUUID().toString(), jobId, date, amountKurus, note = note?.ifBlank { null }))
    }

    suspend fun assignPersonToJob(jobId: String, personId: String, role: String, date: String? = null, note: String? = null) {
        require(role in setOf("WORKER", "SUBCONTRACTOR", "ELECTRICIAN", "PLASTERER", "OTHER"))
        dao.insertJobAssignment(JobPersonAssignmentEntity(UUID.randomUUID().toString(), jobId, personId, role, date, note = note?.ifBlank { null }))
    }

    suspend fun removeJobAssignment(id: String) = dao.deleteJobAssignment(id)

    suspend fun addAgreement(jobId: String, personId: String, scopeType: String, amountKurus: Long, date: String, notes: String?): String {
        require(amountKurus >= 0) { "Anlaşma tutarı negatif olamaz." }
        val id = UUID.randomUUID().toString()
        dao.insertAgreement(SubcontractAgreementEntity(id, jobId, personId, scopeType, amountKurus, date, notes?.ifBlank { null }))
        return id
    }

    suspend fun addSubcontractorPayment(agreementId: String, date: String, amountKurus: Long, note: String?, fundingSource: String) = db.withTransaction {
        require(amountKurus > 0) { "Ödeme tutarı sıfırdan büyük olmalıdır." }
        require(fundingSource in setOf("JOB_CASH", "PERSONAL", "CUSTOMER_DIRECT")) { "Ödeme kaynağı geçersiz." }
        val cleanNote = note?.ifBlank { null }
        var linkedJobPaymentId: String? = null
        if (fundingSource == "CUSTOMER_DIRECT") {
            val agreement = dao.getAgreement(agreementId) ?: error("Taşeron anlaşması bulunamadı.")
            linkedJobPaymentId = UUID.randomUUID().toString()
            dao.insertJobPayment(JobPaymentEntity(
                linkedJobPaymentId, agreement.jobId, date, amountKurus,
                method = "DIRECT_TO_CONTRACTOR",
                note = cleanNote?.let { "Müşteri doğrudan taşerona ödedi · $it" } ?: "Müşteri doğrudan taşerona ödedi"
            ))
        }
        dao.insertSubcontractorPayment(SubcontractorPaymentEntity(
            UUID.randomUUID().toString(), agreementId, date, amountKurus,
            note = cleanNote, fundingSource = fundingSource, linkedJobPaymentId = linkedJobPaymentId
        ))
    }

    suspend fun addMaterial(
        jobId: String, agreementId: String?, name: String, amountKurus: Long, date: String,
        scopeType: String?, treatment: String?, note: String?
    ) {
        require(name.isNotBlank()) { "Malzeme adı zorunludur." }
        require(amountKurus > 0) { "Malzeme tutarı sıfırdan büyük olmalıdır." }
        val selectedTreatment = treatment ?: if (agreementId == null) Calculations.SEPARATE_JOB_EXPENSE else Calculations.materialTreatmentDefault(scopeType ?: "LABOR_ONLY")
        require(selectedTreatment in setOf(Calculations.DEDUCT_FROM_SUBCONTRACT, Calculations.SEPARATE_JOB_EXPENSE))
        if (agreementId == null) require(selectedTreatment == Calculations.SEPARATE_JOB_EXPENSE) { "Taşerona bağlı olmayan malzeme ayrı gider olmalıdır." }
        dao.insertMaterial(MaterialExpenseEntity(UUID.randomUUID().toString(), jobId, agreementId, name.trim(), amountKurus = amountKurus, purchaseDate = date, accountingTreatment = selectedTreatment, note = note?.ifBlank { null }))
    }
}