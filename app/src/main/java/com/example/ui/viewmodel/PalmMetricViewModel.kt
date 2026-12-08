package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BeverageEntity
import com.example.data.local.ProductionLogEntity
import com.example.data.local.UserPreferences
import com.example.data.model.BeverageCategory
import com.example.data.model.LanguageMode
import com.example.data.model.ProductionLogItem
import com.example.data.model.ShiftType
import com.example.data.model.ThemeMode
import com.example.data.model.formatLiters
import com.example.data.model.pick
import com.example.data.model.roundLiters
import com.example.data.repository.MidnightRolloverResult
import com.example.data.repository.ProductionRepository
import com.example.data.repository.SaveShiftResult
import com.example.data.rollover.MidnightRolloverScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PalmMetricUiState(
    val selectedDate: String = currentTodayIso(),
    val selectedCategory: BeverageCategory = BeverageCategory.ALL,
    val beverages: List<BeverageEntity> = emptyList(),
    val history: List<ProductionLogEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val historySearchQuery: String = "",
    val historyShiftFilter: ShiftType? = null,
    val isLoading: Boolean = true
) {
    val filteredBeverages: List<BeverageEntity>
        get() = if (selectedCategory == BeverageCategory.ALL) {
            beverages
        } else {
            beverages.filter { BeverageCategory.fromName(it.category) == selectedCategory }
        }

    val totalLiters: Double
        get() = roundLiters(beverages.sumOf { it.qty })

    val activeSkuCount: Int
        get() = beverages.count { it.qty > 0.0 }

    val topBeverage: BeverageEntity?
        get() = beverages.filter { it.qty > 0.0 }.maxByOrNull { it.qty }

    val previousShiftDelta: Double?
        get() = history.firstOrNull()?.let { roundLiters(totalLiters - it.totalLiters) }

    val filteredHistory: List<ProductionLogEntity>
        get() = history.filter { log ->
            val matchesShift = historyShiftFilter == null ||
                log.shift.equals(historyShiftFilter.apiValue, ignoreCase = true)
            val query = historySearchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                log.staffName.contains(query, ignoreCase = true) ||
                log.date.contains(query, ignoreCase = true) ||
                log.itemsJson.contains(query, ignoreCase = true)
            matchesShift && matchesQuery
        }
}

sealed interface PalmUiEvent {
    data class ShowMessage(
        val message: String,
        val actionLabel: String? = null,
        val undoType: UndoType? = null
    ) : PalmUiEvent

    data class OpenWhatsApp(val reportText: String) : PalmUiEvent
}

enum class UndoType {
    DELETE_BEVERAGE,
    RESET_QUANTITIES,
    DELETE_LOG
}

