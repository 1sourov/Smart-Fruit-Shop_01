package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.FruitScannerService
import com.example.data.model.Shop
import com.example.data.model.UiState
import com.example.data.repository.AuthAndAdminRepository
import com.example.data.repository.OfflineSyncMonitor
import com.example.data.repository.SessionPreferences
import com.example.data.repository.ShopDataRepository
import com.example.security.GoogleSignInHelper
import com.example.security.configureAppCheck
import com.example.ui.components.InvoiceViewerDialog
import com.example.ui.screens.AddProductScreen
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthFormDraft
import com.example.ui.screens.BrandedSplashScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesAndAccountingScreen
import com.example.ui.screens.InvoicesScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.MoreSubScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesScreen
import com.example.ui.screens.ShopAuthScreen
import com.example.ui.screens.ShopMessagingScreen
import com.example.ui.screens.ShopProfileScreen
import com.example.ui.screens.StockAndInventoryScreen
import com.example.ui.screens.SubscriptionGateScreen
import com.example.ui.theme.FruitBackground
import com.example.ui.theme.FruitBorder
import com.example.ui.theme.FruitInk
import com.example.ui.theme.FruitMutedInk
import com.example.ui.theme.FruitWhite
import com.example.ui.theme.FruitYellow
import com.example.ui.theme.FruitYellowSoft
import com.example.ui.theme.SmartFruitShopTheme
import com.example.ui.viewmodel.ActiveMemberInfo
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthScreenRoute
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            SmartFruitShopRoot()
        }
    }
}

private enum class ShopBottomTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    SALES("Sales", Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale, "nav_sales"),
    STOCK("Stock", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_stock"),
    MORE("More", Icons.Filled.Menu, Icons.Outlined.Menu, "nav_more")
}

