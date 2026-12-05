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
import kotlinx.coroutines.flow.Flow

class ProductionRepository(
    private val dao: PalmMetricDao,
    private val prefsRepo: UserPreferencesRepository
) {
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
        targetLiters: Double,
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
                targetLiters = targetLiters,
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
    suspend fun setTargetLiters(target: Double) = prefsRepo.setTargetLiters(target)
    suspend fun setShiftNotes(notes: String) = prefsRepo.setShiftNotes(notes)
    suspend fun setLanguageMode(mode: LanguageMode) = prefsRepo.setLanguageMode(mode)
    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)

    fun buildWhatsAppReport(
        date: String,
        staffName: String,
        shift: ShiftType,
        targetLiters: Double,
        notes: String,
        items: List<ProductionLogItem>,
        languageMode: LanguageMode = LanguageMode.ENGLISH
    ): String {
        val active = items.filter { it.qty > 0.0 }
        val total = roundLiters(active.sumOf { it.qty })
        val attainment = if (targetLiters > 0) ((total / targetLiters) * 100).toInt() else 0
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
                |🎯 الهدف: ${formatLiters(targetLiters)} لتر ($attainment% متحقق)
                |
                |📦 *تفاصيل الإنتاج:*
                |$lines
                |$noteSection
                |✅ *الإجمالي: ${formatLiters(total)} لتر*
                |
                |_تم الإنشاء بواسطة تطبيق Palm Metric_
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
            |🎯 Target: ${formatLiters(targetLiters)} L ($attainment% achieved)
            |
            |📦 *Production Breakdown:*
            |$lines
            |$noteSection
            |✅ *Total: ${formatLiters(total)} Liters*
            |
            |_Generated by Palm Metric App_
        """.trimMargin()
    }

    fun buildCsvExport(logs: List<ProductionLogEntity>): String {
        val header = "Date,Shift,Staff,Total_Liters,Target_Liters,Notes,Items"
        val rows = logs.map { log ->
            val itemsStr = log.parsedItems()
                .filter { it.qty > 0 }
                .joinToString(" | ") { "${it.name}: ${formatLiters(it.qty)}L" }
                .replace("\"", "\"\"")
            val safeStaff = log.staffName.replace("\"", "\"\"")
            val safeNotes = log.notes.replace("\"", "\"\"")
            "\"${log.date}\",\"${log.shift}\",\"$safeStaff\",${formatLiters(log.totalLiters)},${formatLiters(log.targetLiters)},\"$safeNotes\",\"$itemsStr\""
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
