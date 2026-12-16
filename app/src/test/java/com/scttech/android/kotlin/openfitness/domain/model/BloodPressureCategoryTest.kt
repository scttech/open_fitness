package com.scttech.android.kotlin.openfitness.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BloodPressureCategoryTest {

    @Test
    fun categoriesFollowAhaRanges() {
        assertEquals(BloodPressureCategory.NORMAL, BloodPressureCategory.of(119, 79))
        assertEquals(BloodPressureCategory.ELEVATED, BloodPressureCategory.of(125, 79))
        assertEquals(BloodPressureCategory.STAGE_1, BloodPressureCategory.of(125, 82))
        assertEquals(BloodPressureCategory.STAGE_1, BloodPressureCategory.of(135, 70))
        assertEquals(BloodPressureCategory.STAGE_2, BloodPressureCategory.of(120, 90))
        assertEquals(BloodPressureCategory.STAGE_2, BloodPressureCategory.of(150, 85))
        assertEquals(BloodPressureCategory.CRISIS, BloodPressureCategory.of(181, 100))
        assertEquals(BloodPressureCategory.CRISIS, BloodPressureCategory.of(150, 121))
    }
}
