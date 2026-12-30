package com.ironpulse.fitness

import android.app.Application
import com.ironpulse.fitness.data.local.IronPulseDatabase
import com.ironpulse.fitness.data.preferences.UserPreferencesRepository
import com.ironpulse.fitness.data.repository.WorkoutRepository
import com.ironpulse.fitness.health.HealthConnectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: IronPulseDatabase = IronPulseDatabase.getInstance(application)
    val workoutRepository: WorkoutRepository = WorkoutRepository(database)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val healthConnectManager: HealthConnectManager = HealthConnectManager(application)
}

class IronPulseApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Ensure seed data exists on first launch even before first Room callback finishes
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            IronPulseDatabase.seedIfEmpty(container.database)
        }
    }
}
