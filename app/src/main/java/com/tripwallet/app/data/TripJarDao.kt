package com.tripwallet.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY createdAt DESC")
    fun getAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    fun getActiveTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun getTripById(tripId: Long): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTripByIdSuspend(tripId: Long): TripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Delete
    suspend fun delete(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteById(tripId: Long)
}

@Dao
interface MemberDao {
    @Query("SELECT * FROM members WHERE tripId = :tripId ORDER BY sortOrder ASC, id ASC")
    fun getMembersForTrip(tripId: Long): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE tripId = :tripId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMembersForTripSuspend(tripId: Long): List<MemberEntity>

    @Query("SELECT * FROM members WHERE id = :memberId")
    suspend fun getMemberByIdSuspend(memberId: Long): MemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: MemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(members: List<MemberEntity>): List<Long>

    @Update
    suspend fun update(member: MemberEntity)

    @Delete
    suspend fun delete(member: MemberEntity)

    @Query("SELECT COUNT(*) FROM members WHERE tripId = :tripId")
    suspend fun getMemberCount(tripId: Long): Int
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllCategoriesSuspend(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("SELECT * FROM category_budgets WHERE tripId = :tripId")
    fun getCategoryBudgets(tripId: Long): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets WHERE tripId = :tripId")
    suspend fun getCategoryBudgetsSuspend(tripId: Long): List<CategoryBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryBudget(budget: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets WHERE tripId = :tripId AND categoryId = :categoryId")
    suspend fun deleteCategoryBudget(tripId: Long, categoryId: Long)
}

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods ORDER BY sortOrder ASC, id ASC")
    fun getAllPaymentMethods(): Flow<List<PaymentMethodEntity>>

    @Query("SELECT * FROM payment_methods ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllPaymentMethodsSuspend(): List<PaymentMethodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(method: PaymentMethodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(methods: List<PaymentMethodEntity>)

    @Update
    suspend fun update(method: PaymentMethodEntity)

    @Delete
    suspend fun delete(method: PaymentMethodEntity)
}

@Dao
interface ContributionDao {
    @Query("SELECT * FROM contributions WHERE tripId = :tripId ORDER BY at DESC")
    fun getContributionsForTrip(tripId: Long): Flow<List<ContributionEntity>>

    @Query("SELECT * FROM contributions WHERE tripId = :tripId AND status = 'ACTIVE' ORDER BY at DESC")
    fun getActiveContributionsForTrip(tripId: Long): Flow<List<ContributionEntity>>

    @Query("SELECT * FROM contributions WHERE tripId = :tripId AND status = 'ACTIVE'")
    suspend fun getActiveContributionsForTripSuspend(tripId: Long): List<ContributionEntity>

    @Query("SELECT * FROM contributions WHERE id = :id")
    suspend fun getContributionByIdSuspend(id: Long): ContributionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contribution: ContributionEntity): Long

    @Update
    suspend fun update(contribution: ContributionEntity)

    @Delete
    suspend fun delete(contribution: ContributionEntity)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY at DESC")
    fun getExpensesForTrip(tripId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE tripId = :tripId AND status = 'ACTIVE' ORDER BY at DESC")
    fun getActiveExpensesForTrip(tripId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE tripId = :tripId AND status = 'ACTIVE'")
    suspend fun getActiveExpensesForTripSuspend(tripId: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getExpenseByIdSuspend(expenseId: Long): ExpenseEntity?

    @Query("SELECT MAX(seq) FROM expenses WHERE tripId = :tripId")
    suspend fun getMaxSeq(tripId: Long): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("SELECT * FROM expense_shares WHERE expenseId = :expenseId")
    fun getSharesForExpense(expenseId: Long): Flow<List<ExpenseShareEntity>>

    @Query("SELECT * FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun getSharesForExpenseSuspend(expenseId: Long): List<ExpenseShareEntity>

    @Query("""
        SELECT es.* FROM expense_shares es
        INNER JOIN expenses e ON es.expenseId = e.id
        WHERE e.tripId = :tripId AND e.status = 'ACTIVE'
    """)
    suspend fun getAllActiveSharesForTripSuspend(tripId: Long): List<ExpenseShareEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShares(shares: List<ExpenseShareEntity>)

    @Query("DELETE FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun deleteSharesForExpense(expenseId: Long)
}

@Dao
interface RefundDao {
    @Query("SELECT * FROM refunds WHERE tripId = :tripId ORDER BY createdAt DESC")
    fun getRefundsForTrip(tripId: Long): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refunds WHERE tripId = :tripId AND status = 'ACTIVE'")
    suspend fun getActiveRefundsForTripSuspend(tripId: Long): List<RefundEntity>

    @Query("SELECT * FROM refunds WHERE expenseId = :expenseId AND status = 'ACTIVE'")
    fun getRefundsForExpense(expenseId: Long): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refunds WHERE expenseId = :expenseId AND status = 'ACTIVE'")
    suspend fun getRefundsForExpenseSuspend(expenseId: Long): List<RefundEntity>

    @Query("SELECT * FROM refunds WHERE id = :id")
    suspend fun getRefundByIdSuspend(id: Long): RefundEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(refund: RefundEntity): Long

    @Update
    suspend fun update(refund: RefundEntity)

    @Delete
    suspend fun delete(refund: RefundEntity)
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements WHERE tripId = :tripId ORDER BY at DESC")
    fun getSettlementsForTrip(tripId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE tripId = :tripId AND status = 'ACTIVE' ORDER BY at DESC")
    fun getActiveSettlementsForTrip(tripId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE tripId = :tripId AND status = 'ACTIVE'")
    suspend fun getActiveSettlementsForTripSuspend(tripId: Long): List<SettlementEntity>

    @Query("SELECT * FROM settlements WHERE id = :id")
    suspend fun getSettlementByIdSuspend(id: Long): SettlementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(settlement: SettlementEntity): Long

    @Update
    suspend fun update(settlement: SettlementEntity)

    @Delete
    suspend fun delete(settlement: SettlementEntity)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    fun getAttachments(ownerType: String, ownerId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun getAttachmentsSuspend(ownerType: String, ownerId: Long): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: AttachmentEntity): Long

    @Delete
    suspend fun delete(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteAllForOwner(ownerType: String, ownerId: Long)
}

@Dao
interface RevisionDao {
    @Query("SELECT * FROM revisions WHERE entityType = :entityType AND entityId = :entityId ORDER BY changedAt DESC")
    fun getRevisions(entityType: String, entityId: Long): Flow<List<RevisionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(revision: RevisionEntity): Long
}

@Dao
interface SuggestionMemoryDao {
    @Query("SELECT * FROM suggestion_memories WHERE titleLower = :titleLower LIMIT 1")
    suspend fun getMemory(titleLower: String): SuggestionMemoryEntity?

    @Query("SELECT * FROM suggestion_memories ORDER BY useCount DESC LIMIT :limit")
    fun getTopMemories(limit: Int = 8): Flow<List<SuggestionMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memory: SuggestionMemoryEntity)
}

@Dao
interface AppSettingDao {
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    fun getSetting(key: String): Flow<String?>

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getSettingSuspend(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setSetting(setting: AppSettingEntity)
}

@Dao
interface TrashDao {
    @Query("SELECT * FROM contributions WHERE status = 'VOID' ORDER BY voidedAt DESC")
    fun getVoidedContributions(): Flow<List<ContributionEntity>>

    @Query("SELECT * FROM expenses WHERE status = 'VOID' ORDER BY voidedAt DESC")
    fun getVoidedExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM refunds WHERE status = 'VOID' ORDER BY voidedAt DESC")
    fun getVoidedRefunds(): Flow<List<RefundEntity>>

    @Query("SELECT * FROM settlements WHERE status = 'VOID' ORDER BY voidedAt DESC")
    fun getVoidedSettlements(): Flow<List<SettlementEntity>>
}
