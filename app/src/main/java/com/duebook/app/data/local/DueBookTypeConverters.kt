package com.duebook.app.data.local

import androidx.room.TypeConverter
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode

class DueBookTypeConverters {

    @TypeConverter
    fun fromLedgerCategory(value: LedgerCategory): String = value.name

    @TypeConverter
    fun toLedgerCategory(raw: String?): LedgerCategory = LedgerCategory.fromRaw(raw)

    @TypeConverter
    fun fromEntryType(value: EntryType): String = value.name

    @TypeConverter
    fun toEntryType(raw: String?): EntryType = EntryType.fromRaw(raw)

    @TypeConverter
    fun fromThemeMode(value: ThemeMode): String = value.name

    @TypeConverter
    fun toThemeMode(raw: String?): ThemeMode = ThemeMode.fromRaw(raw)

    @TypeConverter
    fun fromSortOrder(value: SortOrder): String = value.name

    @TypeConverter
    fun toSortOrder(raw: String?): SortOrder = SortOrder.fromRaw(raw)
}
