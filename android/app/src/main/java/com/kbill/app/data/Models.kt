package com.kbill.app.data

enum class PaymentMode(val code: Int, val label: String) {
    CASH(1, "Cash"),
    UPI(2, "UPI"),
    BANK(3, "Bank"),
    CHEQUE(4, "Cheque");

    companion object {
        fun fromCode(code: Int): PaymentMode = entries.firstOrNull { it.code == code } ?: CASH
    }
}

enum class CustomerFilter(val label: String) {
    ALL("All"),
    DUE("Due"),
    PAID("Paid"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

enum class PaymentTypeFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    UNPAID("Unpaid"),
    ADVANCE("Advance")
}

enum class CustomerStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive")
}

enum class DueDateFilter(val label: String) {
    ALL("All"),
    CURRENT_MONTH("Current Month"),
    LAST_MONTH("Last Month"),
    CUSTOM_RANGE("Custom Range")
}

enum class FollowUpFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    THIS_MONTH("This Month"),
    NOT_SET("Not Set")
}

enum class CustomerSort(val label: String) {
    NAME_ASC("Name A-Z"),
    BALANCE_DESC("Balance High-Low"),
    BILLING_NO("Billing No"),
    RECENTLY_BILLED("Recently Billed")
}

data class CustomerFilterState(
    val paymentType: PaymentTypeFilter = PaymentTypeFilter.ALL,
    val customerStatus: CustomerStatusFilter = CustomerStatusFilter.ALL,
    val dueDateFilter: DueDateFilter = DueDateFilter.ALL,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val selectedAreas: Set<String> = emptySet(),
    val followUpFilter: FollowUpFilter = FollowUpFilter.ALL,
    val paymentMode: PaymentMode? = null
) {
    val activeCategoryCount: Int
        get() {
            var count = 0
            if (paymentType != PaymentTypeFilter.ALL) count++
            if (customerStatus != CustomerStatusFilter.ALL) count++
            if (dueDateFilter != DueDateFilter.ALL) count++
            if (selectedAreas.isNotEmpty()) count++
            if (followUpFilter != FollowUpFilter.ALL) count++
            if (paymentMode != null) count++
            return count
        }
}

data class PlanFilterState(
    val channelType: String? = null, // null=All, "HD", "SD"
    val paymentType: String? = null, // null=All, "Pay", "FTA"
    val isPackage: Boolean? = null   // null=All, true=Package, false=Channel
) {
    val isActive: Boolean
        get() = channelType != null || paymentType != null || isPackage != null
}

data class Plan(
    val id: Long,
    val name: String,
    val description: String,
    val rate: Double,
    val gstPercent: Double,
    val active: Boolean,
    val subscriberCount: Int = 0,
    val channelType: String = "SD",   // "HD" or "SD"
    val paymentType: String = "Pay",  // "Pay" or "FTA"
    val isPackage: Boolean = true,    // true = Package/Bouquet, false = Channel
    val isHoliday: Boolean = false,
    val broadcaster: String = "",
    val genre: String = "",
    val productCode: String = ""
) {
    val rateWithGst: Double
        get() = BillingCalculator.withGst(rate, gstPercent)
}

data class Customer(
    val id: Long,
    val fullName: String,
    val billName: String,
    val mobile: String,
    val area: String,
    val address: String,
    val seqNo: String,
    val balanceAmount: Double,
    val lastBillDate: String,
    val lastBillAmount: Double,
    val lastPaymentTimestamp: String,
    val lastPaymentAmount: Double,
    val lastPaymentMode: String,
    val active: Boolean,
    val dueDate: String,
    val customerCode: String,
    val remark: String,
    val stbNumbers: String = "",
    val vcNumbers: String = "",
    val activePlanCount: Int = 0,
    val externalId: String = "",
    val mobile2: String = "",
    val followUpDate: String = "",
    val followUpComments: String = "",
    val securityDeposit: Double = 0.0,
    val gstNo: String = "",
    val isDeleted: Boolean = false,
    val deletedAt: String = "",
    val extraCharge: Double = 0.0,
    val statusDate: String = ""
)

data class SubscriptionItem(
    val id: Long,
    val customerId: Long,
    val productId: Long,
    val planName: String,
    val planRate: Double,
    val customRate: Double?,
    val gstPercent: Double,
    val qty: Double,
    val startDate: String,
    val endDate: String,
    val active: Boolean
) {
    val effectiveUnitRate: Double
        get() = customRate ?: planRate

    val monthlyTotal: Double
        get() = BillingCalculator.lineTotal(effectiveUnitRate, qty, gstPercent)
}

