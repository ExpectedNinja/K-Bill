package com.kbill.app

import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.PaymentMode
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingCalculatorTest {

    @Test
    fun withGst_calculatesCorrectly() {
        assertEquals(236.0, BillingCalculator.withGst(200.0, 18.0), 0.001)
        assertEquals(150.0, BillingCalculator.withGst(150.0, 0.0), 0.001)
        assertEquals(0.0, BillingCalculator.withGst(0.0, 18.0), 0.001)
        assertEquals(0.0, BillingCalculator.withGst(-50.0, 18.0), 0.001)
    }

    @Test
    fun lineTotal_respectsQtyAndApplyGst() {
        assertEquals(472.0, BillingCalculator.lineTotal(200.0, 2.0, 18.0, applyGst = true), 0.001)
        assertEquals(400.0, BillingCalculator.lineTotal(200.0, 2.0, 18.0, applyGst = false), 0.001)
        // Non-positive qty defaults to 1.0
        assertEquals(118.0, BillingCalculator.lineTotal(100.0, 0.0, 18.0, applyGst = true), 0.001)
    }

    @Test
    fun formatCurrency_handlesIntegersDecimalsAndNegatives() {
        assertEquals("₹250", BillingCalculator.formatCurrency(250.0, "₹"))
        assertEquals("₹250.50", BillingCalculator.formatCurrency(250.5, "₹"))
        assertEquals("-₹100", BillingCalculator.formatCurrency(-100.0, "₹"))
        assertEquals("₹0", BillingCalculator.formatCurrency(0.0, "₹"))
    }

    @Test
    fun paymentMode_fromCodeMapsAndFallsBack() {
        assertEquals(PaymentMode.CASH, PaymentMode.fromCode(1))
        assertEquals(PaymentMode.UPI, PaymentMode.fromCode(2))
        assertEquals(PaymentMode.BANK, PaymentMode.fromCode(3))
        assertEquals(PaymentMode.CHEQUE, PaymentMode.fromCode(4))
        assertEquals(PaymentMode.CASH, PaymentMode.fromCode(99))
    }
}
