package com.example

import com.example.ui.screens.parseSupplierVoiceQuantity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SupplierRestockVoiceReviewTest {
    @Test fun explicitCompleteQuantity() {
        assertEquals("123", parseSupplierVoiceQuantity("quantity 123"))
        assertEquals("12", parseSupplierVoiceQuantity("quantity बारह"))
        assertEquals("12", parseSupplierVoiceQuantity("quantity barah"))
        assertEquals("12", parseSupplierVoiceQuantity("quantity 12"))
        assertEquals("12", parseSupplierVoiceQuantity("quantity 12."))
        assertEquals("12", parseSupplierVoiceQuantity("quantity बारह।"))
        assertNull(parseSupplierVoiceQuantity("quantity 0"))
        assertNull(parseSupplierVoiceQuantity("quantity 1000001"))
        assertNull(parseSupplierVoiceQuantity("quantity 12.5"))
        assertNull(parseSupplierVoiceQuantity("quantity 12 pack"))
        assertNull(parseSupplierVoiceQuantity("quantity 12 24"))
        assertNull(parseSupplierVoiceQuantity("12 pack"))
    }
}
