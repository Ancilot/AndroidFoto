package com.example.fotocours.ui

import com.example.fotocours.api.CancelBookingResponse
import com.example.fotocours.api.CreateBookingRequest
import com.example.fotocours.model.BookingHistoryItem
import com.example.fotocours.model.BookingServiceOption
import com.example.fotocours.model.PhotographerItem
import com.example.fotocours.model.PropItem
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

object BookingRepository {
    private val api get() = ApiClient.bookingApi

    @Volatile
    var photographers: List<PhotographerItem> = emptyList()
        private set

    @Volatile
    var props: List<PropItem> = emptyList()
        private set

    @Volatile
    var services: List<BookingServiceOption> = emptyList()
        private set

    private val historyItems = mutableListOf<BookingHistoryItem>()
    private val photographerOrders = mutableListOf<BookingHistoryItem>()

    suspend fun loadAvailablePhotographers(
        startIso: String,
        finishIso: String
    ): Result<List<PhotographerItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val list = api.getAvailablePhotographers(startIso, finishIso).map { dto ->
                PhotographerItem(
                    id = dto.idPhotog,
                    fio = dto.fio,
                    status = "Активен"
                )
            }
            photographers = list
            list
        }
    }

    suspend fun loadActiveProps(priceDate: String? = null): Result<List<PropItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val list = api.getActiveProps(priceDate)
                    .filter { !(it.status.orEmpty().equals("Архив", ignoreCase = true)) }
                    .map { dto ->
                        PropItem(
                            id = dto.idProps,
                            name = dto.nameProps,
                            description = dto.description.orEmpty(),
                            priceRub = dto.price ?: 0.0,
                            photoUrlOrPlaceholder = dto.foto,
                            status = dto.status ?: "Активен"
                        )
                    }
                props = list
                list
            }
        }

    suspend fun loadActiveServices(priceDate: String? = null): Result<List<BookingServiceOption>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val list = api.getActiveServices(priceDate)
                    .filter { !(it.status.orEmpty().equals("Архив", ignoreCase = true)) }
                    .map { dto ->
                        BookingServiceOption(
                            id = dto.idServices,
                            name = dto.nameServices,
                            priceRub = dto.price ?: 0.0
                        )
                    }
                services = list
                list
            }
        }

    suspend fun calculatePrice(
        locationId: Int,
        propsId: Int?,
        serviceIds: List<Int>,
        priceDate: String? = null
    ): Result<Double> = withContext(Dispatchers.IO) {
        runCatching {
            api.calculatePrice(
                locationId = locationId,
                propsId = propsId,
                serviceIds = serviceIds.ifEmpty { null },
                priceDate = priceDate
            ).price
        }
    }

    suspend fun refreshHistory(clientId: Int): Result<List<BookingHistoryItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mapped = api.getClientHistory(clientId).map { dto ->
                    val servicesParsed = dto.servicesList
                        .orEmpty()
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    BookingHistoryItem(
                        id = dto.idBooking ?: 0,
                        bookingDate = formatDate(dto.dateBooking),
                        dateTimeStart = formatDateTime(dto.dateTimeStart),
                        dateTimeFinish = formatDateTime(dto.dateTimeFinish),
                        status = dto.stateB ?: "Забронировано",
                        peopleCount = dto.numberPeople ?: 1,
                        finishPriceRub = dto.finishPrice ?: 0.0,
                        locationId = dto.idLocation ?: 0,
                        locationName = dto.nameLocation.orEmpty(),
                        propName = dto.nameProps,
                        photographerFio = dto.photographerFio.orEmpty(),
                        servicesList = servicesParsed
                    )
                }
                synchronized(historyItems) {
                    historyItems.clear()
                    historyItems.addAll(mapped)
                }
                mapped
            }
        }

    suspend fun refreshPhotographerOrders(
        photographerId: Int,
        dayRu: String? = null,
        includeCancelled: Boolean = true
    ): Result<List<BookingHistoryItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val mapped = api.getPhotographerBookings(
                photographerId = photographerId,
                dayRu = dayRu,
                includeCancelled = includeCancelled
            ).map { dto ->
                val servicesParsed = dto.servicesList
                    .orEmpty()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                BookingHistoryItem(
                    id = dto.idBooking ?: 0,
                    bookingDate = formatDate(dto.bookingDate),
                    dateTimeStart = formatDateTime(dto.dateTimeStart),
                    dateTimeFinish = formatDateTime(dto.dateTimeFinish),
                    status = dto.stateB ?: "Забронировано",
                    peopleCount = dto.numberPeople ?: 1,
                    finishPriceRub = dto.finishPrice ?: 0.0,
                    locationId = dto.idLocation ?: 0,
                    locationName = dto.nameLocation.orEmpty(),
                    propName = dto.nameProps,
                    photographerFio = "",
                    clientFio = dto.clientFio,
                    servicesList = servicesParsed
                )
            }
            synchronized(photographerOrders) {
                photographerOrders.clear()
                photographerOrders.addAll(mapped)
            }
            mapped
        }
    }

    suspend fun createBookingAndRefreshHistory(
        clientId: Int,
        photographerId: Int,
        locationId: Int,
        numberPeople: Int,
        dateTimeStartIso: String,
        dateTimeFinishIso: String,
        propsId: Int?,
        serviceIds: List<Int>,
        priceDateIso: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.createBooking(
                CreateBookingRequest(
                    clientId = clientId,
                    photographerId = photographerId,
                    locationId = locationId,
                    numberPeople = numberPeople,
                    dateTimeStart = dateTimeStartIso,
                    dateTimeFinish = dateTimeFinishIso,
                    propsId = propsId,
                    serviceIds = serviceIds,
                    priceDate = priceDateIso
                )
            )
            refreshHistory(clientId).getOrThrow()
            response.idBooking
        }
    }

    suspend fun cancelBookingOnServer(
        bookingId: Int,
        clientId: Int? = null
    ): Result<CancelBookingResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val res = api.cancelBooking(bookingId)
            if (res.cancelled) {
                if (clientId != null) {
                    refreshHistory(clientId)
                } else {
                    synchronized(historyItems) {
                        val idx = historyItems.indexOfFirst { it.id == bookingId }
                        if (idx != -1) {
                            historyItems[idx] = historyItems[idx].copy(status = "Отменено")
                        }
                    }
                }
                synchronized(photographerOrders) {
                    val idx = photographerOrders.indexOfFirst { it.id == bookingId }
                    if (idx != -1) {
                        photographerOrders[idx] = photographerOrders[idx].copy(status = "Отменено")
                    }
                }
            }
            res
        }
    }

    fun getHistory(): List<BookingHistoryItem> = synchronized(historyItems) { historyItems.toList() }

    fun getPhotographerOrders(photographerFio: String? = null): List<BookingHistoryItem> {
        val all = synchronized(photographerOrders) { photographerOrders.toList() }
        return if (photographerFio.isNullOrBlank()) {
            all
        } else {
            all.filter { it.photographerFio == photographerFio }
        }
    }

    private fun formatDate(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        }.getOrDefault(raw)
    }

    private fun formatDateTime(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            OffsetDateTime.parse(raw).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
        }.getOrDefault(raw)
    }
}