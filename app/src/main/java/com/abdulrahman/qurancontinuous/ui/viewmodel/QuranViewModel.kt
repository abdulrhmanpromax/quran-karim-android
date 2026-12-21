package com.abdulrahman.qurancontinuous.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.abdulrahman.qurancontinuous.data.local.PrepackagedQuranDb
import com.abdulrahman.qurancontinuous.data.local.SettingsDataStore
import com.abdulrahman.qurancontinuous.data.model.AppSettings
import com.abdulrahman.qurancontinuous.data.model.AyahData
import com.abdulrahman.qurancontinuous.data.model.AyahTafsir
import com.abdulrahman.qurancontinuous.data.model.ReadingPosition
import com.abdulrahman.qurancontinuous.data.model.SurahInfo
import com.abdulrahman.qurancontinuous.data.model.TafsirTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Core reader document state (only changes when surah or theme/font changes).
 * High-frequency UI states (autoScrollSpeed, isAutoScrolling, isChromeVisible,
 * selectedTafsir, sheets) live in dedicated StateFlows so changing speed or
 * opening Tafsir NEVER triggers recomposition of the Quran text container.
 */
data class ReaderContentState(
    val isReady: Boolean = false,
    val surahs: List<SurahInfo> = emptyList(),
    val currentSurah: SurahInfo? = null,
    val ayahs: List<AyahData> = emptyList(),
    val restoreScrollY: Int? = null
)

