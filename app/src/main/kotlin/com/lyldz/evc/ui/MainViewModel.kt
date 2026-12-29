package com.lyldz.evc.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lyldz.evc.BuildConfig
import com.lyldz.evc.data.AppData
import com.lyldz.evc.data.AppRepository
import com.lyldz.evc.data.UpdateChecker
import com.lyldz.evc.domain.isNewerVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CheckStatus { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, FAILED }

private const val AUTO_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)

    private val _data = MutableStateFlow<AppData?>(null)

    /** Diskten yüklenene kadar null (açılış ekranı bu sırada kalır). */
    val data: StateFlow<AppData?> = _data.asStateFlow()

    private val _checkStatus = MutableStateFlow(CheckStatus.IDLE)
    val checkStatus: StateFlow<CheckStatus> = _checkStatus.asStateFlow()

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = runCatching { repository.load() }.getOrDefault(AppData())
            _data.value = loaded
            if (loaded.updateCheck && System.currentTimeMillis() - loaded.lastUpdateCheck > AUTO_CHECK_INTERVAL_MS) {
                checkForUpdate()
            }
            var saved = loaded
            // conflate: yazma sürerken gelen ara durumlar atlanır, sonuncusu yazılır.
            _data.filterNotNull().conflate().collect {
                if (it != saved) {
                    if (repository.save(it)) {
                        saved = it
                        _saveFailed.value = false
                    } else {
                        _saveFailed.value = true
                    }
                }
            }
        }
    }

    fun update(change: AppData.() -> AppData) {
        _data.update { it?.change() }
    }

    fun checkForUpdate() {
        if (_checkStatus.value == CheckStatus.CHECKING) return
        _checkStatus.value = CheckStatus.CHECKING
        viewModelScope.launch {
            try {
                val latest = UpdateChecker.fetchLatest()
                if (latest == null) {
                    _checkStatus.value = CheckStatus.FAILED
                    return@launch
                }
                update { copy(latestUpdate = latest, lastUpdateCheck = System.currentTimeMillis()) }
                _checkStatus.value = if (isNewerVersion(latest.version, BuildConfig.VERSION_NAME)) {
                    CheckStatus.AVAILABLE
                } else {
                    CheckStatus.UP_TO_DATE
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _checkStatus.value = CheckStatus.FAILED
            } finally {
                if (_checkStatus.value == CheckStatus.CHECKING) {
                    _checkStatus.value = CheckStatus.FAILED
                }
            }
        }
    }
}
