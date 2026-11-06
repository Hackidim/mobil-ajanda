package com.hackidim.mobilajanda

import android.app.Application
import com.hackidim.mobilajanda.data.AgendaRepository
import com.hackidim.mobilajanda.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MobilAjandaApplication : Application() {
    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { AgendaRepository(database) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch { repository.seedDefaults() }
    }
}