package com.ahmed.gizaweather.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Giza, Egypt. */
const val GIZA_LAT = 30.0131
const val GIZA_LON = 31.2089

private const val API_URL =
    "https://api.open-meteo.com/v1/forecast" +
        "?latitude=$GIZA_LAT&longitude=$GIZA_LON" +
        "&current=temperature_2m,weather_code,wind_speed_10m" +
        "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
        "&timezone=Africa/Cairo"

private const val PREFS = "giza_weather"
private const val KEY_CACHED_JSON = "cached_json"
private const val KEY_FETCHED_AT = "fetched_at"

/**
 * Fetches Giza weather from the free Open-Meteo API (no key) and caches the
 * last successful result on-device, so the widget and app keep showing
 * something useful when offline.
 */
class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Last cached snapshot, or null if nothing was ever fetched. */
    fun cached(): WeatherSnapshot? {
        val json = prefs.getString(KEY_CACHED_JSON, null) ?: return null
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        return try {
            parse(JSONObject(json), fetchedAt)
        } catch (_: Exception) {
            null
        }
    }

    /** Network fetch. Returns the fresh snapshot, or null on any failure. */
    suspend fun fetch(): WeatherSnapshot? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                requestMethod = "GET"
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val fetchedAt = System.currentTimeMillis()
            val snapshot = parse(JSONObject(body), fetchedAt)
            prefs.edit()
                .putString(KEY_CACHED_JSON, body)
                .putLong(KEY_FETCHED_AT, fetchedAt)
                .apply()
            snapshot
        } catch (_: Exception) {
            null
        }
    }

    private fun parse(json: JSONObject, fetchedAt: Long): WeatherSnapshot {
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        return WeatherSnapshot(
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
