package com.example.fotocours.ui

import com.example.fotocours.model.ScheduleItem

object ScheduleRepository {
    private var nextId = 10

    val daysOfWeek = listOf(
        "Понедельник",
        "Вторник",
        "Среда",
        "Четверг",
        "Пятница",
        "Суббота",
        "Воскресенье"
    )

    private val items = mutableListOf(
        ScheduleItem(1, "Понедельник", "10:00", "18:00"),
        ScheduleItem(2, "Среда", "12:00", "20:00"),
        ScheduleItem(3, "Пятница", "11:00", "19:00")
    )

    fun getAll(): List<ScheduleItem> {
        val order = daysOfWeek.withIndex().associate { it.value to it.index }
        return items.sortedWith(
            compareBy<ScheduleItem> { order[it.dayOfWeek] ?: Int.MAX_VALUE }
                .thenBy { it.startTime }
        )
    }

    fun add(dayOfWeek: String, startTime: String, finishTime: String): ScheduleItem {
        val created = ScheduleItem(
            id = nextId++,
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            finishTime = finishTime
        )
        items.add(created)
        return created
    }
    fun getAvailableDays(): List<String> {
        val usedDays = items.map { it.dayOfWeek }.toSet()
        return daysOfWeek.filterNot { it in usedDays }
    }

    fun updateTime(id: Int, startTime: String, finishTime: String) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx != -1) {
            items[idx] = items[idx].copy(startTime = startTime, finishTime = finishTime)
        }
    }

    fun delete(id: Int) {
        items.removeAll { it.id == id }
    }

    fun isValidTimeRange(startTime: String, finishTime: String): Boolean {
        return startTime < finishTime
    }
}