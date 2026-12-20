package com.tripwallet.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.math.BigDecimal
import kotlin.random.Random

class EngineTests {

    private val memberU = MemberModel(id = 1L, name = "U", isManager = true, sortOrder = 0)
    private val memberS = MemberModel(id = 2L, name = "S", isManager = false, sortOrder = 1)
    private val memberA = MemberModel(id = 3L, name = "A", isManager = false, sortOrder = 2)
    private val memberD = MemberModel(id = 4L, name = "D", isManager = false, sortOrder = 3)
    private val baseMembers = listOf(memberU, memberS, memberA, memberD)

    @Test
    fun testT1_BaseExample() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L),
            ContributionModel(id = 4L, tripId = tripId, memberId = 4L, amountPaise = 0L, methodId = 1L)
        )

        val busExpense = ExpenseModel(
            id = 10L, seq = 1L, tripId = tripId, title = "Bus",
            amountPaise = 360000L, payerMemberId = null, splitMode = SplitMode.EQUAL
        )
        val busShares = ExpenseSplitter.splitExpense(
            expenseId = 10L, totalPaise = 360000L, splitMode = SplitMode.EQUAL,
            participants = baseMembers, seq = 1L
        )

        val hotelExpense = ExpenseModel(
            id = 11L, seq = 2L, tripId = tripId, title = "Hotel",
            amountPaise = 600000L, payerMemberId = null, splitMode = SplitMode.EQUAL
        )
        val hotelShares = ExpenseSplitter.splitExpense(
            expenseId = 11L, totalPaise = 600000L, splitMode = SplitMode.EQUAL,
            participants = baseMembers, seq = 2L
        )

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense),
            shares = busShares + hotelShares,
            refunds = emptyList(),
            settlements = emptyList()
        )

        assertEquals("PoolCash must be 140000 paise (1400)", 140000L, state.poolCash)
        assertEquals("U balance must be -40000 (-400)", -40000L, state.memberBalances[1L])
        assertEquals("S balance must be +160000 (+1600)", 160000L, state.memberBalances[2L])
        assertEquals("A balance must be +260000 (+2600)", 260000L, state.memberBalances[3L])
        assertEquals("D balance must be -240000 (-2400)", -240000L, state.memberBalances[4L])

        val sumBalances = state.memberBalances.values.sum()
        assertEquals(state.poolCash, sumBalances)
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT2_Breakfast_PoolPays_UDoesNotEat() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L)
        )
        val busExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Bus", amountPaise = 360000L, payerMemberId = null)
        val busShares = ExpenseSplitter.splitExpense(10L, 360000L, SplitMode.EQUAL, baseMembers, seq = 1L)
        val hotelExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Hotel", amountPaise = 600000L, payerMemberId = null)
        val hotelShares = ExpenseSplitter.splitExpense(11L, 600000L, SplitMode.EQUAL, baseMembers, seq = 2L)

        // Breakfast 60000 paid by Pool, split equally among S, A, D (20000 each)
        val sadMembers = listOf(memberS, memberA, memberD)
        val breakfastExpense = ExpenseModel(id = 12L, seq = 3L, tripId = tripId, title = "Breakfast", amountPaise = 60000L, payerMemberId = null)
        val breakfastShares = ExpenseSplitter.splitExpense(12L, 60000L, SplitMode.EQUAL, sadMembers, seq = 3L)

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense, breakfastExpense),
            shares = busShares + hotelShares + breakfastShares,
            refunds = emptyList(),
            settlements = emptyList()
        )

        assertEquals(80000L, state.poolCash)
        assertEquals(-40000L, state.memberBalances[1L])
        assertEquals(140000L, state.memberBalances[2L])
        assertEquals(240000L, state.memberBalances[3L])
        assertEquals(-260000L, state.memberBalances[4L])
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT3_Breakfast_PaidFromUPocket() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L)
        )
        val busExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Bus", amountPaise = 360000L, payerMemberId = null)
        val busShares = ExpenseSplitter.splitExpense(10L, 360000L, SplitMode.EQUAL, baseMembers, seq = 1L)
        val hotelExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Hotel", amountPaise = 600000L, payerMemberId = null)
        val hotelShares = ExpenseSplitter.splitExpense(11L, 600000L, SplitMode.EQUAL, baseMembers, seq = 2L)

        // Breakfast 60000 paid by U, split among S, A, D
        val sadMembers = listOf(memberS, memberA, memberD)
        val breakfastExpense = ExpenseModel(id = 12L, seq = 3L, tripId = tripId, title = "Breakfast", amountPaise = 60000L, payerMemberId = 1L)
        val breakfastShares = ExpenseSplitter.splitExpense(12L, 60000L, SplitMode.EQUAL, sadMembers, seq = 3L)

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense, breakfastExpense),
            shares = busShares + hotelShares + breakfastShares,
            refunds = emptyList(),
            settlements = emptyList()
        )

        assertEquals("PoolCash must be unchanged at 140000 paise", 140000L, state.poolCash)
        assertEquals(20000L, state.memberBalances[1L])
        assertEquals(140000L, state.memberBalances[2L])
        assertEquals(240000L, state.memberBalances[3L])
        assertEquals(-260000L, state.memberBalances[4L])
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT4_Rounding() {
        val threeMembers = listOf(memberU, memberS, memberA)
        // 100 rupees (10000 paise) split equally among 3 with seq offset 0 gives 3334, 3333, 3333
        val shares = ExpenseSplitter.splitExpense(
            expenseId = 1L, totalPaise = 10000L, splitMode = SplitMode.EQUAL,
            participants = threeMembers, seq = 0L
        )
        assertEquals(3334L, shares[0].sharePaise)
        assertEquals(3333L, shares[1].sharePaise)
        assertEquals(3333L, shares[2].sharePaise)
        assertEquals(10000L, shares.sumOf { it.sharePaise })

        // Test with seq offset 1: should rotate extra paise to index 1
        val sharesOffset1 = ExpenseSplitter.splitExpense(
            expenseId = 1L, totalPaise = 10000L, splitMode = SplitMode.EQUAL,
            participants = threeMembers, seq = 1L
        )
        assertEquals(3333L, sharesOffset1[0].sharePaise)
        assertEquals(3334L, sharesOffset1[1].sharePaise)
        assertEquals(3333L, sharesOffset1[2].sharePaise)
        assertEquals(10000L, sharesOffset1.sumOf { it.sharePaise })

        // Test 1 paise among 3 members: 1, 0, 0
        val shares1Paise = ExpenseSplitter.splitExpense(
            expenseId = 2L, totalPaise = 1L, splitMode = SplitMode.EQUAL,
            participants = threeMembers, seq = 0L
        )
        assertEquals(1L, shares1Paise[0].sharePaise)
        assertEquals(0L, shares1Paise[1].sharePaise)
        assertEquals(0L, shares1Paise[2].sharePaise)
        assertEquals(1L, shares1Paise.sumOf { it.sharePaise })

        // Test multiple totals and member counts
        for (total in listOf(2L, 5L, 7L, 100L, 99999L, 10000000L)) {
            for (count in 1..4) {
                val subMembers = baseMembers.take(count)
                val s = ExpenseSplitter.splitExpense(
                    expenseId = 3L, totalPaise = total, splitMode = SplitMode.EQUAL,
                    participants = subMembers, seq = total
                )
                assertEquals("Sum must match total exactly", total, s.sumOf { it.sharePaise })
            }
        }
    }

    @Test
    fun testT5_Shares() {
        val members = listOf(memberU, memberS, memberA)
        // 10000 paise with weights 2, 1, 1 gives 5000, 2500, 2500 (sum 4)
        val shares = ExpenseSplitter.splitExpense(
            expenseId = 1L, totalPaise = 10000L, splitMode = SplitMode.SHARES,
            participants = listOf(memberU, memberS, memberA, memberD),
            weights = mapOf(1L to 2, 2L to 1, 3L to 1, 4L to 0) // memberD not in weights or weight 1
        )
        // Testing exactly 4 members with weights 2, 1, 1, 0:
        val threeMembers = listOf(memberU, memberS, memberA)
        val shares3 = ExpenseSplitter.allocateByWeights(
            expenseId = 1L, totalPaise = 10000L, participants = listOf(memberU, memberS, memberA, memberD),
            weights = listOf(2, 1, 1, 0).map { it.coerceAtLeast(0) }
        )
        // When 4 members have weights 2, 1, 1 (sum 4):
        val shares4 = ExpenseSplitter.allocateByWeights(
            expenseId = 1L, totalPaise = 10000L,
            participants = listOf(memberU, memberS, memberA),
            weights = listOf(2, 1, 1)
        )
        assertEquals(5000L, shares4[0].sharePaise)
        assertEquals(2500L, shares4[1].sharePaise)
        assertEquals(2500L, shares4[2].sharePaise)
        assertEquals(10000L, shares4.sumOf { it.sharePaise })

        // Uneven case: 10001 paise with weights 1, 1, 1 (sum 3)
        // 10001 / 3 = 3333 floor each, remainder 2 -> indices 0 and 1 get +1 -> 3334, 3334, 3333
        val uneven1 = ExpenseSplitter.allocateByWeights(
            expenseId = 2L, totalPaise = 10001L,
            participants = threeMembers,
            weights = listOf(1, 1, 1)
        )
        assertEquals(3334L, uneven1[0].sharePaise)
        assertEquals(3334L, uneven1[1].sharePaise)
        assertEquals(3333L, uneven1[2].sharePaise)
        assertEquals(10001L, uneven1.sumOf { it.sharePaise })

        // 7 paise with weights 3, 2 (sum 5)
        // exact: 7*3/5 = 4 (rem 1/5), 7*2/5 = 2 (rem 4/5)
        // floor sum = 6, leftover 1 goes to index 1 (rem 4 > 1) -> 4, 3
        val uneven2 = ExpenseSplitter.allocateByWeights(
            expenseId = 3L, totalPaise = 7L,
            participants = listOf(memberU, memberS),
            weights = listOf(3, 2)
        )
        assertEquals(4L, uneven2[0].sharePaise)
        assertEquals(3L, uneven2[1].sharePaise)
        assertEquals(7L, uneven2.sumOf { it.sharePaise })
    }

    @Test
    fun testT6_Exact() {
        val members = listOf(memberU, memberS)
        // Sum matches:
        val valid = ExpenseSplitter.splitExpense(
            expenseId = 1L, totalPaise = 5000L, splitMode = SplitMode.EXACT,
            participants = members, exactPaise = mapOf(1L to 3000L, 2L to 2000L)
        )
        assertEquals(3000L, valid[0].sharePaise)
        assertEquals(2000L, valid[1].sharePaise)

        // Sum does not match: engine must reject
        try {
            ExpenseSplitter.splitExpense(
                expenseId = 2L, totalPaise = 5000L, splitMode = SplitMode.EXACT,
                participants = members, exactPaise = mapOf(1L to 3000L, 2L to 1999L)
            )
            fail("Engine must reject exact split when sum != total")
        } catch (_: IllegalArgumentException) {
            // Success
        }
    }

    @Test
    fun testT7_Refund_ReceivedIntoPool() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L),
            ContributionModel(id = 4L, tripId = tripId, memberId = 4L, amountPaise = 0L, methodId = 1L)
        )
        val busExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Bus", amountPaise = 360000L, payerMemberId = null)
        val busShares = ExpenseSplitter.splitExpense(10L, 360000L, SplitMode.EQUAL, baseMembers, seq = 1L)
        val hotelExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Hotel", amountPaise = 600000L, payerMemberId = null)
        val hotelShares = ExpenseSplitter.splitExpense(11L, 600000L, SplitMode.EQUAL, baseMembers, seq = 2L)

        // Refund of 450000 on Hotel (600000), received into Pool
        val refundReceived = RefundModel(
            id = 100L, tripId = tripId, expenseId = 11L,
            amountPaise = 450000L, receivedByMemberId = null,
            refundStatus = RefundStatus.RECEIVED
        )

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense),
            shares = busShares + hotelShares,
            refunds = listOf(refundReceived),
            settlements = emptyList()
        )

        // Hotel net expense = 150000 (37500 each)
        // Bus = 360000 (90000 each)
        // Net shares each: 90000 + 37500 = 127500
        // Expected balances:
        // U: 200000 - 127500 = +72500 (+725)
        // S: 400000 - 127500 = +272500 (+2725)
        // A: 500000 - 127500 = +372500 (+3725)
        // D: 0 - 127500 = -127500 (-1275)
        // PoolCash = 1100000 - 960000 + 450000 = 590000 (5900)
        assertEquals(590000L, state.poolCash)
        assertEquals(72500L, state.memberBalances[1L])
        assertEquals(272500L, state.memberBalances[2L])
        assertEquals(372500L, state.memberBalances[3L])
        assertEquals(-127500L, state.memberBalances[4L])
        assertTrue(state.isAllBalanced)

        // A PENDING refund must change nothing
        val refundPending = RefundModel(
            id = 101L, tripId = tripId, expenseId = 11L,
            amountPaise = 450000L, receivedByMemberId = null,
            refundStatus = RefundStatus.PENDING
        )
        val stateWithPending = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense),
            shares = busShares + hotelShares,
            refunds = listOf(refundPending),
            settlements = emptyList()
        )
        // Matches base T1 exactly
        assertEquals(140000L, stateWithPending.poolCash)
        assertEquals(-40000L, stateWithPending.memberBalances[1L])
        assertEquals(160000L, stateWithPending.memberBalances[2L])
        assertEquals(260000L, stateWithPending.memberBalances[3L])
        assertEquals(-240000L, stateWithPending.memberBalances[4L])
    }

    @Test
    fun testT8_Refund_HeldByMember() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L)
        )
        val busExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Bus", amountPaise = 360000L, payerMemberId = null)
        val busShares = ExpenseSplitter.splitExpense(10L, 360000L, SplitMode.EQUAL, baseMembers, seq = 1L)
        val hotelExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Hotel", amountPaise = 600000L, payerMemberId = null)
        val hotelShares = ExpenseSplitter.splitExpense(11L, 600000L, SplitMode.EQUAL, baseMembers, seq = 2L)

        // Same refund of 450000 but received by U
        val refundReceivedByU = RefundModel(
            id = 100L, tripId = tripId, expenseId = 11L,
            amountPaise = 450000L, receivedByMemberId = 1L,
            refundStatus = RefundStatus.RECEIVED
        )

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense),
            shares = busShares + hotelShares,
            refunds = listOf(refundReceivedByU),
            settlements = emptyList()
        )

        // PoolCash stays 140000 (1400) because refund was received into U's pocket, not pool
        assertEquals(140000L, state.poolCash)
        // U balance reduces by 450000: from +72500 to +72500 - 450000 = -377500
        assertEquals(-377500L, state.memberBalances[1L])
        assertEquals(272500L, state.memberBalances[2L])
        assertEquals(372500L, state.memberBalances[3L])
        assertEquals(-127500L, state.memberBalances[4L])
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT9_SettlementSuggestions() {
        // From T1 with U as pool holder:
        // Balances: U -40000, S +160000, A +260000, D -240000. PoolCash: 140000.
        // Nets: U = -40000 - 140000 = -180000 (-1800)
        // S = +160000 (+1600)
        // A = +260000 (+2600)
        // D = -240000 (-2400)
        // Transfers:
        // Debtors: D (240000), U (180000)
        // Creditors: A (260000), S (160000)
        // Largest D pays A 240000 -> A remains 20000, D done
        // U pays S 160000 -> S done, U remains 20000
        // U pays A 20000 -> all done!
        val balances = mapOf(1L to -40000L, 2L to 160000L, 3L to 260000L, 4L to -240000L)
        val poolCash = 140000L

        val suggestions = TripCalculationEngine.calculateSettlementSuggestions(
            members = baseMembers,
            memberBalances = balances,
            poolCash = poolCash,
            poolHolderMemberId = 1L
        )

        // 4 reconciled transfers:
        // Debtors: D (240k), Pool (140k), U (40k)
        // Creditors: A (260k), S (160k)
        assertEquals(4, suggestions.size)
        val t1 = suggestions[0]
        assertEquals(4L, t1.fromMemberId) // D
        assertEquals(3L, t1.toMemberId)   // A
        assertEquals(240000L, t1.amountPaise)

        // Pool payout of 140k to S
        val poolPayout = suggestions.find { it.fromMemberId == POOL_MEMBER_ID }
        assertNotNull(poolPayout)
        assertEquals(140000L, poolPayout!!.amountPaise)

        // Total received by A = 260k
        assertEquals(260000L, suggestions.filter { it.toMemberId == 3L }.sumOf { it.amountPaise })
        // Total received by S = 160k
        assertEquals(160000L, suggestions.filter { it.toMemberId == 2L }.sumOf { it.amountPaise })
        // Total paid by U = 40k
        assertEquals(40000L, suggestions.filter { it.fromMemberId == 1L }.sumOf { it.amountPaise })

    }

    @Test
    fun testT10_SettlementEntry() {
        val tripId = 1L
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 200000L, methodId = 1L),
            ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 400000L, methodId = 1L),
            ContributionModel(id = 3L, tripId = tripId, memberId = 3L, amountPaise = 500000L, methodId = 1L)
        )
        val busExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Bus", amountPaise = 360000L, payerMemberId = null)
        val busShares = ExpenseSplitter.splitExpense(10L, 360000L, SplitMode.EQUAL, baseMembers, seq = 1L)
        val hotelExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Hotel", amountPaise = 600000L, payerMemberId = null)
        val hotelShares = ExpenseSplitter.splitExpense(11L, 600000L, SplitMode.EQUAL, baseMembers, seq = 2L)

        // Record settlement from D to A of 240000
        val settlementDA = SettlementModel(
            id = 50L, tripId = tripId, fromMemberId = 4L, toMemberId = 3L, amountPaise = 240000L
        )

        val state = TripCalculationEngine.calculateTripState(
            members = baseMembers,
            contributions = contributions,
            expenses = listOf(busExpense, hotelExpense),
            shares = busShares + hotelShares,
            refunds = emptyList(),
            settlements = listOf(settlementDA)
        )

        // D's balance changed by +240000: was -240000 -> now 0
        assertEquals(0L, state.memberBalances[4L])
        // A's balance changed by -240000: was +260000 -> now +20000
        assertEquals(20000L, state.memberBalances[3L])
        // PoolCash does not change: 140000
        assertEquals(140000L, state.poolCash)
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT11_Void() {
        val tripId = 1L
        val activeContrib = ContributionModel(id = 1L, tripId = tripId, memberId = 1L, amountPaise = 100000L, methodId = 1L)
        val voidContrib = ContributionModel(id = 2L, tripId = tripId, memberId = 2L, amountPaise = 500000L, methodId = 1L, status = EntryStatus.VOID)

        val activeExpense = ExpenseModel(id = 10L, seq = 1L, tripId = tripId, title = "Lunch", amountPaise = 50000L, payerMemberId = null)
        val activeShares = ExpenseSplitter.splitExpense(10L, 50000L, SplitMode.EQUAL, listOf(memberU, memberS), seq = 1L)

        val voidExpense = ExpenseModel(id = 11L, seq = 2L, tripId = tripId, title = "Dinner", amountPaise = 80000L, payerMemberId = null, status = EntryStatus.VOID)

        val state = TripCalculationEngine.calculateTripState(
            members = listOf(memberU, memberS),
            contributions = listOf(activeContrib, voidContrib),
            expenses = listOf(activeExpense, voidExpense),
            shares = activeShares,
            refunds = emptyList(),
            settlements = emptyList()
        )

        // Only activeContrib (100000) and activeExpense (50000) count
        assertEquals(50000L, state.poolCash)
        assertEquals(75000L, state.memberBalances[1L]) // 100000 - 25000
        assertEquals(-25000L, state.memberBalances[2L]) // 0 - 25000
        assertTrue(state.isAllBalanced)
    }

    @Test
    fun testT12_Calculator() {
        // 120+80+45 = 245 rupees = 24500 paise
        assertEquals(24500L, CalculatorParser.parseToPaise("120+80+45"))

        // 3600/4 = 900 rupees = 90000 paise
        assertEquals(90000L, CalculatorParser.parseToPaise("3600/4"))

        // (10+5)*2 = 30 rupees = 3000 paise
        assertEquals(3000L, CalculatorParser.parseToPaise("(10+5)*2"))

        // 100/3 rounds half-up to 33.33 rupees = 3333 paise
        assertEquals(3333L, CalculatorParser.parseToPaise("100/3"))
        assertEquals(BigDecimal("33.33"), CalculatorParser.parseToRupees("100/3"))

        // Invalid expressions
        assertNull(CalculatorParser.parseToPaise("12+"))
        assertNull(CalculatorParser.parseToPaise("100/0"))
        assertNull(CalculatorParser.parseToPaise("abc"))
        assertNull(CalculatorParser.parseToPaise(""))
        assertNull(CalculatorParser.parseToPaise("0")) // Must be > 0
        assertNull(CalculatorParser.parseToPaise("-50"))
    }

    @Test
    fun testT13_IndianFormatting() {
        // 123456789 paise-units formats like ₹12,34,567.89
        assertEquals("₹12,34,567.89", IndianCurrencyFormatter.format(123456789L))

        // 100000 rupees (10000000 paise) formats as ₹1,00,000
        assertEquals("₹1,00,000", IndianCurrencyFormatter.format(10000000L))

        // 50 paise formats as ₹0.50
        assertEquals("₹0.50", IndianCurrencyFormatter.format(50L))

        // Negative amounts format as −₹400 (40000 paise)
        assertEquals("−₹400", IndianCurrencyFormatter.format(-40000L))

        // formatWithSign checks
        assertEquals("+₹1,600", IndianCurrencyFormatter.formatWithSign(160000L))
        assertEquals("−₹400", IndianCurrencyFormatter.formatWithSign(-40000L))
        assertEquals("₹0", IndianCurrencyFormatter.formatWithSign(0L))
    }

    @Test
    fun testT14_PropertyTest_1000Sequences() {
        val random = Random(42)
        val members = listOf(memberU, memberS, memberA, memberD)
        val tripId = 100L

        for (iteration in 1..1000) {
            val numSteps = random.nextInt(5, 15)
            val contributions = mutableListOf<ContributionModel>()
            val expenses = mutableListOf<ExpenseModel>()
            val allShares = mutableListOf<ExpenseShareModel>()
            val refunds = mutableListOf<RefundModel>()
            val settlements = mutableListOf<SettlementModel>()

            var entrySeq = 1L

            for (step in 1..numSteps) {
                when (random.nextInt(4)) {
                    0 -> { // Contribution
                        val member = members.random(random)
                        val amount = random.nextLong(100L, 500000L)
                        val isVoid = random.nextBoolean() && random.nextBoolean() // 25% void
                        contributions.add(
                            ContributionModel(
                                id = entrySeq++, tripId = tripId, memberId = member.id,
                                amountPaise = amount, methodId = 1L,
                                status = if (isVoid) EntryStatus.VOID else EntryStatus.ACTIVE
                            )
                        )
                    }

                    1 -> { // Expense
                        val amount = random.nextLong(100L, 1000000L)
                        val payer = if (random.nextBoolean()) null else members.random(random).id
                        val mode = SplitMode.entries.toTypedArray().random(random)
                        val participantCount = random.nextInt(1, members.size + 1)
                        val participants = members.shuffled(random).take(participantCount)
                        val isVoid = random.nextBoolean() && random.nextBoolean()

                        val expId = entrySeq++
                        val expense = ExpenseModel(
                            id = expId, seq = expId, tripId = tripId, title = "Exp $expId",
                            amountPaise = amount, payerMemberId = payer, splitMode = mode,
                            status = if (isVoid) EntryStatus.VOID else EntryStatus.ACTIVE
                        )

                        val shares = when (mode) {
                            SplitMode.EQUAL -> ExpenseSplitter.splitExpense(
                                expenseId = expId, totalPaise = amount, splitMode = SplitMode.EQUAL,
                                participants = participants, seq = expId
                            )
                            SplitMode.SHARES -> {
                                val weights = participants.associate { it.id to random.nextInt(1, 5) }
                                ExpenseSplitter.splitExpense(
                                    expenseId = expId, totalPaise = amount, splitMode = SplitMode.SHARES,
                                    participants = participants, weights = weights
                                )
                            }
                            SplitMode.EXACT -> {
                                val baseShare = amount / participants.size
                                val exactMap = mutableMapOf<Long, Long>()
                                var allocated = 0L
                                for (i in 0 until participants.size - 1) {
                                    exactMap[participants[i].id] = baseShare
                                    allocated += baseShare
                                }
                                exactMap[participants.last().id] = amount - allocated
                                ExpenseSplitter.splitExpense(
                                    expenseId = expId, totalPaise = amount, splitMode = SplitMode.EXACT,
                                    participants = participants, exactPaise = exactMap
                                )
                            }
                        }

                        // Expense shares sum invariant check
                        assertEquals("Expense shares must sum to amount", amount, shares.sumOf { it.sharePaise })
                        expenses.add(expense)
                        allShares.addAll(shares)
                    }

                    2 -> { // Refund on an existing active expense
                        val activeExps = expenses.filter { it.status == EntryStatus.ACTIVE }
                        if (activeExps.isNotEmpty()) {
                            val target = activeExps.random(random)
                            val currentRefunds = refunds.filter { it.expenseId == target.id && it.status == EntryStatus.ACTIVE }
                                .sumOf { it.amountPaise }
                            val maxRefundable = target.amountPaise - currentRefunds
                            if (maxRefundable > 10L) {
                                val refundAmount = random.nextLong(1L, maxRefundable / 2 + 1)
                                val receiver = if (random.nextBoolean()) null else members.random(random).id
                                val refStatus = if (random.nextBoolean()) RefundStatus.RECEIVED else RefundStatus.PENDING
                                refunds.add(
                                    RefundModel(
                                        id = entrySeq++, tripId = tripId, expenseId = target.id,
                                        amountPaise = refundAmount, receivedByMemberId = receiver,
                                        refundStatus = refStatus
                                    )
                                )
                            }
                        }
                    }

                    3 -> { // Settlement
                        val fromM = members.random(random)
                        val toM = members.filter { it.id != fromM.id }.random(random)
                        val amount = random.nextLong(100L, 50000L)
                        settlements.add(
                            SettlementModel(
                                id = entrySeq++, tripId = tripId, fromMemberId = fromM.id,
                                toMemberId = toM.id, amountPaise = amount
                            )
                        )
                    }
                }

                // Check TripState invariant after EVERY step
                val state = TripCalculationEngine.calculateTripState(
                    members = members,
                    contributions = contributions,
                    expenses = expenses,
                    shares = allShares,
                    refunds = refunds,
                    settlements = settlements
                )

                val sumBalances = state.memberBalances.values.sum()
                assertEquals(
                    "Iteration $iteration step $step: Sum of balances ($sumBalances) must equal PoolCash (${state.poolCash})",
                    state.poolCash,
                    sumBalances
                )
                assertTrue(state.isAllBalanced)
            }
        }
    }

    @Test
    fun testGoa_PoolContributionAndTicketExpense() {
        val tripId = 2L
        val memberYou = MemberModel(id = 1L, name = "You", isManager = true)
        val memberAbhay = MemberModel(id = 2L, name = "Abhay", isManager = false)
        val memberSunidhi = MemberModel(id = 3L, name = "Sunidhi", isManager = false)
        val memberDushyant = MemberModel(id = 4L, name = "Dushyant", isManager = false)
        val goaMembers = listOf(memberYou, memberAbhay, memberSunidhi, memberDushyant)

        // Abhay added 2k into Pool
        val contributions = listOf(
            ContributionModel(id = 1L, tripId = tripId, memberId = 2L, amountPaise = 200000L, methodId = 1L)
        )

        // Pool booked tickets for 800 (equal split 200 each)
        val ticketExpense = ExpenseModel(
            id = 10L, seq = 1L, tripId = tripId, title = "Tickets",
            amountPaise = 80000L, payerMemberId = null, splitMode = SplitMode.EQUAL
        )
        val ticketShares = ExpenseSplitter.splitExpense(
            expenseId = 10L, totalPaise = 80000L, splitMode = SplitMode.EQUAL,
            participants = goaMembers, seq = 1L
        )

        val state = TripCalculationEngine.calculateTripState(
            members = goaMembers,
            contributions = contributions,
            expenses = listOf(ticketExpense),
            shares = ticketShares,
            refunds = emptyList(),
            settlements = emptyList()
        )

        // Pool cash: 2000 - 800 = 1200
        assertEquals(120000L, state.poolCash)
        assertEquals(-20000L, state.memberBalances[1L]) // You: -200 (Payable)
        assertEquals(180000L, state.memberBalances[2L]) // Abhay: +1800 (Receivable)
        assertEquals(-20000L, state.memberBalances[3L]) // Sunidhi: -200 (Payable)
        assertEquals(-20000L, state.memberBalances[4L]) // Dushyant: -200 (Payable)

        assertTrue("Trip must be balanced", state.isAllBalanced)
        assertFalse("Trip is not settled yet", state.isAllSettled)

        val suggestions = TripCalculationEngine.calculateSettlementSuggestions(
            members = goaMembers,
            memberBalances = state.memberBalances,
            poolCash = state.poolCash
        )

        // Suggestions must reconcile:
        // Pool pays Abhay 1200
        // You pays Abhay 200
        // Sunidhi pays Abhay 200
        // Dushyant pays Abhay 200
        val totalToAbhay = suggestions.filter { it.toMemberId == 2L }.sumOf { it.amountPaise }
        assertEquals("Abhay must receive exactly 1800", 180000L, totalToAbhay)

        val poolPayout = suggestions.find { it.fromMemberId == POOL_MEMBER_ID && it.toMemberId == 2L }
        assertNotNull(poolPayout)
        assertEquals(120000L, poolPayout!!.amountPaise)
    }
}
