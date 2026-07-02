package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.NotificationEntity
import com.example.data.NotificationRepository
import com.example.util.NetworkObserver
import com.example.util.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = NotificationRepository(database.notificationDao())
    private val networkObserver = NetworkObserver(application)

    // Observable Flows
    val isConnected: StateFlow<Boolean> = networkObserver.isConnected
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val notifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Local State
    private val _webUrl = MutableStateFlow("https://cdsapp.dyndns.org/TEST01/")
    val webUrl: StateFlow<String> = _webUrl.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun updateWebUrl(url: String) {
        _webUrl.value = url
    }

    fun setRefreshing(refreshing: Boolean) {
        _isRefreshing.value = refreshing
    }

    // Actions
    fun triggerInstantNotification(title: String, body: String, type: String = "info") {
        viewModelScope.launch {
            NotificationHelper.showNotification(
                context = getApplication(),
                title = title,
                body = body,
                repository = repository,
                type = type
            )
        }
    }

    fun triggerDelayedNotification(title: String, body: String, delaySeconds: Int, type: String = "update") {
        viewModelScope.launch {
            // Run on IO thread context delay, so it executes even if the view changes
            delay(delaySeconds * 1000L)
            NotificationHelper.showNotification(
                context = getApplication(),
                title = title,
                body = body,
                repository = repository,
                type = type
            )
        }
    }

    fun markAsRead(id: Int) {
        viewModelScope.launch {
            repository.markAsRead(id)
        }
    }

    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }
}
