package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FruitScanResult
import com.example.data.ai.FruitScannerService
import com.example.data.model.CartItem
import com.example.data.model.CatalogFruit
import com.example.data.model.ChatMessageEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.CustomerPaymentRecord
import com.example.data.model.DateRangeFilter
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FruitCatalog
import com.example.data.model.FruitEntity
import com.example.data.model.InvoiceRecord
import com.example.data.model.PaymentOption
import com.example.data.model.ProductEntity
import com.example.data.model.PurchaseRecord
import com.example.data.model.SaleItemRecord
import com.example.data.model.SaleRecord
import com.example.data.model.ShopPartner
import com.example.data.model.ShopSettings
import com.example.data.model.StockMovement
import com.example.data.model.UiState
import com.example.data.repository.ShopDataRepository
import com.example.ui.components.FormatUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ChartPoint(val label: String, val value: Double)

data class DashboardMetrics(
    val todaysSales: Double = 0.0,
    val todaysPurchase: Double = 0.0,
    val totalStockValue: Double = 0.0,
    val totalStockKg: Double = 0.0,
    val totalEstimatedSellingValue: Double = 0.0,
    val totalProductsInStock: Int = 0,
    val totalCustomerDue: Double = 0.0,
    val totalProfit: Double = 0.0,
    val thisMonthSales: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val filteredSales: Double = 0.0,
    val filteredPurchases: Double = 0.0,
    val filteredExpenses: Double = 0.0,
    val filteredPaymentsReceived: Double = 0.0,
    val filteredGrossProfit: Double = 0.0,
    val filteredNetProfit: Double = 0.0,
    val recentSales: List<SaleRecord> = emptyList(),
    val recentPurchases: List<PurchaseRecord> = emptyList(),
    val lowStockAlerts: List<ProductEntity> = emptyList(),
    val outOfStockAlerts: List<ProductEntity> = emptyList(),
    val recentPayments: List<CustomerPaymentRecord> = emptyList(),
    val dailyChart: List<ChartPoint> = emptyList(),
    val monthlyChart: List<ChartPoint> = emptyList()
)

