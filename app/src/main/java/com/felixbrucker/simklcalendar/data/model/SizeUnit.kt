package com.felixbrucker.simklcalendar.data.model

import com.squareup.moshi.Json

enum class SizeUnit(val symbol: String, val bytesMultiplier: Long) {
    @Json(name = "MB")
    MB("MB", 1024L * 1024L),

    @Json(name = "GB")
    GB("GB", 1024L * 1024L * 1024L);

    companion object {
        fun fromSymbol(symbol: String?): SizeUnit {
            return entries.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) } ?: MB
        }
    }
}

fun Double.convertToBytes(unit: SizeUnit): Long {
    return (this * unit.bytesMultiplier).toLong()
}
