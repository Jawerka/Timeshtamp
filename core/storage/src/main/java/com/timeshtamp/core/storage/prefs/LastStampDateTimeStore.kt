package com.timeshtamp.core.storage.prefs

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the last stamp date/time in DataStore across app restarts and device reboots.
 */
@Singleton
class LastStampDateTimeStore @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : DefaultLifecycleObserver {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadGate = CompletableDeferred<Unit>()
    private val writeMutex = Mutex()

    @Volatile
    private var cached: LocalDateTime? = null

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        scope.launch {
            cached = settingsRepository.lastStampDateTime.first()
            loadGate.complete(Unit)
        }
    }

    suspend fun awaitLoaded(): LocalDateTime? {
        loadGate.await()
        return cached
    }

    suspend fun save(dateTime: LocalDateTime) {
        writeMutex.withLock {
            cached = dateTime
            settingsRepository.setLastStampDateTime(dateTime)
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        val snapshot = cached ?: return
        scope.launch {
            writeMutex.withLock {
                settingsRepository.setLastStampDateTime(snapshot)
            }
        }
    }
}
