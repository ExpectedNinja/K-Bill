package com.kbill.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbill.app.data.AgentPermission
import com.kbill.app.data.Customer
import com.kbill.app.data.CustomerFilterState
import com.kbill.app.data.CustomerSort
import com.kbill.app.data.FollowUpFilter
import com.kbill.app.data.KBillStrings
import com.kbill.app.data.PaymentItem
import com.kbill.app.data.PaymentTypeFilter
import com.kbill.app.data.Plan
import com.kbill.app.ui.components.InitialsAvatar
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.theme.RoseDue
import com.kbill.app.ui.viewmodel.KBillViewModel
import com.kbill.app.util.AppUpdateInfo
import com.kbill.app.util.AppUpdater
import kotlinx.coroutines.launch

// Exact Bix42 home_water.xml order: Plan, Customer, Summary, Action
enum class BottomTab(val label: String, val icon: ImageVector) {
    PLANS("Plan", Icons.Outlined.LiveTv),
    CUSTOMERS("Customer", Icons.Outlined.Group),
    SUMMARY("Summary", Icons.Outlined.Dashboard),
    ACTION("Action", Icons.Outlined.Bolt)
}

private enum class FullScreenRoute {
    NONE,
    REPORTS,
    EXPENSES,
    AGENTS,
    COMPLAINTS,
    RECYCLE_BIN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(viewModel: KBillViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(BottomTab.SUMMARY) }
    var fullScreenRoute by remember { mutableStateOf(FullScreenRoute.NONE) }
    var complaintsCustomer by remember { mutableStateOf<Customer?>(null) }

    // TopBar states
    var showCustomerSearch by remember { mutableStateOf(false) }
    var showCustomerFilterSheet by remember { mutableStateOf(false) }
    var showCustomerSortMenu by remember { mutableStateOf(false) }
    var showPlanSearch by remember { mutableStateOf(false) }
    var showPlanFilterSheet by remember { mutableStateOf(false) }
    var planSelectionMode by remember { mutableStateOf(false) }
    var selectedPlanIds by remember { mutableStateOf(setOf<Long>()) }
    var showNotifications by remember { mutableStateOf(false) }

    // App lock state
    var isUnlocked by remember { mutableStateOf(false) }

