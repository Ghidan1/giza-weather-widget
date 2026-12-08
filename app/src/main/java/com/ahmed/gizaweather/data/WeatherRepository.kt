package com.ahmed.gizaweather.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS = "giza_weather"
private const val KEY_CACHED_JSON = "cached_json"
private const val KEY_FETCHED_AT = "fetched_at"
private const val KEY_CACHED_CITY = "cached_city"
private const val KEY_CITY_NAME = "city_name"
private const val KEY_CITY_LAT = "city_lat"
private const val KEY_CITY_LON = "city_lon"
private const val KEY_CITY_COUNTRY = "city_country"
private const val KEY_CITY_NAME_EN = "city_name_en"

private fun forecastUrl(city: City): String =
    "https://api.open-meteo.com/v1/forecast" +
        "?latitude=${city.lat}&longitude=${city.lon}" +
        "&current=temperature_2m,weather_code,wind_speed_10m" +
        "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
        "&timezone=auto"

/**
 * Fetches weather for the selected city from the free Open-Meteo API (no key)
 * and caches the last successful result on-device, so the widget and app keep
 * showing something useful when offline. The selected city is persisted too;
 * Giza stays the default.
 */
class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The city the user picked, or Giza by default. */
    fun currentCity(): City {
        if (!prefs.contains(KEY_CITY_LAT)) return GIZA_CITY
        return City(
            nameAr = prefs.getString(KEY_CITY_NAME, GIZA_CITY.nameAr) ?: GIZA_CITY.nameAr,
            lat = prefs.getFloat(KEY_CITY_LAT, GIZA_CITY.lat.toFloat()).toDouble(),
            lon = prefs.getFloat(KEY_CITY_LON, GIZA_CITY.lon.toFloat()).toDouble(),
            country = prefs.getString(KEY_CITY_COUNTRY, null),
            nameEn = prefs.getString(KEY_CITY_NAME_EN, "") ?: "",
        )
    }

    fun saveCity(city: City) {
        prefs.edit()
            .putString(KEY_CITY_NAME, city.nameAr)
            .putFloat(KEY_CITY_LAT, city.lat.toFloat())
            .putFloat(KEY_CITY_LON, city.lon.toFloat())
            .putString(KEY_CITY_COUNTRY, city.country)
            .putString(KEY_CITY_NAME_EN, city.nameEn)
            .apply()
    }

    /** Last cached snapshot, or null if nothing was ever fetched. */
    fun cached(): WeatherSnapshot? {
        val json = prefs.getString(KEY_CACHED_JSON, null) ?: return null
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        val cityName = prefs.getString(KEY_CACHED_CITY, null) ?: currentCity().nameAr
        return try {
            parse(JSONObject(json), cityName, fetchedAt)
        } catch (_: Exception) {
            null
        }
    }

    /** Network fetch for the selected city. Returns the fresh snapshot, or null on any failure. */
    suspend fun fetch(): WeatherSnapshot? = fetch(currentCity())

    /** Network fetch for a specific city. */
    suspend fun fetch(city: City): WeatherSnapshot? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(forecastUrl(city)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val fetchedAt = System.currentTimeMillis()
            val snapshot = parse(JSONObject(body), city.nameAr, fetchedAt)
            prefs.edit()
                .putString(KEY_CACHED_JSON, body)
                .putLong(KEY_FETCHED_AT, fetchedAt)
                .putString(KEY_CACHED_CITY, city.nameAr)
                .apply()
            snapshot
        } catch (_: Exception) {
            null
        }
    }

    /** City search: built-in Egyptian cities first, then the online geocoder. */
    suspend fun searchCities(query: String): List<City> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return egyptianCities
        val local = egyptianCities.filter {
            it.nameAr.contains(trimmed) || it.nameEn.contains(trimmed, ignoreCase = true)
        }
        val remote = searchCitiesOnline(trimmed)
        return (local + remote).distinctBy { "${it.lat},${it.lon}" }
    }

    private fun parse(json: JSONObject, cityName: String, fetchedAt: Long): WeatherSnapshot {
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        return WeatherSnapshot(
            cityName = cityName,
            temperature = current.getDouble("temperature_2m"),
            weatherCode = current.getInt("weather_code"),
            windSpeed = current.getDouble("wind_speed_10m"),
            high = daily.getJSONArray("temperature_2m_max").getDouble(0),
            low = daily.getJSONArray("temperature_2m_min").getDouble(0),
            rainChance = daily.optJSONArray("precipitation_probability_max")
                ?.optInt(0, 0) ?: 0,
            fetchedAt = fetchedAt,
        )
    }
}
