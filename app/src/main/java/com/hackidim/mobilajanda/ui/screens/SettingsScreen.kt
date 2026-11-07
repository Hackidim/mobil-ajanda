package com.hackidim.mobilajanda.ui.screens

import android.net.Uri
import android.os.Process
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hackidim.mobilajanda.data.AgendaRepository
import com.hackidim.mobilajanda.data.WorkCategoryEntity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: AgendaRepository,
    padding: PaddingValues,
    themeMode: String,
    pinEnabled: Boolean,
    onThemeSelected: (String) -> Unit,
    onPinSet: (String) -> Unit,
    onPinRemove: (String) -> Boolean
) {
    val categories by repository.dao.observeAllCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedJobPayments by repository.dao.observeVoidedJobPayments().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedContractorPayments by repository.dao.observeVoidedSubcontractorPayments().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedMaterials by repository.dao.observeVoidedMaterials().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedWageRecords by repository.dao.observeVoidedWageRecords().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedWageCollections by repository.dao.observeVoidedWageCollections().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedWageDistributions by repository.dao.observeVoidedWageDistributions().collectAsStateWithLifecycle(initialValue = emptyList())
    val voidedWageCostPayments by repository.dao.observeVoidedWageCostPayments().collectAsStateWithLifecycle(initialValue = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WorkCategoryEntity?>(null) }
    var merging by remember { mutableStateOf<WorkCategoryEntity?>(null) }
    var search by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var utilityMessage by remember { mutableStateOf<String?>(null) }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            runCatching { repository.createDatabaseBackup(context, uri) }
                .onSuccess { utilityMessage = "Yedek dosyası oluşturuldu." }
                .onFailure { utilityMessage = it.message ?: "Yedek alınamadı." }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restoreUri = uri
    }

    Scaffold(modifier = Modifier.padding(padding), topBar = { TopAppBar(title = { Text("Ayarlar", style = MaterialTheme.typography.titleLarge) }) }) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Şantiye Grafit", style = MaterialTheme.typography.headlineSmall)
                Text("Uygulama kişisel ve çevrimdışı çalışır.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Text("Görünüm", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SYSTEM" to "Sistem", "LIGHT" to "Açık", "DARK" to "Koyu").forEach { choice ->
                        FilterChip(selected = themeMode == choice.first, onClick = { onThemeSelected(choice.first) }, label = { Text(choice.second) })
                    }
                }
            }
            item {
                Text("Güvenlik ve yedekleme", style = MaterialTheme.typography.titleLarge)
                Text("Veriler bu telefonda saklanır. Yedeği seçtiğin konuma kendin kaydedersin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { backupLauncher.launch("mobil-ajanda-yedek.mja") }, modifier = Modifier.weight(1f)) { Text("Yedek al") }
                    Button(onClick = { restoreLauncher.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "*/*")) }, modifier = Modifier.weight(1f)) { Text("Geri yükle") }
                }
                OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (pinEnabled) "PIN kilidini yönet" else "PIN kilidi oluştur")
                }
                utilityMessage?.let { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall) }
            }
            item {
                Divider(Modifier.padding(vertical = 10.dp))
                Text("İptal edilen kayıtlar", style = MaterialTheme.typography.titleLarge)
                Text("Bir hareketi yanlışlıkla iptal ettiysen buradan geri yükleyebilirsin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (voidedJobPayments.isEmpty() && voidedContractorPayments.isEmpty() && voidedMaterials.isEmpty() && voidedWageRecords.isEmpty() && voidedWageCollections.isEmpty() && voidedWageDistributions.isEmpty() && voidedWageCostPayments.isEmpty()) {
                item { Text("İptal edilen kayıt yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            itemsIndexed(voidedJobPayments, key = { _, p -> "job-" + p.id }) { _, p ->
                RestoreRow("İş tahsilatı · " + p.paymentDate + " · " + p.amountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreJobPayment(p.id) }
                }
            }
            itemsIndexed(voidedContractorPayments, key = { _, p -> "contractor-" + p.id }) { _, p ->
                RestoreRow("Taşeron ödemesi · " + p.paymentDate + " · " + p.amountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreSubcontractorPayment(p.id) }
                }
            }
            itemsIndexed(voidedMaterials, key = { _, p -> "material-" + p.id }) { _, p ->
                RestoreRow("Malzeme · " + p.itemName + " · " + p.amountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreMaterial(p.id) }
                }
            }
            itemsIndexed(voidedWageRecords, key = { _, p -> "wage-record-" + p.id }) { _, p ->
                RestoreRow("Yevmiye kaydı · " + p.recordDate + " · " + p.workLocation) {
                    scope.launch { repository.restoreWageRecord(p.id) }
                }
            }
            itemsIndexed(voidedWageCollections, key = { _, p -> "wage-collection-" + p.id }) { _, p ->
                RestoreRow("Yevmiye tahsilatı · " + p.paymentDate + " · " + p.totalAmountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreWageCollection(p.id) }
                }
            }
            itemsIndexed(voidedWageDistributions, key = { _, p -> "wage-dist-" + p.id }) { _, p ->
                RestoreRow("Yevmiye dağıtımı · " + p.paymentDate + " · " + p.amountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreWageDistribution(p.id) }
                }
            }
            itemsIndexed(voidedWageCostPayments, key = { _, p -> "wage-cost-" + p.id }) { _, p ->
                RestoreRow("İşçi ödemesi · " + p.paymentDate + " · " + p.amountKurus / 100.0 + " ₺") {
                    scope.launch { repository.restoreWageCostPayment(p.id) }
                }
            }
            item { Text("İş Kalemleri", style = MaterialTheme.typography.titleLarge) }
            item { Text("Hiçbir kalem kilitli değildir. Kullanılmış kalemler silinmez; arşive alınır.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Kalem ara") }, singleLine = true)
            }
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("+ Yeni kalem") }
            }
            item { error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
            val filtered = categories.filter { it.name.contains(search, true) || (it.groupName?.contains(search, true) == true) }
            itemsIndexed(filtered, key = { _, item -> item.id }) { _, category ->
                fun moveCategory(delta: Int) {
                    val ordered = categories.filter { it.isActive }.toMutableList()
                    val currentIndex = ordered.indexOfFirst { it.id == category.id }
                    val targetIndex = currentIndex + delta
                    if (currentIndex >= 0 && targetIndex in ordered.indices) {
                        val moved = ordered.removeAt(currentIndex)
                        ordered.add(targetIndex, moved)
                        scope.launch { repository.reorderCategories(ordered.map { it.id }) }
                    }
                }
                CategorySettingRow(
                    category = category,
                    onEdit = { editing = category },
                    onFavorite = { scope.launch { repository.favoriteCategory(category.id, !category.isFavorite) } },
                    onArchive = { scope.launch { repository.archiveCategory(category.id) } },
                    onRestore = { scope.launch { repository.restoreCategory(category.id) } },
                    onMoveUp = { moveCategory(-1) },
                    onMoveDown = { moveCategory(1) },
                    onMerge = { merging = category }
                )
            }
            item {
                Divider(Modifier.padding(vertical = 10.dp))
                Text("Diğer ayarlar", style = MaterialTheme.typography.titleMedium)
                Text("Tema, PIN kilidi ve yerel veritabanı yedekleme seçenekleri yukarıdadır. Rapor tercihleri daha sonra genişletilebilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (showPinDialog) PinSettingsDialog(
        pinEnabled = pinEnabled,
        onDismiss = { showPinDialog = false },
        onSetPin = { pin -> onPinSet(pin); showPinDialog = false; utilityMessage = "PIN kilidi etkinleştirildi." },
        onRemovePin = { pin ->
            val removed = onPinRemove(pin)
            if (removed) { showPinDialog = false; utilityMessage = "PIN kilidi kaldırıldı." }
            removed
        }
    )
    restoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("Yedeği geri yükle?") },
            text = { Text("Bu işlem mevcut verilerin yerine seçtiğin yedeği koyar. Dosya bütünlüğü kontrol edilir; işlem tamamlanınca uygulama kapanır ve yeniden açman gerekir.") },
            confirmButton = {
                Button(onClick = {
                    val selectedUri = uri
                    restoreUri = null
                    scope.launch {
                        runCatching { repository.restoreDatabaseBackup(context, selectedUri) }
                            .onSuccess {
                                Toast.makeText(context, "Yedek yüklendi. Mobil Ajanda'yı yeniden aç.", Toast.LENGTH_LONG).show()
                                delay(900)
                                Process.killProcess(Process.myPid())
                            }
                            .onFailure { utilityMessage = it.message ?: "Yedek geri yüklenemedi." }
                    }
                }) { Text("Geri yükle") }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("Vazgeç") } }
        )
    }
    if (showAdd) AddCategoryDialog(repository, onDismiss = { showAdd = false }, onCreated = { showAdd = false })
    editing?.let { category -> EditCategoryDialog(category, onDismiss = { editing = null }) { name, group, color ->
        scope.launch { runCatching { repository.renameCategory(category.id, name, group, color) }.onFailure { error = it.message } }
        editing = null
    } }
    merging?.let { source -> MergeCategoryDialog(source, categories.filter { it.id != source.id && it.isActive }, onDismiss = { merging = null }) { target ->
        scope.launch { runCatching { repository.mergeCategories(source.id, target.id) }.onFailure { error = it.message } }
        merging = null
    } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategorySettingRow(
    category: WorkCategoryEntity,
    onEdit: () -> Unit,
    onFavorite: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMerge: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        val density = LocalDensity.current
        Column(Modifier.padding(12.dp).pointerInput(category.id) {
            var dragDistance = 0f
            val threshold = with(density) { 36.dp.toPx() }
            detectDragGesturesAfterLongPress(
                onDragEnd = { dragDistance = 0f },
                onDragCancel = { dragDistance = 0f },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragDistance += dragAmount.y
                    if (dragDistance >= threshold) { onMoveDown(); dragDistance = 0f }
                    else if (dragDistance <= -threshold) { onMoveUp(); dragDistance = 0f }
                }
            )
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                    Text(category.groupName ?: if (category.isActive) "Grup belirtilmedi" else "Arşivde", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onFavorite, enabled = category.isActive) { Icon(Icons.Default.Star, "Sık kullanılan", tint = if (category.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton(onClick = onEdit, enabled = category.isActive) { Icon(Icons.Default.Edit, "Düzenle") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Uzun basıp sürükleyerek sırala", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onMoveUp, enabled = category.isActive) { Icon(Icons.Default.ArrowUpward, "Yukarı") }
                IconButton(onClick = onMoveDown, enabled = category.isActive) { Icon(Icons.Default.ArrowDownward, "Aşağı") }
                IconButton(onClick = onMerge, enabled = category.isActive) { Icon(Icons.Default.MergeType, "Birleştir") }
                IconButton(onClick = if (category.isActive) onArchive else onRestore) { Icon(if (category.isActive) Icons.Default.Archive else Icons.Default.Unarchive, if (category.isActive) "Arşivle" else "Geri al") }
            }
        }
    }
}

@Composable
private fun EditCategoryDialog(category: WorkCategoryEntity, onDismiss: () -> Unit, onSave: (String, String?, String?) -> Unit) {
    var name by remember(category.id) { mutableStateOf(category.name) }
    var group by remember(category.id) { mutableStateOf(category.groupName.orEmpty()) }
    var color by remember(category.id) { mutableStateOf(category.colorHex.orEmpty()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("İş kalemini düzenle") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Ad *") })
            OutlinedTextField(group, { group = it }, Modifier.fillMaxWidth(), label = { Text("Grup (isteğe bağlı)") })
            OutlinedTextField(color, { color = it }, Modifier.fillMaxWidth(), label = { Text("Renk HEX (isteğe bağlı)") })
        }
    }, confirmButton = { Button(onClick = { onSave(name, group, color.ifBlank { null }) }) { Text("Kaydet") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } })
}

@Composable
private fun MergeCategoryDialog(source: WorkCategoryEntity, targets: List<WorkCategoryEntity>, onDismiss: () -> Unit, onMerge: (WorkCategoryEntity) -> Unit) {
    var selected by remember { mutableStateOf(targets.firstOrNull()?.id.orEmpty()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("İş kalemlerini birleştir") }, text = {
        Column {
            Text("${source.name} geçmiş kayıtları seçtiğin kaleme taşınacak.")
            targets.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.RadioButton(selected == item.id, { selected = item.id })
                    Text(item.name)
                }
            }
        }
    }, confirmButton = { Button(onClick = { targets.firstOrNull { it.id == selected }?.let(onMerge) }, enabled = selected.isNotBlank()) { Text("Birleştir") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } })
}
@Composable
private fun PinSettingsDialog(
    pinEnabled: Boolean,
    onDismiss: () -> Unit,
    onSetPin: (String) -> Unit,
    onRemovePin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (pinEnabled) "PIN kilidini kaldır" else "PIN kilidi oluştur") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (pinEnabled) "Mevcut PIN" else "Yeni PIN (4-8 rakam)") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (!pinEnabled) OutlinedTextField(
                    value = confirmation, onValueChange = { confirmation = it.filter(Char::isDigit).take(8); error = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("PIN tekrar") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (pinEnabled) {
                    if (!onRemovePin(pin)) error = "PIN doğru değil."
                } else if (pin.length !in 4..8) error = "PIN 4-8 rakam olmalı."
                else if (pin != confirmation) error = "PIN kodları aynı değil."
                else onSetPin(pin)
            }) { Text(if (pinEnabled) "PIN'i kaldır" else "PIN'i etkinleştir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun RestoreRow(label: String, onRestore: () -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onRestore) { Text("Geri yükle") }
        }
    }
}