class ShopViewModel(
    private val repository: ShopDataRepository,
    private val scannerService: FruitScannerService = FruitScannerService()
) : ViewModel() {

    private fun <T> Flow<List<T>>.toUiStateFlow(tag: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w("ShopVM", "Error observing $tag", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val fruitsState: StateFlow<UiState<List<FruitEntity>>> =
        repository.observeFruits().toUiStateFlow("fruits")

    val productsState: StateFlow<UiState<List<ProductEntity>>> =
        repository.observeProducts().toUiStateFlow("products")

    val stockMovementsState: StateFlow<UiState<List<StockMovement>>> =
        repository.observeStockMovements().toUiStateFlow("stock_movements")

    val purchasesState: StateFlow<UiState<List<PurchaseRecord>>> =
        repository.observePurchases().toUiStateFlow("purchases")

    val salesState: StateFlow<UiState<List<SaleRecord>>> =
        repository.observeSales().toUiStateFlow("sales")

    val saleItemsState: StateFlow<UiState<List<SaleItemRecord>>> =
        repository.observeSaleItems().toUiStateFlow("sale_items")

    val customersState: StateFlow<UiState<List<CustomerEntity>>> =
        repository.observeCustomers().toUiStateFlow("customers")

    val customerPaymentsState: StateFlow<UiState<List<CustomerPaymentRecord>>> =
        repository.observeCustomerPayments().toUiStateFlow("customer_payments")

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> =
        repository.observeExpenses().toUiStateFlow("expenses")

    val expenseCategoriesState: StateFlow<UiState<List<ExpenseCategory>>> =
        repository.observeExpenseCategories().toUiStateFlow("expense_categories")

    val invoicesState: StateFlow<UiState<List<InvoiceRecord>>> =
        repository.observeInvoices().toUiStateFlow("invoices")

    val partnersState: StateFlow<UiState<List<ShopPartner>>> =
        repository.observePartners().toUiStateFlow("partners")

    val chatMessagesState: StateFlow<UiState<List<ChatMessageEntity>>> =
        repository.observeChatMessages()
            .map { list -> list.sortedBy { it.sentAtMs } }
            .toUiStateFlow("chat_messages")

    val shopSettings: StateFlow<ShopSettings?> = repository.observeShopSettings()
        .catch { error ->
            if (error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val hasPendingSync: StateFlow<Boolean> = repository.hasPendingWrites

    private val _dateFilter = MutableStateFlow(DateRangeFilter.TODAY)
    val dateFilter: StateFlow<DateRangeFilter> = _dateFilter.asStateFlow()

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        productsState,
        salesState,
        saleItemsState,
        purchasesState,
        customersState,
        customerPaymentsState,
        expensesState,
        _dateFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val products = (values[0] as? UiState.Success<List<ProductEntity>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val sales = (values[1] as? UiState.Success<List<SaleRecord>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val saleItems = (values[2] as? UiState.Success<List<SaleItemRecord>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val purchases = (values[3] as? UiState.Success<List<PurchaseRecord>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val customers = (values[4] as? UiState.Success<List<CustomerEntity>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val payments = (values[5] as? UiState.Success<List<CustomerPaymentRecord>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val expenses = (values[6] as? UiState.Success<List<ExpenseRecord>>)?.data.orEmpty()
        val filter = values[7] as DateRangeFilter

        computeMetrics(products, sales, saleItems, purchases, customers, payments, expenses, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    // POS Cart State
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _cartDiscount = MutableStateFlow(0.0)
    val cartDiscount: StateFlow<Double> = _cartDiscount.asStateFlow()

    private val _paymentOption = MutableStateFlow(PaymentOption.FULL)
    val paymentOption: StateFlow<PaymentOption> = _paymentOption.asStateFlow()

    private val _customPaidAmount = MutableStateFlow(0.0)
    val customPaidAmount: StateFlow<Double> = _customPaidAmount.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    // Scanner & Action States
    private val _scanState = MutableStateFlow<UiState<FruitScanResult>?>(null)
    val scanState: StateFlow<UiState<FruitScanResult>?> = _scanState.asStateFlow()

    private val _actionLoading = MutableStateFlow(false)
    val actionLoading: StateFlow<Boolean> = _actionLoading.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastGeneratedInvoice = MutableStateFlow<Pair<InvoiceRecord, List<SaleItemRecord>>?>(null)
    val lastGeneratedInvoice: StateFlow<Pair<InvoiceRecord, List<SaleItemRecord>>?> = _lastGeneratedInvoice.asStateFlow()

    fun setDateFilter(filter: DateRangeFilter) {
        _dateFilter.value = filter
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastInvoice() {
        _lastGeneratedInvoice.value = null
    }

    fun clearScanState() {
        _scanState.value = null
    }

    fun scanFruitImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanState.value = UiState.Loading
            val fruits = (fruitsState.value as? UiState.Success)?.data
                ?.map { CatalogFruit(it.id, it.nameEn, it.nameBn, it.category, it.emoji) }
                ?.takeIf { it.isNotEmpty() }
                ?: FruitCatalog.DEFAULT_FRUITS
            val result = scannerService.identifyFruit(bitmap, fruits)
            _scanState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "AI fruit scan failed.") }
            )
        }
    }

    fun addProductPurchase(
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
        notes: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val resolvedFruitId = if (fruitId.isBlank()) {
                repository.addCustomFruitIfMissing(nameEn, nameBn, category, emoji).getOrElse {
                    _actionLoading.value = false
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to save fruit."
                    return@launch
                }
            } else fruitId

            val res = repository.addProductPurchase(
                fruitId = resolvedFruitId,
                nameEn = nameEn,
                nameBn = nameBn,
                category = category,
                emoji = emoji,
                quantityKg = quantityKg,
                purchasePricePerKg = purchasePricePerKg,
                sellingPricePerKg = sellingPricePerKg,
                purchaseDateMs = purchaseDateMs,
                supplierName = supplierName,
                imageLocalPath = imageLocalPath,
                invoiceLocalPath = invoiceLocalPath,
                documentLocalPath = documentLocalPath,
                notes = notes
            )
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "$nameEn (${FormatUtils.kg(quantityKg)}) added to inventory."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to add product."
            }
        }
    }

    fun quickStockAndAddToCart(
        fruit: CatalogFruit,
        quantityKg: Double,
        purchasePricePerKg: Double,
        sellingPricePerKg: Double
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val resolvedFruitId = if (fruit.id.isBlank()) {
                repository.addCustomFruitIfMissing(fruit.nameEn, fruit.nameBn, fruit.category, fruit.emoji).getOrElse {
                    _actionLoading.value = false
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to save fruit."
                    return@launch
                }
            } else {
                fruit.id
            }

            val res = repository.addProductPurchase(
                fruitId = resolvedFruitId,
                nameEn = fruit.nameEn,
                nameBn = fruit.nameBn,
                category = fruit.category,
                emoji = fruit.emoji,
                quantityKg = quantityKg,
                purchasePricePerKg = purchasePricePerKg,
                sellingPricePerKg = sellingPricePerKg,
                purchaseDateMs = System.currentTimeMillis(),
                supplierName = null,
                imageLocalPath = null,
                invoiceLocalPath = null,
                documentLocalPath = null,
                notes = "Quick stocked from Sales"
            )
            _actionLoading.value = false
            res.onSuccess { product ->
                addToCart(product, minOf(1.0, quantityKg))
                _feedbackMessage.value = "${fruit.nameEn} (${FormatUtils.kg(quantityKg)}) stocked & added to cart!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to stock ${fruit.nameEn}."
            }
        }
    }

    fun adjustStock(productId: String, movementType: String, deltaKg: Double, note: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.adjustStock(productId, movementType, deltaKg, note)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Stock updated ($movementType)."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Stock update failed."
            }
        }
    }

    fun updateProductInfo(
        productId: String,
        purchasePricePerKg: Double,
        sellingPricePerKg: Double,
        lowStockThresholdKg: Double
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateProductInfo(productId, purchasePricePerKg, sellingPricePerKg, lowStockThresholdKg)
            _actionLoading.value = false
            res.onSuccess {
                _feedbackMessage.value = "Product pricing updated."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Update failed."
            }
        }
    }

    // Cart Operations
    fun addToCart(product: ProductEntity, kg: Double = 1.0) {
        if (product.availableKg <= 0.0) {
            _feedbackMessage.value = "${product.nameEn} is out of stock."
            return
        }
        val current = _cartItems.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.product.id == product.id }
        if (existingIdx >= 0) {
            val item = current[existingIdx]
            val newQty = (item.quantityKg + kg).coerceAtMost(product.availableKg)
            current[existingIdx] = item.copy(quantityKg = newQty)
        } else {
            current.add(
                CartItem(
                    product = product,
                    quantityKg = kg.coerceAtMost(product.availableKg),
                    sellingPricePerKg = product.sellingPricePerKg
                )
            )
        }
        _cartItems.value = current
    }

    fun updateCartItem(productId: String, quantityKg: Double, sellingPricePerKg: Double) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            val item = current[idx]
            if (quantityKg <= 0.0) {
                current.removeAt(idx)
            } else {
                current[idx] = item.copy(
                    quantityKg = quantityKg.coerceAtMost(item.product.availableKg),
                    sellingPricePerKg = sellingPricePerKg.coerceAtLeast(0.0)
                )
            }
            _cartItems.value = current
        }
    }

    fun removeFromCart(productId: String) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cartDiscount.value = 0.0
        _paymentOption.value = PaymentOption.FULL
        _customPaidAmount.value = 0.0
        _selectedCustomer.value = null
    }

    fun setDiscount(discount: Double) {
        _cartDiscount.value = discount.coerceAtLeast(0.0)
    }

    fun setPaymentOption(option: PaymentOption) {
        _paymentOption.value = option
    }

    fun setCustomPaidAmount(amount: Double) {
        _customPaidAmount.value = amount.coerceAtLeast(0.0)
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
    }

    fun completeSale(
        newCustomerName: String?,
        newCustomerPhone: String?,
        saveNewCustomer: Boolean
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            _feedbackMessage.value = "Cart is empty."
            return
        }
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.completeSale(
                cartItems = items,
                discount = _cartDiscount.value,
                paymentOption = _paymentOption.value,
                customPaidAmount = _customPaidAmount.value,
                selectedCustomer = _selectedCustomer.value,
                newCustomerName = newCustomerName,
                newCustomerPhone = newCustomerPhone,
                saveNewCustomer = saveNewCustomer
            )
            _actionLoading.value = false
            res.onSuccess { invoicePair ->
                clearCart()
                _lastGeneratedInvoice.value = invoicePair
                _feedbackMessage.value = "Sale completed! Invoice #${invoicePair.first.invoiceNumber}"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Sale could not be completed."
            }
        }
    }

    // Customers
    fun addCustomer(name: String, phone: String, notes: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.addCustomer(name, phone, notes)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Customer saved." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save customer." }
        }
    }

    fun updateCustomer(customerId: String, name: String, phone: String, notes: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateCustomer(customerId, name, phone, notes)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Customer updated." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update customer." }
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.deleteCustomer(customer)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Customer deleted." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Cannot delete customer." }
        }
    }

    fun receiveCustomerDuePayment(customerId: String, amount: Double, note: String?) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.receiveCustomerDuePayment(customerId, amount, note)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Due payment of ${FormatUtils.bdt(amount)} received." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Payment failed." }
        }
    }

    // Expenses
    fun addExpense(
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        expenseDateMs: Long,
        description: String?,
        receiptLocalPath: String?
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.addExpense(title, amount, categoryId, categoryName, expenseDateMs, description, receiptLocalPath)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Expense recorded." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to record expense." }
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.deleteExpense(expenseId)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Expense deleted." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun addCustomExpenseCategory(name: String) {
        viewModelScope.launch {
            val res = repository.addCustomExpenseCategory(name)
            res.onSuccess { _feedbackMessage.value = "Category '$name' added." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to add category." }
        }
    }

    fun updateShopProfile(
        shopName: String,
        ownerName: String,
        phone: String,
        address: String?,
        businessInfo: String?,
        logoLocalPath: String?
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.updateShopProfile(shopName, ownerName, phone, address, businessInfo, logoLocalPath)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Shop profile updated." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update profile." }
        }
    }

    // Partners & Team Group Chat
    fun addPartner(
        name: String,
        phone: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.addShopPartner(name, phone, password)
            _actionLoading.value = false
            res.onSuccess { partner ->
                _feedbackMessage.value = "Partner ${partner.name} added! They can now log in and view shop stock."
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to add partner."
            }
        }
    }

    fun removePartner(partner: ShopPartner) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.removeShopPartner(partner)
            _actionLoading.value = false
            res.onSuccess { _feedbackMessage.value = "Partner ${partner.name} removed." }
                .onFailure { err -> _feedbackMessage.value = err.localizedMessage ?: "Failed to remove partner." }
        }
    }

    fun sendTextMessage(
        senderId: String,
        senderName: String,
        senderRole: String,
        text: String
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val res = repository.sendChatMessage(
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                messageType = "TEXT",
                textContent = text
            )
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to send message."
            }
        }
    }

    fun sendPhotoMessage(
        senderId: String,
        senderName: String,
        senderRole: String,
        caption: String?,
        mediaBase64: String?,
        localPath: String?
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.sendChatMessage(
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                messageType = "PHOTO",
                textContent = caption,
                mediaBase64 = mediaBase64,
                mediaLocalPath = localPath
            )
            _actionLoading.value = false
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to send photo."
            }
        }
    }

    fun sendAudioMessage(
        senderId: String,
        senderName: String,
        senderRole: String,
        mediaBase64: String?,
        localPath: String?,
        durationMs: Long
    ) {
        viewModelScope.launch {
            _actionLoading.value = true
            val res = repository.sendChatMessage(
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                messageType = "AUDIO",
                mediaBase64 = mediaBase64,
                mediaLocalPath = localPath,
                audioDurationMs = durationMs
            )
            _actionLoading.value = false
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to send audio."
            }
        }
    }

    private fun computeMetrics(
        products: List<ProductEntity>,
        sales: List<SaleRecord>,
        saleItems: List<SaleItemRecord>,
        purchases: List<PurchaseRecord>,
        customers: List<CustomerEntity>,
        payments: List<CustomerPaymentRecord>,
        expenses: List<ExpenseRecord>,
        filter: DateRangeFilter
    ): DashboardMetrics {
        val todayStart = FormatUtils.startOfTodayMs()
        val monthStart = FormatUtils.startOfMonthMs()
        val filterStart = when (filter) {
            DateRangeFilter.TODAY -> todayStart
            DateRangeFilter.WEEKLY -> FormatUtils.startOfWeekMs()
            DateRangeFilter.MONTHLY -> monthStart
            DateRangeFilter.YEARLY -> FormatUtils.startOfYearMs()
            DateRangeFilter.ALL -> 0L
        }

        val todaysSales = sales.filter { it.saleDateMs >= todayStart }.sumOf { it.grandTotal }
        val todaysPurchase = purchases.filter { it.purchaseDateMs >= todayStart }.sumOf { it.totalCost }
        val totalStockValue = products.sumOf { it.availableKg * it.purchasePricePerKg }
        val totalStockKg = products.sumOf { it.availableKg }
        val totalEstSelling = products.sumOf { it.availableKg * it.sellingPricePerKg }
        val inStockCount = products.count { it.availableKg > 0.0 }
        val totalDue = customers.sumOf { it.remainingDue }
        val thisMonthSales = sales.filter { it.saleDateMs >= monthStart }.sumOf { it.grandTotal }

        val filteredSalesList = sales.filter { it.saleDateMs >= filterStart }
        val filteredPurchasesList = purchases.filter { it.purchaseDateMs >= filterStart }
        val filteredExpensesList = expenses.filter { it.expenseDateMs >= filterStart }
        val filteredPaymentsList = payments.filter { it.paymentDateMs >= filterStart }
        val filteredItems = saleItems.filter { it.saleDateMs >= filterStart }

        val filteredSalesTotal = filteredSalesList.sumOf { it.grandTotal }
        val filteredPurchasesTotal = filteredPurchasesList.sumOf { it.totalCost }
        val filteredExpensesTotal = filteredExpensesList.sumOf { it.amount }
        // Cash received from sales without linked customer + customer payments received (do NOT count customer dues as cash!)
        val walkInCash = filteredSalesList.filter { it.customerId == null }.sumOf { it.paidAmount }
        val customerCash = filteredPaymentsList.sumOf { it.amount }
        val filteredCashReceived = walkInCash + customerCash

        val cogs = filteredItems.sumOf { it.quantityKg * it.purchasePricePerKg }
        val filteredGrossProfit = filteredSalesTotal - cogs
        val filteredNetProfit = filteredGrossProfit - filteredExpensesTotal

        val allCogs = saleItems.sumOf { it.quantityKg * it.purchasePricePerKg }
        val allSalesTotal = sales.sumOf { it.grandTotal }
        val allExpensesTotal = expenses.sumOf { it.amount }
        val totalProfit = allSalesTotal - allCogs - allExpensesTotal

        // Daily chart (last 7 days)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val dailyPoints = (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val start = cal.timeInMillis
            val end = start + 86_400_000L
            val sum = sales.filter { it.saleDateMs in start until end }.sumOf { it.grandTotal }
            ChartPoint(dayFmt.format(Date(start)), sum)
        }

        // Monthly chart (last 6 months)
        val monthFmt = SimpleDateFormat("MMM", Locale.US)
        val monthlyPoints = (5 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, -offset)
            val start = cal.timeInMillis
            cal.add(Calendar.MONTH, 1)
            val end = cal.timeInMillis
            val sum = sales.filter { it.saleDateMs in start until end }.sumOf { it.grandTotal }
            ChartPoint(monthFmt.format(Date(start)), sum)
        }

        return DashboardMetrics(
            todaysSales = todaysSales,
            todaysPurchase = todaysPurchase,
            totalStockValue = totalStockValue,
            totalStockKg = totalStockKg,
            totalEstimatedSellingValue = totalEstSelling,
            totalProductsInStock = inStockCount,
            totalCustomerDue = totalDue,
            totalProfit = totalProfit,
            thisMonthSales = thisMonthSales,
            totalExpenses = filteredExpensesTotal,
            filteredSales = filteredSalesTotal,
            filteredPurchases = filteredPurchasesTotal,
            filteredExpenses = filteredExpensesTotal,
            filteredPaymentsReceived = filteredCashReceived,
            filteredGrossProfit = filteredGrossProfit,
            filteredNetProfit = filteredNetProfit,
            recentSales = sales.sortedByDescending { it.saleDateMs }.take(5),
            recentPurchases = purchases.sortedByDescending { it.purchaseDateMs }.take(5),
            lowStockAlerts = products.filter { it.availableKg > 0.0 && it.availableKg <= it.lowStockThresholdKg },
            outOfStockAlerts = products.filter { it.availableKg <= 0.0 },
            recentPayments = payments.sortedByDescending { it.paymentDateMs }.take(5),
            dailyChart = dailyPoints,
            monthlyChart = monthlyPoints
        )
    }
}
