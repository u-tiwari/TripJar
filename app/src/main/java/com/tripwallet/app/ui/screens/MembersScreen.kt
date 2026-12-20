package com.tripwallet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.tripwallet.app.data.MemberEntity
import com.tripwallet.app.ui.sheets.MemberDetailSheet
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.tripwallet.app.ui.dialogs.EditMemberDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tripwallet.app.engine.IndianCurrencyFormatter
import com.tripwallet.app.engine.TripCalculationEngine
import com.tripwallet.app.ui.components.BalanceBadge
import com.tripwallet.app.ui.components.GlassCard
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import java.io.File
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.viewmodel.TripViewModel

private fun copyUriToInternalStorage(context: Context, sourceUri: Uri): String? {
    return try {
        val fileName = "avatar_${System.currentTimeMillis()}.jpg"
        val destFile = File(context.filesDir, fileName)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        destFile.absolutePath
    } catch (e: Exception) {
        null
    }
}

@Composable
fun MemberAvatar(
    name: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp
) {
    if (!photoUri.isNullOrBlank()) {
        AsyncImage(
            model = File(photoUri).takeIf { it.exists() } ?: photoUri,
            contentDescription = name,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, GlassBorder, CircleShape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(GlassSurface)
                .border(1.dp, GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = EmeraldPrimary,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MembersScreen(
    viewModel: TripViewModel,
    onRecordSettlement: (fromMemberId: Long, toMemberId: Long, amountPaise: Long) -> Unit
) {
    val context = LocalContext.current
    val members by viewModel.members.collectAsState()
    val state by viewModel.tripState.collectAsState()

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var selectedMemberForDetail by remember { mutableStateOf<MemberEntity?>(null) }
    var memberToEdit by remember { mutableStateOf<MemberEntity?>(null) }

    val suggestions = remember(state, members) {
        viewModel.getSettlementSuggestions()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlateBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Members & Balances",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${members.size} trip participants",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = { showAddMemberDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = DeepSlateBg, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = DeepSlateBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Settlement Suggestions Section
        item {
            Text(
                text = "Settlement Suggestions",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (suggestions.isEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("All settled up!", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("No member has pending debts.", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    suggestions.forEach { sug ->
                        val isPoolPayout = (sug.fromMemberId == 0L)
                        val fromName = if (isPoolPayout) "Pool Cash" else members.find { it.id == sug.fromMemberId }?.name ?: "Member"
                        val toName = members.find { it.id == sug.toMemberId }?.name ?: "Member"

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = GlassSurfaceElevated,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isPoolPayout) EmeraldPrimary.copy(alpha = 0.2f)
                                                else Color(0xFF8B5CF6).copy(alpha = 0.2f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isPoolPayout) Icons.Default.AccountBalance else Icons.Default.Handshake,
                                            contentDescription = null,
                                            tint = if (isPoolPayout) EmeraldPrimary else Color(0xFF8B5CF6),
                                            modifier = Modifier.size(18.dp)
                                        )

                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = fromName,
                                                color = if (isPoolPayout) EmeraldPrimary else TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Icon(
                                                Icons.Default.ArrowForward,
                                                contentDescription = null,
                                                tint = TextMuted,
                                                modifier = Modifier.size(12.dp).padding(horizontal = 2.dp)
                                            )
                                            Text(toName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        }
                                        Text(
                                            text = IndianCurrencyFormatter.format(sug.amountPaise),
                                            color = if (isPoolPayout) EmeraldPrimary else Color(0xFF8B5CF6),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val toMember = members.find { it.id == sug.toMemberId }
                                    if (!toMember?.upiId.isNullOrBlank()) {
                                        Button(
                                            onClick = {
                                                val uri = Uri.parse(
                                                    "upi://pay?pa=${toMember!!.upiId}&pn=${Uri.encode(toMember.name)}&am=${sug.amountPaise / 100.0}&cu=INR"
                                                )
                                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                                try {
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    // Fallback to record
                                                    onRecordSettlement(sug.fromMemberId, sug.toMemberId, sug.amountPaise)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6).copy(alpha = 0.25f)),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Pay UPI", color = Color(0xFFDDD6FE), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    Button(
                                        onClick = { onRecordSettlement(sug.fromMemberId, sug.toMemberId, sug.amountPaise) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GlassSurface),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Record", color = EmeraldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Member Breakdown Section
        item {
            Text(
                text = "Individual Net Balances",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(members, key = { it.id }) { member ->
            val netPaise = state?.memberBalances?.get(member.id) ?: 0L
            val putInPaise = state?.memberPutIn?.get(member.id) ?: 0L
            val sharePaise = state?.memberNetShare?.get(member.id) ?: 0L

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMemberForDetail = member },
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MemberAvatar(
                            name = member.name,
                            photoUri = member.photoUri,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = member.name,
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (member.isManager) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EmeraldPrimary.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Manager", color = EmeraldPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = "Put in: ${IndianCurrencyFormatter.format(putInPaise)} • Share: ${IndianCurrencyFormatter.format(sharePaise)}",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BalanceBadge(amountPaise = netPaise)
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { memberToEdit = member },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Member",
                                tint = TextSecondary.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Add Member Dialog with Photo Picker
    if (showAddMemberDialog) {
        var memberName by remember { mutableStateOf("") }
        var memberPhone by remember { mutableStateOf("") }
        var memberUpi by remember { mutableStateOf("") }
        var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                selectedPhotoUri = uri
            }
        }

        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            containerColor = CardBackground,
            title = { Text("Add Trip Member", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Profile Photo (DP) Picker
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(GlassSurface)
                            .border(1.5.dp, EmeraldPrimary.copy(alpha = 0.5f), CircleShape)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedPhotoUri != null) {
                            AsyncImage(
                                model = selectedPhotoUri,
                                contentDescription = "Member Photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(24.dp))
                                Text("Add DP", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = memberPhone,
                        onValueChange = { memberPhone = it },
                        label = { Text("Phone Number") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = memberUpi,
                        onValueChange = { memberUpi = it },
                        label = { Text("UPI ID (optional)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (memberName.isNotBlank()) {
                            val savedPhotoPath = selectedPhotoUri?.let { copyUriToInternalStorage(context, it) }
                            viewModel.addMember(
                                memberName.trim(),
                                memberPhone.trim().ifEmpty { null },
                                memberUpi.trim().ifEmpty { null },
                                savedPhotoPath
                            )
                            showAddMemberDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    enabled = memberName.isNotBlank()
                ) {
                    Text("Add Member", color = DeepSlateBg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    selectedMemberForDetail?.let { member ->
        MemberDetailSheet(
            member = member,
            viewModel = viewModel,
            onDismiss = { selectedMemberForDetail = null }
        )
    }

    memberToEdit?.let { m ->
        EditMemberDialog(
            member = m,
            onDismiss = { memberToEdit = null },
            onSave = { name, phone, upi, photoUri ->
                viewModel.updateMember(m.id, name, phone, upi, photoUri)
                memberToEdit = null
            }
        )
    }
}
