package com.tripwallet.app.engine

enum class EntryStatus {
    ACTIVE,
    VOID
}

enum class SplitMode {
    EQUAL,
    SHARES,
    EXACT
}

enum class RefundStatus {
    PENDING,
    RECEIVED
}

data class MemberModel(
    val id: Long,
    val name: String,
    val isManager: Boolean = false,
    val sortOrder: Int = 0,
    val active: Boolean = true
)

data class ContributionModel(
    val id: Long = 0,
    val tripId: Long,
    val memberId: Long,
    val amountPaise: Long,
    val methodId: Long,
    val at: Long = 0,
    val status: EntryStatus = EntryStatus.ACTIVE
)

data class ExpenseModel(
    val id: Long = 0,
    val seq: Long = 0,
    val tripId: Long,
    val title: String = "",
    val amountPaise: Long,
    val categoryId: Long = 0,
    val payerMemberId: Long? = null, // null means POOL
    val methodId: Long = 0,
    val at: Long = 0,
    val splitMode: SplitMode = SplitMode.EQUAL,
    val needsDetails: Boolean = false,
    val status: EntryStatus = EntryStatus.ACTIVE
)

data class ExpenseShareModel(
    val id: Long = 0,
    val expenseId: Long,
    val memberId: Long,
    val weight: Int = 1,
    val exactPaise: Long? = null,
    val sharePaise: Long
)

data class RefundModel(
    val id: Long = 0,
    val tripId: Long,
    val expenseId: Long,
    val amountPaise: Long,
    val receivedByMemberId: Long? = null, // null means POOL
    val refundStatus: RefundStatus = RefundStatus.RECEIVED,
    val receivedAt: Long? = null,
    val status: EntryStatus = EntryStatus.ACTIVE
)

data class SettlementModel(
    val id: Long = 0,
    val tripId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountPaise: Long,
    val methodId: Long = 0,
    val at: Long = 0,
    val status: EntryStatus = EntryStatus.ACTIVE
)

const val POOL_MEMBER_ID = 0L

data class SettlementSuggestion(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountPaise: Long
)

data class TripState(
    val poolCash: Long,
    val memberBalances: Map<Long, Long>,
    val totalReceived: Long,
    val totalSpent: Long,
    val poolSpent: Long,
    val walletByMethod: Map<Long, Long>,
    val categorySpent: Map<Long, Long>,
    val memberPutIn: Map<Long, Long>,
    val memberNetShare: Map<Long, Long>,
    val memberPaidFromPocket: Map<Long, Long>,
    val isAllBalanced: Boolean,
    val isAllSettled: Boolean,
    val invariantDifference: Long
)

