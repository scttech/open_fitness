package com.scttech.android.kotlin.openfitness.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class UiTextTest {

    @Test
    fun `plural formats with its count when given no arguments`() {
        assertEquals(listOf(12), UiText.Plural(id = 1, count = 12).args)
    }

    @Test
    fun `plural keeps explicit arguments`() {
        assertEquals(listOf(2, 4, 10), UiText.Plural(1, 10, 2, 4, 10).args)
    }

    @Test
    fun `texts with the same resource and arguments are equal`() {
        assertEquals(UiText.Resource(1, "a", 2), UiText.Resource(1, "a", 2))
        assertEquals(UiText.Resource(1, "a", 2).hashCode(), UiText.Resource(1, "a", 2).hashCode())
        assertEquals(UiText.Plural(1, 3), UiText.Plural(1, 3))
    }

    @Test
    fun `texts differing in resource or arguments are not equal`() {
        assertNotEquals(UiText.Resource(1, "a"), UiText.Resource(2, "a"))
        assertNotEquals(UiText.Resource(1, "a"), UiText.Resource(1, "b"))
        assertNotEquals(UiText.Plural(1, 3), UiText.Plural(1, 4))
    }
}
