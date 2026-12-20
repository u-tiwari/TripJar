package com.tripwallet.app.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.data.CategoryEntity
import com.tripwallet.app.data.ExpenseEntity
import com.tripwallet.app.data.MemberEntity
import com.tripwallet.app.data.PaymentMethodEntity
import com.tripwallet.app.engine.CalculatorParser
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.engine.SplitMode
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import com.tripwallet.app.ui.theme.GlassSurfaceInteractive
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.viewmodel.TripViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEntrySheet(
    viewModel: TripViewModel,
    initialTab: Int = 0,
    editingExpense: ExpenseEntity? = null,
    prefilledSettlement: Pair<Long, Long>? = null, // fromMemberId, toMemberId
    prefilledAmountPaise: Long? = null,
    onDismiss: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var showRefundTab by rememberSaveable { mutableStateOf(false) }

    val members by viewModel.members.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val paymentMethods by viewModel.paymentMethods.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val suggestions by viewModel.topSuggestions.collectAsState()

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlateBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
                // Header (Safe from notification bar clashing)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingExpense != null) "Edit Expense" else "Add Entry",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }

                // Tabs (hidden when editing an expense)
                if (editingExpense == null) {
                    val tabs = if (showRefundTab) {
                        listOf("Expense", "Pool In", "Settlement", "Refund")
                    } else {
                        listOf("Expense", "Pool In", "Settlement")
                    }

                    TabRow(
                        selectedTabIndex = selectedTab.coerceAtMost(tabs.size - 1),
                        containerColor = Color.Transparent,
                        contentColor = TextPrimary,
                        indicator = { tabPositions ->
                            val index = selectedTab.coerceAtMost(tabs.size - 1)
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                                color = EmeraldPrimary
                            )
                        },
                        divider = {}
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedTab == index) EmeraldPrimary else TextSecondary
                                    )
                                }
                            )
                        }
                    }

                    if (!showRefundTab) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "+ Record Refund",
                                color = TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable {
                                    showRefundTab = true
                                    selectedTab = 3
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (if (editingExpense != null) 0 else selectedTab) {
                        0 -> ExpenseForm(
                            members = members,
                            categories = categories,
                            paymentMethods = paymentMethods,
                            suggestions = suggestions.map { it.titleLower },
                            editingExpense = editingExpense,
                            onSubmit = { title, amount, catId, payerId, methodId, mode, participants, weights, exactMap, note, dateMillis ->
                                if (editingExpense != null) {
                                    viewModel.updateExpense(
                                        editingExpense.id, title, amount, catId, payerId, methodId, mode,
                                        participants, weights, exactMap, note, dateMillis
                                    )
                                } else {
                                    viewModel.addExpense(
                                        title, amount, catId, payerId, methodId, mode,
                                        participants, weights, exactMap, note, dateMillis
                                    )
                                }
                                onDismiss()
                            }
                        )
                        1 -> ContributionForm(
                            members = members,
                            paymentMethods = paymentMethods,
                            onSubmit = { memberId, amount, methodId, note ->
                                viewModel.addContribution(memberId, amount, methodId, note)
                                onDismiss()
                            }
                        )
                        2 -> SettlementForm(
                            members = members,
                            paymentMethods = paymentMethods,
                            initialFrom = prefilledSettlement?.first,
                            initialTo = prefilledSettlement?.second,
                            initialAmountPaise = prefilledAmountPaise,
                            onSubmit = { fromId, toId, amount, methodId, note ->
                                viewModel.addSettlement(fromId, toId, amount, methodId, note)
                                onDismiss()
                            }
                        )
                        3 -> RefundForm(
                            expenses = expenses,
                            members = members,
                            onSubmit = { expenseId, amount, receiverId, status, note ->
                                viewModel.addRefund(expenseId, amount, receiverId, status, note)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }

private fun getCategoryVectorIcon(name: String): ImageVector {
    return when (name.lowercase().trim()) {
        "food" -> Icons.Default.Restaurant
        "fuel" -> Icons.Default.LocalGasStation
        "transport" -> Icons.Default.DirectionsCar
        "accommodation", "hotel" -> Icons.Default.Hotel
        "tickets" -> Icons.Default.ConfirmationNumber
        "activities" -> Icons.Default.Explore
        "café", "cafe" -> Icons.Default.LocalCafe
        "shopping" -> Icons.Default.ShoppingBag
        "emergency" -> Icons.Default.Warning
        else -> Icons.Default.Category
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseForm(
    members: List<MemberEntity>,
    categories: List<CategoryEntity>,
    paymentMethods: List<PaymentMethodEntity>,
    suggestions: List<String>,
    editingExpense: ExpenseEntity? = null,
    onSubmit: (String, Long, Long, Long?, Long, SplitMode, List<MemberEntity>, Map<Long, Int>, Map<Long, Long>, String?, Long) -> Unit
) {
    val context = LocalContext.current
    val defaultMethodId = paymentMethods.find { it.name.contains("UPI", ignoreCase = true) }?.id
        ?: paymentMethods.firstOrNull()?.id ?: 1L

    var selectedDateMillis by rememberSaveable {
        mutableStateOf(editingExpense?.at ?: System.currentTimeMillis())
    }

    var amountExpr by remember {
        mutableStateOf(
            editingExpense?.let {
                if (it.amountPaise % 100L == 0L) (it.amountPaise / 100L).toString()
                else String.format(Locale.US, "%.2f", it.amountPaise / 100.0)
            } ?: ""
        )
    }
    var title by remember { mutableStateOf(editingExpense?.title ?: "") }
    var selectedCategoryId by remember { mutableStateOf(editingExpense?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var selectedPayerId by remember { mutableStateOf(editingExpense?.payerMemberId) } // null = Pool
    var selectedMethodId by remember { mutableStateOf(editingExpense?.methodId ?: defaultMethodId) }
    var splitMode by remember {
        mutableStateOf(
            editingExpense?.let {
                try { SplitMode.valueOf(it.splitMode) } catch (_: Exception) { SplitMode.EQUAL }
            } ?: SplitMode.EQUAL
        )
    }
    var note by remember { mutableStateOf(editingExpense?.note ?: "") }
    var showMoreDetails by remember { mutableStateOf(false) }

    val selectedParticipants = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            members.forEach { put(it.id, true) }
        }
    }
    val weights = remember {
        mutableStateMapOf<Long, Int>().apply {
            members.forEach { put(it.id, 1) }
        }
    }
    val exactMap = remember { mutableStateMapOf<Long, String>() }

    val parsedPaise = remember(amountExpr) {
        CalculatorParser.parseToPaise(amountExpr)
    }

    val activeParticipants = members.filter { selectedParticipants[it.id] == true }
    val totalExactPaise = exactMap.values.mapNotNull { CalculatorParser.parseToPaise(it) }.sum()
    val exactRemainder = (parsedPaise ?: 0L) - totalExactPaise
    // For EXACT mode, all paise must be fully allocated (remainder == 0). For other modes, always valid if amount > 0.
    val isExactValid = splitMode != SplitMode.EXACT || (parsedPaise != null && exactRemainder == 0L)
    val isValid = parsedPaise != null && parsedPaise > 0L && title.isNotBlank() && activeParticipants.isNotEmpty() && isExactValid

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // 1. Amount input
            OutlinedTextField(
                value = amountExpr,
                onValueChange = { amountExpr = it },
                label = { Text("Amount (e.g. 120+80 or 3600/4)") },
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Live calculator preview line
            if (parsedPaise != null) {
                Text(
                    text = "= ${IndianCurrencyFormatter.format(parsedPaise)}",
                    color = EmeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            } else if (amountExpr.isNotEmpty()) {
                Text(
                    text = "Enter valid expression",
                    color = BalanceNegative,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Expense Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Expense Title (e.g. Dinner, Fuel)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Title suggestions
            if (suggestions.isNotEmpty() && title.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.take(5).forEach { sug ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                .clickable { title = sug }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(text = sug, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Category Picker (space-efficient horizontal scroll)
            Text("Category", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = selectedCategoryId == cat.id
                    val icon = getCategoryVectorIcon(cat.name)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedCategoryId = cat.id }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldPrimary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = cat.name,
                                color = if (isSelected) EmeraldPrimary else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Paid By (clean separate labels: "Pool", "You", "Abhay" - not combining labels)
            Text("Paid By", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isPoolSelected = (selectedPayerId == null)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPoolSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                        .border(1.dp, if (isPoolSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                        .clickable { selectedPayerId = null }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = if (isPoolSelected) EmeraldPrimary else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Pool",
                            color = if (isPoolSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isPoolSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                members.forEach { m ->
                    val isSelected = selectedPayerId == m.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedPayerId = m.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isSelected) EmeraldPrimary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = m.name,
                                color = if (isSelected) EmeraldPrimary else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Split Mode Selector
            Text("Split", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SplitMode.entries.forEach { mode ->
                    val isSelected = splitMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) EmeraldPrimary else GlassSurface)
                            .clickable { splitMode = mode }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.name,
                            color = if (isSelected) DeepSlateBg else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Exact split: live remainder indicator
            if (splitMode == SplitMode.EXACT && parsedPaise != null) {
                val remaining = parsedPaise - totalExactPaise
                val remainingColor = when {
                    remaining == 0L -> EmeraldPrimary
                    remaining < 0L -> BalanceNegative
                    else -> TextSecondary
                }
                val label = when {
                    remaining == 0L -> "✓ Fully allocated"
                    remaining < 0L -> "Over by ${IndianCurrencyFormatter.format(-remaining)}"
                    else -> "Remaining: ${IndianCurrencyFormatter.format(remaining)}"
                }
                Text(
                    text = label,
                    color = remainingColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Participants Split Editor
            members.forEach { m ->
                val isChecked = selectedParticipants[m.id] ?: true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { selectedParticipants[m.id] = !isChecked }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isChecked) EmeraldPrimary else GlassSurface)
                                .border(1.dp, if (isChecked) EmeraldPrimary else GlassBorder, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = DeepSlateBg, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = m.name, color = TextPrimary, fontSize = 14.sp)
                    }

                    if (isChecked) {
                        when (splitMode) {
                            SplitMode.EQUAL -> {
                                val activeCount = members.count { selectedParticipants[it.id] == true }.coerceAtLeast(1)
                                val estimatedShare = if (parsedPaise != null) parsedPaise / activeCount else 0L
                                Text(
                                    text = "≈ ${IndianCurrencyFormatter.format(estimatedShare)}",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                            SplitMode.SHARES -> {
                                val currentWeight = weights[m.id] ?: 1
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { weights[m.id] = (currentWeight - 1).coerceAtLeast(1) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextSecondary)
                                    }
                                    Text("$currentWeight share", color = TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
                                    IconButton(
                                        onClick = { weights[m.id] = currentWeight + 1 },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextSecondary)
                                    }
                                }
                            }
                            SplitMode.EXACT -> {
                                OutlinedTextField(
                                    value = exactMap[m.id] ?: "",
                                    onValueChange = { exactMap[m.id] = it },
                                    placeholder = { Text("₹ 0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(110.dp),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = EmeraldPrimary,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Payment Method Picker (default UPI)
            Text("Payment Method", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    val isSelected = selectedMethodId == method.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedMethodId = method.id }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = method.name,
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. Collapsible "More details" (Date & Note)
            val dateTimeFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                    .clickable { showMoreDetails = !showMoreDetails }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (showMoreDetails) "Less options" else "More options (Date, Time & Notes)",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (!showMoreDetails) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• ${dateTimeFormat.format(selectedDateMillis)}",
                            color = EmeraldPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Icon(
                    imageVector = if (showMoreDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (showMoreDetails) {
                Spacer(modifier = Modifier.height(10.dp))
                // Quick Date & Time Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassSurface)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val newCal = Calendar.getInstance().apply {
                                        timeInMillis = selectedDateMillis
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    }
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            newCal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                                            newCal.set(Calendar.MINUTE, minute)
                                            newCal.set(Calendar.SECOND, 0)
                                            selectedDateMillis = newCal.timeInMillis
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Date & Time", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(
                        text = dateTimeFormat.format(selectedDateMillis),
                        color = EmeraldPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Permanently Pinned Bottom Submit Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepSlateBg)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = {
                    val paise = parsedPaise ?: return@Button
                    val exactPaiseMap = exactMap.map { (k, v) ->
                        val p = CalculatorParser.parseToPaise(v) ?: 0L
                        k to p
                    }.toMap()

                    onSubmit(
                        title,
                        paise,
                        selectedCategoryId,
                        selectedPayerId,
                        selectedMethodId,
                        splitMode,
                        activeParticipants,
                        weights.toMap(),
                        exactPaiseMap,
                        note.ifBlank { null },
                        selectedDateMillis
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    disabledContainerColor = GlassSurface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (editingExpense != null) "Update Expense" else "Save Expense",
                    color = if (isValid) DeepSlateBg else TextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ContributionForm(
    members: List<MemberEntity>,
    paymentMethods: List<PaymentMethodEntity>,
    onSubmit: (Long, Long, Long, String?) -> Unit
) {
    var amountExpr by remember { mutableStateOf("") }
    var selectedMemberId by remember { mutableStateOf(members.firstOrNull()?.id ?: 1L) }
    var selectedMethodId by remember { mutableStateOf(paymentMethods.firstOrNull()?.id ?: 1L) }
    var note by remember { mutableStateOf("") }

    val parsedPaise = remember(amountExpr) { CalculatorParser.parseToPaise(amountExpr) }

    val isValid = parsedPaise != null && parsedPaise > 0L

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            OutlinedTextField(
                value = amountExpr,
                onValueChange = { amountExpr = it },
                label = { Text("Contribution Amount") },
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (parsedPaise != null) {
                Text(
                    text = "= ${IndianCurrencyFormatter.format(parsedPaise)}",
                    color = EmeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Contributor", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { m ->
                    val isSelected = selectedMemberId == m.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedMemberId = m.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👤 ${m.name}",
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Payment Method", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    val isSelected = selectedMethodId == method.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedMethodId = method.id }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = method.name,
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepSlateBg)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = {
                    val paise = parsedPaise ?: return@Button
                    onSubmit(selectedMemberId, paise, selectedMethodId, note)
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    disabledContainerColor = GlassSurface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Record Contribution",
                    color = if (isValid) DeepSlateBg else TextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun RefundForm(
    expenses: List<ExpenseEntity>,
    members: List<MemberEntity>,
    onSubmit: (Long, Long, Long?, String, String?) -> Unit
) {
    var amountExpr by remember { mutableStateOf("") }
    var selectedExpenseId by remember { mutableStateOf(expenses.firstOrNull()?.id ?: 0L) }
    var selectedReceiverId by remember { mutableStateOf<Long?>(null) } // null = Pool
    var refundStatus by remember { mutableStateOf("RECEIVED") } // RECEIVED or PENDING
    var note by remember { mutableStateOf("") }

    val parsedPaise = remember(amountExpr) { CalculatorParser.parseToPaise(amountExpr) }

    val isValid = parsedPaise != null && parsedPaise > 0L && selectedExpenseId > 0L

    Column(modifier = Modifier.fillMaxSize()) {
        if (expenses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No active expenses to refund.", color = TextMuted)
            }
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Text("Select Expense", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                expenses.forEach { exp ->
                    val isSelected = selectedExpenseId == exp.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedExpenseId = exp.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${exp.title} (${IndianCurrencyFormatter.format(exp.amountPaise)})",
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountExpr,
                onValueChange = { amountExpr = it },
                label = { Text("Refund Amount") },
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (parsedPaise != null) {
                Text(
                    text = "= ${IndianCurrencyFormatter.format(parsedPaise)}",
                    color = EmeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Received Into", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isPoolSelected = (selectedReceiverId == null)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPoolSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                        .border(1.dp, if (isPoolSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                        .clickable { selectedReceiverId = null }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "🏦 Pool",
                        color = if (isPoolSelected) EmeraldPrimary else TextPrimary,
                        fontSize = 13.sp
                    )
                }

                members.forEach { m ->
                    val isSelected = selectedReceiverId == m.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedReceiverId = m.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👤 ${m.name}",
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Status: Received vs Pending
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("RECEIVED", "PENDING").forEach { st ->
                    val isSelected = refundStatus == st
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) EmeraldPrimary else GlassSurface)
                            .clickable { refundStatus = st }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (st == "RECEIVED") "Received" else "Expected / Pending",
                            color = if (isSelected) DeepSlateBg else TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepSlateBg)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = {
                    val paise = parsedPaise ?: return@Button
                    onSubmit(selectedExpenseId, paise, selectedReceiverId, refundStatus, note)
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    disabledContainerColor = GlassSurface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Save Refund",
                    color = if (isValid) DeepSlateBg else TextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SettlementForm(
    members: List<MemberEntity>,
    paymentMethods: List<PaymentMethodEntity>,
    initialFrom: Long?,
    initialTo: Long?,
    initialAmountPaise: Long?,
    onSubmit: (Long, Long, Long, Long, String?) -> Unit
) {
    var amountExpr by remember {
        mutableStateOf(
            if (initialAmountPaise != null) (initialAmountPaise / 100).toString() else ""
        )
    }
    var fromMemberId by remember {
        mutableStateOf(initialFrom ?: members.firstOrNull()?.id ?: 1L)
    }
    var toMemberId by remember {
        mutableStateOf(initialTo ?: members.getOrNull(1)?.id ?: 2L)
    }
    var selectedMethodId by remember { mutableStateOf(paymentMethods.firstOrNull()?.id ?: 1L) }
    var note by remember { mutableStateOf("") }

    val parsedPaise = remember(amountExpr) { CalculatorParser.parseToPaise(amountExpr) }

    val isValid = parsedPaise != null && parsedPaise > 0L && fromMemberId != toMemberId

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            OutlinedTextField(
                value = amountExpr,
                onValueChange = { amountExpr = it },
                label = { Text("Settlement Amount") },
                prefix = { Text("₹ ", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (parsedPaise != null) {
                Text(
                    text = "= ${IndianCurrencyFormatter.format(parsedPaise)}",
                    color = EmeraldPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Who Pays (Debtor)", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { m ->
                    val isSelected = fromMemberId == m.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { fromMemberId = m.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👤 ${m.name}",
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Who Receives (Creditor)", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { m ->
                    val isSelected = toMemberId == m.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.2f) else GlassSurface)
                            .border(1.dp, if (isSelected) EmeraldPrimary else GlassBorder, RoundedCornerShape(12.dp))
                            .clickable { toMemberId = m.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "👤 ${m.name}",
                            color = if (isSelected) EmeraldPrimary else TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepSlateBg)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = {
                    val paise = parsedPaise ?: return@Button
                    onSubmit(fromMemberId, toMemberId, paise, selectedMethodId, note)
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    disabledContainerColor = GlassSurface
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Record Settlement",
                    color = if (isValid) DeepSlateBg else TextMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
