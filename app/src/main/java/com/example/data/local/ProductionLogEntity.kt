package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ProductionLogItem
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "production_logs")
data class ProductionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val staffName: String,
    val shift: String,
    val totalLiters: Double,
    val targetLiters: Double,
    val notes: String = "",
    val itemsJson: String,
    val savedAtMillis: Long = System.currentTimeMillis()
) {
    fun parsedItems(): List<ProductionLogItem> {
        return try {
            val array = JSONArray(itemsJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ProductionLogItem(
                            name = obj.optString("name"),
                            category = obj.optString("category", "CUSTOM"),
                            qty = obj.optDouble("qty", 0.0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        fun encodeItems(items: List<ProductionLogItem>): String {
            val array = JSONArray()
            items.forEach { item ->
                val obj = JSONObject().apply {
                    put("name", item.name)
                    put("category", item.category)
                    put("qty", item.qty)
                }
                array.put(obj)
            }
            return array.toString()
        }
    }
}
