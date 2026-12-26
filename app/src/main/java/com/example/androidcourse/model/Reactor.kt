package com.example.androidcourse.model

data class Reactor(
    val id: Int,
    val name: String,
    val fuel: Int = 80,
    val maxFuel: Int = 100,
    val temperature: Int = 30,
    val maxTemp: Int = 120,
    val hull: Int = 100,
    val maxHull: Int = 100,
    val totalEnergy: Int = 0,
    val isPriority: Boolean = false
) {
    val isBroken: Boolean get() = hull <= 0
    val isOverheated: Boolean get() = !isBroken && temperature >= 85
    val isLowFuel: Boolean get() = !isBroken && fuel < 20
    val isSafeForMaintenance: Boolean get() = !isBroken && temperature <= 50

    val canGenerate: Boolean get() = !isBroken && fuel >= 20 && temperature <= 105
    val canCoolDown: Boolean get() = !isBroken && temperature > 20
    val canRefuel: Boolean get() = isSafeForMaintenance && fuel < maxFuel
    val canRepair: Boolean get() = isSafeForMaintenance && hull < maxHull
    val canReceiveFuel: Boolean get() = !isBroken && fuel < maxFuel
    val canDonateFuel: Boolean get() = !isBroken && fuel >= FUEL_TRANSFER_AMOUNT

    fun generatePower(): Reactor {
        if (!canGenerate) return this
        val newTemperature = (temperature + 25).coerceAtMost(maxTemp)
        val damage = if (newTemperature >= 85) 35 else 0
        return copy(
            fuel = (fuel - 20).coerceAtLeast(0),
            temperature = newTemperature,
            hull = (hull - damage).coerceAtLeast(0),
            totalEnergy = totalEnergy + ENERGY_PER_GENERATION
        )
    }

    fun coolDown(coolingPower: Int = DEFAULT_COOLING_POWER): Reactor {
        if (!canCoolDown) return this
        return copy(temperature = (temperature - coolingPower).coerceAtLeast(20))
    }

    fun refuel(): Reactor {
        if (!canRefuel) return this
        return copy(fuel = (fuel + 40).coerceAtMost(maxFuel))
    }

    fun repair(): Reactor {
        if (!canRepair) return this
        return copy(hull = (hull + 30).coerceAtMost(maxHull))
    }

    fun transferAmountTo(target: Reactor): Int {
        if (!canDonateFuel || !target.canReceiveFuel) return 0
        return minOf(FUEL_TRANSFER_AMOUNT, target.maxFuel - target.fuel, fuel)
    }

    fun donateFuel(amount: Int): Reactor {
        if (isBroken || amount <= 0 || fuel < amount) return this
        return copy(fuel = fuel - amount)
    }

    fun receiveFuel(amount: Int): Reactor {
        if (isBroken || amount <= 0 || fuel + amount > maxFuel) return this
        return copy(fuel = fuel + amount)
    }

    fun togglePriority(): Reactor = copy(isPriority = !isPriority)

    fun reset(): Reactor = Reactor(id = id, name = name, isPriority = isPriority)

    companion object {
        const val ENERGY_PER_GENERATION = 50
        const val DEFAULT_COOLING_POWER = 35
        const val FUEL_TRANSFER_AMOUNT = 20
    }
}

data class StationWeather(
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val updatedAtMillis: Long
) {
    val coolingPower: Int
        get() = when {
            temperatureC <= 0.0 -> 45
            temperatureC >= 25.0 -> 25
            else -> Reactor.DEFAULT_COOLING_POWER
        }
}

enum class ReactorFilter(val label: String) {
    ALL("Все"),
    PRIORITY("Приоритетные"),
    READY("Готовы"),
    PROBLEMS("Проблемы"),
    OVERHEATED("Перегрев")
}

enum class ReactorSort(val label: String) {
    ID_ASC("По №"),
    TEMP_DESC("Горячие"),
    FUEL_ASC("Мало топлива"),
    HULL_ASC("Повреждённые"),
    ENERGY_DESC("Выработка")
}

data class StationSummary(
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val totalEnergy: Int = 0
)