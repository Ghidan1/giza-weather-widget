package com.ahmed.gizaweather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A city the user can pick for the weather. */
data class City(
    /** Arabic display name. */
    val nameAr: String,
    val lat: Double,
    val lon: Double,
    val country: String? = null,
    /** English name, used for search matching. */
    val nameEn: String = nameAr,
)

/** Giza — the default city. */
val GIZA_CITY = City("الجيزة", 30.0131, 31.2089, "مصر", "Giza")

/** Built-in list of Egyptian cities, so picking one works even offline. */
val egyptianCities = listOf(
    City("القاهرة", 30.0444, 31.2357, "مصر", "Cairo"),
    GIZA_CITY,
    City("الإسكندرية", 31.2001, 29.9187, "مصر", "Alexandria"),
    City("الأقصر", 25.6872, 32.6396, "مصر", "Luxor"),
    City("أسوان", 24.0889, 32.8998, "مصر", "Aswan"),
    City("شرم الشيخ", 27.9158, 34.3300, "مصر", "Sharm El Sheikh"),
    City("الغردقة", 27.2579, 33.8116, "مصر", "Hurghada"),
    City("بورسعيد", 31.2653, 32.3019, "مصر", "Port Said"),
    City("السويس", 29.9668, 32.5498, "مصر", "Suez"),
    City("المنصورة", 31.0409, 31.3785, "مصر", "Mansoura"),
    City("طنطا", 30.7865, 31.0004, "مصر", "Tanta"),
    City("الزقازيق", 30.5877, 31.5020, "مصر", "Zagazig"),
    City("الإسماعيلية", 30.5965, 32.2715, "مصر", "Ismailia"),
    City("الفيوم", 29.3084, 30.8428, "مصر", "Fayoum"),
    City("المنيا", 28.1099, 30.7503, "مصر", "Minya"),
    City("أسيوط", 27.1809, 31.1837, "مصر", "Assiut"),
    City("سوهاج", 26.5560, 31.6948, "مصر", "Sohag"),
    City("قنا", 26.1551, 32.7160, "مصر", "Qena"),
    City("بني سويف", 29.0661, 31.0994, "مصر", "Beni Suef"),
    City("دمياط", 31.4175, 31.8144, "مصر", "Damietta"),
)

private const val GEOCODING_URL =
    "https://geocoding-api.open-meteo.com/v1/search" +
        "?count=8&language=ar&format=json&name="

/**
 * Searches any city worldwide through the free Open-Meteo Geocoding API
 * (no key). Returns an empty list on any failure.
 */
suspend fun searchCitiesOnline(query: String): List<City> = withContext(Dispatchers.IO) {
    try {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val conn = (URL(GEOCODING_URL + encoded).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
        }
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext emptyList()
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
        List(results.length()) { i ->
            val item = results.getJSONObject(i)
            City(
                nameAr = item.getString("name"),
                lat = item.getDouble("latitude"),
                lon = item.getDouble("longitude"),
                country = item.optString("country", "").takeIf { it.isNotEmpty() },
                nameEn = item.getString("name"),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
