package com.tripwallet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.tripwallet.app.data.ExpenseEntity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tripwallet.app.ui.dialogs.CreateTripDialog
import com.tripwallet.app.ui.screens.HomeScreen
import com.tripwallet.app.ui.screens.InsightsScreen
import com.tripwallet.app.ui.screens.LedgerScreen
import com.tripwallet.app.ui.screens.MembersScreen
import com.tripwallet.app.ui.screens.MoreScreen
import com.tripwallet.app.ui.sheets.AddEntrySheet
import com.tripwallet.app.ui.theme.CardBackground
import com.tripwallet.app.ui.theme.DeepSlateBg
import com.tripwallet.app.ui.theme.EmeraldPrimary
import com.tripwallet.app.ui.theme.GlassBorder
import com.tripwallet.app.ui.theme.GlassSurface
import com.tripwallet.app.ui.theme.GlassSurfaceElevated
import com.tripwallet.app.ui.theme.TextMuted
import com.tripwallet.app.ui.theme.TextPrimary
import com.tripwallet.app.ui.theme.TextSecondary
import com.tripwallet.app.ui.theme.TripJarTheme
import com.tripwallet.app.ui.viewmodel.TripViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

import androidx.compose.foundation.layout.statusBarsPadding
import com.tripwallet.app.ui.screens.SplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as TripJarApp).container

        setContent {
            val viewModel: TripViewModel = viewModel(
                factory = TripViewModel.provideFactory(appContainer.repository)
            )

            var showSplash by remember { mutableStateOf(true) }

            TripJarTheme {
                if (showSplash) {
                    SplashScreen(onSplashComplete = { showSplash = false })
                } else {
                    TripJarMainApp(viewModel = viewModel)
                }
            }
        }
    }
}

data class NavTabItem(
    val title: String,
    val icon: ImageVector
)

@Composable
fun TripJarMainApp(viewModel: TripViewModel) {
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTabIndex by remember { mutableIntStateOf(0) }
    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetInitialTab by remember { mutableIntStateOf(0) }
    var prefilledSettlement by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var prefilledSettlementAmount by remember { mutableStateOf<Long?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showCreateTripDialog by remember { mutableStateOf(false) }

    val navTabs = listOf(
        NavTabItem("Home", Icons.Default.Home),
        NavTabItem("Ledger", Icons.Default.ReceiptLong),
        NavTabItem("Members", Icons.Default.Group),
        NavTabItem("Insights", Icons.Default.BarChart),
        NavTabItem("More", Icons.Default.MoreHoriz)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = DeepSlateBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    prefilledSettlement = null
                    prefilledSettlementAmount = null
                    addSheetInitialTab = 0
                    showAddSheet = true
                },
                containerColor = EmeraldPrimary,
                contentColor = DeepSlateBg,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Quick Add",
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        bottomBar = {
            // Glassmorphic Bottom Navigation Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .hazeChild(
                        state = hazeState,
                        style = HazeStyle(backgroundColor = DeepSlateBg, tint = null, blurRadius = 20.dp)
                    )
                    .background(GlassSurfaceElevated)
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(GlassBorder.copy(alpha = 0.4f), GlassBorder.copy(alpha = 0.1f))
                        ),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(vertical = 8.dp, horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navTabs.forEachIndexed { index, tab ->
                        val isSelected = currentTabIndex == index
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { currentTabIndex = index }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.title,
                                tint = if (isSelected) EmeraldPrimary else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.title,
                                color = if (isSelected) EmeraldPrimary else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentTabIndex) {
                0 -> HomeScreen(
                    viewModel = viewModel,
                    onOpenAddSheet = { tabIndex ->
                        prefilledSettlement = null
                        prefilledSettlementAmount = null
                        addSheetInitialTab = tabIndex
                        showAddSheet = true
                    },
                    onNavigateToLedger = { currentTabIndex = 1 },
                    onNavigateToMembers = { currentTabIndex = 2 },
                    onCreateNewTrip = { showCreateTripDialog = true }
                )
                1 -> LedgerScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onEditExpense = { exp -> editingExpense = exp }
                )
                2 -> MembersScreen(
                    viewModel = viewModel,
                    onRecordSettlement = { fromId, toId, amountPaise ->
                        prefilledSettlement = fromId to toId
                        prefilledSettlementAmount = amountPaise
                        addSheetInitialTab = 2
                        showAddSheet = true
                    }

                )
                3 -> InsightsScreen(viewModel = viewModel)
                4 -> MoreScreen(viewModel = viewModel)
            }
        }
    }

    // Modal Add Sheet
    if (showAddSheet || editingExpense != null) {
        AddEntrySheet(
            viewModel = viewModel,
            initialTab = addSheetInitialTab,
            editingExpense = editingExpense,
            prefilledSettlement = prefilledSettlement,
            prefilledAmountPaise = prefilledSettlementAmount,
            onDismiss = {
                showAddSheet = false
                editingExpense = null
                prefilledSettlement = null
                prefilledSettlementAmount = null
            }
        )
    }

    // Create Trip Dialog
    if (showCreateTripDialog) {
        CreateTripDialog(
            onDismiss = { showCreateTripDialog = false },
            onCreate = { name, desc, budget, members ->
                viewModel.createTrip(name, desc, budget, members)
                showCreateTripDialog = false
            }
        )
    }
}
