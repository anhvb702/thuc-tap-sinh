package com.loitu.yourrefri.feature.home.data

import com.loitu.yourrefri.core.network.DefaultHttpJsonClient
import com.loitu.yourrefri.core.network.HttpJsonClient
import com.loitu.yourrefri.feature.home.domain.model.HomeWeather
import com.loitu.yourrefri.feature.home.domain.model.WeatherCity
import com.loitu.yourrefri.feature.home.domain.model.mapWmoWeatherCodeToVi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

interface HomeWeatherRepository {
    suspend fun fetchCurrent(city: WeatherCity): HomeWeather?
}

class OpenMeteoWeatherRepository(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val httpClient: HttpJsonClient = DefaultHttpJsonClient(
        connectTimeoutMs = 6_000,
        readTimeoutMs = 6_000,
        ioDispatcher = ioDispatcher,
    ),
) : HomeWeatherRepository {
    override suspend fun fetchCurrent(city: WeatherCity): HomeWeather? = withContext(ioDispatcher) {
        runCatching {
            val raw = httpClient.get(
                "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                    "&current=temperature_2m,weather_code&timezone=auto",
            )
            val current = JSONObject(raw).getJSONObject("current")
            HomeWeather(
                city = city,
                temperatureC = current.getDouble("temperature_2m").roundToInt(),
                conditionVi = mapWmoWeatherCodeToVi(current.getInt("weather_code")),
            )
        }.getOrNull()
    }
}
