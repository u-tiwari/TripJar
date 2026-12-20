package com.tripwallet.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.data.ContributionEntity
import com.tripwallet.app.data.ExpenseEntity
import com.tripwallet.app.data.RefundEntity
import com.tripwallet.app.data.SettlementEntity
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.CyanAccent
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.viewmodel.TripViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class LedgerItem {
    abstract val id: Long
    abstract val timestamp: Long
    abstract val titleText: String

    data class ExpenseItem(val expense: ExpenseEntity, val netAmountPaise: Long) : LedgerItem() {
        override val id: Long get() = expense.id
        override val timestamp: Long get() = expense.at
        override val titleText: String get() = expense.title
    }

    data class ContributionItem(val contribution: ContributionEntity) : LedgerItem() {
        override val id: Long get() = contribution.id
        override val timestamp: Long get() = contribution.at
        override val titleText: String get() = "Contribution"
    }

    data class RefundItem(val refund: RefundEntity) : LedgerItem() {
        override val id: Long get() = refund.id
        override val timestamp: Long get() = refund.receivedAt ?: refund.createdAt
        override val titleText: String get() = "Refund"
    }

    data class SettlementItem(val settlement: SettlementEntity) : LedgerItem() {
        override val id: Long get() = settlement.id
        override val timestamp: Long get() = settlement.at
        override val titleText: String get() = "Settlement"
    }
}

