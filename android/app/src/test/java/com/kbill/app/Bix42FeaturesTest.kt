package com.kbill.app

import com.kbill.app.data.AgentPermission
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.ComplaintStatus
import com.kbill.app.data.CustomerFilterState
import com.kbill.app.data.DueDateFilter
import com.kbill.app.data.FollowUpFilter
import com.kbill.app.data.PaymentMode
import com.kbill.app.data.PaymentTypeFilter
import com.kbill.app.util.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Bix42FeaturesTest {

    @Test
    fun qrCodeGenerator_producesValidSquareMatrixForUpiUri() {
        val uri = "upi://pay?pa=kbill@upi&pn=K-Bill%20Cable&am=350.0&cu=INR"
        val matrix = QrCodeGenerator.encode(uri)
        assertTrue("QR size should be >= 21", matrix.size >= 21)
        assertTrue("QR matrix must be square", matrix.all { it.size == matrix.size })
        // Top-left finder pattern center (3,3) must be dark
        assertTrue(matrix[3][3])
        // Top-left finder outer border (0,0) must be dark
        assertTrue(matrix[0][0])
        // Top-left finder separator (7,7) must be light
        assertTrue(!matrix[7][7])
    }

    @Test
    fun qrCodeGenerator_handlesEmptyAndLongStrings() {
        val emptyMatrix = QrCodeGenerator.encode("")
        assertEquals(21, emptyMatrix.size)

        // Version 7+ exercises version info bits & alignment patterns
        val v7Str = "upi://pay?pa=kbillcable@okaxis&pn=K-Bill%20Cable%20Network&am=450.00&cu=INR&tn=Monthly%20Subscription%20Bill%20For%20Customer%201234567890"
        val v7Matrix = QrCodeGenerator.encode(v7Str)
        assertTrue("Expected version >= 7 (size >= 45), got ${v7Matrix.size}", v7Matrix.size >= 45)
        assertTrue(v7Matrix[3][3])
        assertTrue(v7Matrix[v7Matrix.size - 4][3])
        assertTrue(v7Matrix[3][v7Matrix.size - 4])

        val longStr = "A".repeat(300)
        val longMatrix = QrCodeGenerator.encode(longStr)
        assertEquals(57, longMatrix.size) // Version 10 = 57x57
    }

    @Test
    fun customerFilterState_countsActiveCategoriesAccurately() {
        val defaultFilter = CustomerFilterState()
        assertEquals(0, defaultFilter.activeCategoryCount)

        val allSixActive = CustomerFilterState(
            paymentType = PaymentTypeFilter.UNPAID,
            customerStatus = com.kbill.app.data.CustomerStatusFilter.ACTIVE,
            dueDateFilter = DueDateFilter.CURRENT_MONTH,
            selectedAreas = setOf("Zone A"),
            followUpFilter = FollowUpFilter.TODAY,
            paymentMode = PaymentMode.UPI
        )
        assertEquals(6, allSixActive.activeCategoryCount)
    }

    @Test
    fun rbacPermissions_hasExact18Bix42Permissions() {
        assertEquals(18, AgentPermission.entries.size)
    }

    @Test
    fun businessProfile_completionPercentTracksFilledFields() {
        val minimal = BusinessProfile(businessName = "Test", upiId = "")
        assertEquals(12, minimal.completionPercent)
        assertEquals(25, BusinessProfile(businessName = "Test").completionPercent)

        val full = BusinessProfile(
            businessName = "Test",
            phone = "9876543210",
            address = "Main Rd",
            gstNo = "36ABCDE1234F1Z5",
            upiId = "test@upi",
            bankName = "SBI",
            accountNumber = "1234567890",
            ifscCode = "SBIN0001234"
        )
        assertEquals(100, full.completionPercent)
    }

    @Test
    fun complaintStatus_parsesLabelsCaseInsensitively() {
        assertEquals(ComplaintStatus.OPEN, ComplaintStatus.fromLabel("open"))
        assertEquals(ComplaintStatus.IN_PROGRESS, ComplaintStatus.fromLabel("In Progress"))
        assertEquals(ComplaintStatus.RESOLVED, ComplaintStatus.fromLabel("RESOLVED"))
        assertEquals(ComplaintStatus.OPEN, ComplaintStatus.fromLabel("unknown"))
    }
}
