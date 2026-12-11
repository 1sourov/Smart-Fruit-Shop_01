package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminMeta
import com.example.data.model.AdminProfile
import com.example.data.model.Shop
import com.example.data.model.SubscriptionSettings
import com.example.data.repository.AuthAndAdminRepository
import com.example.data.repository.SessionPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthScreenRoute {
    LOGIN,
    REGISTER,
    ADMIN_AUTH
}

data class ActiveMemberInfo(
    val id: String = "owner",
    val name: String = "",
    val phone: String = "",
    val role: String = "OWNER" // "OWNER" or "PARTNER"
)

class AuthViewModel(
    private val repository: AuthAndAdminRepository,
    private val sessionPreferences: SessionPreferences,
    initialAuthRoute: AuthScreenRoute = AuthScreenRoute.LOGIN
) : ViewModel() {

    val adminMeta: StateFlow<AdminMeta?> = repository.observeAdminMeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val subscriptionSettings: StateFlow<SubscriptionSettings> = repository.observeSubscriptionSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SubscriptionSettings())

    val ownerShops: StateFlow<List<Shop>> = repository.observeOwnerShops()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeShop = MutableStateFlow<Shop?>(null)
    val activeShop: StateFlow<Shop?> = _activeShop.asStateFlow()

    private val _activeMember = MutableStateFlow(ActiveMemberInfo())
    val activeMember: StateFlow<ActiveMemberInfo> = _activeMember.asStateFlow()

    private val _isAdminAuthenticated = MutableStateFlow(false)
    val isAdminAuthenticated: StateFlow<Boolean> = _isAdminAuthenticated.asStateFlow()

    private val _adminProfile = MutableStateFlow<AdminProfile?>(null)
    val adminProfile: StateFlow<AdminProfile?> = _adminProfile.asStateFlow()

    private val _authRoute = MutableStateFlow(initialAuthRoute)
    val authRoute: StateFlow<AuthScreenRoute> = _authRoute.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRestoringSession = MutableStateFlow(true)
    val isRestoringSession: StateFlow<Boolean> = _isRestoringSession.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    private var observingShopId: String? = null

    init {
        viewModelScope.launch {
            sessionPreferences.sessionFlow.collectLatest { saved ->
                val currentUid = repository.currentAuthUid().orEmpty()
                if (saved.authUid.isNotBlank() && saved.authUid != currentUid) {
                    sessionPreferences.clearSession()
                    _activeShop.value = null
                    _activeMember.value = ActiveMemberInfo()
                    _isAdminAuthenticated.value = false
                    _adminProfile.value = null
                    _isRestoringSession.value = false
                } else if (saved.activeRole == "ADMIN" && currentUid.isNotBlank()) {
                    val profile = repository.getAdminProfile().getOrNull()
                    if (profile != null) {
                        _adminProfile.value = profile
                        _isAdminAuthenticated.value = true
                    }
                    _isRestoringSession.value = false
                } else if ((saved.activeRole == "OWNER" || saved.activeRole == "PARTNER") &&
                    saved.activeShopId.isNotBlank() && currentUid.isNotBlank()
                ) {
                    _activeMember.value = ActiveMemberInfo(
                        id = saved.actorId.ifBlank { "owner" },
                        name = saved.actorName,
                        phone = saved.actorPhone,
                        role = saved.activeRole
                    )
                    if (_activeShop.value == null) {
                        _activeShop.value = saved.toCachedShopOrNull()
                    }
                    _isRestoringSession.value = false
                    observeActiveShop(saved.activeShopId)
                } else {
                    _isRestoringSession.value = false
                }
            }
        }
    }

    private fun observeActiveShop(shopId: String) {
        if (observingShopId == shopId && _activeShop.value != null) return
        observingShopId = shopId
        viewModelScope.launch {
            repository.observeShop(shopId).collectLatest { shop ->
                if (shop != null) {
                    val checked = repository.markShopExpiredIfNeeded(shop)
                    _activeShop.value = checked
                    sessionPreferences.updateCachedShopSnapshot(checked)
                    if (_activeMember.value.name.isBlank()) {
                        _activeMember.value = _activeMember.value.copy(
                            name = checked.ownerName,
                            phone = checked.phone
                        )
                    }
                } else {
                    _activeShop.value = null
                }
            }
        }
    }

    fun setAuthRoute(route: AuthScreenRoute) {
        _errorMessage.value = null
        _successMessage.value = null
        _authRoute.value = route
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun registerShop(
        ownerName: String,
        phone: String,
        shopName: String,
        password: String,
        confirmPassword: String
    ) {
        if (password != confirmPassword) {
            _errorMessage.value = "Passwords do not match."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val res = repository.registerShop(ownerName, phone, shopName, password)
            _isLoading.value = false
            res.onSuccess { shop ->
                _activeMember.value = ActiveMemberInfo(
                    id = "owner",
                    name = shop.ownerName,
                    phone = shop.phone,
                    role = "OWNER"
                )
                sessionPreferences.saveOwnerSession(
                    authUid = shop.ownerAuthUid,
                    shopId = shop.id,
                    ownerName = shop.ownerName,
                    ownerPhone = shop.phone,
                    shop = shop
                )
                _activeShop.value = shop
                observeActiveShop(shop.id)
                _successMessage.value = "Shop registered! Pending admin subscription approval."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Registration failed."
            }
        }
    }

    fun loginShop(ownerName: String, phone: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val res = repository.loginShopWithUser(ownerName, phone, password)
            _isLoading.value = false
            res.onSuccess { (shop, user) ->
                if (user.role == "PARTNER") {
                    _activeMember.value = ActiveMemberInfo(
                        id = user.id,
                        name = user.ownerName,
                        phone = user.phone,
                        role = "PARTNER"
                    )
                    sessionPreferences.savePartnerSession(
                        authUid = shop.ownerAuthUid,
                        shopId = shop.id,
                        partnerId = user.id,
                        partnerName = user.ownerName,
                        partnerPhone = user.phone,
                        shop = shop
                    )
                } else {
                    _activeMember.value = ActiveMemberInfo(
                        id = "owner",
                        name = shop.ownerName,
                        phone = shop.phone,
                        role = "OWNER"
                    )
                    sessionPreferences.saveOwnerSession(
                        authUid = shop.ownerAuthUid,
                        shopId = shop.id,
                        ownerName = shop.ownerName,
                        ownerPhone = shop.phone,
                        shop = shop
                    )
                }
                _activeShop.value = shop
                observeActiveShop(shop.id)
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Login failed."
            }
        }
    }

    fun switchActiveMember(member: ActiveMemberInfo) {
        val shop = _activeShop.value ?: return
        _activeMember.value = member
        viewModelScope.launch {
            if (member.role == "PARTNER") {
                sessionPreferences.savePartnerSession(
                    authUid = shop.ownerAuthUid,
                    shopId = shop.id,
                    partnerId = member.id,
                    partnerName = member.name,
                    partnerPhone = member.phone,
                    shop = shop
                )
            } else {
                sessionPreferences.saveOwnerSession(
                    authUid = shop.ownerAuthUid,
                    shopId = shop.id,
                    ownerName = shop.ownerName,
                    ownerPhone = shop.phone,
                    shop = shop
                )
            }
        }
    }

    fun setupFirstAdmin(email: String, password: String, confirmPassword: String) {
        if (password != confirmPassword) {
            _errorMessage.value = "Passwords do not match."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val res = repository.setupFirstAdmin(email, password)
            _isLoading.value = false
            res.onSuccess { profile ->
                sessionPreferences.saveAdminSession(profile.authUid, profile.email)
                _adminProfile.value = profile
                _isAdminAuthenticated.value = true
                _successMessage.value = "Admin account configured securely."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Admin setup failed."
            }
        }
    }

    fun loginAdmin(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val res = repository.loginAdmin(email, password)
            _isLoading.value = false
            res.onSuccess { profile ->
                sessionPreferences.saveAdminSession(profile.authUid, profile.email)
                _adminProfile.value = profile
                _isAdminAuthenticated.value = true
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Admin login failed."
            }
        }
    }

    fun requestRenewal() {
        val shop = _activeShop.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            val res = repository.requestRenewal(shop)
            _isLoading.value = false
            res.onSuccess {
                _successMessage.value = "Renewal request sent to Admin."
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to request renewal."
            }
        }
    }

    fun logoutShopOrAdmin() {
        viewModelScope.launch {
            sessionPreferences.clearSession()
            observingShopId = null
            _activeShop.value = null
            _activeMember.value = ActiveMemberInfo()
            _isAdminAuthenticated.value = false
            _adminProfile.value = null
            _authRoute.value = AuthScreenRoute.LOGIN
            _errorMessage.value = null
            _successMessage.value = null
        }
    }
}
