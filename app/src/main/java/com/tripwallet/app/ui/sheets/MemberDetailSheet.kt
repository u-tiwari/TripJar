package com.tripwallet.app.ui.sheets

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import com.tripwallet.app.ui.dialogs.EditMemberDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.data.MemberEntity
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.ui.components.BalanceBadge
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.screens.MemberAvatar
import com.tripwallet.app.ui.theme.BalanceNegative
import com.tripwallet.app.ui.theme.CardBackground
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: MemberEntity,
    viewModel: TripViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val currentTrip by viewModel.currentTrip.collectAsState()
    val allMembers by viewModel.members.collectAsState()
    val currentMember = allMembers.find { it.id == member.id } ?: member
    var showEditDialog by remember { mutableStateOf(false) }

    val categories by viewModel.categories.collectAsState()
    val categoryMap = categories.associateBy { it.id }

    val summary = viewModel.getMemberExpenseSummary(currentMember.id)
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    val tripName = currentTrip?.name ?: "Trip"
    val standing = if (summary.netBalancePaise > 0) "+${IndianCurrencyFormatter.format(summary.netBalancePaise)} (To Receive)"
    else if (summary.netBalancePaise < 0) "-${IndianCurrencyFormatter.format(-summary.netBalancePaise)} (Owes)"
    else "Settled Up (₹0)"

    val paidItemsSummary = if (summary.expensesPaid.isEmpty()) "• None recorded"
    else summary.expensesPaid.joinToString("\n") { "• ${it.title}: ${IndianCurrencyFormatter.format(it.amountPaise)}" }

    val involvedItemsSummary = if (summary.involvedShares.isEmpty()) "• None recorded"
    else summary.involvedShares.joinToString("\n") {
        "• ${it.expense.title}: Share ${IndianCurrencyFormatter.format(it.memberSharePaise)} (Total: ${IndianCurrencyFormatter.format(it.expense.amountPaise)}, Paid by ${it.payerName})"
    }

    val fullStatementText = """
        📊 TripJar Expense Statement: ${currentMember.name}
        📍 Trip: $tripName
        
        💰 Total Paid by ${member.name}: ${IndianCurrencyFormatter.format(summary.totalPaidPaise)}
        🍽️ Total Share Incurred: ${IndianCurrencyFormatter.format(summary.totalSharePaise)}
        ⚖️ Net Standing: $standing
        
        💸 Expenses Paid:
        $paidItemsSummary
        
        📌 Expenses Shared:
        $involvedItemsSummary
        
        Tracked with TripJar 🤍
    """.trimIndent()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepSlateBg,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        ) {
            // Header with quick share actions and close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Member Statement",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val phone = currentMember.phone?.replace(Regex("[^0-9]"), "") ?: ""
                            val uri = if (phone.isNotBlank()) {
                                val formattedPhone = if (phone.length == 10) "91$phone" else phone
                                Uri.parse("https://api.whatsapp.com/send?phone=$formattedPhone&text=${Uri.encode(fullStatementText)}")
                            } else {
                                Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(fullStatementText)}")
                            }
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            try {
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, fullStatementText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share statement"))
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "WhatsApp",
                            tint = Color(0xFF25D366),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!currentMember.phone.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                val smsUri = Uri.parse("smsto:${currentMember.phone}")
                                val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                                    putExtra("sms_body", fullStatementText)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not launch SMS app", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Message,
                                contentDescription = "SMS",
                                tint = Color(0xFF3B82F6),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, fullStatementText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share ${currentMember.name}'s Statement"))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Profile",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextSecondary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Profile Avatar & Identity Card
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = GlassSurfaceElevated,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MemberAvatar(
                                name = currentMember.name,
                                photoUri = currentMember.photoUri,
                                size = 72.dp
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = currentMember.name,
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (currentMember.isManager) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldPrimary.copy(alpha = 0.2f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Trip Manager", color = EmeraldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                            }

                            if (!currentMember.phone.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "📱 ${currentMember.phone}",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }

                            if (!currentMember.upiId.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "UPI: ${currentMember.upiId}",
                                    color = EmeraldPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Edit Profile",
                                    color = EmeraldPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Balance & Summary Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Total Paid", color = TextSecondary, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = IndianCurrencyFormatter.format(summary.totalPaidPaise),
                                    color = EmeraldPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        GlassCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Net Share", color = TextSecondary, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = IndianCurrencyFormatter.format(summary.totalSharePaise),
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Net Position Card
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Net Standing", color = TextSecondary, fontSize = 13.sp)
                                Text(
                                    text = if (summary.netBalancePaise > 0) "To Receive"
                                    else if (summary.netBalancePaise < 0) "Owes to Group"
                                    else "All Settled Up",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            BalanceBadge(amountPaise = summary.netBalancePaise)
                        }
                    }
                }

                // Settle UPI Button if member has UPI and net balance > 0 (owed) or < 0
                if (!member.upiId.isNullOrBlank() && summary.netBalancePaise != 0L) {
                    item {
                        val amountToPay = if (summary.netBalancePaise > 0) summary.netBalancePaise else -summary.netBalancePaise
                        Button(
                            onClick = {
                                val uri = Uri.parse(
                                    "upi://pay?pa=${member.upiId}&pn=${Uri.encode(member.name)}&am=${amountToPay / 100.0}&cu=INR"
                                )
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No UPI app found on device", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Pay ${IndianCurrencyFormatter.format(amountToPay)} via UPI",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Expenses Paid List
                item {
                    Text(
                        text = "Expenses Paid by ${member.name} (${summary.expensesPaid.size})",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (summary.expensesPaid.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No expenses directly paid yet", color = TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    itemsIndexed(summary.expensesPaid, key = { index, exp -> "paid_${exp.id}_$index" }) { _, exp ->
                        val cat = categoryMap[exp.categoryId]
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = cat?.emoji ?: "💸",
                                        fontSize = 20.sp,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                    Column {
                                        Text(
                                            text = exp.title,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = dateFormat.format(Date(exp.at)),
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Text(
                                    text = IndianCurrencyFormatter.format(exp.amountPaise),
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                // Expenses Shared / Incurred by Member
                item {
                    Text(
                        text = "Expenses Shared / Incurred by ${member.name} (${summary.involvedShares.size})",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (summary.involvedShares.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No split expenses incurred yet", color = TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    itemsIndexed(summary.involvedShares, key = { index, detail -> "share_${detail.expense.id}_${detail.memberSharePaise}_$index" }) { _, detail ->
                        val cat = categoryMap[detail.expense.categoryId]
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = cat?.emoji ?: "🍽️",
                                        fontSize = 20.sp,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                    Column {
                                        Text(
                                            text = detail.expense.title,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Paid by ${detail.payerName} • Total ${IndianCurrencyFormatter.format(detail.expense.amountPaise)}",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = dateFormat.format(Date(detail.expense.at)),
                                            color = TextMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = IndianCurrencyFormatter.format(detail.memberSharePaise),
                                        color = Color(0xFFF59E0B),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = "their share",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditMemberDialog(
            member = currentMember,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, upi, photoUri ->
                viewModel.updateMember(currentMember.id, name, phone, upi, photoUri)
                showEditDialog = false
            }
        )
    }
}

