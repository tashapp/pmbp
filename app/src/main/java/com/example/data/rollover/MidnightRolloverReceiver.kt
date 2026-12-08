package com.example.data.rollover

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.ProductionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MidnightRolloverReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(appContext)
                val prefsRepo = UserPreferencesRepository(appContext)
                val repository = ProductionRepository(db.palmMetricDao(), prefsRepo)
                repository.ensureDefaultBeveragesSeeded()
                repository.performMidnightRolloverIfNeeded()
            } finally {
                MidnightRolloverScheduler.scheduleNextMidnight(appContext)
                pendingResult.finish()
            }
        }
    }
}
