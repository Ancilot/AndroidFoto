package com.example.fotocours.ui

import com.example.fotocours.model.ScheduleItem

object ScheduleRepository {
    val daysOfWeek = listOf(
        "Понедельник",
        "Вторник",
        "Среда",
        "Четверг",
        "Пятница",
        "Суббота",
        "Воскресенье"
    )

    private val items = mutableListOf<ScheduleItem>()

    fun replaceAll(newItems: List<ScheduleItem>) {
        items.clear()
        items.addAll(newItems)
    }

    fun getAll(): List<ScheduleItem> {
        val order = daysOfWeek.withIndex().associate { it.value to it.index }
        return items.sortedWith(
            compareBy<ScheduleItem> { order[it.dayOfWeek] ?: Int.MAX_VALUE }
                .thenBy { it.startTime }
        )
    }

    fun getAvailableDays(): List<String> {
        val usedDays = items.map { it.dayOfWeek }.toSet()
        return daysOfWeek.filterNot { it in usedDays }
    }

    fun upsert(item: ScheduleItem) {
        val idx = items.indexOfFirst { it.id == item.id }
        if (idx != -1) {
            items[idx] = item
        } else {
            items.add(item)
        }
    }

    fun delete(id: Int) {
        items.removeAll { it.id == id }
    }

    fun isValidTimeRange(startTime: String, finishTime: String): Boolean {
        return startTime < finishTime
    }
}