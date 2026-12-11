/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.models

import android.hardware.camera2.CameraMetadata
import androidx.annotation.StringRes
import org.lineageos.aperture.R

/**
 * White balance presets, mapped to Camera2's CONTROL_AWB_MODE.
 */
enum class WhiteBalanceMode(
    val awbMode: Int,
    @StringRes val title: Int,
) {
    AUTO(CameraMetadata.CONTROL_AWB_MODE_AUTO, R.string.white_balance_auto),
    INCANDESCENT(CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT, R.string.white_balance_incandescent),
    FLUORESCENT(CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT, R.string.white_balance_fluorescent),
    WARM_FLUORESCENT(
        CameraMetadata.CONTROL_AWB_MODE_WARM_FLUORESCENT, R.string.white_balance_warm_fluorescent
    ),
    DAYLIGHT(CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT, R.string.white_balance_daylight),
    CLOUDY_DAYLIGHT(
        CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT, R.string.white_balance_cloudy_daylight
    ),
    TWILIGHT(CameraMetadata.CONTROL_AWB_MODE_TWILIGHT, R.string.white_balance_twilight),
    SHADE(CameraMetadata.CONTROL_AWB_MODE_SHADE, R.string.white_balance_shade);

    companion object {
        fun fromAwbMode(awbMode: Int) = entries.firstOrNull { it.awbMode == awbMode }
    }
}
