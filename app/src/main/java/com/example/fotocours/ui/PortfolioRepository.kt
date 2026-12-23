package com.example.fotocours.ui

import com.example.fotocours.model.PortfolioItem
import com.example.fotocours.model.PortfolioPhoto

object PortfolioRepository {
    private var nextPortfolioId = 100
    private var nextPhotoId = 1000

    val locations = listOf(
        "Циклорама White",
        "Loft Brick",
        "Neon Portrait",
        "Editorial Room"
    )

    val themes = listOf(
        "Все",
        "Без тематики",
        "Минимализм",
        "Лофт",
        "Портрет",
        "Фэшн"
    )

    val selectableThemes = listOf(
        "Минимализм",
        "Лофт",
        "Портрет",
        "Фэшн"
    )

    private val items = mutableListOf(
        PortfolioItem(
            id = 1,
            title = "Весенний лукбук",
            locationName = "Циклорама White",
            description = "Лёгкий дневной свет и чистые линии.",
            photos = listOf(
                PortfolioPhoto(101, "Кадр 1", "Минимализм"),
                PortfolioPhoto(102, "Кадр 2", "Фэшн"),
                PortfolioPhoto(103, "Кадр 3", null),
                PortfolioPhoto(104, "Кадр 4", "Минимализм")
            )
        ),
        PortfolioItem(
            id = 2,
            title = "Ночной неон",
            locationName = "Neon Portrait",
            description = "Контрастные портреты с цветными источниками.",
            photos = listOf(
                PortfolioPhoto(201, "Неон 1", "Портрет"),
                PortfolioPhoto(202, "Неон 2", "Портрет")
            )
        )
    )

    fun getAll(): List<PortfolioItem> = items.toList()

    fun getById(id: Int): PortfolioItem? = items.firstOrNull { it.id == id }

    fun addPortfolio(title: String, locationName: String, description: String): PortfolioItem {
        val created = PortfolioItem(
            id = nextPortfolioId++,
            title = title,
            locationName = locationName,
            description = description,
            photos = emptyList()
        )
        items.add(0, created)
        return created
    }

    fun updatePortfolio(id: Int, title: String, locationName: String, description: String) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx != -1) {
            val old = items[idx]
            items[idx] = old.copy(title = title, locationName = locationName, description = description)
        }
    }

    fun deletePortfolio(id: Int) {
        items.removeAll { it.id == id }
    }

    fun addPhotos(portfolioId: Int, titles: List<String>, theme: String?) {
        val idx = items.indexOfFirst { it.id == portfolioId }
        if (idx != -1) {
            val old = items[idx]
            val newPhotos = titles.map { title ->
                PortfolioPhoto(id = nextPhotoId++, title = title, theme = theme)
            }
            items[idx] = old.copy(photos = old.photos + newPhotos)
        }
    }

    fun removePhotos(portfolioId: Int, photoIds: Set<Int>) {
        val idx = items.indexOfFirst { it.id == portfolioId }
        if (idx != -1) {
            val old = items[idx]
            items[idx] = old.copy(photos = old.photos.filterNot { it.id in photoIds })
        }
    }
}