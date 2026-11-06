package com.hackidim.mobilajanda.data

import androidx.room.withTransaction
import com.hackidim.mobilajanda.domain.Calculations
import com.hackidim.mobilajanda.domain.MoneyFormatter
import java.util.UUID

class AgendaRepository(private val db: AppDatabase) {
    val dao = db.dao()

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
    }

    suspend fun addJob(
        name: String, customerName: String?, address: String?, date: String?, status: String,
        agreedAmountKurus: Long, notes: String?, categoryIds: List<String>
    ): String = db.withTransaction {
        val customerId = customerName?.trim()?.takeIf { it.isNotEmpty() }?.let { label ->
            (dao.findCustomerByName(label) ?: CustomerEntity(UUID.randomUUID().toString(), label).also { dao.insertCustomer(it) }).id
        }
        val id = UUID.randomUUID().toString()
        dao.insertJob(JobEntity(id, name.trim(), customerId, address?.takeIf(String::isNotBlank), date, status, agreedAmountKurus, notes))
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

    suspend fun addAgreement(jobId: String, personId: String, scopeType: String, amountKurus: Long, date: String, notes: String?): String {
        require(amountKurus >= 0) { "Anlaşma tutarı negatif olamaz." }
        val id = UUID.randomUUID().toString()
        dao.insertAgreement(SubcontractAgreementEntity(id, jobId, personId, scopeType, amountKurus, date, notes?.ifBlank { null }))
        return id
    }

    suspend fun addSubcontractorPayment(agreementId: String, date: String, amountKurus: Long, note: String?) {
        require(amountKurus > 0) { "Ödeme tutarı sıfırdan büyük olmalıdır." }
        dao.insertSubcontractorPayment(SubcontractorPaymentEntity(UUID.randomUUID().toString(), agreementId, date, amountKurus, note = note?.ifBlank { null }))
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