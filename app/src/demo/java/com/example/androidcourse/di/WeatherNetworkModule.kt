package com.example.androidcourse.di

import com.example.androidcourse.data.CurrentWeatherDto
import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.data.TestModeController
import com.example.androidcourse.data.WeatherApi
import com.example.androidcourse.data.WeatherResponseDto
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WeatherNetworkModule {

    @Provides
    @Singleton
    fun provideTestModeController(): TestModeController = DemoTestModeController()

    @Provides
    @Singleton
    fun provideWeatherApi(controller: TestModeController): WeatherApi = FakeWeatherApi(controller)
}

private class DemoTestModeController : TestModeController {
    private val _mode = MutableStateFlow(DemoWeatherMode.SUCCESS)
    override val isTestMode: Boolean = true
    override val mode: StateFlow<DemoWeatherMode> = _mode.asStateFlow()
    override fun setMode(newMode: DemoWeatherMode) {
        _mode.value = newMode
    }
}

private class FakeWeatherApi(
    private val controller: TestModeController
) : WeatherApi {
    override suspend fun getCurrentWeather(
        latitude: Double,
        longitude: Double,
        current: String
    ): WeatherResponseDto {
        return when (controller.mode.value) {
            DemoWeatherMode.SUCCESS -> {
                delay(300)
                WeatherResponseDto(
                    current = CurrentWeatherDto(temperatureC = -4.0, windSpeedKmh = 18.5)
                )
            }

            DemoWeatherMode.SLOW -> {
                delay(4000)
                WeatherResponseDto(
                    current = CurrentWeatherDto(temperatureC = 26.5, windSpeedKmh = 6.0)
                )
            }

            DemoWeatherMode.SERVER_ERROR -> {
                delay(300)
                throw HttpException(
                    Response.error<WeatherResponseDto>(
                        500,
                        """{"error":"Simulated 500"}""".toResponseBody("application/json".toMediaType())
                    )
                )
            }

            DemoWeatherMode.NO_NETWORK -> {
                delay(300)
                throw IOException("Simulated offline mode")
            }
        }
    }
}
