/*
 * SPDX-FileCopyrightText: 2022 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.models

import androidx.annotation.StringRes
import org.lineageos.aperture.R

enum class CameraMode(
    @StringRes val title: Int,
    val supportedFlashModes: Set<FlashMode> = setOf(FlashMode.OFF),
) {
    /**
     * Photo mode with manual controls. The flash can't fire with manual exposure (AE off),
     * so only the torch is offered.
     */
    PRO(
        R.string.camera_mode_pro,
        setOf(
            FlashMode.OFF,
            FlashMode.TORCH,
        ),
    ),
    PHOTO(
        R.string.camera_mode_photo,
        setOf(
            FlashMode.OFF,
            FlashMode.AUTO,
            FlashMode.ON,
            FlashMode.SCREEN,
        ),
    ),
    VIDEO(
        R.string.camera_mode_video,
        setOf(
            FlashMode.OFF,
            FlashMode.TORCH,
        ),
    ),
    QR(R.string.camera_mode_qr);

    /**
     * Whether this mode captures still photos.
     */
    val capturesPhotos: Boolean
        get() = this == PRO || this == PHOTO
}
