package ru.nto.guestmanagement.mobile.ui.refresh

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class RefreshGate {
    private var currentJob: Job? = null

    @Synchronized
    fun launch(scope: CoroutineScope, block: suspend () -> Unit): Job? {
        if (currentJob?.isActive == true) return null
        // Register before starting: an immediate dispatcher can enter block synchronously.
        val job = scope.launch(start = CoroutineStart.LAZY) { block() }
        currentJob = job
        job.start()
        return job
    }

    @Synchronized
    fun cancel() {
        val job = currentJob
        currentJob = null
        job?.cancel()
    }
}
