package com.phutthada.moneytracker

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.phutthada.moneytracker.domain.repository.SecurityRepository
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class MoneyTrackerApp : Application() {

    @Inject
    lateinit var securityRepository: SecurityRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wentBackgroundAtMillis: Long? = null

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    wentBackgroundAtMillis = System.currentTimeMillis()
                    securityRepository.markActive()
                }

                override fun onStart(owner: LifecycleOwner) {
                    val leftAt = wentBackgroundAtMillis ?: return
                    wentBackgroundAtMillis = null
                    // Avoid locking when returning immediately from system Photo Picker / Camera
                    if (System.currentTimeMillis() - leftAt < 30_000L) return
                    appScope.launch {
                        val sec = securityRepository.observeSecurityState().first()
                        if (sec.isPinEnabled) {
                            securityRepository.lock()
                        }
                    }
                }
            },
        )
    }
}
