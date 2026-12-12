package com.example

import com.example.data.Product
import com.example.data.supplierRestockSnapshotTarget
import com.example.ui.mayBeginSupplierRestock
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class SupplierRestockTest {
    private val stamp = Timestamp(100, 0)
    private val product = Product(id = "sku", userId = "owner", stockQty = 4, updatedAt = stamp)
    private fun target(p: Product = product, qty: Long = 12, exists: Boolean = true,
        owner: String? = "owner", stock: Long? = 4, time: Timestamp? = stamp) =
        supplierRestockSnapshotTarget("owner", p, qty, exists, owner, stock, time)

    @Test fun snapshotValidationUsesReviewedStockAndIdentity() {
        assertEquals(16L, target())
        assertNull(target(exists = false))
        assertNull(target(owner = "other"))
        assertNull(target(p = product.copy(id = "")))
        assertNull(target(stock = 5))
        assertNull(target(time = Timestamp(101, 0)))
        assertNull(target(time = null))
        assertEquals(16L, target(p = product.copy(updatedAt = null), time = null))
        assertNull(target(qty = 0))
        assertNull(target(qty = Long.MAX_VALUE))
        assertNull(target(p = product.copy(stockQty = 999_999), stock = 999_999, qty = 2))
        assertNull(target(stock = 16))
    }

    @Test fun gateRejectsRepeatedStaleAndIncompleteReviews() {
        fun gate(open: Boolean = true, current: String = "draft", reviewed: String = "draft", applying: Boolean = false,
            finished: Boolean = false, photo: Boolean = true, notes: String = "rice 12", oldNotes: String = notes) =
            mayBeginSupplierRestock(open, current, reviewed, applying, finished, photo, notes, oldNotes)
        assertTrue(gate())
        assertFalse(gate(applying = true, finished = true))
        assertFalse(gate(finished = true))
        assertFalse(gate(current = "new", reviewed = "old"))
        assertFalse(gate(open = false))
        assertFalse(gate(photo = false))
        assertFalse(gate(notes = ""))
        assertFalse(gate(notes = "rice\ntea"))
        assertFalse(gate(notes = "new", oldNotes = "old"))
    }
}
