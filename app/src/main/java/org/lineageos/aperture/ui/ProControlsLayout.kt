/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import org.lineageos.aperture.R
import org.lineageos.aperture.camera.Camera
import org.lineageos.aperture.ext.mapToRange
import org.lineageos.aperture.models.ProParameters
import org.lineageos.aperture.models.ProSetting
import org.lineageos.aperture.models.Rotation
import org.lineageos.aperture.models.WhiteBalanceMode
import org.lineageos.aperture.utils.ProValues
import kotlin.math.roundToInt
import kotlin.reflect.cast

/**
 * Manual controls of PRO mode: a row of buttons, one per [ProSetting], showing the current
 * value, and a slider with an "Auto" button to adjust the selected one.
 */
class ProControlsLayout @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    // Views
    private val proAdjustLayout by lazy { findViewById<LinearLayout>(R.id.proAdjustLayout) }
    private val proAutoButton by lazy { findViewById<MaterialButton>(R.id.proAutoButton) }
    private val proSettingTitleTextView by lazy { findViewById<TextView>(R.id.proSettingTitleTextView) }
    private val proSettingsButtonsLayout by lazy { findViewById<LinearLayout>(R.id.proSettingsButtonsLayout) }
    private val proSlider by lazy { findViewById<HorizontalSlider>(R.id.proSlider) }

    // System services
    private val layoutInflater by lazy { context.getSystemService(LayoutInflater::class.java) }

    private val settingToButton = mutableMapOf<ProSetting, MaterialButton>()

    private var camera: Camera? = null
    private var isoValues = listOf<Int>()
    private var exposureTimeValues = listOf<Long>()
    private var whiteBalanceModes = listOf(WhiteBalanceMode.AUTO)

    private var selectedSetting: ProSetting? = null

    /**
     * Fractional touchpad steps not applied yet.
     */
    private var touchpadRemainder = 0f
    private var touchpadExposureRemainder = 0f

    /**
     * The current manual parameters.
     */
    var parameters = ProParameters()
        private set

    var onParametersChanged: (parameters: ProParameters) -> Unit = {}

    var screenRotation = Rotation.ROTATION_0
        set(value) {
            field = value
            proSlider.screenRotation = value
        }

    init {
        orientation = VERTICAL

        inflate(context, R.layout.pro_controls_layout, this)

        for (proSetting in ProSetting.entries) {
            settingToButton[proSetting] = MaterialButton::class.cast(
                layoutInflater.inflate(
                    R.layout.pro_setting_button, proSettingsButtonsLayout, false
                )
            ).apply {
                contentDescription = context.getString(proSetting.title)
                setOnClickListener {
                    selectSetting(proSetting.takeUnless { it == selectedSetting })
                }
            }.also {
                proSettingsButtonsLayout.addView(it)
            }
        }

        proSlider.onProgressChangedByUser = { onSliderProgressChanged(it) }
        proAutoButton.setOnClickListener {
            selectedSetting?.let { setAuto(it) }
        }

        updateButtons()
    }

    /**
     * Set the camera in use. Manual parameters are kept when the camera doesn't change (e.g.
     * after a rebind) and reset to automatic otherwise, since every lens has different ranges.
     */
    fun setCamera(camera: Camera) {
        if (camera.cameraId != this.camera?.cameraId) {
            parameters = ProParameters()
            selectedSetting = null
        }

        this.camera = camera

        isoValues = camera.isoRange?.let { ProValues.isoValues(it) } ?: listOf()
        exposureTimeValues = camera.exposureTimeRange?.let {
            ProValues.exposureTimeValues(it)
        } ?: listOf()
        whiteBalanceModes = camera.supportedWhiteBalanceModes

        // Hide what the camera can't do
        for ((proSetting, button) in settingToButton) {
            button.isVisible = isSupported(proSetting)
        }
        if (selectedSetting?.let { isSupported(it) } == false) {
            selectedSetting = null
        }

        selectSetting(selectedSetting)
    }

    /**
     * Adjust the selected setting from a scroll gesture, e.g. the KEY2 keyboard touchpad.
     * @param steps Scroll units, positive to increase
     * @return Whether the event was used
     */
    fun adjustSelectedSetting(steps: Float): Boolean {
        val proSetting = selectedSetting ?: return false
        if (!isVisible || !isEnabled(proSetting)) {
            return false
        }

        val progress = when (val sliderSteps = proSlider.steps) {
            0 -> proSlider.progress + steps * TOUCHPAD_CONTINUOUS_STEP

            else -> {
                touchpadRemainder += steps * TOUCHPAD_INDEX_PER_UNIT
                val delta = touchpadRemainder.toInt()
                if (delta == 0) {
                    return true
                }
                touchpadRemainder -= delta

                val index = (proSlider.progress * sliderSteps).roundToInt()
                (index + delta).toFloat() / sliderSteps
            }
        }.coerceIn(0f, 1f)

        proSlider.progress = progress
        onSliderProgressChanged(progress)

        return true
    }

    /**
     * Adjust the exposure compensation from a scroll gesture, no matter which setting is selected.
     * @param steps Scroll units, positive for a brighter photo
     */
    fun adjustExposureCompensation(steps: Float) {
        val range = camera?.exposureCompensationRange ?: return
        if (!isVisible || !isSupported(ProSetting.EXPOSURE_COMPENSATION) ||
            !isEnabled(ProSetting.EXPOSURE_COMPENSATION)
        ) {
            return
        }

        touchpadExposureRemainder += steps * TOUCHPAD_EXPOSURE_STEP * (range.upper - range.lower)
        val delta = touchpadExposureRemainder.toInt()
        touchpadExposureRemainder -= delta

        val exposureCompensation = (parameters.exposureCompensation + delta).coerceIn(
            range.lower, range.upper
        )
        if (exposureCompensation == parameters.exposureCompensation) {
            return
        }

        parameters = parameters.copy(exposureCompensation = exposureCompensation)

        if (selectedSetting == ProSetting.EXPOSURE_COMPENSATION) {
            proSlider.progress = currentProgress(ProSetting.EXPOSURE_COMPENSATION)
        }

        updateButtons()
        onParametersChanged(parameters)
    }

    private fun isSupported(proSetting: ProSetting): Boolean {
        val camera = camera ?: return false

        return when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> camera.exposureCompensationRange.let {
                it.lower < it.upper
            }

            ProSetting.ISO,
            ProSetting.SHUTTER_SPEED -> camera.supportsManualExposure &&
                    isoValues.isNotEmpty() && exposureTimeValues.isNotEmpty()

            ProSetting.FOCUS -> camera.supportsManualFocus

            ProSetting.WHITE_BALANCE -> whiteBalanceModes.size > 1
        }
    }

    /**
     * Exposure compensation only works with auto exposure.
     */
    private fun isEnabled(proSetting: ProSetting) = when (proSetting) {
        ProSetting.EXPOSURE_COMPENSATION -> !parameters.isManualExposure
        else -> true
    }

    private fun selectSetting(proSetting: ProSetting?) {
        selectedSetting = proSetting
        touchpadRemainder = 0f

        proAdjustLayout.isVisible = proSetting != null

        proSetting?.let {
            proSlider.steps = when (it) {
                ProSetting.EXPOSURE_COMPENSATION -> camera?.exposureCompensationRange?.let { range ->
                    range.upper - range.lower
                } ?: 0

                ProSetting.ISO -> isoValues.size - 1
                ProSetting.SHUTTER_SPEED -> exposureTimeValues.size - 1
                ProSetting.FOCUS -> 0
                ProSetting.WHITE_BALANCE -> whiteBalanceModes.size - 1
            }.coerceAtLeast(0)
            proSlider.textFormatter = { progress -> formatSliderValue(it, progress) }
            proSlider.progress = currentProgress(it)
        }

        updateButtons()
    }

    private fun onSliderProgressChanged(progress: Float) {
        val proSetting = selectedSetting ?: return
        val camera = camera ?: return

        if (!isEnabled(proSetting)) {
            return
        }

        parameters = when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> parameters.copy(
                exposureCompensation = Int.mapToRange(camera.exposureCompensationRange, progress)
            )

            ProSetting.ISO -> parameters.copy(
                iso = isoValues[indexOf(progress, isoValues.size)],
                exposureTime = parameters.exposureTime ?: defaultExposureTime(),
            )

            ProSetting.SHUTTER_SPEED -> parameters.copy(
                iso = parameters.iso ?: defaultIso(),
                exposureTime = exposureTimeValues[indexOf(progress, exposureTimeValues.size)],
            )

            ProSetting.FOCUS -> parameters.copy(
                focusDistance = focusDistanceOf(progress)
            )

            ProSetting.WHITE_BALANCE -> parameters.copy(
                whiteBalanceMode = whiteBalanceModes[indexOf(progress, whiteBalanceModes.size)]
            )
        }

        updateButtons()
        onParametersChanged(parameters)
    }

    private fun setAuto(proSetting: ProSetting) {
        parameters = when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> parameters.copy(exposureCompensation = 0)
            ProSetting.ISO,
            ProSetting.SHUTTER_SPEED -> parameters.copy(iso = null, exposureTime = null)

            ProSetting.FOCUS -> parameters.copy(focusDistance = null)
            ProSetting.WHITE_BALANCE -> parameters.copy(whiteBalanceMode = WhiteBalanceMode.AUTO)
        }

        // Move the slider back to the value automatic mode starts from
        selectSetting(proSetting)

        onParametersChanged(parameters)
    }

    private fun updateButtons() {
        for ((proSetting, button) in settingToButton) {
            button.text = context.getString(
                R.string.pro_setting_button_format,
                context.getString(proSetting.shortLabel),
                formatValue(proSetting),
            )
            button.isSelected = proSetting == selectedSetting
            button.isEnabled = isEnabled(proSetting)
        }

        selectedSetting?.let {
            proSettingTitleTextView.text = context.getString(it.title)
            proSlider.isEnabled = isEnabled(it)
            proAutoButton.isEnabled = isEnabled(it) && !isAuto(it)
            proSlider.invalidate()
        }
    }

    private fun isAuto(proSetting: ProSetting) = when (proSetting) {
        ProSetting.EXPOSURE_COMPENSATION -> parameters.exposureCompensation == 0
        ProSetting.ISO,
        ProSetting.SHUTTER_SPEED -> !parameters.isManualExposure

        ProSetting.FOCUS -> !parameters.isManualFocus
        ProSetting.WHITE_BALANCE -> parameters.whiteBalanceMode == WhiteBalanceMode.AUTO
    }

    private fun formatValue(proSetting: ProSetting): String {
        val auto = context.getString(R.string.pro_auto)

        return when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> camera?.let {
                ProValues.formatExposureCompensation(
                    parameters.exposureCompensation, it.exposureCompensationStep
                )
            } ?: "0"

            ProSetting.ISO -> parameters.iso?.let { ProValues.formatIso(it) } ?: auto
            ProSetting.SHUTTER_SPEED -> parameters.exposureTime?.let {
                ProValues.formatExposureTime(it)
            } ?: auto

            ProSetting.FOCUS -> parameters.focusDistance?.let {
                ProValues.formatFocusDistance(it)
            } ?: auto

            ProSetting.WHITE_BALANCE -> when (parameters.whiteBalanceMode) {
                WhiteBalanceMode.AUTO -> auto
                else -> context.getString(parameters.whiteBalanceMode.title)
            }
        }
    }

    private fun formatSliderValue(proSetting: ProSetting, progress: Float): String {
        val camera = camera ?: return ""

        return when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> ProValues.formatExposureCompensation(
                Int.mapToRange(camera.exposureCompensationRange, progress),
                camera.exposureCompensationStep
            )

            ProSetting.ISO -> isoValues.getOrNull(indexOf(progress, isoValues.size))?.let {
                ProValues.formatIso(it)
            } ?: ""

            ProSetting.SHUTTER_SPEED -> exposureTimeValues.getOrNull(
                indexOf(progress, exposureTimeValues.size)
            )?.let {
                ProValues.formatExposureTime(it)
            } ?: ""

            ProSetting.FOCUS -> ProValues.formatFocusDistance(focusDistanceOf(progress))

            // Names don't fit in the thumb, the button shows it
            ProSetting.WHITE_BALANCE -> ""
        }
    }

    /**
     * Slider position for the current value. Automatic values start from a sensible default.
     */
    private fun currentProgress(proSetting: ProSetting): Float {
        val camera = camera ?: return 0.5f

        return when (proSetting) {
            ProSetting.EXPOSURE_COMPENSATION -> camera.exposureCompensationRange.let {
                (parameters.exposureCompensation - it.lower).toFloat() / (it.upper - it.lower)
            }

            ProSetting.ISO -> progressOf(
                ProValues.closestIndex(isoValues, parameters.iso ?: defaultIso()),
                isoValues.size
            )

            ProSetting.SHUTTER_SPEED -> progressOf(
                ProValues.closestIndex(
                    exposureTimeValues, parameters.exposureTime ?: defaultExposureTime()
                ),
                exposureTimeValues.size
            )

            // Left is the closest distance, right is infinity
            ProSetting.FOCUS -> 1f - (parameters.focusDistance ?: 0f) / camera.minimumFocusDistance

            ProSetting.WHITE_BALANCE -> progressOf(
                whiteBalanceModes.indexOf(parameters.whiteBalanceMode).coerceAtLeast(0),
                whiteBalanceModes.size
            )
        }.coerceIn(0f, 1f)
    }

    private fun focusDistanceOf(progress: Float) =
        (1f - progress) * (camera?.minimumFocusDistance ?: 0f)

    private fun defaultIso() = isoValues[ProValues.closestIndex(isoValues, ProValues.DEFAULT_ISO)]

    private fun defaultExposureTime() = exposureTimeValues[
        ProValues.closestIndex(exposureTimeValues, ProValues.DEFAULT_EXPOSURE_TIME)
    ]

    companion object {
        /**
         * List entries moved per touchpad scroll unit, a full-width swipe (~12.6 units) moves
         * about 6 entries (two stops of ISO or shutter speed).
         */
        private const val TOUCHPAD_INDEX_PER_UNIT = 0.5f

        /**
         * Slider fraction moved per touchpad scroll unit for continuous settings.
         */
        private const val TOUCHPAD_CONTINUOUS_STEP = 0.03f

        /**
         * Fraction of the exposure compensation range per touchpad scroll unit.
         */
        private const val TOUCHPAD_EXPOSURE_STEP = 0.08f

        private fun indexOf(progress: Float, size: Int) =
            (progress * (size - 1)).roundToInt().coerceIn(0, (size - 1).coerceAtLeast(0))

        private fun progressOf(index: Int, size: Int) = when (size > 1) {
            true -> index.toFloat() / (size - 1)
            false -> 0.5f
        }
    }
}
