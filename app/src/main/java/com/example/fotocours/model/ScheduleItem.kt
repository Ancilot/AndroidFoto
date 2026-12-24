package com.example.fotocours.model

import java.io.Serializable

data class ScheduleItem(
    val id: Int,
    val photographerId: Int,
    val dayOfWeek: String,
    val startTime: String, // "HH:mm"
    val finishTime: String // "HH:mm"
) : Serializable