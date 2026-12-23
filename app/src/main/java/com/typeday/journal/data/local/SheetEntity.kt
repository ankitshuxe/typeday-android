package com.typeday.journal.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class PaperTheme {
    DAY,
    NIGHT
}

enum class CapsuleSkin {
    CREAM_CERAMIC,
    MATTE_OLIVE
}

@Entity(tableName = "sheets")
data class SheetEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val archivedToFolder: Boolean = false,
    val themeMode: String = PaperTheme.DAY.name
)