class PalmMetricViewModel(
    private val repository: ProductionRepository
) : ViewModel() {

    private val selectedCategoryFlow = MutableStateFlow(BeverageCategory.ALL)
    private val historySearchFlow = MutableStateFlow("")
    private val historyShiftFilterFlow = MutableStateFlow<ShiftType?>(null)
    private val isLoadedFlow = MutableStateFlow(false)

    private var lastDeletedBeverage: BeverageEntity? = null
    private var lastResetSnapshot: List<BeverageEntity>? = null
    private var lastDeletedLog: ProductionLogEntity? = null

    private val _events = MutableSharedFlow<PalmUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<PalmMetricUiState> = combine(
        repository.beveragesFlow,
        repository.historyFlow,
        repository.preferencesFlow,
        selectedCategoryFlow,
        historySearchFlow,
        historyShiftFilterFlow,
        isLoadedFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val beverages = values[0] as List<BeverageEntity>
        @Suppress("UNCHECKED_CAST")
        val history = values[1] as List<ProductionLogEntity>
        val prefs = values[2] as UserPreferences
        val category = values[3] as BeverageCategory
        val query = values[4] as String
        val shiftFilter = values[5] as ShiftType?
        val loaded = values[6] as Boolean

        PalmMetricUiState(
            selectedDate = prefs.selectedDate.ifBlank { currentTodayIso() },
            selectedCategory = category,
            beverages = beverages,
            history = history,
            preferences = prefs,
            historySearchQuery = query,
            historyShiftFilter = shiftFilter,
            isLoading = !loaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PalmMetricUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultBeveragesSeeded()
            checkMidnightRolloverInternal()
            isLoadedFlow.value = true
        }
        viewModelScope.launch {
            while (isActive) {
                delay(MidnightRolloverScheduler.millisUntilNextMidnight())
                checkMidnightRolloverInternal()
            }
        }
    }

    fun checkMidnightRollover() {
        viewModelScope.launch {
            checkMidnightRolloverInternal()
        }
    }

    private suspend fun checkMidnightRolloverInternal() {
        val result = repository.performMidnightRolloverIfNeeded()
        if (result is MidnightRolloverResult.RolledOver && result.hadItemsToSave) {
            val lang = repository.preferencesFlow.first().languageMode
            _events.emit(
                PalmUiEvent.ShowMessage(
                    lang.pick(
                        "Midnight auto-saved ${result.savedDate} (${formatLiters(result.savedLiters)} L) & reset counts",
                        "إغلاق منتصف الليل: تم حفظ ${result.savedDate} (${formatLiters(result.savedLiters)} لتر) وتصفير العداد"
                    )
                )
            )
        }
    }

    fun selectDate(isoDate: String) {
        viewModelScope.launch {
            repository.setSelectedDate(isoDate)
        }
    }

    fun selectCategory(category: BeverageCategory) {
        selectedCategoryFlow.value = category
    }

    fun updateStaffName(name: String) {
        viewModelScope.launch {
            repository.setStaffName(name)
        }
    }

    fun selectShift(shift: ShiftType) {
        viewModelScope.launch {
            repository.setShift(shift)
        }
    }

    fun updateShiftNotes(notes: String) {
        viewModelScope.launch {
            repository.setShiftNotes(notes)
        }
    }


    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            repository.setLanguageMode(mode)
        }
    }

    fun cycleLanguageMode() {
        val current = uiState.value.preferences.languageMode
        val next = when (current) {
            LanguageMode.ENGLISH -> LanguageMode.ARABIC
            LanguageMode.ARABIC -> LanguageMode.ENGLISH
        }
        viewModelScope.launch {
            repository.setLanguageMode(next)
        }
    }

    fun toggleThemeMode() {
        val current = uiState.value.preferences.themeMode
        val next = when (current) {
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        viewModelScope.launch {
            repository.setThemeMode(next)
        }
    }

    fun adjustBeverageQty(item: BeverageEntity, delta: Double) {
        val next = roundLiters((item.qty + delta).coerceAtLeast(0.0))
        viewModelScope.launch {
            repository.updateBeverageQty(item.id, next)
        }
    }

    fun setBeverageQty(item: BeverageEntity, exactQty: Double) {
        val next = roundLiters(exactQty.coerceAtLeast(0.0))
        viewModelScope.launch {
            repository.updateBeverageQty(item.id, next)
        }
    }

    fun addBeverage(name: String, category: BeverageCategory) {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageMode
            val result = repository.addBeverage(name, category)
            if (result.isSuccess) {
                _events.emit(
                    PalmUiEvent.ShowMessage(
                        lang.pick("\"${name.trim()}\" added", "تمت إضافة \"${name.trim()}\"")
                    )
                )
            } else {
                val msg = if (result.exceptionOrNull() is IllegalStateException) {
                    lang.pick("Beverage already exists", "هذا المشروب موجود بالفعل")
                } else {
                    lang.pick("Enter beverage name", "يرجى إدخال اسم المشروب")
                }
                _events.emit(PalmUiEvent.ShowMessage(msg))
            }
        }
    }

    fun deleteBeverage(item: BeverageEntity) {
        viewModelScope.launch {
            lastDeletedBeverage = item
            repository.deleteBeverage(item.id)
            val lang = uiState.value.preferences.languageMode
            _events.emit(
                PalmUiEvent.ShowMessage(
                    message = lang.pick("Removed ${item.name}", "تم حذف ${item.name}"),
                    actionLabel = lang.pick("Undo", "تراجع"),
                    undoType = UndoType.DELETE_BEVERAGE
                )
            )
        }
    }

    fun resetProduction() {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageMode
            val totalBefore = uiState.value.totalLiters
            if (totalBefore <= 0.0) {
                _events.emit(
                    PalmUiEvent.ShowMessage(
                        lang.pick("All quantities are already 0", "جميع الكميات صفر بالفعل")
                    )
                )
                return@launch
            }
            lastResetSnapshot = repository.resetAllQuantities()
            _events.emit(
                PalmUiEvent.ShowMessage(
                    message = lang.pick("Production reset to 0.0 L", "تمت إعادة تعيين الإنتاج"),
                    actionLabel = lang.pick("Undo", "تراجع"),
                    undoType = UndoType.RESET_QUANTITIES
                )
            )
        }
    }

    fun saveCurrentShift() {
        viewModelScope.launch {
            val state = uiState.value
            val lang = state.preferences.languageMode
            val result = repository.saveCurrentShift(
                date = state.selectedDate,
                staffName = state.preferences.staffName,
                shift = state.preferences.shift,
                notes = state.preferences.shiftNotes,
                beverages = state.beverages
            )
            when (result) {
                is SaveShiftResult.Saved -> {
                    _events.emit(
                        PalmUiEvent.ShowMessage(
                            lang.pick(
                                "Shift saved (${formatLiters(result.totalLiters)} L)",
                                "تم حفظ الوردية (${formatLiters(result.totalLiters)} لتر) ✓"
                            )
                        )
                    )
                }
                SaveShiftResult.EmptyProduction -> {
                    _events.emit(
                        PalmUiEvent.ShowMessage(
                            lang.pick(
                                "Log at least one beverage before saving",
                                "سجّل مشروباً واحداً على الأقل قبل الحفظ"
                            )
                        )
                    )
                }
                SaveShiftResult.DuplicateShift -> {
                    _events.emit(
                        PalmUiEvent.ShowMessage(
                            lang.pick(
                                "Identical shift record already saved",
                                "تم حفظ سجل مطابق مسبقاً"
                            )
                        )
                    )
                }
            }
        }
    }

    fun sendCurrentToWhatsApp() {
        viewModelScope.launch {
            val report = buildCurrentReportText()
            _events.emit(PalmUiEvent.OpenWhatsApp(report))
        }
    }

    fun sendHistoryLogToWhatsApp(log: ProductionLogEntity) {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageMode
            val report = repository.buildWhatsAppReport(
                date = log.date,
                staffName = log.staffName,
                shift = ShiftType.fromValue(log.shift),
                notes = log.notes,
                items = log.parsedItems(),
                languageMode = lang
            )
            _events.emit(PalmUiEvent.OpenWhatsApp(report))
        }
    }

    fun loadLastShiftIntoCounter() {
        viewModelScope.launch {
            val state = uiState.value
            val lang = state.preferences.languageMode
            val latest = state.history.firstOrNull()
            if (latest == null) {
                _events.emit(
                    PalmUiEvent.ShowMessage(
                        lang.pick("No previous shift available", "لا توجد وردية سابقة متاحة")
                    )
                )
                return@launch
            }
            repository.applyLogItemsToCounter(latest.parsedItems())
            _events.emit(
                PalmUiEvent.ShowMessage(
                    lang.pick("Loaded items from ${latest.date}", "تم تحميل عناصر ${latest.date}")
                )
            )
        }
    }

    fun duplicateLogToCounter(log: ProductionLogEntity) {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageMode
            repository.applyLogItemsToCounter(log.parsedItems())
            _events.emit(
                PalmUiEvent.ShowMessage(
                    lang.pick("Copied ${log.date} shift to counter", "تم نسخ وردية ${log.date} إلى العداد")
                )
            )
        }
    }

    fun deleteHistoryLog(log: ProductionLogEntity) {
        viewModelScope.launch {
            lastDeletedLog = log
            repository.deleteLog(log.id)
            val lang = uiState.value.preferences.languageMode
            _events.emit(
                PalmUiEvent.ShowMessage(
                    message = lang.pick("Deleted ${log.date} record", "تم حذف سجل ${log.date}"),
                    actionLabel = lang.pick("Undo", "تراجع"),
                    undoType = UndoType.DELETE_LOG
                )
            )
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllLogs()
            val lang = uiState.value.preferences.languageMode
            _events.emit(
                PalmUiEvent.ShowMessage(
                    lang.pick("All history cleared", "تم مسح السجل بالكامل")
                )
            )
        }
    }

    fun performCopyFeedback() {
        viewModelScope.launch {
            val lang = uiState.value.preferences.languageMode
            _events.emit(
                PalmUiEvent.ShowMessage(
                    lang.pick("Report copied to clipboard", "تم نسخ التقرير ✓")
                )
            )
        }
    }

    fun performUndo(undoType: UndoType) {
        viewModelScope.launch {
            when (undoType) {
                UndoType.DELETE_BEVERAGE -> {
                    lastDeletedBeverage?.let { repository.restoreBeverage(it) }
                    lastDeletedBeverage = null
                }
                UndoType.RESET_QUANTITIES -> {
                    lastResetSnapshot?.let { repository.restoreQuantities(it) }
                    lastResetSnapshot = null
                }
                UndoType.DELETE_LOG -> {
                    lastDeletedLog?.let { repository.restoreLog(it) }
                    lastDeletedLog = null
                }
            }
        }
    }

    fun setHistorySearchQuery(query: String) {
        historySearchFlow.value = query
    }

    fun setHistoryShiftFilter(shift: ShiftType?) {
        historyShiftFilterFlow.value = shift
    }

    fun buildCurrentReportText(): String {
        val state = uiState.value
        val items = state.beverages.map {
            ProductionLogItem(name = it.name, category = it.category, qty = it.qty)
        }
        return repository.buildWhatsAppReport(
            date = state.selectedDate,
            staffName = state.preferences.staffName,
            shift = state.preferences.shift,
            notes = state.preferences.shiftNotes,
            items = items,
            languageMode = state.preferences.languageMode
        )
    }

    fun buildCsvExportText(): String = repository.buildCsvExport(uiState.value.history)

    class Factory(private val repository: ProductionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PalmMetricViewModel(repository) as T
        }
    }
}

fun currentTodayIso(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
