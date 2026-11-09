package com.hackidim.mobilajanda.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.hackidim.mobilajanda.data.AgendaRepository
import com.hackidim.mobilajanda.ui.screens.DashboardScreen
import com.hackidim.mobilajanda.ui.screens.JobDetailScreen
import com.hackidim.mobilajanda.ui.screens.JobFormScreen
import com.hackidim.mobilajanda.ui.screens.JobsScreen
import com.hackidim.mobilajanda.ui.screens.SettingsScreen
import com.hackidim.mobilajanda.ui.screens.WagesScreen
import com.hackidim.mobilajanda.ui.screens.ReportsScreen

private enum class MainDestination { HOME, JOBS, WAGES, REPORTS, SETTINGS, JOB_FORM, JOB_DETAIL }

@Composable
fun MobilAjandaRoot(
    repository: AgendaRepository,
    themeMode: String,
    pinEnabled: Boolean,
    onThemeSelected: (String) -> Unit,
    onPinSet: (String) -> Unit,
    onPinRemove: (String) -> Boolean
) {
    var destination by remember { mutableStateOf(MainDestination.HOME) }
    var selectedJobId by remember { mutableStateOf<String?>(null) }
    var returnDestination by remember { mutableStateOf(MainDestination.JOBS) }
    var lastBackPressAt by remember { mutableStateOf(0L) }
    val context = LocalContext.current

    BackHandler {
        when {
            destination == MainDestination.JOB_DETAIL -> {
                destination = MainDestination.JOBS
                lastBackPressAt = 0L
            }
            destination == MainDestination.JOB_FORM -> {
                destination = returnDestination
                lastBackPressAt = 0L
            }
            destination != MainDestination.HOME -> {
                destination = MainDestination.HOME
                lastBackPressAt = 0L
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressAt <= 2_000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressAt = now
                    Toast.makeText(context, "Çıkmak için tekrar geri tuşuna bas", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val showBottomBar = destination in setOf(MainDestination.HOME, MainDestination.JOBS, MainDestination.WAGES, MainDestination.REPORTS, MainDestination.SETTINGS)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = destination == MainDestination.HOME,
                        onClick = { destination = MainDestination.HOME },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) }, label = { Text("Özet") }
                    )
                    NavigationBarItem(
                        selected = destination == MainDestination.JOBS,
                        onClick = { destination = MainDestination.JOBS },
                        icon = { Icon(Icons.Default.Work, contentDescription = null) }, label = { Text("İşler") }
                    )
                    NavigationBarItem(
                        selected = destination == MainDestination.WAGES,
                        onClick = { destination = MainDestination.WAGES },
                        icon = { Icon(Icons.Default.Groups, contentDescription = null) }, label = { Text("Yevmiye") }
                    )
                    NavigationBarItem(
                        selected = destination == MainDestination.REPORTS,
                        onClick = { destination = MainDestination.REPORTS },
                        icon = { Icon(Icons.Default.Assessment, contentDescription = null) }, label = { Text("Raporlar") }
                    )
                    NavigationBarItem(
                        selected = destination == MainDestination.SETTINGS,
                        onClick = { destination = MainDestination.SETTINGS },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) }, label = { Text("Ayarlar") }
                    )
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = destination,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = .985f)) togetherWith (fadeOut() + scaleOut(targetScale = .985f)) },
            label = "main-destination"
        ) { current ->
            when (current) {
                MainDestination.HOME -> DashboardScreen(repository, padding) { id -> selectedJobId = id; destination = MainDestination.JOB_DETAIL }
                MainDestination.JOBS -> JobsScreen(repository, padding, onCreate = { returnDestination = MainDestination.JOBS; destination = MainDestination.JOB_FORM }, onOpen = { id -> selectedJobId = id; destination = MainDestination.JOB_DETAIL })
                MainDestination.REPORTS -> ReportsScreen(repository, padding)
                MainDestination.WAGES -> WagesScreen(repository, padding)
                MainDestination.SETTINGS -> SettingsScreen(repository, padding, themeMode, pinEnabled, onThemeSelected, onPinSet, onPinRemove)
                MainDestination.JOB_FORM -> JobFormScreen(repository, padding, onBack = { destination = returnDestination }, onSaved = { id -> selectedJobId = id; destination = MainDestination.JOB_DETAIL })
                MainDestination.JOB_DETAIL -> {
                    val jobId = selectedJobId
                    if (jobId == null) destination = MainDestination.JOBS
                    else JobDetailScreen(repository, jobId, padding, onBack = { destination = MainDestination.JOBS })
                }
            }
        }
    }
}