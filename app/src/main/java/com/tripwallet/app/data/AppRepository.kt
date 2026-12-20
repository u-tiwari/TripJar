package com.tripwallet.app.data

import com.tripwallet.app.engine.ContributionModel
import com.tripwallet.app.engine.EntryStatus
import com.tripwallet.app.engine.ExpenseModel
import com.tripwallet.app.engine.ExpenseShareModel
import com.tripwallet.app.engine.MemberModel
import com.tripwallet.app.engine.RefundModel
import com.tripwallet.app.engine.RefundStatus
import com.tripwallet.app.engine.SettlementModel
import com.tripwallet.app.engine.SplitMode
import com.tripwallet.app.engine.TripCalculationEngine
import com.tripwallet.app.engine.TripState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AppRepository(private val database: TripJarDatabase) {

    private val tripDao = database.tripDao()
    private val memberDao = database.memberDao()
    private val categoryDao = database.categoryDao()
    private val paymentMethodDao = database.paymentMethodDao()
    private val contributionDao = database.contributionDao()
    private val expenseDao = database.expenseDao()
    private val refundDao = database.refundDao()
    private val settlementDao = database.settlementDao()
    private val attachmentDao = database.attachmentDao()
    private val revisionDao = database.revisionDao()
    private val suggestionMemoryDao = database.suggestionMemoryDao()
    private val appSettingDao = database.appSettingDao()
    private val trashDao = database.trashDao()

    // --- Trips ---
    fun getAllTrips(): Flow<List<TripEntity>> = tripDao.getAllTrips()
    fun getActiveTrips(): Flow<List<TripEntity>> = tripDao.getActiveTrips()
    fun getTrip(tripId: Long): Flow<TripEntity?> = tripDao.getTripById(tripId)
    suspend fun getTripSuspend(tripId: Long): TripEntity? = tripDao.getTripByIdSuspend(tripId)

    suspend fun createTrip(
        name: String,
        description: String? = null,
        startDate: Long? = null,
        endDate: Long? = null,
        budgetPaise: Long? = null,
        initialMemberNames: List<String> = emptyList()
    ): Long {
        val tripId = tripDao.insert(
            TripEntity(
                name = name,
                description = description,
                startDate = startDate,
                endDate = endDate,
                budgetPaise = budgetPaise
            )
        )

        // Seed initial members
        if (initialMemberNames.isNotEmpty()) {
            initialMemberNames.forEachIndexed { index, memberName ->
                memberDao.insert(
                    MemberEntity(
                        tripId = tripId,
                        name = memberName.trim(),
                        isManager = (index == 0),
                        sortOrder = index
                    )
                )
            }
        } else {
            // Default first member (You / Manager)
            memberDao.insert(
                MemberEntity(
                    tripId = tripId,
                    name = "You",
                    isManager = true,
                    sortOrder = 0
                )
            )
        }

        return tripId
    }

    suspend fun updateTrip(trip: TripEntity) = tripDao.update(trip)
    suspend fun deleteTrip(tripId: Long) = tripDao.deleteById(tripId)

    // --- Members ---
    fun getMembers(tripId: Long): Flow<List<MemberEntity>> = memberDao.getMembersForTrip(tripId)
    suspend fun getMembersSuspend(tripId: Long): List<MemberEntity> = memberDao.getMembersForTripSuspend(tripId)

    suspend fun addMember(tripId: Long, name: String, phone: String? = null, upiId: String? = null, photoUri: String? = null): Long {
        val count = memberDao.getMemberCount(tripId)
        return memberDao.insert(
            MemberEntity(
                tripId = tripId,
                name = name.trim(),
                phone = phone?.trim()?.ifEmpty { null },
                upiId = upiId?.trim()?.ifEmpty { null },
                photoUri = photoUri,
                isManager = (count == 0),
                sortOrder = count
            )
        )
    }

    suspend fun updateMember(member: MemberEntity) = memberDao.update(member)
    suspend fun deleteMember(member: MemberEntity) = memberDao.delete(member)

    // --- Categories & Payment Methods ---
    fun getCategories(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    suspend fun getCategoriesSuspend(): List<CategoryEntity> = categoryDao.getAllCategoriesSuspend()
    suspend fun addCategory(name: String, emoji: String, colorHex: String): Long {
        return categoryDao.insert(
            CategoryEntity(name = name, emoji = emoji, colorHex = colorHex, isDefault = false)
        )
    }

    fun getPaymentMethods(): Flow<List<PaymentMethodEntity>> = paymentMethodDao.getAllPaymentMethods()
    suspend fun getPaymentMethodsSuspend(): List<PaymentMethodEntity> = paymentMethodDao.getAllPaymentMethodsSuspend()
    suspend fun addPaymentMethod(name: String): Long {
        return paymentMethodDao.insert(PaymentMethodEntity(name = name))
    }

    fun getCategoryBudgets(tripId: Long): Flow<List<CategoryBudgetEntity>> = categoryDao.getCategoryBudgets(tripId)
    suspend fun setCategoryBudget(tripId: Long, categoryId: Long, amountPaise: Long) {
        categoryDao.upsertCategoryBudget(
            CategoryBudgetEntity(tripId = tripId, categoryId = categoryId, amountPaise = amountPaise)
        )
    }

    // --- Contributions ---
    fun getContributions(tripId: Long): Flow<List<ContributionEntity>> = contributionDao.getContributionsForTrip(tripId)
    fun getActiveContributions(tripId: Long): Flow<List<ContributionEntity>> = contributionDao.getActiveContributionsForTrip(tripId)

    suspend fun createContribution(contribution: ContributionEntity): Long = contributionDao.insert(contribution)
    suspend fun updateContribution(contribution: ContributionEntity) {
        val existing = contributionDao.getContributionByIdSuspend(contribution.id)
        if (existing != null) {
            saveRevision("CONTRIBUTION", existing.id, Json.encodeToString(existing))
        }
        contributionDao.update(contribution.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun voidContribution(id: Long) {
        val existing = contributionDao.getContributionByIdSuspend(id) ?: return
        contributionDao.update(
            existing.copy(status = "VOID", voidedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun restoreContribution(id: Long) {
        val existing = contributionDao.getContributionByIdSuspend(id) ?: return
        contributionDao.update(
            existing.copy(status = "ACTIVE", voidedAt = null, updatedAt = System.currentTimeMillis())
        )
    }

    // --- Expenses & Shares ---
    fun getExpenses(tripId: Long): Flow<List<ExpenseEntity>> = expenseDao.getExpensesForTrip(tripId)
    fun getActiveExpenses(tripId: Long): Flow<List<ExpenseEntity>> = expenseDao.getActiveExpensesForTrip(tripId)
    fun getSharesForExpense(expenseId: Long): Flow<List<ExpenseShareEntity>> = expenseDao.getSharesForExpense(expenseId)
    suspend fun getExpenseSuspend(expenseId: Long): ExpenseEntity? = expenseDao.getExpenseByIdSuspend(expenseId)
    suspend fun getSharesForExpenseSuspend(expenseId: Long): List<ExpenseShareEntity> =
        expenseDao.getSharesForExpenseSuspend(expenseId)
    suspend fun getAllActiveSharesForTripSuspend(tripId: Long): List<ExpenseShareEntity> =
        expenseDao.getAllActiveSharesForTripSuspend(tripId)

    suspend fun createExpense(expense: ExpenseEntity, shares: List<ExpenseShareEntity>): Long {
        val maxSeq = expenseDao.getMaxSeq(expense.tripId) ?: 0L
        val seq = maxSeq + 1L
        val expenseId = expenseDao.insert(expense.copy(seq = seq))

        val sharesWithId = shares.map { it.copy(expenseId = expenseId) }
        expenseDao.insertShares(sharesWithId)

        // Suggestion memory
        val trimmedTitle = expense.title.trim().lowercase()
        if (trimmedTitle.isNotEmpty()) {
            val existingMemory = suggestionMemoryDao.getMemory(trimmedTitle)
            if (existingMemory != null) {
                suggestionMemoryDao.upsert(
                    existingMemory.copy(
                        categoryId = expense.categoryId,
                        lastPayerMemberId = expense.payerMemberId,
                        useCount = existingMemory.useCount + 1,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                suggestionMemoryDao.upsert(
                    SuggestionMemoryEntity(
                        titleLower = trimmedTitle,
                        categoryId = expense.categoryId,
                        lastPayerMemberId = expense.payerMemberId,
                        useCount = 1
                    )
                )
            }
        }

        return expenseId
    }

    suspend fun updateExpense(expense: ExpenseEntity, shares: List<ExpenseShareEntity>) {
        val existing = expenseDao.getExpenseByIdSuspend(expense.id)
        if (existing != null) {
            val oldShares = expenseDao.getSharesForExpenseSuspend(existing.id)
            saveRevision("EXPENSE", existing.id, Json.encodeToString(Pair(existing, oldShares)))
        }

        expenseDao.update(expense.copy(updatedAt = System.currentTimeMillis()))
        expenseDao.deleteSharesForExpense(expense.id)
        expenseDao.insertShares(shares.map { it.copy(expenseId = expense.id) })
    }

    suspend fun voidExpense(expenseId: Long) {
        val existing = expenseDao.getExpenseByIdSuspend(expenseId) ?: return
        expenseDao.update(
            existing.copy(status = "VOID", voidedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun restoreExpense(expenseId: Long) {
        val existing = expenseDao.getExpenseByIdSuspend(expenseId) ?: return
        expenseDao.update(
            existing.copy(status = "ACTIVE", voidedAt = null, updatedAt = System.currentTimeMillis())
        )
    }

    // --- Refunds ---
    fun getRefunds(tripId: Long): Flow<List<RefundEntity>> = refundDao.getRefundsForTrip(tripId)
    fun getRefundsForExpense(expenseId: Long): Flow<List<RefundEntity>> = refundDao.getRefundsForExpense(expenseId)

    suspend fun createRefund(refund: RefundEntity): Long = refundDao.insert(refund)
    suspend fun updateRefund(refund: RefundEntity) {
        val existing = refundDao.getRefundByIdSuspend(refund.id)
        if (existing != null) {
            saveRevision("REFUND", existing.id, Json.encodeToString(existing))
        }
        refundDao.update(refund.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun voidRefund(id: Long) {
        val existing = refundDao.getRefundByIdSuspend(id) ?: return
        refundDao.update(
            existing.copy(status = "VOID", voidedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun restoreRefund(id: Long) {
        val existing = refundDao.getRefundByIdSuspend(id) ?: return
        refundDao.update(
            existing.copy(status = "ACTIVE", voidedAt = null, updatedAt = System.currentTimeMillis())
        )
    }

    // --- Settlements ---
    fun getSettlements(tripId: Long): Flow<List<SettlementEntity>> = settlementDao.getSettlementsForTrip(tripId)
    fun getActiveSettlements(tripId: Long): Flow<List<SettlementEntity>> = settlementDao.getActiveSettlementsForTrip(tripId)

    suspend fun createSettlement(settlement: SettlementEntity): Long = settlementDao.insert(settlement)
    suspend fun voidSettlement(id: Long) {
        val existing = settlementDao.getSettlementByIdSuspend(id) ?: return
        settlementDao.update(
            existing.copy(status = "VOID", voidedAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun restoreSettlement(id: Long) {
        val existing = settlementDao.getSettlementByIdSuspend(id) ?: return
        settlementDao.update(
            existing.copy(status = "ACTIVE", voidedAt = null, updatedAt = System.currentTimeMillis())
        )
    }

    // --- Suggestion Memories ---
    fun getTopMemories(): Flow<List<SuggestionMemoryEntity>> = suggestionMemoryDao.getTopMemories()
    suspend fun getMemoryForTitle(title: String): SuggestionMemoryEntity? =
        suggestionMemoryDao.getMemory(title.trim().lowercase())

    // --- Attachments & Revisions ---
    fun getAttachments(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>> =
        attachmentDao.getAttachments(ownerType, ownerId)

    suspend fun addAttachment(ownerType: String, ownerId: Long, filePath: String, kind: String = "IMAGE"): Long =
        attachmentDao.insert(AttachmentEntity(ownerType = ownerType, ownerId = ownerId, filePath = filePath, kind = kind))

    suspend fun deleteAttachment(attachment: AttachmentEntity) = attachmentDao.delete(attachment)

    private suspend fun saveRevision(entityType: String, entityId: Long, snapshotJson: String) {
        revisionDao.insert(
            RevisionEntity(entityType = entityType, entityId = entityId, snapshotJson = snapshotJson)
        )
    }

    fun getRevisions(entityType: String, entityId: Long): Flow<List<RevisionEntity>> =
        revisionDao.getRevisions(entityType, entityId)

    // --- Trash ---
    fun getVoidedExpenses(): Flow<List<ExpenseEntity>> = trashDao.getVoidedExpenses()
    fun getVoidedContributions(): Flow<List<ContributionEntity>> = trashDao.getVoidedContributions()
    fun getVoidedRefunds(): Flow<List<RefundEntity>> = trashDao.getVoidedRefunds()
    fun getVoidedSettlements(): Flow<List<SettlementEntity>> = trashDao.getVoidedSettlements()

    // --- State Calculation ---
    suspend fun calculateTripState(tripId: Long): TripState {
        val members = memberDao.getMembersForTripSuspend(tripId).map {
            MemberModel(id = it.id, name = it.name, isManager = it.isManager, sortOrder = it.sortOrder, active = it.active)
        }
        val contributions = contributionDao.getActiveContributionsForTripSuspend(tripId).map {
            ContributionModel(id = it.id, tripId = it.tripId, memberId = it.memberId, amountPaise = it.amountPaise, methodId = it.methodId, at = it.at)
        }
        val expenses = expenseDao.getActiveExpensesForTripSuspend(tripId).map {
            val mode = try { SplitMode.valueOf(it.splitMode) } catch (_: Exception) { SplitMode.EQUAL }
            ExpenseModel(
                id = it.id, seq = it.seq, tripId = it.tripId, title = it.title,
                amountPaise = it.amountPaise, categoryId = it.categoryId, payerMemberId = it.payerMemberId,
                methodId = it.methodId, at = it.at, splitMode = mode, needsDetails = it.needsDetails
            )
        }
        val shares = expenseDao.getAllActiveSharesForTripSuspend(tripId).map {
            ExpenseShareModel(
                id = it.id, expenseId = it.expenseId, memberId = it.memberId,
                weight = it.weight, exactPaise = it.exactPaise, sharePaise = it.sharePaise
            )
        }
        val refunds = refundDao.getActiveRefundsForTripSuspend(tripId).map {
            val refStatus = try { RefundStatus.valueOf(it.refundStatus) } catch (_: Exception) { RefundStatus.RECEIVED }
            RefundModel(
                id = it.id, tripId = it.tripId, expenseId = it.expenseId,
                amountPaise = it.amountPaise, receivedByMemberId = it.receivedByMemberId,
                refundStatus = refStatus, receivedAt = it.receivedAt
            )
        }
        val settlements = settlementDao.getActiveSettlementsForTripSuspend(tripId).map {
            SettlementModel(
                id = it.id, tripId = it.tripId, fromMemberId = it.fromMemberId,
                toMemberId = it.toMemberId, amountPaise = it.amountPaise, methodId = it.methodId, at = it.at
            )
        }

        return TripCalculationEngine.calculateTripState(
            members = members,
            contributions = contributions,
            expenses = expenses,
            shares = shares,
            refunds = refunds,
            settlements = settlements
        )
    }

    suspend fun clearAllData() {
        TripJarDatabase.clearAllData(database)
    }
}
