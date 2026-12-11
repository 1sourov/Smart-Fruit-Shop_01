package com.example.data.repository

import com.example.data.model.CartItem
import com.example.data.model.ChatMessageEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerPaymentRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FruitEntity
import com.example.data.model.InvoiceRecord
import com.example.data.model.PaymentOption
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.SaleRecord
import com.example.data.model.ShopPartner
import com.example.data.model.ShopSettings
import com.example.data.model.ShopUser
import com.example.data.model.StockMovement
import com.example.security.PasswordHasher
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class ShopDataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val shopId: String,
    private val isOnlineProvider: () -> Boolean = { true }
) {
    private val pendingByCollection = ConcurrentHashMap<String, Boolean>()
    private val _hasPendingWrites = MutableStateFlow(false)
    val hasPendingWrites: StateFlow<Boolean> = _hasPendingWrites.asStateFlow()

    private fun updatePendingState(collectionName: String, hasPending: Boolean) {
        pendingByCollection[collectionName] = hasPending
        _hasPendingWrites.value = pendingByCollection.values.any { it }
    }

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    private fun shopCol(name: String) =
        db.collection("shops").document(shopId).collection(name)

    private inline fun <reified T : Any> observeSubcollection(name: String): Flow<List<T>> = flow {
        val uid = requireUid()
        if (shopId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "shops/$shopId/$name"
        emitAll(
            shopCol(name)
                .whereEqualTo("ownerAuthUid", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    updatePendingState(name, snap.metadata.hasPendingWrites())
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFruits(): Flow<List<FruitEntity>> = observeSubcollection("fruits")
    fun observeProducts(): Flow<List<ProductEntity>> = observeSubcollection("products")
    fun observeStockMovements(): Flow<List<StockMovement>> = observeSubcollection("stock_movements")
    fun observePurchases(): Flow<List<PurchaseRecord>> = observeSubcollection("purchases")
    fun observeSales(): Flow<List<SaleRecord>> = observeSubcollection("sales")
    fun observeSaleItems(): Flow<List<SaleItemRecord>> = observeSubcollection("sale_items")
    fun observeCustomers(): Flow<List<CustomerEntity>> = observeSubcollection("customers")
    fun observeCustomerPayments(): Flow<List<CustomerPaymentRecord>> = observeSubcollection("customer_payments")
    fun observeExpenses(): Flow<List<ExpenseRecord>> = observeSubcollection("expenses")
    fun observeExpenseCategories(): Flow<List<ExpenseCategory>> = observeSubcollection("expense_categories")
    fun observeInvoices(): Flow<List<InvoiceRecord>> = observeSubcollection("invoices")
    fun observePartners(): Flow<List<ShopPartner>> = observeSubcollection("partners")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>> = observeSubcollection("chat_messages")

    fun observeShopSettings(): Flow<ShopSettings?> = flow {
        val uid = requireUid()
        if (shopId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            shopCol("shop_settings").document("profile")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(ShopSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.GET, "shops/$shopId/shop_settings/profile")
                    }
                    throw error
                }
        )
    }

    suspend fun addCustomFruitIfMissing(
        nameEn: String,
        nameBn: String,
        category: String,
        emoji: String
    ): Result<String> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val cleanEn = nameEn.trim()
            val cleanBn = nameBn.trim().ifBlank { cleanEn }
            val existing = OfflineSyncMonitor.queryCacheFirst(
                shopCol("fruits").whereEqualTo("ownerAuthUid", uid),
                online
            )
                .toObjects(FruitEntity::class.java)
                .firstOrNull { it.nameEn.equals(cleanEn, ignoreCase = true) }
            if (existing != null) return Result.success(existing.id)

            val fruitId = "fr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                shopCol("fruits").document(fruitId).set(
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "nameEn" to cleanEn,
                        "nameBn" to cleanBn,
                        "category" to category,
                        "emoji" to emoji.ifBlank { "🍎" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ),
                online
            )
            Result.success(fruitId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/fruits")
            Result.failure(e)
        }
    }

    suspend fun addProductPurchase(
        fruitId: String,
        nameEn: String,
        nameBn: String,
        category: String,
        emoji: String,
        quantityKg: Double,
        purchasePricePerKg: Double,
        sellingPricePerKg: Double,
        purchaseDateMs: Long,
        supplierName: String?,
        imageLocalPath: String?,
        invoiceLocalPath: String?,
        documentLocalPath: String?,
        notes: String?
    ): Result<ProductEntity> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            require(quantityKg > 0.0) { "Quantity (KG) must be greater than 0." }
            require(purchasePricePerKg >= 0.0) { "Purchase price cannot be negative." }
            require(sellingPricePerKg >= 0.0) { "Selling price cannot be negative." }

            // Check if product for this fruit already exists; if so restock & update prices
            val existingProd = OfflineSyncMonitor.queryCacheFirst(
                shopCol("products")
                    .whereEqualTo("ownerAuthUid", uid)
                    .whereEqualTo("fruitId", fruitId),
                online
            )
                .toObjects(ProductEntity::class.java)
                .firstOrNull()

            val prodId = existingProd?.id ?: "prd_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val purchaseId = "pur_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val movId = "mov_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val prevKg = existingProd?.availableKg ?: 0.0
            val newKg = prevKg + quantityKg
            val cleanNameEn = nameEn.trim()
            val cleanNameBn = nameBn.trim().ifBlank { cleanNameEn }
            val cleanEmoji = emoji.ifBlank { "🍎" }
            val cleanSupplier = supplierName?.trim()?.takeIf { it.isNotBlank() }
            val cleanNotes = notes?.trim()?.takeIf { it.isNotBlank() }

            val batch = db.batch()
            val resultingProduct: ProductEntity
            if (existingProd == null) {
                val payload = mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "fruitId" to fruitId,
                    "nameEn" to cleanNameEn,
                    "nameBn" to cleanNameBn,
                    "category" to category,
                    "emoji" to cleanEmoji,
                    "availableKg" to newKg,
                    "lowStockThresholdKg" to 5.0,
                    "purchasePricePerKg" to purchasePricePerKg,
                    "sellingPricePerKg" to sellingPricePerKg,
                    "purchaseDateMs" to purchaseDateMs,
                    "supplierName" to cleanSupplier,
                    "imageLocalPath" to imageLocalPath,
                    "invoiceLocalPath" to invoiceLocalPath,
                    "documentLocalPath" to documentLocalPath,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(shopCol("products").document(prodId), payload)
                resultingProduct = ProductEntity(
                    id = prodId,
                    ownerAuthUid = uid,
                    shopId = shopId,
                    fruitId = fruitId,
                    nameEn = cleanNameEn,
                    nameBn = cleanNameBn,
                    category = category,
                    emoji = cleanEmoji,
                    availableKg = newKg,
                    lowStockThresholdKg = 5.0,
                    purchasePricePerKg = purchasePricePerKg,
                    sellingPricePerKg = sellingPricePerKg,
                    purchaseDateMs = purchaseDateMs,
                    supplierName = cleanSupplier,
                    imageLocalPath = imageLocalPath,
                    invoiceLocalPath = invoiceLocalPath,
                    documentLocalPath = documentLocalPath,
                    notes = cleanNotes
                )
            } else {
                val updates = mutableMapOf<String, Any>(
                    "availableKg" to newKg,
                    "purchasePricePerKg" to purchasePricePerKg,
                    "sellingPricePerKg" to sellingPricePerKg,
                    "purchaseDateMs" to purchaseDateMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                cleanSupplier?.let { updates["supplierName"] = it }
                imageLocalPath?.let { updates["imageLocalPath"] = it }
                invoiceLocalPath?.let { updates["invoiceLocalPath"] = it }
                documentLocalPath?.let { updates["documentLocalPath"] = it }
                cleanNotes?.let { updates["notes"] = it }
                batch.update(shopCol("products").document(prodId), updates)
                resultingProduct = existingProd.copy(
                    availableKg = newKg,
                    purchasePricePerKg = purchasePricePerKg,
                    sellingPricePerKg = sellingPricePerKg,
                    purchaseDateMs = purchaseDateMs,
                    supplierName = cleanSupplier ?: existingProd.supplierName,
                    imageLocalPath = imageLocalPath ?: existingProd.imageLocalPath,
                    invoiceLocalPath = invoiceLocalPath ?: existingProd.invoiceLocalPath,
                    documentLocalPath = documentLocalPath ?: existingProd.documentLocalPath,
                    notes = cleanNotes ?: existingProd.notes
                )
            }

            val purchasePayload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "productId" to prodId,
                "fruitName" to cleanNameEn,
                "quantityKg" to quantityKg,
                "purchasePricePerKg" to purchasePricePerKg,
                "totalCost" to (quantityKg * purchasePricePerKg),
                "supplierName" to cleanSupplier,
                "purchaseDateMs" to purchaseDateMs,
                "invoiceLocalPath" to invoiceLocalPath,
                "documentLocalPath" to documentLocalPath,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(shopCol("purchases").document(purchaseId), purchasePayload)

            val movPayload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "productId" to prodId,
                "fruitName" to cleanNameEn,
                "movementType" to "PURCHASE",
                "quantityDeltaKg" to quantityKg,
                "previousKg" to prevKg,
                "newKg" to newKg,
                "referenceId" to purchaseId,
                "note" to (cleanSupplier?.let { "Stock from $it" } ?: "Purchased $quantityKg KG"),
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(shopCol("stock_movements").document(movId), movPayload)

            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(resultingProduct)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/products")
            Result.failure(e)
        }
    }

    suspend fun adjustStock(
        productId: String,
        movementType: String, // RETURN, ADJUSTMENT, WASTAGE
        deltaKg: Double,
        note: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val prodRef = shopCol("products").document(productId)
            val movId = "mov_${UUID.randomUUID().toString().replace("-", "").take(14)}"

            val snap = OfflineSyncMonitor.getCacheFirst(prodRef, online)
            val product = snap.toObject(ProductEntity::class.java)
                ?: return Result.failure(IllegalStateException("Product not found."))
            val newKg = product.availableKg + deltaKg
            if (newKg < 0.0) {
                return Result.failure(IllegalStateException("Stock cannot go below 0 KG (available: ${product.availableKg} KG)."))
            }

            val batch = db.batch()
            batch.update(
                prodRef,
                mapOf(
                    "availableKg" to newKg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                shopCol("stock_movements").document(movId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "productId" to productId,
                    "fruitName" to product.nameEn,
                    "movementType" to movementType,
                    "quantityDeltaKg" to deltaKg,
                    "previousKg" to product.availableKg,
                    "newKg" to newKg,
                    "note" to note.ifBlank { movementType },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId/products/$productId")
            Result.failure(e)
        }
    }

    suspend fun updateProductInfo(
        productId: String,
        purchasePricePerKg: Double,
        sellingPricePerKg: Double,
        lowStockThresholdKg: Double
    ): Result<Unit> {
        return try {
            requireUid()
            require(purchasePricePerKg >= 0 && sellingPricePerKg >= 0 && lowStockThresholdKg >= 0)
            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                shopCol("products").document(productId).update(
                    mapOf(
                        "purchasePricePerKg" to purchasePricePerKg,
                        "sellingPricePerKg" to sellingPricePerKg,
                        "lowStockThresholdKg" to lowStockThresholdKg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                isOnlineProvider()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId/products/$productId")
            Result.failure(e)
        }
    }

    suspend fun completeSale(
        cartItems: List<CartItem>,
        discount: Double,
        paymentOption: PaymentOption,
        customPaidAmount: Double,
        selectedCustomer: CustomerEntity?,
        newCustomerName: String?,
        newCustomerPhone: String?,
        saveNewCustomer: Boolean
    ): Result<Pair<InvoiceRecord, List<SaleItemRecord>>> {
        return try {
            val uid = requireUid()
            require(cartItems.isNotEmpty()) { "Add at least one fruit to the cart." }
            require(discount >= 0.0) { "Discount cannot be negative." }
            cartItems.forEach { item ->
                require(item.quantityKg > 0.0) { "Quantity for ${item.product.nameEn} must be positive." }
                require(item.sellingPricePerKg >= 0.0) { "Selling price cannot be negative." }
            }

            val subtotal = cartItems.sumOf { it.lineTotal }
            val grandTotal = (subtotal - discount).coerceAtLeast(0.0)
            val paidAmount = when (paymentOption) {
                PaymentOption.FULL -> grandTotal
                PaymentOption.DUE -> 0.0
                PaymentOption.PARTIAL -> customPaidAmount.coerceIn(0.0, grandTotal)
            }
            val dueAmount = (grandTotal - paidAmount).coerceAtLeast(0.0)
            val paymentStatus = when {
                dueAmount <= 0.01 -> "FULL"
                paidAmount <= 0.01 -> "DUE"
                else -> "PARTIAL"
            }

            if (dueAmount > 0.01 && selectedCustomer == null && (newCustomerName.isNullOrBlank() || newCustomerPhone.isNullOrBlank())) {
                return Result.failure(IllegalArgumentException("Customer name and phone are required for Due or Partial payments."))
            }

            val nowMs = System.currentTimeMillis()
            val dateCode = SimpleDateFormat("yyMMdd", Locale.US).format(Date(nowMs))
            val invoiceNumber = "INV-$dateCode-${(1000..9999).random()}"
            val saleId = "sal_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val invoiceId = "inv_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val online = isOnlineProvider()

            // 1. Cache-first reads so offline & online sales never fail waiting on transactions
            val productSnapshots = cartItems.map { item ->
                val ref = shopCol("products").document(item.product.id)
                val snap = runCatching { OfflineSyncMonitor.getCacheFirst(ref, online) }.getOrNull()
                val fresh = snap?.toObject(ProductEntity::class.java) ?: item.product
                if (fresh.availableKg < item.quantityKg) {
                    return Result.failure(
                        IllegalStateException("Insufficient stock for ${fresh.nameEn}: ${fresh.availableKg} KG available.")
                    )
                }
                ref to fresh
            }

            val settingsSnap = runCatching {
                OfflineSyncMonitor.getCacheFirst(shopCol("shop_settings").document("profile"), online)
            }.getOrNull()
            val settings = if (settingsSnap?.exists() == true) settingsSnap.toObject(ShopSettings::class.java) else null
            val shopSnap = runCatching {
                OfflineSyncMonitor.getCacheFirst(db.collection("shops").document(shopId), online)
            }.getOrNull()
            val shopName = settings?.shopName ?: shopSnap?.getString("shopName") ?: "Smart Fruit Shop"
            val shopPhone = settings?.phone ?: shopSnap?.getString("phone") ?: ""
            val shopAddress = settings?.address

            var existingCustomer: CustomerEntity? = selectedCustomer
            if (selectedCustomer != null) {
                val custSnap = runCatching {
                    OfflineSyncMonitor.getCacheFirst(shopCol("customers").document(selectedCustomer.id), online)
                }.getOrNull()
                existingCustomer = custSnap?.toObject(CustomerEntity::class.java) ?: selectedCustomer
            }

            // 2. Determine customer linkage
            val cleanCustName = selectedCustomer?.name ?: newCustomerName?.trim()?.takeIf { it.isNotBlank() }
            val cleanCustPhone = selectedCustomer?.phone ?: newCustomerPhone?.trim()?.takeIf { it.isNotBlank() }?.let { PasswordHasher.normalizePhone(it) }
            val shouldSaveCustomer = selectedCustomer != null || (saveNewCustomer && !cleanCustName.isNullOrBlank() && !cleanCustPhone.isNullOrBlank()) || (dueAmount > 0.01)
            val customerId: String? = when {
                selectedCustomer != null -> selectedCustomer.id
                shouldSaveCustomer -> "cus_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                else -> null
            }

            // 3. Atomic WriteBatch (queues offline immediately and auto-syncs to Firebase when online)
            val batch = db.batch()
            productSnapshots.forEachIndexed { index, (ref, fresh) ->
                val item = cartItems[index]
                val newKg = (fresh.availableKg - item.quantityKg).coerceAtLeast(0.0)
                batch.update(
                    ref,
                    mapOf(
                        "availableKg" to newKg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val movId = "mov_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                batch.set(
                    shopCol("stock_movements").document(movId),
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "productId" to fresh.id,
                        "fruitName" to fresh.nameEn,
                        "movementType" to "SALE",
                        "quantityDeltaKg" to -item.quantityKg,
                        "previousKg" to fresh.availableKg,
                        "newKg" to newKg,
                        "referenceId" to saleId,
                        "note" to "Sold #$invoiceNumber",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val salePayload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "invoiceNumber" to invoiceNumber,
                "customerId" to customerId,
                "customerName" to cleanCustName,
                "customerPhone" to cleanCustPhone,
                "subtotal" to subtotal,
                "discount" to discount,
                "grandTotal" to grandTotal,
                "paidAmount" to paidAmount,
                "dueAmount" to dueAmount,
                "paymentStatus" to paymentStatus,
                "itemCount" to cartItems.size,
                "saleDateMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(shopCol("sales").document(saleId), salePayload)

            val createdItems = mutableListOf<SaleItemRecord>()
            productSnapshots.forEachIndexed { idx, (_, fresh) ->
                val item = cartItems[idx]
                val saleItemId = "si_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                batch.set(
                    shopCol("sale_items").document(saleItemId),
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "saleId" to saleId,
                        "productId" to fresh.id,
                        "fruitNameEn" to fresh.nameEn,
                        "fruitNameBn" to fresh.nameBn,
                        "quantityKg" to item.quantityKg,
                        "unitPricePerKg" to item.sellingPricePerKg,
                        "purchasePricePerKg" to fresh.purchasePricePerKg,
                        "lineTotal" to item.lineTotal,
                        "saleDateMs" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                createdItems.add(
                    SaleItemRecord(
                        id = saleItemId,
                        ownerAuthUid = uid,
                        shopId = shopId,
                        saleId = saleId,
                        productId = fresh.id,
                        fruitNameEn = fresh.nameEn,
                        fruitNameBn = fresh.nameBn,
                        quantityKg = item.quantityKg,
                        unitPricePerKg = item.sellingPricePerKg,
                        purchasePricePerKg = fresh.purchasePricePerKg,
                        lineTotal = item.lineTotal,
                        saleDateMs = nowMs
                    )
                )
            }

            val invoicePayload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "saleId" to saleId,
                "invoiceNumber" to invoiceNumber,
                "shopName" to shopName,
                "shopPhone" to shopPhone.ifBlank { "N/A" },
                "shopAddress" to shopAddress?.takeIf { it.isNotBlank() },
                "customerName" to cleanCustName,
                "customerPhone" to cleanCustPhone,
                "subtotal" to subtotal,
                "discount" to discount,
                "paidAmount" to paidAmount,
                "dueAmount" to dueAmount,
                "grandTotal" to grandTotal,
                "issuedAtMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(shopCol("invoices").document(invoiceId), invoicePayload)

            if (customerId != null && !cleanCustName.isNullOrBlank() && !cleanCustPhone.isNullOrBlank()) {
                val custRef = shopCol("customers").document(customerId)
                if (existingCustomer != null) {
                    batch.update(
                        custRef,
                        mapOf(
                            "totalPurchases" to (existingCustomer.totalPurchases + grandTotal),
                            "totalPaid" to (existingCustomer.totalPaid + paidAmount),
                            "remainingDue" to (existingCustomer.remainingDue + dueAmount),
                            "lastPurchaseDateMs" to nowMs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        custRef,
                        mapOf(
                            "ownerAuthUid" to uid,
                            "shopId" to shopId,
                            "name" to cleanCustName,
                            "phone" to cleanCustPhone,
                            "totalPurchases" to grandTotal,
                            "totalPaid" to paidAmount,
                            "remainingDue" to dueAmount,
                            "lastPurchaseDateMs" to nowMs,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (paidAmount > 0.0) {
                    val payId = "pay_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                    batch.set(
                        shopCol("customer_payments").document(payId),
                        mapOf(
                            "ownerAuthUid" to uid,
                            "shopId" to shopId,
                            "customerId" to customerId,
                            "customerName" to cleanCustName,
                            "saleId" to saleId,
                            "amount" to paidAmount,
                            "note" to "Payment at sale #$invoiceNumber",
                            "paymentDateMs" to nowMs,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)

            val invRecord = InvoiceRecord(
                id = invoiceId,
                ownerAuthUid = uid,
                shopId = shopId,
                saleId = saleId,
                invoiceNumber = invoiceNumber,
                shopName = shopName,
                shopPhone = shopPhone.ifBlank { "N/A" },
                shopAddress = shopAddress,
                customerName = cleanCustName,
                customerPhone = cleanCustPhone,
                subtotal = subtotal,
                discount = discount,
                paidAmount = paidAmount,
                dueAmount = dueAmount,
                grandTotal = grandTotal,
                issuedAtMs = nowMs
            )
            Result.success(invRecord to createdItems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "shops/$shopId/sales")
            Result.failure(e)
        }
    }

    suspend fun addCustomer(name: String, rawPhone: String, notes: String?): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanName = name.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            require(cleanName.isNotBlank()) { "Customer name is required." }
            require(cleanPhone.length in 6..25) { "Valid phone number is required." }
            val custId = "cus_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "name" to cleanName,
                "phone" to cleanPhone,
                "totalPurchases" to 0.0,
                "totalPaid" to 0.0,
                "remainingDue" to 0.0,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(shopCol("customers").document(custId).set(payload), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/customers")
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(customerId: String, name: String, rawPhone: String, notes: String?): Result<Unit> {
        return try {
            requireUid()
            val cleanName = name.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            require(cleanName.isNotBlank()) { "Customer name is required." }
            require(cleanPhone.length in 6..25) { "Valid phone number is required." }
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!notes.isNullOrBlank()) updates["notes"] = notes.trim()
            OfflineSyncMonitor.awaitWriteOrQueueOffline(shopCol("customers").document(customerId).update(updates), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId/customers/$customerId")
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> {
        return try {
            requireUid()
            if (customer.remainingDue > 0.01) {
                return Result.failure(IllegalStateException("Cannot delete a customer with pending due (BDT ${customer.remainingDue}). Receive payment first."))
            }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(shopCol("customers").document(customer.id).delete(), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shops/$shopId/customers/${customer.id}")
            Result.failure(e)
        }
    }

    suspend fun receiveCustomerDuePayment(
        customerId: String,
        amount: Double,
        note: String?
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            require(amount > 0.0) { "Payment amount must be greater than 0." }
            val custRef = shopCol("customers").document(customerId)
            val payId = "pay_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val nowMs = System.currentTimeMillis()

            val custSnap = OfflineSyncMonitor.getCacheFirst(custRef, online)
            val customer = custSnap.toObject(CustomerEntity::class.java)
                ?: return Result.failure(IllegalStateException("Customer not found."))
            if (amount > customer.remainingDue + 0.01) {
                return Result.failure(IllegalStateException("Payment exceeds remaining due (${customer.remainingDue})."))
            }

            val dueSales = OfflineSyncMonitor.queryCacheFirst(
                shopCol("sales")
                    .whereEqualTo("ownerAuthUid", uid)
                    .whereEqualTo("customerId", customerId),
                online
            )
                .toObjects(SaleRecord::class.java)
                .filter { it.dueAmount > 0.01 }
                .sortedBy { it.saleDateMs }

            val batch = db.batch()
            val newPaid = customer.totalPaid + amount
            val newDue = (customer.remainingDue - amount).coerceAtLeast(0.0)
            batch.update(
                custRef,
                mapOf(
                    "totalPaid" to newPaid,
                    "remainingDue" to newDue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            var remainingToApply = amount
            dueSales.forEach { sale ->
                if (remainingToApply > 0.01 && sale.dueAmount > 0.01) {
                    val applied = minOf(remainingToApply, sale.dueAmount)
                    val updatedSalePaid = sale.paidAmount + applied
                    val updatedSaleDue = (sale.dueAmount - applied).coerceAtLeast(0.0)
                    val updatedStatus = if (updatedSaleDue <= 0.01) "FULL" else "PARTIAL"
                    batch.update(
                        shopCol("sales").document(sale.id),
                        mapOf(
                            "paidAmount" to updatedSalePaid,
                            "dueAmount" to updatedSaleDue,
                            "paymentStatus" to updatedStatus
                        )
                    )
                    remainingToApply -= applied
                }
            }

            val paymentPayload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "customerId" to customerId,
                "customerName" to customer.name,
                "amount" to amount,
                "note" to note?.trim()?.takeIf { it.isNotBlank() },
                "paymentDateMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(shopCol("customer_payments").document(payId), paymentPayload)

            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId/customers/$customerId")
            Result.failure(e)
        }
    }

    suspend fun addExpense(
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        expenseDateMs: Long,
        description: String?,
        receiptLocalPath: String?
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(title.isNotBlank()) { "Expense title is required." }
            require(amount > 0.0) { "Amount must be greater than 0." }
            val expId = "exp_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val payload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "title" to title.trim(),
                "amount" to amount,
                "categoryId" to categoryId,
                "categoryName" to categoryName,
                "expenseDateMs" to expenseDateMs,
                "description" to description?.trim()?.takeIf { it.isNotBlank() },
                "receiptLocalPath" to receiptLocalPath,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(shopCol("expenses").document(expId).set(payload), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/expenses")
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        return try {
            requireUid()
            OfflineSyncMonitor.awaitWriteOrQueueOffline(shopCol("expenses").document(expenseId).delete(), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shops/$shopId/expenses/$expenseId")
            Result.failure(e)
        }
    }

    suspend fun addCustomExpenseCategory(name: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val clean = name.trim()
            require(clean.isNotBlank()) { "Category name is required." }
            val catId = "cat_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                shopCol("expense_categories").document(catId).set(
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "name" to clean,
                        "defaultFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ),
                isOnlineProvider()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/expense_categories")
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(
        shopName: String,
        ownerName: String,
        rawPhone: String,
        address: String?,
        businessInfo: String?,
        logoLocalPath: String?
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val cleanShop = shopName.trim()
            val cleanOwner = ownerName.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            require(cleanShop.isNotBlank()) { "Shop name is required." }
            require(cleanOwner.isNotBlank()) { "Owner name is required." }
            require(cleanPhone.length in 6..25) { "Valid phone number is required." }

            val shopRef = db.collection("shops").document(shopId)
            val shopSnap = OfflineSyncMonitor.getCacheFirst(shopRef, online)
            val oldPhone = shopSnap.getString("phone").orEmpty()
            val userSnap = OfflineSyncMonitor.queryCacheFirst(
                db.collection("users")
                    .whereEqualTo("ownerAuthUid", uid)
                    .whereEqualTo("shopId", shopId),
                online
            )
            val userDocId = userSnap.toObjects(ShopUser::class.java)
                .firstOrNull { it.role == "OWNER" }
                ?.id

            val settingsRef = shopCol("shop_settings").document("profile")
            val existingSettings = OfflineSyncMonitor.getCacheFirst(settingsRef, online)

            val batch = db.batch()
            if (cleanPhone != oldPhone) {
                val newPhoneSnap = OfflineSyncMonitor.getCacheFirst(
                    db.collection("phone_registry").document(cleanPhone),
                    online
                )
                if (newPhoneSnap.exists()) {
                    return Result.failure(IllegalStateException("This phone number is already registered with another shop."))
                }
                if (oldPhone.isNotBlank()) {
                    batch.delete(db.collection("phone_registry").document(oldPhone))
                }
                batch.set(
                    db.collection("phone_registry").document(cleanPhone),
                    mapOf(
                        "phone" to cleanPhone,
                        "shopId" to shopId,
                        "ownerAuthUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (existingSettings.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                address?.trim()?.takeIf { it.isNotBlank() }?.let { updates["address"] = it }
                businessInfo?.trim()?.takeIf { it.isNotBlank() }?.let { updates["businessInfo"] = it }
                logoLocalPath?.let { updates["logoLocalPath"] = it }
                batch.update(settingsRef, updates)
            } else {
                val payload = mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "address" to address?.trim()?.takeIf { it.isNotBlank() },
                    "businessInfo" to businessInfo?.trim()?.takeIf { it.isNotBlank() },
                    "logoLocalPath" to logoLocalPath,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(settingsRef, payload)
            }

            val shopUpdates = mutableMapOf<String, Any>(
                "shopName" to cleanShop,
                "ownerName" to cleanOwner,
                "phone" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            address?.trim()?.takeIf { it.isNotBlank() }?.let { shopUpdates["address"] = it }
            businessInfo?.trim()?.takeIf { it.isNotBlank() }?.let { shopUpdates["businessInfo"] = it }
            batch.update(shopRef, shopUpdates)

            if (userDocId != null) {
                batch.update(
                    db.collection("users").document(userDocId),
                    mapOf(
                        "ownerName" to cleanOwner,
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/$shopId/shop_settings/profile")
            Result.failure(e)
        }
    }

    suspend fun addShopPartner(
        name: String,
        rawPhone: String,
        password: String
    ): Result<ShopPartner> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val cleanName = name.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            require(cleanName.isNotBlank()) { "Partner name is required." }
            require(cleanPhone.length in 6..25) { "Enter a valid phone number." }
            require(password.length >= 6) { "Password must be at least 6 characters." }

            val phoneDoc = OfflineSyncMonitor.getCacheFirst(db.collection("phone_registry").document(cleanPhone), online)
            if (phoneDoc.exists()) {
                return Result.failure(IllegalStateException("This phone number is already registered."))
            }

            val hashResult = PasswordHasher.hashPassword(password)
            val partnerId = "prt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val userId = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            val batch = db.batch()
            batch.set(
                db.collection("phone_registry").document(cleanPhone),
                mapOf(
                    "phone" to cleanPhone,
                    "shopId" to shopId,
                    "ownerAuthUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(userId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "ownerName" to cleanName,
                    "phone" to cleanPhone,
                    "role" to "PARTNER",
                    "passwordHash" to hashResult.hash,
                    "passwordSalt" to hashResult.salt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                shopCol("partners").document(partnerId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "userId" to userId,
                    "passwordHash" to hashResult.hash,
                    "passwordSalt" to hashResult.salt,
                    "activeFlag" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)

            Result.success(
                ShopPartner(
                    id = partnerId,
                    ownerAuthUid = uid,
                    shopId = shopId,
                    name = cleanName,
                    phone = cleanPhone,
                    userId = userId,
                    passwordHash = hashResult.hash,
                    passwordSalt = hashResult.salt,
                    activeFlag = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/partners")
            Result.failure(e)
        }
    }

    suspend fun removeShopPartner(partner: ShopPartner): Result<Unit> {
        return try {
            requireUid()
            val online = isOnlineProvider()
            val shopSnap = OfflineSyncMonitor.getCacheFirst(db.collection("shops").document(shopId), online)
            val ownerPhone = shopSnap.getString("phone").orEmpty()

            val batch = db.batch()
            batch.delete(shopCol("partners").document(partner.id))
            if (partner.userId.isNotBlank()) {
                batch.delete(db.collection("users").document(partner.userId))
            }
            if (partner.phone.isNotBlank() && partner.phone != ownerPhone) {
                batch.delete(db.collection("phone_registry").document(partner.phone))
            }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "shops/$shopId/partners/${partner.id}")
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        senderId: String,
        senderName: String,
        senderRole: String,
        messageType: String,
        textContent: String? = null,
        mediaBase64: String? = null,
        mediaLocalPath: String? = null,
        audioDurationMs: Long? = null
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val cleanSenderName = senderName.trim().ifBlank { "Shop Member" }.take(100)
            val cleanRole = if (senderRole == "PARTNER") "PARTNER" else "OWNER"
            val cleanType = when (messageType) {
                "PHOTO", "AUDIO" -> messageType
                else -> "TEXT"
            }
            val cleanText = textContent?.trim()?.takeIf { it.isNotBlank() }?.take(2000)
            if (cleanType == "TEXT" && cleanText == null) {
                return Result.failure(IllegalArgumentException("Message text cannot be empty."))
            }
            if (mediaBase64 != null && mediaBase64.length > 700_000) {
                return Result.failure(IllegalArgumentException("Attachment is too large. Please keep audio shorter or use a smaller photo."))
            }

            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val nowMs = System.currentTimeMillis().coerceAtLeast(1L)
            val payload = mapOf(
                "ownerAuthUid" to uid,
                "shopId" to shopId,
                "senderId" to senderId.ifBlank { "owner" }.take(128),
                "senderName" to cleanSenderName,
                "senderRole" to cleanRole,
                "messageType" to cleanType,
                "textContent" to cleanText,
                "mediaBase64" to mediaBase64,
                "mediaLocalPath" to mediaLocalPath?.take(350),
                "audioDurationMs" to audioDurationMs?.coerceIn(0L, 600_000L),
                "sentAtMs" to nowMs,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                shopCol("chat_messages").document(msgId).set(payload),
                isOnlineProvider()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops/$shopId/chat_messages")
            Result.failure(e)
        }
    }
}
