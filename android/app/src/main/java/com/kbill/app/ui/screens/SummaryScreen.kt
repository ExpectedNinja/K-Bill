package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.Customer
import com.kbill.app.data.DashboardMetrics
import com.kbill.app.ui.components.InitialsAvatar
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.theme.AmberWarning
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.RoseDue

@Composable
fun SummaryScreen(
    metrics: DashboardMetrics,
    currencySymbol: String,
    activeRoleLabel: String,
    showMonthlyCollection: Boolean,
    onCollectPayment: () -> Unit,
    onQuickCollectCustomer: (Customer) -> Unit,
    onAddCustomer: () -> Unit,
    onGenerateMonthlyBills: () -> Unit,
    onCustomerClick: (Customer) -> Unit,
    onOpenReports: () -> Unit,
    onFilterPendingDues: () -> Unit,
    onFilterAllCustomers: () -> Unit,
    onFilterFollowUpsToday: () -> Unit,
    onOpenRenewals: () -> Unit,
    onAreaClick: (String) -> Unit,
    onSyncNow: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Bix42 Top Status Bar
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Local Ledger Ready • $activeRoleLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${metrics.activeCustomers} active • ${metrics.inactiveCustomers} inactive • ${metrics.totalCustomers} total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onSyncNow,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // 1. Bix42 Summary Overview Strip (cv_userDetail — Today / Monthly / Pending Dues)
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
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenReports)
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = BillingCalculator.formatCurrency(metrics.todayCollection, currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldPaid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenReports),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "This Month",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (showMonthlyCollection) {
                                BillingCalculator.formatCurrency(metrics.monthlyCollection, currencySymbol)
                            } else {
                                "Restricted"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onFilterPendingDues),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Pending Due",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = BillingCalculator.formatCurrency(metrics.totalPendingDues, currencySymbol),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (metrics.totalPendingDues > 0.0) RoseDue else EmeraldPaid,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 2. Bix42 2-Column KPI & Quick Action Grid (recycler_summary)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onFilterAllCustomers),
                        title = "Customers",
                        value = "${metrics.activeCustomers} / ${metrics.inactiveCustomers}",
                        subtitle = "${metrics.totalCustomers} total (Active/Inact)",
                        icon = Icons.Outlined.Group,
                        accent = MaterialTheme.colorScheme.primary
                    )
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenRenewals),
                        title = "Renewals Due",
                        value = "${metrics.upcomingOrExpiredRenewals}",
                        subtitle = "Next 7 days / Expired",
                        icon = Icons.Outlined.EventRepeat,
                        accent = AmberWarning
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onFilterFollowUpsToday),
                        title = "Today's Follow-ups",
                        value = "${metrics.todayFollowUpsCount}",
                        subtitle = "Tap to view list",
                        icon = Icons.Outlined.NotificationsActive,
                        accent = CyanPrimary
                    )
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenReports),
                        title = "Area Breakdown",
                        value = "${metrics.areaBreakdown.size}",
                        subtitle = "Areas • View Reports",
                        icon = Icons.Outlined.LocationOn,
                        accent = EmeraldPaid
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onCollectPayment),
                        title = "Collect Payment",
                        value = "Record",
                        subtitle = "Cash / UPI / Bank",
                        icon = Icons.Outlined.Payments,
                        accent = EmeraldPaid
                    )
                    KpiCompactTile(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onGenerateMonthlyBills),
                        title = "Monthly Bills",
                        value = "Generate",
                        subtitle = "Bill active plans",
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        accent = AmberWarning
                    )
                }
            }
        }

        if (metrics.areaBreakdown.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Area-Wise Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        metrics.areaBreakdown.take(10).forEach { areaRow ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(170.dp)
                                    .clickable { onAreaClick(areaRow.area) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = areaRow.area,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${areaRow.activeCount}/${areaRow.customerCount} active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Due: ${BillingCalculator.formatCurrency(areaRow.pendingDues, currencySymbol)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (areaRow.pendingDues > 0) RoseDue else EmeraldPaid,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Needs Attention / Pending Dues Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Needs Attention",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pending dues sorted by highest balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${metrics.pendingDueCustomers.size} due",
                    color = if (metrics.pendingDueCustomers.isNotEmpty()) RoseDue else EmeraldPaid
                )
            }
        }

        if (metrics.pendingDueCustomers.isEmpty()) {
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
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircleOutline,
                            contentDescription = null,
                            tint = EmeraldPaid,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "All caught up! No pending dues.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = EmeraldPaid,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(metrics.pendingDueCustomers, key = { it.id }) { customer ->
                PendingDueCard(
                    customer = customer,
                    currencySymbol = currencySymbol,
                    onClick = { onCustomerClick(customer) },
                    onQuickCollect = { onQuickCollectCustomer(customer) }
                )
            }
        }
    }
}

@Composable
private fun MonthlyOverviewHeroCard(
    metrics: DashboardMetrics,
    currencySymbol: String,
    showMonthlyCollection: Boolean,
    onClickDues: () -> Unit,
    onClickReports: () -> Unit
) {
    val totalVolume = metrics.monthlyCollection + metrics.totalPendingDues
    val collectionRatio = if (totalVolume > 0.0) {
        (metrics.monthlyCollection / totalVolume).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val pct = (collectionRatio * 100).toInt()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MONTHLY OVERVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                StatusPill(
                    text = if (totalVolume > 0.0) "$pct% collected" else "No dues",
                    color = if (totalVolume <= 0.0 || pct >= 70) EmeraldPaid else AmberWarning
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Total Pending Dues",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = BillingCalculator.formatCurrency(metrics.totalPendingDues, currencySymbol),
                style = MaterialTheme.typography.displaySmall,
                color = if (metrics.totalPendingDues > 0.0) RoseDue else EmeraldPaid,
                modifier = Modifier.clickable(onClick = onClickDues)
            )

            Spacer(Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { collectionRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClickReports),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Collection",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (showMonthlyCollection) {
                            BillingCalculator.formatCurrency(metrics.monthlyCollection, currencySymbol)
                        } else {
                            "Restricted"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldPaid,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Today's Collection",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = BillingCalculator.formatCurrency(metrics.todayCollection, currencySymbol),
                        style = MaterialTheme.typography.titleLarge,
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCompactTile(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PendingDueCard(
    customer: Customer,
    currencySymbol: String,
    onClick: () -> Unit,
    onQuickCollect: () -> Unit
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
                size = 42.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOfNotNull(
                    customer.area.takeIf { it.isNotBlank() },
                    customer.stbNumbers.takeIf { it.isNotBlank() }?.let { "STB: $it" },
                    customer.mobile.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                StatusPill(
                    text = "Due ${BillingCalculator.formatCurrency(customer.balanceAmount, currencySymbol)}",
                    color = RoseDue
                )
            }

            FilledTonalButton(
                onClick = onQuickCollect,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Collect",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
