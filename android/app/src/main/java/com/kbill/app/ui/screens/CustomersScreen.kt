package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.Customer
import com.kbill.app.data.CustomerFilterState
import com.kbill.app.data.CustomerSort
import com.kbill.app.data.CustomerStatusFilter
import com.kbill.app.data.DueDateFilter
import com.kbill.app.data.FollowUpFilter
import com.kbill.app.data.PaymentMode
import com.kbill.app.data.PaymentTypeFilter
import com.kbill.app.ui.components.InitialsAvatar
import com.kbill.app.ui.components.PillSearchBar
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.components.kbillFilterChipBorder
import com.kbill.app.ui.components.kbillFilterChipColors
import com.kbill.app.ui.components.kbillTextFieldColors
import com.kbill.app.ui.theme.AmberWarning
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.RoseDue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    customers: List<Customer>,
    query: String,
    showSearchBar: Boolean,
    filterState: CustomerFilterState,
    activeSort: CustomerSort,
    areas: List<String>,
    currencySymbol: String,
    showFilterSheet: Boolean,
    onDismissFilterSheet: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterStateChange: (CustomerFilterState) -> Unit,
    onSortChange: (CustomerSort) -> Unit,
    onAddCustomer: () -> Unit,
    onCustomerClick: (Customer) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            if (showSearchBar || query.isNotEmpty()) {
                PillSearchBar(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholder = "Search name, Telugu name, phone, #seq, STB, VC..."
                )
                Spacer(Modifier.height(8.dp))
            }

            // Quick status & active filter summary bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val chipColors = kbillFilterChipColors()
                FilterChip(
                    selected = filterState.activeCategoryCount > 0,
                    onClick = onOpenFilterSheet,
                    leadingIcon = { Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            if (filterState.activeCategoryCount > 0) {
                                "Filters (${filterState.activeCategoryCount})"
                            } else {
                                "Filter"
                            }
                        )
                    },
                    colors = chipColors,
                    border = kbillFilterChipBorder(filterState.activeCategoryCount > 0),
                    shape = RoundedCornerShape(20.dp)
                )

                PaymentTypeFilter.entries.forEach { pt ->
                    val sel = filterState.paymentType == pt
                    FilterChip(
                        selected = sel,
                        onClick = { onFilterStateChange(filterState.copy(paymentType = pt)) },
                        label = { Text(pt.label) },
                        colors = chipColors,
                        border = kbillFilterChipBorder(sel),
                        shape = RoundedCornerShape(20.dp)
                    )
                }

                if (filterState.activeCategoryCount > 0) {
                    TextButton(onClick = { onFilterStateChange(CustomerFilterState()) }) {
                        Text("Reset", color = RoseDue)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${customers.size} customer${if (customers.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        val entries = CustomerSort.entries
                        val next = entries[(entries.indexOf(activeSort) + 1) % entries.size]
                        onSortChange(next)
                    }
                ) {
                    Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanPrimary)
                    Text(
                        text = activeSort.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary
                    )
                }
            }

            if (customers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No customers match your filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(customers, key = { it.id }) { customer ->
                        CustomerRowCard(
                            customer = customer,
                            currencySymbol = currencySymbol,
                            onClick = { onCustomerClick(customer) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddCustomer,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = "Add Customer")
        }
    }

    if (showFilterSheet) {
        Bix42CustomerFilterSheet(
            initial = filterState,
            areas = areas,
            onDismiss = onDismissFilterSheet,
            onApply = { updated ->
                onFilterStateChange(updated)
                onDismissFilterSheet()
            },
            onReset = {
                onFilterStateChange(CustomerFilterState())
                onDismissFilterSheet()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Bix42CustomerFilterSheet(
    initial: CustomerFilterState,
    areas: List<String>,
    onDismiss: () -> Unit,
    onApply: (CustomerFilterState) -> Unit,
    onReset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initial) { mutableStateOf(initial) }
    var selectedCategory by remember { mutableIntStateOf(0) }

    val categories = listOf(
        "Payment Type" to (draft.paymentType != PaymentTypeFilter.ALL),
        "Customer Status" to (draft.customerStatus != CustomerStatusFilter.ALL),
        "Last Billed / Due" to (draft.dueDateFilter != DueDateFilter.ALL),
        "Area" to draft.selectedAreas.isNotEmpty(),
        "Follow Up" to (draft.followUpFilter != FollowUpFilter.ALL),
        "Payment Mode" to (draft.paymentMode != null)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filter Customers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onReset) {
                    Text("Reset All", color = RoseDue)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Exact Bix42 left-rail + right-pane 6-category layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                // Left rail
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .verticalScroll(rememberScrollState())
                ) {
                    categories.forEachIndexed { idx, (label, hasActive) ->
                        val isSelected = selectedCategory == idx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.surfaceContainerLow
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable { selectedCategory = idx }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasActive) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(RoseDue)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }

                // Right options pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (selectedCategory) {
                        0 -> PaymentTypeFilter.entries.forEach { pt ->
                            RadioOptionRow(pt.label, draft.paymentType == pt) {
                                draft = draft.copy(paymentType = pt)
                            }
                        }
                        1 -> CustomerStatusFilter.entries.forEach { st ->
                            RadioOptionRow(st.label, draft.customerStatus == st) {
                                draft = draft.copy(customerStatus = st)
                            }
                        }
                        2 -> {
                            DueDateFilter.entries.forEach { dd ->
                                RadioOptionRow(dd.label, draft.dueDateFilter == dd) {
                                    draft = draft.copy(dueDateFilter = dd)
                                }
                            }
                            if (draft.dueDateFilter == DueDateFilter.CUSTOM_RANGE) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = draft.customStartDate,
                                    onValueChange = { draft = draft.copy(customStartDate = it) },
                                    label = { Text("Start (YYYY-MM-DD)") },
                                    singleLine = true,
                                    colors = kbillTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = draft.customEndDate,
                                    onValueChange = { draft = draft.copy(customEndDate = it) },
                                    label = { Text("End (YYYY-MM-DD)") },
                                    singleLine = true,
                                    colors = kbillTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        3 -> {
                            if (areas.isEmpty()) {
                                Text("No areas configured.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                areas.forEach { area ->
                                    val checked = area in draft.selectedAreas
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val next = if (checked) draft.selectedAreas - area else draft.selectedAreas + area
                                                draft = draft.copy(selectedAreas = next)
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                val next = if (isChecked) draft.selectedAreas + area else draft.selectedAreas - area
                                                draft = draft.copy(selectedAreas = next)
                                            }
                                        )
                                        Text(area, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                        4 -> FollowUpFilter.entries.forEach { fu ->
                            RadioOptionRow(fu.label, draft.followUpFilter == fu) {
                                draft = draft.copy(followUpFilter = fu)
                            }
                        }
                        5 -> {
                            RadioOptionRow("All", draft.paymentMode == null) {
                                draft = draft.copy(paymentMode = null)
                            }
                            PaymentMode.entries.forEach { mode ->
                                RadioOptionRow(mode.label, draft.paymentMode == mode) {
                                    draft = draft.copy(paymentMode = mode)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) {
                    Text("Apply Filters")
                }
            }
        }
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun CustomerRowCard(
    customer: Customer,
    currencySymbol: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InitialsAvatar(
                name = customer.fullName,
                isActive = customer.active,
                size = 44.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (customer.active) EmeraldPaid else RoseDue)
                    )
                    if (customer.seqNo.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "#${customer.seqNo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = customer.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                if (customer.billName.isNotBlank() && !customer.billName.equals(customer.fullName, ignoreCase = true)) {
                    Text(
                        text = customer.billName,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(3.dp))

                val line2 = listOfNotNull(
                    customer.area.takeIf { it.isNotBlank() },
                    customer.mobile.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (line2.isNotBlank()) {
                    Text(
                        text = line2,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val hw = listOfNotNull(
                    customer.stbNumbers.takeIf { it.isNotBlank() }?.let { "STB: $it" },
                    customer.vcNumbers.takeIf { it.isNotBlank() }?.let { "VC: $it" }
                ).joinToString(" • ")
                if (hw.isNotBlank()) {
                    Text(
                        text = hw,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (customer.lastBillDate.isNotBlank() || customer.followUpDate.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (customer.lastBillDate.isNotBlank()) {
                            StatusPill(
                                text = "Billed ${customer.lastBillDate.take(10)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (customer.followUpDate.isNotBlank()) {
                            StatusPill(
                                text = "F/U ${customer.followUpDate.take(10)}",
                                color = AmberWarning
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                when {
                    customer.balanceAmount > 0.0 -> {
                        StatusPill(
                            text = BillingCalculator.formatCurrency(customer.balanceAmount, currencySymbol),
                            color = RoseDue,
                            padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        )
                        Text(
                            text = "Due",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoseDue.copy(alpha = 0.85f)
                        )
                    }
                    customer.balanceAmount < 0.0 -> {
                        StatusPill(
                            text = BillingCalculator.formatCurrency(-customer.balanceAmount, currencySymbol),
                            color = EmeraldPaid,
                            padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        )
                        Text(
                            text = "Advance",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPaid.copy(alpha = 0.85f)
                        )
                    }
                    else -> {
                        StatusPill(
                            text = "Paid",
                            color = EmeraldPaid,
                            padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
