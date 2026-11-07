package com.hackidim.mobilajanda.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hackidim.mobilajanda.data.*
import com.hackidim.mobilajanda.domain.MoneyFormatter
import com.hackidim.mobilajanda.ui.components.MoneyField
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private class WageLineDraftState {
    var personId by mutableStateOf("")
    var dailyRate by mutableStateOf("")
    var dayFactor by mutableStateOf("1")
    var note by mutableStateOf("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WagesScreen(repository: AgendaRepository, padding: PaddingValues) {
    var selectedRecordId by remember { mutableStateOf<String?>(null) }
    var showNewRecord by remember { mutableStateOf(false) }
    val records by repository.dao.observeWageRecords().collectAsStateWithLifecycle(initialValue = emptyList())
    val employers by repository.dao.observeEmployers().collectAsStateWithLifecycle(initialValue = emptyList())
    val jobs by repository.dao.observeJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    val people by repository.dao.observePersons().collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by repository.dao.observeActiveCategories().collectAsStateWithLifecycle(initialValue = emptyList())

    if (selectedRecordId != null) {
        WageRecordDetailScreen(repository, selectedRecordId!!, padding) { selectedRecordId = null }
        return
    }
    Scaffold(
        modifier = Modifier.padding(padding),
        topBar = { TopAppBar(title = { Text("Yevmiye defteri") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewRecord = true }, containerColor = MaterialTheme.colorScheme.secondary) {
                Icon(Icons.Default.Add, contentDescription = "Yevmiye kaydı ekle")
            }
        }
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("İki ayrı hesap", style = MaterialTheme.typography.headlineSmall)
                Text("Başkasının yanında çalıştığında gelir; kendi işinde işçi çalıştırdığında gider kaydı aç.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    WageCountCard("Gelir kayıtları", records.count { it.direction == "INCOME" }.toString(), Modifier.weight(1f))
                    WageCountCard("Gider kayıtları", records.count { it.direction == "EXPENSE" }.toString(), Modifier.weight(1f))
                }
            }
            if (records.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Groups, null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                    Text("Henüz yevmiye kaydı yok", style = MaterialTheme.typography.titleMedium)
                    Text("Sağ alttaki + ile ilk gelir veya gider kaydını ek.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else items(records, key = { it.id }) { record ->
                WageRecordCard(repository, record) { selectedRecordId = record.id }
            }
        }
    }
    if (showNewRecord) NewWageRecordDialog(repository, employers, jobs, people, categories, onDismiss = { showNewRecord = false }) { id ->
        showNewRecord = false
        selectedRecordId = id
    }
}

