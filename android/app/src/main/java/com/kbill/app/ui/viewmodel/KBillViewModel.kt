package com.kbill.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kbill.app.data.AgentPermission
import com.kbill.app.data.AppSettings
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.CloudSyncClient
import com.kbill.app.data.CloudSyncConfig
import com.kbill.app.data.CollectionAgent
import com.kbill.app.data.CollectionSummaryData
import com.kbill.app.data.Complaint
import com.kbill.app.data.ComplaintStatus
import com.kbill.app.data.Customer
import com.kbill.app.data.CustomerDetail
import com.kbill.app.data.CustomerFilter
import com.kbill.app.data.CustomerFilterState
import com.kbill.app.data.CustomerSort
import com.kbill.app.data.CustomerStatusFilter
import com.kbill.app.data.DashboardMetrics
import com.kbill.app.data.Expense
import com.kbill.app.data.ImportSummary
import com.kbill.app.data.KBillDbHelper
import com.kbill.app.data.KBillImportField
import com.kbill.app.data.KBillPaymentImportField
import com.kbill.app.data.KBillRepository
import com.kbill.app.data.ParsedSheet
import com.kbill.app.data.PaymentMode
import com.kbill.app.data.PaymentTypeFilter
import com.kbill.app.data.Plan
import com.kbill.app.data.PlanFilterState
import com.kbill.app.data.PlanSubscriberRow
import com.kbill.app.data.ReportsData
import com.kbill.app.data.SpreadsheetParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class KBillUiState(
    val dashboard: DashboardMetrics = DashboardMetrics(),
    val plans: List<Plan> = emptyList(),
    val planQuery: String = "",
    val planFilter: PlanFilterState = PlanFilterState(),
    val allCustomers: List<Customer> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val deletedCustomers: List<Customer> = emptyList(),
    val customerQuery: String = "",
    val customerFilter: CustomerFilter = CustomerFilter.ALL,
    val customerFilterState: CustomerFilterState = CustomerFilterState(),
    val customerSort: CustomerSort = CustomerSort.NAME_ASC,
    val selectedAreaFilter: String? = null,
    val areas: List<String> = emptyList(),
    val selectedCustomerDetail: CustomerDetail? = null,
    val businessProfile: BusinessProfile = BusinessProfile(),
    val appSettings: AppSettings = AppSettings(),
    val expenses: List<Expense> = emptyList(),
    val complaints: List<Complaint> = emptyList(),
    val agents: List<CollectionAgent> = emptyList(),
    val activeRole: String = "OWNER",
    val cloudSyncConfig: CloudSyncConfig = CloudSyncConfig(),
    val reports: ReportsData = ReportsData(),
    val collectionSummary: CollectionSummaryData = CollectionSummaryData(),
    val isLoading: Boolean = false
) {
    val activeAgent: CollectionAgent?
        get() = if (activeRole.startsWith("AGENT:")) {
            val id = activeRole.removePrefix("AGENT:").toLongOrNull()
            agents.firstOrNull { it.id == id && it.active }
        } else null

    val activeRoleLabel: String
        get() = activeAgent?.let { "Agent: ${it.name}" } ?: "Owner"

    fun hasPermission(permission: AgentPermission): Boolean {
        val agent = activeAgent ?: return true // Owner has all permissions
        return permission in agent.permissions
    }
}

class KBillViewModel(application: Application) : AndroidViewModel(application) {

    private val dbHelper = KBillDbHelper(application.applicationContext)
    private val repo = KBillRepository(dbHelper)

    private val _uiState = MutableStateFlow(KBillUiState())
    val uiState: StateFlow<KBillUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages = _messages.asSharedFlow()

    init {
        refreshAll()
    }

