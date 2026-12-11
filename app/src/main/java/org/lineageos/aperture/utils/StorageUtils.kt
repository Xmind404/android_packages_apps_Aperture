/*
 * SPDX-FileCopyrightText: 2022-2023 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.utils

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.location.Location
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.video.MediaStoreOutputOptions
import org.lineageos.aperture.models.StorageLocation
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Locale

object StorageUtils {
    private const val FILENAME_FORMAT = "yyyy-MM-dd-HH-mm-ss-SSS"
    private val STORAGE_DESTINATION = "${Environment.DIRECTORY_DCIM}/Camera"

    /**
     * Returns the MediaStore volume name of a mounted removable storage (SD card), or null
     * if there's none (or the platform is too old to address it through MediaStore).
     */
    fun getRemovableVolumeName(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return null
        }

        val storageManager = context.getSystemService(StorageManager::class.java) ?: return null

        val volume = storageManager.storageVolumes.firstOrNull {
            it.isRemovable && !it.isPrimary && it.state == Environment.MEDIA_MOUNTED
        } ?: return null

        val volumeName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            volume.mediaStoreVolumeName
        } else {
            volume.uuid?.lowercase(Locale.ROOT)
        } ?: return null

        return volumeName.takeIf { it in MediaStore.getExternalVolumeNames(context) }
    }

    /**
     * Returns the MediaStore volume new media should be saved to, falling back to the primary
     * storage when the SD card is selected but not available.
     */
    fun getOutputVolumeName(context: Context, storageLocation: StorageLocation) =
        when (storageLocation) {
            StorageLocation.SD_CARD -> getRemovableVolumeName(context)
            StorageLocation.INTERNAL -> null
        } ?: when (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            true -> MediaStore.VOLUME_EXTERNAL_PRIMARY
            false -> "external"
        }

    /**
     * Returns a new ImageCapture.OutputFileOptions to use to store a JPEG photo
     */
    fun getPhotoMediaStoreOutputOptions(
        contentResolver: ContentResolver,
        metadata: ImageCapture.Metadata,
        volumeName: String,
        outputStream: OutputStream? = null
    ): ImageCapture.OutputFileOptions {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, getCurrentTimeString())
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, STORAGE_DESTINATION)
            }
        }

        val outputFileOptions = outputStream?.let {
            ImageCapture.OutputFileOptions.Builder(it)
        } ?: ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.getContentUri(volumeName),
            contentValues
        )
        return outputFileOptions
            .setMetadata(metadata)
            .build()
    }

    /**
     * Returns a new OutputFileOptions to use to store a MP4 video
     */
    fun getVideoMediaStoreOutputOptions(
        contentResolver: ContentResolver,
        location: Location?,
        volumeName: String,
    ): MediaStoreOutputOptions {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, getCurrentTimeString())
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, STORAGE_DESTINATION)
            }
        }

        return MediaStoreOutputOptions
            .Builder(contentResolver, MediaStore.Video.Media.getContentUri(volumeName))
            .setContentValues(contentValues)
            .setLocation(location)
            .build()
    }

    private fun getCurrentTimeString(): String {
        return SimpleDateFormat(FILENAME_FORMAT, Locale.US)
            .format(System.currentTimeMillis())
    }
}