    // Sheet & dialog states
    var showAddCustomer by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showPlanSheet by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<Plan?>(null) }
    var collectPaymentFor by remember { mutableStateOf<Customer?>(null) }
    var showCollectPicker by remember { mutableStateOf(false) }
    var showBillAllConfirm by remember { mutableStateOf(false) }
    var showBusinessProfile by remember { mutableStateOf(false) }
    var showManageAreas by remember { mutableStateOf(false) }
    var showBackupRestore by remember { mutableStateOf(false) }
    var showExcelImport by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAppUpdater by remember { mutableStateOf(false) }
    var startupUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showCloudSync by remember { mutableStateOf(false) }
    var showAddExpenseQuick by remember { mutableStateOf(false) }
    var selectedPlanForSubscribers by remember { mutableStateOf<Plan?>(null) }
    var showAreaBulkSubscribe by remember { mutableStateOf(false) }
    var showCollectionSummary by remember { mutableStateOf(false) }
    var thermalPrintTarget by remember { mutableStateOf<Pair<Customer, PaymentItem>?>(null) }
    val str = KBillStrings.forCode(state.appSettings.languageCode)

    LaunchedEffect(Unit) {
        AppUpdater.checkForUpdate(context).onSuccess { info ->
            if (info.available && info.isNewerVersion) {
                startupUpdateInfo = info
                showAppUpdater = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun requirePerm(perm: AgentPermission, action: () -> Unit) {
        if (state.hasPermission(perm)) {
            action()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Permission denied for ${state.activeRoleLabel}: ${perm.label}")
            }
        }
    }

    if (state.appSettings.appLockEnabled && state.appSettings.appLockPin.isNotBlank() && !isUnlocked) {
        AppLockOverlay(
            expectedPin = state.appSettings.appLockPin,
            onUnlocked = { isUnlocked = true }
        )
        return
    }

    val selectedDetail = state.selectedCustomerDetail
    if (fullScreenRoute != FullScreenRoute.NONE) {
        BackHandler {
            fullScreenRoute = FullScreenRoute.NONE
            complaintsCustomer = null
        }
        Box(modifier = Modifier.fillMaxSize()) {
            when (fullScreenRoute) {
                FullScreenRoute.REPORTS -> ReportsScreen(
                    reports = state.reports,
                    currencySymbol = state.businessProfile.currencySymbol,
                    showMonthlyCollection = state.hasPermission(AgentPermission.SHOW_MONTHLY_COLLECTION),
                    onAreaClick = { area ->
                        viewModel.setCustomerFilterState(CustomerFilterState(selectedAreas = setOf(area)))
                        fullScreenRoute = FullScreenRoute.NONE
                        currentTab = BottomTab.CUSTOMERS
                    },
                    onBack = { fullScreenRoute = FullScreenRoute.NONE }
                )
                FullScreenRoute.EXPENSES -> ExpensesScreen(
                    expenses = state.expenses,
                    currencySymbol = state.businessProfile.currencySymbol,
                    canManage = state.hasPermission(AgentPermission.MANAGE_EXPENSES),
                    onSaveExpense = viewModel::saveExpense,
                    onDeleteExpense = viewModel::deleteExpense,
                    onBack = { fullScreenRoute = FullScreenRoute.NONE }
                )
                FullScreenRoute.AGENTS -> AgentsScreen(
                    agents = state.agents,
                    activeRole = state.activeRole,
                    onSwitchRole = viewModel::switchRole,
                    onSaveAgent = viewModel::saveAgent,
                    onDeleteAgent = viewModel::deleteAgent,
                    onBack = { fullScreenRoute = FullScreenRoute.NONE }
                )
                FullScreenRoute.COMPLAINTS -> ComplaintsScreen(
                    complaints = state.complaints,
                    customers = state.allCustomers,
                    preselectedCustomer = complaintsCustomer,
                    onAddComplaint = viewModel::addComplaint,
                    onUpdateStatus = viewModel::updateComplaintStatus,
                    onDeleteComplaint = viewModel::deleteComplaint,
                    onBack = {
                        fullScreenRoute = FullScreenRoute.NONE
                        complaintsCustomer = null
                    }
                )
                FullScreenRoute.RECYCLE_BIN -> RecycleBinScreen(
                    deletedCustomers = state.deletedCustomers,
                    currencySymbol = state.businessProfile.currencySymbol,
                    onRestore = { id ->
                        requirePerm(AgentPermission.ADD_CUSTOMER) {
                            viewModel.restoreCustomer(id)
                        }
                    },
                    onPermanentDelete = { id ->
                        requirePerm(AgentPermission.DELETE_CUSTOMER) {
                            viewModel.permanentlyDeleteCustomer(id)
                        }
                    },
                    onBack = { fullScreenRoute = FullScreenRoute.NONE }
                )
                FullScreenRoute.NONE -> {}
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
    } else if (selectedDetail != null) {
        BackHandler {
            viewModel.clearSelectedCustomer()
        }
        Box(modifier = Modifier.fillMaxSize()) {
            CustomerDetailScreen(
                detail = selectedDetail,
                plans = state.plans,
                profile = state.businessProfile,
                settings = state.appSettings,
                canChangeBillingDates = state.hasPermission(AgentPermission.CHANGE_BILLING_DATES),
                onBack = { viewModel.clearSelectedCustomer() },
                onToggleActive = { active ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER_STATUS) {
                        viewModel.toggleCustomerActive(selectedDetail.customer.id, active)
                    }
                },
                onToggleActiveWithReason = { active, reason, effDate ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER_STATUS) {
                        viewModel.toggleCustomerActive(selectedDetail.customer.id, active, reason, effDate)
                    }
                },
                onUpdateExtraCharge = { extra ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER) {
                        viewModel.updateCustomerExtraCharge(selectedDetail.customer.id, extra)
                    }
                },
                onPrintThermalReceipt = { pay ->
                    thermalPrintTarget = selectedDetail.customer to pay
                },
                onEditCustomer = {
                    requirePerm(AgentPermission.EDIT_CUSTOMER) {
                        editingCustomer = selectedDetail.customer
                    }
                },
                onDeleteCustomer = {
                    requirePerm(AgentPermission.DELETE_CUSTOMER) {
                        viewModel.moveToRecycleBin(selectedDetail.customer.id) {}
                    }
                },
                onCollectPayment = {
                    requirePerm(AgentPermission.COLLECT_PAYMENT) {
                        collectPaymentFor = selectedDetail.customer
                        showCollectPicker = true
                    }
                },
                onAddSubscription = { productId, startDate, customRate ->
                    requirePerm(AgentPermission.UPDATE_SUBSCRIPTION) {
                        viewModel.addSubscription(selectedDetail.customer.id, productId, startDate, customRate)
                    }
                },
                onToggleSubscription = { subId, active ->
                    requirePerm(AgentPermission.UPDATE_SUBSCRIPTION) {
                        viewModel.toggleSubscriptionActive(subId, active)
                    }
                },
                onRemoveSubscription = { subId ->
                    requirePerm(AgentPermission.UPDATE_SUBSCRIPTION) {
                        viewModel.removeSubscription(subId)
                    }
                },
                onSaveHardware = { id, stbName, stbNo, cardNo, mac, active ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER) {
                        viewModel.saveHardware(id, selectedDetail.customer.id, stbName, stbNo, cardNo, mac, active)
                    }
                },
                onDeleteHardware = { hwId ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER) {
                        viewModel.deleteHardware(hwId)
                    }
                },
                onGenerateBill = {
                    requirePerm(AgentPermission.GENERATE_BILL) {
                        viewModel.generateBillForCustomer(selectedDetail.customer.id)
                    }
                },
                onAddOnBill = { amount, reason ->
                    requirePerm(AgentPermission.EDIT_BILL) {
                        viewModel.addOnBill(selectedDetail.customer.id, amount, reason)
                    }
                },
                onAdjustBalance = { amount, isAddDue, note ->
                    requirePerm(AgentPermission.ADJUST_BALANCE) {
                        viewModel.adjustBalance(selectedDetail.customer.id, amount, isAddDue, note)
                    }
                },
                onRecalculateBalance = {
                    requirePerm(AgentPermission.ADJUST_BALANCE) {
                        viewModel.recalculateBalance(selectedDetail.customer.id)
                    }
                },
                onDeletePayment = { paymentId ->
                    requirePerm(AgentPermission.DELETE_BALANCE) {
                        viewModel.deletePayment(selectedDetail.customer.id, paymentId)
                    }
                },
                onDeleteLedgerEntry = { entryId ->
                    requirePerm(AgentPermission.DELETE_BALANCE) {
                        viewModel.deleteLedgerEntry(selectedDetail.customer.id, entryId)
                    }
                },
                onUpdateFollowUp = { date, comment ->
                    requirePerm(AgentPermission.EDIT_CUSTOMER) {
                        viewModel.updateCustomerFollowUp(selectedDetail.customer.id, date, comment)
                    }
                },
                onOpenComplaints = {
                    complaintsCustomer = selectedDetail.customer
                    fullScreenRoute = FullScreenRoute.COMPLAINTS
                }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            )
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(300.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    drawerContentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = state.businessProfile.businessName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.businessProfile.phone.isNotBlank()) {
                                    Text(
                                        text = state.businessProfile.phone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            InitialsAvatar(
                                name = state.businessProfile.businessName,
                                size = 50.dp
                            )
                        }
                        StatusPill(
                            text = state.activeRoleLabel,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(6.dp))

                    val drawerItemColors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        @Composable
                        fun DrawerEntry(label: String, icon: ImageVector, onClick: () -> Unit) {
                            NavigationDrawerItem(
                                label = { Text(label) },
                                icon = { Icon(icon, contentDescription = null) },
                                selected = false,
                                shape = RoundedCornerShape(14.dp),
                                colors = drawerItemColors,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onClick()
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
                            )
                        }

                        DrawerEntry("Profile & Bank/UPI", Icons.Outlined.Business) { showBusinessProfile = true }
                        DrawerEntry("Collection Summary", Icons.Outlined.Payments) { showCollectionSummary = true }
                        DrawerEntry(str.reports, Icons.Outlined.Analytics) { fullScreenRoute = FullScreenRoute.REPORTS }
                        DrawerEntry(str.expenses, Icons.Outlined.Receipt) { fullScreenRoute = FullScreenRoute.EXPENSES }
                        DrawerEntry("Collection Agents (RBAC)", Icons.Outlined.Security) { fullScreenRoute = FullScreenRoute.AGENTS }
                        DrawerEntry("Complaints", Icons.Outlined.ReportProblem) {
                            complaintsCustomer = null
                            fullScreenRoute = FullScreenRoute.COMPLAINTS
                        }
                        DrawerEntry("${str.recycleBin} (${state.deletedCustomers.size})", Icons.Outlined.DeleteSweep) {
                            fullScreenRoute = FullScreenRoute.RECYCLE_BIN
                        }
                        DrawerEntry("Areas / Routes", Icons.Outlined.LocationOn) { showManageAreas = true }
                        DrawerEntry("Area-Wise Bulk Subscription", Icons.Outlined.Group) { showAreaBulkSubscribe = true }
                        DrawerEntry("Import Excel (.xlsx) / CSV", Icons.Outlined.TableView) { showExcelImport = true }
                        DrawerEntry("Backup & Restore (JSON/CSV)", Icons.Outlined.Backup) { showBackupRestore = true }
                        DrawerEntry(str.cloudSync, Icons.Outlined.CloudSync) { showCloudSync = true }
                        DrawerEntry("Check for App Update (OTA)", Icons.Outlined.SystemUpdate) { showAppUpdater = true }
                        DrawerEntry(str.settings, Icons.Outlined.Settings) { showSettings = true }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = if (state.appSettings.amoledDarkMode) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                                titleContentColor = if (state.appSettings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White,
                                navigationIconContentColor = if (state.appSettings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White,
                                actionIconContentColor = if (state.appSettings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White
                            ),
                            title = {
                                val title = if (currentTab == BottomTab.SUMMARY) {
                                    state.businessProfile.businessName
                                } else {
                                    currentTab.label
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Menu")
                                }
                            },
                            actions = {
                                when (currentTab) {
                                    BottomTab.PLANS -> {
                                        if (planSelectionMode) {
                                            IconButton(onClick = {
                                                selectedPlanIds = if (selectedPlanIds.size == state.plans.size) {
                                                    emptySet()
                                                } else {
                                                    state.plans.map { it.id }.toSet()
                                                }
                                            }) {
                                                Icon(Icons.Outlined.SelectAll, contentDescription = "Select All")
                                            }
                                            IconButton(
                                                enabled = selectedPlanIds.isNotEmpty(),
                                                onClick = {
                                                    requirePerm(AgentPermission.DELETE_PRODUCT) {
                                                        viewModel.deletePlans(selectedPlanIds.toList())
                                                        selectedPlanIds = emptySet()
                                                        planSelectionMode = false
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Bulk Delete", tint = RoseDue)
                                            }
                                            IconButton(onClick = {
                                                planSelectionMode = false
                                                selectedPlanIds = emptySet()
                                            }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Done")
                                            }
                                        } else {
                                            IconButton(onClick = { showPlanSearch = !showPlanSearch }) {
                                                Icon(Icons.Outlined.Search, contentDescription = "Search Plans")
                                            }
                                            IconButton(onClick = { showPlanFilterSheet = true }) {
                                                Icon(Icons.Outlined.FilterList, contentDescription = "Filter Plans")
                                            }
                                            IconButton(onClick = { planSelectionMode = true }) {
                                                Icon(Icons.Outlined.Checklist, contentDescription = "Select Plans")
                                            }
                                        }
                                    }
                                    BottomTab.CUSTOMERS -> {
                                        IconButton(onClick = { showCustomerSearch = !showCustomerSearch }) {
                                            Icon(Icons.Outlined.Search, contentDescription = "Search Customers")
                                        }
                                        Box {
                                            IconButton(onClick = { showCustomerSortMenu = true }) {
                                                Icon(Icons.Outlined.SwapVert, contentDescription = "Sort Customers")
                                            }
                                            DropdownMenu(
                                                expanded = showCustomerSortMenu,
                                                onDismissRequest = { showCustomerSortMenu = false },
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                CustomerSort.entries.forEach { sortOpt ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                sortOpt.label,
                                                                fontWeight = if (state.customerSort == sortOpt) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                        },
                                                        onClick = {
                                                            viewModel.setCustomerSort(sortOpt)
                                                            showCustomerSortMenu = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(onClick = { showCustomerFilterSheet = true }) {
                                            Icon(Icons.Outlined.FilterList, contentDescription = "6-Category Filter")
                                        }
                                        IconButton(onClick = { showNotifications = true }) {
                                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                                        }
                                    }
                                    BottomTab.SUMMARY -> {
                                        IconButton(onClick = { showNotifications = true }) {
                                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                                        }
                                        IconButton(onClick = { viewModel.refreshAll() }) {
                                            Icon(Icons.Outlined.Sync, contentDescription = "Sync / Refresh")
                                        }
                                    }
                                    BottomTab.ACTION -> {}
                                }
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            thickness = 0.75.dp
                        )
                    }
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            thickness = 0.75.dp
                        )
                        NavigationBar(
                            containerColor = if (state.appSettings.amoledDarkMode) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                            tonalElevation = 0.dp
                        ) {
                            val navItemColors = if (state.appSettings.amoledDarkMode) {
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                    selectedTextColor = MaterialTheme.colorScheme.tertiary,
                                    indicatorColor = Color.White.copy(alpha = 0.14f),
                                    unselectedIconColor = Color.White.copy(alpha = 0.78f),
                                    unselectedTextColor = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            BottomTab.entries.forEach { tab ->
                                val tabLabel = when (tab) {
                                    BottomTab.PLANS -> str.tabPlan
                                    BottomTab.CUSTOMERS -> str.tabCustomer
                                    BottomTab.SUMMARY -> str.tabSummary
                                    BottomTab.ACTION -> str.tabAction
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tabLabel) },
                                    label = {
                                        Text(
                                            text = tabLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (currentTab == tab) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    colors = navItemColors
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val sym = state.businessProfile.currencySymbol
                    when (currentTab) {
                        BottomTab.PLANS -> PlansScreen(
                            plans = state.plans,
                            query = state.planQuery,
                            showSearchBar = showPlanSearch,
                            planFilter = state.planFilter,
                            selectionMode = planSelectionMode,
                            selectedIds = selectedPlanIds,
                            showFilterSheet = showPlanFilterSheet,
                            currencySymbol = sym,
                            onDismissFilterSheet = { showPlanFilterSheet = false },
                            onQueryChange = viewModel::setPlanQuery,
                            onFilterChange = viewModel::setPlanFilter,
                            onToggleSelect = { id ->
                                selectedPlanIds = if (id in selectedPlanIds) selectedPlanIds - id else selectedPlanIds + id
                            },
                            onAddPlan = {
                                requirePerm(AgentPermission.ADD_PRODUCT) {
                                    editingPlan = null
                                    showPlanSheet = true
                                }
                            },
                            onEditPlan = { plan ->
                                requirePerm(AgentPermission.EDIT_PRODUCT_DETAILS) {
                                    editingPlan = plan
                                    showPlanSheet = true
                                }
                            },
                            onDeletePlan = { plan ->
                                requirePerm(AgentPermission.DELETE_PRODUCT) {
                                    viewModel.deletePlan(plan.id)
                                }
                            },
                            onToggleHoliday = { plan ->
                                requirePerm(AgentPermission.EDIT_PRODUCT_DETAILS) {
                                    viewModel.togglePlanHoliday(plan.id, !plan.isHoliday)
                                }
                            },
                            onViewSubscribers = { plan ->
                                selectedPlanForSubscribers = plan
                            }
                        )
                        BottomTab.CUSTOMERS -> CustomersScreen(
                            customers = state.customers,
                            query = state.customerQuery,
                            showSearchBar = showCustomerSearch,
                            filterState = state.customerFilterState,
                            activeSort = state.customerSort,
                            areas = state.areas,
                            currencySymbol = sym,
                            showFilterSheet = showCustomerFilterSheet,
                            onDismissFilterSheet = { showCustomerFilterSheet = false },
                            onOpenFilterSheet = { showCustomerFilterSheet = true },
                            onQueryChange = viewModel::setCustomerQuery,
                            onFilterStateChange = viewModel::setCustomerFilterState,
                            onSortChange = viewModel::setCustomerSort,
                            onAddCustomer = {
                                requirePerm(AgentPermission.ADD_CUSTOMER) {
                                    showAddCustomer = true
                                }
                            },
                            onCustomerClick = { viewModel.openCustomerDetail(it.id) }
                        )
                        BottomTab.SUMMARY -> SummaryScreen(
                            metrics = state.dashboard,
                            currencySymbol = sym,
                            activeRoleLabel = state.activeRoleLabel,
                            showMonthlyCollection = state.hasPermission(AgentPermission.SHOW_MONTHLY_COLLECTION),
                            onCollectPayment = {
                                requirePerm(AgentPermission.COLLECT_PAYMENT) {
                                    collectPaymentFor = null
                                    showCollectPicker = true
                                }
                            },
                            onQuickCollectCustomer = { cust ->
                                requirePerm(AgentPermission.COLLECT_PAYMENT) {
                                    collectPaymentFor = cust
                                    showCollectPicker = true
                                }
                            },
                            onAddCustomer = {
                                requirePerm(AgentPermission.ADD_CUSTOMER) {
                                    showAddCustomer = true
                                }
                            },
                            onGenerateMonthlyBills = {
                                requirePerm(AgentPermission.GENERATE_BILL) {
                                    showBillAllConfirm = true
                                }
                            },
                            onCustomerClick = { viewModel.openCustomerDetail(it.id) },
                            onOpenReports = { fullScreenRoute = FullScreenRoute.REPORTS },
                            onFilterPendingDues = {
                                viewModel.setCustomerFilterState(CustomerFilterState(paymentType = PaymentTypeFilter.UNPAID))
                                currentTab = BottomTab.CUSTOMERS
                            },
                            onFilterAllCustomers = {
                                viewModel.setCustomerFilterState(CustomerFilterState())
                                currentTab = BottomTab.CUSTOMERS
                            },
                            onFilterFollowUpsToday = {
                                viewModel.setCustomerFilterState(CustomerFilterState(followUpFilter = FollowUpFilter.TODAY))
                                currentTab = BottomTab.CUSTOMERS
                            },
                            onOpenRenewals = { showNotifications = true },
                            onAreaClick = { area ->
                                viewModel.setCustomerFilterState(CustomerFilterState(selectedAreas = setOf(area)))
                                currentTab = BottomTab.CUSTOMERS
                            },
                            onSyncNow = {
                                if (state.cloudSyncConfig.isSignedIn) {
                                    viewModel.syncCloudNow()
                                } else {
                                    showCloudSync = true
                                }
                            }
                        )
                        BottomTab.ACTION -> ActionScreen(
                            profileCompletionPercent = state.businessProfile.completionPercent,
                            onAddCustomer = {
                                requirePerm(AgentPermission.ADD_CUSTOMER) {
                                    showAddCustomer = true
                                }
                            },
                            onAddPlan = {
                                requirePerm(AgentPermission.ADD_PRODUCT) {
                                    editingPlan = null
                                    showPlanSheet = true
                                }
                            },
                            onCollectPayment = {
                                requirePerm(AgentPermission.COLLECT_PAYMENT) {
                                    collectPaymentFor = null
                                    showCollectPicker = true
                                }
                            },
                            onGenerateMonthlyBills = {
                                requirePerm(AgentPermission.GENERATE_BILL) {
                                    showBillAllConfirm = true
                                }
                            },
                            onAddExpense = {
                                requirePerm(AgentPermission.MANAGE_EXPENSES) {
                                    showAddExpenseQuick = true
                                }
                            },
                            onBankAndUpi = { showBusinessProfile = true },
                            onImportExcel = { showExcelImport = true },
                            onOpenReports = { fullScreenRoute = FullScreenRoute.REPORTS }
                        )
                    }
                }
            }
        }
    }

    // Shared Sheets & Dialogs
    if (showNotifications) {
        NotificationsDialog(
            customers = state.allCustomers,
            currencySymbol = state.businessProfile.currencySymbol,
            onDismiss = { showNotifications = false },
            onCustomerClick = { viewModel.openCustomerDetail(it.id) }
        )
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            areas = state.areas,
            currencySymbol = state.businessProfile.currencySymbol,
            onDismiss = { showAddCustomer = false },
            onSave = { name, phone, area, address, seq, stb, vc, openBal ->
                viewModel.addCustomer(name, phone, area, address, seq, stb, vc, openBal)
                showAddCustomer = false
            }
        )
    }

    editingCustomer?.let { cust ->
        EditCustomerDialog(
            customer = cust,
            areas = state.areas,
            canChangeBillingDates = state.hasPermission(AgentPermission.CHANGE_BILLING_DATES),
            onDismiss = { editingCustomer = null },
            onSave = { name, phone, area, address, seq, dueDate, remark, billName ->
                viewModel.updateCustomer(cust.id, name, phone, area, address, seq, dueDate, remark, billName)
                editingCustomer = null
            }
        )
    }

    if (showPlanSheet) {
        AddEditPlanDialog(
            existing = editingPlan,
            currencySymbol = state.businessProfile.currencySymbol,
            canEditRate = state.hasPermission(AgentPermission.EDIT_PRODUCT_RATE),
            onDismiss = { showPlanSheet = false },
            onSave = { id, name, rate, gst, desc, active, chType, payType, isPkg, isHol ->
                viewModel.savePlan(
                    id = id,
                    name = name,
                    rate = rate,
                    gst = gst,
                    desc = desc,
                    active = active,
                    channelType = chType,
                    paymentType = payType,
                    isPackage = isPkg,
                    isHoliday = isHol
                )
                showPlanSheet = false
            }
        )
    }

    if (showCollectPicker) {
        CollectPaymentDialog(
            customers = state.allCustomers,
            preselectedCustomer = collectPaymentFor,
            currencySymbol = state.businessProfile.currencySymbol,
            canChangePaymentDate = state.hasPermission(AgentPermission.CHANGE_PAYMENT_DATE),
            onDismiss = { showCollectPicker = false },
            onConfirm = { custId, paid, disc, mode, date, note ->
                viewModel.collectPayment(custId, paid, disc, mode, date, note)
                showCollectPicker = false
            }
        )
    }

    if (showBillAllConfirm) {
        AlertDialog(
            onDismissRequest = { showBillAllConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Generate Monthly Bills") },
            text = { Text("Generate monthly bills for all active customers with active Cable TV plan subscriptions?") },
            confirmButton = {
                Button(onClick = {
                    showBillAllConfirm = false
                    viewModel.generateMonthlyBillsForAll()
                }) {
                    Text("Generate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBillAllConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddExpenseQuick) {
        AddEditExpenseDialog(
            existing = null,
            currencySymbol = state.businessProfile.currencySymbol,
            onDismiss = { showAddExpenseQuick = false },
            onSave = { id, title, cat, amt, date, note ->
                viewModel.saveExpense(id, title, cat, amt, date, note)
                showAddExpenseQuick = false
            }
        )
    }

    if (showBusinessProfile) {
        BusinessProfileDialog(
            profile = state.businessProfile,
            onDismiss = { showBusinessProfile = false },
            onSave = {
                viewModel.saveBusinessProfile(it)
                showBusinessProfile = false
            }
        )
    }

    if (showManageAreas) {
        ManageAreasDialog(
            areas = state.areas,
            onDismiss = { showManageAreas = false },
            onAddArea = viewModel::addArea,
            onDeleteArea = viewModel::deleteArea
        )
    }

    if (showBackupRestore) {
        BackupRestoreDialog(
            onDismiss = { showBackupRestore = false },
            onExportJson = viewModel::exportBackupJson,
            onImportJson = viewModel::importBackupJson,
            onExportCsv = viewModel::exportCustomersCsv,
            onOpenExcelImport = {
                showBackupRestore = false
                showExcelImport = true
            }
        )
    }

    if (showExcelImport) {
        ExcelImportSheet(
            onDismiss = { showExcelImport = false },
            onParseFile = viewModel::parseSpreadsheet,
            onImportRows = viewModel::importSpreadsheet,
            onImportPaymentRows = viewModel::importPaymentSpreadsheet
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = state.appSettings,
            onDismiss = { showSettings = false },
            onSave = {
                viewModel.saveAppSettings(it)
                showSettings = false
            }
        )
    }

    if (showAppUpdater) {
        AppUpdateDialog(
            preloadedUpdate = startupUpdateInfo,
            onDismiss = {
                showAppUpdater = false
                startupUpdateInfo = null
            }
        )
    }

    if (showCloudSync) {
        CloudSyncDialog(
            config = state.cloudSyncConfig,
            businessNameDefault = state.businessProfile.businessName,
            onAuthenticate = viewModel::authenticateCloudSync,
            onSyncNow = viewModel::syncCloudNow,
            onSignOut = viewModel::signOutCloudSync,
            onDismiss = { showCloudSync = false }
        )
    }

    selectedPlanForSubscribers?.let { targetPlan ->
        PlanSubscribersDialog(
            plan = targetPlan,
            currencySymbol = state.businessProfile.currencySymbol,
            onLoadSubscribers = viewModel::loadCustomersForPlan,
            onCustomerClick = { custId -> viewModel.openCustomerDetail(custId) },
            onDismiss = { selectedPlanForSubscribers = null }
        )
    }

    if (showAreaBulkSubscribe) {
        AreaBulkSubscribeDialog(
            areas = state.areas,
            plans = state.plans,
            currencySymbol = state.businessProfile.currencySymbol,
            onConfirm = viewModel::bulkSubscribeArea,
            onDismiss = { showAreaBulkSubscribe = false }
        )
    }

    if (showCollectionSummary) {
        CollectionSummaryDialog(
            data = state.collectionSummary,
            currencySymbol = state.businessProfile.currencySymbol,
            onCustomerClick = { custId -> viewModel.openCustomerDetail(custId) },
            onDismiss = { showCollectionSummary = false }
        )
    }

    thermalPrintTarget?.let { (cust, pay) ->
        ThermalPrintDialog(
            customer = cust,
            payment = pay,
            profile = state.businessProfile,
            onDismiss = { thermalPrintTarget = null }
        )
    }
}
