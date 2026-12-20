package com.tripwallet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tripwallet.app.ui.viewmodel.TripHealthStatus
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.ui.components.BalanceBadge
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.BalancePositive
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.CyanAccent
import com.tripwallet.app.ui.theme.DeepNavyBg
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.viewmodel.TripViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: TripViewModel,
    onOpenAddSheet: (tabIndex: Int) -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToMembers: () -> Unit,
    onCreateNewTrip: () -> Unit
) {
    val currentTrip by viewModel.currentTrip.collectAsState()
    val allTrips by viewModel.allTrips.collectAsState()
    val state by viewModel.tripState.collectAsState()
    val members by viewModel.members.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var tripMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Trip?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Are you sure you want to delete \"${currentTrip?.name}\"? All recorded expenses and member data for this trip will be permanently removed.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteCurrentTrip()
                    }
                ) {
                    Text("Delete", color = BalanceNegative, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = CardBackground
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlateBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top App Bar & Trip Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TripJar",
                        color = EmeraldPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { tripMenuExpanded = true }
                    ) {
                        Text(
                            text = currentTrip?.name ?: "No Trip Selected",
                            color = TextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch Trip",
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )

                        val activeTripsList = allTrips.filter { it.status != "COMPLETED" }
                        val completedTripsList = allTrips.filter { it.status == "COMPLETED" }

                        DropdownMenu(
                            expanded = tripMenuExpanded,
                            onDismissRequest = { tripMenuExpanded = false },
                            modifier = Modifier.background(CardBackground)
                        ) {
                            if (activeTripsList.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("ACTIVE TRIPS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    onClick = {}
                                )
                                activeTripsList.forEach { trip ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                trip.name,
                                                color = if (trip.id == currentTrip?.id) EmeraldPrimary else TextPrimary,
                                                fontWeight = if (trip.id == currentTrip?.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            viewModel.selectTrip(trip.id)
                                            tripMenuExpanded = false
                                        }
                                    )
                                }
                            }

                            if (completedTripsList.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("COMPLETED TRIPS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    onClick = {}
                                )
                                completedTripsList.forEach { trip ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "✓ ${trip.name}",
                                                color = if (trip.id == currentTrip?.id) EmeraldPrimary else TextSecondary,
                                                fontWeight = if (trip.id == currentTrip?.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            viewModel.selectTrip(trip.id)
                                            tripMenuExpanded = false
                                        }
                                    )
                                }
                            }

                            DropdownMenuItem(
                                text = { Text("+ Create New Trip", color = EmeraldPrimary, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    tripMenuExpanded = false
                                    onCreateNewTrip()
                                }
                            )

                            if (currentTrip != null) {
                                if (currentTrip?.status != "COMPLETED") {
                                    DropdownMenuItem(
                                        text = { Text("✓ Mark Trip as Completed", color = TextSecondary) },
                                        onClick = {
                                            tripMenuExpanded = false
                                            viewModel.completeCurrentTrip()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("🗑 Delete Current Trip", color = BalanceNegative) },
                                    onClick = {
                                        tripMenuExpanded = false
                                        showDeleteConfirmDialog = true
                                    }
                                )
                            }
                        }
                    }
                }

                // User Profile / Settled status badge
                val isSettled = state?.isAllSettled ?: false
                val badgeColor = if (isSettled) EmeraldPrimary else CyanAccent
                val badgeText = if (isSettled) "All Settled" else "Utkarsh"
                val badgeIcon = if (isSettled) Icons.Default.CheckCircle else Icons.Default.Person
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(badgeColor.copy(alpha = 0.15f))
                        .border(1.dp, badgeColor.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (currentTrip == null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    backgroundColor = GlassSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("👋 Welcome to TripJar!", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Start by creating your first trip to split expenses and track pool funds with friends.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onCreateNewTrip,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = DeepSlateBg, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create First Trip", color = DeepSlateBg, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Hero Glassmorphic Card (Pool Cash & Stats)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = GlassSurfaceElevated,
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    Text(
                        text = "POOL CASH BALANCE",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val poolCash = state?.poolCash ?: 0L
                    val isNegativePool = poolCash < 0L

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = IndianCurrencyFormatter.format(poolCash),
                            color = if (isNegativePool) BalanceNegative else TextPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isNegativePool) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BalanceNegative.copy(alpha = 0.15f))
                                .border(1.dp, BalanceNegative.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = BalanceNegative,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DEFICIT • Pool cash is negative! Need contributions",
                                color = BalanceNegative,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "Total Contributed", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = IndianCurrencyFormatter.format(state?.totalReceived ?: 0L),
                                color = EmeraldPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Total Spent", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = IndianCurrencyFormatter.format(state?.totalSpent ?: 0L),
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text(text = "Members", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "${members.size} people",
                                color = CyanAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Budget Progress Bar if budget set
                    val budget = currentTrip?.budgetPaise
                    if (budget != null && budget > 0L) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val spent = state?.totalSpent ?: 0L
                        val remaining = (budget - spent).coerceAtLeast(0L)
                        val remainingPct = if (budget > 0L) ((remaining * 100.0) / budget).toInt() else 0
                        val progress = (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Remaining: ${IndianCurrencyFormatter.format(remaining)} ($remainingPct% of total budget)",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${IndianCurrencyFormatter.format(spent)} spent",
                                    color = if (progress > 0.9f) BalanceNegative else EmeraldPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (progress > 0.9f) BalanceNegative else EmeraldPrimary,
                                trackColor = GlassSurface
                            )
                        }
                    }
                }
            }
        }

        // Trip Health Card
        item {
            val health = viewModel.getTripHealth()
            val isPoolDeficit = health.label == "Pool Deficit"
            val healthColor = when {
                isPoolDeficit -> BalanceNegative
                health.status == TripHealthStatus.ON_TRACK -> EmeraldPrimary
                health.status == TripHealthStatus.FASTER_THAN_PLANNED -> Color(0xFFF59E0B)
                else -> BalanceNegative
            }

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = GlassSurfaceElevated,
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(healthColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = health.label,
                                color = if (isPoolDeficit) BalanceNegative else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = health.detail,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(healthColor.copy(alpha = 0.15f))
                            .border(1.dp, healthColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when {
                                isPoolDeficit -> "Deficit"
                                health.status == TripHealthStatus.ON_TRACK -> "Healthy"
                                health.status == TripHealthStatus.FASTER_THAN_PLANNED -> "Caution"
                                else -> "Alert"
                            },
                            color = healthColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Add Expense
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenAddSheet(0) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Expense", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Add Contribution
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenAddSheet(1) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(CyanAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pool In", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Settle Up
                GlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { onOpenAddSheet(3) }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF8B5CF6).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Handshake, contentDescription = null, tint = Color(0xFF8B5CF6), modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Settle", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Graphical Spending Analysis Section (Canvas Donut Chart)
        item {
            val activeExpenses = expenses.filter { it.status == "ACTIVE" }
            val totalSpentPaise = state?.totalSpent ?: 0L

            val topCategories = remember(activeExpenses, categories, totalSpentPaise) {
                categories.mapNotNull { cat ->
                    val catTotal = activeExpenses.filter { it.categoryId == cat.id }.sumOf { it.amountPaise }
                    if (catTotal > 0L) {
                        val pct = if (totalSpentPaise > 0L) (catTotal.toFloat() / totalSpentPaise.toFloat()) else 0f
                        Triple(cat, catTotal, pct)
                    } else null
                }.sortedByDescending { it.second }
            }

            val categoryPalette = listOf(
                EmeraldPrimary,
                CyanAccent,
                Color(0xFF8B5CF6),
                Color(0xFFF59E0B),
                Color(0xFFEC4899),
                Color(0xFF3B82F6)
            )

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = GlassSurfaceElevated,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Spending Breakdown",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Category distribution chart",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Text(
                            text = IndianCurrencyFormatter.format(totalSpentPaise),
                            color = EmeraldPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (topCategories.isEmpty() || totalSpentPaise == 0L) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No spending recorded yet to generate chart",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        // Offline Compose Canvas Donut Pie Chart
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Box(
                                modifier = Modifier.size(130.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(120.dp)) {
                                    var currentAngle = -90f
                                    val strokeWidth = 22.dp.toPx()
                                    topCategories.take(5).forEachIndexed { index, (_, _, pct) ->
                                        val sweep = pct * 360f
                                        val color = categoryPalette.getOrElse(index) { EmeraldPrimary }
                                        if (sweep > 0f) {
                                            drawArc(
                                                color = color,
                                                startAngle = currentAngle,
                                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                                useCenter = false,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                            currentAngle += sweep
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${topCategories.size}",
                                        color = TextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "categories",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Category Legend with Percentage and Amount
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            topCategories.take(5).forEachIndexed { index, (cat, amount, pct) ->
                                val color = categoryPalette.getOrElse(index) { EmeraldPrimary }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f, fill = false),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = cat.name,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = IndianCurrencyFormatter.format(amount),
                                            color = TextSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${(pct * 100).toInt()}%",
                                            color = color,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "View Ledger →",
                    color = EmeraldPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onNavigateToLedger() }
                )
            }
        }

        val activeExpenses = expenses.filter { it.status == "ACTIVE" }.take(5)
        if (activeExpenses.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No entries yet", color = TextSecondary, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Tap + Expense to record your first trip cost", color = TextMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(activeExpenses) { expense ->
                val category = categories.find { it.id == expense.categoryId }
                val emoji = category?.emoji ?: "📦"
                val payerName = if (expense.payerMemberId == null) {
                    "Pool"
                } else {
                    members.find { it.id == expense.payerMemberId }?.name ?: "Member"
                }
                val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(expense.at))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 20.sp)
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
                                    text = "Paid by $payerName • $dateStr",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Text(
                            text = IndianCurrencyFormatter.format(expense.amountPaise),
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
