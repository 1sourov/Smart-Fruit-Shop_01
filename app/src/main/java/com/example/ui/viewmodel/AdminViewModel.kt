package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Shop
import com.example.data.model.SubscriptionRecord
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionSettings
import com.example.data.model.UiState
import com.example.data.repository.AuthAndAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardStats(
    val totalShops: Int = 0,
    val pendingShops: Int = 0,
    val activeShops: Int = 0,
    val expiredShops: Int = 0,
    val totalRevenueBdt: Double = 0.0,
    val totalRequests: Int = 0
)

class AdminViewModel(
    private val repository: AuthAndAdminRepository
) : ViewModel() {

    val shopsState: StateFlow<UiState<List<Shop>>> = repository.observeAllShops()
        .map<List<Shop>, UiState<List<Shop>>> { list ->
            val now = System.currentTimeMillis()
            val normalized = list.map { shop ->
                if (shop.subscriptionStatus == "ACTIVE" && shop.subscriptionExpiryDate != null && now > shop.subscriptionExpiryDate) {
                    shop.copy(subscriptionStatus = "EXPIRED")
                } else shop
            }.sortedByDescending { it.registrationDate }
            UiState.Success(normalized)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w("AdminVM", "Error observing shops", fsError ?: error)
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load shops."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val requestsState: StateFlow<UiState<List<SubscriptionRequest>>> = repository.observeAllSubscriptionRequests()
        .map<List<SubscriptionRequest>, UiState<List<SubscriptionRequest>>> { list ->
            UiState.Success(list.sortedByDescending { it.createdAt?.seconds ?: 0L })
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load requests."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subscriptionsState: StateFlow<UiState<List<SubscriptionRecord>>> = repository.observeAllSubscriptions()
        .map<List<SubscriptionRecord>, UiState<List<SubscriptionRecord>>> { list ->
            UiState.Success(list.sortedByDescending { it.startDateMs })
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load subscriptions."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subscriptionSettings: StateFlow<SubscriptionSettings> = repository.observeSubscriptionSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SubscriptionSettings())

    val adminStats: StateFlow<AdminDashboardStats> = combine(
        shopsState,
        requestsState,
        subscriptionsState
    ) { sState, rState, subState ->
        val shops = (sState as? UiState.Success)?.data.orEmpty()
        val reqs = (rState as? UiState.Success)?.data.orEmpty()
        val subs = (subState as? UiState.Success)?.data.orEmpty()
        AdminDashboardStats(
            totalShops = shops.size,
            pendingShops = shops.count { it.subscriptionStatus == "PENDING" },
            activeShops = shops.count { it.subscriptionStatus == "ACTIVE" },
            expiredShops = shops.count { it.subscriptionStatus == "EXPIRED" },
            totalRevenueBdt = subs.sumOf { it.feeBdt },
            totalRequests = reqs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun approveRequest(request: SubscriptionRequest, notes: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.approveSubscriptionRequest(request, notes)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Approved subscription for ${request.shopName}!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Approval failed."
            }
        }
    }

    fun rejectRequest(request: SubscriptionRequest, notes: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.rejectSubscriptionRequest(request, notes)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Rejected request for ${request.shopName}."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Rejection failed."
            }
        }
    }

    fun suspendShop(shop: Shop, notes: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.setShopStatusByAdmin(shop, "SUSPENDED", notes)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "${shop.shopName} suspended." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun reactivateShop(shop: Shop, notes: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.setShopStatusByAdmin(shop, "ACTIVE", notes)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "${shop.shopName} activated." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun expireShop(shop: Shop) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.setShopStatusByAdmin(shop, "EXPIRED", "Marked expired by admin")
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "${shop.shopName} marked as expired." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Action failed." }
        }
    }

    fun resetShopPassword(shopId: String, newPassword: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.resetShopPasswordByAdmin(shopId, newPassword)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Shop owner password reset successfully." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Password reset failed." }
        }
    }

    fun updateSubscriptionSettings(feeBdt: Double, contactPhone: String, durationDays: Int) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateSubscriptionSettings(feeBdt, contactPhone, durationDays)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Subscription settings updated." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun updateAdminProfileAndPassword(name: String, email: String, newPassword: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateAdminProfileAndPassword(name, email, newPassword)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Admin profile updated." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }
}
