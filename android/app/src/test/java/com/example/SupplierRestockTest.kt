package com.example

import com.example.data.reviewedRestockTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SupplierRestockTest {
    @Test fun reviewedFixtureAndBounds() {
        assertEquals(16L, reviewedRestockTarget(4, 12))
        assertNull(reviewedRestockTarget(-1, 12))
        assertNull(reviewedRestockTarget(4, 0))
        assertNull(reviewedRestockTarget(999_999, 2))
        assertNull(reviewedRestockTarget(4, Long.MAX_VALUE))
    }
}
