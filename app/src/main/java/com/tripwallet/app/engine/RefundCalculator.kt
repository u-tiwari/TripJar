package com.tripwallet.app.engine

object RefundCalculator {

    /**
     * Calculates the refund shares reversed across participants for a single received refund.
     * Reversal is proportional to each member's original share:
     * refundShare_i = allocate(refundAmount, weights = sharePaise_i)
     */
    fun calculateRefundShares(
        refundAmountPaise: Long,
        originalShares: List<ExpenseShareModel>,
        participants: List<MemberModel>
    ): Map<Long, Long> {
        if (refundAmountPaise == 0L) {
            return originalShares.associate { it.memberId to 0L }
        }

        val shareByMember = originalShares.associateBy { it.memberId }
        val nonZeroParticipants = participants.filter { member ->
            val share = shareByMember[member.id]?.sharePaise ?: 0L
            share > 0L
        }

        if (nonZeroParticipants.isEmpty()) {
            return participants.associate { it.id to 0L }
        }

        val weights = nonZeroParticipants.map { member ->
            (shareByMember[member.id]?.sharePaise ?: 0L).toInt()
        }

        val allocated = ExpenseSplitter.allocateByWeights(
            expenseId = originalShares.firstOrNull()?.expenseId ?: 0L,
            totalPaise = refundAmountPaise,
            participants = nonZeroParticipants,
            weights = weights
        )

        val resultMap = mutableMapOf<Long, Long>()
        for (member in participants) {
            resultMap[member.id] = 0L
        }
        for (share in allocated) {
            resultMap[share.memberId] = share.sharePaise
        }
        return resultMap
    }

    /**
     * Computes the net shares for an expense after deducting all its received refunds.
     */
    fun calculateNetShares(
        originalShares: List<ExpenseShareModel>,
        receivedRefunds: List<RefundModel>,
        participants: List<MemberModel>
    ): Map<Long, Long> {
        val netShares = originalShares.associate { it.memberId to it.sharePaise }.toMutableMap()
        for (refund in receivedRefunds) {
            if (refund.refundStatus != RefundStatus.RECEIVED || refund.status != EntryStatus.ACTIVE) {
                continue
            }
            val refundShares = calculateRefundShares(refund.amountPaise, originalShares, participants)
            for ((memberId, refundPaise) in refundShares) {
                val current = netShares[memberId] ?: 0L
                netShares[memberId] = current - refundPaise
            }
        }
        return netShares
    }
}
