package com.platen.journal.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.platen.journal.audio.TypewriterAudioEngine
import com.platen.journal.data.archive.CompiledMonth
import com.platen.journal.data.local.CapsuleSkin
import com.platen.journal.data.local.PaperTheme
import com.platen.journal.data.local.PreferencesRepository
import com.platen.journal.data.local.SheetEntity
import com.platen.journal.data.local.UserPreferences
import com.platen.journal.data.repository.JournalRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class PlatenViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = JournalRepository(application)
    private val prefsRepo = PreferencesRepository(application)
    val audioEngine = TypewriterAudioEngine(application, viewModelScope)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    val allSheets: StateFlow<List<SheetEntity>> = repo.observeAllSheets().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _activeEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    val activeEpochDay: StateFlow<Long> = _activeEpochDay.asStateFlow()

    private val _activeContent = MutableStateFlow("")
    val activeContent: StateFlow<String> = _activeContent.asStateFlow()

    private val _activeTheme = MutableStateFlow(PaperTheme.DAY)
    val activeTheme: StateFlow<PaperTheme> = _activeTheme.asStateFlow()

    private val _strikeTrigger = MutableStateFlow(0L)
    val strikeTrigger: StateFlow<Long> = _strikeTrigger.asStateFlow()

    private val _compiledMonths = MutableStateFlow<List<CompiledMonth>>(emptyList())
    val compiledMonths: StateFlow<List<CompiledMonth>> = _compiledMonths.asStateFlow()

    private var lastKnownTodayEpochDay: Long = LocalDate.now().toEpochDay()
    private var bellRungForCurrentLine = false

    init {
        viewModelScope.launch {
            prefsRepo.preferences.collectLatest { prefs ->
                audioEngine.soundEnabled = prefs.soundEnabled
                audioEngine.volume = prefs.soundVolume
                audioEngine.hapticsEnabled = prefs.hapticsEnabled
            }
        }
        openTodaySheet()
        refreshCompiledMonths()
        startMidnightWatcher()
    }

    private fun startMidnightWatcher() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                checkMidnightRollover()
            }
        }
    }

    fun checkMidnightRollover() {
        viewModelScope.launch {
            val currentToday = repo.currentEpochDay()
            if (currentToday != lastKnownTodayEpochDay) {
                val wasViewingPreviousToday = _activeEpochDay.value == lastKnownTodayEpochDay
                lastKnownTodayEpochDay = currentToday
                val todaySheet = repo.ensureTodaySheet()
                refreshCompiledMonths()
                if (wasViewingPreviousToday) {
                    _activeEpochDay.value = todaySheet.dateEpochDay
                    _activeContent.value = todaySheet.content
                    _activeTheme.value = runCatching { PaperTheme.valueOf(todaySheet.themeMode) }
                        .getOrDefault(preferences.value.defaultTheme)
                    audioEngine.playPaperLoad()
                }
            }
        }
    }

    fun openTodaySheet() {
        viewModelScope.launch {
            lastKnownTodayEpochDay = repo.currentEpochDay()
            val today = repo.ensureTodaySheet()
            _activeEpochDay.value = today.dateEpochDay
            _activeContent.value = today.content
            _activeTheme.value = runCatching { PaperTheme.valueOf(today.themeMode) }
                .getOrDefault(preferences.value.defaultTheme)
            refreshCompiledMonths()
            audioEngine.playPaperLoad()
        }
    }

    fun openSheet(epochDay: Long) {
        viewModelScope.launch {
            val today = repo.currentEpochDay()
            val sheet = if (epochDay == today) {
                repo.ensureTodaySheet()
            } else {
                repo.observeSheet(epochDay)
                null
            }
            if (sheet != null) {
                _activeEpochDay.value = sheet.dateEpochDay
                _activeContent.value = sheet.content
                _activeTheme.value = runCatching { PaperTheme.valueOf(sheet.themeMode) }
                    .getOrDefault(PaperTheme.DAY)
            } else {
                val found = allSheets.value.firstOrNull { it.dateEpochDay == epochDay }
                if (found != null) {
                    _activeEpochDay.value = found.dateEpochDay
                    _activeContent.value = found.content
                    _activeTheme.value = runCatching { PaperTheme.valueOf(found.themeMode) }
                        .getOrDefault(PaperTheme.DAY)
                }
            }
            audioEngine.playPaperLoad()
        }
    }

    fun onTextEdited(newText: String, cursorCol: Int, maxCols: Int) {
        val oldText = _activeContent.value
        val capped = if (newText.length > 3000) newText.substring(0, 3000) else newText
        if (capped == oldText) return

        when {
            capped.length < oldText.length -> {
                audioEngine.playBackspace()
                if (cursorCol < maxCols - 6) bellRungForCurrentLine = false
            }
            capped.length > oldText.length -> {
                val addedNewline = capped.count { it == '\n' } > oldText.count { it == '\n' }
                val addedSpace = capped.count { it == ' ' } > oldText.count { it == ' ' }
                if (addedNewline) {
                    audioEngine.playCarriageReturn()
                    bellRungForCurrentLine = false
                } else {
                    audioEngine.playKeyStrike(isSpace = addedSpace)
                    _strikeTrigger.value += 1L
                    if (cursorCol >= maxCols - 5 && !bellRungForCurrentLine) {
                        bellRungForCurrentLine = true
                        audioEngine.playMarginBell()
                    } else if (cursorCol < maxCols - 6) {
                        bellRungForCurrentLine = false
                    }
                }
            }
        }

        _activeContent.value = capped
        val epochDay = _activeEpochDay.value
        viewModelScope.launch {
            repo.saveSheetContent(epochDay, capped)
        }
    }

    fun toggleDayNightTheme() {
        val next = if (_activeTheme.value == PaperTheme.DAY) PaperTheme.NIGHT else PaperTheme.DAY
        _activeTheme.value = next
        val epochDay = _activeEpochDay.value
        viewModelScope.launch {
            repo.updateSheetTheme(epochDay, next)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setSoundVolume(volume: Float) {
        viewModelScope.launch { prefsRepo.setSoundVolume(volume) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setDefaultTheme(theme: PaperTheme) {
        viewModelScope.launch { prefsRepo.setDefaultTheme(theme) }
    }

    fun setCapsuleSkin(skin: CapsuleSkin) {
        viewModelScope.launch { prefsRepo.setCapsuleSkin(skin) }
    }

    fun setDayStartHour(hour: Int) {
        viewModelScope.launch {
            prefsRepo.setDayStartHour(hour)
            checkMidnightRollover()
        }
    }

    fun updateLampSettings(light: Float, spread: Float, reach: Float) {
        viewModelScope.launch { prefsRepo.setLampSettings(light, spread, reach) }
    }

    fun refreshCompiledMonths() {
        viewModelScope.launch {
            _compiledMonths.value = repo.listCompiledMonths()
        }
    }

    fun compileCurrentMonthNow(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = repo.compileCurrentMonthTranscripts()
            refreshCompiledMonths()
            onReady(file)
        }
    }

    suspend fun exportAllPlainText(): String = repo.exportAllAsPlainText()

    override fun onCleared() {
        audioEngine.release()
        super.onCleared()
    }
}
