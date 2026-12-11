/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.models

/**
 * Manual capture parameters of [CameraMode.PRO]. A null value means automatic.
 *
 * ISO and shutter speed are set together: Camera2 can only disable auto exposure as a whole,
 * so as soon as one of them is manual, both are.
 *
 * @param exposureCompensation Exposure compensation index, only used with auto exposure
 * @param iso Sensor sensitivity (ISO)
 * @param exposureTime Exposure time in nanoseconds
 * @param focusDistance Focus distance in diopters (0 is infinity)
 * @param whiteBalanceMode White balance preset
 */
data class ProParameters(
    val exposureCompensation: Int = 0,
    val iso: Int? = null,
    val exposureTime: Long? = null,
    val focusDistance: Float? = null,
    val whiteBalanceMode: WhiteBalanceMode = WhiteBalanceMode.AUTO,
) {
    val isManualExposure: Boolean
        get() = iso != null && exposureTime != null

    val isManualFocus: Boolean
        get() = focusDistance != null
}
