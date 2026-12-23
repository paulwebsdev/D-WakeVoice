package com.paulwebsdev.wakevoice

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/** Manual-city weather briefing. Network access is optional and never participates in alarm scheduling. */
object WeatherAssistant {
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun fetch(city: String, callback: (Result<String>) -> Unit) {
        val cleaned = city.trim()
        if (cleaned.isBlank()) {
            callback(Result.failure(IllegalArgumentException("Enter a city first.")))
            return
        }
        executor.execute {
            val result = runCatching {
                val encoded = URLEncoder.encode(cleaned, "UTF-8")
                val geo = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                val places = geo.optJSONArray("results") ?: throw IllegalStateException("I couldn't find that city.")
                if (places.length() == 0) throw IllegalStateException("I couldn't find that city.")
                val place = places.getJSONObject(0)
                val latitude = place.getDouble("latitude")
                val longitude = place.getDouble("longitude")
                val displayName = place.optString("name", cleaned)
                val country = place.optString("country", "")
                val forecast = getJson("https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
                val current = forecast.getJSONObject("current")
                val temperature = current.optDouble("temperature_2m")
                val feelsLike = current.optDouble("apparent_temperature")
                val humidity = current.optInt("relative_humidity_2m")
                val wind = current.optDouble("wind_speed_10m")
                val code = current.optInt("weather_code")
                val condition = conditionFor(code)
                "Weather in $displayName${if (country.isNotBlank()) ", $country" else ""}: $condition. " +
                    "Temperature ${temperature.toInt()} degrees Celsius, feels like ${feelsLike.toInt()}. " +
                    "Humidity $humidity percent, wind ${wind.toInt()} kilometres per hour."
            }
            main.post { callback(result) }
        }
    }

    private fun getJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "WakeVoice-Android/0.1")
        return try {
            if (connection.responseCode !in 200..299) throw IllegalStateException("Weather service is unavailable.")
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun conditionFor(code: Int): String = when (code) {
        0 -> "clear sky"
        1, 2 -> "mainly clear with some clouds"
        3 -> "cloudy"
        45, 48 -> "foggy"
        51, 53, 55, 56, 57 -> "drizzle"
        61, 63, 65, 66, 67 -> "rain"
        71, 73, 75, 77 -> "snow"
        80, 81, 82 -> "rain showers"
        85, 86 -> "snow showers"
        95, 96, 99 -> "thunderstorms"
        else -> "conditions unavailable"
    }
}
