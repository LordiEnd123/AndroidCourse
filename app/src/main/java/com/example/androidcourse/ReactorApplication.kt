package com.example.androidcourse

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.data.WeatherApi
import com.example.androidcourse.ui.ReactorViewModel
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class ReactorApplication : Application() {

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private val weatherApi: WeatherApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(WeatherApi::class.java)

    private val repository: ReactorRepository by lazy {
        ReactorRepository(weatherApi)
    }

    val reactorViewModelFactory: ViewModelProvider.Factory by lazy {
        viewModelFactory {
            initializer {
                ReactorViewModel(repository)
            }
        }
    }
}