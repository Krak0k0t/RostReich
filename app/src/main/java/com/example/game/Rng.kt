package com.example.game

class SeededRng(seed: Int) {
    private var state: Long = seed.toLong() and 0xFFFFFFFFL

    fun next(): Double {
        state = (state + 0x6D2B79F5L) and 0xFFFFFFFFL
        var t = (state xor (state ushr 15)) * (1L or state)
        t = (t + ((t xor (t ushr 7)) * (61L or t))) xor t
        val res = (t xor (t ushr 14)) and 0xFFFFFFFFL
        return res.toDouble() / 4294967296.0
    }

    fun nextFloat(): Float = next().toFloat()

    fun range(min: Float, max: Float): Float = min + nextFloat() * (max - min)

    fun intRange(min: Int, max: Int): Int {
        val span = (max - min + 1).coerceAtLeast(1)
        return min + kotlin.math.floor(next() * span).toInt()
    }

    fun int(min: Int, max: Int): Int = intRange(min, max)

    fun chance(p: Double): Boolean = next() < p
}
