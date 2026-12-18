package com.routemine.mobile.ui

internal fun weight(grams: Long): String {
    if (grams < 1000) return "$grams г"
    val fraction = (grams % 1000).toString().padStart(3, '0').trimEnd('0')
    return "${grams / 1000}" + (if (fraction.isEmpty()) "" else ",$fraction") + " кг"
}

internal fun distance(meters: Long): String {
    if (meters < 1000) return "$meters м"
    val tenths = meters / 100 + if (meters % 100 >= 50) 1 else 0
    return "${tenths / 10}" + (if (tenths % 10 == 0L) "" else ",${tenths % 10}") + " км"
}
