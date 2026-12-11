package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.Shop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_fruit_session")

data class SavedSession(
    val authUid: String = "",
    val activeShopId: String = "",
    val activeRole: String = "", // "OWNER", "PARTNER", "ADMIN", or ""
    val adminEmail: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorPhone: String = "",
    val cachedShopName: String = "",
    val cachedOwnerName: String = "",
    val cachedShopPhone: String = "",
    val cachedSubscriptionStatus: String = "",
    val cachedExpiryDateMs: Long = 0L
) {
    fun toCachedShopOrNull(): Shop? {
        if (activeShopId.isBlank() || cachedShopName.isBlank()) return null
        return Shop(
            id = activeShopId,
            ownerAuthUid = authUid,
            shopName = cachedShopName,
            ownerName = cachedOwnerName,
            phone = cachedShopPhone,
            subscriptionStatus = cachedSubscriptionStatus.ifBlank { "PENDING" },
            subscriptionExpiryDate = cachedExpiryDateMs.takeIf { it > 0L }
        )
    }
}

class SessionPreferences(private val context: Context) {
    private val keyAuthUid = stringPreferencesKey("active_auth_uid")
    private val keyShopId = stringPreferencesKey("active_shop_id")
    private val keyRole = stringPreferencesKey("active_role")
    private val keyAdminEmail = stringPreferencesKey("active_admin_email")
    private val keyActorId = stringPreferencesKey("active_actor_id")
    private val keyActorName = stringPreferencesKey("active_actor_name")
    private val keyActorPhone = stringPreferencesKey("active_actor_phone")
    private val keyCachedShopName = stringPreferencesKey("cached_shop_name")
    private val keyCachedOwnerName = stringPreferencesKey("cached_owner_name")
    private val keyCachedShopPhone = stringPreferencesKey("cached_shop_phone")
    private val keyCachedSubStatus = stringPreferencesKey("cached_sub_status")
    private val keyCachedExpiryMs = longPreferencesKey("cached_expiry_ms")

    val sessionFlow: Flow<SavedSession> = context.sessionDataStore.data.map { prefs ->
        SavedSession(
            authUid = prefs[keyAuthUid].orEmpty(),
            activeShopId = prefs[keyShopId].orEmpty(),
            activeRole = prefs[keyRole].orEmpty(),
            adminEmail = prefs[keyAdminEmail].orEmpty(),
            actorId = prefs[keyActorId].orEmpty(),
            actorName = prefs[keyActorName].orEmpty(),
            actorPhone = prefs[keyActorPhone].orEmpty(),
            cachedShopName = prefs[keyCachedShopName].orEmpty(),
            cachedOwnerName = prefs[keyCachedOwnerName].orEmpty(),
            cachedShopPhone = prefs[keyCachedShopPhone].orEmpty(),
            cachedSubscriptionStatus = prefs[keyCachedSubStatus].orEmpty(),
            cachedExpiryDateMs = prefs[keyCachedExpiryMs] ?: 0L
        )
    }

    suspend fun saveOwnerSession(
        authUid: String,
        shopId: String,
        ownerName: String = "",
        ownerPhone: String = "",
        shop: Shop? = null
    ) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyAuthUid] = authUid
            prefs[keyShopId] = shopId
            prefs[keyRole] = "OWNER"
            prefs[keyActorId] = "owner"
            if (ownerName.isNotBlank()) prefs[keyActorName] = ownerName
            if (ownerPhone.isNotBlank()) prefs[keyActorPhone] = ownerPhone
            if (shop != null) {
                prefs[keyCachedShopName] = shop.shopName
                prefs[keyCachedOwnerName] = shop.ownerName
                prefs[keyCachedShopPhone] = shop.phone
                prefs[keyCachedSubStatus] = shop.subscriptionStatus
                prefs[keyCachedExpiryMs] = shop.subscriptionExpiryDate ?: 0L
            }
            prefs.remove(keyAdminEmail)
        }
    }

    suspend fun savePartnerSession(
        authUid: String,
        shopId: String,
        partnerId: String,
        partnerName: String,
        partnerPhone: String,
        shop: Shop? = null
    ) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyAuthUid] = authUid
            prefs[keyShopId] = shopId
            prefs[keyRole] = "PARTNER"
            prefs[keyActorId] = partnerId
            prefs[keyActorName] = partnerName
            prefs[keyActorPhone] = partnerPhone
            if (shop != null) {
                prefs[keyCachedShopName] = shop.shopName
                prefs[keyCachedOwnerName] = shop.ownerName
                prefs[keyCachedShopPhone] = shop.phone
                prefs[keyCachedSubStatus] = shop.subscriptionStatus
                prefs[keyCachedExpiryMs] = shop.subscriptionExpiryDate ?: 0L
            }
            prefs.remove(keyAdminEmail)
        }
    }

    suspend fun updateCachedShopSnapshot(shop: Shop) {
        context.sessionDataStore.edit { prefs ->
            if (prefs[keyShopId] == shop.id) {
                prefs[keyCachedShopName] = shop.shopName
                prefs[keyCachedOwnerName] = shop.ownerName
                prefs[keyCachedShopPhone] = shop.phone
                prefs[keyCachedSubStatus] = shop.subscriptionStatus
                prefs[keyCachedExpiryMs] = shop.subscriptionExpiryDate ?: 0L
            }
        }
    }

    suspend fun saveAdminSession(authUid: String, email: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyAuthUid] = authUid
            prefs[keyRole] = "ADMIN"
            prefs[keyAdminEmail] = email
            prefs.remove(keyShopId)
            prefs.remove(keyActorId)
            prefs.remove(keyActorName)
            prefs.remove(keyActorPhone)
            prefs.remove(keyCachedShopName)
            prefs.remove(keyCachedOwnerName)
            prefs.remove(keyCachedShopPhone)
            prefs.remove(keyCachedSubStatus)
            prefs.remove(keyCachedExpiryMs)
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(keyAuthUid)
            prefs.remove(keyShopId)
            prefs.remove(keyRole)
            prefs.remove(keyAdminEmail)
            prefs.remove(keyActorId)
            prefs.remove(keyActorName)
            prefs.remove(keyActorPhone)
            prefs.remove(keyCachedShopName)
            prefs.remove(keyCachedOwnerName)
            prefs.remove(keyCachedShopPhone)
            prefs.remove(keyCachedSubStatus)
            prefs.remove(keyCachedExpiryMs)
        }
    }
}
