package com.example.activitytracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.activitytracker.model.Activity
import com.example.activitytracker.repository.ActivityRepository
import com.example.activitytracker.services.NetworkMonitor
import com.example.activitytracker.worker.SyncScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ActivityViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = ActivityRepository(application)

    private val networkMonitor = NetworkMonitor(application)

    private val _uiState = MutableStateFlow(
        ActivityUiState(
            isOnline = networkMonitor.isOnline()
        )
    )

    val uiState = _uiState.asStateFlow()

    init {

        viewModelScope.launch {
            repository.observeActivities().collect { activities ->
                _uiState.update {
                    it.copy(activities = activities)
                }
            }
        }

        viewModelScope.launch {
            networkMonitor.observeNetwork().collect { online ->

                val wasOnline = _uiState.value.isOnline

                _uiState.update {
                    it.copy(isOnline = online)
                }

                if (!wasOnline && online &&
                    _uiState.value.user != null
                ) {
                    syncInBackground()
                }
            }
        }

        execute {
            val user = repository.restoreSession()

            if (user != null) {
                _uiState.update {
                    it.copy(user = user)
                }

                SyncScheduler.schedulePeriodicSync(
                    getApplication<Application>()
                )
            }
        }
    }

    fun login(username: String, password: String) {
        execute {

            val user = repository.login(
                username,
                password
            )

            _uiState.update {
                it.copy(user = user)
            }

            SyncScheduler.schedulePeriodicSync(
                getApplication<Application>()
            )
        }
    }

    fun logout() {
        execute {

            SyncScheduler.cancelSync(
                getApplication<Application>()
            )

            repository.logout()

            _uiState.value = ActivityUiState(
                isOnline = networkMonitor.isOnline()
            )
        }
    }

    fun loadActivities() {
        execute {

            val activities = repository.getActivities()

            _uiState.update {
                it.copy(activities = activities)
            }
        }
    }

    fun loadActivity(id: Int) {
        execute {

            _uiState.update {
                it.copy(selectedActivity = null)
            }

            val activity = repository.getActivity(id)

            _uiState.update {
                it.copy(selectedActivity = activity)
            }
        }
    }

    fun prepareNewActivity() {
        _uiState.update {
            it.copy(
                selectedActivity = Activity(),
                error = null
            )
        }
    }

    fun saveActivity(
        activity: Activity,
        onSuccess: () -> Unit
    ) {
        execute(onSuccess = onSuccess) {

            val savedActivity = if (activity.id == 0) {
                repository.createActivity(activity)
            } else {
                repository.updateActivity(activity)
            }

            _uiState.update {
                it.copy(selectedActivity = savedActivity)
            }
        }
    }

    fun syncInBackground() {
        SyncScheduler.syncNow(
            getApplication<Application>()
        )
    }

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }

    fun uploadActivityPhoto(
        id: Int,
        file: File
    ) {
        execute {

            val updatedActivity =
                repository.uploadPhoto(id, file)

            _uiState.update {
                it.copy(
                    selectedActivity = updatedActivity
                )
            }
        }
    }

    suspend fun loadActivityPhoto(
        activity: Activity
    ): File? {
        return repository.getPhoto(activity)
    }

    private fun execute(
        onSuccess: () -> Unit = {},
        action: suspend () -> Unit
    ) {

        if (_uiState.value.isLoading) return

        _uiState.update {
            it.copy(isLoading = true, error = null)
        }

        viewModelScope.launch {

            var success = false

            try {

                action()
                success = true

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.update {
                    it.copy(
                        error = e.message ?: "Unknown error"
                    )
                }

            } finally {

                _uiState.update {
                    it.copy(isLoading = false)
                }
            }

            if (success) {
                onSuccess()
            }
        }
    }
}