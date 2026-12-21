package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.Plan
import com.kbill.app.data.PlanFilterState
import com.kbill.app.ui.components.PillSearchBar
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.components.kbillFilterChipBorder
import com.kbill.app.ui.components.kbillFilterChipColors
import com.kbill.app.ui.theme.AmberWarning
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.IndigoSecondary
import com.kbill.app.ui.theme.RoseDue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    plans: List<Plan>,
    query: String,
    showSearchBar: Boolean,
    planFilter: PlanFilterState,
    selectionMode: Boolean,
    selectedIds: Set<Long>,
    showFilterSheet: Boolean,
    currencySymbol: String,
    onDismissFilterSheet: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (PlanFilterState) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onAddPlan: () -> Unit,
    onEditPlan: (Plan) -> Unit,
    onDeletePlan: (Plan) -> Unit,
    onToggleHoliday: (Plan) -> Unit,
    onViewSubscribers: (Plan) -> Unit = {}
) {
    var planToDelete by remember { mutableStateOf<Plan?>(null) }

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
                    placeholder = "Search cable plans, broadcasters, genres..."
                )
                Spacer(Modifier.height(10.dp))
            }

            if (planFilter.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeLabels = listOfNotNull(
                        planFilter.channelType,
                        planFilter.paymentType,
                        planFilter.isPackage?.let { if (it) "Packages" else "Channels" }
                    ).joinToString(" • ")
                    Text(
                        text = "Filtered: $activeLabels",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary
                    )
                    TextButton(onClick = { onFilterChange(PlanFilterState()) }) {
                        Text("Clear", color = RoseDue)
                    }
                }
            }

            if (plans.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (query.isBlank() && !planFilter.isActive) {
                                "No plans yet. Tap + to add a Cable TV plan."
                            } else {
                                "No matching plans."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(plans, key = { it.id }) { plan ->
                        PlanCard(
                            plan = plan,
                            currencySymbol = currencySymbol,
                            selectionMode = selectionMode,
                            selected = plan.id in selectedIds,
                            onToggleSelect = { onToggleSelect(plan.id) },
                            onEdit = { onEditPlan(plan) },
                            onDelete = { planToDelete = plan },
                            onToggleHoliday = { onToggleHoliday(plan) },
                            onClickRow = { onViewSubscribers(plan) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            thickness = 0.75.dp
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddPlan,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(28.dp),
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            text = { Text("Add Plan", fontWeight = FontWeight.Bold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    planToDelete?.let { plan ->
        AlertDialog(
            onDismissRequest = { planToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete Plan") },
            text = { Text("Delete '${plan.name}'? Any customer subscriptions linked to this plan will also be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlan(plan)
                    planToDelete = null
                }) {
                    Text("Delete", color = RoseDue)
                }
            },
            dismissButton = {
                TextButton(onClick = { planToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFilterSheet) {
        PlanFilterSheet(
            initial = planFilter,
            onDismiss = onDismissFilterSheet,
            onApply = {
                onFilterChange(it)
                onDismissFilterSheet()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanFilterSheet(
    initial: PlanFilterState,
    onDismiss: () -> Unit,
    onApply: (PlanFilterState) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initial) { mutableStateOf(initial) }
    val chipColors = kbillFilterChipColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filter Plans", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { draft = PlanFilterState() }) {
                    Text("Reset", color = RoseDue)
                }
            }

            // Channel Type (HD / SD)
            Text("Channel Type", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", "HD" to "HD", "SD" to "SD").forEach { (valStr, label) ->
                    val sel = draft.channelType == valStr
                    FilterChip(
                        selected = sel,
                        onClick = { draft = draft.copy(channelType = valStr) },
                        label = { Text(label) },
                        colors = chipColors,
                        border = kbillFilterChipBorder(sel)
                    )
                }
            }

            // Payment Type (Pay / FTA)
            Text("Channel Payment Type", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", "Pay" to "Pay", "FTA" to "FTA").forEach { (valStr, label) ->
                    val sel = draft.paymentType == valStr
                    FilterChip(
                        selected = sel,
                        onClick = { draft = draft.copy(paymentType = valStr) },
                        label = { Text(label) },
                        colors = chipColors,
                        border = kbillFilterChipBorder(sel)
                    )
                }
            }

            // Package vs Channel
            Text("Bouquet / Channel", style = MaterialTheme.typography.labelLarge, color = CyanPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", true to "Packages Only", false to "Channels Only").forEach { (pkgVal, label) ->
                    val sel = draft.isPackage == pkgVal
                    FilterChip(
                        selected = sel,
                        onClick = { draft = draft.copy(isPackage = pkgVal) },
                        label = { Text(label) },
                        colors = chipColors,
                        border = kbillFilterChipBorder(sel)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(onClick = { onApply(draft) }, modifier = Modifier.weight(1f)) {
                    Text("Apply")
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: Plan,
    currencySymbol: String,
    selectionMode: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleHoliday: () -> Unit,
    onClickRow: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (selectionMode) onToggleSelect() else onClickRow()
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = plan.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            text = if (plan.active) "Active" else "Inactive",
                            color = if (plan.active) EmeraldPaid else RoseDue
                        )
                        if (plan.isHoliday) {
                            StatusPill(text = "Holiday", color = AmberWarning)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = plan.channelType, color = CyanPrimary)
                        StatusPill(text = plan.paymentType, color = IndigoSecondary)
                        StatusPill(text = if (plan.isPackage) "Package" else "Channel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (plan.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = plan.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!selectionMode) {
                    Row {
                        IconButton(onClick = onToggleHoliday) {
                            Icon(
                                imageVector = if (plan.isHoliday) Icons.Outlined.PlayCircleOutline else Icons.Outlined.PauseCircleOutline,
                                contentDescription = if (plan.isHoliday) "Resume Plan" else "Holiday / Pause",
                                tint = if (plan.isHoliday) EmeraldPaid else AmberWarning
                            )
                        }
                        IconButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit Plan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Plan",
                                tint = RoseDue
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = BillingCalculator.formatCurrency(plan.rateWithGst, currencySymbol) + "/mo",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (plan.gstPercent > 0.0) {
                        StatusPill(
                            text = "${plan.gstPercent.let { if (it % 1.0 == 0.0) it.toInt() else it }}% GST",
                            color = CyanPrimary
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${plan.subscriberCount} active",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
