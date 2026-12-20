package com.tripwallet.app.engine

object TripCalculationEngine {

    /**
     * Calculates the derived state for a trip given its active entries.
     */
    fun calculateTripState(
        members: List<MemberModel>,
        contributions: List<ContributionModel>,
        expenses: List<ExpenseModel>,
        shares: List<ExpenseShareModel>,
        refunds: List<RefundModel>,
        settlements: List<SettlementModel>
    ): TripState {
        // Filter only ACTIVE entries
        val activeContributions = contributions.filter { it.status == EntryStatus.ACTIVE }
        val activeExpenses = expenses.filter { it.status == EntryStatus.ACTIVE }
        val activeSettlements = settlements.filter { it.status == EntryStatus.ACTIVE }

        // An active refund is only counted if its parent expense is also active
        val activeExpenseIds = activeExpenses.map { it.id }.toSet()
        val activeReceivedRefunds = refunds.filter {
            it.status == EntryStatus.ACTIVE &&
                    it.refundStatus == RefundStatus.RECEIVED &&
                    it.expenseId in activeExpenseIds
        }

        // Map refunds and shares by expenseId
        val refundsByExpense = activeReceivedRefunds.groupBy { it.expenseId }
        val sharesByExpense = shares.groupBy { it.expenseId }

        // Validate refund amounts do not exceed expense amount
        for (expense in activeExpenses) {
            val totalRefunded = refundsByExpense[expense.id]?.sumOf { it.amountPaise } ?: 0L
            if (totalRefunded > expense.amountPaise) {
                throw IllegalStateException(
                    "Refund total ($totalRefunded paise) exceeds expense ${expense.id} amount (${expense.amountPaise} paise)."
                )
            }
        }

        // 1. PoolCash calculation:
        // PoolCash = sum(Contributions) - sum(Expenses where payerMemberId is null) + sum(received Refunds where receivedByMemberId is null)
        val totalContributions = activeContributions.sumOf { it.amountPaise }
        val poolPaidExpenseSum = activeExpenses.filter { it.payerMemberId == null }.sumOf { it.amountPaise }
        val poolReceivedRefundSum = activeReceivedRefunds.filter { it.receivedByMemberId == null }.sumOf { it.amountPaise }
        val poolCash = totalContributions - poolPaidExpenseSum + poolReceivedRefundSum

        // 2. Member net shares:
        // Calculate net share per member per expense after deducting received refunds
        val memberNetShareTotals = mutableMapOf<Long, Long>()
        val memberPocketExpenses = mutableMapOf<Long, Long>()
        val memberPutIn = mutableMapOf<Long, Long>()

        for (member in members) {
            memberNetShareTotals[member.id] = 0L
            memberPocketExpenses[member.id] = 0L
            memberPutIn[member.id] = 0L
        }

        for (contrib in activeContributions) {
            memberPutIn[contrib.memberId] = (memberPutIn[contrib.memberId] ?: 0L) + contrib.amountPaise
        }

        for (expense in activeExpenses) {
            if (expense.payerMemberId != null) {
                val current = memberPocketExpenses[expense.payerMemberId] ?: 0L
                memberPocketExpenses[expense.payerMemberId] = current + expense.amountPaise
            }

            val expenseShares = sharesByExpense[expense.id] ?: emptyList()
            val expenseRefunds = refundsByExpense[expense.id] ?: emptyList()

            val netShares = RefundCalculator.calculateNetShares(
                originalShares = expenseShares,
                receivedRefunds = expenseRefunds,
                participants = members
            )

            for ((memberId, netPaise) in netShares) {
                val current = memberNetShareTotals[memberId] ?: 0L
                memberNetShareTotals[memberId] = current + netPaise
            }
        }

        // Member held refunds
        val memberHeldRefunds = mutableMapOf<Long, Long>()
        for (member in members) {
            memberHeldRefunds[member.id] = 0L
        }
        for (refund in activeReceivedRefunds) {
            if (refund.receivedByMemberId != null) {
                val current = memberHeldRefunds[refund.receivedByMemberId] ?: 0L
                memberHeldRefunds[refund.receivedByMemberId] = current + refund.amountPaise
            }
        }

        // Settlements
        val settlementsPaidByMember = mutableMapOf<Long, Long>()
        val settlementsReceivedByMember = mutableMapOf<Long, Long>()
        for (member in members) {
            settlementsPaidByMember[member.id] = 0L
            settlementsReceivedByMember[member.id] = 0L
        }
        for (settlement in activeSettlements) {
            settlementsPaidByMember[settlement.fromMemberId] =
                (settlementsPaidByMember[settlement.fromMemberId] ?: 0L) + settlement.amountPaise
            settlementsReceivedByMember[settlement.toMemberId] =
                (settlementsReceivedByMember[settlement.toMemberId] ?: 0L) + settlement.amountPaise
        }

        // Member balance:
        // sum(Contributions) + sum(Pocket Expenses) - sum(Net Shares) - sum(Held Refunds) + sum(Settlements Paid) - sum(Settlements Received)
        val memberBalances = mutableMapOf<Long, Long>()
        for (member in members) {
            val id = member.id
            val putIn = memberPutIn[id] ?: 0L
            val pocket = memberPocketExpenses[id] ?: 0L
            val netShare = memberNetShareTotals[id] ?: 0L
            val heldRefund = memberHeldRefunds[id] ?: 0L
            val settPaid = settlementsPaidByMember[id] ?: 0L
            val settRecv = settlementsReceivedByMember[id] ?: 0L

            val balance = putIn + pocket - netShare - heldRefund + settPaid - settRecv
            memberBalances[id] = balance
        }

        // Invariant check: Sum of all member balances must equal PoolCash exactly
        val sumMemberBalances = memberBalances.values.sum()
        val invariantDiff = sumMemberBalances - poolCash
        val isAllBalanced = (invariantDiff == 0L)
        val isAllSettled = memberBalances.values.all { it == 0L } && (poolCash == 0L)

        // TotalReceived = sum(Contributions)
        val totalReceived = totalContributions

        // TotalSpent = sum(net Expense amounts, all payers)
        // PoolSpent = sum(net amounts of pool-paid expenses)
        var totalSpent = 0L
        var poolSpent = 0L
        val categorySpent = mutableMapOf<Long, Long>()

        val expenseById = activeExpenses.associateBy { it.id }
        for (expense in activeExpenses) {
            val expenseRefundSum = refundsByExpense[expense.id]?.sumOf { it.amountPaise } ?: 0L
            val netExpenseAmount = expense.amountPaise - expenseRefundSum
            totalSpent += netExpenseAmount
            if (expense.payerMemberId == null) {
                poolSpent += netExpenseAmount
            }
            val currCategory = categorySpent[expense.categoryId] ?: 0L
            categorySpent[expense.categoryId] = currCategory + netExpenseAmount
        }

        // Wallet by method:
        // For each method: contributions with method - pool-paid expenses with method + pool-received refunds
        val allMethodIds = (activeContributions.map { it.methodId } +
                activeExpenses.filter { it.payerMemberId == null }.map { it.methodId }).toSet()

        val walletByMethod = mutableMapOf<Long, Long>()
        for (methodId in allMethodIds) {
            val contribMethod = activeContributions.filter { it.methodId == methodId }.sumOf { it.amountPaise }
            val expenseMethod = activeExpenses.filter { it.payerMemberId == null && it.methodId == methodId }
                .sumOf { it.amountPaise }
            val refundMethod = activeReceivedRefunds.filter { refund ->
                refund.receivedByMemberId == null && (expenseById[refund.expenseId]?.methodId == methodId)
            }.sumOf { it.amountPaise }

            walletByMethod[methodId] = contribMethod - expenseMethod + refundMethod
        }

        return TripState(
            poolCash = poolCash,
            memberBalances = memberBalances,
            totalReceived = totalReceived,
            totalSpent = totalSpent,
            poolSpent = poolSpent,
            walletByMethod = walletByMethod,
            categorySpent = categorySpent,
            memberPutIn = memberPutIn,
            memberNetShare = memberNetShareTotals,
            memberPaidFromPocket = memberPocketExpenses,
            isAllBalanced = isAllBalanced,
            isAllSettled = isAllSettled,
            invariantDifference = invariantDiff
        )
    }