    fun refreshAll(selectedCustomerId: Long? = _uiState.value.selectedCustomerDetail?.customer?.id) {
        viewModelScope.launch {
            val state = _uiState.value
            val loaded = withContext(Dispatchers.IO) {
                val dashboard = repo.getDashboardMetrics()
                val plans = repo.getPlans(state.planQuery, state.planFilter)
                val allCustomers = repo.getCustomersFiltered()
                val customers = repo.getCustomersFiltered(
                    query = state.customerQuery,
                    filterState = state.customerFilterState,
                    sort = state.customerSort
                )
                val deletedCustomers = repo.getDeletedCustomers()
                val areas = repo.getAreas()
                val profile = repo.getBusinessProfile()
                val settings = repo.getAppSettings()
                val expenses = repo.getExpenses()
                val complaints = repo.getComplaints()
                val agents = repo.getAgents()
                val activeRole = repo.getActiveRole()
                val cloudSync = repo.getCloudSyncConfig()
                val reports = repo.getReportsData()
                val collectionSummary = repo.getCollectionSummary()
                val detail = selectedCustomerId?.let { repo.getCustomerDetail(it) }
                state.copy(
                    dashboard = dashboard,
                    plans = plans,
                    allCustomers = allCustomers,
                    customers = customers,
                    deletedCustomers = deletedCustomers,
                    areas = areas,
                    businessProfile = profile,
                    appSettings = settings,
                    expenses = expenses,
                    complaints = complaints,
                    agents = agents,
                    activeRole = activeRole,
                    cloudSyncConfig = cloudSync,
                    reports = reports,
                    collectionSummary = collectionSummary,
                    selectedCustomerDetail = detail
                )
            }
            _uiState.value = loaded
        }
    }

    // region Search & Filters
    fun setPlanQuery(query: String) {
        _uiState.update { it.copy(planQuery = query) }
        reloadPlans()
    }

    fun setPlanFilter(filter: PlanFilterState) {
        _uiState.update { it.copy(planFilter = filter) }
        reloadPlans()
    }

    private fun reloadPlans() {
        viewModelScope.launch {
            val s = _uiState.value
            val plans = withContext(Dispatchers.IO) { repo.getPlans(s.planQuery, s.planFilter) }
            _uiState.update { it.copy(plans = plans) }
        }
    }

    fun setCustomerQuery(query: String) {
        _uiState.update { it.copy(customerQuery = query) }
        reloadCustomers()
    }

    fun setCustomerFilter(filter: CustomerFilter) {
        val nextFilterState = _uiState.value.customerFilterState.copy(
            paymentType = when (filter) {
                CustomerFilter.DUE -> PaymentTypeFilter.UNPAID
                CustomerFilter.PAID -> PaymentTypeFilter.PAID
                else -> PaymentTypeFilter.ALL
            },
            customerStatus = when (filter) {
                CustomerFilter.ACTIVE -> CustomerStatusFilter.ACTIVE
                CustomerFilter.INACTIVE -> CustomerStatusFilter.INACTIVE
                else -> CustomerStatusFilter.ALL
            }
        )
        _uiState.update { it.copy(customerFilter = filter, customerFilterState = nextFilterState) }
        reloadCustomers()
    }

    fun setCustomerFilterState(filterState: CustomerFilterState) {
        _uiState.update { it.copy(customerFilterState = filterState) }
        reloadCustomers()
    }

    fun setCustomerSort(sort: CustomerSort) {
        _uiState.update { it.copy(customerSort = sort) }
        reloadCustomers()
    }

    fun setAreaFilter(area: String?) {
        val areas = if (!area.isNullOrBlank()) setOf(area) else emptySet()
        _uiState.update {
            it.copy(
                selectedAreaFilter = area,
                customerFilterState = it.customerFilterState.copy(selectedAreas = areas)
            )
        }
        reloadCustomers()
    }

    private fun reloadCustomers() {
        viewModelScope.launch {
            val s = _uiState.value
            val list = withContext(Dispatchers.IO) {
                repo.getCustomersFiltered(s.customerQuery, s.customerFilterState, s.customerSort)
            }
            _uiState.update { it.copy(customers = list) }
        }
    }
    // endregion

    // region Plans
    fun savePlan(
        id: Long?,
        name: String,
        rate: Double,
        gst: Double,
        desc: String,
        active: Boolean,
        channelType: String = "SD",
        paymentType: String = "Pay",
        isPackage: Boolean = true,
        isHoliday: Boolean = false,
        broadcaster: String = "",
        genre: String = ""
    ) {
        runAction("Plan saved") {
            repo.upsertPlan(
                id = id,
                name = name,
                rate = rate,
                gstPercent = gst,
                description = desc,
                active = active,
                channelType = channelType,
                paymentType = paymentType,
                isPackage = isPackage,
                isHoliday = isHoliday,
                broadcaster = broadcaster,
                genre = genre
            )
        }
    }

    fun deletePlan(planId: Long) {
        runAction("Plan deleted") {
            repo.deletePlan(planId)
        }
    }

    fun deletePlans(planIds: List<Long>) {
        runAction("${planIds.size} plan(s) deleted") {
            repo.deletePlans(planIds)
        }
    }

