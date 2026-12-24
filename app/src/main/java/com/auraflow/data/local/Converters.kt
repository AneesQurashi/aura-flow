package com.auraflow.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AuraConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromSubtasks(value: List<Subtask>): String = gson.toJson(value)

    @TypeConverter
    fun toSubtasks(value: String): List<Subtask> {
        val type = object : TypeToken<List<Subtask>>() {}.type
        return runCatching { gson.fromJson<List<Subtask>>(value, type) ?: emptyList() }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromTags(value: List<String>): String = gson.toJson(value)

    @TypeConverter
    fun toTags(value: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return runCatching { gson.fromJson<List<String>>(value, type) ?: emptyList() }.getOrDefault(emptyList())
    }
}
