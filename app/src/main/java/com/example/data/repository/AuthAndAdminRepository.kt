package com.example.data.repository

import com.example.data.model.AdminMeta
import com.example.data.model.AdminProfile
import com.example.data.model.FruitCatalog
import com.example.data.model.Shop
import com.example.data.model.ShopUser
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionSettings
import com.example.security.PasswordHasher
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val isOnlineProvider: () -> Boolean = { true }
) {
    fun currentAuthUid(): String? = auth.currentUser?.uid

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google authentication required before accessing cloud database.")
    }

    fun observeAdminMeta(): Flow<AdminMeta?> {
        return db.collection("app_config").document("admin_meta")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AdminMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, "app_config/admin_meta")
                emit(null)
            }
    }

    fun observeSubscriptionSettings(): Flow<SubscriptionSettings> {
        return db.collection("app_config").document("subscription_settings")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(SubscriptionSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SubscriptionSettings()
                } else {
                    SubscriptionSettings()
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, "app_config/subscription_settings")
                emit(SubscriptionSettings())
            }
    }

    fun observeShop(shopId: String): Flow<Shop?> {
        if (shopId.isBlank()) return kotlinx.coroutines.flow.flowOf(null)
        return db.collection("shops").document(shopId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, "shops/$shopId")
                throw error
            }
    }

    fun observeAllShops(): Flow<List<Shop>> {
        return db.collection("shops")
            .snapshots()
            .map { snap -> snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "shops")
                throw error
            }
    }

    fun observeAllSubscriptionRequests(): Flow<List<SubscriptionRequest>> {
        return db.collection("subscription_requests")
            .snapshots()
            .map { snap -> snap.toObjects(SubscriptionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "subscription_requests")
                throw error
            }
    }

    fun observeAllSubscriptions(): Flow<List<SubscriptionRecord>> {
        return db.collection("subscriptions")
            .snapshots()
            .map { snap -> snap.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "subscriptions")
                throw error
            }
    }

    fun observeOwnerShops(): Flow<List<Shop>> {
        val uid = auth.currentUser?.uid ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("shops")
            .whereEqualTo("ownerAuthUid", uid)
            .snapshots()
            .map { snap -> snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "shops")
                throw error
            }
    }

    suspend fun registerShop(
        ownerName: String,
        rawPhone: String,
        shopName: String,
        password: String
    ): Result<Shop> {
        return try {
            val uid = requireUid()
            val cleanOwner = ownerName.trim()
            val cleanShop = shopName.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            require(cleanOwner.isNotBlank()) { "Owner name is required." }
            require(cleanShop.isNotBlank()) { "Shop name is required." }
            require(cleanPhone.length in 6..20) { "Enter a valid phone number." }
            require(password.length >= 6) { "Password must be at least 6 characters." }

            val online = isOnlineProvider()
            val phoneDoc = OfflineSyncMonitor.getCacheFirst(db.collection("phone_registry").document(cleanPhone), online)
            if (phoneDoc.exists()) {
                return Result.failure(IllegalStateException("This phone number is already registered with a shop."))
            }

            val settingsSnap = OfflineSyncMonitor.getCacheFirst(db.collection("app_config").document("subscription_settings"), online)
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(SubscriptionSettings::class.java) ?: SubscriptionSettings()
            } else {
                SubscriptionSettings()
            }

            val hashResult = PasswordHasher.hashPassword(password)
            val nowMs = System.currentTimeMillis()
            val shopId = "shop_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val userId = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val reqId = "req_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"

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
                db.collection("shops").document(shopId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "subscriptionStatus" to "PENDING",
                    "subscriptionFeeBdt" to settings.subscriptionFeeBdt,
                    "registrationDate" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(userId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "role" to "OWNER",
                    "passwordHash" to hashResult.hash,
                    "passwordSalt" to hashResult.salt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("subscription_requests").document(reqId),
                mapOf(
                    "shopId" to shopId,
                    "ownerAuthUid" to uid,
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "feeBdt" to settings.subscriptionFeeBdt,
                    "contactPhone" to settings.contactPhone,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("shops").document(shopId).collection("shop_settings").document("profile"),
                mapOf(
                    "ownerAuthUid" to uid,
                    "shopId" to shopId,
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to cleanPhone,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            FruitCatalog.DEFAULT_EXPENSE_CATEGORIES.forEachIndexed { idx, catName ->
                val catId = "cat_def_${idx + 1}"
                batch.set(
                    db.collection("shops").document(shopId).collection("expense_categories").document(catId),
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "name" to catName,
                        "defaultFlag" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            FruitCatalog.DEFAULT_FRUITS.forEach { fruit ->
                batch.set(
                    db.collection("shops").document(shopId).collection("fruits").document(fruit.id),
                    mapOf(
                        "ownerAuthUid" to uid,
                        "shopId" to shopId,
                        "nameEn" to fruit.nameEn,
                        "nameBn" to fruit.nameBn,
                        "category" to fruit.category,
                        "emoji" to fruit.emoji,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "ownerAuthUid" to uid,
                    "actorRole" to "OWNER",
                    "shopId" to shopId,
                    "action" to "SHOP_REGISTERED",
                    "details" to "Registered $cleanShop ($cleanPhone) with PENDING subscription",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)

            Result.success(
                Shop(
                    id = shopId,
                    ownerAuthUid = uid,
                    shopName = cleanShop,
                    ownerName = cleanOwner,
                    phone = cleanPhone,
                    subscriptionStatus = "PENDING",
                    subscriptionFeeBdt = settings.subscriptionFeeBdt,
                    registrationDate = nowMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "shops")
            Result.failure(e)
        }
    }

    suspend fun loginShop(
        ownerName: String,
        rawPhone: String,
        password: String
    ): Result<Shop> {
        return loginShopWithUser(ownerName, rawPhone, password).map { it.first }
    }

    suspend fun loginShopWithUser(
        ownerName: String,
        rawPhone: String,
        password: String
    ): Result<Pair<Shop, ShopUser>> {
        return try {
            val uid = requireUid()
            val cleanOwner = ownerName.trim()
            val cleanPhone = PasswordHasher.normalizePhone(rawPhone)
            if (cleanOwner.isBlank() || cleanPhone.isBlank() || password.isBlank()) {
                return Result.failure(IllegalArgumentException("Enter name, phone number, and password."))
            }

            val online = isOnlineProvider()
            val querySnap = OfflineSyncMonitor.queryCacheFirst(
                db.collection("users")
                    .whereEqualTo("ownerAuthUid", uid)
                    .whereEqualTo("phone", cleanPhone),
                online
            )

            val matchedUser = querySnap.toObjects(ShopUser::class.java).firstOrNull()
                ?: return Result.failure(IllegalStateException("No shop or partner account found for phone $cleanPhone."))

            if (!matchedUser.ownerName.equals(cleanOwner, ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Name does not match our records."))
            }

            if (!PasswordHasher.verifyPassword(password, matchedUser.passwordHash, matchedUser.passwordSalt)) {
                return Result.failure(IllegalArgumentException("Incorrect password."))
            }

            val shopRef = db.collection("shops").document(matchedUser.shopId)
            val shopSnap = OfflineSyncMonitor.getCacheFirst(shopRef, online)
            val shop = shopSnap.toObject(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Shop record missing."))

            // Enforce subscription expiry check
            val expiry = shop.subscriptionExpiryDate
            val finalShop = if (shop.subscriptionStatus == "ACTIVE" && expiry != null && System.currentTimeMillis() > expiry) {
                OfflineSyncMonitor.awaitWriteOrQueueOffline(
                    shopRef.update(
                        mapOf(
                            "subscriptionStatus" to "EXPIRED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ),
                    online
                )
                shop.copy(subscriptionStatus = "EXPIRED")
            } else {
                shop
            }

            Result.success(finalShop to matchedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users")
            Result.failure(e)
        }
    }

    suspend fun markShopExpiredIfNeeded(shop: Shop): Shop {
        val expiry = shop.subscriptionExpiryDate ?: return shop
        if (shop.subscriptionStatus == "ACTIVE" && System.currentTimeMillis() > expiry) {
            try {
                OfflineSyncMonitor.awaitWriteOrQueueOffline(
                    db.collection("shops").document(shop.id)
                        .update(
                            mapOf(
                                "subscriptionStatus" to "EXPIRED",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ),
                    isOnlineProvider()
                )
                return shop.copy(subscriptionStatus = "EXPIRED")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "shops/${shop.id}")
            }
        }
        return shop
    }

    suspend fun setupFirstAdmin(email: String, password: String): Result<AdminProfile> {
        return try {
            val uid = requireUid()
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Enter a valid admin email address." }
            require(password.length >= 6) { "Admin password must be at least 6 characters." }

            val online = isOnlineProvider()
            val metaSnap = OfflineSyncMonitor.getCacheFirst(db.collection("app_config").document("admin_meta"), online)
            if (metaSnap.exists()) {
                return Result.failure(IllegalStateException("Admin account is already configured. Please log in."))
            }

            val hashResult = PasswordHasher.hashPassword(password)
            val batch = db.batch()
            batch.set(
                db.collection("app_config").document("admin_meta"),
                mapOf(
                    "bootstrapped" to true,
                    "adminAuthUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admins").document(uid),
                mapOf(
                    "authUid" to uid,
                    "email" to cleanEmail,
                    "name" to "Administrator",
                    "passwordHash" to hashResult.hash,
                    "passwordSalt" to hashResult.salt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)

            // Initialize default subscription settings
            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                db.collection("app_config").document("subscription_settings")
                    .set(
                        mapOf(
                            "subscriptionFeeBdt" to 1000.0,
                            "contactPhone" to "01634391327",
                            "durationDays" to 365,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ),
                online
            )

            Result.success(
                AdminProfile(
                    id = uid,
                    authUid = uid,
                    email = cleanEmail,
                    name = "Administrator"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admins")
            Result.failure(e)
        }
    }

    suspend fun loginAdmin(email: String, password: String): Result<AdminProfile> {
        return try {
            val uid = requireUid()
            val cleanEmail = email.trim().lowercase()
            val adminSnap = OfflineSyncMonitor.getCacheFirst(db.collection("admins").document(uid), isOnlineProvider())
            if (!adminSnap.exists()) {
                return Result.failure(IllegalStateException("This Google account is not registered as the Admin."))
            }
            val profile = adminSnap.toObject(AdminProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Admin profile not found."))

            if (!profile.email.equals(cleanEmail, ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Admin email does not match."))
            }
            if (!PasswordHasher.verifyPassword(password, profile.passwordHash, profile.passwordSalt)) {
                return Result.failure(IllegalArgumentException("Incorrect admin password."))
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins")
            Result.failure(e)
        }
    }

    suspend fun getAdminProfile(): Result<AdminProfile> {
        return try {
            val uid = requireUid()
            val snap = OfflineSyncMonitor.getCacheFirst(db.collection("admins").document(uid), isOnlineProvider())
            val profile = snap.toObject(AdminProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Admin profile not found."))
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins")
            Result.failure(e)
        }
    }

    suspend fun updateAdminProfileAndPassword(
        name: String,
        email: String,
        newPassword: String?
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val ref = db.collection("admins").document(uid)
            val snap = OfflineSyncMonitor.getCacheFirst(ref, online)
            val current = snap.toObject(AdminProfile::class.java)
                ?: return Result.failure(IllegalStateException("Admin profile not found."))

            val updates = mutableMapOf<String, Any>(
                "name" to name.trim().ifBlank { current.name },
                "email" to email.trim().lowercase().ifBlank { current.email },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newPassword.isNullOrBlank()) {
                require(newPassword.length >= 6) { "New password must be at least 6 characters." }
                val hashed = PasswordHasher.hashPassword(newPassword)
                updates["passwordHash"] = hashed.hash
                updates["passwordSalt"] = hashed.salt
            }
            OfflineSyncMonitor.awaitWriteOrQueueOffline(ref.update(updates), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "admins")
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionSettings(
        feeBdt: Double,
        contactPhone: String,
        durationDays: Int
    ): Result<Unit> {
        return try {
            requireUid()
            require(feeBdt > 0) { "Subscription fee must be greater than 0." }
            require(contactPhone.trim().length in 6..25) { "Contact phone must be 6-25 characters." }
            require(durationDays in 1..3650) { "Duration must be 1-3650 days." }

            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                db.collection("app_config").document("subscription_settings")
                    .set(
                        mapOf(
                            "subscriptionFeeBdt" to feeBdt,
                            "contactPhone" to contactPhone.trim(),
                            "durationDays" to durationDays,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ),
                isOnlineProvider()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "app_config/subscription_settings")
            Result.failure(e)
        }
    }

    suspend fun approveSubscriptionRequest(
        request: SubscriptionRequest,
        adminNotes: String
    ): Result<Unit> {
        return try {
            val adminUid = requireUid()
            if (request.status != "PENDING") {
                return Result.failure(IllegalStateException("Request has already been processed (${request.status})."))
            }
            val online = isOnlineProvider()
            val settingsSnap = OfflineSyncMonitor.getCacheFirst(db.collection("app_config").document("subscription_settings"), online)
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(SubscriptionSettings::class.java) ?: SubscriptionSettings()
            } else {
                SubscriptionSettings()
            }

            val startMs = System.currentTimeMillis()
            val expiryMs = startMs + settings.durationDays * 24L * 60L * 60L * 1000L
            val subId = "sub_${request.id}"
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            val reqRef = db.collection("subscription_requests").document(request.id)
            val shopRef = db.collection("shops").document(request.shopId)
            val subRef = db.collection("subscriptions").document(subId)
            val logRef = db.collection("audit_logs").document(logId)

            val freshReqSnap = OfflineSyncMonitor.getCacheFirst(reqRef, online)
            val freshStatus = freshReqSnap.getString("status")
            if (freshStatus != null && freshStatus != "PENDING") {
                return Result.failure(IllegalStateException("Request has already been processed ($freshStatus)."))
            }
            val existingSubSnap = OfflineSyncMonitor.getCacheFirst(subRef, online)
            if (existingSubSnap.exists()) {
                return Result.failure(IllegalStateException("Subscription record already created for this request."))
            }

            val batch = db.batch()
            val reqUpdates = mutableMapOf<String, Any>(
                "status" to "APPROVED",
                "reviewedByAdminUid" to adminUid,
                "reviewedAtMs" to startMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) reqUpdates["adminNotes"] = adminNotes.trim()
            batch.update(reqRef, reqUpdates)

            val shopUpdates = mutableMapOf<String, Any>(
                "subscriptionStatus" to "ACTIVE",
                "subscriptionStartDate" to startMs,
                "subscriptionExpiryDate" to expiryMs,
                "subscriptionFeeBdt" to settings.subscriptionFeeBdt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) shopUpdates["adminNotes"] = adminNotes.trim()
            batch.update(shopRef, shopUpdates)

            batch.set(
                subRef,
                mapOf(
                    "shopId" to request.shopId,
                    "ownerAuthUid" to request.ownerAuthUid,
                    "shopName" to request.shopName,
                    "planName" to "Annual Shop Plan (${settings.durationDays}d)",
                    "feeBdt" to settings.subscriptionFeeBdt,
                    "status" to "ACTIVE",
                    "startDateMs" to startMs,
                    "expiryDateMs" to expiryMs,
                    "approvedByAdminUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                logRef,
                mapOf(
                    "ownerAuthUid" to adminUid,
                    "actorRole" to "ADMIN",
                    "shopId" to request.shopId,
                    "action" to "SUBSCRIPTION_APPROVED",
                    "details" to "Approved subscription for ${request.shopName}. Fee: BDT ${settings.subscriptionFeeBdt}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "subscription_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun rejectSubscriptionRequest(
        request: SubscriptionRequest,
        adminNotes: String
    ): Result<Unit> {
        return try {
            val adminUid = requireUid()
            if (request.status != "PENDING") {
                return Result.failure(IllegalStateException("Request already processed."))
            }
            val nowMs = System.currentTimeMillis()
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val batch = db.batch()
            val reqUpdates = mutableMapOf<String, Any>(
                "status" to "REJECTED",
                "reviewedByAdminUid" to adminUid,
                "reviewedAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) reqUpdates["adminNotes"] = adminNotes.trim()
            batch.update(db.collection("subscription_requests").document(request.id), reqUpdates)

            val shopUpdates = mutableMapOf<String, Any>(
                "subscriptionStatus" to "REJECTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNotes.isNotBlank()) shopUpdates["adminNotes"] = adminNotes.trim()
            batch.update(db.collection("shops").document(request.shopId), shopUpdates)

            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "ownerAuthUid" to adminUid,
                    "actorRole" to "ADMIN",
                    "shopId" to request.shopId,
                    "action" to "SUBSCRIPTION_REJECTED",
                    "details" to "Rejected request for ${request.shopName}: $adminNotes",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), isOnlineProvider())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "subscription_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun setShopStatusByAdmin(
        shop: Shop,
        newStatus: String,
        adminNotes: String? = null
    ): Result<Unit> {
        return try {
            val adminUid = requireUid()
            val online = isOnlineProvider()
            val settingsSnap = OfflineSyncMonitor.getCacheFirst(db.collection("app_config").document("subscription_settings"), online)
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(SubscriptionSettings::class.java) ?: SubscriptionSettings()
            } else {
                SubscriptionSettings()
            }
            val nowMs = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "subscriptionStatus" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == "ACTIVE") {
                val currentExpiry = shop.subscriptionExpiryDate ?: 0L
                if (currentExpiry <= nowMs) {
                    updates["subscriptionStartDate"] = nowMs
                    updates["subscriptionExpiryDate"] = nowMs + settings.durationDays * 24L * 60L * 60L * 1000L
                }
            }
            if (!adminNotes.isNullOrBlank()) {
                updates["adminNotes"] = adminNotes.trim()
            }
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val batch = db.batch()
            batch.update(db.collection("shops").document(shop.id), updates)
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "ownerAuthUid" to adminUid,
                    "actorRole" to "ADMIN",
                    "shopId" to shop.id,
                    "action" to "SHOP_STATUS_$newStatus",
                    "details" to "Admin changed ${shop.shopName} status to $newStatus",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "shops/${shop.id}")
            Result.failure(e)
        }
    }

    suspend fun resetShopPasswordByAdmin(shopId: String, newPassword: String): Result<Unit> {
        return try {
            val adminUid = requireUid()
            require(newPassword.length >= 6) { "Password must be at least 6 characters." }
            val online = isOnlineProvider()
            val snap = OfflineSyncMonitor.queryCacheFirst(db.collection("users").whereEqualTo("shopId", shopId), online)
            val allUsers = snap.toObjects(ShopUser::class.java)
            val user = allUsers.firstOrNull { it.role == "OWNER" } ?: allUsers.firstOrNull()
                ?: return Result.failure(IllegalStateException("Owner user account not found for this shop."))

            val hashed = PasswordHasher.hashPassword(newPassword)
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val batch = db.batch()
            batch.update(
                db.collection("users").document(user.id),
                mapOf(
                    "passwordHash" to hashed.hash,
                    "passwordSalt" to hashed.salt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(logId),
                mapOf(
                    "ownerAuthUid" to adminUid,
                    "actorRole" to "ADMIN",
                    "shopId" to shopId,
                    "action" to "ADMIN_PASSWORD_RESET",
                    "details" to "Admin reset password for shop $shopId",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            OfflineSyncMonitor.awaitWriteOrQueueOffline(batch.commit(), online)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    suspend fun requestRenewal(shop: Shop): Result<Unit> {
        return try {
            val uid = requireUid()
            val online = isOnlineProvider()
            val settingsSnap = OfflineSyncMonitor.getCacheFirst(db.collection("app_config").document("subscription_settings"), online)
            val settings = if (settingsSnap.exists()) {
                settingsSnap.toObject(SubscriptionSettings::class.java) ?: SubscriptionSettings()
            } else {
                SubscriptionSettings()
            }
            val reqId = "req_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            OfflineSyncMonitor.awaitWriteOrQueueOffline(
                db.collection("subscription_requests").document(reqId).set(
                    mapOf(
                        "shopId" to shop.id,
                        "ownerAuthUid" to uid,
                        "shopName" to shop.shopName,
                        "ownerName" to shop.ownerName,
                        "phone" to shop.phone,
                        "feeBdt" to settings.subscriptionFeeBdt,
                        "contactPhone" to settings.contactPhone,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ),
                online
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "subscription_requests")
            Result.failure(e)
        }
    }
}