    fun togglePlanHoliday(planId: Long, isHoliday: Boolean) {
        runAction(if (isHoliday) "Plan paused (Holiday)" else "Plan resumed") {
            repo.togglePlanHoliday(planId, isHoliday)
        }
    }
    // endregion

    // region Customers
    fun addCustomer(
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        stbNo: String,
        vcNo: String,
        openingBalance: Double,
        remark: String = ""
    ) {
        runAction("Customer added") {
            repo.addCustomer(fullName, mobile, area, address, seqNo, stbNo, vcNo, openingBalance, remark)
        }
    }

    fun openCustomerDetail(customerId: Long) {
        viewModelScope.launch {
            val detail = withContext(Dispatchers.IO) { repo.getCustomerDetail(customerId) }
            _uiState.update { it.copy(selectedCustomerDetail = detail) }
        }
    }

    fun clearSelectedCustomer() {
        _uiState.update { it.copy(selectedCustomerDetail = null) }
    }

    fun updateCustomer(
        customerId: Long,
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        dueDate: String,
        remark: String,
        billName: String = fullName
    ) {
        runAction("Customer updated") {
            repo.updateCustomer(customerId, fullName, mobile, area, address, seqNo, dueDate, remark, billName)
        }
    }

    fun updateCustomerFollowUp(customerId: Long, followUpDate: String, followUpComments: String) {
        runAction("Follow-up updated") {
            repo.updateCustomerFollowUp(customerId, followUpDate, followUpComments)
        }
    }

    fun toggleCustomerActive(
        customerId: Long,
        active: Boolean,
        reason: String = "",
        effectiveDate: String = ""
    ) {
        runAction(if (active) "Customer activated" else "Customer marked inactive") {
            repo.toggleCustomerActive(customerId, active, reason, effectiveDate)
        }
    }

    fun updateCustomerExtraCharge(customerId: Long, extraCharge: Double) {
        runAction("Extra charge updated") {
            repo.updateCustomerExtraCharge(customerId, extraCharge)
        }
    }

    suspend fun loadCustomersForPlan(planId: Long): List<PlanSubscriberRow> = withContext(Dispatchers.IO) {
        repo.getCustomersForPlan(planId)
    }

    fun bulkSubscribeArea(area: String, planId: Long, customRate: Double?, qty: Double) {
        viewModelScope.launch {
            try {
                val (added, skipped) = withContext(Dispatchers.IO) {
                    repo.bulkSubscribeArea(area, planId, customRate, qty)
                }
                refreshAll()
                _messages.emit("Area '$area': $added subscribed ($skipped already active)")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Bulk subscription failed")
            }
        }
    }

