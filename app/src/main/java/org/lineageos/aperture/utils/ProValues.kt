/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.utils

import android.util.Range
import android.util.Rational
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Values and formatting for the manual controls of PRO mode.
 */
object ProValues {
    private const val NANOS_PER_SECOND = 1_000_000_000L

    /**
     * Third-stop ISO values, as found on dedicated cameras.
     */
    private val ISO_STOPS = intArrayOf(
        25, 32, 40, 50, 64, 80, 100, 125, 160, 200, 250, 320, 400, 500, 640, 800, 1000, 1250,
        1600, 2000, 2500, 3200, 4000, 5000, 6400, 8000, 10000, 12800, 16000, 20000, 25600,
    )

    /**
     * Third-stop shutter speeds, from 1/8000 s to 30 s, in nanoseconds.
     */
    private val SHUTTER_SPEED_STOPS = listOf(
        // Fractions of a second, as denominators
        8000, 6400, 5000, 4000, 3200, 2500, 2000, 1600, 1250, 1000, 800, 640, 500, 400, 320,
        250, 200, 160, 125, 100, 80, 60, 50, 40, 30, 25, 20, 15, 13, 10, 8, 6, 5, 4, 3,
    ).map { NANOS_PER_SECOND / it } + listOf(
        // Seconds
        0.4, 0.5, 0.6, 0.8, 1.0, 1.3, 1.6, 2.0, 2.5, 3.2, 4.0, 5.0, 6.0, 8.0, 10.0, 13.0,
        15.0, 20.0, 25.0, 30.0,
    ).map { (it * NANOS_PER_SECOND).roundToLong() }

    /**
     * Default ISO when switching to manual exposure.
     */
    const val DEFAULT_ISO = 200

    /**
     * Default exposure time (1/60 s) when switching to manual exposure.
     */
    const val DEFAULT_EXPOSURE_TIME = NANOS_PER_SECOND / 60

    /**
     * ISO values supported by the sensor, including the ends of its range.
     */
    fun isoValues(range: Range<Int>) = (
            ISO_STOPS.filter { range.contains(it) } + listOf(range.lower, range.upper)
            ).distinct().sorted()

    /**
     * Shutter speeds supported by the sensor, including the ends of its range.
     */
    fun exposureTimeValues(range: Range<Long>) = (
            SHUTTER_SPEED_STOPS.filter { range.contains(it) } + listOf(range.lower, range.upper)
            ).distinct().sorted()

    /**
     * The index of the value closest to [value].
     */
    fun <T : Number> closestIndex(values: List<T>, value: T) = values.indices.minByOrNull {
        abs(values[it].toDouble() - value.toDouble())
    } ?: 0

    fun formatIso(iso: Int) = iso.toString()

    fun formatExposureTime(exposureTime: Long): String = when {
        exposureTime < NANOS_PER_SECOND * 3 / 10 ->
            "1/${(NANOS_PER_SECOND.toDouble() / exposureTime).roundToInt()}"

        else -> {
            val seconds = exposureTime.toDouble() / NANOS_PER_SECOND
            if (seconds == seconds.roundToLong().toDouble()) {
                "${seconds.roundToLong()}\""
            } else {
                String.format(Locale.ROOT, "%.1f\"", seconds)
            }
        }
    }

    fun formatExposureCompensation(index: Int, step: Rational): String {
        val ev = index * step.toDouble()
        return when {
            abs(ev) < 0.05 -> "0"
            else -> String.format(Locale.ROOT, "%+.1f", ev)
        }
    }

    /**
     * Format a focus distance in diopters as a distance in meters.
     */
    fun formatFocusDistance(diopters: Float): String = when {
        diopters <= 0f -> "∞"
        else -> {
            val meters = 1f / diopters
            when {
                meters < 1f -> "${(meters * 100).roundToInt()} cm"
                meters < 10f -> String.format(Locale.ROOT, "%.1f m", meters)
                else -> "${meters.roundToInt()} m"
            }
        }
    }
}
