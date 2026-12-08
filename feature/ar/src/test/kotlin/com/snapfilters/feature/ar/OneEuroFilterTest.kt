package com.snapfilters.feature.ar

import com.snapfilters.feature.ar.smoothing.LandmarkSmoother
import com.snapfilters.feature.ar.smoothing.OneEuroFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OneEuroFilterTest {

    @Test
    fun filter_dampens_high_frequency_jitter_and_resets_cleanly() {
        val filter = OneEuroFilter(minCutoff = 1.0, beta = 0.007, dCutoff = 1.0)
        val first = filter.filter(100.0, 0L)
        assertEquals(100.0, first, 1e-6)

        // Small high-frequency jitter around 100.0 should remain heavily smoothed
        val jitterSample = filter.filter(104.0, 16L)
        assertTrue("Filtered output ($jitterSample) should dampen jitter below raw jump", jitterSample < 102.0)

        filter.reset()
        val afterReset = filter.filter(250.0, 32L)
        assertEquals(250.0, afterReset, 1e-6)
    }

    @Test
    fun landmarkSmoother_tracks_fast_motion_with_low_lag() {
        val smoother = LandmarkSmoother()
        smoother.smooth(50f, 50f, 0L)
        var last = Pair(50f, 50f)
        for (frame in 1..15) {
            last = smoother.smooth(50f + frame * 20f, 50f + frame * 10f, frame * 16L)
        }
        assertTrue("Smoother must converge rapidly along fast movement", abs(last.first - 350f) < 60f)
    }
}
