package com.jackmiller.com

object DailyCalculations {
    fun fuelLiters(distanceKm: Double, consumptionKmPerLiter: Double): Double {
        require(distanceKm > 0.0 && distanceKm.isFinite())
        require(consumptionKmPerLiter > 0.0 && consumptionKmPerLiter.isFinite())
        return distanceKm / consumptionKmPerLiter
    }

    fun sleepMinutes(start: String, end: String): Int? {
        fun parse(value: String): Int? {
            if (!Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)) return null
            val parts = value.split(":")
            return parts[0].toInt() * 60 + parts[1].toInt()
        }
        val from = parse(start) ?: return null
        var to = parse(end) ?: return null
        if (to <= from) to += 24 * 60
        val duration = to - from
        return duration.takeIf { it in 1..(24 * 60) }
    }
}
