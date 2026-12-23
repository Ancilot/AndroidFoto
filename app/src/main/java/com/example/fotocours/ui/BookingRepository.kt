package com.example.fotocours.ui

import com.example.fotocours.model.BookingHistoryItem
import com.example.fotocours.model.BookingServiceOption
import com.example.fotocours.model.PhotographerItem
import com.example.fotocours.model.PropItem

object BookingRepository {
    data class Slot(val startEpochMs: Long, val finishEpochMs: Long)

    val photographers = listOf(
        PhotographerItem(1, "Соколова Анна Сергеевна"),
        PhotographerItem(2, "Морозов Артём Викторович"),
        PhotographerItem(3, "Волкова Елена Дмитриевна")
    )

    val props = listOf(
        PropItem(1, "Винтажный стул", "Деревянный стул для портретных и editorial-съёмок.", 700.0, "chair"),
        PropItem(2, "Дым-машина", "Компактный генератор дыма для световых лучей.", 1200.0, null),
        PropItem(3, "Зеркальный куб", "Реквизит для предметной съёмки и отражений.", 950.0, "cube")
    )

    val services = listOf(
        BookingServiceOption(1, "Ассистент на площадке", 1500.0),
        BookingServiceOption(2, "Ретушь 10 фото", 2500.0),
        BookingServiceOption(3, "Дополнительный свет", 1000.0)
    )

    private val busyByLocation = mutableMapOf<Int, MutableList<Slot>>()
    private val busyByPhotographer = mutableMapOf<Int, MutableList<Slot>>()

    fun hasConflict(
        locationId: Int,
        photographerId: Int,
        startMs: Long,
        finishMs: Long
    ): String? {
        if (finishMs <= startMs) return "Время окончания должно быть позже времени начала"

        val locBusy = busyByLocation[locationId].orEmpty()
        if (locBusy.any { startMs < it.finishEpochMs && finishMs > it.startEpochMs }) {
            return "Локация уже занята на выбранный интервал"
        }

        val phBusy = busyByPhotographer[photographerId].orEmpty()
        if (phBusy.any { startMs < it.finishEpochMs && finishMs > it.startEpochMs }) {
            return "Фотограф уже занят на выбранный интервал"
        }

        return null
    }

    fun reserveMock(locationId: Int, photographerId: Int, startMs: Long, finishMs: Long) {
        val slot = Slot(startMs, finishMs)
        busyByLocation.getOrPut(locationId) { mutableListOf() }.add(slot)
        busyByPhotographer.getOrPut(photographerId) { mutableListOf() }.add(slot)
    }
    private var nextBookingId = 100

    private val historyItems = mutableListOf(
        BookingHistoryItem(
            id = 1,
            bookingDate = "20.12.2026",
            dateTimeStart = "21.12.2026 11:00",
            dateTimeFinish = "21.12.2026 13:00",
            status = "Выполнено",
            peopleCount = 2,
            finishPriceRub = 5200.0,
            locationId = 1,
            locationName = "Циклорама White",
            propName = "Винтажный стул",
            photographerFio = "Соколова Анна Сергеевна",
            servicesList = listOf("Ретушь 10 фото")
        ),
        BookingHistoryItem(
            id = 2,
            bookingDate = "23.12.2026",
            dateTimeStart = "26.12.2026 15:00",
            dateTimeFinish = "26.12.2026 17:00",
            status = "Забронировано",
            peopleCount = 4,
            finishPriceRub = 5400.0,
            locationId = 3,
            locationName = "Neon Portrait",
            propName = null,
            photographerFio = "Морозов Артём Викторович",
            servicesList = listOf("Дополнительный свет")
        )
    )

    fun getHistory(): List<BookingHistoryItem> = historyItems.toList()
    fun getPhotographerOrders(photographerFio: String? = null): List<BookingHistoryItem> {
        val all = historyItems.toList()
        return if (photographerFio.isNullOrBlank()) {
            all
        } else {
            all.filter { it.photographerFio == photographerFio }
        }
    }
    fun addBookingToHistory(
        bookingDate: String,
        dateTimeStart: String,
        dateTimeFinish: String,
        peopleCount: Int,
        finishPriceRub: Double,
        locationId: Int,
        locationName: String,
        propName: String?,
        photographerFio: String,
        servicesList: List<String>
    ): BookingHistoryItem {
        val created = BookingHistoryItem(
            id = nextBookingId++,
            bookingDate = bookingDate,
            dateTimeStart = dateTimeStart,
            dateTimeFinish = dateTimeFinish,
            status = "Забронировано",
            peopleCount = peopleCount,
            finishPriceRub = finishPriceRub,
            locationId = locationId,
            locationName = locationName,
            propName = propName,
            photographerFio = photographerFio,
            servicesList = servicesList
        )
        historyItems.add(0, created)
        return created
    }

    fun cancelBooking(bookingId: Int): Boolean {
        val idx = historyItems.indexOfFirst { it.id == bookingId }
        if (idx == -1) return false
        val current = historyItems[idx]
        if (current.status == "Выполнено" || current.status == "Отменено") return false
        historyItems[idx] = current.copy(status = "Отменено")
        return true
    }
}