    /**
     * Computes optimal settlement suggestions (minimum transfers, at most n-1)
     * using the greedy debtor-creditor algorithm.
     * Positive balance = Creditor (receivable).
     * Negative balance = Debtor (payable).
     * Pool cash > 0 = Pool holds unspent group cash to be paid back to creditors.
     * Pool cash < 0 = Pool deficit to be replenished by debtors.
     */
    fun calculateSettlementSuggestions(
        members: List<MemberModel>,
        memberBalances: Map<Long, Long>,
        poolCash: Long,
        poolHolderMemberId: Long = 0L
    ): List<SettlementSuggestion> {
        val activeMembers = members.filter { it.active || (memberBalances[it.id] ?: 0L) != 0L }
        if (activeMembers.isEmpty()) return emptyList()

        class ParticipantNet(val memberId: Long, var amount: Long)

        val debtors = mutableListOf<ParticipantNet>()
        val creditors = mutableListOf<ParticipantNet>()

        // 1. Member balances: positive = creditor (receivable), negative = debtor (payable)
        for (member in activeMembers) {
            val balance = memberBalances[member.id] ?: 0L
            if (balance > 0L) {
                creditors.add(ParticipantNet(member.id, balance))
            } else if (balance < 0L) {
                debtors.add(ParticipantNet(member.id, -balance))
            }
        }

        // 2. Pool Cash:
        // If poolCash > 0, the pool holds unspent funds belonging to creditors (pool is a debtor of poolCash).
        // If poolCash < 0, the pool is in deficit (pool is a creditor of -poolCash).
        if (poolCash > 0L) {
            debtors.add(ParticipantNet(POOL_MEMBER_ID, poolCash))
        } else if (poolCash < 0L) {
            creditors.add(ParticipantNet(POOL_MEMBER_ID, -poolCash))
        }

        val totalDebt = debtors.sumOf { it.amount }
        val totalCredit = creditors.sumOf { it.amount }

        // Balance any discrepancy gracefully
        if (totalDebt != totalCredit) {
            val diff = totalCredit - totalDebt
            if (diff > 0L) {
                debtors.add(ParticipantNet(POOL_MEMBER_ID, diff))
            } else if (diff < 0L) {
                creditors.add(ParticipantNet(POOL_MEMBER_ID, -diff))
            }
        }

        val suggestions = mutableListOf<SettlementSuggestion>()

        // Greedy matching: largest debtor pays largest creditor
        var debtorIdx = 0
        var creditorIdx = 0

        while (debtorIdx < debtors.size && creditorIdx < creditors.size) {
            debtors.subList(debtorIdx, debtors.size).sortByDescending { it.amount }
            creditors.subList(creditorIdx, creditors.size).sortByDescending { it.amount }

            val d = debtors[debtorIdx]
            val c = creditors[creditorIdx]

            val transfer = minOf(d.amount, c.amount)
            if (transfer > 0L) {
                suggestions.add(
                    SettlementSuggestion(
                        fromMemberId = d.memberId,
                        toMemberId = c.memberId,
                        amountPaise = transfer
                    )
                )
                d.amount -= transfer
                c.amount -= transfer
            }

            if (d.amount == 0L) debtorIdx++
            if (c.amount == 0L) creditorIdx++
        }

        return suggestions
    }
}

