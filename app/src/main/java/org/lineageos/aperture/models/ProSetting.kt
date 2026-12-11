/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.models

import androidx.annotation.StringRes
import org.lineageos.aperture.R

/**
 * Manual controls offered by [CameraMode.PRO].
 * @param shortLabel Compact label shown on the button, same for every language
 * @param title Full name, used for accessibility and the adjustment panel
 */
enum class ProSetting(
    @StringRes val shortLabel: Int,
    @StringRes val title: Int,
) {
    EXPOSURE_COMPENSATION(R.string.pro_setting_ev_short, R.string.pro_setting_ev),
    ISO(R.string.pro_setting_iso_short, R.string.pro_setting_iso),
    SHUTTER_SPEED(R.string.pro_setting_shutter_speed_short, R.string.pro_setting_shutter_speed),
    FOCUS(R.string.pro_setting_focus_short, R.string.pro_setting_focus),
    WHITE_BALANCE(R.string.pro_setting_white_balance_short, R.string.pro_setting_white_balance),
}
