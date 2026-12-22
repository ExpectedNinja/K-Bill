package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbill.app.data.AppSettings
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.CustomerDetail
import com.kbill.app.data.HardwareItem
import com.kbill.app.data.PaymentItem
import com.kbill.app.data.Plan
import com.kbill.app.ui.components.InitialsAvatar
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.components.kbillTextFieldColors
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.RoseDue
import com.kbill.app.util.IntentHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CustomerDetailScreen(
    detail: CustomerDetail,
    plans: List<Plan>,
    profile: BusinessProfile,
    settings: AppSettings,
    canChangeBillingDates: Boolean = true,
    onBack: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onToggleActiveWithReason: (active: Boolean, reason: String, effectiveDate: String) -> Unit = { a, _, _ -> onToggleActive(a) },
    onUpdateExtraCharge: (Double) -> Unit = {},
    onPrintThermalReceipt: (PaymentItem) -> Unit = {},
    onEditCustomer: () -> Unit,
    onDeleteCustomer: () -> Unit,
    onCollectPayment: () -> Unit,
    onAddSubscription: (productId: Long, startDate: String, customRate: Double?) -> Unit,
    onToggleSubscription: (subscriptionId: Long, active: Boolean) -> Unit,
    onRemoveSubscription: (subscriptionId: Long) -> Unit,
    onSaveHardware: (id: Long?, stbName: String, stbNo: String, cardNo: String, mac: String, active: Boolean) -> Unit,
    onDeleteHardware: (Long) -> Unit,
    onGenerateBill: () -> Unit,
    onAddOnBill: (amount: Double, reason: String) -> Unit,
    onAdjustBalance: (amount: Double, isAddDue: Boolean, note: String) -> Unit,
    onRecalculateBalance: () -> Unit,
    onDeletePayment: (Long) -> Unit,
    onDeleteLedgerEntry: (Long) -> Unit,
    onUpdateFollowUp: (followUpDate: String, followUpComments: String) -> Unit,
    onOpenComplaints: () -> Unit
) {
    val context = LocalContext.current
    val customer = detail.customer
    val sym = profile.currencySymbol

    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showMoreSummary by remember { mutableStateOf(false) }
    var showBalanceSheetDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showShareBillChooser by remember { mutableStateOf(false) }
    var showFollowUpDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

    var showAddSubDialog by remember { mutableStateOf(false) }
    var editingHardware by remember { mutableStateOf<HardwareItem?>(null) }
    var showAddHardwareDialog by remember { mutableStateOf(false) }
    var showAddOnDialog by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var pendingDeletePaymentId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteLedgerId by remember { mutableStateOf<Long?>(null) }
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var showExtraChargeDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (settings.amoledDarkMode) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                        titleContentColor = if (settings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White,
                        navigationIconContentColor = if (settings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White,
                        actionIconContentColor = if (settings.amoledDarkMode) MaterialTheme.colorScheme.onSurface else Color.White
                    ),
                    title = {
                        Text(
                            text = customer.fullName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        Box {
                            IconButton(onClick = { moreMenuExpanded = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                            }
                            DropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = { moreMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                val menuColors = MenuDefaults.itemColors(
                                    textColor = MaterialTheme.colorScheme.onSurface,
                                    leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit Details") },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                    colors = menuColors,
                                    onClick = {
                                        moreMenuExpanded = false
                                        onEditCustomer()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Follow-Up") },
                                    leadingIcon = { Icon(Icons.Outlined.EditCalendar, contentDescription = null) },
                                    colors = menuColors,
                                    onClick = {
                                        moreMenuExpanded = false
                                        showFollowUpDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("QR Code") },
                                    leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null) },
                                    colors = menuColors,
                                    onClick = {
                                        moreMenuExpanded = false
                                        showQrDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Complaints") },
                                    leadingIcon = { Icon(Icons.Outlined.ReportProblem, contentDescription = null) },
                                    colors = menuColors,
                                    onClick = {
                                        moreMenuExpanded = false
                                        onOpenComplaints()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move to Recycle Bin", color = RoseDue) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RoseDue) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    thickness = 0.75.dp
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Bix42 Customer Header Card (card_view1 — centered name, Bill No : seqNo, address, status)
            item(key = "hero_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.clickable {
                                IntentHelpers.copyToClipboard(context, "Customer Name", customer.billName.ifBlank { customer.fullName })
                            }
                        ) {
                            Text(
                                text = customer.billName.ifBlank { customer.fullName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(
                                text = if (customer.active) "Active" else "Inactive",
                                color = if (customer.active) EmeraldPaid else RoseDue
                            )
                        }
                        if (customer.seqNo.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable {
                                    IntentHelpers.copyToClipboard(context, "Bill No", customer.seqNo)
                                }
                            ) {
                                Text(
                                    text = "Bill No : #${customer.seqNo}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Bill No",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        val addrArea = listOfNotNull(
                            customer.address.takeIf { it.isNotBlank() },
                            customer.area.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (addrArea.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clickable {
                                        IntentHelpers.openGoogleMaps(context, customer.address, customer.area)
                                    }
                                ) {
                                    Text(
                                        text = addrArea,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.NearMe,
                                        contentDescription = "Open in Google Maps",
                                        tint = CyanPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Address",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            IntentHelpers.copyToClipboard(context, "Address", addrArea)
                                        }
                                )
                            }
                        }
                        if (customer.mobile.isNotBlank() || customer.mobile2.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (customer.mobile.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable {
                                            IntentHelpers.dialPhone(context, customer.mobile)
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = "Dial", tint = CyanPrimary, modifier = Modifier.size(14.dp))
                                        Text(customer.mobile, style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy Mobile",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clickable {
                                                IntentHelpers.copyToClipboard(context, "Mobile", customer.mobile)
                                            }
                                    )
                                }
                                if (customer.mobile2.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.clickable {
                                            IntentHelpers.dialPhone(context, customer.mobile2)
                                        }
                                    ) {
                                        Text(customer.mobile2, style = MaterialTheme.typography.bodySmall, color = CyanPrimary)
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy Mobile 2",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clickable {
                                                IntentHelpers.copyToClipboard(context, "Mobile 2", customer.mobile2)
                                            }
                                    )
                                }
                            }
                        }
                        if (customer.followUpDate.isNotBlank()) {
                            Text(
                                text = "Follow-up: ${customer.followUpDate.take(10)}" +
                                    if (customer.followUpComments.isNotBlank()) " (${customer.followUpComments})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = com.kbill.app.ui.theme.AmberWarning
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customer Status",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = customer.active,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        onToggleActiveWithReason(true, "", "")
                                    } else {
                                        showDeactivateDialog = true
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // 2. Bix42 Separate 4-Column Action Card (view_message_call_pay): Call, WhatsApp, Send Link, Share Bill
            item(key = "action_strip_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Call,
                            label = "Call",
                            tint = MaterialTheme.colorScheme.onSurface,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = { IntentHelpers.dialPhone(context, customer.mobile) }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            label = "WhatsApp",
                            tint = EmeraldPaid,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                val msg = IntentHelpers.buildDueMessage(customer, profile, settings)
                                IntentHelpers.openWhatsApp(context, customer.mobile, msg)
                            }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.QrCode2,
                            label = "Send Link",
                            tint = MaterialTheme.colorScheme.onSurface,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = { showQrDialog = true }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Share,
                            label = "Share Bill",
                            tint = CyanPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = { showShareBillChooser = true }
                        )
                    }
                }
            }

            // 3. Bix42 Outstanding Balance Card (fcd_tv_balance_amt, fcd_bt_record_payment, showMore -> moreView)
            item(key = "balance_summary_card") {
                val lastPayment = detail.payments.firstOrNull()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (customer.balanceAmount < 0.0) "Advance Credit" else "Outstanding Balance",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val balanceDisplay = when {
                            customer.balanceAmount > 0.0 -> BillingCalculator.formatCurrency(customer.balanceAmount, sym)
                            customer.balanceAmount < 0.0 -> "-${BillingCalculator.formatCurrency(-customer.balanceAmount, sym)}"
                            else -> BillingCalculator.formatCurrency(0.0, sym)
                        }
                        Text(
                            text = balanceDisplay,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (customer.balanceAmount > 0.0) RoseDue else EmeraldPaid,
                            fontWeight = FontWeight.Bold
                        )
                        if (customer.dueDate.isNotBlank()) {
                            Text(
                                text = "Due Date : ${customer.dueDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onCollectPayment,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Record Payment", fontWeight = FontWeight.Bold)
                        }

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (showMoreSummary) "Show Less" else "Show More",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .clickable { showMoreSummary = !showMoreSummary }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }

                        if (showMoreSummary) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("Last Bill Amount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (customer.lastBillAmount > 0.0) BillingCalculator.formatCurrency(customer.lastBillAmount, sym) else "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (customer.lastBillDate.isNotBlank()) {
                                        Text(customer.lastBillDate.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(48.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("Last Payment", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (lastPayment != null) BillingCalculator.formatCurrency(lastPayment.paidAmount, sym) else "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldPaid,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (lastPayment != null) {
                                        Text(lastPayment.timestamp.take(10), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            val subTotal = detail.subscriptions.filter { it.active }.sumOf { it.monthlyTotal }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("Unbilled / Monthly Plan Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = BillingCalculator.formatCurrency(subTotal + customer.extraCharge, sym),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (customer.securityDeposit > 0.0) {
                                    Text("Security Deposit: ${BillingCalculator.formatCurrency(customer.securityDeposit, sym)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onGenerateBill,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Generate Bill")
                                }
                                OutlinedButton(
                                    onClick = { showAddOnDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add-On Bill")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Monthly Extra / NCF: ${BillingCalculator.formatCurrency(customer.extraCharge, sym)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanPrimary
                                )
                                TextButton(onClick = { showExtraChargeDialog = true }) {
                                    Text("Edit Extra Charge")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Unified Hardware / STB Card (rcv_setupboxNumber, rcv_cardNumber, rcv_membershipNumber)
            item(key = "hardware_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Set-Top Box & Hardware", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TextButton(
                                onClick = {
                                    editingHardware = null
                                    showAddHardwareDialog = true
                                }
                            ) {
                                Text("+ Add")
                            }
                        }

                        val stbList = detail.hardware.filter { it.stbNo.isNotBlank() }
                        Text("Setup Box Number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (stbList.isEmpty()) {
                            Text("No Setup Box Number", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            stbList.forEach { hw ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { IntentHelpers.copyToClipboard(context, "STB No", hw.stbNo) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = hw.stbNo + if (hw.stbName.isNotBlank()) " (${hw.stbName})" else "",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = CyanPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy STB", tint = CyanPrimary, modifier = Modifier.size(15.dp))
                                    }
                                    Row {
                                        IconButton(onClick = { editingHardware = hw; showAddHardwareDialog = true }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit STB", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteHardware(hw.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete STB", tint = RoseDue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        val cardList = detail.hardware.filter { it.cardNo.isNotBlank() }
                        Text("Card Number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (cardList.isEmpty()) {
                            Text("No Card Number", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            cardList.forEach { hw ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { IntentHelpers.copyToClipboard(context, "Card/VC No", hw.cardNo) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(hw.cardNo, style = MaterialTheme.typography.bodyLarge, color = CyanPrimary, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Card No", tint = CyanPrimary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        val memberList = detail.hardware.filter { it.membershipNo.isNotBlank() }
                        Text("Membership Number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (memberList.isEmpty()) {
                            Text("No Membership Number", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            memberList.forEach { hw ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { IntentHelpers.copyToClipboard(context, "Membership No", hw.membershipNo) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(hw.membershipNo, style = MaterialTheme.typography.bodyLarge, color = CyanPrimary, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Membership No", tint = CyanPrimary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Unified Subscription Card (fragment_cable_subscription_display.xml)
            item(key = "subscription_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subscription", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { showAddSubDialog = true }) {
                                Text("+ Add")
                            }
                        }
                        if (detail.subscriptions.isEmpty()) {
                            Text(
                                text = "No plan subscribed",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        } else {
                            detail.subscriptions.forEachIndexed { idx, sub ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.planName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "${BillingCalculator.formatCurrency(sub.monthlyTotal, sym)} / mo • ${sub.startDate}" +
                                                if (sub.customRate != null) " (Custom)" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(
                                            checked = sub.active,
                                            onCheckedChange = { onToggleSubscription(sub.id, it) }
                                        )
                                        IconButton(onClick = { onRemoveSubscription(sub.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = RoseDue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Extra Charge Card (fragment_customer_extra_rate.xml)
            item(key = "extra_rate_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clickable { showExtraChargeDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Extra Charge  :  ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = BillingCalculator.formatCurrency(customer.extraCharge, sym),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Extra Charge", tint = CyanPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // 7. Bix42 5-Icon Horizontal Action Card (lo_balance, lo_calculate, lo_status, lo_balance_adjust, lo_delivery_change)
            item(key = "bix_five_icon_bar") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Analytics,
                            label = "Balance Sheet",
                            tint = MaterialTheme.colorScheme.tertiary,
                            containerColor = Color.Transparent,
                            onClick = { showBalanceSheetDialog = true }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Calculate,
                            label = "Recalc",
                            tint = MaterialTheme.colorScheme.tertiary,
                            containerColor = Color.Transparent,
                            onClick = onRecalculateBalance
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.EditCalendar,
                            label = "Follow-Up",
                            tint = MaterialTheme.colorScheme.tertiary,
                            containerColor = Color.Transparent,
                            onClick = { showFollowUpDialog = true }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Tune,
                            label = "Adjust",
                            tint = MaterialTheme.colorScheme.tertiary,
                            containerColor = Color.Transparent,
                            onClick = { showAdjustDialog = true }
                        )
                        DetailQuickActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            label = "Gen Bill",
                            tint = MaterialTheme.colorScheme.tertiary,
                            containerColor = Color.Transparent,
                            onClick = onGenerateBill
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Move to Recycle Bin") },
            text = { Text("Move '${customer.fullName}' to Recycle Bin? You can restore them anytime from the Recycle Bin.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteCustomer()
                }) {
                    Text("Move to Bin", color = RoseDue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showShareBillChooser) {
        AlertDialog(
            onDismissRequest = { showShareBillChooser = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Share Bill") },
            text = { Text("Choose format to share ${customer.fullName}'s bill summary:") },
            confirmButton = {
                Button(onClick = {
                    showShareBillChooser = false
                    val lines = IntentHelpers.buildBillText(detail, profile).lines()
                    IntentHelpers.sharePdfDocument(
                        context = context,
                        fileBaseName = "Bill_${customer.fullName}",
                        title = "${profile.businessName} - Bill",
                        lines = lines
                    )
                }) {
                    Text("Share PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showShareBillChooser = false
                    val txt = IntentHelpers.buildBillText(detail, profile)
                    IntentHelpers.shareText(context, "Cable TV Bill", txt)
                }) {
                    Text("Share Text")
                }
            }
        )
    }

    if (showAddSubDialog) {
        AddSubscriptionDialog(
            plans = plans,
            currencySymbol = sym,
            canChangeBillingDates = canChangeBillingDates,
            onDismiss = { showAddSubDialog = false },
            onSave = { planId, startDate, customRate ->
                onAddSubscription(planId, startDate, customRate)
                showAddSubDialog = false
            }
        )
    }

    if (showAddHardwareDialog) {
        HardwareDialog(
            existing = editingHardware,
            onDismiss = { showAddHardwareDialog = false },
            onSave = { stbName, stbNo, cardNo, mac, active ->
                onSaveHardware(editingHardware?.id, stbName, stbNo, cardNo, mac, active)
                showAddHardwareDialog = false
            }
        )
    }

    if (showAddOnDialog) {
        AddOnBillDialog(
            currencySymbol = sym,
            onDismiss = { showAddOnDialog = false },
            onSave = { amount, reason ->
                onAddOnBill(amount, reason)
                showAddOnDialog = false
            }
        )
    }

    if (showAdjustDialog) {
        AdjustBalanceDialog(
            currencySymbol = sym,
            onDismiss = { showAdjustDialog = false },
            onSave = { amount, isAddDue, note ->
                onAdjustBalance(amount, isAddDue, note)
                showAdjustDialog = false
            }
        )
    }

    pendingDeletePaymentId?.let { payId ->
        AlertDialog(
            onDismissRequest = { pendingDeletePaymentId = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete Payment?") },
            text = { Text("This will remove the payment record and restore the settled amount back to the customer's due balance.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseDue,
                        contentColor = Color(0xFF4C0519)
                    ),
                    onClick = {
                        pendingDeletePaymentId = null
                        onDeletePayment(payId)
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePaymentId = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteLedgerId?.let { entryId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLedgerId = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete Ledger Entry?") },
            text = { Text("This will remove the bill/adjustment entry and reverse its effect on the customer's due balance.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoseDue,
                        contentColor = Color(0xFF4C0519)
                    ),
                    onClick = {
                        pendingDeleteLedgerId = null
                        onDeleteLedgerEntry(entryId)
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLedgerId = null }) { Text("Cancel") }
            }
        )
    }

    if (showFollowUpDialog) {
        val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var fuDate by remember { mutableStateOf(customer.followUpDate.ifBlank { today }) }
        var fuNote by remember { mutableStateOf(customer.followUpComments) }
        AlertDialog(
            onDismissRequest = { showFollowUpDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Set Follow-Up") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fuDate,
                        onValueChange = { fuDate = it },
                        label = { Text("Follow-Up Date (YYYY-MM-DD)") },
                        singleLine = true,
                        colors = kbillTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fuNote,
                        onValueChange = { fuNote = it },
                        label = { Text("Comments / Note") },
                        colors = kbillTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateFollowUp(fuDate, fuNote)
                    showFollowUpDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFollowUpDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showQrDialog) {
        val upi = profile.upiId.trim()
        val amountPart = if (customer.balanceAmount > 0.0) "&am=${BillingCalculator.round2(customer.balanceAmount)}" else ""
        val payload = if (upi.isNotBlank()) {
            "upi://pay?pa=$upi&pn=${profile.businessName.replace(" ", "%20")}$amountPart&cu=INR&tn=Cable%20Bill%20${customer.fullName.replace(" ", "%20")}"
        } else {
            "KBILL|ID:${customer.id}|NAME:${customer.fullName}|BAL:${BillingCalculator.round2(customer.balanceAmount)}"
        }
        val subtitle = if (upi.isNotBlank()) {
            "Scan with any UPI app to pay ${profile.businessName}" +
                if (customer.balanceAmount > 0.0) " (${BillingCalculator.formatCurrency(customer.balanceAmount, sym)})" else ""
        } else {
            "Customer ID #${customer.id} • ${customer.fullName} (Add UPI ID in Profile for UPI payments)"
        }
        QrCodeDialog(
            title = "Payment / Customer QR",
            subtitle = subtitle,
            payload = payload,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showBalanceSheetDialog) {
        AlertDialog(
            onDismissRequest = { showBalanceSheetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Balance Sheet & Payments") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Payment History (${detail.payments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (detail.payments.isEmpty()) {
                        Text("No payments recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        detail.payments.forEach { pay ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${BillingCalculator.formatCurrency(pay.paidAmount, sym)} (${pay.mode.label})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmeraldPaid,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        listOfNotNull(
                                            pay.timestamp.take(16).replace('T', ' '),
                                            if (pay.discount > 0) "Disc: ${BillingCalculator.formatCurrency(pay.discount, sym)}" else null,
                                            pay.comment.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onPrintThermalReceipt(pay) }) {
                                        Icon(Icons.Outlined.Print, contentDescription = "Print", tint = CyanPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        val lines = IntentHelpers.buildPaymentReceiptLines(customer, pay, profile)
                                        IntentHelpers.sharePdfDocument(
                                            context = context,
                                            fileBaseName = "Receipt_${pay.id}_${customer.fullName}",
                                            title = profile.businessName,
                                            lines = lines
                                        )
                                    }) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingDeletePaymentId = pay.id }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = RoseDue, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Bills & Ledger (${detail.ledger.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (detail.ledger.isEmpty()) {
                        Text("No bills or ledger entries yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        detail.ledger.forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        listOfNotNull(entry.date.take(10), entry.comment.takeIf { it.isNotBlank() }).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = (if (entry.isDebitIncreaseDue) "+" else "-") + BillingCalculator.formatCurrency(entry.amount, sym),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (entry.isDebitIncreaseDue) RoseDue else EmeraldPaid,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(onClick = {
                                        if (entry.isPayment) pendingDeletePaymentId = entry.id else pendingDeleteLedgerId = entry.id
                                    }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = RoseDue, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBalanceSheetDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDeactivateDialog) {
        val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var reason by remember { mutableStateOf("") }
        var effDate by remember { mutableStateOf(today) }
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Deactivate Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Mark '${customer.fullName}' as Inactive?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = effDate,
                        onValueChange = { effDate = it },
                        label = { Text("Effective Date (YYYY-MM-DD)") },
                        singleLine = true,
                        colors = kbillTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Deactivation Reason (optional)") },
                        placeholder = { Text("Disconnected / Shifted / Temporary Hold") },
                        colors = kbillTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDeactivateDialog = false
                    onToggleActiveWithReason(false, reason, effDate)
                }) {
                    Text("Confirm Inactive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showExtraChargeDialog) {
        var extraText by remember { mutableStateOf(if (customer.extraCharge > 0.0) customer.extraCharge.toString() else "") }
        AlertDialog(
            onDismissRequest = { showExtraChargeDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Monthly Extra Charge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Recurring extra / NCF / service charge added to monthly bills:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = extraText,
                        onValueChange = { extraText = it },
                        label = { Text("Amount ($sym)") },
                        singleLine = true,
                        colors = kbillTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = extraText.toDoubleOrNull() ?: 0.0
                    showExtraChargeDialog = false
                    if (amt >= 0.0) onUpdateExtraCharge(amt)
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExtraChargeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BixSectionHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (expanded) "Hide" else "Show",
                style = MaterialTheme.typography.labelMedium,
                color = CyanPrimary
            )
        }
    }
}

@Composable
private fun DetailQuickActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun LazyListScope.subscriptionsTabItems(
    detail: CustomerDetail,
    currencySymbol: String,
    onAdd: () -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onRemove: (Long) -> Unit
) {
    item(key = "sub_add_btn") {
        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add Subscription")
        }
    }
    if (detail.subscriptions.isEmpty()) {
        item(key = "sub_empty") {
            Text(
                text = "No subscriptions yet. Add a Cable TV plan above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    } else {
        items(detail.subscriptions, key = { "sub_${it.id}" }) { sub ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sub.planName, style = MaterialTheme.typography.titleMedium)
                        val rateText = BillingCalculator.formatCurrency(sub.monthlyTotal, currencySymbol)
                        Text(
                            text = "$rateText / mo • Start: ${sub.startDate}" +
                                if (sub.customRate != null) " (Custom)" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = sub.active,
                            onCheckedChange = { onToggle(sub.id, it) }
                        )
                        IconButton(onClick = { onRemove(sub.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = RoseDue)
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.hardwareTabItems(
    detail: CustomerDetail,
    onCopy: (String, String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (HardwareItem) -> Unit,
    onDelete: (Long) -> Unit
) {
    item(key = "hw_add_btn") {
        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Add STB / Hardware")
        }
    }
    if (detail.hardware.isEmpty()) {
        item(key = "hw_empty") {
            Text(
                text = "No Set-Top Box or VC card recorded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    } else {
        items(detail.hardware, key = { "hw_${it.id}" }) { hw ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(hw.stbName.ifBlank { "Set-Top Box" }, style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                text = if (hw.active) "Active" else "Inactive",
                                color = if (hw.active) EmeraldPaid else RoseDue
                            )
                        }
                        if (hw.stbNo.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { onCopy("STB No", hw.stbNo) }
                            ) {
                                Text("STB No: ${hw.stbNo}", style = MaterialTheme.typography.bodyMedium)
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy STB No", tint = CyanPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (hw.cardNo.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { onCopy("VC/Card No", hw.cardNo) }
                            ) {
                                Text("VC/Card: ${hw.cardNo}", style = MaterialTheme.typography.bodyMedium)
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy VC No", tint = CyanPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (hw.membershipNo.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { onCopy("Membership No", hw.membershipNo) }
                            ) {
                                Text("Membership: ${hw.membershipNo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Membership No", tint = CyanPrimary, modifier = Modifier.size(13.dp))
                            }
                        }
                        if (hw.macAddress.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { onCopy("MAC", hw.macAddress) }
                            ) {
                                Text(
                                    "MAC: ${hw.macAddress}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy MAC", tint = CyanPrimary, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                    Row {
                        IconButton(onClick = { onEdit(hw) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit STB")
                        }
                        IconButton(onClick = { onDelete(hw.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete STB", tint = RoseDue)
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.billsAndLedgerTabItems(
    detail: CustomerDetail,
    currencySymbol: String,
    onGenerateBill: () -> Unit,
    onAddOnBill: () -> Unit,
    onAdjustBalance: () -> Unit,
    onRecalculate: () -> Unit,
    onDeleteEntry: (com.kbill.app.data.LedgerEntry) -> Unit
) {
    item(key = "last_bill_pay_summary") {
        val cust = detail.customer
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Last Bill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = BillingCalculator.formatCurrency(cust.lastBillAmount, currencySymbol),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = cust.lastBillDate.ifBlank { "No bill yet" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("Last Payment", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = BillingCalculator.formatCurrency(cust.lastPaymentAmount, currencySymbol),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPaid
                    )
                    Text(
                        text = cust.lastPaymentTimestamp.take(10).ifBlank { "No payment yet" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    item(key = "ledger_actions") {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onGenerateBill,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Bill", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onAddOnBill,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add-On Bill", maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAdjustBalance,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Adjust Bal", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRecalculate,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recalculate", maxLines = 1)
                }
            }
        }
    }

    if (detail.ledger.isEmpty()) {
        item(key = "ledger_empty") {
            Text(
                text = "No bills or ledger entries yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    } else {
        items(detail.ledger, key = { "ledger_${it.isPayment}_${it.id}" }) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        val sub = listOfNotNull(
                            entry.date.takeIf { it.isNotBlank() },
                            entry.comment.takeIf { it.isNotBlank() && it != entry.title }
                        ).joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val sign = if (entry.isDebitIncreaseDue) "+" else "-"
                    val color = if (entry.isDebitIncreaseDue) RoseDue else EmeraldPaid
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$sign${BillingCalculator.formatCurrency(entry.amount, currencySymbol)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = color,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onDeleteEntry(entry) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.paymentsTabItems(
    detail: CustomerDetail,
    profile: BusinessProfile,
    onCollectPayment: () -> Unit,
    onDeletePayment: (PaymentItem) -> Unit,
    onPrintReceipt: (PaymentItem) -> Unit,
    onShareReceipt: (PaymentItem) -> Unit
) {
    val sym = profile.currencySymbol

    item(key = "pay_collect_btn") {
        Button(
            onClick = onCollectPayment,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Outlined.Payments, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Collect Payment")
        }
    }
    if (detail.payments.isEmpty()) {
        item(key = "pay_empty") {
            Text(
                text = "No payments recorded yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    } else {
        items(detail.payments, key = { "pay_${it.id}" }) { pay ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${BillingCalculator.formatCurrency(pay.paidAmount, sym)} (${pay.mode.label})",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldPaid,
                            fontWeight = FontWeight.SemiBold
                        )
                        val meta = listOfNotNull(
                            pay.timestamp.take(16).replace('T', ' '),
                            if (pay.discount > 0) "Disc: ${BillingCalculator.formatCurrency(pay.discount, sym)}" else null,
                            pay.comment.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onPrintReceipt(pay) }) {
                            Icon(Icons.Outlined.Print, contentDescription = "Print Thermal Receipt", tint = CyanPrimary)
                        }
                        IconButton(onClick = { onShareReceipt(pay) }) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share Receipt PDF")
                        }
                        IconButton(onClick = { onDeletePayment(pay) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Payment",
                                tint = RoseDue
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSubscriptionDialog(
    plans: List<Plan>,
    currencySymbol: String,
    canChangeBillingDates: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (productId: Long, startDate: String, customRate: Double?) -> Unit
) {
    val activePlans = plans.filter { it.active }.ifEmpty { plans }
    var selectedPlan by remember { mutableStateOf(activePlans.firstOrNull()) }
    var planDropdown by remember { mutableStateOf(false) }
    var startDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var customRateText by remember { mutableStateOf("") }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Add Subscription") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activePlans.isEmpty()) {
                    Text("No plans available. Create a plan first in the Plans tab.")
                } else {
                    ExposedDropdownMenuBox(
                        expanded = planDropdown,
                        onExpandedChange = { planDropdown = it }
                    ) {
                        val p = selectedPlan
                        OutlinedTextField(
                            value = if (p != null) "${p.name} (${BillingCalculator.formatCurrency(p.rate, currencySymbol)})" else "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Cable Plan") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = planDropdown) },
                            colors = tfColors,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = planDropdown,
                            onDismissRequest = { planDropdown = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            activePlans.forEach { plan ->
                                DropdownMenuItem(
                                    text = { Text("${plan.name} — ${BillingCalculator.formatCurrency(plan.rate, currencySymbol)}") },
                                    colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface),
                                    onClick = {
                                        selectedPlan = plan
                                        planDropdown = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { if (canChangeBillingDates) startDate = it },
                        readOnly = !canChangeBillingDates,
                        enabled = canChangeBillingDates,
                        label = { Text("Start / Renewal Date (YYYY-MM-DD)") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { customRateText = it },
                        label = { Text("Custom Rate (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val parsedCustomRate = if (customRateText.isBlank()) null else customRateText.toDoubleOrNull()
            val isCustomRateValid = customRateText.isBlank() || (parsedCustomRate != null && parsedCustomRate >= 0.0)
            Button(
                enabled = selectedPlan != null && isCustomRateValid,
                onClick = {
                    val p = selectedPlan ?: return@Button
                    onSave(p.id, startDate, parsedCustomRate)
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HardwareDialog(
    existing: HardwareItem?,
    onDismiss: () -> Unit,
    onSave: (stbName: String, stbNo: String, cardNo: String, mac: String, active: Boolean) -> Unit
) {
    var stbName by remember { mutableStateOf(existing?.stbName ?: "HD Set-Top Box") }
    var stbNo by remember { mutableStateOf(existing?.stbNo ?: "") }
    var cardNo by remember { mutableStateOf(existing?.cardNo ?: "") }
    var mac by remember { mutableStateOf(existing?.macAddress ?: "") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(if (existing == null) "Add STB / Hardware" else "Edit STB / Hardware") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stbName,
                    onValueChange = { stbName = it },
                    label = { Text("Box Model / Name") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stbNo,
                    onValueChange = { stbNo = it },
                    label = { Text("STB Number") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cardNo,
                    onValueChange = { cardNo = it },
                    label = { Text("VC / Smartcard Number") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it },
                    label = { Text("MAC / Serial (optional)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(stbName, stbNo, cardNo, mac, active) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddOnBillDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, reason: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Add-On Bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (e.g. Cable shift / Remote)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull()
            Button(
                enabled = amt != null && amt > 0.0,
                onClick = { onSave(amt!!, reason) }
            ) {
                Text("Add Charge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdjustBalanceDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (amount: Double, isAddDue: Boolean, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var isAddDue by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Adjust Balance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { isAddDue = false },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (!isAddDue) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (!isAddDue) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (!isAddDue) "✓ Deduct Due" else "Deduct Due")
                    }
                    FilledTonalButton(
                        onClick = { isAddDue = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isAddDue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (isAddDue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isAddDue) "✓ Add Due" else "Add Due")
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Reason") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull()
            Button(
                enabled = amt != null && amt > 0.0,
                onClick = { onSave(amt!!, isAddDue, note) }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
