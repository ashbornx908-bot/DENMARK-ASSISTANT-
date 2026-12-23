package com.denmark.assistant.service

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.lang.ref.WeakReference

class AccessibilityState : LifecycleObserver {

    private var serviceRef: WeakReference<DenmarkAccessibilityService?> = WeakReference(null)
    val isConnected: MutableStateFlow<Boolean> = MutableStateFlow(false)

    fun setService(service: DenmarkAccessibilityService?) {
        serviceRef = WeakReference(service)
        isConnected.value = service != null
    }

    fun getService(): DenmarkAccessibilityService? {
        return serviceRef.get()
    }

    fun clearService() {
        serviceRef = WeakReference(null)
        isConnected.value = false
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    fun onDestroy() {
        clearService()
    }
}