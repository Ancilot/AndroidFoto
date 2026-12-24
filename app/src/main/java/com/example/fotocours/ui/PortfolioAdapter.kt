package com.example.fotocours.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.fotocours.R
import com.example.fotocours.model.PortfolioItem
import com.example.fotocours.network.ApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class PortfolioAdapter(
    private var items: List<PortfolioItem>,
    private val onClick: (PortfolioItem) -> Unit
) : RecyclerView.Adapter<PortfolioAdapter.PortfolioViewHolder>() {

    fun submitList(newItems: List<PortfolioItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PortfolioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_portfolio, parent, false)
        return PortfolioViewHolder(view)
    }

    override fun onBindViewHolder(holder: PortfolioViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: PortfolioViewHolder) {
        super.onViewRecycled(holder)
        holder.cancelLoads()
    }

    class PortfolioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvPortfolioTitle)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvPortfolioLocation)
        private val iv1: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto1)
        private val iv2: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto2)
        private val iv3: ImageView = itemView.findViewById(R.id.ivPortfolioPhoto3)

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private var jobs: MutableList<Job> = mutableListOf()

        fun cancelLoads() {
            jobs.forEach { it.cancel() }
            jobs.clear()
        }

        fun bind(item: PortfolioItem, onClick: (PortfolioItem) -> Unit) {
            cancelLoads()
            tvTitle.text = item.title
            tvLocation.text = "Локация: ${item.locationName}"

            val previews = listOf(iv1, iv2, iv3)
            previews.forEachIndexed { idx, imageView ->
                if (idx < item.photos.size) {
                    val photo = item.photos[idx]
                    imageView.visibility = View.VISIBLE
                    imageView.setImageBitmap(null)
                    imageView.setBackgroundColor(Color.parseColor("#2E2640"))

                    val fullUrl = buildPhotoUrl(photo.url)
                    if (fullUrl.isNotBlank()) {
                        val cached = bitmapCache[fullUrl]
                        if (cached != null) {
                            imageView.setImageBitmap(cached)
                        } else {
                            val job = scope.launch {
                                val bmp = downloadBitmap(fullUrl)
                                if (bmp != null) {
                                    bitmapCache[fullUrl] = bmp
                                    imageView.setImageBitmap(bmp)
                                }
                            }
                            jobs.add(job)
                        }
                    }
                } else {
                    imageView.visibility = View.GONE
                    imageView.setImageBitmap(null)
                }
            }

            itemView.setOnClickListener { onClick(item) }
        }

        private fun buildPhotoUrl(path: String): String {
            if (path.isBlank()) return ""
            if (path.startsWith("http://") || path.startsWith("https://")) return path
            val base = ApiClient.BASE_URL.removeSuffix("/")
            val cleanPath = if (path.startsWith("/")) path else "/$path"
            return "$base$cleanPath"
        }

        private suspend fun downloadBitmap(urlStr: String): Bitmap? = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    doInput = true
                }
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }

        companion object {
            private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
        }
    }
}