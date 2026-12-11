package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class AdminMeta(
    @DocumentId val id: String = "",
    val bootstrapped: Boolean = false,
    val adminAuthUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionSettings(
    @DocumentId val id: String = "",
    val subscriptionFeeBdt: Double = 1000.0,
    val contactPhone: String = "01634391327",
    val durationDays: Int = 365,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminProfile(
    @DocumentId val id: String = "",
    val authUid: String = "",
    val email: String = "",
    val name: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val address: String? = null,
    val businessInfo: String? = null,
    val subscriptionStatus: String = "PENDING", // PENDING, ACTIVE, REJECTED, EXPIRED, SUSPENDED
    val subscriptionStartDate: Long? = null,
    val subscriptionExpiryDate: Long? = null,
    val subscriptionFeeBdt: Double = 1000.0,
    val registrationDate: Long = 0L,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopUser(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val role: String = "OWNER",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerAuthUid: String = "",
    val shopName: String = "",
    val planName: String = "Annual Shop Plan",
    val feeBdt: Double = 1000.0,
    val status: String = "ACTIVE",
    val startDateMs: Long = 0L,
    val expiryDateMs: Long = 0L,
    val approvedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRequest(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val ownerAuthUid: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val feeBdt: Double = 1000.0,
    val contactPhone: String = "01634391327",
    val status: String = "PENDING",
    val adminNotes: String? = null,
    val reviewedByAdminUid: String? = null,
    val reviewedAtMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FruitEntity(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val category: String = "",
    val emoji: String = "🍎",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductEntity(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val fruitId: String = "",
    val nameEn: String = "",
    val nameBn: String = "",
    val category: String = "",
    val emoji: String = "🍎",
    val availableKg: Double = 0.0,
    val lowStockThresholdKg: Double = 5.0,
    val purchasePricePerKg: Double = 0.0,
    val sellingPricePerKg: Double = 0.0,
    val purchaseDateMs: Long = 0L,
    val supplierName: String? = null,
    val imageLocalPath: String? = null,
    val invoiceLocalPath: String? = null,
    val documentLocalPath: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val productId: String = "",
    val fruitName: String = "",
    val movementType: String = "PURCHASE", // PURCHASE, SALE, RETURN, ADJUSTMENT, WASTAGE
    val quantityDeltaKg: Double = 0.0,
    val previousKg: Double = 0.0,
    val newKg: Double = 0.0,
    val referenceId: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val productId: String = "",
    val fruitName: String = "",
    val quantityKg: Double = 0.0,
    val purchasePricePerKg: Double = 0.0,
    val totalCost: Double = 0.0,
    val supplierName: String? = null,
    val purchaseDateMs: Long = 0L,
    val invoiceLocalPath: String? = null,
    val documentLocalPath: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val invoiceNumber: String = "",
    val customerId: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val paymentStatus: String = "FULL", // FULL, PARTIAL, DUE
    val itemCount: Int = 1,
    val saleDateMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleItemRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val saleId: String = "",
    val productId: String = "",
    val fruitNameEn: String = "",
    val fruitNameBn: String = "",
    val quantityKg: Double = 0.0,
    val unitPricePerKg: Double = 0.0,
    val purchasePricePerKg: Double = 0.0,
    val lineTotal: Double = 0.0,
    val saleDateMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerEntity(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val name: String = "",
    val phone: String = "",
    val totalPurchases: Double = 0.0,
    val totalPaid: Double = 0.0,
    val remainingDue: Double = 0.0,
    val lastPurchaseDateMs: Long? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerPaymentRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val saleId: String? = null,
    val amount: Double = 0.0,
    val note: String? = null,
    val paymentDateMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val categoryId: String = "",
    val categoryName: String = "",
    val expenseDateMs: Long = 0L,
    val description: String? = null,
    val receiptLocalPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseCategory(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val name: String = "",
    val defaultFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvoiceRecord(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val saleId: String = "",
    val invoiceNumber: String = "",
    val shopName: String = "",
    val shopPhone: String = "",
    val shopAddress: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val issuedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val phone: String = "",
    val address: String? = null,
    val businessInfo: String? = null,
    val logoLocalPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopPartner(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val name: String = "",
    val phone: String = "",
    val userId: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageEntity(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val shopId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "OWNER", // OWNER, PARTNER
    val messageType: String = "TEXT", // TEXT, PHOTO, AUDIO
    val textContent: String? = null,
    val mediaBase64: String? = null,
    val mediaLocalPath: String? = null,
    val audioDurationMs: Long? = null,
    val sentAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartItem(
    val product: ProductEntity,
    val quantityKg: Double,
    val sellingPricePerKg: Double
) {
    val lineTotal: Double get() = quantityKg * sellingPricePerKg
}

enum class PaymentOption { FULL, PARTIAL, DUE }

enum class DateRangeFilter(val label: String) {
    TODAY("Today"),
    WEEKLY("This Week"),
    MONTHLY("This Month"),
    YEARLY("This Year"),
    ALL("All Time")
}
