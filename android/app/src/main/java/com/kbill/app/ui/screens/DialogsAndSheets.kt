package com.kbill.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.Manifest
import android.bluetooth.BluetoothDevice
import android.os.Build
import com.kbill.app.data.AppLanguage
import com.kbill.app.data.AppSettings
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.CloudSyncConfig
import com.kbill.app.data.CollectionSummaryData
import com.kbill.app.data.Customer
import com.kbill.app.data.ImportSummary
import com.kbill.app.data.KBillImportField
import com.kbill.app.data.KBillPaymentImportField
import com.kbill.app.data.ParsedSheet
import com.kbill.app.data.PaymentItem
import com.kbill.app.data.PaymentMode
import com.kbill.app.data.Plan
import com.kbill.app.data.PlanSubscriberRow
import com.kbill.app.data.SpreadsheetParser
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.components.kbillFilterChipBorder
import com.kbill.app.ui.components.kbillFilterChipColors
import com.kbill.app.ui.components.kbillTextFieldColors
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.RoseDue
import com.kbill.app.util.AppUpdateInfo
import com.kbill.app.util.AppUpdater
import com.kbill.app.util.ThermalPrinterHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerDialog(
    areas: List<String>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        stbNo: String,
        vcNo: String,
        openingBalance: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var seqNo by remember { mutableStateOf("") }
    var stbNo by remember { mutableStateOf("") }
    var vcNo by remember { mutableStateOf("") }
    var openingBalText by remember { mutableStateOf("") }
    var areaMenu by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tfColors = kbillTextFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Customer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Customer Name *") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone / Mobile") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Box {
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Area / Locality") },
                    singleLine = true,
                    colors = tfColors,
                    trailingIcon = if (areas.isNotEmpty()) {
                        {
                            TextButton(onClick = { areaMenu = true }) {
                                Text("Pick")
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = areaMenu,
                    onDismissRequest = { areaMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    areas.forEach { a ->
                        DropdownMenuItem(
                            text = { Text(a) },
                            colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface),
                            onClick = {
                                area = a
                                areaMenu = false
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = seqNo,
                    onValueChange = { seqNo = it },
                    label = { Text("Seq No") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = openingBalText,
                    onValueChange = { openingBalText = it },
                    label = { Text("Opening Due ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1.4f)
                )
            }
            OutlinedTextField(
                value = stbNo,
                onValueChange = { stbNo = it },
                label = { Text("STB Number") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = vcNo,
                onValueChange = { vcNo = it },
                label = { Text("VC / Smartcard Number") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        onSave(
                            name,
                            phone,
                            area,
                            address,
                            seqNo,
                            stbNo,
                            vcNo,
                            openingBalText.toDoubleOrNull() ?: 0.0
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Save Customer")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCustomerDialog(
    customer: Customer,
    areas: List<String>,
    canChangeBillingDates: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        dueDate: String,
        remark: String,
        billName: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(customer.fullName) }
    var billName by remember { mutableStateOf(customer.billName) }
    var phone by remember { mutableStateOf(customer.mobile) }
    var area by remember { mutableStateOf(customer.area) }
    var address by remember { mutableStateOf(customer.address) }
    var seqNo by remember { mutableStateOf(customer.seqNo) }
    var dueDate by remember { mutableStateOf(customer.dueDate) }
    var remark by remember { mutableStateOf(customer.remark) }
    var areaMenu by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tfColors = kbillTextFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Customer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Customer Name *") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = billName,
                onValueChange = { billName = it },
                label = { Text("Billing / Telugu Name") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone / Mobile") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Box {
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Area / Locality") },
                    singleLine = true,
                    colors = tfColors,
                    trailingIcon = if (areas.isNotEmpty()) {
                        {
                            TextButton(onClick = { areaMenu = true }) { Text("Pick") }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownMenu(
                    expanded = areaMenu,
                    onDismissRequest = { areaMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    areas.forEach { a ->
                        DropdownMenuItem(
                            text = { Text(a) },
                            colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface),
                            onClick = {
                                area = a
                                areaMenu = false
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = seqNo,
                    onValueChange = { seqNo = it },
                    label = { Text("Seq No") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { if (canChangeBillingDates) dueDate = it },
                    readOnly = !canChangeBillingDates,
                    enabled = canChangeBillingDates,
                    label = { Text("Due Date") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1.4f)
                )
            }
            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("Remark / Note") },
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { onSave(name, phone, area, address, seqNo, dueDate, remark, billName) },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Update Customer")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlanDialog(
    existing: Plan?,
    currencySymbol: String,
    canEditRate: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (
        id: Long?,
        name: String,
        rate: Double,
        gst: Double,
        desc: String,
        active: Boolean,
        channelType: String,
        paymentType: String,
        isPackage: Boolean,
        isHoliday: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var rateText by remember {
        mutableStateOf(
            existing?.rate?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var gstText by remember {
        mutableStateOf(existing?.gstPercent?.let { if (it == 0.0) "" else it.toString() } ?: "")
    }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var channelType by remember { mutableStateOf(existing?.channelType ?: "SD") }
    var paymentType by remember { mutableStateOf(existing?.paymentType ?: "Pay") }
    var isPackage by remember { mutableStateOf(existing?.isPackage ?: true) }
    var isHoliday by remember { mutableStateOf(existing?.isHoliday ?: false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tfColors = kbillTextFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add Cable Plan" else "Edit Cable Plan",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Plan / Bouquet Name *") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val rateEditable = existing == null || canEditRate
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { if (rateEditable) rateText = it },
                    readOnly = !rateEditable,
                    enabled = rateEditable,
                    label = { Text("Monthly Rate ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = gstText,
                    onValueChange = { gstText = it },
                    label = { Text("GST %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(0.8f)
                )
            }
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description / Channels") },
                colors = tfColors,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = channelType == "HD",
                    onClick = { channelType = "HD" },
                    label = { Text("HD") }
                )
                FilterChip(
                    selected = channelType == "SD",
                    onClick = { channelType = "SD" },
                    label = { Text("SD") }
                )
                FilterChip(
                    selected = paymentType == "Pay",
                    onClick = { paymentType = "Pay" },
                    label = { Text("Pay") }
                )
                FilterChip(
                    selected = paymentType == "FTA",
                    onClick = { paymentType = "FTA" },
                    label = { Text("FTA") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isPackage,
                    onClick = { isPackage = true },
                    label = { Text("Package / Bouquet") }
                )
                FilterChip(
                    selected = !isPackage,
                    onClick = { isPackage = false },
                    label = { Text("Channel") }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Plan Active",
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(checked = active, onCheckedChange = { active = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Holiday / Pause",
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(checked = isHoliday, onCheckedChange = { isHoliday = it })
            }

            Spacer(Modifier.height(4.dp))
            val rate = rateText.toDoubleOrNull()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = name.isNotBlank() && rate != null && rate >= 0.0,
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        onSave(
                            existing?.id,
                            name,
                            rate!!,
                            (gstText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            desc,
                            active,
                            channelType,
                            paymentType,
                            isPackage,
                            isHoliday
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Save Plan")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectPaymentDialog(
    customers: List<Customer>,
    preselectedCustomer: Customer?,
    currencySymbol: String,
    canChangePaymentDate: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (
        customerId: Long,
        paidAmount: Double,
        discount: Double,
        mode: PaymentMode,
        date: String,
        note: String
    ) -> Unit
) {
    var selectedCustomer by remember {
        mutableStateOf(
            preselectedCustomer ?: customers.firstOrNull { it.balanceAmount > 0 } ?: customers.firstOrNull()
        )
    }
    var customerMenu by remember { mutableStateOf(false) }
    var amountText by remember {
        mutableStateOf(
            selectedCustomer?.balanceAmount?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var discountText by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var dateText by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var note by remember { mutableStateOf("") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tfColors = kbillTextFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Collect Payment",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (customers.isEmpty()) {
                Text(
                    text = "No customers found. Add a customer first.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (preselectedCustomer == null) {
                    ExposedDropdownMenuBox(
                        expanded = customerMenu,
                        onExpandedChange = { customerMenu = it }
                    ) {
                        val c = selectedCustomer
                        OutlinedTextField(
                            value = if (c != null) {
                                "${c.fullName} (Due: ${BillingCalculator.formatCurrency(c.balanceAmount, currencySymbol)})"
                            } else {
                                "Select Customer"
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenu) },
                            colors = tfColors,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenu,
                            onDismissRequest = { customerMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            customers.forEach { cust ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${cust.fullName} — ${BillingCalculator.formatCurrency(cust.balanceAmount, currencySymbol)}")
                                    },
                                    colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface),
                                    onClick = {
                                        selectedCustomer = cust
                                        amountText = if (cust.balanceAmount > 0) {
                                            if (cust.balanceAmount % 1.0 == 0.0) {
                                                cust.balanceAmount.toInt().toString()
                                            } else {
                                                cust.balanceAmount.toString()
                                            }
                                        } else {
                                            ""
                                        }
                                        customerMenu = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = preselectedCustomer.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        StatusPill(
                            text = "Due ${BillingCalculator.formatCurrency(preselectedCustomer.balanceAmount, currencySymbol)}",
                            color = if (preselectedCustomer.balanceAmount > 0) RoseDue else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Paid ($currencySymbol) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Discount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Text(
                    text = "Payment Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val chipColors = kbillFilterChipColors()
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentMode.entries.forEach { m ->
                        val selected = mode == m
                        FilterChip(
                            selected = selected,
                            onClick = { mode = m },
                            label = { Text(m.label) },
                            colors = chipColors,
                            border = kbillFilterChipBorder(selected),
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { if (canChangePaymentDate) dateText = it },
                    readOnly = !canChangePaymentDate,
                    enabled = canChangePaymentDate,
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Ref (optional)") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(4.dp))
                val paid = amountText.toDoubleOrNull() ?: 0.0
                val disc = discountText.toDoubleOrNull() ?: 0.0
                var showPreview by remember { mutableStateOf(false) }

                if (showPreview && selectedCustomer != null) {
                    val cust = selectedCustomer!!
                    val totalSettled = BillingCalculator.round2(paid + disc)
                    val newBalance = BillingCalculator.round2(cust.balanceAmount - totalSettled)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(0.75.dp, CyanPrimary.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Payment Preview", style = MaterialTheme.typography.titleSmall, color = CyanPrimary, fontWeight = FontWeight.Bold)
                            Text("Customer: ${cust.fullName}", style = MaterialTheme.typography.bodyMedium)
                            Text("Previous Due: ${BillingCalculator.formatCurrency(cust.balanceAmount, currencySymbol)}", style = MaterialTheme.typography.bodySmall)
                            Text("Paid: ${BillingCalculator.formatCurrency(paid, currencySymbol)} • Discount: ${BillingCalculator.formatCurrency(disc, currencySymbol)}", style = MaterialTheme.typography.bodySmall, color = EmeraldPaid)
                            Text("New Balance: ${BillingCalculator.formatCurrency(newBalance, currencySymbol)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Mode: ${mode.label} • Date: $dateText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPreview = false },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit")
                        }
                        Button(
                            shape = RoundedCornerShape(14.dp),
                            onClick = { onConfirm(cust.id, paid, disc, mode, dateText, note) },
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text("Confirm & Save")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Text("Cancel")
                        }
                        OutlinedButton(
                            enabled = selectedCustomer != null && (paid + disc) > 0.0 && paid >= 0.0 && disc >= 0.0,
                            shape = RoundedCornerShape(14.dp),
                            onClick = { showPreview = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Preview")
                        }
                        Button(
                            enabled = selectedCustomer != null && (paid + disc) > 0.0 && paid >= 0.0 && disc >= 0.0,
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                val c = selectedCustomer ?: return@Button
                                onConfirm(c.id, paid, disc, mode, dateText, note)
                            },
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessProfileDialog(
    profile: BusinessProfile,
    onDismiss: () -> Unit,
    onSave: (BusinessProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.businessName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf(profile.address) }
    var gstNo by remember { mutableStateOf(profile.gstNo) }
    var upiId by remember { mutableStateOf(profile.upiId) }
    var bankName by remember { mutableStateOf(profile.bankName) }
    var accountNumber by remember { mutableStateOf(profile.accountNumber) }
    var ifscCode by remember { mutableStateOf(profile.ifscCode) }
    var accountHolder by remember { mutableStateOf(profile.accountHolderName) }
    var currency by remember { mutableStateOf(profile.currencySymbol) }
    var footer by remember { mutableStateOf(profile.footerNote) }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Profile & Bank / UPI") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business / Cable Network Name") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, colors = tfColors, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gstNo, onValueChange = { gstNo = it }, label = { Text("GST No") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (for QR & bills)") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accountHolder, onValueChange = { accountHolder = it }, label = { Text("Account Holder Name") }, singleLine = true, colors = tfColors, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account No") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = ifscCode, onValueChange = { ifscCode = it }, label = { Text("IFSC") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Receipt Footer Note") }, colors = tfColors, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    BusinessProfile(
                        businessName = name,
                        phone = phone,
                        address = address,
                        gstNo = gstNo,
                        upiId = upiId,
                        bankName = bankName,
                        accountNumber = accountNumber,
                        ifscCode = ifscCode,
                        accountHolderName = accountHolder,
                        currencySymbol = currency,
                        footerNote = footer
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ManageAreasDialog(
    areas: List<String>,
    onDismiss: () -> Unit,
    onAddArea: (String) -> Unit,
    onDeleteArea: (String) -> Unit
) {
    var newArea by remember { mutableStateOf("") }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Areas / Localities") },
        text = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newArea,
                        onValueChange = { newArea = it },
                        label = { Text("New Area") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = newArea.isNotBlank(),
                        onClick = {
                            onAddArea(newArea)
                            newArea = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add Area",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (areas.isEmpty()) {
                    Text(
                        "No areas added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(areas) { area ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = area,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(onClick = { onDeleteArea(area) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = RoseDue)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun BackupRestoreDialog(
    onDismiss: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onExportCsv: suspend () -> String,
    onOpenExcelImport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    statusText = "JSON backup exported successfully."
                } catch (e: Exception) {
                    statusText = "Export failed: ${e.message}"
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = onExportCsv()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    statusText = "Customers CSV exported successfully."
                } catch (e: Exception) {
                    statusText = "CSV export failed: ${e.message}"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Empty file")
                onImportJson(json)
                onDismiss()
            } catch (e: Exception) {
                statusText = "Import failed: ${e.message}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Backup, Export & Import") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Export or restore full JSON backups, export customers to CSV, or bulk-import from Excel (.xlsx) / CSV.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("kbill_backup_$stamp.json")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export JSON Backup")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from JSON")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                OutlinedButton(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportCsvLauncher.launch("kbill_customers_$stamp.csv")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Customers CSV")
                }
                OutlinedButton(
                    onClick = onOpenExcelImport,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Import Excel (.xlsx) / CSV")
                }
                if (statusText.isNotBlank()) {
                    Text(statusText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExcelImportSheet(
    onDismiss: () -> Unit,
    onParseFile: suspend (uri: Uri, sheetName: String?) -> ParsedSheet,
    onImportRows: suspend (
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillImportField, String>,
        replaceExisting: Boolean
    ) -> ImportSummary,
    onImportPaymentRows: suspend (
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillPaymentImportField, String>,
        adjustCustomerBalance: Boolean
    ) -> ImportSummary
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tfColors = kbillTextFieldColors()
    val chipColors = kbillFilterChipColors()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var parsedSheet by remember { mutableStateOf<ParsedSheet?>(null) }
    var isPaymentSheet by remember { mutableStateOf(false) }
    var columnMapping by remember { mutableStateOf<Map<KBillImportField, String>>(emptyMap()) }
    var paymentMapping by remember { mutableStateOf<Map<KBillPaymentImportField, String>>(emptyMap()) }
    var replaceExisting by remember { mutableStateOf(false) }
    var adjustCustomerBalance by remember { mutableStateOf(false) }
    var showColumnMapping by remember { mutableStateOf(false) }
    var isParsing by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var importSummary by remember { mutableStateOf<ImportSummary?>(null) }

    fun loadSheet(uri: Uri, targetSheet: String? = null) {
        scope.launch {
            isParsing = true
            errorMessage = null
            importSummary = null
            try {
                val parsed = onParseFile(uri, targetSheet)
                parsedSheet = parsed
                val paymentDetected = SpreadsheetParser.isPaymentHistorySheet(parsed.headers)
                isPaymentSheet = paymentDetected
                if (paymentDetected) {
                    paymentMapping = SpreadsheetParser.autoMapPaymentHeaders(parsed.headers)
                    columnMapping = emptyMap()
                } else {
                    columnMapping = SpreadsheetParser.autoMapHeaders(parsed.headers)
                    paymentMapping = emptyMap()
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to read spreadsheet"
                parsedSheet = null
            } finally {
                isParsing = false
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            loadSheet(uri, null)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TableView,
                    contentDescription = null,
                    tint = CyanPrimary
                )
                Column {
                    Text(
                        text = "Import Excel (.xlsx) / CSV",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports Bix42 Customer & Payments .xlsx or .csv",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    filePicker.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "text/csv",
                            "text/comma-separated-values",
                            "*/*"
                        )
                    )
                },
                enabled = !isParsing && !isImporting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Upload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (parsedSheet == null) "Choose .xlsx or .csv File" else "Choose Another File")
            }

            if (isParsing) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Parsing spreadsheet...", style = MaterialTheme.typography.bodyMedium)
                }
            }

            errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = RoseDue.copy(alpha = 0.14f)),
                    border = BorderStroke(0.75.dp, RoseDue.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = err,
                        color = RoseDue,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            parsedSheet?.let { sheet ->
                // Sheet selector if multiple sheets
                if (sheet.sheetNames.size > 1) {
                    Text(
                        text = "Worksheet",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sheet.sheetNames.forEach { name ->
                            val selected = name == sheet.selectedSheet
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedUri?.let { uri -> loadSheet(uri, name) }
                                },
                                label = { Text(name) },
                                colors = chipColors,
                                border = kbillFilterChipBorder(selected),
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }
                }

                // Summary card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sheet: ${sheet.selectedSheet}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            StatusPill(
                                text = "${sheet.rows.size} rows",
                                color = CyanPrimary
                            )
                        }
                        val mappedCount = if (isPaymentSheet) paymentMapping.size else columnMapping.size
                        Text(
                            text = (if (isPaymentSheet) "Bix42 Payment History • " else "") +
                                "${sheet.headers.size} columns detected • $mappedCount auto-mapped",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isPaymentSheet) EmeraldPaid else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Preview first 3 rows
                        if (sheet.rows.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "Preview (first ${minOf(3, sheet.rows.size)} rows)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isPaymentSheet) {
                                val nameCol = paymentMapping[KBillPaymentImportField.CUSTOMER_NAME] ?: sheet.headers.firstOrNull()
                                val rcptCol = paymentMapping[KBillPaymentImportField.RECEIPT_NO]
                                val paidCol = paymentMapping[KBillPaymentImportField.PAID_AMOUNT]
                                val modeCol = paymentMapping[KBillPaymentImportField.PAYMENT_MODE]
                                val dateCol = paymentMapping[KBillPaymentImportField.ENTRY_DATE]

                                sheet.rows.take(3).forEachIndexed { idx, row ->
                                    val nameVal = nameCol?.let { row[it] }.orEmpty().ifBlank { "Row ${idx + 1}" }
                                    val meta = listOfNotNull(
                                        rcptCol?.let { row[it] }?.takeIf { it.isNotBlank() }?.let { "Rcpt #$it" },
                                        paidCol?.let { row[it] }?.takeIf { it.isNotBlank() }?.let { "Paid: $it" },
                                        modeCol?.let { row[it] }?.takeIf { it.isNotBlank() },
                                        dateCol?.let { row[it] }?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                        Text(
                                            text = "${idx + 1}. $nameVal",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                val nameCol = columnMapping[KBillImportField.CUSTOMER_NAME]
                                    ?: columnMapping[KBillImportField.CUSTOMER_BILLING_NAME]
                                    ?: sheet.headers.firstOrNull()
                                val areaCol = columnMapping[KBillImportField.BILLING_AREA]
                                val balCol = columnMapping[KBillImportField.CURRENT_BALANCE]
                                val planCol = columnMapping[KBillImportField.PRODUCT_DETAILS]

                                sheet.rows.take(3).forEachIndexed { idx, row ->
                                    val nameVal = nameCol?.let { row[it] }.orEmpty().ifBlank { "Row ${idx + 1}" }
                                    val areaVal = areaCol?.let { row[it] }.orEmpty()
                                    val balVal = balCol?.let { row[it] }.orEmpty()
                                    val planVal = planCol?.let { row[it] }.orEmpty()
                                    val meta = listOfNotNull(
                                        areaVal.takeIf { it.isNotBlank() },
                                        balVal.takeIf { it.isNotBlank() }?.let { "Bal: $it" },
                                        planVal.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")

                                    Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                        Text(
                                            text = "${idx + 1}. $nameVal",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Import Mode Toggle
                if (isPaymentSheet) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { adjustCustomerBalance = !adjustCustomerBalance }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = if (adjustCustomerBalance) "Deduct Payments from Due Balance" else "Record History Only (Keep Balances)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (adjustCustomerBalance) {
                                        "Subtracts each imported payment from existing customer due balance."
                                    } else {
                                        "Recommended when customer balances were already imported from Customer Excel."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = !adjustCustomerBalance,
                                onCheckedChange = { adjustCustomerBalance = !it }
                            )
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(
                            0.75.dp,
                            if (replaceExisting) RoseDue.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { replaceExisting = !replaceExisting }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = if (replaceExisting) "Replace All Existing Data" else "Merge / Update Existing",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (replaceExisting) RoseDue else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (replaceExisting) {
                                        "Clears current customers, plans, STBs & payments before importing."
                                    } else {
                                        "Matches by Customer ID or Name + Area and updates/adds rows."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = replaceExisting,
                                onCheckedChange = { replaceExisting = it }
                            )
                        }
                    }
                }

                // Expandable Column Mapping
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showColumnMapping = !showColumnMapping }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Column Mapping (${columnMapping.size}/${KBillImportField.entries.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap to customize column assignments",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (showColumnMapping) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (showColumnMapping) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KBillImportField.entries.forEach { field ->
                                    var expanded by remember(field) { mutableStateOf(false) }
                                    val mappedHeader = columnMapping[field]
                                    ExposedDropdownMenuBox(
                                        expanded = expanded,
                                        onExpandedChange = { expanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = mappedHeader ?: "(Skip)",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(field.label) },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                            },
                                            colors = tfColors,
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false },
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("(Skip)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                onClick = {
                                                    columnMapping = columnMapping.toMutableMap().apply { remove(field) }
                                                    expanded = false
                                                }
                                            )
                                            sheet.headers.forEach { header ->
                                                DropdownMenuItem(
                                                    text = { Text(header) },
                                                    colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.onSurface),
                                                    onClick = {
                                                        columnMapping = columnMapping.toMutableMap().apply {
                                                            put(field, header)
                                                        }
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isImporting) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Importing customers, plans & hardware...", style = MaterialTheme.typography.bodyMedium)
                }
            }

            importSummary?.let { summary ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldPaid.copy(alpha = 0.14f)),
                    border = BorderStroke(0.75.dp, EmeraldPaid.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldPaid
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Import Complete",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPaid
                            )
                            if (summary.paymentsImported > 0 || summary.paymentsSkippedDuplicate > 0) {
                                Text(
                                    text = "${summary.paymentsImported} payments imported (${summary.paymentsSkippedDuplicate} duplicates skipped)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${summary.customersUpdated} customers matched • ${summary.customersCreated} new customers created",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "${summary.customersImported} customers imported (${summary.customersCreated} new, ${summary.customersUpdated} updated)" +
                                        if (summary.customersSkipped > 0) ", ${summary.customersSkipped} skipped" else "",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${summary.plansCreated} plans created • ${summary.subscriptionsCreated} subscriptions • ${summary.hardwareLinked} STBs linked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isImporting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (importSummary != null) "Done" else "Cancel")
                }
                val canImport = parsedSheet != null &&
                    parsedSheet!!.rows.isNotEmpty() &&
                    (if (isPaymentSheet) {
                        paymentMapping.containsKey(KBillPaymentImportField.PAID_AMOUNT) ||
                            paymentMapping.containsKey(KBillPaymentImportField.TOTAL_PAYMENT)
                    } else {
                        columnMapping.containsKey(KBillImportField.CUSTOMER_NAME) ||
                            columnMapping.containsKey(KBillImportField.CUSTOMER_BILLING_NAME)
                    }) &&
                    !isParsing && !isImporting
                Button(
                    enabled = canImport,
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        val sheet = parsedSheet ?: return@Button
                        scope.launch {
                            isImporting = true
                            errorMessage = null
                            try {
                                importSummary = if (isPaymentSheet) {
                                    onImportPaymentRows(sheet.rows, paymentMapping, adjustCustomerBalance)
                                } else {
                                    onImportRows(sheet.rows, columnMapping, replaceExisting)
                                }
                            } catch (e: Exception) {
                                errorMessage = e.message ?: "Import failed"
                            } finally {
                                isImporting = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(if (isImporting) "Importing..." else "Import ${parsedSheet?.rows?.size ?: 0} Rows")
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var billDayText by remember { mutableStateOf(settings.defaultBillDay.toString()) }
    var autoGst by remember { mutableStateOf(settings.autoGstOnBills) }
    var template by remember { mutableStateOf(settings.reminderTemplate) }
    var appLockEnabled by remember { mutableStateOf(settings.appLockEnabled) }
    var appLockPin by remember { mutableStateOf(settings.appLockPin) }
    var languageCode by remember { mutableStateOf(settings.languageCode) }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("App Lock & Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = billDayText,
                    onValueChange = { billDayText = it },
                    label = { Text("Default Monthly Bill Day (1-28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Include GST % on Bills",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(checked = autoGst, onCheckedChange = { autoGst = it })
                }
                OutlinedTextField(
                    value = template,
                    onValueChange = { template = it },
                    label = { Text("WhatsApp Reminder Template") },
                    supportingText = { Text("Placeholders: {name}, {currency}, {due}, {business}") },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Enable App Lock PIN",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(checked = appLockEnabled, onCheckedChange = { appLockEnabled = it })
                }
                if (appLockEnabled) {
                    OutlinedTextField(
                        value = appLockPin,
                        onValueChange = { appLockPin = it },
                        label = { Text("App Lock PIN (4-6 digits)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("App Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = languageCode.equals(lang.code, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { languageCode = lang.code },
                            label = { Text(lang.label) },
                            colors = kbillFilterChipColors(),
                            border = kbillFilterChipBorder(selected)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !appLockEnabled || appLockPin.trim().length >= 4,
                onClick = {
                    onSave(
                        AppSettings(
                            defaultBillDay = (billDayText.toIntOrNull() ?: 1).coerceIn(1, 28),
                            autoGstOnBills = autoGst,
                            reminderTemplate = template,
                            appLockEnabled = appLockEnabled,
                            appLockPin = appLockPin.trim(),
                            languageCode = languageCode
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AppUpdateDialog(
    preloadedUpdate: AppUpdateInfo? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0) }
    var updateInfo by remember(preloadedUpdate) { mutableStateOf(preloadedUpdate) }
    var statusMessage by remember(preloadedUpdate) {
        mutableStateOf(
            if (preloadedUpdate != null && preloadedUpdate.isNewerVersion) {
                "New update available on GitHub!"
            } else {
                null
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentVer = remember { "${AppUpdater.currentVersionName(context)} (${AppUpdater.currentVersionCode(context)})" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("App Update (GitHub)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Installed: v$currentVer", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
                Text(
                    text = "Source: ${AppUpdater.GITHUB_OWNER}/${AppUpdater.GITHUB_REPO}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                statusMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = EmeraldPaid)
                }
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = RoseDue)
                }
                updateInfo?.let { info ->
                    val sizeMb = String.format(Locale.US, "%.1f MB", info.fileSize / (1024.0 * 1024.0))
                    Text(
                        text = if (info.available) {
                            "Latest APK: v${info.versionName} (${info.versionCode}) • $sizeMb"
                        } else {
                            "No APK uploaded to GitHub Releases yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isDownloading) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (downloadProgress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Downloading update... $downloadProgress%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary
                    )
                }
            }
        },
        confirmButton = {
            val info = updateInfo
            if (info != null && info.available) {
                Button(
                    enabled = !isDownloading,
                    onClick = {
                        scope.launch {
                            isDownloading = true
                            downloadProgress = 0
                            errorMessage = null
                            statusMessage = null
                            val res = AppUpdater.downloadAndInstallApk(
                                context = context,
                                apkUrl = info.apkUrl,
                                expectedSize = info.fileSize
                            ) { pct ->
                                downloadProgress = pct
                            }
                            isDownloading = false
                            res.onSuccess {
                                statusMessage = "Starting installer..."
                            }.onFailure {
                                errorMessage = it.message ?: "Update failed"
                            }
                        }
                    }
                ) {
                    Text(if (isDownloading) "Downloading..." else "Download & Install")
                }
            } else {
                Button(
                    enabled = !isChecking,
                    onClick = {
                        scope.launch {
                            isChecking = true
                            errorMessage = null
                            statusMessage = null
                            val res = AppUpdater.checkForUpdate(context)
                            isChecking = false
                            res.onSuccess {
                                updateInfo = it
                                statusMessage = when {
                                    !it.available -> "No APK found in GitHub Releases."
                                    it.isNewerVersion -> "New version available!"
                                    else -> "You are on the latest build (tap to reinstall)."
                                }
                            }.onFailure {
                                errorMessage = it.message ?: "Unable to reach GitHub"
                            }
                        }
                    }
                ) {
                    Text(if (isChecking) "Checking..." else "Check Now")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CloudSyncDialog(
    config: CloudSyncConfig,
    businessNameDefault: String,
    onAuthenticate: suspend (
        workerUrl: String,
        isRegister: Boolean,
        emailOrPhone: String,
        password: String,
        businessName: String
    ) -> Result<CloudSyncConfig>,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tfColors = kbillTextFieldColors()

    var workerUrl by remember(config.workerUrl) { mutableStateOf(config.workerUrl) }
    var isRegister by remember { mutableStateOf(false) }
    var emailOrPhone by remember(config.userEmail) { mutableStateOf(config.userEmail) }
    var password by remember { mutableStateOf("") }
    var businessName by remember(businessNameDefault) { mutableStateOf(businessNameDefault) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Cloud Sync (Neon Postgres)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (config.isSignedIn) {
                    Text(
                        text = "Connected as ${config.userEmail.ifBlank { config.businessName }}",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldPaid,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Worker: ${config.workerUrl}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = if (config.lastSyncAt.isNotBlank()) {
                            "Last sync: ${config.lastSyncAt.take(19).replace('T', ' ')} (v${config.lastSyncVersion})"
                        } else {
                            "Not synced yet (v${config.lastSyncVersion})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanPrimary
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sign Out", color = RoseDue)
                    }
                } else {
                    Text(
                        text = "Offline-first SQLite saves locally anytime and syncs to your Cloudflare Worker + Neon Postgres.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = workerUrl,
                        onValueChange = { workerUrl = it },
                        label = { Text("Cloudflare Worker URL") },
                        placeholder = { Text("https://k-bill-sync.<subdomain>.workers.dev") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isRegister,
                            onClick = { isRegister = false },
                            label = { Text("Sign In") },
                            colors = kbillFilterChipColors(),
                            border = kbillFilterChipBorder(!isRegister)
                        )
                        FilterChip(
                            selected = isRegister,
                            onClick = { isRegister = true },
                            label = { Text("Create Account") },
                            colors = kbillFilterChipColors(),
                            border = kbillFilterChipBorder(isRegister)
                        )
                    }
                    if (isRegister) {
                        OutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it },
                            label = { Text("Business Name") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = emailOrPhone,
                        onValueChange = { emailOrPhone = it },
                        label = { Text("Email or Phone") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = RoseDue)
                }
            }
        },
        confirmButton = {
            if (config.isSignedIn) {
                Button(
                    onClick = {
                        onSyncNow()
                        onDismiss()
                    }
                ) {
                    Text("Sync Now")
                }
            } else {
                Button(
                    enabled = !isBusy && workerUrl.isNotBlank() && emailOrPhone.isNotBlank() && password.length >= 4,
                    onClick = {
                        scope.launch {
                            isBusy = true
                            errorMessage = null
                            val res = onAuthenticate(workerUrl, isRegister, emailOrPhone, password, businessName)
                            isBusy = false
                            res.onFailure { errorMessage = it.message ?: "Auth failed" }
                        }
                    }
                ) {
                    Text(if (isBusy) "Connecting..." else if (isRegister) "Register" else "Sign In")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun PlanSubscribersDialog(
    plan: Plan,
    currencySymbol: String,
    onLoadSubscribers: suspend (Long) -> List<PlanSubscriberRow>,
    onCustomerClick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var rows by remember { mutableStateOf<List<PlanSubscriberRow>?>(null) }
    androidx.compose.runtime.LaunchedEffect(plan.id) {
        rows = onLoadSubscribers(plan.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("${plan.name} Subscribers") },
        text = {
            val list = rows
            if (list == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Loading subscribers...")
                }
            } else if (list.isEmpty()) {
                Text("No customers currently subscribed to this plan.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${list.size} subscriber(s)", style = MaterialTheme.typography.labelMedium, color = CyanPrimary)
                    list.forEach { row ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onDismiss()
                                onCustomerClick(row.customerId)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    val sub = listOfNotNull(row.area.takeIf { it.isNotBlank() }, row.mobile.takeIf { it.isNotBlank() }).joinToString(" • ")
                                    if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Rate: ${BillingCalculator.formatCurrency(row.monthlyTotal, currencySymbol)} × ${row.qty}", style = MaterialTheme.typography.labelSmall, color = CyanPrimary)
                                }
                                StatusPill(
                                    text = if (row.balanceAmount > 0) BillingCalculator.formatCurrency(row.balanceAmount, currencySymbol) else "Paid",
                                    color = if (row.balanceAmount > 0) RoseDue else EmeraldPaid
                                )
                            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaBulkSubscribeDialog(
    areas: List<String>,
    plans: List<Plan>,
    currencySymbol: String,
    onConfirm: (area: String, planId: Long, customRate: Double?, qty: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val activePlans = plans.filter { it.active }.ifEmpty { plans }
    var selectedArea by remember { mutableStateOf(areas.firstOrNull().orEmpty()) }
    var selectedPlan by remember { mutableStateOf(activePlans.firstOrNull()) }
    var areaMenu by remember { mutableStateOf(false) }
    var planMenu by remember { mutableStateOf(false) }
    var customRateText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    val tfColors = kbillTextFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Area-Wise Bulk Subscription") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Subscribe all active customers in an area to a plan:", style = MaterialTheme.typography.bodySmall)
                ExposedDropdownMenuBox(expanded = areaMenu, onExpandedChange = { areaMenu = it }) {
                    OutlinedTextField(
                        value = selectedArea.ifBlank { "No areas available" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Area / Route") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaMenu) },
                        colors = tfColors,
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = areaMenu, onDismissRequest = { areaMenu = false }) {
                        areas.forEach { a ->
                            DropdownMenuItem(text = { Text(a) }, onClick = { selectedArea = a; areaMenu = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = planMenu, onExpandedChange = { planMenu = it }) {
                    OutlinedTextField(
                        value = selectedPlan?.let { "${it.name} (${BillingCalculator.formatCurrency(it.rate, currencySymbol)})" } ?: "No plans",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Plan / Bouquet") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = planMenu) },
                        colors = tfColors,
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = planMenu, onDismissRequest = { planMenu = false }) {
                        activePlans.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} (${BillingCalculator.formatCurrency(p.rate, currencySymbol)})") },
                                onClick = { selectedPlan = p; planMenu = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { customRateText = it },
                        label = { Text("Custom Rate (opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(0.6f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedArea.isNotBlank() && selectedPlan != null && (qtyText.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val p = selectedPlan ?: return@Button
                    onConfirm(selectedArea, p.id, customRateText.toDoubleOrNull(), qtyText.toDoubleOrNull() ?: 1.0)
                    onDismiss()
                }
            ) { Text("Apply to Area") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CollectionSummaryDialog(
    data: CollectionSummaryData,
    currencySymbol: String,
    onCustomerClick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Collection Summary") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Today", style = MaterialTheme.typography.labelSmall)
                        Text(BillingCalculator.formatCurrency(data.todayTotal, currencySymbol), style = MaterialTheme.typography.titleMedium, color = EmeraldPaid, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("This Month", style = MaterialTheme.typography.labelSmall)
                        Text(BillingCalculator.formatCurrency(data.monthTotal, currencySymbol), style = MaterialTheme.typography.titleMedium, color = CyanPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("By Payment Mode", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
                data.byMode.forEach { (mode, amt) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                        Text(BillingCalculator.formatCurrency(amt, currencySymbol), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (data.byCollector.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("By Collector / Source", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
                    data.byCollector.forEach { (collector, amt) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(collector, style = MaterialTheme.typography.bodyMedium)
                            Text(BillingCalculator.formatCurrency(amt, currencySymbol), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Recent Payments (${data.recentPayments.size})", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
                data.recentPayments.take(25).forEach { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onDismiss()
                            onCustomerClick(p.customerId)
                        }.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.customerName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${p.mode.label} • ${p.collector} • ${p.timestamp.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(BillingCalculator.formatCurrency(p.paidAmount, currencySymbol), style = MaterialTheme.typography.bodyMedium, color = EmeraldPaid, fontWeight = FontWeight.Bold)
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
fun ThermalPrintDialog(
    customer: Customer,
    payment: PaymentItem,
    profile: BusinessProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPerm by remember { mutableStateOf(ThermalPrinterHelper.hasBluetoothPermission(context)) }
    var devices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isPrinting by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) {
            ThermalPrinterHelper.getPairedPrinters(context)
                .onSuccess { devices = it; errorMsg = null }
                .onFailure { errorMsg = it.message }
        } else {
            errorMsg = "Bluetooth permission denied"
        }
    }

    androidx.compose.runtime.LaunchedEffect(hasPerm) {
        if (hasPerm) {
            ThermalPrinterHelper.getPairedPrinters(context)
                .onSuccess { devices = it; errorMsg = null }
                .onFailure { errorMsg = it.message }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Bluetooth Thermal Receipt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Receipt for ${customer.fullName} • ${BillingCalculator.formatCurrency(payment.paidAmount, profile.currencySymbol)}", style = MaterialTheme.typography.bodyMedium)
                if (!hasPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Button(onClick = { permLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }) {
                        Text("Allow Bluetooth Printers")
                    }
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = RoseDue) }
                statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = EmeraldPaid) }
                if (hasPerm && devices.isEmpty() && errorMsg == null) {
                    Text("No paired Bluetooth printers found. Pair your 58mm/80mm ESC/POS printer in Android Bluetooth settings first.", style = MaterialTheme.typography.bodySmall)
                }
                devices.forEach { dev ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !isPrinting) {
                            scope.launch {
                                isPrinting = true
                                errorMsg = null
                                statusMsg = "Printing..."
                                ThermalPrinterHelper.printReceipt(context, dev, customer, payment, profile)
                                    .onSuccess { statusMsg = "Printed to ${dev.name ?: dev.address}!" }
                                    .onFailure { errorMsg = it.message ?: "Print failed"; statusMsg = null }
                                isPrinting = false
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(dev.name ?: "Bluetooth Printer", style = MaterialTheme.typography.titleSmall)
                            Text(dev.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
