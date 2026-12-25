package com.aethryon.launcher.feature

import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Messenger @Inject constructor() {
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 16)
    fun toast(m: String) { toasts.tryEmit(m) }
}
