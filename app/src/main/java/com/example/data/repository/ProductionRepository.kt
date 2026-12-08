package com.example.data.repository

import com.example.data.local.BeverageEntity
import com.example.data.local.PalmMetricDao
import com.example.data.local.ProductionLogEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.BeverageCategory
import com.example.data.model.LanguageMode
import com.example.data.model.ProductionLogItem
import com.example.data.model.ShiftType
import com.example.data.model.ThemeMode
import com.example.data.model.formatLiters
import com.example.data.model.roundLiters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ProductionRepository(
    private val dao: PalmMetricDao,
    private val prefsRepo: UserPreferencesRepository
) {
    private val rolloverMutex = Mutex()

    val beveragesFlow: Flow<List<BeverageEntity>> = dao.observeBeverages()
    val historyFlow: Flow<List<ProductionLogEntity>> = dao.observeProductionLogs()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    suspend fun ensureDefaultBeveragesSeeded() {
        if (dao.getBeverageCount() == 0) {
            dao.insertBeverages(defaultBeverages())
        }
    }

    suspend fun updateBeverageQty(id: Long, newQty: Double) {
        dao.updateBeverageQty(id, roundLiters(newQty))
    }

    suspend fun addBeverage(name: String, category: BeverageCategory): Result<Unit> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val existing = dao.getBeveragesOnce()
        if (existing.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return Result.failure(IllegalStateException("Duplicate beverage name"))
        }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        dao.insertBeverage(
            BeverageEntity(
                stableKey = "custom_${System.currentTimeMillis()}",
                name = trimmed,
                category = category.name,
                qty = 0.0,
                unit = "L",
                sortOrder = nextOrder,
                isDefault = false
            )
        )
        return Result.success(Unit)
    }

    suspend fun restoreBeverage(item: BeverageEntity) {
        dao.insertBeverage(item.copy(id = 0L))
    }

    suspend fun deleteBeverage(id: Long) {
        dao.deleteBeverageById(id)
    }

    suspend fun resetAllQuantities(): List<BeverageEntity> {
        val snapshot = dao.getBeveragesOnce()
        dao.resetAllQuantities()
        return snapshot
    }

    suspend fun restoreQuantities(snapshot: List<BeverageEntity>) {
        snapshot.forEach { item ->
            dao.updateBeverageQty(item.id, item.qty)
        }
    }

    suspend fun applyLogItemsToCounter(items: List<ProductionLogItem>) {
        val current = dao.getBeveragesOnce()
        dao.resetAllQuantities()
        var nextOrder = (current.maxOfOrNull { it.sortOrder } ?: 0) + 1
        items.forEach { logItem ->
            val match = current.firstOrNull { it.name.equals(logItem.name, ignoreCase = true) }
            if (match != null) {
                dao.updateBeverageQty(match.id, roundLiters(logItem.qty))
            } else if (logItem.qty > 0.0) {
                dao.insertBeverage(
                    BeverageEntity(
                        stableKey = "restored_${System.currentTimeMillis()}_${nextOrder}",
                        name = logItem.name,
                        category = logItem.category,
                        qty = roundLiters(logItem.qty),
                        unit = "L",
                        sortOrder = nextOrder++,
                        isDefault = false
                    )
                )
            }
        }
    }

    suspend fun saveCurrentShift(
        date: String,
        staffName: String,
        shift: ShiftType,
        notes: String,
        beverages: List<BeverageEntity>
    ): SaveShiftResult {
        val activeItems = beverages.map {
            ProductionLogItem(name = it.name, category = it.category, qty = roundLiters(it.qty))
        }
        val total = roundLiters(activeItems.sumOf { it.qty })
        if (total <= 0.0) return SaveShiftResult.EmptyProduction

        val latest = dao.getLatestProductionLog()
        if (latest != null &&
            latest.date == date &&
            latest.shift == shift.apiValue &&
            roundLiters(latest.totalLiters) == total &&
            latest.staffName == staffName.trim()
        ) {
            return SaveShiftResult.DuplicateShift
        }

        dao.insertProductionLog(
            ProductionLogEntity(
                date = date,
                staffName = staffName.trim(),
                shift = shift.apiValue,
                totalLiters = total,
                notes = notes.trim(),
                itemsJson = ProductionLogEntity.encodeItems(activeItems)
            )
        )
        return SaveShiftResult.Saved(total)
    }

    suspend fun deleteLog(id: Long) = dao.deleteProductionLogById(id)

    suspend fun restoreLog(log: ProductionLogEntity) {
        dao.insertProductionLog(log.copy(id = 0L))
    }

    suspend fun clearAllLogs() = dao.clearAllProductionLogs()

    suspend fun setStaffName(name: String) = prefsRepo.setStaffName(name)
    suspend fun setShift(shift: ShiftType) = prefsRepo.setShift(shift)
    suspend fun setShiftNotes(notes: String) = prefsRepo.setShiftNotes(notes)
    suspend fun setLanguageMode(mode: LanguageMode) = prefsRepo.setLanguageMode(mode)
    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setSelectedDate(date: String) = prefsRepo.setSelectedDate(date)

    suspend fun performMidnightRolloverIfNeeded(
        nowDate: String = todayLocalIso()
    ): MidnightRolloverResult = rolloverMutex.withLock {
        val prefs = prefsRepo.getPreferencesOnce()
        val activeDate = prefs.activeWorkingDate

        if (activeDate.isBlank()) {
            prefsRepo.setActiveWorkingDate(nowDate)
            if (prefs.selectedDate.isBlank()) {
                prefsRepo.setSelectedDate(nowDate)
            }
            return@withLock MidnightRolloverResult.NoOp
        }

        if (activeDate < nowDate) {
            val recordDate = prefs.selectedDate.ifBlank { activeDate }
            val beverages = dao.getBeveragesOnce()
            val activeItems = beverages.map {
                ProductionLogItem(name = it.name, category = it.category, qty = roundLiters(it.qty))
            }
            val total = roundLiters(activeItems.sumOf { it.qty })
            var savedRecord = false

            if (total > 0.0) {
                val latest = dao.getLatestProductionLog()
                val alreadySaved = latest != null &&
                    latest.date == recordDate &&
                    latest.shift == prefs.shift.apiValue &&
                    roundLiters(latest.totalLiters) == total &&
                    latest.staffName == prefs.staffName.trim()

                if (!alreadySaved) {
                    dao.insertProductionLog(
                        ProductionLogEntity(
                            date = recordDate,
                            staffName = prefs.staffName.trim(),
                            shift = prefs.shift.apiValue,
                            totalLiters = total,
                            notes = prefs.shiftNotes.trim(),
                            itemsJson = ProductionLogEntity.encodeItems(activeItems)
                        )
                    )
                }
                savedRecord = true
                dao.resetAllQuantities()
                prefsRepo.setShiftNotes("")
            }

            prefsRepo.setActiveWorkingDate(nowDate)
            prefsRepo.setSelectedDate(nowDate)

            return@withLock MidnightRolloverResult.RolledOver(
                savedDate = recordDate,
                newDate = nowDate,
                savedLiters = total,
                hadItemsToSave = savedRecord
            )
        }

        MidnightRolloverResult.NoOp
    }

    private fun todayLocalIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun buildWhatsAppReport(
        date: String,
        staffName: String,
        shift: ShiftType,
        notes: String,
        items: List<ProductionLogItem>,
        languageMode: LanguageMode = LanguageMode.ENGLISH
    ): String {
        val active = items.filter { it.qty > 0.0 }
        val total = roundLiters(active.sumOf { it.qty })
        val staffDisplay = staffName.trim().ifEmpty { "—" }

        if (languageMode == LanguageMode.ARABIC) {
            val lines = if (active.isEmpty()) {
                "• لا يوجد إنتاج مسجل"
            } else {
                active.joinToString("\n") { "• ${it.name}: ${formatLiters(it.qty)} لتر" }
            }
            val noteSection = if (notes.trim().isNotEmpty()) {
                "\n📝 *ملاحظات:* ${notes.trim()}\n"
            } else ""
            return """
                |🌿 *Palm Metric – تقرير إنتاج المشروبات*
                |
                |📅 التاريخ: $date
                |👤 الموظف: $staffDisplay
                |🕐 الوردية: ${shift.labelAr}
                |
                |📦 *تفاصيل الإنتاج:*
                |$lines
                |$noteSection
                |✅ *الإجمالي: ${formatLiters(total)} لتر*
            """.trimMargin()
        }

        val lines = if (active.isEmpty()) {
            "• No production logged"
        } else {
            active.joinToString("\n") { "• ${it.name}: ${formatLiters(it.qty)} L" }
        }
        val noteSection = if (notes.trim().isNotEmpty()) {
            "\n📝 *Note:* ${notes.trim()}\n"
        } else {
            ""
        }
        return """
            |🌿 *Palm Metric – Beverage Production Report*
            |
            |📅 Date: $date
            |👤 Staff: $staffDisplay
            |🕐 Shift: ${shift.labelEn}
            |
            |📦 *Production Breakdown:*
            |$lines
            |$noteSection
            |✅ *Total: ${formatLiters(total)} Liters*
        """.trimMargin()
    }

    fun buildCsvExport(logs: List<ProductionLogEntity>): String {
        val header = "Date,Shift,Staff,Total_Liters,Notes,Items"
        val rows = logs.map { log ->
            val itemsStr = log.parsedItems()
                .filter { it.qty > 0 }
                .joinToString(" | ") { "${it.name}: ${formatLiters(it.qty)}L" }
                .replace("\"", "\"\"")
            val safeStaff = log.staffName.replace("\"", "\"\"")
            val safeNotes = log.notes.replace("\"", "\"\"")
            "\"${log.date}\",\"${log.shift}\",\"$safeStaff\",${formatLiters(log.totalLiters)},\"$safeNotes\",\"$itemsStr\""
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    companion object {
        fun defaultBeverages(): List<BeverageEntity> = listOf(
            BeverageEntity(
                stableKey = "coffee_hot",
                name = "Coffee of the Day (Hot)",
                category = BeverageCategory.HOT_COFFEE.name,
                qty = 0.0,
                sortOrder = 1,
                isDefault = true
            ),
            BeverageEntity(
                stableKey = "coffee_cold",
                name = "Coffee of the Day (Cold)",
                category = BeverageCategory.COLD_COFFEE.name,
                qty = 0.0,
                sortOrder = 2,
                isDefault = true
            ),
            BeverageEntity(
                stableKey = "spanish_milk",
                name = "Spanish Milk",
                category = BeverageCategory.SIGNATURE_MILK.name,
                qty = 0.0,
                sortOrder = 3,
                isDefault = true
            ),
            BeverageEntity(
                stableKey = "ice_tea",
                name = "Ice Tea",
                category = BeverageCategory.TEA_REFRESHER.name,
                qty = 0.0,
                sortOrder = 4,
                isDefault = true
            )
        )
    }
}

sealed interface SaveShiftResult {
    data class Saved(val totalLiters: Double) : SaveShiftResult
    data object EmptyProduction : SaveShiftResult
    data object DuplicateShift : SaveShiftResult
}

sealed interface MidnightRolloverResult {
    data object NoOp : MidnightRolloverResult
    data class RolledOver(
        val savedDate: String,
        val newDate: String,
        val savedLiters: Double,
        val hadItemsToSave: Boolean
    ) : MidnightRolloverResult
}
