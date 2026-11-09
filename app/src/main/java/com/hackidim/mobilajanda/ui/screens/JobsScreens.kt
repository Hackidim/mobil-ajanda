package com.hackidim.mobilajanda.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hackidim.mobilajanda.data.AgendaRepository
import com.hackidim.mobilajanda.data.JobEntity
import com.hackidim.mobilajanda.data.SubcontractAgreementEntity
import com.hackidim.mobilajanda.data.WorkCategoryEntity
import com.hackidim.mobilajanda.domain.MoneyFormatter
import com.hackidim.mobilajanda.ui.components.MoneyField
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(
    repository: AgendaRepository,
    padding: PaddingValues,
    isReports: Boolean = false,
    onOpenJob: (String) -> Unit
) {
    val jobs by repository.dao.observeJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    val active = jobs.count { it.status == "ACTIVE" }
    val planned = jobs.count { it.status == "PLANNED" }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(if (isReports) "Genel görünüm" else "Günaydın, usta", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(if (isReports) "İş defterinin güncel özeti" else "İşlerinin ve hesaplarının kontrolü sende.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SummaryCard("Aktif işler", active.toString(), "Şu anda devam eden", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            SummaryCard("Planlanan", planned.toString(), "Başlamayı bekleyen", Modifier.weight(1f), MaterialTheme.colorScheme.secondary)
        }
        Spacer(Modifier.height(18.dp))
        Text("Son işler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (jobs.isEmpty()) EmptyState("Henüz iş kaydı yok", "İlk şantiyeni ekleyerek defterini oluşturmaya başla.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(jobs.take(5), key = { it.id }) { job -> JobCard(repository, job, onClick = { onOpenJob(job.id) }) }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, caption: String, modifier: Modifier, accent: androidx.compose.ui.graphics.Color) {
    ElevatedCard(modifier = modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp)) {
            Surface(color = accent.copy(alpha = .12f), shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Default.Work, null, Modifier.padding(8.dp).size(18.dp), tint = accent)
            }
            Spacer(Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun JobsScreen(
    repository: AgendaRepository,
    padding: PaddingValues,
    onCreate: () -> Unit,
    onOpen: (String) -> Unit
) {
    val jobs by repository.dao.observeJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    var query by remember { mutableStateOf("") }
    val filtered = jobs.filter { it.name.contains(query, true) || (it.address?.contains(query, true) == true) }
    Scaffold(
        modifier = Modifier.padding(padding),
        topBar = { androidx.compose.material3.TopAppBar(title = { Text("İş defteri", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = { FloatingActionButton(onClick = onCreate, containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary) { Icon(Icons.Default.Add, "Yeni iş") } }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("İş veya adres ara") })
            Spacer(Modifier.height(12.dp))
            Text("${filtered.size} kayıt", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) EmptyState("Aradığın iş bulunamadı", "Yeni bir iş ekleyebilir veya aramayı temizleyebilirsin.")
            else LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { JobCard(repository, it, onClick = { onOpen(it.id) }) }
            }
        }
    }
}

@Composable
private fun JobCard(repository: AgendaRepository, job: JobEntity, onClick: () -> Unit) {
    val paid by repository.dao.observeJobPaidTotal(job.id).collectAsStateWithLifecycle(initialValue = 0L)
    val customerName by repository.dao.observeCustomerName(job.customerId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    val remaining = job.agreedAmountKurus - paid
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = .08f)) {
                Icon(Icons.Default.Construction, null, Modifier.padding(12.dp).size(22.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(job.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(customerName ?: "Müşteri eklenmedi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(job.address ?: "Adres eklenmedi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                Text("${statusLabel(job.status)}  ·  ${if (remaining >= 0) "Kalan alacak" else "Fazla tahsilat"} ${MoneyFormatter.formatKurus(kotlin.math.abs(remaining), true)}", style = MaterialTheme.typography.labelMedium)
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun roleLabel(role: String) = when (role) {
    "WORKER" -> "İşçi"
    "SUBCONTRACTOR" -> "Taşeron"
    "ELECTRICIAN" -> "Elektrikçi"
    "PLASTERER" -> "Sıvacı"
    else -> "Ekip üyesi"
}

private fun statusLabel(status: String) = when (status) {
    "ACTIVE" -> "Devam ediyor"
    "PLANNED" -> "Planlandı"
    "ON_HOLD" -> "Beklemede"
    "COMPLETED" -> "Tamamlandı"
    else -> "İptal"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobFormScreen(repository: AgendaRepository, padding: PaddingValues, onBack: () -> Unit, onSaved: (String) -> Unit) {
    val categories by repository.dao.observeActiveCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    var name by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var status by remember { mutableStateOf("ACTIVE") }
    var notes by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var showAddCategory by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(modifier = Modifier.padding(padding), topBar = {
        TopAppBar(title = { Text("Yeni iş", fontWeight = FontWeight.Bold) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Geri") } })
    }) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionTitle("İş bilgileri") }
            item { OutlinedTextField(name, { name = it; error = null }, Modifier.fillMaxWidth(), label = { Text("İş / şantiye adı *") }, singleLine = true) }
            item { OutlinedTextField(customer, { customer = it }, Modifier.fillMaxWidth(), label = { Text("Müşteri / işveren") }, singleLine = true) }
            item { OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Şantiye adresi") }) }
            item { MoneyField(amount, { amount = it }, Modifier.fillMaxWidth(), label = "Anlaşılan toplam ücret (₺)") }
            item { OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Başlangıç tarihi (gg.aa.yyyy)") }, singleLine = true) }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("ACTIVE" to "Devam", "PLANNED" to "Planlandı", "ON_HOLD" to "Beklemede").forEachIndexed { index, pair ->
                        SegmentedButton(selected = status == pair.first, onClick = { status = pair.first }, shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(pair.second) }
                    }
                }
            }
            item { SectionTitle("Yapılacak iş kalemleri") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.forEach { category ->
                        val checked = category.id in selected
                        AssistChip(onClick = { if (checked) selected.remove(category.id) else selected.add(category.id) }, label = { Text(category.name) }, leadingIcon = if (checked) ({ Text("✓") }) else null)
                    }
                }
                TextButtonWithAdd("Listede yok mu?  + Ekle") { showAddCategory = true }
                categoryError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            item { OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notlar") }, minLines = 2) }
            item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
            item {
                Button(onClick = {
                    if (name.isBlank()) { error = "İş / şantiye adı zorunludur."; return@Button }
                    val isoDate = parseTurkishDate(date)
                    if (isoDate == null) { error = "Tarihi gg.aa.yyyy biçiminde gir."; return@Button }
                    val amountKurus = if (amount.isBlank()) 0L else MoneyFormatter.parseKurus(amount)
                    if (amount.isNotBlank() && amountKurus == null) { error = "Tutar biçimini kontrol et."; return@Button }
                    saving = true
                    scope.launch {
                        runCatching { repository.addJob(name, customer, address, isoDate, status, amountKurus ?: 0L, notes, selected.toList()) }
                            .onSuccess(onSaved).onFailure { error = it.message ?: "Kayıt yapılamadı." }
                        saving = false
                    }
                }, modifier = Modifier.fillMaxWidth().height(54.dp), enabled = !saving) { Text(if (saving) "Kaydediliyor…" else "İŞİ KAYDET") }
            }
        }
    }
    if (showAddCategory) AddCategoryDialog(repository, onDismiss = { showAddCategory = false }, onCreated = { id -> selected.add(id); showAddCategory = false })
}

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun JobDetailScreen(repository: AgendaRepository, jobId: String, padding: PaddingValues, onBack: () -> Unit) {
    val job by repository.dao.observeJob(jobId).collectAsStateWithLifecycle(initialValue = null)
    val payments by repository.dao.observeJobPayments(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val paid by repository.dao.observeJobPaidTotal(jobId).collectAsStateWithLifecycle(initialValue = 0L)
    val cashReceived by repository.dao.observeJobCashReceivedTotal(jobId).collectAsStateWithLifecycle(initialValue = 0L)
    val directSettlement by repository.dao.observeJobDirectSettlementTotal(jobId).collectAsStateWithLifecycle(initialValue = 0L)
    val paidFromJobCash by repository.dao.observeJobSubcontractorPaymentsBySource(jobId, "JOB_CASH").collectAsStateWithLifecycle(initialValue = 0L)
    val paidFromPersonal by repository.dao.observeJobSubcontractorPaymentsBySource(jobId, "PERSONAL").collectAsStateWithLifecycle(initialValue = 0L)
    val categories by repository.dao.observeJobCategories(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val customerName by repository.dao.observeCustomerName(job?.customerId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    val agreements by repository.dao.observeAgreements(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val assignments by repository.dao.observeJobAssignments(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    val materials by repository.dao.observeMaterials(jobId).collectAsStateWithLifecycle(initialValue = emptyList())
    var dialog by remember { mutableStateOf("") }
    var selectedAgreement by remember { mutableStateOf<SubcontractAgreementEntity?>(null) }
    var editTarget by remember { mutableStateOf<LedgerEditEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<LedgerEditEntry?>(null) }
    var ledgerError by remember { mutableStateOf<String?>(null) }
    val people by repository.dao.observePersons().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    Scaffold(modifier = Modifier.padding(padding), topBar = {
        TopAppBar(title = { Text(job?.name ?: "İş detayı", fontWeight = FontWeight.Bold) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Geri") } })
    }) { inner ->
        if (job == null) Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { Text("İş kaydı bulunamadı.") }
        else LazyColumn(Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ElevatedCard(shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text(statusLabel(job!!.status), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
                        Text(job!!.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(customerName ?: "Müşteri eklenmedi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(job!!.address ?: "Adres eklenmedi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Divider(Modifier.padding(vertical = 12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column { Text("Anlaşma bedeli", style = MaterialTheme.typography.labelMedium); Text(MoneyFormatter.formatKurus(job!!.agreedAmountKurus, true), fontWeight = FontWeight.Bold) }
                            Column(horizontalAlignment = Alignment.End) { Text("Müşteri hesabına ödenen", style = MaterialTheme.typography.labelMedium); Text(MoneyFormatter.formatKurus(paid, true), color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold) }
                        }
                        Spacer(Modifier.height(10.dp))
                        val remain = job!!.agreedAmountKurus - paid
                        Text(if (remain >= 0) "Kalan müşteri alacağı" else "Fazla tahsilat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(MoneyFormatter.formatKurus(kotlin.math.abs(remain), true), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Proje finansı", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Müşteri ödemeleri, taşeron hesapları ve iş kasası ayrı izlenir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FinanceSummaryRow("Müşteriden kasaya giren", cashReceived)
                        FinanceSummaryRow("Müşterinin taşerona doğrudan ödediği", directSettlement)
                        FinanceSummaryRow("İş kasasından taşerona ödenen", paidFromJobCash)
                        FinanceSummaryRow("Kendi cebinden taşerona ödenen", paidFromPersonal)
                        Divider()
                        FinanceSummaryRow("İş kasasında kalan", cashReceived - paidFromJobCash, emphasize = true)
                    }
                }
            }
            item { SectionTitle("İş kalemleri") }
            item { if (categories.isEmpty()) Text("Henüz iş kalemi seçilmedi.", color = MaterialTheme.colorScheme.onSurfaceVariant) else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { categories.forEach { AssistChip(onClick = {}, label = { Text(it.name) }) } } }
            item {
                SectionHeader("Tahsilatlar", "+ Ödeme") { dialog = "jobPayment" }
            }
            if (payments.isEmpty()) item { Text("Henüz tahsilat yok.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(payments, key = { it.id }) { payment ->
                if (payment.method == "DIRECT_TO_CONTRACTOR") {
                    LedgerLine(payment.paymentDate, "Müşteri doğrudan taşerona ödedi", MoneyFormatter.formatKurus(payment.amountKurus, true), payment.note)
                } else {
                    EditableLedgerLine(payment.paymentDate, "Tahsilat", MoneyFormatter.formatKurus(payment.amountKurus, true), payment.note,
                        onEdit = { editTarget = LedgerEditEntry("JOB_PAYMENT", payment.id, payment.paymentDate, payment.amountKurus, "Tahsilat", payment.note) },
                        onDelete = { deleteTarget = LedgerEditEntry("JOB_PAYMENT", payment.id, payment.paymentDate, payment.amountKurus, "Tahsilat", payment.note) })
                }
            }
            item { SectionHeader("Şantiyedeki ekip", "+ Kişi ekle") { dialog = "assignment" } }
            if (assignments.isEmpty()) item { Text("Henüz ekip üyesi atanmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(assignments, key = { "assignment-${it.id}" }) { assignment ->
                val person by repository.dao.observePerson(assignment.personId).collectAsState(initial = null)
                LedgerLine(assignment.startDate ?: "", person?.name ?: "Kişi", roleLabel(assignment.assignmentRole), assignment.note)
            }
            item { SectionHeader("Taşeron anlaşmaları", "+ Taşeron ekle") { dialog = "agreement" } }
            if (agreements.isEmpty()) item { Text("Bu işe henüz taşeron bağlanmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(agreements, key = { it.id }) { agreement ->
                val person by repository.dao.observePerson(agreement.personId).collectAsState(initial = null)
                val contractorPayments by repository.dao.observeSubcontractorPaidTotal(agreement.id).collectAsState(initial = 0L)
                val paymentEntries by repository.dao.observeSubcontractorPayments(agreement.id).collectAsStateWithLifecycle(initialValue = emptyList())
                val deductions by repository.dao.observeMaterialDeductionTotal(agreement.id).collectAsState(initial = 0L)
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(person?.name ?: "Taşeron", fontWeight = FontWeight.Bold)
                                Text(if (agreement.scopeType == "LABOR_AND_MATERIAL") "İşçilik + malzeme" else "Sadece işçilik", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(MoneyFormatter.formatKurus(agreement.agreedAmountKurus - contractorPayments - deductions, true), fontWeight = FontWeight.Bold)
                        }
                        Text("Anlaşma: ${MoneyFormatter.formatKurus(agreement.agreedAmountKurus, true)} · Ödeme: ${MoneyFormatter.formatKurus(contractorPayments, true)} · Mahsup: ${MoneyFormatter.formatKurus(deductions, true)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { selectedAgreement = agreement; dialog = "contractorPayment" }) { Text("Ödeme ekle") }
                        paymentEntries.forEach { payment ->
                            EditableLedgerLine(payment.paymentDate, "Taşeron ödemesi", MoneyFormatter.formatKurus(payment.amountKurus, true), fundingSourceLabel(payment.fundingSource) + (payment.note?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                onEdit = { editTarget = LedgerEditEntry("CONTRACTOR_PAYMENT", payment.id, payment.paymentDate, payment.amountKurus, "Taşeron ödemesi", payment.note, payment.fundingSource) },
                                onDelete = { deleteTarget = LedgerEditEntry("CONTRACTOR_PAYMENT", payment.id, payment.paymentDate, payment.amountKurus, "Taşeron ödemesi", payment.note, payment.fundingSource) })
                        }
                    }
                }
            }
            item { SectionHeader("Malzeme alımları", "+ Malzeme") { dialog = "material" } }
            if (materials.isEmpty()) item { Text("Henüz malzeme kaydı yok.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(materials, key = { it.id }) { material ->
                EditableLedgerLine(material.purchaseDate, material.itemName, MoneyFormatter.formatKurus(material.amountKurus, true), if (material.accountingTreatment == "DEDUCT_FROM_SUBCONTRACT") "Taşeron bakiyesinden düşüldü" else "Ayrı iş gideri",
                    onEdit = { editTarget = LedgerEditEntry("MATERIAL", material.id, material.purchaseDate, material.amountKurus, material.itemName, material.note) },
                    onDelete = { deleteTarget = LedgerEditEntry("MATERIAL", material.id, material.purchaseDate, material.amountKurus, material.itemName, material.note) })
            }
        }
    }

    editTarget?.let { entry ->
        if (entry.type == "CONTRACTOR_PAYMENT") {
            SubcontractorPaymentDialog(
                title = "Taşeron ödemesini düzenle",
                onDismiss = { editTarget = null },
                initialDate = formatIsoDate(entry.date),
                initialAmount = MoneyFormatter.formatKurus(entry.amount),
                initialNote = entry.note.orEmpty(),
                initialFundingSource = entry.fundingSource
            ) { date, amount, note, source ->
                scope.launch {
                    runCatching { repository.updateSubcontractorPayment(entry.id, date, amount, note, source) }
                        .onFailure { ledgerError = it.message }
                }
                editTarget = null
            }
        } else {
            SimpleMoneyDialog(
                title = "Kaydı düzenle",
                dateLabel = "Tarih",
                onDismiss = { editTarget = null },
                initialDate = formatIsoDate(entry.date),
                initialAmount = MoneyFormatter.formatKurus(entry.amount),
                initialNote = entry.note.orEmpty()
            ) { date, amount, note ->
                scope.launch {
                    runCatching {
                        when (entry.type) {
                            "JOB_PAYMENT" -> repository.updateJobPayment(entry.id, date, amount, note)
                            "MATERIAL" -> repository.updateMaterial(entry.id, entry.title, date, amount, note)
                        }
                    }.onFailure { ledgerError = it.message }
                }
                editTarget = null
            }
        }
    }
    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Kaydı iptal et?") },
            text = { Text(entry.title + " · " + MoneyFormatter.formatKurus(entry.amount, true) + "\nBu hareket bakiyelerden ve raporlardan çıkarılacak. İptal edilen kayıtlardan geri alınabilir.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        runCatching {
                            when (entry.type) {
                                "JOB_PAYMENT" -> repository.voidJobPayment(entry.id)
                                "CONTRACTOR_PAYMENT" -> repository.voidSubcontractorPayment(entry.id)
                                "MATERIAL" -> repository.voidMaterial(entry.id)
                            }
                        }.onFailure { ledgerError = it.message }
                    }
                    deleteTarget = null
                }) { Text("İptal et") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Vazgeç") } }
        )
    }
    ledgerError?.let { error ->
        AlertDialog(onDismissRequest = { ledgerError = null }, title = { Text("İşlem yapılamadı") }, text = { Text(error) }, confirmButton = { TextButton(onClick = { ledgerError = null }) { Text("Tamam") } })
    }
    when (dialog) {
        "jobPayment" -> SimpleMoneyDialog("Tahsilat ekle", "Tahsilat tarihi", onDismiss = { dialog = "" }) { date, amount, note -> scope.launch { repository.addJobPayment(jobId, date, amount, note) }; dialog = "" }
        "assignment" -> AddAssignmentDialog(repository, jobId, people, onDismiss = { dialog = "" }) { dialog = "" }
        "agreement" -> AddAgreementDialog(repository, jobId, people, onDismiss = { dialog = "" }) { dialog = "" }
        "contractorPayment" -> selectedAgreement?.let { agreement ->
            SubcontractorPaymentDialog("Taşerona ödeme", onDismiss = { dialog = "" }) { date, amount, note, source ->
                scope.launch { runCatching { repository.addSubcontractorPayment(agreement.id, date, amount, note, source) }.onFailure { ledgerError = it.message } }
                dialog = ""
            }
        }
        "material" -> AddMaterialDialog(repository, jobId, agreements, people, onDismiss = { dialog = "" }) { dialog = "" }
    }
}

@Composable
private fun SectionTitle(title: String) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

@Composable
private fun SectionHeader(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onClick) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(action) }
    }
}

private data class LedgerEditEntry(val type: String, val id: String, val date: String, val amount: Long, val title: String, val note: String?, val fundingSource: String = "UNSPECIFIED")

@Composable
private fun EditableLedgerLine(date: String, title: String, amount: String, note: String?, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(date + (note?.takeIf { it.isNotBlank() }?.let { " · " + it } ?: ""), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(amount, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Düzenle") }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Sil / iptal et") }
        }
    }
}

private fun formatIsoDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("tr", "TR")))
}.getOrDefault(value)

@Composable
private fun LedgerLine(date: String, title: String, amount: String, note: String?) {
    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text("$date${note?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(amount, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Work, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(10.dp))
        Text(title, fontWeight = FontWeight.Bold)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TextButtonWithAdd(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Icon(Icons.Default.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(text) }
}

@Composable
fun AddCategoryDialog(repository: AgendaRepository, onDismiss: () -> Unit, onCreated: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni iş kalemi") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Kalem adı *") }, singleLine = true)
            OutlinedTextField(group, { group = it }, Modifier.fillMaxWidth(), label = { Text("Grup (isteğe bağlı)") }, singleLine = true)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { Button(onClick = { scope.launch { runCatching { repository.addCategory(name, group) }.onSuccess(onCreated).onFailure { error = it.message } } }) { Text("Ekle") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

private fun fundingSourceLabel(source: String): String = when (source) {
    "JOB_CASH" -> "İş kasasından"
    "PERSONAL" -> "Kendi cebimden"
    "CUSTOMER_DIRECT" -> "Müşteri doğrudan ödedi"
    else -> "Ödeme kaynağı belirtilmemiş"
}

@Composable
private fun FinanceSummaryRow(label: String, amount: Long, emphasize: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal)
        Text(MoneyFormatter.formatKurus(amount, true), style = if (emphasize) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = if (emphasize) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SubcontractorPaymentDialog(
    title: String,
    onDismiss: () -> Unit,
    initialDate: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
    initialAmount: String = "",
    initialNote: String = "",
    initialFundingSource: String = "JOB_CASH",
    onSave: (String, Long, String?, String) -> Unit
) {
    var date by remember { mutableStateOf(initialDate) }
    var amount by remember { mutableStateOf(initialAmount) }
    var note by remember { mutableStateOf(initialNote) }
    var source by remember { mutableStateOf(initialFundingSource.takeIf { it in setOf("JOB_CASH", "PERSONAL", "CUSTOMER_DIRECT") } ?: "JOB_CASH") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") }, singleLine = true)
                MoneyField(amount, { amount = it }, Modifier.fillMaxWidth())
                Text("Ödeme kaynağı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                SelectableRow("İş kasasından (müşteri tahsilatından)", source == "JOB_CASH") { source = "JOB_CASH" }
                SelectableRow("Kendi cebimden", source == "PERSONAL") { source = "PERSONAL" }
                SelectableRow("Müşteri doğrudan ustaya ödedi", source == "CUSTOMER_DIRECT") { source = "CUSTOMER_DIRECT" }
                Text("Üç seçenek de taşeron borcunu azaltır. Sadece iş kasasından yapılan ödeme kasa bakiyesini düşürür; müşterinin doğrudan ödediği tutar müşteri alacağından da mahsup edilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not (isteğe bağlı)") }, minLines = 2)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val value = MoneyFormatter.parseKurus(amount)
                if (value == null || value <= 0) error = "Geçerli bir tutar gir."
                else {
                    val iso = parseTurkishDate(date)
                    if (iso == null) error = "Tarihi gg.aa.yyyy biçiminde gir."
                    else onSave(iso, value, note, source)
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun SimpleMoneyDialog(
    title: String,
    dateLabel: String,
    onDismiss: () -> Unit,
    initialDate: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
    initialAmount: String = "",
    initialNote: String = "",
    onSave: (String, Long, String?) -> Unit
) {
    var date by remember { mutableStateOf(initialDate) }
    var amount by remember { mutableStateOf(initialAmount) }
    var note by remember { mutableStateOf(initialNote) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") }, singleLine = true)
            MoneyField(amount, { amount = it }, Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not (isteğe bağlı)") }, minLines = 2)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { Button(onClick = { val value = MoneyFormatter.parseKurus(amount); if (value == null || value <= 0) error = "Geçerli bir tutar gir." else { val iso = parseTurkishDate(date); if (iso == null) error = "Tarihi gg.aa.yyyy biçiminde gir." else onSave(iso, value, note) } }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun AddAssignmentDialog(repository: AgendaRepository, jobId: String, people: List<com.hackidim.mobilajanda.data.PersonEntity>, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var selectedPerson by remember { mutableStateOf(people.firstOrNull()?.id.orEmpty()) }
    var role by remember { mutableStateOf("WORKER") }
    var newName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Şantiyeye kişi ata") }, text = {
        LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(people, key = { it.id }) { person ->
                SelectableRow(person.name + if (person.isMe) " · Ben" else "", selectedPerson == person.id) { selectedPerson = person.id; newName = "" }
            }
            item { OutlinedTextField(newName, { newName = it; if (it.isNotBlank()) selectedPerson = "" }, Modifier.fillMaxWidth(), label = { Text("Listede yok mu? Yeni kişi ekle") }, singleLine = true) }
            item { SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("WORKER" to "İşçi", "SUBCONTRACTOR" to "Taşeron", "OTHER" to "Diğer").forEachIndexed { index, pair ->
                    SegmentedButton(role == pair.first, { role = pair.first }, SegmentedButtonDefaults.itemShape(index, 3)) { Text(pair.second) }
                }
            } }
            item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
    }, confirmButton = { Button(onClick = { scope.launch {
        runCatching {
            val personId = if (newName.isNotBlank()) repository.addPerson(newName, roleType = role) else selectedPerson
            require(personId.isNotBlank()) { "Bir kişi seç veya yeni kişi adı yaz." }
            repository.assignPersonToJob(jobId, personId, role)
        }.onSuccess { onSaved() }.onFailure { error = it.message }
    } }) { Text("Ekle") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } })
}

@Composable
private fun AddAgreementDialog(repository: AgendaRepository, jobId: String, people: List<com.hackidim.mobilajanda.data.PersonEntity>, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val eligiblePeople = remember(people) { people.filter { !it.isMe && it.roleType in listOf("SUBCONTRACTOR", "MIXED", "WORKER") } }
    var selectedPerson by remember(eligiblePeople) { mutableStateOf(eligiblePeople.firstOrNull()?.id.orEmpty()) }
    var scopeType by remember { mutableStateOf("LABOR_ONLY") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var notes by remember { mutableStateOf("") }
    var newPerson by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Taşeron anlaşması") },
        text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(390.dp)) {
            item { Text("Taşeron seç") }
            items(eligiblePeople, key = { it.id }) { person ->
                SelectableRow(person.name, selectedPerson == person.id) { selectedPerson = person.id }
            }
            item { Divider(); OutlinedTextField(newPerson, { newPerson = it }, Modifier.fillMaxWidth(), label = { Text("Listede yok mu? Yeni kişi") }, singleLine = true) }
            item { SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("LABOR_ONLY" to "İşçilik", "LABOR_AND_MATERIAL" to "İşçilik + malzeme").forEachIndexed { index, pair -> SegmentedButton(scopeType == pair.first, { scopeType = pair.first }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(pair.second) } }
            } }
            item { MoneyField(amount, { amount = it }, Modifier.fillMaxWidth(), "Anlaşılan ücret (₺)") }
            item { OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Anlaşma tarihi (gg.aa.yyyy)") }, singleLine = true) }
            item { OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Not") }) }
            item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        } },
        confirmButton = { Button(onClick = { val amountValue = MoneyFormatter.parseKurus(amount); scope.launch {
            runCatching {
                val personId = if (newPerson.isNotBlank()) repository.addPerson(newPerson, roleType = "SUBCONTRACTOR") else selectedPerson
                require(personId.isNotBlank()) { "Bir taşeron seç." }
                require(amountValue != null) { "Anlaşılan ücreti gir." }
                val iso = parseTurkishDate(date)
                require(iso != null) { "Tarihi gg.aa.yyyy biçiminde gir." }
                repository.addAgreement(jobId, personId, scopeType, amountValue, iso, notes)
            }.onSuccess { onSaved() }.onFailure { error = it.message }
        } }) { Text("Anlaşmayı kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun AddMaterialDialog(
    repository: AgendaRepository, jobId: String, agreements: List<SubcontractAgreementEntity>, people: List<com.hackidim.mobilajanda.data.PersonEntity>, onDismiss: () -> Unit, onSaved: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var selectedAgreementId by remember { mutableStateOf("") }
    var treatment by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedAgreement = agreements.firstOrNull { it.id == selectedAgreementId }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Malzeme gideri") },
        text = { LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(390.dp)) {
            item { OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Malzeme adı *") }, singleLine = true) }
            item { MoneyField(amount, { amount = it }, Modifier.fillMaxWidth(), "Tutar (₺)") }
            item { OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Alım tarihi (gg.aa.yyyy)") }, singleLine = true) }
            item { Text("Hangi taşeron hesabı? (boş bırakılabilir)", style = MaterialTheme.typography.labelLarge) }
            item { SelectableRow("Genel iş malzemesi", selectedAgreementId.isEmpty()) { selectedAgreementId = ""; treatment = "SEPARATE_JOB_EXPENSE" } }
            items(agreements, key = { it.id }) { agreement ->
                val person by repository.dao.observePerson(agreement.personId).collectAsState(initial = null)
                SelectableRow("${person?.name ?: "Taşeron"} · ${if (agreement.scopeType == "LABOR_AND_MATERIAL") "İşçilik + malzeme" else "İşçilik"}", selectedAgreementId == agreement.id) {
                    selectedAgreementId = agreement.id
                    treatment = if (agreement.scopeType == "LABOR_AND_MATERIAL") "DEDUCT_FROM_SUBCONTRACT" else "SEPARATE_JOB_EXPENSE"
                }
            }
            if (selectedAgreementId.isNotEmpty()) {
                item { Text("Malzeme hesabı", style = MaterialTheme.typography.labelLarge) }
                item { SelectableRow("Taşeron bakiyesinden düş; ayrıca gider yazma", treatment == "DEDUCT_FROM_SUBCONTRACT") { treatment = "DEDUCT_FROM_SUBCONTRACT" } }
                item { SelectableRow("Ayrı iş gideri yaz; taşeron bakiyesini düşürme", treatment == "SEPARATE_JOB_EXPENSE") { treatment = "SEPARATE_JOB_EXPENSE" } }
            }
            item { OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not") }) }
            item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        } },
        confirmButton = { Button(onClick = { val parsed = MoneyFormatter.parseKurus(amount); scope.launch {
            runCatching {
                require(parsed != null) { "Geçerli tutar gir." }
                val iso = parseTurkishDate(date)
                require(iso != null) { "Tarihi gg.aa.yyyy biçiminde gir." }
                repository.addMaterial(jobId, selectedAgreementId.ifBlank { null }, name, parsed, iso, selectedAgreement?.scopeType, treatment.ifBlank { null }, note)
            }.onSuccess { onSaved() }.onFailure { error = it.message }
        } }) { Text("Malzemeyi kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = .12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .4f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.RadioButton(selected = selected, onClick = onClick)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun parseTurkishDate(value: String): String? = runCatching {
    LocalDate.parse(value.trim(), DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("tr", "TR"))).format(DateTimeFormatter.ISO_DATE)
}.getOrNull()