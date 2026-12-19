package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    @Json(name = "current") val current: CurrentWeatherDto? = null,
    @Json(name = "daily") val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature: Double = 0.0,
    @Json(name = "apparent_temperature") val feelsLike: Double = 0.0,
    @Json(name = "relative_humidity_2m") val humidity: Int = 0,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "wind_speed_10m") val windSpeed: Double = 0.0,
    @Json(name = "is_day") val isDay: Int = 1
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    @Json(name = "temperature_2m_max") val maxTemps: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val minTemps: List<Double> = emptyList()
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min",
        @Query("temperature_unit") temperatureUnit: String = "fahrenheit",
        @Query("wind_speed_unit") windSpeedUnit: String = "mph",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 1
    ): OpenMeteoResponse
}

data class WeatherSnapshot(
    val cityName: String,
    val temperature: Int,
    val feelsLike: Int,
    val high: Int,
    val low: Int,
    val humidity: Int,
    val windSpeed: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val isCelsius: Boolean,
    val updatedAtMillis: Long
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val snapshot: WeatherSnapshot) : WeatherUiState
    data class Error(val message: String, val lastSnapshot: WeatherSnapshot? = null) : WeatherUiState
}

object WeatherRepository {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: OpenMeteoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoApi::class.java)
    }

    suspend fun fetchWeather(
        cityName: String,
        latitude: Double,
        longitude: Double,
        useCelsius: Boolean
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getForecast(
                latitude = latitude,
                longitude = longitude,
                temperatureUnit = if (useCelsius) "celsius" else "fahrenheit",
                windSpeedUnit = if (useCelsius) "kmh" else "mph"
            )
            val current = response.current ?: error("Missing current weather data")
            val high = response.daily?.maxTemps?.firstOrNull() ?: current.temperature
            val low = response.daily?.minTemps?.firstOrNull() ?: current.temperature
            WeatherSnapshot(
                cityName = cityName,
                temperature = Math.round(current.temperature).toInt(),
                feelsLike = Math.round(current.feelsLike).toInt(),
                high = Math.round(high).toInt(),
                low = Math.round(low).toInt(),
                humidity = current.humidity,
                windSpeed = Math.round(current.windSpeed).toInt(),
                weatherCode = current.weatherCode,
                conditionLabel = describeWmoCode(current.weatherCode),
                isDay = current.isDay == 1,
                isCelsius = useCelsius,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownLocation(context: Context): Location? {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            }.maxByOrNull { it.time }
        }.getOrNull()
    }

    fun describeWmoCode(code: Int): String {
        return when (code) {
            0 -> "Clear sky"
            1 -> "Mostly clear"
            2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Light drizzle"
            56, 57 -> "Freezing drizzle"
            61 -> "Light rain"
            63 -> "Moderate rain"
            65 -> "Heavy rain"
            66, 67 -> "Freezing rain"
            71, 73, 75, 77 -> "Snowfall"
            80, 81, 82 -> "Rain showers"
            85, 86 -> "Snow showers"
            95 -> "Thunderstorm"
            96, 99 -> "Severe storm"
            else -> "Clear"
        }
    }
}
