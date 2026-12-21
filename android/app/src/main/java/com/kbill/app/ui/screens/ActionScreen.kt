package com.kbill.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.kbill.app.ui.components.StatusPill
import com.kbill.app.ui.theme.AmberWarning
import com.kbill.app.ui.theme.CyanPrimary
import com.kbill.app.ui.theme.EmeraldPaid
import com.kbill.app.ui.theme.IndigoSecondary
import com.kbill.app.ui.theme.RoseDue

private data class QuickActionTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun ActionScreen(
    profileCompletionPercent: Int,
    onAddCustomer: () -> Unit,
    onAddPlan: () -> Unit,
    onCollectPayment: () -> Unit,
    onGenerateMonthlyBills: () -> Unit,
    onAddExpense: () -> Unit,
    onBankAndUpi: () -> Unit,
    onImportExcel: () -> Unit,
    onOpenReports: () -> Unit
) {
    val tiles = listOf(
        QuickActionTile(
            title = "Add Customer",
            subtitle = "New subscriber & STB",
            icon = Icons.Outlined.PersonAdd,
            accent = CyanPrimary,
            onClick = onAddCustomer
        ),
        QuickActionTile(
            title = "Add Plan",
            subtitle = "Create bouquet or rate",
            icon = Icons.Outlined.LiveTv,
            accent = IndigoSecondary,
            onClick = onAddPlan
        ),
        QuickActionTile(
            title = "Collect Payment",
            subtitle = "Cash, UPI, Bank, Cheque",
            icon = Icons.Outlined.Payments,
            accent = EmeraldPaid,
            onClick = onCollectPayment
        ),
        QuickActionTile(
            title = "Generate Monthly Bills",
            subtitle = "Bill all active plans",
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            accent = AmberWarning,
            onClick = onGenerateMonthlyBills
        ),
        QuickActionTile(
            title = "Add Expense",
            subtitle = "Broadcaster, fuel, salary",
            icon = Icons.Outlined.Receipt,
            accent = RoseDue,
            onClick = onAddExpense
        ),
        QuickActionTile(
            title = "Bank / UPI Details",
            subtitle = "QR & payment account",
            icon = Icons.Outlined.AccountBalance,
            accent = EmeraldPaid,
            onClick = onBankAndUpi
        ),
        QuickActionTile(
            title = "Import Excel / CSV",
            subtitle = "Bix42 .xlsx or .csv import",
            icon = Icons.Outlined.TableView,
            accent = CyanPrimary,
            onClick = onImportExcel
        ),
        QuickActionTile(
            title = "Reports",
            subtitle = "Collection & area stats",
            icon = Icons.Outlined.Analytics,
            accent = IndigoSecondary,
            onClick = onOpenReports
        )
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bix42 Profile Completion Card
        item(span = { GridItemSpan(2) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBankAndUpi),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profile & Bank Completion",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "$profileCompletionPercent%",
                            color = if (profileCompletionPercent >= 80) EmeraldPaid else AmberWarning
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (profileCompletionPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "Tap to update business, GST, UPI & bank details",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(tiles) { tile ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = tile.onClick),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        color = tile.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.5.dp, tile.accent.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = null,
                            tint = tile.accent,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tile.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
