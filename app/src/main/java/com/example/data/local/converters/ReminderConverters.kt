package com.example.data.local.converters

import androidx.room.TypeConverter
import com.example.data.local.entity.ReminderFrequency
import com.example.data.local.entity.ReminderStatus
import com.example.data.local.entity.ReminderType

class ReminderConverters {

    @TypeConverter
    fun fromLeadDaysList(list: List<Int>?): String {
        return list?.joinToString(",") ?: "3,1,0"
    }

    @TypeConverter
    fun toLeadDaysList(data: String?): List<Int> {
        if (data.isNullOrBlank()) return listOf(3, 1, 0)
        return data.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .ifEmpty { listOf(3, 1, 0) }
    }

    @TypeConverter
    fun fromReminderType(type: ReminderType?): String {
        return type?.name ?: ReminderType.CUSTOM.name
    }

    @TypeConverter
    fun toReminderType(name: String?): ReminderType {
        return try {
            if (name != null) ReminderType.valueOf(name) else ReminderType.CUSTOM
        } catch (e: Exception) {
            ReminderType.CUSTOM
        }
    }

    @TypeConverter
    fun fromReminderFrequency(frequency: ReminderFrequency?): String {
        return frequency?.name ?: ReminderFrequency.MONTHLY.name
    }

    @TypeConverter
    fun toReminderFrequency(name: String?): ReminderFrequency {
        return try {
            if (name != null) ReminderFrequency.valueOf(name) else ReminderFrequency.MONTHLY
        } catch (e: Exception) {
            ReminderFrequency.MONTHLY
        }
    }

    @TypeConverter
    fun fromReminderStatus(status: ReminderStatus?): String {
        return status?.name ?: ReminderStatus.PENDING.name
    }

    @TypeConverter
    fun toReminderStatus(name: String?): ReminderStatus {
        return try {
            if (name != null) ReminderStatus.valueOf(name) else ReminderStatus.PENDING
        } catch (e: Exception) {
            ReminderStatus.PENDING
        }
    }
}
