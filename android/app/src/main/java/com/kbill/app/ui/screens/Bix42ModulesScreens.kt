package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbill.app.data.AgentPermission
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.CollectionAgent
import com.kbill.app.data.Complaint
import com.kbill.app.data.ComplaintStatus
import com.kbill.app.data.Customer
import com.kbill.app.data.Expense
import com.kbill.app.data.PaymentMode
import com.kbill.app.data.ReportsData
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.components.kbillFilterChipBorder
import com.kbill.app.ui.components.kbillFilterChipColors
import com.kbill.app.ui.components.kbillTextFieldColors
import com.kbill.app.ui.theme.AmberWarning
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.RoseDue
import com.kbill.app.util.QrCodeGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    reports: ReportsData,
    currencySymbol: String,
    showMonthlyCollection: Boolean,
    onAreaClick: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text("Reports & Collection Stats", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Collection & Net Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportStatCol("Today's Collection", BillingCalculator.formatCurrency(reports.todayCollection, currencySymbol), CyanPrimary)
                            ReportStatCol("Pending Dues", BillingCalculator.formatCurrency(reports.totalPendingDues, currencySymbol), RoseDue)
                        }
                        if (showMonthlyCollection) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ReportStatCol("Monthly Collection", BillingCalculator.formatCurrency(reports.monthlyCollection, currencySymbol), EmeraldPaid)
                                ReportStatCol("Monthly Expenses", BillingCalculator.formatCurrency(reports.monthlyExpenses, currencySymbol), AmberWarning)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Net Monthly Collection", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = BillingCalculator.formatCurrency(reports.netMonthlyCollection, currencySymbol),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (reports.netMonthlyCollection >= 0.0) EmeraldPaid else RoseDue
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Payment Mode Breakdown (This Month)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMode.entries.forEach { mode ->
                            val amt = reports.paymentModeBreakdown[mode] ?: 0.0
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = BillingCalculator.formatCurrency(amt, currencySymbol),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldPaid
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Area-Wise Breakdown (Tap to filter)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (reports.areaBreakdown.isEmpty()) {
                item {
                    Text("No area data yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(reports.areaBreakdown, key = { it.area }) { row ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAreaClick(row.area) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.area, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${row.activeCount} active / ${row.customerCount} total",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Due: ${BillingCalculator.formatCurrency(row.pendingDues, currencySymbol)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (row.pendingDues > 0) RoseDue else EmeraldPaid
                                )
                                if (showMonthlyCollection) {
                                    Text(
                                        text = "Col: ${BillingCalculator.formatCurrency(row.monthlyCollection, currencySymbol)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Recent Payments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(reports.recentPayments, key = { "rp_${it.id}" }) { pay ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pay.customerName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${pay.mode.label} • ${pay.timestamp.take(10)}" +
                                    if (pay.area.isNotBlank()) " • ${pay.area}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = BillingCalculator.formatCurrency(pay.paidAmount, currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPaid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatCol(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    expenses: List<Expense>,
    currencySymbol: String,
    canManage: Boolean,
    onSaveExpense: (id: Long?, title: String, category: String, amount: Double, date: String, note: String) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Expense?>(null) }

    val total = expenses.sumOf { it.amount }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text("Expenses", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        },
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editing = null
                        showDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Expense")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Recorded Expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = BillingCalculator.formatCurrency(total, currencySymbol),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                        StatusPill(text = "${expenses.size} items", color = CyanPrimary)
                    }
                }
            }
            if (expenses.isEmpty()) {
                item {
                    Text(
                        "No expenses recorded yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else {
                items(expenses, key = { it.id }) { exp ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(exp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    StatusPill(text = exp.category, color = CyanPrimary)
                                }
                                Text(exp.date, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (exp.note.isNotBlank()) {
                                    Text(exp.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = BillingCalculator.formatCurrency(exp.amount, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = RoseDue
                                )
                                if (canManage) {
                                    IconButton(onClick = {
                                        editing = exp
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = RoseDue)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddEditExpenseDialog(
            existing = editing,
            currencySymbol = currencySymbol,
            onDismiss = { showDialog = false },
            onSave = { id, title, cat, amt, date, note ->
                onSaveExpense(id, title, cat, amt, date, note)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseDialog(
    existing: Expense?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (id: Long?, title: String, category: String, amount: Double, date: String, note: String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "General") }
    var amount by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: today) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var catExpanded by remember { mutableStateOf(false) }
    val categories = listOf("General", "Broadcaster", "Salary", "Fuel", "Maintenance", "Office")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(if (existing == null) "Add Expense" else "Edit Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expense Title *") },
                    singleLine = true,
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        colors = kbillTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount ($currencySymbol) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amtVal = amount.toDoubleOrNull() ?: 0.0
            Button(
                enabled = title.isNotBlank() && amtVal > 0.0,
                onClick = { onSave(existing?.id, title, category, amtVal, date, note) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintsScreen(
    complaints: List<Complaint>,
    customers: List<Customer>,
    preselectedCustomer: Customer? = null,
    onAddComplaint: (customerId: Long, title: String, description: String) -> Unit,
    onUpdateStatus: (complaintId: Long, status: ComplaintStatus) -> Unit,
    onDeleteComplaint: (Long) -> Unit,
    onBack: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<ComplaintStatus?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(complaints, statusFilter, preselectedCustomer) {
        complaints.filter { cp ->
            (preselectedCustomer == null || cp.customerId == preselectedCustomer.id) &&
                (statusFilter == null || cp.status == statusFilter)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Text(
                            text = preselectedCustomer?.let { "Complaints: ${it.fullName}" } ?: "Complaints",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Complaint")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chipColors = kbillFilterChipColors()
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All") },
                    colors = chipColors,
                    border = kbillFilterChipBorder(statusFilter == null)
                )
                ComplaintStatus.entries.forEach { st ->
                    val sel = statusFilter == st
                    FilterChip(
                        selected = sel,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) },
                        colors = chipColors,
                        border = kbillFilterChipBorder(sel)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No complaints found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { cp ->
                        val pillColor = when (cp.status) {
                            ComplaintStatus.OPEN -> RoseDue
                            ComplaintStatus.IN_PROGRESS -> AmberWarning
                            ComplaintStatus.RESOLVED -> EmeraldPaid
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusPill(text = cp.status.label, color = pillColor)
                                }
                                Text(
                                    text = "${cp.customerName} • ${cp.createdAt}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (cp.description.isNotBlank()) {
                                    Text(cp.description, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ComplaintStatus.entries.forEach { st ->
                                        if (st != cp.status) {
                                            OutlinedButton(
                                                onClick = { onUpdateStatus(cp.id, st) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("Mark ${st.label}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteComplaint(cp.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = RoseDue)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddComplaintDialog(
            customers = customers,
            preselected = preselectedCustomer,
            onDismiss = { showAddDialog = false },
            onSave = { custId, title, desc ->
                onAddComplaint(custId, title, desc)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddComplaintDialog(
    customers: List<Customer>,
    preselected: Customer?,
    onDismiss: () -> Unit,
    onSave: (customerId: Long, title: String, description: String) -> Unit
) {
    var selectedCustomer by remember { mutableStateOf(preselected ?: customers.firstOrNull()) }
    var custExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Raise Complaint") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (preselected == null) {
                    ExposedDropdownMenuBox(expanded = custExpanded, onExpandedChange = { custExpanded = it }) {
                        OutlinedTextField(
                            value = selectedCustomer?.fullName ?: "Select Customer",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = custExpanded) },
                            colors = kbillTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.fullName) },
                                    onClick = {
                                        selectedCustomer = c
                                        custExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Issue Title *") },
                    placeholder = { Text("e.g. No Signal / STB Error") },
                    singleLine = true,
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val cust = selectedCustomer
            Button(
                enabled = cust != null && title.isNotBlank(),
                onClick = { if (cust != null) onSave(cust.id, title, desc) }
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentsScreen(
    agents: List<CollectionAgent>,
    activeRole: String,
    onSwitchRole: (String) -> Unit,
    onSaveAgent: (id: Long?, name: String, phone: String, pin: String, active: Boolean, permissions: Set<AgentPermission>) -> Unit,
    onDeleteAgent: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CollectionAgent?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text("Collection Agents (RBAC)", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Agent")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Active Role Switcher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Switch between Owner (full access) and any active Collection Agent to enforce their 18 RBAC permissions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val chipColors = kbillFilterChipColors()
                            val isOwner = activeRole == "OWNER"
                            FilterChip(
                                selected = isOwner,
                                onClick = { onSwitchRole("OWNER") },
                                label = { Text("Owner (Full)") },
                                colors = chipColors,
                                border = kbillFilterChipBorder(isOwner)
                            )
                            agents.filter { it.active }.forEach { ag ->
                                val key = "AGENT:${ag.id}"
                                val sel = activeRole == key
                                FilterChip(
                                    selected = sel,
                                    onClick = { onSwitchRole(key) },
                                    label = { Text("Agent: ${ag.name}") },
                                    colors = chipColors,
                                    border = kbillFilterChipBorder(sel)
                                )
                            }
                        }
                    }
                }
            }

            if (agents.isEmpty()) {
                item {
                    Text("No collection agents yet. Tap + to add an agent.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(agents, key = { it.id }) { agent ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(agent.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = if (agent.active) "Active" else "Inactive",
                                        color = if (agent.active) EmeraldPaid else RoseDue
                                    )
                                }
                                if (agent.phone.isNotBlank()) {
                                    Text(agent.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${agent.permissions.size} / ${AgentPermission.entries.size} permissions enabled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPrimary
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editing = agent
                                    showDialog = true
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Agent")
                                }
                                IconButton(onClick = { onDeleteAgent(agent.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Agent", tint = RoseDue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddEditAgentDialog(
            existing = editing,
            onDismiss = { showDialog = false },
            onSave = { id, name, phone, pin, active, perms ->
                onSaveAgent(id, name, phone, pin, active, perms)
                showDialog = false
            }
        )
    }
}

@Composable
fun AddEditAgentDialog(
    existing: CollectionAgent?,
    onDismiss: () -> Unit,
    onSave: (id: Long?, name: String, phone: String, pin: String, active: Boolean, permissions: Set<AgentPermission>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var pin by remember { mutableStateOf(existing?.pin ?: "") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var selectedPerms by remember {
        mutableStateOf(
            existing?.permissions ?: setOf(
                AgentPermission.COLLECT_PAYMENT,
                AgentPermission.ADD_CUSTOMER,
                AgentPermission.EDIT_CUSTOMER
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(if (existing == null) "Add Collection Agent" else "Edit Collection Agent") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agent Name *") },
                    singleLine = true,
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("PIN (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Agent Active", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("18 RBAC Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                AgentPermission.entries.forEach { perm ->
                    val checked = perm in selectedPerms
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPerms = if (checked) selectedPerms - perm else selectedPerms + perm
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedPerms = if (isChecked) selectedPerms + perm else selectedPerms - perm
                            }
                        )
                        Text(perm.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(existing?.id, name, phone, pin, active, selectedPerms) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinScreen(
    deletedCustomers: List<Customer>,
    currencySymbol: String,
    onRestore: (Long) -> Unit,
    onPermanentDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var confirmPermanent by remember { mutableStateOf<Customer?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text("Recycle Bin", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }
        }
    ) { innerPadding ->
        if (deletedCustomers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Recycle Bin is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(deletedCustomers, key = { it.id }) { cust ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = listOfNotNull(
                                        cust.area.takeIf { it.isNotBlank() },
                                        BillingCalculator.formatCurrency(cust.balanceAmount, currencySymbol)
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (cust.deletedAt.isNotBlank()) {
                                    Text(
                                        text = "Deleted: ${cust.deletedAt.take(10)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onRestore(cust.id) }) {
                                    Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldPaid)
                                }
                                IconButton(onClick = { confirmPermanent = cust }) {
                                    Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete Forever", tint = RoseDue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmPermanent?.let { cust ->
        AlertDialog(
            onDismissRequest = { confirmPermanent = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Permanently Delete") },
            text = { Text("Permanently delete '${cust.fullName}' and all bills/payments? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onPermanentDelete(cust.id)
                    confirmPermanent = null
                }) {
                    Text("Delete Forever", color = RoseDue)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPermanent = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun NotificationsDialog(
    customers: List<Customer>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onCustomerClick: (Customer) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val renewalCutoff = remember {
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_MONTH, 7)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    val followUps = remember(customers) {
        customers.filter { it.followUpDate.isNotBlank() && it.followUpDate.take(10) <= today }
    }
    val renewals = remember(customers) {
        customers.filter { it.active && it.dueDate.isNotBlank() && it.dueDate.take(10) <= renewalCutoff }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = AmberWarning)
                Text("Notifications & Alerts")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Due Follow-ups (${followUps.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CyanPrimary)
                if (followUps.isEmpty()) {
                    Text("No follow-ups due today.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    followUps.forEach { c ->
                        NotificationRow(c, "Follow-up: ${c.followUpDate.take(10)}", currencySymbol) {
                            onDismiss()
                            onCustomerClick(c)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Upcoming / Expired Renewals (${renewals.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AmberWarning)
                if (renewals.isEmpty()) {
                    Text("No upcoming or expired renewals.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    renewals.forEach { c ->
                        NotificationRow(c, "Due: ${c.dueDate.take(10)}", currencySymbol) {
                            onDismiss()
                            onCustomerClick(c)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun NotificationRow(
    customer: Customer,
    subtitle: String,
    currencySymbol: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(customer.fullName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                BillingCalculator.formatCurrency(customer.balanceAmount, currencySymbol),
                style = MaterialTheme.typography.labelLarge,
                color = if (customer.balanceAmount > 0) RoseDue else EmeraldPaid
            )
        }
    }
}

@Composable
fun QrCodeDialog(
    title: String,
    subtitle: String,
    payload: String,
    onDismiss: () -> Unit
) {
    val matrix = remember(payload) { QrCodeGenerator.encode(payload) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(220.dp)
                            .padding(14.dp)
                    ) {
                        val n = matrix.size
                        val cellSize = size.width / n
                        for (y in 0 until n) {
                            for (x in 0 until n) {
                                if (matrix[y][x]) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = Offset(x * cellSize, y * cellSize),
                                        size = Size(cellSize + 0.5f, cellSize + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AppLockOverlay(
    expectedPin: String,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text("K-Bill Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Enter your App Lock PIN to continue", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it
                        error = false
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = error,
                    supportingText = if (error) { { Text("Incorrect PIN", color = RoseDue) } } else null,
                    colors = kbillTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (pinInput == expectedPin) {
                            onUnlocked()
                        } else {
                            error = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Unlock")
                }
            }
        }
    }
}
