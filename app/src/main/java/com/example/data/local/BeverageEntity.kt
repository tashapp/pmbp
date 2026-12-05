package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "beverages")
data class BeverageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val stableKey: String,
    val name: String,
    val category: String,
    val qty: Double = 0.0,
    val unit: String = "L",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false
)
