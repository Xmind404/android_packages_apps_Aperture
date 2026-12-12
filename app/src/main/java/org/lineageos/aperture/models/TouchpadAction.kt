/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.models

/**
 * What swiping on the keyboard touchpad (e.g. on the BlackBerry KEY2) does.
 */
enum class TouchpadAction {
    /**
     * Zoom in or out.
     */
    ZOOM,

    /**
     * Change the exposure compensation.
     */
    EXPOSURE,

    /**
     * Do nothing.
     */
    NOTHING,
}