data class TafsirUiState(
    val selectedTafsir: AyahTafsir? = null,
    val activeTab: TafsirTab = TafsirTab.MUYASSAR,
    val scrollToAyahRequest: Int? = null
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PrepackagedQuranDb(application)
    private val store = SettingsDataStore(application)

    private val _contentState = MutableStateFlow(ReaderContentState())
    val contentState: StateFlow<ReaderContentState> = _contentState.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(AppSettings().fontSizeSp)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    private val _lineSpacingMultiplier = MutableStateFlow(AppSettings().lineSpacingMultiplier)
    val lineSpacingMultiplier: StateFlow<Float> = _lineSpacingMultiplier.asStateFlow()

    private val _autoScrollSpeed = MutableStateFlow(AppSettings().autoScrollSpeed)
    val autoScrollSpeed: StateFlow<Float> = _autoScrollSpeed.asStateFlow()

    private val _isAutoScrolling = MutableStateFlow(false)
    val isAutoScrolling: StateFlow<Boolean> = _isAutoScrolling.asStateFlow()

    private val _isChromeVisible = MutableStateFlow(true)
    val isChromeVisible: StateFlow<Boolean> = _isChromeVisible.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showSurahSheet = MutableStateFlow(false)
    val showSurahSheet: StateFlow<Boolean> = _showSurahSheet.asStateFlow()

    private val _tafsirState = MutableStateFlow(TafsirUiState())
    val tafsirState: StateFlow<TafsirUiState> = _tafsirState.asStateFlow()

    // Dedicated highlighted ayah flow so TextView highlight updates in-place with zero recomposition
    private val _highlightedAyahNumber = MutableStateFlow<Int?>(null)
    val highlightedAyahNumber: StateFlow<Int?> = _highlightedAyahNumber.asStateFlow()

    private var speedSaveJob: Job? = null
    private var fontSaveJob: Job? = null
    private var tafsirLoadJob: Job? = null

    init {
        viewModelScope.launch {
            val initialSettings = runCatching { store.settingsFlow.first() }.getOrDefault(AppSettings())
            _isDarkTheme.value = initialSettings.isDarkTheme
            _fontSizeSp.value = initialSettings.fontSizeSp
            _lineSpacingMultiplier.value = initialSettings.lineSpacingMultiplier
            _autoScrollSpeed.value = initialSettings.autoScrollSpeed

            val savedPos = runCatching { store.readingPositionFlow.first() }.getOrDefault(ReadingPosition())
            val allSurahs = withContext(Dispatchers.IO) { db.getAllSurahs() }
            val initialSurah = allSurahs.find { it.id == savedPos.surahId } ?: allSurahs.firstOrNull()
            val initialAyahs = if (initialSurah != null) {
                withContext(Dispatchers.IO) { db.getAyahsForSurah(initialSurah.id) }
            } else {
                emptyList()
            }
            _contentState.value = ReaderContentState(
                isReady = true,
                surahs = allSurahs,
                currentSurah = initialSurah,
                ayahs = initialAyahs,
                restoreScrollY = savedPos.scrollY
            )
        }
    }

    fun selectSurah(surahId: Int) {
        viewModelScope.launch {
            val surah = _contentState.value.surahs.find { it.id == surahId } ?: return@launch
            val ayahs = withContext(Dispatchers.IO) { db.getAyahsForSurah(surah.id) }
            _showSurahSheet.value = false
            _isAutoScrolling.value = false
            _isChromeVisible.value = true
            _highlightedAyahNumber.value = null
            _tafsirState.update { it.copy(selectedTafsir = null, scrollToAyahRequest = null) }
            _contentState.update {
                it.copy(
                    currentSurah = surah,
                    ayahs = ayahs,
                    restoreScrollY = 0
                )
            }
            withContext(Dispatchers.IO) {
                store.saveReadingPosition(surah.id, 0)
            }
        }
    }

    fun consumeRestoreScrollY() {
        if (_contentState.value.restoreScrollY != null) {
            _contentState.update { it.copy(restoreScrollY = null) }
        }
    }

    fun toggleChrome() {
        _isChromeVisible.value = !_isChromeVisible.value
    }

    fun setChromeVisible(visible: Boolean) {
        if (_isChromeVisible.value != visible) {
            _isChromeVisible.value = visible
        }
    }

    fun toggleAutoScrolling() {
        val next = !_isAutoScrolling.value
        _isAutoScrolling.value = next
        _isChromeVisible.value = !next
    }

    fun setAutoScrolling(active: Boolean) {
        if (_isAutoScrolling.value != active) {
            _isAutoScrolling.value = active
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        if (_isDarkTheme.value == isDark) return
        _isDarkTheme.value = isDark
        viewModelScope.launch(Dispatchers.IO) { store.setDarkTheme(isDark) }
    }

    fun setFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(18f, 34f)
        if (_fontSizeSp.value == clamped) return
        _fontSizeSp.value = clamped
        fontSaveJob?.cancel()
        fontSaveJob = viewModelScope.launch {
            delay(350L)
            withContext(Dispatchers.IO) { store.setFontSize(clamped) }
        }
    }

    fun setAutoScrollSpeed(speed: Float) {
        val rounded = ((speed.coerceIn(0.3f, 3.0f) * 10f).roundToInt()) / 10f
        if (_autoScrollSpeed.value == rounded) return
        // Instant in-memory update (zero disk blocking)
        _autoScrollSpeed.value = rounded
        // Debounced DataStore write (400ms) so rapid +/- taps never stutter
        speedSaveJob?.cancel()
        speedSaveJob = viewModelScope.launch {
            delay(400L)
            withContext(Dispatchers.IO) { store.setAutoScrollSpeed(rounded) }
        }
    }

    fun stepAutoScrollSpeed(delta: Float) {
        setAutoScrollSpeed(_autoScrollSpeed.value + delta)
    }

    fun openSettingsSheet(show: Boolean) {
        _showSettingsSheet.value = show
        if (show) _showSurahSheet.value = false
    }

    fun openSurahSheet(show: Boolean) {
        _showSurahSheet.value = show
        if (show) {
            _showSettingsSheet.value = false
            _isAutoScrolling.value = false
        }
    }

    fun onAyahTapped(surahId: Int, surahName: String, ayahNumber: Int, scrollToAyah: Boolean = false) {
        // Highlight immediately on tap before IO finishes so feedback is instant
        _highlightedAyahNumber.value = ayahNumber
        _isAutoScrolling.value = false

        tafsirLoadJob?.cancel()
        tafsirLoadJob = viewModelScope.launch {
            val tafsir = withContext(Dispatchers.IO) {
                db.getAyahTafsir(surahId, surahName, ayahNumber)
            }
            if (tafsir != null) {
                _tafsirState.update {
                    it.copy(
                        selectedTafsir = tafsir,
                        scrollToAyahRequest = if (scrollToAyah) ayahNumber else null
                    )
                }
            }
        }
    }

    fun navigateTafsirAyah(delta: Int) {
        val current = _tafsirState.value.selectedTafsir ?: return
        val surah = _contentState.value.currentSurah ?: return
        val targetAyah = (current.ayahNumber + delta).coerceIn(1, surah.ayahCount)
        if (targetAyah == current.ayahNumber) return
        onAyahTapped(surah.id, surah.name, targetAyah, scrollToAyah = true)
    }

    fun consumeScrollToAyahRequest() {
        if (_tafsirState.value.scrollToAyahRequest != null) {
            _tafsirState.update { it.copy(scrollToAyahRequest = null) }
        }
    }

    fun selectTafsirTab(tab: TafsirTab) {
        _tafsirState.update { it.copy(activeTab = tab) }
    }

    fun closeTafsirSheet() {
        tafsirLoadJob?.cancel()
        _highlightedAyahNumber.value = null
        _tafsirState.update { it.copy(selectedTafsir = null, scrollToAyahRequest = null) }
    }

    fun copyTafsirAyah(tafsir: AyahTafsir) {
        val text = "﴿${tafsir.ayahText}﴾ [سورة ${tafsir.surahName}: ${tafsir.ayahNumber}]"
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("آية قرآنية", text))
        Toast.makeText(getApplication(), "تم نسخ الآية", Toast.LENGTH_SHORT).show()
    }

    fun saveReadingPosition(surahId: Int, scrollY: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            store.saveReadingPosition(surahId, scrollY)
        }
    }
}