@Composable
private fun WageCountCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WageRecordCard(repository: AgendaRepository, record: DailyWageRecordEntity, onClick: () -> Unit) {
    val lines by repository.dao.observeWageLines(record.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val employer by repository.dao.observeEmployer(record.employerId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    val job by repository.dao.observeJob(record.jobId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (record.direction == "INCOME") "YEVMİYE GELİRİ" else "İŞÇİLİK GİDERİ", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text(record.recordDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Text(if (record.direction == "INCOME") employer?.name ?: "İşveren" else job?.name ?: "İş", style = MaterialTheme.typography.titleMedium)
            Text(record.workLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(lines.size.toString() + " kişi")
                Text(MoneyFormatter.formatKurus(lines.sumOf { it.earnedAmountKurus }, true), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun NewWageRecordDialog(
    repository: AgendaRepository,
    employers: List<EmployerEntity>,
    jobs: List<JobEntity>,
    people: List<PersonEntity>,
    categories: List<WorkCategoryEntity>,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    var direction by remember { mutableStateOf("INCOME") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var location by remember { mutableStateOf("") }
    var employerId by remember { mutableStateOf(employers.firstOrNull()?.id.orEmpty()) }
    var employerNew by remember { mutableStateOf("") }
    var jobId by remember { mutableStateOf(jobs.firstOrNull()?.id.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var employerMenu by remember { mutableStateOf(false) }
    var jobMenu by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf(WageLineDraftState()) }
    val categoryIds = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni yevmiye kaydı") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().height(540.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("INCOME" to "Ben çalıştım", "EXPENSE" to "İşçi çalıştı").forEachIndexed { index, option ->
                            SegmentedButton(direction == option.first, { direction = option.first; error = null }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(option.second, maxLines = 1) }
                        }
                    }
                    Text(if (direction == "INCOME") "Gelir · başkasının yanında çalışma" else "Gider · kendi işinde işçi çalıştırma", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                item { OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") }, singleLine = true) }
                if (direction == "INCOME") {
                    item {
                        Box {
                            TextButton(onClick = { employerMenu = true }) { Text(employers.firstOrNull { it.id == employerId }?.name ?: "İşveren seç") }
                            DropdownMenu(employerMenu, { employerMenu = false }) {
                                employers.forEach { employer -> DropdownMenuItem(text = { Text(employer.name) }, onClick = { employerId = employer.id; employerMenu = false; employerNew = "" }) }
                            }
                        }
                        OutlinedTextField(employerNew, { employerNew = it }, Modifier.fillMaxWidth(), label = { Text("Yeni işveren ekle (isteğe bağlı)") }, singleLine = true)
                    }
                } else {
                    item {
                        Box {
                            TextButton(onClick = { jobMenu = true }) { Text(jobs.firstOrNull { it.id == jobId }?.name ?: "Kendi işini seç") }
                            DropdownMenu(jobMenu, { jobMenu = false }) {
                                jobs.forEach { job -> DropdownMenuItem(text = { Text(job.name) }, onClick = { jobId = job.id; jobMenu = false }) }
                            }
                        }
                    }
                    item {
                        Text("İş kategorileri", style = MaterialTheme.typography.labelLarge)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            categories.forEach { category ->
                                FilterChip(
                                    selected = category.id in categoryIds,
                                    onClick = { if (category.id in categoryIds) categoryIds.remove(category.id) else categoryIds.add(category.id) },
                                    label = { Text(category.name) }
                                )
                            }
                        }
                    }
                }
                item { OutlinedTextField(location, { location = it }, Modifier.fillMaxWidth(), label = { Text("Çalışma yeri / adres *") }, singleLine = true) }
                item { Text("Kişiler ve günlük ücretleri", style = MaterialTheme.typography.titleSmall) }
                items(lines.size) { index ->
                    val line = lines[index]
                    var personMenu by remember(index) { mutableStateOf(false) }
                    Card(shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { personMenu = true }, modifier = Modifier.weight(1f)) {
                                    Text(people.firstOrNull { it.id == line.personId }?.name ?: "Kişi seç")
                                }
                                DropdownMenu(personMenu, { personMenu = false }) {
                                    people.forEach { person ->
                                        DropdownMenuItem(text = { Text(person.name + if (person.isMe) " · Ben" else "") }, onClick = { line.personId = person.id; personMenu = false })
                                    }
                                }
                                if (lines.size > 1) TextButton(onClick = { lines.removeAt(index) }) { Text("Kaldır") }
                            }
                            MoneyField(line.dailyRate, { line.dailyRate = it }, Modifier.fillMaxWidth(), "Günlük yevmiye (₺)")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(line.dayFactor, { line.dayFactor = it }, Modifier.weight(1f), label = { Text("Gün miktarı") }, singleLine = true)
                                OutlinedTextField(line.note, { line.note = it }, Modifier.weight(1.6f), label = { Text("Kişi notu") }, singleLine = true)
                            }
                        }
                    }
                }
                item { TextButton(onClick = { lines.add(WageLineDraftState()) }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Başka kişi ekle") } }
                item { OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Genel not") }, minLines = 2) }
                item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            Button(enabled = !saving, onClick = {
                val iso = parseWageDate(date)
                if (iso == null) { error = "Tarihi gg.aa.yyyy biçiminde gir."; return@Button }
                if (location.isBlank()) { error = "Çalışma yeri zorunludur."; return@Button }
                val parsedLines = mutableListOf<WageLineDraftInput>()
                for (line in lines) {
                    val rate = MoneyFormatter.parseKurus(line.dailyRate)
                    val factor = line.dayFactor.trim().replace(',', '.').toBigDecimalOrNull()
                    if (line.personId.isBlank() || rate == null || rate <= 0 || factor == null || factor <= BigDecimal.ZERO) {
                        error = "Her kişi için seçim, günlük ücret ve geçerli gün miktarı gir."
                        return@Button
                    }
                    val factorBps = factor.multiply(BigDecimal(10_000)).setScale(0, RoundingMode.HALF_UP).toInt()
                    if (factorBps !in 1..100_000) { error = "Gün miktarı 0 ile 10 arasında olmalı."; return@Button }
                    parsedLines.add(WageLineDraftInput(line.personId, rate, factorBps, if (factorBps == 10_000) "FULL" else "CUSTOM", line.note))
                }
                if (direction == "EXPENSE" && jobId.isBlank()) { error = "Bir iş seçmelisin."; return@Button }
                if (direction == "INCOME" && employerId.isBlank() && employerNew.isBlank()) { error = "Bir işveren seç veya yeni işveren adı yaz."; return@Button }
                saving = true
                scope.launch {
                    runCatching {
                        val finalEmployerId = if (direction == "INCOME" && employerNew.isNotBlank()) repository.addEmployer(employerNew) else employerId
                        repository.addDailyWageRecord(
                            direction = direction, date = iso,
                            employerId = if (direction == "INCOME") finalEmployerId else null,
                            jobId = if (direction == "EXPENSE") jobId else null,
                            location = location, notes = notes,
                            categoryIds = categoryIds.toList(), lines = parsedLines
                        )
                    }.onSuccess(onSaved).onFailure { error = it.message ?: "Kayıt yapılamadı." }
                    saving = false
                }
            }) { Text(if (saving) "Kaydediliyor…" else "Kaydı oluştur") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WageRecordDetailScreen(repository: AgendaRepository, recordId: String, padding: PaddingValues, onBack: () -> Unit) {
    val record by repository.dao.observeWageRecord(recordId).collectAsStateWithLifecycle(initialValue = null)
    val lines by repository.dao.observeWageLines(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allocations by repository.dao.observeWageAllocationsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val distributions by repository.dao.observeWageDistributionsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val costPayments by repository.dao.observeWageCostPaymentsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    val employer by repository.dao.observeEmployer(record?.employerId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    val job by repository.dao.observeJob(record?.jobId.orEmpty()).collectAsStateWithLifecycle(initialValue = null)
    var collectionDialog by remember { mutableStateOf(false) }
    var paymentLine by remember { mutableStateOf<DailyWageLineEntity?>(null) }
    var distributionAllocation by remember { mutableStateOf<WageAllocationLedgerRow?>(null) }
    var editMoneyTarget by remember { mutableStateOf<Pair<String, Any>?>(null) }
    var deleteMoneyTarget by remember { mutableStateOf<Pair<String, Any>?>(null) }
    var wageMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(modifier = Modifier.padding(padding), topBar = {
        TopAppBar(title = { Text("Yevmiye detayı") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Geri") } })
    }) { inner ->
        if (record == null) Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) { Text("Kayıt bulunamadı.") }
        else {
            LazyColumn(Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(if (record!!.direction == "INCOME") "BAŞKASININ YANINDA ÇALIŞMA · GELİR" else "KENDİ İŞİNDE İŞÇİ · GİDER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(if (record!!.direction == "INCOME") employer?.name ?: "İşveren" else job?.name ?: "İş", style = MaterialTheme.typography.titleLarge)
                            Text(record!!.recordDate + " · " + record!!.workLocation, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            record!!.notes?.let { Text(it) }
                            Text("Toplam: " + MoneyFormatter.formatKurus(lines.sumOf { it.earnedAmountKurus }, true), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
                item { Text("Kişi hesapları", style = MaterialTheme.typography.titleMedium) }
                items(lines, key = { it.id }) { line ->
                    val person by repository.dao.observePerson(line.personId).collectAsStateWithLifecycle(initialValue = null)
                    val collected = allocations.filter { it.wageLineId == line.id }.sumOf { it.allocatedAmountKurus }
                    val paidOut = distributions.filter { distribution -> allocations.any { it.allocationId == distribution.collectionAllocationId && it.wageLineId == line.id } }.sumOf { it.amountKurus }
                    val paidCost = costPayments.filter { it.wageLineId == line.id }.sumOf { it.amountKurus }
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(person?.name ?: "Kişi", style = MaterialTheme.typography.titleMedium)
                            Text("Gün: " + (line.dayFactorBps / 10_000.0).toString() + " · Günlük: " + MoneyFormatter.formatKurus(line.dailyRateKurus, true))
                            Text("Hak ediş: " + MoneyFormatter.formatKurus(line.earnedAmountKurus, true), style = MaterialTheme.typography.titleSmall)
                            if (record!!.direction == "INCOME") {
                                Text("İşverenden tahsil: " + MoneyFormatter.formatKurus(collected, true))
                                Text("Kişiye dağıtılan: " + MoneyFormatter.formatKurus(paidOut, true))
                                Text("İşverenden kalan: " + MoneyFormatter.formatKurus((line.earnedAmountKurus - collected).coerceAtLeast(0), true))
                            } else {
                                Text("İşçiye ödenen: " + MoneyFormatter.formatKurus(paidCost, true))
                                Text("İşçiye kalan: " + MoneyFormatter.formatKurus((line.earnedAmountKurus - paidCost).coerceAtLeast(0), true))
                            }
                            if (record!!.direction == "EXPENSE" && line.countsAsProjectCost) {
                                TextButton(onClick = { paymentLine = line }) { Text("İşçiye ödeme ekle") }
                                costPayments.filter { it.wageLineId == line.id }.forEach { payment ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(payment.paymentDate + " · " + MoneyFormatter.formatKurus(payment.amountKurus, true), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = { editMoneyTarget = "COST" to payment }) { Text("Düzenle") }
                                        TextButton(onClick = { deleteMoneyTarget = "COST" to payment }) { Text("Sil") }
                                    }
                                }
                            }
                            line.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
                if (record!!.direction == "INCOME") {
                    item { Button(onClick = { collectionDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("İşverenden tahsilat ekle") } }
                    item { Text("Tahsil edilen tutarların dağıtımı", style = MaterialTheme.typography.titleMedium) }
                    items(allocations.filter { it.paymentMode == "BULK_TO_ME" }, key = { it.allocationId }) { allocation ->
                        val distributed = distributions.filter { it.collectionAllocationId == allocation.allocationId }.sumOf { it.amountKurus }
                        val remaining = (allocation.allocatedAmountKurus - distributed).coerceAtLeast(0)
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text("Kişi payı · " + MoneyFormatter.formatKurus(allocation.allocatedAmountKurus, true))
                                Text("Dağıtılan: " + MoneyFormatter.formatKurus(distributed, true))
                                Text("Dağıtılacak: " + MoneyFormatter.formatKurus(remaining, true), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                if (remaining > 0) TextButton(onClick = { distributionAllocation = allocation }) { Text("Ödeme / dağıtım yap") }
                                distributions.filter { it.collectionAllocationId == allocation.allocationId }.forEach { distribution ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(distribution.paymentDate + " · " + MoneyFormatter.formatKurus(distribution.amountKurus, true), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = { editMoneyTarget = "DISTRIBUTION" to distribution }) { Text("Düzenle") }
                                        TextButton(onClick = { deleteMoneyTarget = "DISTRIBUTION" to distribution }) { Text("Sil") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (collectionDialog && record != null) AddWageCollectionDialog(recordId, lines, repository, onDismiss = { collectionDialog = false }) { collectionDialog = false }
    paymentLine?.let { line ->
        WageMoneyDialog("İşçi ödemesi", onDismiss = { paymentLine = null }) { date, amount, note ->
            scope.launch { runCatching { repository.addWageCostPayment(line.id, date, amount, note) } }
            paymentLine = null
        }
    }
    distributionAllocation?.let { allocation ->
        WageMoneyDialog("Kişiye dağıtım", onDismiss = { distributionAllocation = null }) { date, amount, note ->
            scope.launch { runCatching { repository.distributeIncomeAllocation(allocation.allocationId, date, amount, note) }.onFailure { wageMessage = it.message } }
            distributionAllocation = null
        }
    }
    editMoneyTarget?.let { entry ->
        val type = entry.first
        val value = entry.second
        val date = when (value) { is WageDistributionEntity -> value.paymentDate; is DailyWageCostPaymentEntity -> value.paymentDate; else -> "" }
        val amount = when (value) { is WageDistributionEntity -> value.amountKurus; is DailyWageCostPaymentEntity -> value.amountKurus; else -> 0L }
        val note = when (value) { is WageDistributionEntity -> value.note; is DailyWageCostPaymentEntity -> value.note; else -> null }
        WageMoneyEditDialog(formatWageIsoDate(date), MoneyFormatter.formatKurus(amount), note.orEmpty(), onDismiss = { editMoneyTarget = null }) { iso, kurus, newNote ->
            scope.launch {
                runCatching {
                    when (type) {
                        "DISTRIBUTION" -> repository.updateWageDistribution((value as WageDistributionEntity).id, iso, kurus, newNote)
                        "COST" -> repository.updateWageCostPayment((value as DailyWageCostPaymentEntity).id, iso, kurus, newNote)
                    }
                }.onSuccess { wageMessage = "Kayıt güncellendi." }.onFailure { wageMessage = it.message }
            }
            editMoneyTarget = null
        }
    }
    deleteMoneyTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteMoneyTarget = null },
            title = { Text("Ödemeyi iptal et?") },
            text = { Text("Bu ödeme ilgili bakiyelerden ve raporlardan çıkarılacak. İptal edilen kayıtlardan geri yükleyebilirsin.") },
            confirmButton = {
                Button(onClick = {
                    val value = entry.second
                    scope.launch {
                        runCatching {
                            when (entry.first) {
                                "DISTRIBUTION" -> repository.voidWageDistribution((value as WageDistributionEntity).id)
                                "COST" -> repository.voidWageCostPayment((value as DailyWageCostPaymentEntity).id)
                            }
                        }.onSuccess { wageMessage = "Kayıt iptal edildi." }.onFailure { wageMessage = it.message }
                    }
                    deleteMoneyTarget = null
                }) { Text("İptal et") }
            },
            dismissButton = { TextButton(onClick = { deleteMoneyTarget = null }) { Text("Vazgeç") } }
        )
    }
    wageMessage?.let { message ->
        AlertDialog(onDismissRequest = { wageMessage = null }, title = { Text("Bilgi") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { wageMessage = null }) { Text("Tamam") } })
    }
}

@Composable
private fun AddWageCollectionDialog(recordId: String, lines: List<DailyWageLineEntity>, repository: AgendaRepository, onDismiss: () -> Unit, onSaved: () -> Unit) {
    var mode by remember { mutableStateOf("DIRECT") }
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    val amounts = remember(recordId) { mutableStateMapOf<String, String>() }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val allAllocations by repository.dao.observeWageAllocationsForRecord(recordId).collectAsStateWithLifecycle(initialValue = emptyList())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("İşverenden tahsilat") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().height(470.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("DIRECT" to "Kişilere ayrı", "BULK_TO_ME" to "Toplu bana").forEachIndexed { index, pair ->
                            SegmentedButton(mode == pair.first, { mode = pair.first }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(pair.second) }
                        }
                    }
                }
                item { OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tahsilat tarihi") }, singleLine = true) }
                items(lines, key = { it.id }) { line ->
                    val person by repository.dao.observePerson(line.personId).collectAsStateWithLifecycle(initialValue = null)
                    val collected = allAllocations.filter { it.wageLineId == line.id }.sumOf { it.allocatedAmountKurus }
                    val remaining = (line.earnedAmountKurus - collected).coerceAtLeast(0)
                    if (remaining > 0) {
                        Column {
                            Text((person?.name ?: "Kişi") + " · Kalan " + MoneyFormatter.formatKurus(remaining, true))
                            MoneyField(amounts[line.id].orEmpty(), { amounts[line.id] = it }, Modifier.fillMaxWidth(), "Tahsil edilen tutar")
                        }
                    }
                }
                item { OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not") }) }
                item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            Button(onClick = {
                val iso = parseWageDate(date)
                if (iso == null) { error = "Tarihi gg.aa.yyyy biçiminde gir."; return@Button }
                val newAllocations = amounts.mapNotNull { (id, raw) ->
                    val parsed = MoneyFormatter.parseKurus(raw)
                    if (parsed != null && parsed > 0) id to parsed else null
                }
                if (newAllocations.isEmpty()) { error = "En az bir kişi için tahsilat gir."; return@Button }
                scope.launch {
                    runCatching { repository.addIncomeCollection(recordId, mode, iso, newAllocations, note) }
                        .onSuccess { onSaved() }.onFailure { error = it.message ?: "Tahsilat kaydedilemedi." }
                }
            }) { Text("Tahsilatı kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun WageMoneyDialog(title: String, onDismiss: () -> Unit, onSave: (String, Long, String?) -> Unit) {
    var date by remember { mutableStateOf(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") })
                MoneyField(amount, { amount = it }, Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val iso = parseWageDate(date)
                val value = MoneyFormatter.parseKurus(amount)
                if (iso == null) error = "Tarihi kontrol et."
                else if (value == null || value <= 0) error = "Geçerli tutar gir."
                else onSave(iso, value, note.ifBlank { null })
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

private fun parseWageDate(value: String): String? = runCatching {
    LocalDate.parse(value.trim(), DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("tr", "TR"))).format(DateTimeFormatter.ISO_DATE)
}.getOrNull()

@Composable
private fun WageMoneyEditDialog(initialDate: String, initialAmount: String, initialNote: String, onDismiss: () -> Unit, onSave: (String, Long, String?) -> Unit) {
    var date by remember { mutableStateOf(initialDate) }
    var amount by remember { mutableStateOf(initialAmount) }
    var note by remember { mutableStateOf(initialNote) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ödemeyi düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Tarih (gg.aa.yyyy)") })
                MoneyField(amount, { amount = it }, Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Not") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val iso = parseWageDate(date)
                val value = MoneyFormatter.parseKurus(amount)
                if (iso == null) error = "Tarihi kontrol et."
                else if (value == null || value <= 0) error = "Geçerli tutar gir."
                else onSave(iso, value, note.ifBlank { null })
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

private fun formatWageIsoDate(value: String): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("tr", "TR")))
}.getOrDefault(value)
