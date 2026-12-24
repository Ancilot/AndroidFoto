package com.example.fotocours.ui

import com.example.fotocours.api.PortfolioCatalogDto
import com.example.fotocours.api.PortfolioRequestDto
import com.example.fotocours.api.PortfolioTopicDto
import com.example.fotocours.model.PortfolioItem
import com.example.fotocours.model.PortfolioPhoto
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

object PortfolioRepository {

    data class LocationOption(
        val id: Int,
        val name: String
    )

    private var items: MutableList<PortfolioItem> = mutableListOf()
    private var topics: List<PortfolioTopicDto> = emptyList()
    private var locations: List<LocationOption> = emptyList()

    fun getAll(): List<PortfolioItem> = items.toList()

    fun getById(id: Int): PortfolioItem? = items.firstOrNull { it.id == id }

    fun getLocations(): List<LocationOption> = locations

    fun getTopics(): List<PortfolioTopicDto> = topics

    fun getFilterThemeNames(): List<String> =
        listOf("Все", "Без тематики") + topics.mapNotNull { it.topic }.distinct()

    fun getSelectableTopics(): List<PortfolioTopicDto> =
        topics.filter { it.idTopic != null && !it.topic.isNullOrBlank() }

    fun clearCache() {
        items.clear()
        topics = emptyList()
        locations = emptyList()
    }