@Composable
fun LedgerScreen(
    viewModel: TripViewModel,
    snackbarHostState: SnackbarHostState,
    onEditExpense: (ExpenseEntity) -> Unit = {}
) {
    val expenses by viewModel.expenses.collectAsState()
    val contributions by viewModel.contributions.collectAsState()
    val refunds by viewModel.refunds.collectAsState()
    val settlements by viewModel.settlements.collectAsState()
    val members by viewModel.members.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // All, Expenses, Contributions, Refunds, Settlements
    var selectedItemForDetail by remember { mutableStateOf<LedgerItem?>(null) }

    // Prepare unified sorted ledger items
    val allItems = remember(expenses, contributions, refunds, settlements, searchQuery, selectedFilter) {
        val refundsByExpense = refunds.filter { it.status == "ACTIVE" && it.refundStatus == "RECEIVED" }
            .groupBy { it.expenseId }

        val list = mutableListOf<LedgerItem>()

        if (selectedFilter in listOf("All", "Expenses")) {
            list.addAll(
                expenses.filter { it.status == "ACTIVE" }
                    .map { exp ->
                        val refSum = refundsByExpense[exp.id]?.sumOf { it.amountPaise } ?: 0L
                        LedgerItem.ExpenseItem(exp, exp.amountPaise - refSum)
                    }
            )
        }

        if (selectedFilter in listOf("All", "Contributions")) {
            list.addAll(
                contributions.filter { it.status == "ACTIVE" }
                    .map { LedgerItem.ContributionItem(it) }
            )
        }

        if (selectedFilter in listOf("All", "Refunds")) {
            list.addAll(
                refunds.filter { it.status == "ACTIVE" }
                    .map { LedgerItem.RefundItem(it) }
            )
        }

        if (selectedFilter in listOf("All", "Settlements")) {
            list.addAll(
                settlements.filter { it.status == "ACTIVE" }
                    .map { LedgerItem.SettlementItem(it) }
            )
        }

        val filtered = if (searchQuery.isBlank()) {
            list
        } else {
            val q = searchQuery.trim().lowercase()
            list.filter { item ->
                when (item) {
                    is LedgerItem.ExpenseItem -> item.expense.title.lowercase().contains(q) || (item.expense.note?.lowercase()?.contains(q) == true)
                    is LedgerItem.ContributionItem -> item.contribution.note?.lowercase()?.contains(q) == true
                    is LedgerItem.RefundItem -> item.refund.note?.lowercase()?.contains(q) == true
                    is LedgerItem.SettlementItem -> item.settlement.note?.lowercase()?.contains(q) == true
                }
            }
        }

        filtered.sortedByDescending { it.timestamp }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlateBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Trip Ledger",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${allItems.size} active entries",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Search Input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by title or note...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Filter Chips
        item {
            val filters = listOf("All", "Expenses", "Contributions", "Refunds", "Settlements")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { f ->
                    val isSelected = selectedFilter == f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary else GlassSurface)
                            .clickable { selectedFilter = f }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = f,
                            color = if (isSelected) DeepSlateBg else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Ledger Items
        if (allItems.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No transactions found", color = TextSecondary, fontSize = 15.sp)
                    }
                }
            }
        } else {
            items(allItems, key = { "${it::class.simpleName}_${it.id}" }) { item ->
                when (item) {
                    is LedgerItem.ExpenseItem -> {
                        val expense = item.expense
                        val category = categories.find { it.id == expense.categoryId }
                        val payer = if (expense.payerMemberId == null) "Pool" else members.find { it.id == expense.payerMemberId }?.name ?: "Member"
                        val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(expense.at))

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { selectedItemForDetail = item }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(GlassSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(category?.emoji ?: "📦", fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = expense.title,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Paid by $payer • $dateStr",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }


                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = IndianCurrencyFormatter.format(item.netAmountPaise),
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.netAmountPaise != expense.amountPaise) {
                                        Text(
                                            text = IndianCurrencyFormatter.format(expense.amountPaise),
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                    }
                                    if (expense.payerMemberId != null) {
                                        Text(
                                            text = "(Pocket)",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is LedgerItem.ContributionItem -> {
                        val contrib = item.contribution
                        val member = members.find { it.id == contrib.memberId }?.name ?: "Member"
                        val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(contrib.at))

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { selectedItemForDetail = item }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(EmeraldPrimary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🏦", fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Contribution by $member",
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Pooled in • $dateStr",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Text(
                                    text = "+${IndianCurrencyFormatter.format(contrib.amountPaise)}",
                                    color = EmeraldPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is LedgerItem.RefundItem -> {
                        val ref = item.refund
                        val receiver = if (ref.receivedByMemberId == null) "Pool" else members.find { it.id == ref.receivedByMemberId }?.name ?: "Member"

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { selectedItemForDetail = item }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CyanAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("↩️", fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Refund to $receiver",
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Status: ${ref.refundStatus}",
                                            color = if (ref.refundStatus == "RECEIVED") EmeraldPrimary else TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Text(
                                    text = IndianCurrencyFormatter.format(ref.amountPaise),
                                    color = CyanAccent,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is LedgerItem.SettlementItem -> {
                        val sett = item.settlement
                        val fromName = members.find { it.id == sett.fromMemberId }?.name ?: "Debtor"
                        val toName = members.find { it.id == sett.toMemberId }?.name ?: "Creditor"
                        val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(sett.at))

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { selectedItemForDetail = item }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF8B5CF6).copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🤝", fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "$fromName paid $toName",
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Settlement • $dateStr",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Text(
                                    text = IndianCurrencyFormatter.format(sett.amountPaise),
                                    color = Color(0xFF8B5CF6),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail & Void Dialog
    selectedItemForDetail?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItemForDetail = null },
            containerColor = CardBackground,
            title = {
                Text(text = "Entry Details", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(text = item.titleText, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    when (item) {
                        is LedgerItem.ExpenseItem -> {
                            Text("Amount: ${IndianCurrencyFormatter.format(item.expense.amountPaise)}", color = TextSecondary)
                            if (item.expense.note != null) {
                                Text("Note: ${item.expense.note}", color = TextSecondary)
                            }
                        }
                        is LedgerItem.ContributionItem -> {
                            Text("Amount: ${IndianCurrencyFormatter.format(item.contribution.amountPaise)}", color = TextSecondary)
                            if (item.contribution.note != null) {
                                Text("Note: ${item.contribution.note}", color = TextSecondary)
                            }
                        }
                        is LedgerItem.RefundItem -> {
                            Text("Amount: ${IndianCurrencyFormatter.format(item.refund.amountPaise)}", color = TextSecondary)
                        }
                        is LedgerItem.SettlementItem -> {
                            Text("Amount: ${IndianCurrencyFormatter.format(item.settlement.amountPaise)}", color = TextSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Moving this to Trash preserves history and can be restored anytime.", color = TextMuted, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Row {
                    if (item is LedgerItem.ExpenseItem) {
                        TextButton(
                            onClick = {
                                val exp = item.expense
                                selectedItemForDetail = null
                                onEditExpense(exp)
                            }
                        ) {
                            Text("Edit Entry", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { selectedItemForDetail = null }) {
                        Text("Close", color = TextSecondary)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val targetItem = item
                        selectedItemForDetail = null
                        when (targetItem) {
                            is LedgerItem.ExpenseItem -> {
                                viewModel.voidExpense(targetItem.expense.id)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar("Expense moved to Trash", "Undo")
                                    if (res.name == "ActionPerformed") viewModel.restoreExpense(targetItem.expense.id)
                                }
                            }
                            is LedgerItem.ContributionItem -> {
                                viewModel.voidContribution(targetItem.contribution.id)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar("Contribution moved to Trash", "Undo")
                                    if (res.name == "ActionPerformed") viewModel.restoreContribution(targetItem.contribution.id)
                                }
                            }
                            is LedgerItem.RefundItem -> {
                                viewModel.voidRefund(targetItem.refund.id)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar("Refund moved to Trash", "Undo")
                                    if (res.name == "ActionPerformed") viewModel.restoreRefund(targetItem.refund.id)
                                }
                            }
                            is LedgerItem.SettlementItem -> {
                                viewModel.voidSettlement(targetItem.settlement.id)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar("Settlement moved to Trash", "Undo")
                                    if (res.name == "ActionPerformed") viewModel.restoreSettlement(targetItem.settlement.id)
                                }
                            }
                        }
                    }
                ) {
                    Text("Move to Trash", color = BalanceNegative)
                }
            }
        )
    }
}