data class HardwareItem(
    val id: Long,
    val customerId: Long,
    val stbName: String,
    val stbNo: String,
    val cardNo: String,
    val macAddress: String,
    val membershipNo: String,
    val active: Boolean
)

data class LedgerEntry(
    val id: Long,
    val customerId: Long,
    val amount: Double,
    val isDebitIncreaseDue: Boolean,
    val date: String,
    val timestamp: String,
    val title: String,
    val comment: String,
    val isPayment: Boolean,
    val paymentMode: PaymentMode? = null,
    val discount: Double = 0.0
)

data class PaymentItem(
    val id: Long,
    val customerId: Long,
    val paidAmount: Double,
    val discount: Double,
    val totalSettled: Double,
    val mode: PaymentMode,
    val timestamp: String,
    val comment: String
)

data class CustomerDetail(
    val customer: Customer,
    val subscriptions: List<SubscriptionItem>,
    val hardware: List<HardwareItem>,
    val ledger: List<LedgerEntry>,
    val payments: List<PaymentItem>
)

data class AreaBreakdown(
    val area: String,
    val customerCount: Int,
    val activeCount: Int,
    val pendingDues: Double,
    val monthlyCollection: Double
)

data class DashboardMetrics(
    val totalPendingDues: Double = 0.0,
    val todayCollection: Double = 0.0,
    val monthlyCollection: Double = 0.0,
    val activeCustomers: Int = 0,
    val inactiveCustomers: Int = 0,
    val totalCustomers: Int = 0,
    val upcomingOrExpiredRenewals: Int = 0,
    val todayFollowUpsCount: Int = 0,
    val areaBreakdown: List<AreaBreakdown> = emptyList(),
    val pendingDueCustomers: List<Customer> = emptyList()
)

data class ReportsData(
    val todayCollection: Double = 0.0,
    val monthlyCollection: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val netMonthlyCollection: Double = 0.0,
    val totalPendingDues: Double = 0.0,
    val paymentModeBreakdown: Map<PaymentMode, Double> = emptyMap(),
    val areaBreakdown: List<AreaBreakdown> = emptyList(),
    val recentPayments: List<PaymentWithCustomer> = emptyList()
)

data class PaymentWithCustomer(
    val id: Long,
    val customerId: Long,
    val customerName: String,
    val area: String,
    val paidAmount: Double,
    val discount: Double,
    val mode: PaymentMode,
    val timestamp: String,
    val comment: String
)

data class Expense(
    val id: Long,
    val title: String,
    val category: String,
    val amount: Double,
    val date: String,
    val note: String
)

enum class ComplaintStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromLabel(label: String): ComplaintStatus =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: OPEN
    }
}

data class Complaint(
    val id: Long,
    val customerId: Long,
    val customerName: String,
    val customerMobile: String,
    val title: String,
    val description: String,
    val status: ComplaintStatus,
    val createdAt: String
)

enum class AgentPermission(val key: String, val label: String) {
    ADD_CUSTOMER("add_customer", "Add Customer"),
    EDIT_CUSTOMER("edit_customer", "Edit Customer"),
    DELETE_CUSTOMER("delete_customer", "Delete Customer"),
    EDIT_CUSTOMER_STATUS("customer_status", "Change Customer Status"),
    COLLECT_PAYMENT("KEY_COLLECT_PAYMEMT", "Collect Payment"),
    CHANGE_PAYMENT_DATE("KEY_CAN_CHANGE_PAYMENT_DATE", "Change Payment Date"),
    GENERATE_BILL("can_generate_bill", "Generate Bill"),
    EDIT_BILL("can_edit_bill", "Edit / Add-On Bill"),
    ADJUST_BALANCE("can_adjust_balance", "Adjust Balance"),
    DELETE_BALANCE("can_delete_bill_or_payment", "Delete Bill / Payment"),
    UPDATE_SUBSCRIPTION("update_sub", "Update Subscriptions"),
    CHANGE_BILLING_DATES("change_billing_dates", "Change Billing Dates"),
    ADD_PRODUCT("KEY_ADD_PRODUCT", "Add Plan / Product"),
    EDIT_PRODUCT_DETAILS("KEY_EDIT_PRODUCT_DETAILS", "Edit Plan Details"),
    EDIT_PRODUCT_RATE("KEY_EDIT_PRODUCT_RATE", "Edit Plan Rate"),
    DELETE_PRODUCT("KEY_DELETE_PRODUCT", "Delete Plan"),
    SHOW_MONTHLY_COLLECTION("KEY_SHOW_MONTHLY_COLLECTION", "View Monthly Collection"),
    MANAGE_EXPENSES("KEY_MANAGE_EXPENSES", "Manage Expenses")
}