    fun moveToRecycleBin(customerId: Long, onMoved: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.softDeleteCustomer(customerId) }
                _uiState.update { it.copy(selectedCustomerDetail = null) }
                refreshAll(null)
                _messages.emit("Moved to Recycle Bin")
                onMoved()
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to move to Recycle Bin")
            }
        }
    }

    fun restoreCustomer(customerId: Long) {
        runAction("Customer restored") {
            repo.restoreCustomer(customerId)
        }
    }

    fun permanentlyDeleteCustomer(customerId: Long) {
        runAction("Customer permanently deleted") {
            repo.permanentlyDeleteCustomer(customerId)
        }
    }

    fun deleteCustomer(customerId: Long, onDeleted: () -> Unit) {
        moveToRecycleBin(customerId, onDeleted)
    }
    // endregion

    // region Customer Detail Actions
    fun addSubscription(customerId: Long, productId: Long, startDate: String, customRate: Double?) {
        runAction("Subscription added") {
            repo.addSubscription(customerId, productId, startDate, customRate)
        }
    }

    fun toggleSubscriptionActive(subscriptionId: Long, active: Boolean) {
        runAction(if (active) "Subscription activated" else "Subscription paused") {
            repo.toggleSubscriptionActive(subscriptionId, active)
        }
    }

    fun removeSubscription(subscriptionId: Long) {
        runAction("Subscription removed") {
            repo.removeSubscription(subscriptionId)
        }
    }

    fun saveHardware(
        id: Long?,
        customerId: Long,
        stbName: String,
        stbNo: String,
        cardNo: String,
        macAddress: String,
        active: Boolean
    ) {
        runAction("Hardware saved") {
            repo.upsertHardware(id, customerId, stbName, stbNo, cardNo, macAddress, active)
        }
    }

    fun deleteHardware(hardwareId: Long) {
        runAction("Hardware removed") {
            repo.deleteHardware(hardwareId)
        }
    }

    fun generateBillForCustomer(customerId: Long) {
        viewModelScope.launch {
            try {
                val amt = withContext(Dispatchers.IO) { repo.generateBillForCustomer(customerId) }
                refreshAll(customerId)
                val sym = _uiState.value.businessProfile.currencySymbol
                _messages.emit("Bill generated: ${BillingCalculator.formatCurrency(amt, sym)}")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Unable to generate bill")
            }
        }
    }

    fun generateMonthlyBillsForAll() {
        viewModelScope.launch {
            try {
                val (count, total) = withContext(Dispatchers.IO) { repo.generateMonthlyBillsForAllActive() }
                refreshAll()
                val sym = _uiState.value.businessProfile.currencySymbol
                if (count == 0) {
                    _messages.emit("No active customers with active plans found")
                } else {
                    _messages.emit("Generated $count bills (${BillingCalculator.formatCurrency(total, sym)})")
                }
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to generate monthly bills")
            }
        }
    }

    fun addOnBill(customerId: Long, amount: Double, reason: String) {
        runAction("Add-on bill added") {
            repo.addOnBill(customerId, amount, reason)
        }
    }

    fun adjustBalance(customerId: Long, amount: Double, isAddDue: Boolean, note: String) {
        runAction("Balance adjusted") {
            repo.adjustBalance(customerId, amount, isAddDue, note)
        }
    }

    fun recalculateBalance(customerId: Long) {
        viewModelScope.launch {
            try {
                val newBal = withContext(Dispatchers.IO) { repo.recalculateBalance(customerId) }
                refreshAll(customerId)
                val sym = _uiState.value.businessProfile.currencySymbol
                _messages.emit("Balance recalculated: ${BillingCalculator.formatCurrency(newBal, sym)}")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to recalculate balance")
            }
        }
    }

    fun deletePayment(customerId: Long, paymentId: Long) {
        viewModelScope.launch {
            try {
                val newBal = withContext(Dispatchers.IO) { repo.deletePayment(paymentId) }
                refreshAll(customerId)
                val sym = _uiState.value.businessProfile.currencySymbol
                _messages.emit("Payment deleted. New due: ${BillingCalculator.formatCurrency(newBal, sym)}")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to delete payment")
            }
        }
    }

    fun deleteLedgerEntry(customerId: Long, entryId: Long) {
        viewModelScope.launch {
            try {
                val newBal = withContext(Dispatchers.IO) { repo.deleteLedgerEntry(entryId) }
                refreshAll(customerId)
                val sym = _uiState.value.businessProfile.currencySymbol
                _messages.emit("Entry deleted. New due: ${BillingCalculator.formatCurrency(newBal, sym)}")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to delete entry")
            }
        }
    }

    fun collectPayment(
        customerId: Long,
        paidAmount: Double,
        discount: Double,
        mode: PaymentMode,
        date: String,
        note: String
    ) {
        viewModelScope.launch {
            try {
                val newBal = withContext(Dispatchers.IO) {
                    repo.collectPayment(customerId, paidAmount, discount, mode, date, note)
                }
                refreshAll()
                val sym = _uiState.value.businessProfile.currencySymbol
                _messages.emit("Payment recorded. New due: ${BillingCalculator.formatCurrency(newBal, sym)}")
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Failed to record payment")
            }
        }
    }
    // endregion

    // region Areas, Profile, Settings, Backup
    fun saveBusinessProfile(profile: BusinessProfile) {
        runAction("Business profile saved") {
            repo.saveBusinessProfile(profile)
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        runAction("Settings saved") {
            repo.saveAppSettings(settings)
        }
    }

    fun addArea(area: String) {
        runAction("Area added") {
            repo.addArea(area)
        }
    }

    fun renameArea(oldName: String, newName: String) {
        runAction("Area renamed") {
            repo.renameArea(oldName, newName)
        }
    }

    fun deleteArea(area: String) {
        runAction("Area removed") {
            repo.deleteArea(area)
        }
    }

    // region Expenses, Complaints, Agents
    fun saveExpense(id: Long?, title: String, category: String, amount: Double, date: String, note: String) {
        runAction("Expense saved") {
            repo.upsertExpense(id, title, category, amount, date, note)
        }
    }

    fun deleteExpense(expenseId: Long) {
        runAction("Expense deleted") {
            repo.deleteExpense(expenseId)
        }
    }

    fun addComplaint(customerId: Long, title: String, description: String) {
        runAction("Complaint raised") {
            repo.addComplaint(customerId, title, description)
        }
    }

    fun updateComplaintStatus(complaintId: Long, status: ComplaintStatus) {
        runAction("Complaint marked ${status.label}") {
            repo.updateComplaintStatus(complaintId, status)
        }
    }

    fun deleteComplaint(complaintId: Long) {
        runAction("Complaint deleted") {
            repo.deleteComplaint(complaintId)
        }
    }

    fun saveAgent(id: Long?, name: String, phone: String, pin: String, active: Boolean, permissions: Set<AgentPermission>) {
        runAction("Collection agent saved") {
            repo.upsertAgent(id, name, phone, pin, active, permissions)
        }
    }

    fun deleteAgent(agentId: Long) {
        runAction("Collection agent deleted") {
            repo.deleteAgent(agentId)
        }
    }

    fun switchRole(roleKey: String) {
        runAction(if (roleKey == "OWNER") "Switched to Owner" else "Switched to Collection Agent") {
            repo.setActiveRole(roleKey)
        }
    }
    // endregion

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        repo.exportBackupJson()
    }

    fun importBackupJson(json: String) {
        runAction("Backup restored successfully") {
            repo.importBackupJson(json)
        }
    }

    suspend fun parseSpreadsheet(uri: Uri, sheetName: String? = null): ParsedSheet = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        var displayName: String? = null
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) displayName = c.getString(0)
        }
        resolver.openInputStream(uri)?.use { stream ->
            SpreadsheetParser.parse(stream, displayName ?: uri.lastPathSegment, sheetName)
        } ?: throw IllegalStateException("Unable to open selected file")
    }

    suspend fun importSpreadsheet(
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillImportField, String>,
        replaceExisting: Boolean
    ): ImportSummary {
        val summary = withContext(Dispatchers.IO) {
            repo.importSpreadsheetRows(rows, columnMapping, replaceExisting)
        }
        refreshAll()
        _messages.emit(
            "Imported ${summary.customersImported} customers, ${summary.plansCreated} plans, ${summary.hardwareLinked} STBs"
        )
        return summary
    }

    suspend fun importPaymentSpreadsheet(
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillPaymentImportField, String>,
        adjustCustomerBalance: Boolean
    ): ImportSummary {
        val summary = withContext(Dispatchers.IO) {
            repo.importPaymentHistoryRows(rows, columnMapping, adjustCustomerBalance)
        }
        refreshAll()
        _messages.emit(
            "Imported ${summary.paymentsImported} payments (${summary.paymentsSkippedDuplicate} duplicates skipped)"
        )
        return summary
    }

    suspend fun exportCustomersCsv(): String = withContext(Dispatchers.IO) {
        repo.exportCustomersCsv()
    }
    // endregion

    // region Cloud Sync (Cloudflare Worker + Neon Postgres)
    suspend fun authenticateCloudSync(
        workerUrl: String,
        isRegister: Boolean,
        emailOrPhone: String,
        password: String,
        businessName: String
    ): Result<CloudSyncConfig> {
        val res = CloudSyncClient.authenticate(workerUrl, isRegister, emailOrPhone, password, businessName)
        res.onSuccess { cfg ->
            withContext(Dispatchers.IO) { repo.saveCloudSyncConfig(cfg) }
            refreshAll()
            _messages.emit("Connected to Neon Cloud Sync")
        }
        return res
    }

    fun syncCloudNow() {
        viewModelScope.launch {
            val res = CloudSyncClient.syncNow(repo)
            res.onSuccess { s ->
                refreshAll()
                _messages.emit("Synced: ${s.pushed} pushed, ${s.pulled} pulled (v${s.serverVersion})")
            }.onFailure { err ->
                _messages.emit("Sync failed: ${err.message ?: "Network error"}")
            }
        }
    }

    fun signOutCloudSync() {
        runAction("Signed out of Cloud Sync") {
            val cur = repo.getCloudSyncConfig()
            repo.saveCloudSyncConfig(CloudSyncConfig(workerUrl = cur.workerUrl))
        }
    }
    // endregion

    private fun runAction(successMessage: String, block: () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                refreshAll()
                _messages.emit(successMessage)
            } catch (e: Exception) {
                _messages.emit(e.message ?: "Operation failed")
            }
        }
    }
}
