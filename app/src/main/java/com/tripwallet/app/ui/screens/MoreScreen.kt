package com.tripwallet.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.tripwallet.app.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.core.content.FileProvider
import com.tripwallet.app.engine.PdfReportGenerator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.engine.TripCalculationEngine
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.CyanAccent
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.viewmodel.TripViewModel

@Composable
fun MoreScreen(viewModel: TripViewModel) {
    val context = LocalContext.current
    val currentTrip by viewModel.currentTrip.collectAsState()
    val state by viewModel.tripState.collectAsState()
    val members by viewModel.members.collectAsState()
    val expenses by viewModel.expenses.collectAsState()

    val voidedExp by viewModel.voidedExpenses.collectAsState()
    val voidedContrib by viewModel.voidedContributions.collectAsState()
    val voidedRef by viewModel.voidedRefunds.collectAsState()
    val voidedSett by viewModel.voidedSettlements.collectAsState()

    var showTrashDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val totalTrashCount = voidedExp.size + voidedContrib.size + voidedRef.size + voidedSett.size

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val jsonString = context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader().readText()
                }
                if (jsonString != null) {
                    viewModel.importTripJson(jsonString) { success ->
                        val msg = if (success) "Trip restored successfully!" else "Failed to parse trip backup."
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Clear All Data?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This will permanently delete all trips, expenses, members, and transactions, resetting the database completely to a clean slate. Default categories and payment methods will be restored.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        viewModel.clearAllData {
                            Toast.makeText(context, "All data wiped successfully. Fresh database ready!", Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text("Clear Everything", color = BalanceNegative, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "More Options",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Trip Settings & Maintenance",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Trip Info Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = GlassSurfaceElevated,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "ACTIVE TRIP",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentTrip?.name ?: "No Trip",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!currentTrip?.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentTrip?.description ?: "",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total Expenses", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = IndianCurrencyFormatter.format(state?.totalSpent ?: 0L),
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text("Participants", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = "${members.size} members",
                                color = CyanAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column {
                            Text("Pool Balance", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = IndianCurrencyFormatter.format(state?.poolCash ?: 0L),
                                color = EmeraldPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Backup Trip & Share (JSON)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        val json = viewModel.exportTripJson()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, json)
                            type = "application/json"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Trip Backup (JSON)"))
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CyanAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Backup Trip & Share", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Share offline JSON data with friends", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                // Restore Trip from Backup
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { importLauncher.launch("*/*") }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Restore Trip from Backup", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Import a shared JSON backup file", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                // Export Ledger as CSV
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        val csv = viewModel.exportTripCsv()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, csv)
                            type = "text/csv"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Ledger CSV"))
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF8B5CF6).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = Color(0xFF8B5CF6), modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Export Ledger as CSV", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Spreadsheet compatible expenses & shares", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                // Export Report as PDF
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        val trip = currentTrip
                        val currState = state
                        if (trip != null && currState != null) {
                            try {
                                val pdfFile = PdfReportGenerator.generateTripPdf(
                                    context = context,
                                    trip = trip,
                                    state = currState,
                                    members = members,
                                    expenses = expenses,
                                    categories = viewModel.categories.value
                                )
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    pdfFile
                                )
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    type = "application/pdf"
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Trip PDF Report"))
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed to generate PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Export Report as PDF", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Printable A4 summary with member balances", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                // Export Text Summary
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { showExportDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(CyanAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("View Text Summary", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("Copy formatted text report", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Trash Bin
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { showTrashDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(BalanceNegative.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = BalanceNegative, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text("Trash (Soft Deleted)", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("$totalTrashCount items in bin", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Clear / Reset All Data
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    onClick = { showResetConfirmDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BalanceNegative.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = BalanceNegative, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text("Reset All Data", color = BalanceNegative, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Clear all trips, expenses & test data completely", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // About Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.tripjar_logo),
                            contentDescription = "TripJar Logo",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("About TripJar", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TripJar is a 100% offline, privacy-first trip expense manager. No logins, zero ads, no cloud sync.\n\nBuilt with strict Long paise precision ensuring zero floating point rounding errors.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Made With 🤍 by Utkarsh",
                        color = EmeraldPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Version 1.0.0 • Pure Kotlin Engine",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // Trash Dialog
    if (showTrashDialog) {
        AlertDialog(
            onDismissRequest = { showTrashDialog = false },
            containerColor = CardBackground,
            title = { Text("Trash Bin", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (totalTrashCount == 0) {
                        Text("Trash is empty.", color = TextSecondary, modifier = Modifier.padding(16.dp))
                    }
                    voidedExp.forEach { exp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(GlassSurface)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(exp.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(IndianCurrencyFormatter.format(exp.amountPaise), color = TextSecondary, fontSize = 12.sp)
                            }
                            IconButton(onClick = { viewModel.restoreExpense(exp.id) }) {
                                Icon(Icons.Default.Restore, contentDescription = "Restore", tint = EmeraldPrimary)
                            }
                        }
                    }
                    voidedContrib.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(GlassSurface)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Contribution", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(IndianCurrencyFormatter.format(c.amountPaise), color = TextSecondary, fontSize = 12.sp)
                            }
                            IconButton(onClick = { viewModel.restoreContribution(c.id) }) {
                                Icon(Icons.Default.Restore, contentDescription = "Restore", tint = EmeraldPrimary)
                            }
                        }
                    }
                    voidedRef.forEach { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(GlassSurface)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Refund", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(IndianCurrencyFormatter.format(r.amountPaise), color = TextSecondary, fontSize = 12.sp)
                            }
                            IconButton(onClick = { viewModel.restoreRefund(r.id) }) {
                                Icon(Icons.Default.Restore, contentDescription = "Restore", tint = EmeraldPrimary)
                            }
                        }
                    }
                    voidedSett.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(GlassSurface)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Settlement", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(IndianCurrencyFormatter.format(s.amountPaise), color = TextSecondary, fontSize = 12.sp)
                            }
                            IconButton(onClick = { viewModel.restoreSettlement(s.id) }) {
                                Icon(Icons.Default.Restore, contentDescription = "Restore", tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrashDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // Export Dialog
    if (showExportDialog) {
        val summaryText = remember(currentTrip, state, members, expenses) {
            val sb = StringBuilder()
            sb.appendLine("=== TRIP SUMMARY: ${currentTrip?.name} ===")
            sb.appendLine("Pool Cash Balance: ${IndianCurrencyFormatter.format(state?.poolCash ?: 0L)}")
            sb.appendLine("Total Contributed: ${IndianCurrencyFormatter.format(state?.totalReceived ?: 0L)}")
            sb.appendLine("Total Spent: ${IndianCurrencyFormatter.format(state?.totalSpent ?: 0L)}")
            sb.appendLine("\n--- Member Balances ---")
            state?.memberBalances?.forEach { (memberId, netPaise) ->
                val name = members.find { it.id == memberId }?.name ?: "Member"
                sb.appendLine("$name: ${IndianCurrencyFormatter.formatWithSign(netPaise)}")
            }
            sb.appendLine("\n--- Settlements Needed ---")
            val suggestions = viewModel.getSettlementSuggestions()
            suggestions.forEach { sug ->
                val from = members.find { it.id == sug.fromMemberId }?.name ?: "Debtor"
                val to = members.find { it.id == sug.toMemberId }?.name ?: "Creditor"
                sb.appendLine("$from pays $to ${IndianCurrencyFormatter.format(sug.amountPaise)}")
            }
            sb.toString()
        }

        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = CardBackground,
            title = { Text("Trip Summary Export", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = summaryText,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .background(DeepSlateBg)
                            .padding(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("TripJar Summary", summaryText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Summary copied to clipboard!", Toast.LENGTH_SHORT).show()
                        showExportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Copy to Clipboard", color = DeepSlateBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
