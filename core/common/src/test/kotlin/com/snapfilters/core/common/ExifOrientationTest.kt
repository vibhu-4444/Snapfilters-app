package com.snapfilters.core.common

import android.media.ExifInterface
import com.snapfilters.core.common.image.ExifOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifOrientationTest {

    @Test
    fun orientation_tags_map_to_expected_clockwise_degrees() {
        assertEquals(0, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_NORMAL))
        assertEquals(90, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_270))
        assertEquals(90, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_TRANSPOSE))
        assertEquals(270, ExifOrientation.exifOrientationToDegrees(ExifInterface.ORIENTATION_TRANSVERSE))
    }

    @Test
    fun mirrored_orientations_are_identified_accurately() {
        assertFalse(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_NORMAL))
        assertFalse(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_ROTATE_90))
        assertTrue(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_FLIP_HORIZONTAL))
        assertTrue(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_FLIP_VERTICAL))
        assertTrue(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_TRANSPOSE))
        assertTrue(ExifOrientation.shouldMirrorHorizontally(ExifInterface.ORIENTATION_TRANSVERSE))
    }

    @Test
    fun inSampleSize_doubles_until_fitting_within_max_dimension() {
        assertEquals(1, ExifOrientation.computeInSampleSize(1000, 800, 2048))
        assertEquals(2, ExifOrientation.computeInSampleSize(4000, 3000, 2048))
        assertEquals(4, ExifOrientation.computeInSampleSize(6000, 4000, 2048))
    }
}