data class CollectionAgent(
    val id: Long,
    val name: String,
    val phone: String,
    val pin: String,
    val active: Boolean,
    val permissions: Set<AgentPermission>
)

data class BusinessProfile(
    val businessName: String = "K-Bill Cable Network",
    val phone: String = "",
    val address: String = "",
    val gstNo: String = "",
    val upiId: String = "abgt@ybl",
    val bankName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val accountHolderName: String = "",
    val currencySymbol: String = "₹",
    val footerNote: String = "Thank you for your timely payment!"
) {
    val completionPercent: Int
        get() {
            val fields = listOf(businessName, phone, address, gstNo, upiId, bankName, accountNumber, ifscCode)
            val filled = fields.count { it.isNotBlank() }
            return ((filled * 100.0) / fields.size).toInt().coerceIn(0, 100)
        }
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    TELUGU("te", "తెలుగు");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class AppSettings(
    val defaultBillDay: Int = 1,
    val autoGstOnBills: Boolean = true,
    val reminderTemplate: String = "Dear {name}, your Cable TV due is {currency}{due}. Please pay at the earliest. - {business}",
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "",
    val languageCode: String = "en"
)

data class PlanSubscriberRow(
    val customerId: Long,
    val fullName: String,
    val area: String,
    val mobile: String,
    val qty: Double,
    val monthlyTotal: Double,
    val balanceAmount: Double,
    val active: Boolean
)

data class CollectionPaymentRow(
    val paymentId: Long,
    val customerId: Long,
    val customerName: String,
    val area: String,
    val paidAmount: Double,
    val discount: Double,
    val totalSettled: Double,
    val mode: PaymentMode,
    val timestamp: String,
    val collector: String,
    val comment: String
)

data class CollectionSummaryData(
    val todayTotal: Double = 0.0,
    val monthTotal: Double = 0.0,
    val totalCollected: Double = 0.0,
    val byMode: Map<PaymentMode, Double> = emptyMap(),
    val byCollector: Map<String, Double> = emptyMap(),
    val recentPayments: List<CollectionPaymentRow> = emptyList()
)

const val DEFAULT_WORKER_URL = "https://k-bill-sync.netrunnergames.workers.dev"

data class CloudSyncConfig(
    val workerUrl: String = DEFAULT_WORKER_URL,
    val authToken: String = "",
    val userEmail: String = "",
    val businessName: String = "",
    val lastSyncVersion: Long = 0L,
    val lastSyncAt: String = ""
) {
    val isSignedIn: Boolean get() = workerUrl.isNotBlank() && authToken.isNotBlank()
}

data class ImportSummary(
    val totalRows: Int,
    val customersCreated: Int,
    val customersUpdated: Int,
    val customersSkipped: Int,
    val plansCreated: Int,
    val subscriptionsCreated: Int,
    val hardwareLinked: Int,
    val areasCreated: Int,
    val paymentsImported: Int = 0,
    val paymentsSkippedDuplicate: Int = 0
) {
    val customersImported: Int get() = customersCreated + customersUpdated
}

object BillingCalculator {
    fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun withGst(rate: Double, gstPercent: Double): Double {
        if (rate <= 0.0) return 0.0
        val gst = if (gstPercent > 0.0) rate * (gstPercent / 100.0) else 0.0
        return round2(rate + gst)
    }

    fun lineTotal(unitRate: Double, qty: Double, gstPercent: Double, applyGst: Boolean = true): Double {
        val base = unitRate * (if (qty > 0.0) qty else 1.0)
        val gst = if (applyGst && gstPercent > 0.0) base * (gstPercent / 100.0) else 0.0
        return round2(base + gst)
    }

    fun formatCurrency(amount: Double, symbol: String = "₹"): String {
        val absVal = kotlin.math.abs(amount)
        val formatted = if (absVal % 1.0 == 0.0) {
            String.format(java.util.Locale.US, "%.0f", absVal)
        } else {
            String.format(java.util.Locale.US, "%.2f", absVal)
        }
        return if (amount < 0) "-$symbol$formatted" else "$symbol$formatted"
    }
}