@Composable
private fun SmartFruitShopRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val onlineMonitor = remember(context) { OfflineSyncMonitor.observeOnlineState(context) }
    val isOnline by onlineMonitor.first.collectAsStateWithLifecycle()
    val currentIsOnline by rememberUpdatedState(isOnline)
    DisposableEffect(onlineMonitor) {
        onDispose { onlineMonitor.second.invoke() }
    }

    var minSplashFinished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1300L)
        minSplashFinished = true
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isCheckingAuth by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            GoogleSignInHelper.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isCheckingAuth = false
                },
                onUnauthenticated = {
                    isCheckingAuth = false
                },
                scope = scope
            )
        } else {
            isCheckingAuth = false
        }
    }

    var preAuthRoute by remember { mutableStateOf(AuthScreenRoute.LOGIN) }
    var formDraft by remember { mutableStateOf(AuthFormDraft()) }
    var preAuthError by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<PendingPreAuthAction?>(null) }

    fun launchGoogleSignIn(pending: PendingPreAuthAction? = null) {
        if (pending != null) {
            pendingAction = pending
        }
        isGoogleLoading = true
        preAuthError = null
        GoogleSignInHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleLoading = false
                preAuthError = null
                currentUser = Firebase.auth.currentUser
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                pendingAction = null
                preAuthError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isGoogleLoading = false
                pendingAction = null
                preAuthError = "Google Sign-In is needed to connect to your cloud shop database. Please select a Google account."
            }
        )
    }

    if (!minSplashFinished || isCheckingAuth) {
        SmartFruitShopTheme(isAdminMode = false) {
            BrandedSplashScreen()
        }
        return
    }

    val user = currentUser
    if (user == null) {
        if (preAuthRoute == AuthScreenRoute.ADMIN_AUTH) {
            SmartFruitShopTheme(isAdminMode = true) {
                BackHandler {
                    preAuthRoute = AuthScreenRoute.LOGIN
                    preAuthError = null
                }
                AdminAuthScreen(
                    adminMeta = null,
                    isCloudSessionReady = false,
                    isLoading = isGoogleLoading,
                    errorMessage = preAuthError,
                    formDraft = formDraft,
                    onUpdateDraft = { formDraft = it },
                    onSetupAdmin = { email, pass, confirm ->
                        val cleanEmail = email.trim().lowercase()
                        when {
                            !cleanEmail.contains("@") || cleanEmail.length < 5 ->
                                preAuthError = "Enter a valid admin email address."
                            pass.length < 6 ->
                                preAuthError = "Admin password must be at least 6 characters."
                            pass != confirm ->
                                preAuthError = "Passwords do not match."
                            else -> launchGoogleSignIn(PendingPreAuthAction.SetupAdmin(cleanEmail, pass, confirm))
                        }
                    },
                    onLoginAdmin = { email, pass ->
                        val cleanEmail = email.trim().lowercase()
                        when {
                            cleanEmail.isBlank() || pass.isBlank() ->
                                preAuthError = "Enter admin email and password."
                            else -> launchGoogleSignIn(PendingPreAuthAction.LoginAdmin(cleanEmail, pass))
                        }
                    },
                    onBack = {
                        preAuthRoute = AuthScreenRoute.LOGIN
                        preAuthError = null
                    }
                )
            }
        } else {
            SmartFruitShopTheme(isAdminMode = false) {
                ShopAuthScreen(
                    authRoute = preAuthRoute,
                    ownerShops = emptyList(),
                    isLoading = isGoogleLoading,
                    errorMessage = preAuthError,
                    successMessage = null,
                    formDraft = formDraft,
                    onUpdateDraft = { formDraft = it },
                    onSelectRoute = {
                        preAuthRoute = it
                        preAuthError = null
                    },
                    onLogin = { owner, phone, pass ->
                        when {
                            owner.isBlank() || phone.isBlank() || pass.isBlank() ->
                                preAuthError = "Enter owner name, phone number, and password."
                            else -> launchGoogleSignIn(PendingPreAuthAction.LoginShop(owner, phone, pass))
                        }
                    },
                    onRegister = { owner, phone, shopName, pass, confirm ->
                        val digits = phone.filter { it.isDigit() }
                        when {
                            owner.isBlank() -> preAuthError = "Owner name is required."
                            digits.length !in 6..20 -> preAuthError = "Enter a valid phone number."
                            shopName.isBlank() -> preAuthError = "Shop name is required."
                            pass.length < 6 -> preAuthError = "Password must be at least 6 characters."
                            pass != confirm -> preAuthError = "Passwords do not match."
                            else -> launchGoogleSignIn(PendingPreAuthAction.RegisterShop(owner, phone, shopName, pass, confirm))
                        }
                    }
                )
            }
        }
        return
    }

    // Authenticated Google Workspace -> key all ViewModels & state by user.uid
    key(user.uid) {
        val db = remember(context) {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId).also { firestore ->
                OfflineSyncMonitor.configureFirestorePersistence(firestore, dbId)
            }
        }
        val sessionPrefs = remember(context) { SessionPreferences(context.applicationContext) }
        val authRepo = remember(db, user.uid) {
            AuthAndAdminRepository(db, Firebase.auth) { currentIsOnline }
        }

        val authViewModel: AuthViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
                initializer { AuthViewModel(authRepo, sessionPrefs, preAuthRoute) }
            }
        )

        LaunchedEffect(user.uid, pendingAction) {
            val action = pendingAction ?: return@LaunchedEffect
            pendingAction = null
            when (action) {
                is PendingPreAuthAction.LoginShop ->
                    authViewModel.loginShop(action.owner, action.phone, action.password)
                is PendingPreAuthAction.RegisterShop ->
                    authViewModel.registerShop(action.owner, action.phone, action.shopName, action.password, action.confirm)
                is PendingPreAuthAction.SetupAdmin ->
                    authViewModel.setupFirstAdmin(action.email, action.password, action.confirm)
                is PendingPreAuthAction.LoginAdmin ->
                    authViewModel.loginAdmin(action.email, action.password)
            }
        }

        val isRestoring by authViewModel.isRestoringSession.collectAsStateWithLifecycle()
        val isAdminAuth by authViewModel.isAdminAuthenticated.collectAsStateWithLifecycle()
        val adminProfile by authViewModel.adminProfile.collectAsStateWithLifecycle()
        val adminMeta by authViewModel.adminMeta.collectAsStateWithLifecycle()
        val activeShop by authViewModel.activeShop.collectAsStateWithLifecycle()
        val activeMember by authViewModel.activeMember.collectAsStateWithLifecycle()
        val ownerShops by authViewModel.ownerShops.collectAsStateWithLifecycle()
        val subSettings by authViewModel.subscriptionSettings.collectAsStateWithLifecycle()
        val authRoute by authViewModel.authRoute.collectAsStateWithLifecycle()
        val authLoading by authViewModel.isLoading.collectAsStateWithLifecycle()
        val authError by authViewModel.errorMessage.collectAsStateWithLifecycle()
        val authSuccess by authViewModel.successMessage.collectAsStateWithLifecycle()

        if (isRestoring) {
            SmartFruitShopTheme(isAdminMode = false) {
                BrandedSplashScreen()
            }
        } else if (isAdminAuth) {
            SmartFruitShopTheme(isAdminMode = true) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_${user.uid}",
                    factory = viewModelFactory {
                        initializer { AdminViewModel(authRepo) }
                    }
                )
                val shopsState by adminViewModel.shopsState.collectAsStateWithLifecycle()
                val requestsState by adminViewModel.requestsState.collectAsStateWithLifecycle()
                val subscriptionsState by adminViewModel.subscriptionsState.collectAsStateWithLifecycle()
                val stats by adminViewModel.adminStats.collectAsStateWithLifecycle()
                val adminSubSettings by adminViewModel.subscriptionSettings.collectAsStateWithLifecycle()
                val feedback by adminViewModel.feedbackMessage.collectAsStateWithLifecycle()

                AdminPanelScreen(
                    adminProfile = adminProfile,
                    stats = stats,
                    shops = (shopsState as? UiState.Success)?.data.orEmpty(),
                    requests = (requestsState as? UiState.Success)?.data.orEmpty(),
                    subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty(),
                    settings = adminSubSettings,
                    feedbackMessage = feedback,
                    onClearFeedback = { adminViewModel.clearFeedback() },
                    onApproveRequest = { req, notes -> adminViewModel.approveRequest(req, notes) },
                    onRejectRequest = { req, notes -> adminViewModel.rejectRequest(req, notes) },
                    onSuspendShop = { shop, notes -> adminViewModel.suspendShop(shop, notes) },
                    onReactivateShop = { shop, notes -> adminViewModel.reactivateShop(shop, notes) },
                    onExpireShop = { shop -> adminViewModel.expireShop(shop) },
                    onResetShopPassword = { id, pass -> adminViewModel.resetShopPassword(id, pass) },
                    onUpdateSubscriptionSettings = { fee, phone, days ->
                        adminViewModel.updateSubscriptionSettings(fee, phone, days)
                    },
                    onUpdateAdminProfile = { name, email, pass ->
                        adminViewModel.updateAdminProfileAndPassword(name, email, pass)
                    },
                    onLogout = {
                        formDraft = AuthFormDraft()
                        preAuthRoute = AuthScreenRoute.LOGIN
                        authViewModel.logoutShopOrAdmin()
                    }
                )
            }
        } else if (activeShop != null) {
            val shop = activeShop!!
            SmartFruitShopTheme(isAdminMode = false) {
                if (shop.subscriptionStatus != "ACTIVE") {
                    SubscriptionGateScreen(
                        shop = shop,
                        settings = subSettings,
                        isLoading = authLoading,
                        successMessage = authSuccess,
                        onRequestRenewal = { authViewModel.requestRenewal() },
                        onLogout = {
                            formDraft = AuthFormDraft()
                            preAuthRoute = AuthScreenRoute.LOGIN
                            authViewModel.logoutShopOrAdmin()
                        }
                    )
                } else {
                    key("${user.uid}_${shop.id}") {
                        val shopRepo = remember(db, shop.id) {
                            ShopDataRepository(db, Firebase.auth, shop.id) { currentIsOnline }
                        }
                        val scannerService = remember(shop.id) {
                            FruitScannerService { currentIsOnline }
                        }
                        val shopViewModel: ShopViewModel = viewModel(
                            key = "${user.uid}_${shop.id}",
                            factory = viewModelFactory {
                                initializer { ShopViewModel(shopRepo, scannerService) }
                            }
                        )
                        MainShopShell(
                            shop = shop,
                            activeMember = activeMember,
                            isOnline = isOnline,
                            shopViewModel = shopViewModel,
                            onSwitchMember = { authViewModel.switchActiveMember(it) },
                            onLogout = {
                                formDraft = AuthFormDraft()
                                preAuthRoute = AuthScreenRoute.LOGIN
                                authViewModel.logoutShopOrAdmin()
                            }
                        )
                    }
                }
            }
        } else {
            if (authRoute == AuthScreenRoute.ADMIN_AUTH) {
                SmartFruitShopTheme(isAdminMode = true) {
                    BackHandler {
                        preAuthRoute = AuthScreenRoute.LOGIN
                        authViewModel.setAuthRoute(AuthScreenRoute.LOGIN)
                    }
                    AdminAuthScreen(
                        adminMeta = adminMeta,
                        isCloudSessionReady = true,
                        isLoading = authLoading,
                        errorMessage = authError,
                        formDraft = formDraft,
                        onUpdateDraft = { formDraft = it },
                        onSetupAdmin = { email, pass, confirm -> authViewModel.setupFirstAdmin(email, pass, confirm) },
                        onLoginAdmin = { email, pass -> authViewModel.loginAdmin(email, pass) },
                        onBack = {
                            preAuthRoute = AuthScreenRoute.LOGIN
                            authViewModel.setAuthRoute(AuthScreenRoute.LOGIN)
                        }
                    )
                }
            } else {
                SmartFruitShopTheme(isAdminMode = false) {
                    ShopAuthScreen(
                        authRoute = authRoute,
                        ownerShops = ownerShops,
                        isLoading = authLoading,
                        errorMessage = authError,
                        successMessage = authSuccess,
                        formDraft = formDraft,
                        onUpdateDraft = { formDraft = it },
                        onSelectRoute = {
                            preAuthRoute = it
                            authViewModel.setAuthRoute(it)
                        },
                        onLogin = { owner, phone, pass -> authViewModel.loginShop(owner, phone, pass) },
                        onRegister = { owner, phone, shopName, pass, confirm ->
                            authViewModel.registerShop(owner, phone, shopName, pass, confirm)
                        }
                    )
                }
            }
        }
    }
}

