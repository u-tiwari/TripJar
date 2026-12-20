package com.tripwallet.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tripwallet.app.data.AppRepository
import com.tripwallet.app.data.CategoryBudgetEntity
import com.tripwallet.app.data.CategoryEntity
import com.tripwallet.app.data.ContributionEntity
import com.tripwallet.app.data.ExpenseEntity
import com.tripwallet.app.data.ExpenseShareEntity
import com.tripwallet.app.data.MemberEntity
import com.tripwallet.app.data.PaymentMethodEntity
import com.tripwallet.app.data.RefundEntity
import com.tripwallet.app.data.AttachmentEntity
import com.tripwallet.app.data.SettlementEntity
import com.tripwallet.app.data.TripEntity
import com.tripwallet.app.engine.ExpenseSplitter
import com.tripwallet.app.engine.MemberModel
import com.tripwallet.app.engine.SettlementSuggestion
import com.tripwallet.app.engine.SplitMode
import com.tripwallet.app.engine.TripCalculationEngine
import com.tripwallet.app.engine.TripState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TripViewModel(private val repository: AppRepository) : ViewModel() {

    val allTrips = repository.getAllTrips().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _currentTripId = MutableStateFlow<Long?>(null)
    val currentTripId: StateFlow<Long?> = _currentTripId.asStateFlow()

    private val _currentTrip = MutableStateFlow<TripEntity?>(null)
    val currentTrip: StateFlow<TripEntity?> = _currentTrip.asStateFlow()

    private val _tripState = MutableStateFlow<TripState?>(null)
    val tripState: StateFlow<TripState?> = _tripState.asStateFlow()

    private val _members = MutableStateFlow<List<MemberEntity>>(emptyList())
    val members: StateFlow<List<MemberEntity>> = _members.asStateFlow()

    private val _expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    val expenses: StateFlow<List<ExpenseEntity>> = _expenses.asStateFlow()

    private val _contributions = MutableStateFlow<List<ContributionEntity>>(emptyList())
    val contributions: StateFlow<List<ContributionEntity>> = _contributions.asStateFlow()

    private val _refunds = MutableStateFlow<List<RefundEntity>>(emptyList())
    val refunds: StateFlow<List<RefundEntity>> = _refunds.asStateFlow()

    private val _settlements = MutableStateFlow<List<SettlementEntity>>(emptyList())
    val settlements: StateFlow<List<SettlementEntity>> = _settlements.asStateFlow()

    private val _shares = MutableStateFlow<List<ExpenseShareEntity>>(emptyList())
    val shares: StateFlow<List<ExpenseShareEntity>> = _shares.asStateFlow()

    val categories = repository.getCategories().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val paymentMethods = repository.getPaymentMethods().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val topSuggestions = repository.getTopMemories().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    // Trash Flows
    val voidedExpenses = repository.getVoidedExpenses().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val voidedContributions = repository.getVoidedContributions().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val voidedRefunds = repository.getVoidedRefunds().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val voidedSettlements = repository.getVoidedSettlements().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    init {
        viewModelScope.launch {
            // Auto-select latest trip or create a sample one if empty
            allTrips.collect { trips ->
                if (trips.isNotEmpty() && _currentTripId.value == null) {
                    selectTrip(trips.first().id)
                }
            }
        }
    }

    private var tripDataJob: Job? = null

    fun selectTrip(tripId: Long) {
        if (_currentTripId.value == tripId && _currentTrip.value != null) return
        _currentTripId.value = tripId
        _currentTrip.value = null
        _members.value = emptyList()
        _expenses.value = emptyList()
        _contributions.value = emptyList()
        _refunds.value = emptyList()
        _settlements.value = emptyList()
        _shares.value = emptyList()
        _tripState.value = null
        refreshCurrentTripData()
    }

    fun refreshCurrentTripData() {
        val tripId = _currentTripId.value ?: return
        tripDataJob?.cancel()
        tripDataJob = viewModelScope.launch {
            _currentTrip.value = repository.getTripSuspend(tripId)
            _members.value = repository.getMembersSuspend(tripId)
            recalculateState()

            launch {
                repository.getExpenses(tripId).collect {
                    _expenses.value = it
                    recalculateState()
                }
            }
            launch {
                repository.getContributions(tripId).collect {
                    _contributions.value = it
                    recalculateState()
                }
            }
            launch {
                repository.getRefunds(tripId).collect {
                    _refunds.value = it
                    recalculateState()
                }
            }
            launch {
                repository.getSettlements(tripId).collect {
                    _settlements.value = it
                    recalculateState()
                }
            }
            launch {
                repository.getMembers(tripId).collect {
                    _members.value = it
                    recalculateState()
                }
            }
            launch {
                _shares.value = repository.getAllActiveSharesForTripSuspend(tripId)
            }
        }
    }

    suspend fun recalculateState() {
        val tripId = _currentTripId.value ?: return
        try {
            _tripState.value = repository.calculateTripState(tripId)
            _shares.value = repository.getAllActiveSharesForTripSuspend(tripId)
        } catch (_: Exception) {
            // State calculation fallback if data in transition
        }
    }

    fun createTrip(name: String, description: String?, budgetPaise: Long?, memberNames: List<String>) {
        viewModelScope.launch {
            val newId = repository.createTrip(
                name = name,
                description = description,
                budgetPaise = budgetPaise,
                initialMemberNames = memberNames
            )
            selectTrip(newId)
        }
    }

    fun deleteCurrentTrip() {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            val all = allTrips.value
            val next = all.firstOrNull { it.id != tripId }
            _currentTripId.value = next?.id
            if (next != null) {
                refreshCurrentTripData()
            } else {
                _currentTrip.value = null
                _tripState.value = null
                _expenses.value = emptyList()
                _contributions.value = emptyList()
                _members.value = emptyList()
                _shares.value = emptyList()
            }
        }
    }

    fun completeCurrentTrip() {
        val trip = _currentTrip.value ?: return
        viewModelScope.launch {
            repository.updateTrip(trip.copy(status = "COMPLETED", updatedAt = System.currentTimeMillis()))
            refreshCurrentTripData()
        }
    }

    fun addMember(name: String, phone: String? = null, upiId: String? = null, photoUri: String? = null) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            repository.addMember(tripId, name, phone, upiId, photoUri)
            refreshCurrentTripData()
        }
    }

    fun addExpense(
        title: String,
        amountPaise: Long,
        categoryId: Long,
        payerMemberId: Long?, // null = Pool
        methodId: Long,
        splitMode: SplitMode,
        participants: List<MemberEntity>,
        weights: Map<Long, Int> = emptyMap(),
        exactPaise: Map<Long, Long> = emptyMap(),
        note: String? = null,
        createdAt: Long = System.currentTimeMillis()
    ) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            val participantModels = participants.map {
                MemberModel(id = it.id, name = it.name, isManager = it.isManager, sortOrder = it.sortOrder)
            }
            val shares = ExpenseSplitter.splitExpense(
                totalPaise = amountPaise,
                splitMode = splitMode,
                participants = participantModels,
                weights = weights,
                exactPaise = exactPaise
            ).map {
                ExpenseShareEntity(
                    expenseId = 0,
                    memberId = it.memberId,
                    weight = it.weight,
                    exactPaise = it.exactPaise,
                    sharePaise = it.sharePaise
                )
            }

            val expenseEntity = ExpenseEntity(
                tripId = tripId,
                title = title.trim(),
                amountPaise = amountPaise,
                categoryId = categoryId,
                payerMemberId = payerMemberId,
                methodId = methodId,
                splitMode = splitMode.name,
                at = createdAt,
                createdAt = createdAt,
                note = note?.trim()?.ifEmpty { null }
            )

            repository.createExpense(expenseEntity, shares)
            recalculateState()
        }
    }

    fun addContribution(memberId: Long, amountPaise: Long, methodId: Long, note: String? = null) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            val contrib = ContributionEntity(
                tripId = tripId,
                memberId = memberId,
                amountPaise = amountPaise,
                methodId = methodId,
                note = note?.trim()?.ifEmpty { null }
            )
            repository.createContribution(contrib)
            recalculateState()
        }
    }

    fun addRefund(expenseId: Long, amountPaise: Long, receivedByMemberId: Long?, refundStatus: String, note: String? = null) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            val refund = RefundEntity(
                tripId = tripId,
                expenseId = expenseId,
                amountPaise = amountPaise,
                receivedByMemberId = receivedByMemberId,
                refundStatus = refundStatus,
                note = note?.trim()?.ifEmpty { null }
            )
            repository.createRefund(refund)
            recalculateState()
        }
    }

    fun addSettlement(fromMemberId: Long, toMemberId: Long, amountPaise: Long, methodId: Long, note: String? = null) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            val settlement = SettlementEntity(
                tripId = tripId,
                fromMemberId = fromMemberId,
                toMemberId = toMemberId,
                amountPaise = amountPaise,
                methodId = methodId,
                note = note?.trim()?.ifEmpty { null }
            )
            repository.createSettlement(settlement)
            recalculateState()
        }
    }

    fun voidExpense(id: Long) = viewModelScope.launch {
        repository.voidExpense(id)
        recalculateState()
    }

    fun restoreExpense(id: Long) = viewModelScope.launch {
        repository.restoreExpense(id)
        recalculateState()
    }

    fun voidContribution(id: Long) = viewModelScope.launch {
        repository.voidContribution(id)
        recalculateState()
    }

    fun restoreContribution(id: Long) = viewModelScope.launch {
        repository.restoreContribution(id)
        recalculateState()
    }

    fun voidRefund(id: Long) = viewModelScope.launch {
        repository.voidRefund(id)
        recalculateState()
    }

    fun restoreRefund(id: Long) = viewModelScope.launch {
        repository.restoreRefund(id)
        recalculateState()
    }

    fun voidSettlement(id: Long) = viewModelScope.launch {
        repository.voidSettlement(id)
        recalculateState()
    }

    fun restoreSettlement(id: Long) = viewModelScope.launch {
        repository.restoreSettlement(id)
        recalculateState()
    }

    fun getSettlementSuggestions(): List<SettlementSuggestion> {
        val state = _tripState.value ?: return emptyList()
        val memberList = _members.value
        if (memberList.isEmpty()) return emptyList()
        val memberModels = memberList.map {
            MemberModel(id = it.id, name = it.name, isManager = it.isManager, sortOrder = it.sortOrder)
        }
        return try {
            TripCalculationEngine.calculateSettlementSuggestions(
                members = memberModels,
                memberBalances = state.memberBalances,
                poolCash = state.poolCash
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun updateExpense(
        expenseId: Long,
        title: String,
        amountPaise: Long,
        categoryId: Long,
        payerMemberId: Long?,
        methodId: Long,
        splitMode: SplitMode,
        participants: List<MemberEntity>,
        weights: Map<Long, Int> = emptyMap(),
        exactPaise: Map<Long, Long> = emptyMap(),
        note: String? = null,
        createdAt: Long? = null
    ) {
        val tripId = _currentTripId.value ?: return
        viewModelScope.launch {
            val participantModels = participants.map {
                MemberModel(id = it.id, name = it.name, isManager = it.isManager, sortOrder = it.sortOrder)
            }
            val shares = ExpenseSplitter.splitExpense(
                totalPaise = amountPaise,
                splitMode = splitMode,
                participants = participantModels,
                weights = weights,
                exactPaise = exactPaise
            ).map {
                ExpenseShareEntity(
                    expenseId = expenseId,
                    memberId = it.memberId,
                    weight = it.weight,
                    exactPaise = it.exactPaise,
                    sharePaise = it.sharePaise
                )
            }

            val existing = repository.getExpenseSuspend(expenseId)
            val expenseEntity = ExpenseEntity(
                id = expenseId,
                seq = existing?.seq ?: 1L,
                tripId = tripId,
                title = title.trim(),
                amountPaise = amountPaise,
                categoryId = categoryId,
                payerMemberId = payerMemberId,
                methodId = methodId,
                splitMode = splitMode.name,
                at = createdAt ?: existing?.at ?: System.currentTimeMillis(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                note = note?.trim()?.ifEmpty { null }
            )

            repository.updateExpense(expenseEntity, shares)
            recalculateState()
        }
    }

    fun addExpenseAttachment(expenseId: Long, filePath: String) {
        viewModelScope.launch {
            repository.addAttachment("EXPENSE", expenseId, filePath)
        }
    }

    fun getAttachments(ownerType: String, ownerId: Long) = repository.getAttachments(ownerType, ownerId)

    fun getMemberExpenseSummary(memberId: Long): MemberExpenseSummary {
        val member = _members.value.find { it.id == memberId }
        val memberName = member?.name ?: "Member"
        val state = _tripState.value
        val netBalance = state?.memberBalances?.get(memberId) ?: 0L

        val paidExpenses = _expenses.value.filter { it.payerMemberId == memberId && it.status == "ACTIVE" }
        val directExpensesPaid = paidExpenses.sumOf { it.amountPaise }

        val memberContribs = _contributions.value.filter { it.memberId == memberId && it.status == "ACTIVE" }
        val poolContributionsPaid = memberContribs.sumOf { it.amountPaise }

        val totalPaid = directExpensesPaid + poolContributionsPaid

        val allActiveExpenses = _expenses.value.filter { it.status == "ACTIVE" }.associateBy { it.id }
        val memberMap = _members.value.associateBy { it.id }
        val memberShares = _shares.value.filter { it.memberId == memberId && it.sharePaise > 0 }

        val involvedShares = memberShares.mapNotNull { share ->
            allActiveExpenses[share.expenseId]?.let { exp ->
                MemberInvolvedShare(
                    expense = exp,
                    memberSharePaise = share.sharePaise,
                    isPayer = (exp.payerMemberId == memberId),
                    payerName = if (exp.payerMemberId == null) "Pool" else memberMap[exp.payerMemberId]?.name ?: "Member"
                )
            }
        }.distinctBy { it.expense.id to it.memberSharePaise }
         .sortedByDescending { it.expense.at }

        val totalShare = state?.memberNetShare?.get(memberId) ?: involvedShares.sumOf { it.memberSharePaise }

        return MemberExpenseSummary(
            memberId = memberId,
            memberName = memberName,
            phone = member?.phone,
            photoUri = member?.photoUri,
            totalPaidPaise = totalPaid,
            directExpensesPaidPaise = directExpensesPaid,
            poolContributionsPaise = poolContributionsPaid,
            totalSharePaise = totalShare,
            netBalancePaise = netBalance,
            expensesPaid = paidExpenses,
            involvedShares = involvedShares
        )
    }

    fun updateMember(
        memberId: Long,
        name: String,
        phone: String? = null,
        upiId: String? = null,
        photoUri: String? = null
    ) {
        val member = _members.value.find { it.id == memberId } ?: return
        viewModelScope.launch {
            repository.updateMember(
                member.copy(
                    name = name.trim(),
                    phone = phone?.trim()?.ifEmpty { null },
                    upiId = upiId?.trim()?.ifEmpty { null },
                    photoUri = photoUri,
                    updatedAt = System.currentTimeMillis()
                )
            )
            refreshCurrentTripData()
        }
    }

    fun getTripHealth(): TripHealth {
        val trip = _currentTrip.value ?: return TripHealth(TripHealthStatus.ON_TRACK, "No Trip", "No active trip")
        val state = _tripState.value ?: return TripHealth(TripHealthStatus.ON_TRACK, "On Track", "Trip is active")
        val budget = trip.budgetPaise
        val spent = state.totalSpent
        val poolCash = state.poolCash

        // Check Pool Deficit first - urgency for negative pool balance
        if (poolCash < 0L) {
            val deficit = -poolCash
            return TripHealth(
                TripHealthStatus.FASTER_THAN_PLANNED,
                "Pool Deficit",
                "Shortfall of ₹${deficit / 100} • Collect contributions"
            )
        }

        if (budget == null || budget <= 0L) {
            return TripHealth(TripHealthStatus.ON_TRACK, "Spending on track", "No budget limit set")
        }

        if (spent > budget) {
            return TripHealth(TripHealthStatus.OVER_BUDGET, "Budget exceeded", "Spent ₹${spent / 100} of ₹${budget / 100}")
        }

        val pct = (spent * 100.0) / budget
        val remainingPaise = budget - spent
        if (pct >= 85.0) {
            return TripHealth(TripHealthStatus.FASTER_THAN_PLANNED, "Approaching budget", "${pct.toInt()}% of budget used • ₹${remainingPaise / 100} left")
        }

        return TripHealth(TripHealthStatus.ON_TRACK, "Spending on track", "${(100 - pct).toInt()}% of total budget remaining (₹${remainingPaise / 100} left)")
    }

    fun getSmartInsights(): List<SmartInsight> {
        val activeExpenses = _expenses.value.filter { it.status == "ACTIVE" }
        if (activeExpenses.isEmpty()) return emptyList()

        val insights = mutableListOf<SmartInsight>()
        val totalSpent = activeExpenses.sumOf { it.amountPaise }

        if (totalSpent > 0L) {
            // Category prominence
            val categoryTotals = activeExpenses.groupBy { it.categoryId }
                .mapValues { (_, exps) -> exps.sumOf { it.amountPaise } }
            val topCatEntry = categoryTotals.maxByOrNull { it.value }
            if (topCatEntry != null) {
                val cat = categories.value.find { it.id == topCatEntry.key }
                val catName = cat?.name ?: "General"
                val catPct = (topCatEntry.value * 100.0 / totalSpent).toInt()
                if (catPct >= 20) {
                    insights.add(
                        SmartInsight(
                            title = "$catName is $catPct% of spending",
                            description = "Largest spending category so far (₹${topCatEntry.value / 100})",
                            iconName = "CATEGORY"
                        )
                    )
                }
            }

            // Peak spending day
            val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
            val dayTotals = activeExpenses.groupBy { dateFormat.format(Date(it.at)) }
                .mapValues { (_, exps) -> exps.sumOf { it.amountPaise } }
            val peakDay = dayTotals.maxByOrNull { it.value }
            if (peakDay != null) {
                insights.add(
                    SmartInsight(
                        title = "${peakDay.key} was highest-spending day",
                        description = "Total ₹${peakDay.value / 100} spent on this day",
                        iconName = "CALENDAR"
                    )
                )
            }

            // Budget pace
            val trip = _currentTrip.value
            val budget = trip?.budgetPaise
            if (budget != null && budget > 0L) {
                val budgetPct = (totalSpent * 100.0 / budget).toInt()
                if (budgetPct >= 80) {
                    insights.add(
                        SmartInsight(
                            title = "Approaching trip budget limit",
                            description = "$budgetPct% used · ₹${(budget - totalSpent).coerceAtLeast(0L) / 100} remaining",
                            iconName = "BUDGET"
                        )
                    )
                } else {
                    insights.add(
                        SmartInsight(
                            title = "Trip spending pace is healthy",
                            description = "$budgetPct% of budget used across ${activeExpenses.size} expenses",
                            iconName = "CHECK"
                        )
                    )
                }
            }
        }

        return insights
    }

    fun exportTripCsv(): String {
        val trip = _currentTrip.value ?: return "No Trip Selected"
        val expenseList = _expenses.value.filter { it.status == "ACTIVE" }
        val catMap = categories.value.associateBy { it.id }
        val memberMap = _members.value.associateBy { it.id }
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        val sb = StringBuilder()
        sb.append("Trip Name:,\"${trip.name.replace("\"", "\"\"")}\"\n")
        sb.append("Date,Seq,Title,Category,Amount (INR),Paid By,Split Mode,Note\n")

        expenseList.forEach { exp ->
            val dateStr = dateFormat.format(Date(exp.at))
            val catName = catMap[exp.categoryId]?.name ?: "General"
            val payerName = exp.payerMemberId?.let { memberMap[it]?.name } ?: "Pool Cash"
            val amountInr = exp.amountPaise / 100.0
            val titleEscaped = exp.title.replace("\"", "\"\"")
            val noteEscaped = (exp.note ?: "").replace("\"", "\"\"")

            sb.append("\"$dateStr\",${exp.seq},\"$titleEscaped\",\"$catName\",$amountInr,\"$payerName\",\"${exp.splitMode}\",\"$noteEscaped\"\n")
        }

        return sb.toString()
    }

    fun exportTripJson(): String {
        val trip = _currentTrip.value ?: return "{}"
        val membersList = _members.value
        val expensesList = _expenses.value.filter { it.status == "ACTIVE" }
        val contributionsList = _contributions.value.filter { it.status == "ACTIVE" }

        val backup = TripBackupPayload(
            trip = trip,
            members = membersList,
            expenses = expensesList,
            contributions = contributionsList
        )
        return Json.encodeToString(backup)
    }

    fun importTripJson(jsonStr: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val payload = Json.decodeFromString<TripBackupPayload>(jsonStr)
                val newTripId = repository.createTrip(
                    name = "${payload.trip.name} (Restored)",
                    description = payload.trip.description,
                    budgetPaise = payload.trip.budgetPaise,
                    initialMemberNames = payload.members.map { it.name }
                )
                val restoredMembers = repository.getMembersSuspend(newTripId)
                val nameToNewId = restoredMembers.associate { it.name to it.id }
                val oldIdToNewId = payload.members.associate { it.id to (nameToNewId[it.name] ?: restoredMembers.first().id) }

                payload.expenses.forEach { exp ->
                    val newPayerId = exp.payerMemberId?.let { oldIdToNewId[it] }
                    val activeParticipants = restoredMembers
                    val shares = activeParticipants.map {
                        ExpenseShareEntity(
                            expenseId = 0,
                            memberId = it.id,
                            weight = 1,
                            sharePaise = exp.amountPaise / activeParticipants.size
                        )
                    }
                    val newExp = exp.copy(
                        id = 0,
                        tripId = newTripId,
                        payerMemberId = newPayerId
                    )
                    repository.createExpense(newExp, shares)
                }

                selectTrip(newTripId)
                onComplete(true)
            } catch (_: Exception) {
                onComplete(false)
            }
        }
    }

    fun clearAllData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAllData()
            _currentTripId.value = null
            _currentTrip.value = null
            _members.value = emptyList()
            _expenses.value = emptyList()
            _contributions.value = emptyList()
            _refunds.value = emptyList()
            _settlements.value = emptyList()
            _shares.value = emptyList()
            _tripState.value = null
            onComplete()
        }
    }

    companion object {
        fun provideFactory(repository: AppRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TripViewModel(repository) as T
                }
            }
    }
}

data class MemberInvolvedShare(
    val expense: ExpenseEntity,
    val memberSharePaise: Long,
    val isPayer: Boolean,
    val payerName: String = "Pool"
)

data class MemberExpenseSummary(
    val memberId: Long,
    val memberName: String,
    val phone: String? = null,
    val photoUri: String? = null,
    val totalPaidPaise: Long,
    val directExpensesPaidPaise: Long,
    val poolContributionsPaise: Long,
    val totalSharePaise: Long,
    val netBalancePaise: Long,
    val expensesPaid: List<ExpenseEntity>,
    val involvedShares: List<MemberInvolvedShare>
)

enum class TripHealthStatus {
    ON_TRACK, FASTER_THAN_PLANNED, OVER_BUDGET
}

data class TripHealth(
    val status: TripHealthStatus,
    val label: String,
    val detail: String
)

data class SmartInsight(
    val title: String,
    val description: String,
    val iconName: String
)

@Serializable
data class TripBackupPayload(
    val trip: TripEntity,
    val members: List<MemberEntity>,
    val expenses: List<ExpenseEntity>,
    val contributions: List<ContributionEntity>
)