    suspend fun loadFromServer(
        photographerId: Int? = null,
        locationId: Int? = null
    ): Result<List<PortfolioItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.portfolioApi.getCatalog(
                photographerId = photographerId,
                locationId = locationId
            )
            if (!response.isSuccessful) {
                error("Ошибка загрузки портфолио: ${response.code()}")
            }
            val mapped = response.body().orEmpty().map { it.toModel() }
            if (photographerId == null && locationId == null) {
                items = mapped.toMutableList()
            } else {
                // Обновляем кэш только для загруженного подмножества, сохраняя актуальность по id
                val byId = items.associateBy { it.id }.toMutableMap()
                mapped.forEach { byId[it.id] = it }
                if (photographerId != null) {
                    val loadedIds = mapped.map { it.id }.toSet()
                    items.removeAll { it.photographerId == photographerId && it.id !in loadedIds }
                }
                mapped.forEach { item ->
                    val idx = items.indexOfFirst { it.id == item.id }
                    if (idx >= 0) items[idx] = item else items.add(item)
                }
            }
            mapped
        }
    }

    suspend fun loadLocationsFromServer(): Result<List<LocationOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.locationApi.getCatalog()
            if (!response.isSuccessful) {
                error("Ошибка загрузки локаций: ${response.code()}")
            }
            val loaded = response.body().orEmpty()
                .mapNotNull { dto ->
                    val id = dto.idLocation ?: return@mapNotNull null
                    val name = dto.nameLocation?.takeIf { it.isNotBlank() } ?: "Локация #$id"
                    LocationOption(id = id, name = name)
                }
                .distinctBy { it.id }
            locations = loaded
            loaded
        }
    }

    suspend fun loadTopicsFromServer(): Result<List<PortfolioTopicDto>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.portfolioApi.getTopics()
            if (!response.isSuccessful) {
                error("Ошибка загрузки тематик: ${response.code()}")
            }
            val loaded = response.body().orEmpty()
            topics = loaded
            loaded
        }
    }

    suspend fun createPortfolio(
        title: String,
        locationId: Int,
        photographerId: Int,
        description: String
    ): Result<PortfolioItem> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.portfolioApi.createPortfolio(
                PortfolioRequestDto(
                    locationPort = locationId,
                    photographer = photographerId,
                    namePortfolio = title,
                    description = description
                )
            )
            if (!response.isSuccessful) {
                error("Ошибка создания портфолио: ${response.code()}")
            }
            val createdDto = response.body() ?: error("Пустой ответ сервера")
            val locName = locations.firstOrNull { it.id == locationId }?.name ?: "Локация #$locationId"
            val item = PortfolioItem(
                id = createdDto.idPortfolio ?: 0,
                title = createdDto.namePortfolio ?: title,
                locationId = createdDto.locationPort ?: locationId,
                locationName = locName,
                photographerId = createdDto.photographer ?: photographerId,
                description = createdDto.description ?: description,
                photos = emptyList()
            )
            items.removeAll { it.id == item.id }
            items.add(0, item)
            item
        }
    }

    suspend fun updatePortfolio(
        id: Int,
        title: String,
        locationId: Int,
        photographerId: Int,
        description: String
    ): Result<PortfolioItem> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.portfolioApi.updatePortfolio(
                id = id,
                body = PortfolioRequestDto(
                    idPortfolio = id,
                    locationPort = locationId,
                    photographer = photographerId,
                    namePortfolio = title,
                    description = description
                )
            )
            if (!response.isSuccessful) {
                error("Ошибка обновления портфолио: ${response.code()}")
            }
            val updatedDto = response.body()
            val existing = getById(id)
            val locName = locations.firstOrNull { it.id == locationId }?.name
                ?: existing?.locationName
                ?: "Локация #$locationId"
            val updated = PortfolioItem(
                id = id,
                title = updatedDto?.namePortfolio ?: title,
                locationId = updatedDto?.locationPort ?: locationId,
                locationName = locName,
                photographerId = updatedDto?.photographer ?: photographerId,
                description = updatedDto?.description ?: description,
                photos = existing?.photos.orEmpty()
            )
            val idx = items.indexOfFirst { it.id == id }
            if (idx >= 0) items[idx] = updated else items.add(0, updated)
            updated
        }
    }

    suspend fun deletePortfolio(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val response = ApiClient.portfolioApi.deletePortfolio(id)
            if (!response.isSuccessful) {
                error("Ошибка удаления портфолио: ${response.code()}")
            }
            items.removeAll { it.id == id }
            Unit
        }
    }

    suspend fun uploadPhoto(
        portfolioId: Int,
        file: File,
        mimeType: String,
        topicId: Int?
    ): Result<PortfolioPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val portfolioPart = portfolioId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
            val topicPart = topicId?.toString()?.toRequestBody("text/plain".toMediaTypeOrNull())
            val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val filePart = MultipartBody.Part.createFormData("file", file.name, requestFile)

            val response = ApiClient.portfolioApi.uploadPhoto(
                portfolioId = portfolioPart,
                topicId = topicPart,
                file = filePart
            )
            if (!response.isSuccessful) {
                error("Ошибка загрузки фото: ${response.code()}")
            }
            val dto = response.body() ?: error("Пустой ответ сервера")
            val topicName = topics.firstOrNull { it.idTopic == dto.topic }?.topic
            val photo = PortfolioPhoto(
                id = dto.idFoto ?: 0,
                title = file.name,
                url = dto.foto.orEmpty(),
                topicId = dto.topic,
                theme = topicName
            )
            val idx = items.indexOfFirst { it.id == portfolioId }
            if (idx >= 0) {
                val old = items[idx]
                items[idx] = old.copy(photos = old.photos + photo)
            }
            photo
        }
    }

    suspend fun deletePhotos(portfolioId: Int, photoIds: Set<Int>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            for (photoId in photoIds) {
                val response = ApiClient.portfolioApi.deletePhoto(photoId)
                if (!response.isSuccessful) {
                    error("Ошибка удаления фото #$photoId: ${response.code()}")
                }
            }
            val idx = items.indexOfFirst { it.id == portfolioId }
            if (idx >= 0) {
                val old = items[idx]
                items[idx] = old.copy(photos = old.photos.filterNot { it.id in photoIds })
            }
        }
    }

    private fun PortfolioCatalogDto.toModel(): PortfolioItem {
        val pid = idPortfolio ?: 0
        val locId = locationPort ?: 0
        val mappedPhotos = photos.orEmpty().mapIndexed { idx, p ->
            val rawUrl = p.foto.orEmpty()
            val fileName = rawUrl.substringAfterLast('/').ifBlank { "Фото ${idx + 1}" }
            PortfolioPhoto(
                id = p.idFoto ?: -(idx + 1),
                title = fileName,
                url = rawUrl,
                topicId = p.topicId,
                theme = p.topicName
            )
        }
        return PortfolioItem(
            id = pid,
            title = namePortfolio.orEmpty(),
            locationId = locId,
            locationName = locationName?.takeIf { it.isNotBlank() } ?: "Локация #$locId",
            photographerId = photographer,
            description = description.orEmpty(),
            photos = mappedPhotos
        )
    }
}