private sealed interface PendingPreAuthAction {
    data class LoginShop(val owner: String, val phone: String, val password: String) : PendingPreAuthAction
    data class RegisterShop(
        val owner: String,
        val phone: String,
        val shopName: String,
        val password: String,
        val confirm: String
    ) : PendingPreAuthAction
    data class SetupAdmin(val email: String, val password: String, val confirm: String) : PendingPreAuthAction
    data class LoginAdmin(val email: String, val password: String) : PendingPreAuthAction
}

@Composable
private fun MainShopShell(
    shop: Shop,
    activeMember: ActiveMemberInfo,
    isOnline: Boolean,
    shopViewModel: ShopViewModel,
    onSwitchMember: (ActiveMemberInfo) -> Unit,
    onLogout: () -> Unit
) {
    var currentTab by remember { mutableStateOf(ShopBottomTab.HOME) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showMessaging by remember { mutableStateOf(false) }
    var moreSubScreen by remember { mutableStateOf(MoreSubScreen.HUB) }

    val fruitsState by shopViewModel.fruitsState.collectAsStateWithLifecycle()
    val productsState by shopViewModel.productsState.collectAsStateWithLifecycle()
    val movementsState by shopViewModel.stockMovementsState.collectAsStateWithLifecycle()
    val purchasesState by shopViewModel.purchasesState.collectAsStateWithLifecycle()
    val salesState by shopViewModel.salesState.collectAsStateWithLifecycle()
    val saleItemsState by shopViewModel.saleItemsState.collectAsStateWithLifecycle()
    val customersState by shopViewModel.customersState.collectAsStateWithLifecycle()
    val paymentsState by shopViewModel.customerPaymentsState.collectAsStateWithLifecycle()
    val expensesState by shopViewModel.expensesState.collectAsStateWithLifecycle()
    val expenseCategoriesState by shopViewModel.expenseCategoriesState.collectAsStateWithLifecycle()
    val invoicesState by shopViewModel.invoicesState.collectAsStateWithLifecycle()
    val partnersState by shopViewModel.partnersState.collectAsStateWithLifecycle()
    val chatMessagesState by shopViewModel.chatMessagesState.collectAsStateWithLifecycle()
    val shopSettings by shopViewModel.shopSettings.collectAsStateWithLifecycle()
    val hasPendingSync by shopViewModel.hasPendingSync.collectAsStateWithLifecycle()

    val dateFilter by shopViewModel.dateFilter.collectAsStateWithLifecycle()
    val dashboardMetrics by shopViewModel.dashboardMetrics.collectAsStateWithLifecycle()

    val cartItems by shopViewModel.cartItems.collectAsStateWithLifecycle()
    val cartDiscount by shopViewModel.cartDiscount.collectAsStateWithLifecycle()
    val paymentOption by shopViewModel.paymentOption.collectAsStateWithLifecycle()
    val customPaid by shopViewModel.customPaidAmount.collectAsStateWithLifecycle()
    val selectedCustomer by shopViewModel.selectedCustomer.collectAsStateWithLifecycle()

    val scanState by shopViewModel.scanState.collectAsStateWithLifecycle()
    val actionLoading by shopViewModel.actionLoading.collectAsStateWithLifecycle()
    val feedback by shopViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastInvoice by shopViewModel.lastGeneratedInvoice.collectAsStateWithLifecycle()

    val fruits = (fruitsState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val movements = (movementsState as? UiState.Success)?.data.orEmpty()
    val purchases = (purchasesState as? UiState.Success)?.data.orEmpty()
    val sales = (salesState as? UiState.Success)?.data.orEmpty()
    val saleItems = (saleItemsState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val expenseCategories = (expenseCategoriesState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val partners = (partnersState as? UiState.Success)?.data.orEmpty()
    val chatMessages = (chatMessagesState as? UiState.Success)?.data.orEmpty()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            shopViewModel.clearFeedback()
        }
    }

    if (!showAddProduct && !showMessaging && currentTab != ShopBottomTab.HOME && moreSubScreen == MoreSubScreen.HUB) {
        BackHandler { currentTab = ShopBottomTab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail && !showAddProduct && !showMessaging) {
                    ShopBottomNavWithCenterPlus(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            currentTab = tab
                            if (tab != ShopBottomTab.MORE) {
                                moreSubScreen = MoreSubScreen.HUB
                            }
                        },
                        onPlusClick = { showAddProduct = true }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !showAddProduct && !showMessaging) {
                    NavigationRail(
                        containerColor = FruitWhite,
                        header = {
                            Spacer(modifier = Modifier.height(12.dp))
                            FloatingActionButton(
                                onClick = { showAddProduct = true },
                                containerColor = FruitYellow,
                                contentColor = FruitInk,
                                modifier = Modifier.testTag("nav_rail_add_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Product")
                            }
                        }
                    ) {
                        ShopBottomTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab != ShopBottomTab.MORE) moreSubScreen = MoreSubScreen.HUB
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (showAddProduct) {
                        AddProductScreen(
                            shopId = shop.id,
                            fruits = fruits,
                            scanState = scanState,
                            isLoading = actionLoading,
                            onScanBitmap = { shopViewModel.scanFruitImage(it) },
                            onResetScan = { shopViewModel.clearScanState() },
                            onSubmit = { fId, nameEn, nameBn, cat, emoji, qty, pPrice, sPrice, dateMs, supplier, imgPath, invPath, docPath, notes ->
                                shopViewModel.addProductPurchase(
                                    fruitId = fId,
                                    nameEn = nameEn,
                                    nameBn = nameBn,
                                    category = cat,
                                    emoji = emoji,
                                    quantityKg = qty,
                                    purchasePricePerKg = pPrice,
                                    sellingPricePerKg = sPrice,
                                    purchaseDateMs = dateMs,
                                    supplierName = supplier,
                                    imageLocalPath = imgPath,
                                    invoiceLocalPath = invPath,
                                    documentLocalPath = docPath,
                                    notes = notes,
                                    onSuccess = {
                                        showAddProduct = false
                                        currentTab = ShopBottomTab.STOCK
                                    }
                                )
                            },
                            onBack = { showAddProduct = false }
                        )
                    } else if (showMessaging) {
                        ShopMessagingScreen(
                            shop = shop,
                            activeMember = activeMember,
                            partners = partners,
                            messages = chatMessages,
                            totalStockValue = dashboardMetrics.totalStockValue,
                            totalStockKg = dashboardMetrics.totalStockKg,
                            isLoading = actionLoading,
                            onSwitchMember = onSwitchMember,
                            onAddPartner = { name, phone, pass, onSuccess ->
                                shopViewModel.addPartner(name, phone, pass, onSuccess)
                            },
                            onRemovePartner = { shopViewModel.removePartner(it) },
                            onSendText = { sId, sName, sRole, text ->
                                shopViewModel.sendTextMessage(sId, sName, sRole, text)
                            },
                            onSendPhoto = { sId, sName, sRole, caption, b64, path ->
                                shopViewModel.sendPhotoMessage(sId, sName, sRole, caption, b64, path)
                            },
                            onSendAudio = { sId, sName, sRole, b64, path, dur ->
                                shopViewModel.sendAudioMessage(sId, sName, sRole, b64, path, dur)
                            },
                            onBack = { showMessaging = false }
                        )
                    } else {
                        when (currentTab) {
                            ShopBottomTab.HOME -> DashboardScreen(
                                shop = shop,
                                activeMember = activeMember,
                                partnerCount = partners.size,
                                metrics = dashboardMetrics,
                                dateFilter = dateFilter,
                                onSelectDateFilter = { shopViewModel.setDateFilter(it) },
                                onOpenMessaging = { showMessaging = true },
                                onNavigateToSales = { currentTab = ShopBottomTab.SALES },
                                onNavigateToStock = { currentTab = ShopBottomTab.STOCK },
                                onNavigateToCustomers = {
                                    currentTab = ShopBottomTab.MORE
                                    moreSubScreen = MoreSubScreen.CUSTOMERS
                                },
                                onNavigateToExpenses = {
                                    currentTab = ShopBottomTab.MORE
                                    moreSubScreen = MoreSubScreen.EXPENSES_ACCOUNTING
                                }
                            )
                            ShopBottomTab.SALES -> SalesScreen(
                                products = products,
                                fruits = fruits,
                                customers = customers,
                                cartItems = cartItems,
                                discount = cartDiscount,
                                paymentOption = paymentOption,
                                customPaidAmount = customPaid,
                                selectedCustomer = selectedCustomer,
                                scanState = scanState,
                                isLoading = actionLoading,
                                onScanBitmap = { shopViewModel.scanFruitImage(it) },
                                onResetScan = { shopViewModel.clearScanState() },
                                onAddToCart = { p, kg -> shopViewModel.addToCart(p, kg) },
                                onQuickStockAndAddToCart = { fruit, qty, buy, sell ->
                                    shopViewModel.quickStockAndAddToCart(fruit, qty, buy, sell)
                                },
                                onUpdateCartItem = { id, kg, price -> shopViewModel.updateCartItem(id, kg, price) },
                                onRemoveFromCart = { id -> shopViewModel.removeFromCart(id) },
                                onClearCart = { shopViewModel.clearCart() },
                                onSetDiscount = { shopViewModel.setDiscount(it) },
                                onSetPaymentOption = { shopViewModel.setPaymentOption(it) },
                                onSetCustomPaidAmount = { shopViewModel.setCustomPaidAmount(it) },
                                onSelectCustomer = { shopViewModel.selectCustomer(it) },
                                onCompleteSale = { nName, nPhone, saveCust ->
                                    shopViewModel.completeSale(nName, nPhone, saveCust)
                                }
                            )
                            ShopBottomTab.STOCK -> StockAndInventoryScreen(
                                products = products,
                                movements = movements,
                                scanState = scanState,
                                onScanBitmap = { shopViewModel.scanFruitImage(it) },
                                onResetScan = { shopViewModel.clearScanState() },
                                onAdjustStock = { id, type, delta, note ->
                                    shopViewModel.adjustStock(id, type, delta, note)
                                },
                                onUpdatePricing = { id, pPrice, sPrice, threshold ->
                                    shopViewModel.updateProductInfo(id, pPrice, sPrice, threshold)
                                },
                                onAddProductClick = { showAddProduct = true }
                            )
                            ShopBottomTab.MORE -> when (moreSubScreen) {
                                MoreSubScreen.HUB -> MoreHubScreen(
                                    shop = shop,
                                    onNavigate = { moreSubScreen = it },
                                    onOpenMessaging = { showMessaging = true },
                                    onLogout = onLogout
                                )
                                MoreSubScreen.CUSTOMERS -> CustomersScreen(
                                    customers = customers,
                                    sales = sales,
                                    payments = payments,
                                    shopSettings = shopSettings,
                                    onAddCustomer = { n, p, notes -> shopViewModel.addCustomer(n, p, notes) },
                                    onUpdateCustomer = { id, n, p, notes -> shopViewModel.updateCustomer(id, n, p, notes) },
                                    onDeleteCustomer = { shopViewModel.deleteCustomer(it) },
                                    onReceiveDuePayment = { id, amt, note -> shopViewModel.receiveCustomerDuePayment(id, amt, note) },
                                    onBack = { moreSubScreen = MoreSubScreen.HUB }
                                )
                                MoreSubScreen.INVOICES -> InvoicesScreen(
                                    invoices = invoices,
                                    saleItems = saleItems,
                                    shopSettings = shopSettings,
                                    onBack = { moreSubScreen = MoreSubScreen.HUB }
                                )
                                MoreSubScreen.EXPENSES_ACCOUNTING -> ExpensesAndAccountingScreen(
                                    shopId = shop.id,
                                    metrics = dashboardMetrics,
                                    dateFilter = dateFilter,
                                    expenses = expenses,
                                    categories = expenseCategories,
                                    shopSettings = shopSettings,
                                    onSelectDateFilter = { shopViewModel.setDateFilter(it) },
                                    onAddExpense = { title, amt, cId, cName, dateMs, desc, rPath ->
                                        shopViewModel.addExpense(title, amt, cId, cName, dateMs, desc, rPath)
                                    },
                                    onDeleteExpense = { shopViewModel.deleteExpense(it) },
                                    onAddCustomCategory = { shopViewModel.addCustomExpenseCategory(it) },
                                    onBack = { moreSubScreen = MoreSubScreen.HUB }
                                )
                                MoreSubScreen.REPORTS -> ReportsScreen(
                                    sales = sales,
                                    saleItems = saleItems,
                                    purchases = purchases,
                                    products = products,
                                    customers = customers,
                                    expenses = expenses,
                                    shopSettings = shopSettings,
                                    onBack = { moreSubScreen = MoreSubScreen.HUB }
                                )
                                MoreSubScreen.PROFILE_SETTINGS -> ShopProfileScreen(
                                    shop = shop,
                                    settings = shopSettings,
                                    isLoading = actionLoading,
                                    onSaveProfile = { sName, oName, phone, addr, biz, logo ->
                                        shopViewModel.updateShopProfile(sName, oName, phone, addr, biz, logo)
                                    },
                                    onLogout = onLogout,
                                    onBack = { moreSubScreen = MoreSubScreen.HUB }
                                )
                            }
                        }
                    }
                    }
                    if (!isOnline || hasPendingSync) {
                        Surface(
                            color = if (!isOnline) FruitInk else FruitYellowSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_sync_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (!isOnline) Icons.Default.CloudOff else Icons.Default.CloudSync,
                                    contentDescription = null,
                                    tint = if (!isOnline) FruitYellow else FruitInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (!isOnline) {
                                        if (hasPendingSync) "Offline Mode • Queued changes will auto-sync to Firebase"
                                        else "Offline Mode • Full app active, auto-syncs when online"
                                    } else {
                                        "Syncing offline changes to Firebase..."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (!isOnline) FruitWhite else FruitInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (lastInvoice != null) {
        InvoiceViewerDialog(
            invoice = lastInvoice!!.first,
            items = lastInvoice!!.second,
            settings = shopSettings,
            onDismiss = { shopViewModel.clearLastInvoice() }
        )
    }
}

@Composable
private fun ShopBottomNavWithCenterPlus(
    currentTab: ShopBottomTab,
    onSelectTab: (ShopBottomTab) -> Unit,
    onPlusClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = FruitWhite,
            border = BorderStroke(1.dp, FruitBorder),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavTabItem(
                    tab = ShopBottomTab.HOME,
                    selected = currentTab == ShopBottomTab.HOME,
                    onClick = { onSelectTab(ShopBottomTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    tab = ShopBottomTab.SALES,
                    selected = currentTab == ShopBottomTab.SALES,
                    onClick = { onSelectTab(ShopBottomTab.SALES) },
                    modifier = Modifier.weight(1f)
                )
                // Center placeholder gap for prominent + button
                Spacer(modifier = Modifier.weight(1f))
                BottomNavTabItem(
                    tab = ShopBottomTab.STOCK,
                    selected = currentTab == ShopBottomTab.STOCK,
                    onClick = { onSelectTab(ShopBottomTab.STOCK) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    tab = ShopBottomTab.MORE,
                    selected = currentTab == ShopBottomTab.MORE,
                    onClick = { onSelectTab(ShopBottomTab.MORE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Prominent Center Plus (+) FAB
        FloatingActionButton(
            onClick = onPlusClick,
            shape = CircleShape,
            containerColor = FruitYellow,
            contentColor = FruitInk,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier
                .offset(y = (-16).dp)
                .size(60.dp)
                .testTag("center_add_product_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Product",
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    tab: ShopBottomTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(tab.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) FruitYellowSoft else FruitWhite)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) FruitInk else FruitMutedInk,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) FruitInk else FruitMutedInk,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
