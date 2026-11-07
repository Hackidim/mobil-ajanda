package com.hackidim.mobilajanda.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hackidim.mobilajanda.data.AgendaRepository
import com.hackidim.mobilajanda.domain.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(repository: AgendaRepository, padding: PaddingValues) {
    val jobs by repository.dao.observeJobs().collectAsStateWithLifecycle(initialValue = emptyList())
    val records by repository.dao.observeWageRecords().collectAsStateWithLifecycle(initialValue = emptyList())
    val lines by repository.dao.observeAllWageLines().collectAsStateWithLifecycle(initialValue = emptyList())
    val collections by repository.dao.observeAllCollections().collectAsStateWithLifecycle(initialValue = 0L)

    val agreed = jobs.sumOf { it.agreedAmountKurus }
    val receivable = (agreed - collections).coerceAtLeast(0)
    val incomeRecordIds = records.filter { it.direction == "INCOME" }.map { it.id }.toSet()
    val expenseRecordIds = records.filter { it.direction == "EXPENSE" }.map { it.id }.toSet()
    val wageIncome = lines.filter { it.recordId in incomeRecordIds }.sumOf { it.earnedAmountKurus }
    val laborCost = lines.filter { it.recordId in expenseRecordIds && it.countsAsProjectCost }.sumOf { it.earnedAmountKurus }

    Scaffold(modifier = Modifier.padding(padding), topBar = { TopAppBar(title = { Text("Raporlar") }) }) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Genel finans özeti", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Aktif kayıtların toplamı · Tüm tutarlar TL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { ReportMetric("İş anlaşma bedeli", agreed) }
            item { ReportMetric("Müşterilerden tahsil edilen", collections) }
            item { ReportMetric("Kalan müşteri alacağı", receivable) }
            item { ReportMetric("Başkasının yanında kazanılan yevmiye", wageIncome) }
            item { ReportMetric("Kendi işindeki işçilik maliyeti", laborCost) }
            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("İş bazlı özet", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        if (jobs.isEmpty()) Text("Henüz iş kaydı yok.")
                        jobs.forEach { job ->
                            val paid by repository.dao.observeJobPaidTotal(job.id).collectAsStateWithLifecycle(initialValue = 0L)
                            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(job.name, fontWeight = FontWeight.SemiBold)
                                    Text("Tahsil: " + MoneyFormatter.formatKurus(paid, true), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(MoneyFormatter.formatKurus((job.agreedAmountKurus - paid).coerceAtLeast(0), true), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Text("Not: Bu rapor operasyonel takip içindir; resmî muhasebe veya vergi raporu değildir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun ReportMetric(title: String, amount: Long) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(MoneyFormatter.formatKurus(amount, true), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}
