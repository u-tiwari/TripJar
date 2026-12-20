package com.tripwallet.app.engine

object ExpenseSplitter {

    /**
     * Splits an expense amount among participants.
     *
     * @param totalPaise The total amount in paise (must be > 0).
     * @param splitMode EQUAL, SHARES, or EXACT.
     * @param participants The list of participating members in their defined sortOrder.
     * @param seq The per-trip running number of the expense (used to rotate remainders in EQUAL).
     * @param weights Optional weights for SHARES mode (memberId -> weight). Defaults to 1 for unlisted.
     * @param exactPaise Optional map of memberId -> exact amount in paise for EXACT mode.
     * @return List of ExpenseShareModel for each participant.
     */
    fun splitExpense(
        expenseId: Long = 0,
        totalPaise: Long,
        splitMode: SplitMode,
        participants: List<MemberModel>,
        seq: Long = 0,
        weights: Map<Long, Int> = emptyMap(),
        exactPaise: Map<Long, Long> = emptyMap()
    ): List<ExpenseShareModel> {
        require(participants.isNotEmpty()) { "At least one participant is required to split an expense." }
        require(totalPaise > 0) { "Total amount must be greater than 0 paise, was $totalPaise." }

        // Sort participants strictly by sortOrder, with id tie-breaker for deterministic behaviour
        val sortedParticipants = participants.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        val n = sortedParticipants.size

        val shares: List<ExpenseShareModel> = when (splitMode) {
            SplitMode.EQUAL -> {
                val base = totalPaise / n
                val rem = (totalPaise % n).toInt()
                val startIndex = if (n > 0) ((seq % n + n) % n).toInt() else 0

                val assignedShares = LongArray(n) { base }
                for (i in 0 until rem) {
                    val targetIndex = (startIndex + i) % n
                    assignedShares[targetIndex] += 1L
                }

                sortedParticipants.mapIndexed { index, member ->
                    ExpenseShareModel(
                        expenseId = expenseId,
                        memberId = member.id,
                        weight = 1,
                        exactPaise = null,
                        sharePaise = assignedShares[index]
                    )
                }
            }

            SplitMode.SHARES -> {
                val memberWeights = sortedParticipants.map { member ->
                    weights[member.id]?.coerceAtLeast(1) ?: 1
                }
                allocateByWeights(expenseId, totalPaise, sortedParticipants, memberWeights)
            }

            SplitMode.EXACT -> {
                val sumExact = sortedParticipants.sumOf { exactPaise[it.id] ?: 0L }
                if (sumExact != totalPaise) {
                    throw IllegalArgumentException(
                        "Exact split sum ($sumExact paise) does not equal total amount ($totalPaise paise)."
                    )
                }
                sortedParticipants.map { member ->
                    val amount = exactPaise[member.id] ?: 0L
                    ExpenseShareModel(
                        expenseId = expenseId,
                        memberId = member.id,
                        weight = 1,
                        exactPaise = amount,
                        sharePaise = amount
                    )
                }
            }
        }

        // Mandatory Invariant: sum of sharePaise must equal totalPaise exactly
        val shareSum = shares.sumOf { it.sharePaise }
        if (shareSum != totalPaise) {
            throw IllegalStateException(
                "Engine Invariant violation: Sum of shares ($shareSum) != expense total ($totalPaise)."
            )
        }

        return shares
    }

    /**
     * Allocates an amount across participants according to integer weights,
     * distributing any leftover paise by largest fractional remainder.
     * Ties go to the earlier member in sortOrder.
     */
    fun allocateByWeights(
        expenseId: Long = 0,
        totalPaise: Long,
        participants: List<MemberModel>,
        weights: List<Int>
    ): List<ExpenseShareModel> {
        val n = participants.size
        require(n == weights.size)
        val sumW = weights.sumOf { it.toLong() }
        require(sumW > 0L) { "Sum of weights must be greater than zero." }

        val baseFloors = LongArray(n)
        val remainders = LongArray(n)

        for (i in 0 until n) {
            val w = weights[i].toLong()
            baseFloors[i] = (totalPaise * w) / sumW
            remainders[i] = (totalPaise * w) % sumW
        }

        val allocatedSoFar = baseFloors.sum()
        val leftoverPaise = (totalPaise - allocatedSoFar).toInt()

        // Order indices by largest fractional remainder descending.
        // Ties preserve original index order (earlier member in sortOrder).
        val indicesSortedByRemainder = (0 until n).sortedWith(
            compareByDescending<Int> { remainders[it] }.thenBy { it }
        )

        for (i in 0 until leftoverPaise) {
            val targetIdx = indicesSortedByRemainder[i]
            baseFloors[targetIdx] += 1L
        }

        return participants.mapIndexed { index, member ->
            ExpenseShareModel(
                expenseId = expenseId,
                memberId = member.id,
                weight = weights[index],
                exactPaise = null,
                sharePaise = baseFloors[index]
            )
        }
    }
}
