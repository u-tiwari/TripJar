package com.tripwallet.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val budgetPaise: Long? = null,
    val status: String = "ACTIVE", // ACTIVE or COMPLETED
    val poolHolderMemberId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "members",
    indices = [Index("tripId")]
)
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val name: String,
    val note: String? = null,
    val phone: String? = null,
    val upiId: String? = null,
    val photoUri: String? = null,
    val isManager: Boolean = false,
    val active: Boolean = true, // false means left
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val colorHex: String,
    val sortOrder: Int = 0,
    val isDefault: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "category_budgets",
    indices = [Index(value = ["tripId", "categoryId"], unique = true)]
)
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val categoryId: Long,
    val amountPaise: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "contributions",
    indices = [Index("tripId"), Index("memberId"), Index("status")]
)
data class ContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val memberId: Long,
    val amountPaise: Long,
    val methodId: Long,
    val at: Long = System.currentTimeMillis(),
    val note: String? = null,
    val status: String = "ACTIVE", // ACTIVE or VOID
    val voidedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "expenses",
    indices = [Index("tripId"), Index("categoryId"), Index("payerMemberId"), Index("status")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val seq: Long = 0, // per-trip running sequence number
    val title: String,
    val amountPaise: Long,
    val categoryId: Long,
    val payerMemberId: Long? = null, // null means POOL
    val methodId: Long,
    val at: Long = System.currentTimeMillis(),
    val note: String? = null,
    val splitMode: String = "EQUAL", // EQUAL, SHARES, EXACT
    val needsDetails: Boolean = false,
    val status: String = "ACTIVE", // ACTIVE or VOID
    val voidedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "expense_shares",
    indices = [Index("expenseId"), Index("memberId")]
)
data class ExpenseShareEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val memberId: Long,
    val weight: Int = 1,
    val exactPaise: Long? = null,
    val sharePaise: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "refunds",
    indices = [Index("tripId"), Index("expenseId"), Index("status")]
)
data class RefundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val expenseId: Long,
    val amountPaise: Long,
    val receivedByMemberId: Long? = null, // null means POOL
    val refundStatus: String = "RECEIVED", // PENDING or RECEIVED
    val receivedAt: Long? = null,
    val note: String? = null,
    val status: String = "ACTIVE", // ACTIVE or VOID
    val voidedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "settlements",
    indices = [Index("tripId"), Index("fromMemberId"), Index("toMemberId"), Index("status")]
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountPaise: Long,
    val methodId: Long,
    val at: Long = System.currentTimeMillis(),
    val note: String? = null,
    val status: String = "ACTIVE", // ACTIVE or VOID
    val voidedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "attachments",
    indices = [Index(value = ["ownerType", "ownerId"])]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: String, // EXPENSE, CONTRIBUTION, REFUND
    val ownerId: Long,
    val filePath: String,
    val kind: String = "IMAGE", // IMAGE or PDF
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "revisions",
    indices = [Index(value = ["entityType", "entityId"])]
)
data class RevisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val snapshotJson: String,
    val changedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "suggestion_memories",
    indices = [Index(value = ["titleLower"], unique = true)]
)
data class SuggestionMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleLower: String,
    val categoryId: Long,
    val lastPayerMemberId: Long? = null,
    val useCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
