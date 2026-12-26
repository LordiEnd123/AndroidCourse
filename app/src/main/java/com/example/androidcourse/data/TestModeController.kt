package com.example.androidcourse.data

import kotlinx.coroutines.flow.StateFlow

enum class DemoWeatherMode(val label: String) {
    SUCCESS("Норма"),
    SLOW("Медленно (4с)"),
    SERVER_ERROR("Ошибка 500"),
    NO_NETWORK("Нет сети")
}

interface TestModeController {
    val isTestMode: Boolean
    val mode: StateFlow<DemoWeatherMode>
    fun setMode(newMode: DemoWeatherMode)
}