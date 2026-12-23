package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

data class CartEntry(
    val component: ComponentEntity,
    val quantity: Int
) {
    val lineTotalPkr: Int get() = component.pricePkr * quantity
}

class AppViewModel(
    application: Application,
    private val cloudRepo: CloudSyncRepository = CloudSyncRepository(application),
    private val currentUserId: String = "",
    private val currentUserName: String = "Mughal Mart Member",
    private val currentUserEmail: String = ""
) : AndroidViewModel(application) {
    private fun isOwnerGoogleAccount(): Boolean =
        currentUserEmail.equals(SecurityHelper.OWNER_ADMIN_EMAIL, ignoreCase = true)

    private fun isMaskedPhone(phone: String): Boolean =
        phone.isBlank() || phone == "Verify in Hub" || phone == "Hidden until accepted"
    private val db = AppDatabase.getInstance(application)
    val repo = MarketplaceRepository(db)
    private val securityPrefs = application.getSharedPreferences("mart_security_prefs", Context.MODE_PRIVATE)

    // Cloud Sync State
    private val _cloudSyncedCount = MutableStateFlow(0)
    val cloudSyncedCount: StateFlow<Int> = _cloudSyncedCount.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    @Volatile
    private var lastPrivilegedActivityMillis: Long = 0L

    // Reactive Database Streams
    val allComponents: StateFlow<List<ComponentEntity>> = repo.allComponents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val approvedComponents: StateFlow<List<ComponentEntity>> = repo.approvedComponents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingComponents: StateFlow<List<ComponentEntity>> = repo.pendingComponents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val partners: StateFlow<List<PartnerEntity>> = repo.allPartners
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val staffList: StateFlow<List<StaffEntity>> = repo.allStaff
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val orders: StateFlow<List<CustomerOrderEntity>> = repo.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val restocks: StateFlow<List<RestockOrderEntity>> = repo.allRestocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val missingRequests: StateFlow<List<MissingPartRequestEntity>> = repo.allMissingRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val rules: StateFlow<BusinessRulesEntity> = repo.businessRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessRulesEntity())
    val isOwnerSetupRequired: StateFlow<Boolean> = rules
        .map { it.ownerPinHash.isBlank() || SecurityHelper.verifySecret("1234", it.ownerPinHash) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val posSaleBalances: StateFlow<List<PosSaleBalanceEntity>> = repo.posSaleBalances
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Role & Session
    private val _currentRole = MutableStateFlow(UserRole.CUSTOMER)
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _selectedCity = MutableStateFlow("Karachi")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _activePartnerId = MutableStateFlow<String?>(null)
    val activePartnerId: StateFlow<String?> = _activePartnerId.asStateFlow()

    private val _activeStaffId = MutableStateFlow<String?>(null)
    val activeStaffId: StateFlow<String?> = _activeStaffId.asStateFlow()

    // Strict Portal Lock States (no portal opens without valid ID/Password/PIN)
    private val _isOwnerUnlocked = MutableStateFlow(false)
    val isOwnerUnlocked: StateFlow<Boolean> = _isOwnerUnlocked.asStateFlow()

    private val _isPartnerAuthenticated = MutableStateFlow(false)
    val isPartnerAuthenticated: StateFlow<Boolean> = _isPartnerAuthenticated.asStateFlow()

    private val _isStaffAuthenticated = MutableStateFlow(false)
    val isStaffAuthenticated: StateFlow<Boolean> = _isStaffAuthenticated.asStateFlow()

    private val _pendingLoginRole = MutableStateFlow<UserRole?>(null)
    val pendingLoginRole: StateFlow<UserRole?> = _pendingLoginRole.asStateFlow()

    private val _soundAlertEnabled = MutableStateFlow(true)
    val soundAlertEnabled: StateFlow<Boolean> = _soundAlertEnabled.asStateFlow()

    // Search & Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    // Shopping Cart (Customer)
    private val _cart = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val cart: StateFlow<Map<Long, Int>> = _cart.asStateFlow()

    // Restock Quantities (Partner Bulk Sheet)
    private val _restockDraft = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val restockDraft: StateFlow<Map<Long, Int>> = _restockDraft.asStateFlow()

    // Transient UI Messages (Toast/Snackbar)
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    // Track last pending count for Partner chime alert
    private val lastPendingCount = AtomicInteger(-1)

    // Sub-50ms In-Memory Inverted Index for 10,500+ items
    val catalogIndex: StateFlow<FastCatalogIndex?> = approvedComponents
        .map { items ->
            if (items.isEmpty()) null
            else withContext(Dispatchers.Default) { FastCatalogIndex(items) }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _lastSearchLatencyMs = MutableStateFlow(0L)
    val lastSearchLatencyMs: StateFlow<Long> = _lastSearchLatencyMs.asStateFlow()

    val isCatalogReady: StateFlow<Boolean> = catalogIndex
        .map { it != null && it.items.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Derived Search Results (runs in <50ms against in-memory inverted index)
    val searchResults: StateFlow<List<SearchResult>> = combine(
        _searchQuery,
        catalogIndex,
        _selectedCategory
    ) { query, index, category ->
        if (index == null) {
            emptyList()
        } else {
            val t0 = System.nanoTime()
            val hits = withContext(Dispatchers.Default) {
                index.search(query, category, limit = 80)
            }
            _lastSearchLatencyMs.value = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            hits
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePartner: StateFlow<PartnerEntity?> = combine(
        partners,
        _activePartnerId,
        _isPartnerAuthenticated
    ) { list, id, authed ->
        if (!authed || id == null) null else list.firstOrNull { it.partnerId == id && it.isActive }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeStaff: StateFlow<StaffEntity?> = combine(
        staffList,
        _activeStaffId,
        _isStaffAuthenticated
    ) { list, id, authed ->
        if (!authed || id == null) null else list.firstOrNull { it.staffId == id && it.isActive }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val cartEntries: StateFlow<List<CartEntry>> = combine(_cart, allComponents) { map, comps ->
        val byId = comps.associateBy { it.id }
        map.entries.mapNotNull { (id, qty) ->
            val comp = byId[id] ?: return@mapNotNull null
            if (qty <= 0) null else CartEntry(comp, qty)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartSubtotalPkr: StateFlow<Int> = cartEntries
        .map { list -> list.sumOf { it.lineTotalPkr } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val cartItemCount: StateFlow<Int> = cartEntries
        .map { list -> list.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repo.ensureSeeded()
        }
        if (currentUserId.isNotBlank()) {
            startCloudSync()
        }
        // Inactivity auto-lock watcher for privileged portals (15 minutes)
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                val anyUnlocked = _isOwnerUnlocked.value || _isPartnerAuthenticated.value || _isStaffAuthenticated.value
                if (anyUnlocked && lastPrivilegedActivityMillis > 0L) {
                    val idleMs = System.currentTimeMillis() - lastPrivilegedActivityMillis
                    if (idleMs >= SecurityHelper.PORTAL_AUTO_LOCK_MILLIS) {
                        lockAllPortals(reason = "Auto-locked after 15 min inactivity for your security.")
                    }
                }
            }
        }
        // Optional audio alert when new pending order arrives while in Partner mode
        viewModelScope.launch {
            orders.collect { list ->
                val pending = list.count { it.status == OrderStatus.PENDING.name }
                val prev = lastPendingCount.getAndSet(pending)
                if (prev >= 0 && pending > prev && _currentRole.value == UserRole.PARTNER && _soundAlertEnabled.value) {
                    playOrderChime()
                }
            }
        }
    }

    private fun startCloudSync() {
        viewModelScope.launch {
            _isCloudSyncing.value = true
            val res = cloudRepo.ensureUserProfile(
                displayName = currentUserName,
                city = _selectedCity.value,
                localCoins = rules.value.totalCustomerMughalCoins
            )
            res.onFailure { _cloudError.value = it.localizedMessage }
            _isCloudSyncing.value = false
        }

        // Observe live approved cloud catalog items and merge new ones into Room
        viewModelScope.launch {
            cloudRepo.observeApprovedCatalogItems()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _cloudError.value = (fsError ?: error).localizedMessage
                }
                .collect { cloudItems ->
                    _cloudSyncedCount.value = cloudItems.size
                    if (cloudItems.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            val existingByKey = allComponents.value.associateBy { it.normalizedKey }
                            val newLocalItems = mutableListOf<ComponentEntity>()
                            cloudItems.forEach { item ->
                                val key = item.normalizedKey.ifBlank { SecurityHelper.normalizePartKey(item.partNumber) }
                                if (key.isBlank()) return@forEach
                                val existing = existingByKey[key] ?: repo.findComponentByNormalizedKey(key)
                                val cloudPrice = item.pricePkr.toInt().coerceAtLeast(1)
                                val cloudStock = item.stockQty.toInt().coerceAtLeast(0)
                                val cloudAvailable = item.stockAvailable
                                val cloudStatus = item.approvalStatus.ifBlank { ApprovalStatus.APPROVED.name }
                                if (existing != null) {
                                    if (existing.pricePkr != cloudPrice ||
                                        existing.inStock != cloudAvailable ||
                                        existing.stockQty != cloudStock ||
                                        existing.approvalStatus != cloudStatus
                                    ) {
                                        repo.updateComponentPrice(existing.id, cloudPrice)
                                        repo.updateComponentStock(existing.id, cloudAvailable)
                                        repo.updateComponentApproval(
                                            existing.id,
                                            ApprovalStatus.entries.firstOrNull { it.name == cloudStatus } ?: ApprovalStatus.APPROVED
                                        )
                                    }
                                } else {
                                    newLocalItems.add(
                                        ComponentEntity(
                                            partNumber = item.partNumber.uppercase(),
                                            normalizedKey = key,
                                            title = item.title.ifBlank { item.partNumber },
                                            category = item.category.ifBlank { MartConstants.CATEGORIES.first() },
                                            packageType = item.packageType.ifBlank { "Standard" },
                                            specs = item.specs.ifBlank { "Standard Spec" },
                                            equivalentPart = item.equivalentPart.ifBlank { "-" },
                                            qualityTag = item.qualityTag.ifBlank { "Brand New Original" },
                                            pricePkr = cloudPrice,
                                            inStock = cloudAvailable,
                                            stockQty = cloudStock,
                                            keywords = item.keywords,
                                            approvalStatus = cloudStatus,
                                            submittedBy = item.submittedBy.ifBlank { "Cloud Mart" }
                                        )
                                    )
                                }
                            }
                            if (newLocalItems.isNotEmpty()) {
                                repo.insertComponents(newLocalItems)
                            }
                        }
                    }
                }
        }

        // Observe store_config/public (configurable commission %, default 0, and fallback timeout)
        viewModelScope.launch {
            cloudRepo.observeStoreConfig()
                .catch { /* keep local defaults if offline */ }
                .collect { cfg ->
                    withContext(Dispatchers.IO) {
                        val current = repo.getRulesOnce()
                        val cloudComm = cfg.partnerCommissionPercent.toDouble()
                        val cloudTimeout = cfg.fallbackTimeoutMinutes.toInt().coerceIn(1, 240)
                        if (current.globalCommissionPercent != cloudComm || current.fallbackTimeoutMinutes != cloudTimeout) {
                            repo.saveBusinessRules(
                                current.copy(
                                    globalCommissionPercent = cloudComm,
                                    fallbackTimeoutMinutes = cloudTimeout
                                )
                            )
                        }
                    }
                }
        }

        // Observe live store_orders broadcasts & sync transitions back to Room
        viewModelScope.launch {
            var initialized = false
            val seenBroadcasts = mutableSetOf<String>()
            cloudRepo.observeStoreOrders()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _cloudError.value = (fsError ?: error).localizedMessage
                }
                .collect { cloudOrders ->
                    withContext(Dispatchers.IO) {
                        cloudOrders.forEach { co ->
                            val code = co.orderCode.ifBlank { co.docId }
                            if (code.isBlank()) return@forEach
                            val existing = repo.findOrderByCode(code)
                            val legacyStatus = when (DispatchStatus.fromRaw(co.dispatchStatus)) {
                                DispatchStatus.BROADCAST_OPEN -> OrderStatus.PENDING.name
                                DispatchStatus.CLAIMED_BY_PARTNER,
                                DispatchStatus.PACKED,
                                DispatchStatus.OUT_FOR_DELIVERY -> OrderStatus.ACCEPTED.name
                                DispatchStatus.CLAIMED_BY_MART -> OrderStatus.MART_DISPATCHED.name
                                DispatchStatus.DELIVERED -> OrderStatus.DELIVERED.name
                            }
                            val ignoredCsv = co.ignoredByPartnerIds.joinToString(",")
                            val isBroadcastOpen = co.dispatchStatus == DispatchStatus.BROADCAST_OPEN.name
                            val canViewRealPhone = isOwnerGoogleAccount() ||
                                co.ownerId == currentUserId ||
                                (!isBroadcastOpen && co.assignedPartnerId == currentUserId)

                            val basePhone = existing?.customerPhone ?: "Hidden until accepted"
                            val resolvedPhone = when {
                                !canViewRealPhone && isBroadcastOpen -> "Hidden until accepted"
                                canViewRealPhone && isMaskedPhone(basePhone) -> {
                                    cloudRepo.fetchOrderContactPhone(code).getOrNull()?.takeIf { it.isNotBlank() } ?: basePhone
                                }
                                else -> basePhone
                            }

                            if (existing != null) {
                                repo.updateOrder(
                                    existing.copy(
                                        customerPhone = resolvedPhone,
                                        dispatchStatus = co.dispatchStatus,
                                        status = legacyStatus,
                                        acceptedByPartnerId = co.assignedPartnerId,
                                        acceptedByPartnerName = co.assignedPartnerName,
                                        deliveryNote = co.deliveryNote,
                                        ignoredByPartnerIds = ignoredCsv,
                                        commissionPercentSnapshot = co.commissionPercent.toDouble()
                                    )
                                )
                            } else {
                                repo.updateOrderOrInsert(
                                    CustomerOrderEntity(
                                        orderCode = code,
                                        customerName = co.customerName.ifBlank { "Customer" },
                                        customerPhone = resolvedPhone,
                                        city = co.city.ifBlank { "Karachi" },
                                        area = co.area.ifBlank { co.city },
                                        fullAddress = co.addressSummary.ifBlank { co.city },
                                        paymentMethod = co.paymentMethod.ifBlank { "Cash on Delivery" },
                                        itemsJson = co.itemsJson.ifBlank { "[]" },
                                        itemCount = co.itemCount.toInt().coerceAtLeast(1),
                                        subtotalPkr = co.subtotalPkr.toInt(),
                                        deliveryFeePkr = co.deliveryFeePkr.toInt(),
                                        totalPkr = co.totalPkr.toInt(),
                                        commissionPercentSnapshot = co.commissionPercent.toDouble(),
                                        status = legacyStatus,
                                        acceptedByPartnerId = co.assignedPartnerId,
                                        acceptedByPartnerName = co.assignedPartnerName,
                                        dispatchStatus = co.dispatchStatus,
                                        deliveryNote = co.deliveryNote,
                                        ignoredByPartnerIds = ignoredCsv
                                    )
                                )
                            }

                            if (initialized &&
                                isBroadcastOpen &&
                                code !in seenBroadcasts &&
                                _currentRole.value == UserRole.PARTNER
                            ) {
                                BroadcastNotifier.showBroadcastAlert(
                                    context = getApplication(),
                                    orderCode = code,
                                    city = co.city,
                                    area = co.area,
                                    itemCount = co.itemCount.toInt().coerceAtLeast(1),
                                    totalPkr = co.totalPkr.toInt()
                                )
                            }
                            if (isBroadcastOpen) {
                                seenBroadcasts.add(code)
                            }
                        }
                        initialized = true
                    }
                }
        }

        // Observe Partner accounts from Firestore so remote Partner devices get live approve/block/strikes updates
        viewModelScope.launch {
            cloudRepo.observePartners()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _cloudError.value = (fsError ?: error).localizedMessage
                }
                .collect { cloudPartners ->
                    withContext(Dispatchers.IO) {
                        cloudPartners.forEach { cp ->
                            val pid = cp.partnerId.ifBlank { cp.docId }
                            if (pid.isBlank()) return@forEach
                            repo.savePartner(
                                PartnerEntity(
                                    partnerId = pid,
                                    shopName = cp.shopName.ifBlank { pid },
                                    ownerName = cp.ownerName.ifBlank { "Partner" },
                                    city = cp.city.ifBlank { "Karachi" },
                                    phone = cp.phone,
                                    passwordHash = cp.passwordHash,
                                    rating = cp.rating.toFloat(),
                                    strikes = cp.strikes.toInt(),
                                    isActive = cp.isActive,
                                    canAcceptOrders = cp.canAcceptOrders,
                                    canBookRestock = cp.canBookRestock,
                                    canAddItems = false,
                                    totalCommissionOwedPkr = cp.totalCommissionOwedPkr,
                                    totalOrdersAccepted = cp.totalOrdersAccepted.toInt(),
                                    totalSalesPkr = cp.totalSalesPkr.toInt()
                                )
                            )
                            if (_activePartnerId.value == pid && !cp.isActive) {
                                withContext(Dispatchers.Main) {
                                    _isPartnerAuthenticated.value = false
                                    _activePartnerId.value = null
                                    if (_currentRole.value == UserRole.PARTNER) {
                                        _currentRole.value = UserRole.CUSTOMER
                                    }
                                    showMessage("Your Partner account was suspended by Owner.")
                                }
                            }
                        }
                    }
                }
        }

        // Observe B2B partner_restock_orders (Owner sees all incoming; Partner sees strictly own status updates)
        viewModelScope.launch {
            cloudRepo.observePartnerRestockOrders(isOwner = isOwnerGoogleAccount())
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _cloudError.value = (fsError ?: error).localizedMessage
                }
                .collect { cloudRestocks ->
                    withContext(Dispatchers.IO) {
                        cloudRestocks.forEach { cr ->
                            val code = cr.restockCode.ifBlank { cr.docId }
                            if (code.isBlank()) return@forEach
                            repo.placeRestockOrder(
                                RestockOrderEntity(
                                    restockCode = code,
                                    partnerId = cr.partnerId,
                                    partnerShopName = cr.partnerShopName,
                                    partnerCity = cr.partnerCity,
                                    partnerPhone = "",
                                    itemsJson = cr.itemsJson,
                                    subtotalPkr = cr.subtotalPkr.toInt(),
                                    discountPercent = cr.discountPercent.toDouble(),
                                    discountAmountPkr = (cr.subtotalPkr - cr.totalPkr).toDouble().coerceAtLeast(0.0),
                                    totalPkr = cr.totalPkr.toInt(),
                                    status = cr.status,
                                    courierName = cr.courierName,
                                    bilteeTracking = cr.bilteeTracking,
                                    createdAtMillis = cr.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    updatedAtMillis = cr.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
        }
    }

    fun syncNow() {
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google to sync online.")
            return
        }
        viewModelScope.launch {
            _isCloudSyncing.value = true
            val res = cloudRepo.ensureUserProfile(
                displayName = currentUserName,
                city = _selectedCity.value,
                localCoins = rules.value.totalCustomerMughalCoins
            )
            _isCloudSyncing.value = false
            res.onSuccess {
                _cloudError.value = null
                showMessage("Cloud synced! ${_cloudSyncedCount.value} online catalog items connected.")
            }.onFailure {
                _cloudError.value = it.localizedMessage
                showMessage("Sync issue: ${it.localizedMessage ?: "Check internet connection"}")
            }
        }
    }

    private fun touchPrivilegedActivity() {
        lastPrivilegedActivityMillis = System.currentTimeMillis()
    }

    fun showMessage(msg: String) {
        _message.value = msg
    }

    fun clearMessage() {
        _message.value = null
    }

    fun setCity(city: String) {
        _selectedCity.value = city
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                cloudRepo.updatePreferredCity(city)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun toggleSoundAlert() {
        _soundAlertEnabled.value = !_soundAlertEnabled.value
    }

    // --- Strict Role Locking & Real Credential Login ---
    fun quickSwitchRole(role: UserRole) {
        when (role) {
            UserRole.CUSTOMER -> {
                _currentRole.value = UserRole.CUSTOMER
                _pendingLoginRole.value = null
            }
            UserRole.PARTNER -> {
                if (_isPartnerAuthenticated.value && _activePartnerId.value != null &&
                    partners.value.any { it.partnerId == _activePartnerId.value && it.isActive }
                ) {
                    _currentRole.value = UserRole.PARTNER
                } else {
                    _isPartnerAuthenticated.value = false
                    _pendingLoginRole.value = UserRole.PARTNER
                }
            }
            UserRole.STAFF -> {
                if (_isStaffAuthenticated.value && _activeStaffId.value != null &&
                    staffList.value.any { it.staffId == _activeStaffId.value && it.isActive }
                ) {
                    _currentRole.value = UserRole.STAFF
                } else {
                    _isStaffAuthenticated.value = false
                    _pendingLoginRole.value = UserRole.STAFF
                }
            }
            UserRole.OWNER -> {
                if (_isOwnerUnlocked.value) {
                    _currentRole.value = UserRole.OWNER
                } else {
                    _pendingLoginRole.value = UserRole.OWNER
                }
            }
        }
    }

    fun openLoginDialog(role: UserRole) {
        _pendingLoginRole.value = if (role == UserRole.CUSTOMER) UserRole.OWNER else role
    }

    fun dismissLoginDialog() {
        _pendingLoginRole.value = null
    }

    fun lockAllPortals(reason: String = "All protected portals locked safely.") {
        _isOwnerUnlocked.value = false
        _isPartnerAuthenticated.value = false
        _activePartnerId.value = null
        _isStaffAuthenticated.value = false
        _activeStaffId.value = null
        _currentRole.value = UserRole.CUSTOMER
        _pendingLoginRole.value = null
        lastPrivilegedActivityMillis = 0L
        showMessage(reason)
    }

    fun logoutCurrentRole() {
        when (_currentRole.value) {
            UserRole.OWNER -> _isOwnerUnlocked.value = false
            UserRole.PARTNER -> {
                _isPartnerAuthenticated.value = false
                _activePartnerId.value = null
            }
            UserRole.STAFF -> {
                _isStaffAuthenticated.value = false
                _activeStaffId.value = null
            }
            UserRole.CUSTOMER -> Unit
        }
        _currentRole.value = UserRole.CUSTOMER
        _pendingLoginRole.value = null
        if (!_isOwnerUnlocked.value && !_isPartnerAuthenticated.value && !_isStaffAuthenticated.value) {
            lastPrivilegedActivityMillis = 0L
        }
        showMessage("Portal locked & signed out safely.")
    }

    private fun remainingLockoutSeconds(role: UserRole): Int {
        val until = securityPrefs.getLong("lockout_until_${role.name}", 0L)
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    private fun recordFailedAttempt(role: UserRole): String {
        val keyAttempts = "failed_attempts_${role.name}"
        val attempts = securityPrefs.getInt(keyAttempts, 0) + 1
        return if (attempts >= SecurityHelper.MAX_LOGIN_ATTEMPTS) {
            val until = System.currentTimeMillis() + SecurityHelper.LOCKOUT_DURATION_MILLIS
            securityPrefs.edit()
                .putInt(keyAttempts, 0)
                .putLong("lockout_until_${role.name}", until)
                .apply()
            "Too many wrong tries. Portal locked for ${SecurityHelper.LOCKOUT_DURATION_MILLIS / 1000}s."
        } else {
            securityPrefs.edit().putInt(keyAttempts, attempts).apply()
            val left = SecurityHelper.MAX_LOGIN_ATTEMPTS - attempts
            "Wrong credentials ($left attempt${if (left == 1) "" else "s"} left before 60s lock)."
        }
    }

    private fun resetFailedAttempts(role: UserRole) {
        securityPrefs.edit()
            .putInt("failed_attempts_${role.name}", 0)
            .putLong("lockout_until_${role.name}", 0L)
            .apply()
    }

    fun loginWithCredentials(
        role: UserRole,
        idInput: String,
        secretInput: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            if (role != UserRole.CUSTOMER) {
                val lockedSec = remainingLockoutSeconds(role)
                if (lockedSec > 0) {
                    onResult(false, "Too many wrong tries. Locked for ${lockedSec}s.")
                    return@launch
                }
            }

            when (role) {
                UserRole.CUSTOMER -> {
                    _currentRole.value = UserRole.CUSTOMER
                    _pendingLoginRole.value = null
                    onResult(true, "Welcome to Mughal Electronic Mart!")
                }
                UserRole.OWNER -> {
                    if (!isOwnerGoogleAccount()) {
                        onResult(false, "Owner Panel requires Google Sign-In with ${SecurityHelper.OWNER_ADMIN_EMAIL}.")
                        return@launch
                    }
                    val currentRules = repo.getRulesOnce()
                    val needsSetup = currentRules.ownerPinHash.isBlank() ||
                        SecurityHelper.verifySecret("1234", currentRules.ownerPinHash)

                    if (needsSetup) {
                        if (!SecurityHelper.isValidPassword(secretInput)) {
                            onResult(false, "Default PIN 1234 disabled. Set a strong Owner password (6+ chars).")
                            return@launch
                        }
                        val newHash = SecurityHelper.hashSecret(secretInput)
                        withContext(Dispatchers.IO) {
                            repo.saveBusinessRules(currentRules.copy(ownerPinHash = newHash))
                        }
                        resetFailedAttempts(UserRole.OWNER)
                        _isOwnerUnlocked.value = true
                        _currentRole.value = UserRole.OWNER
                        _pendingLoginRole.value = null
                        touchPrivilegedActivity()
                        onResult(true, "Owner PBKDF2 password configured & Control Room unlocked!")
                    } else if (SecurityHelper.verifySecret(secretInput, currentRules.ownerPinHash)) {
                        resetFailedAttempts(UserRole.OWNER)
                        if (SecurityHelper.needsRehash(currentRules.ownerPinHash)) {
                            withContext(Dispatchers.IO) {
                                repo.saveBusinessRules(
                                    currentRules.copy(ownerPinHash = SecurityHelper.hashSecret(secretInput))
                                )
                            }
                        }
                        _isOwnerUnlocked.value = true
                        _currentRole.value = UserRole.OWNER
                        _pendingLoginRole.value = null
                        touchPrivilegedActivity()
                        onResult(true, "Owner Control Room unlocked")
                    } else {
                        onResult(false, recordFailedAttempt(UserRole.OWNER))
                    }
                }
                UserRole.PARTNER -> {
                    val cleanedDigits = idInput.filter(Char::isDigit)
                    val partner = partners.value.firstOrNull {
                        it.partnerId.equals(idInput.trim(), ignoreCase = true) ||
                            (cleanedDigits.isNotEmpty() && it.phone.filter(Char::isDigit) == cleanedDigits)
                    }
                    when {
                        partner == null -> onResult(false, recordFailedAttempt(UserRole.PARTNER))
                        !partner.isActive -> onResult(false, "Partner account is suspended by Owner")
                        partner.passwordHash.isBlank() ->
                            onResult(false, "Password not set yet. Ask Owner to set a strong password in Owner Panel.")
                        !SecurityHelper.verifySecret(secretInput, partner.passwordHash) ->
                            onResult(false, recordFailedAttempt(UserRole.PARTNER))
                        else -> {
                            resetFailedAttempts(UserRole.PARTNER)
                            if (SecurityHelper.needsRehash(partner.passwordHash)) {
                                withContext(Dispatchers.IO) {
                                    repo.savePartner(
                                        partner.copy(passwordHash = SecurityHelper.hashSecret(secretInput))
                                    )
                                }
                            }
                            _isPartnerAuthenticated.value = true
                            _activePartnerId.value = partner.partnerId
                            _selectedCity.value = partner.city
                            _currentRole.value = UserRole.PARTNER
                            _pendingLoginRole.value = null
                            touchPrivilegedActivity()
                            onResult(true, "Online as ${partner.shopName}")
                        }
                    }
                }
                UserRole.STAFF -> {
                    val staff = staffList.value.firstOrNull {
                        it.staffId.equals(idInput.trim(), ignoreCase = true)
                    }
                    when {
                        staff == null -> onResult(false, recordFailedAttempt(UserRole.STAFF))
                        !staff.isActive -> onResult(false, "Staff account is disabled by Owner")
                        staff.passwordHash.isBlank() ->
                            onResult(false, "Password not set yet. Ask Owner to set a strong password in Owner Panel.")
                        !SecurityHelper.verifySecret(secretInput, staff.passwordHash) ->
                            onResult(false, recordFailedAttempt(UserRole.STAFF))
                        else -> {
                            resetFailedAttempts(UserRole.STAFF)
                            if (SecurityHelper.needsRehash(staff.passwordHash)) {
                                withContext(Dispatchers.IO) {
                                    repo.saveStaff(
                                        staff.copy(passwordHash = SecurityHelper.hashSecret(secretInput))
                                    )
                                }
                            }
                            _isStaffAuthenticated.value = true
                            _activeStaffId.value = staff.staffId
                            _currentRole.value = UserRole.STAFF
                            _pendingLoginRole.value = null
                            touchPrivilegedActivity()
                            onResult(true, "Signed in as ${staff.name}")
                        }
                    }
                }
            }
        }
    }

    // --- Cart Operations ---
    fun addToCart(component: ComponentEntity, addQty: Int = 1) {
        if (!component.inStock) {
            showMessage("${component.partNumber} is currently Out of Stock")
            return
        }
        val maxRetail = rules.value.maxRetailQty
        val current = _cart.value[component.id] ?: 0
        val next = (current + addQty).coerceAtMost(maxRetail)
        if (current + addQty > maxRetail) {
            showMessage("Max retail qty is $maxRetail pcs. Contact Mart for Bulk Quote.")
        }
        _cart.value = _cart.value.toMutableMap().apply { put(component.id, next) }
    }

    fun setCartQty(componentId: Long, qty: Int) {
        val maxRetail = rules.value.maxRetailQty
        _cart.value = _cart.value.toMutableMap().apply {
            if (qty <= 0) remove(componentId) else put(componentId, qty.coerceAtMost(maxRetail))
        }
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun importWhatsAppTextToCart(rawText: String): ParsedListResult {
        val result = ListParser.parseRawText(rawText, approvedComponents.value, catalogIndex.value)
        if (result.matched.isNotEmpty()) {
            val map = _cart.value.toMutableMap()
            val maxRetail = rules.value.maxRetailQty
            result.matched.forEach { item ->
                val cur = map[item.componentId] ?: 0
                map[item.componentId] = (cur + item.quantity).coerceAtMost(maxRetail)
            }
            _cart.value = map
            showMessage("Added ${result.matched.size} matched part(s) to cart!")
        } else {
            showMessage("No matching parts found in pasted text.")
        }
        return result
    }

    fun placeCustomerOrder(
        customerName: String,
        customerPhone: String,
        city: String,
        area: String,
        fullAddress: String,
        paymentMethod: PaymentMethod,
        policyAccepted: Boolean,
        onSuccess: (CustomerOrderEntity) -> Unit
    ) {
        val entries = cartEntries.value
        val curRules = rules.value
        val subtotal = entries.sumOf { it.lineTotalPkr }
        if (entries.isEmpty()) {
            showMessage("Your cart is empty")
            return
        }
        if (subtotal < curRules.minOrderPkr) {
            showMessage("Minimum order is ${formatPkr(curRules.minOrderPkr)}")
            return
        }
        if (!SecurityHelper.isValidPakistaniMobile(customerPhone)) {
            showMessage("Enter valid Pakistani mobile (03xx-xxxxxxx)")
            return
        }
        if (customerName.isBlank() || fullAddress.isBlank()) {
            showMessage("Please fill customer name and full address")
            return
        }
        if (!policyAccepted) {
            showMessage("Please accept the electronics warranty policy")
            return
        }

        val deliveryFee = if (city.equals(MartConstants.MAIN_MART_CITY, ignoreCase = true) ||
            partners.value.any { it.isActive && it.city.equals(city, ignoreCase = true) }
        ) curRules.sameCityDeliveryPkr else curRules.interCityDeliveryPkr

        val total = subtotal + deliveryFee
        val coins = ((subtotal / 100) * curRules.mughalCoinsPer100Pkr).coerceAtLeast(1)
        val lineItems = entries.map {
            OrderLineItem(
                componentId = it.component.id,
                partNumber = it.component.partNumber,
                packageType = it.component.packageType,
                qualityTag = it.component.qualityTag,
                unitPricePkr = it.component.pricePkr,
                quantity = it.quantity
            )
        }
        val commissionSnapshot = curRules.globalCommissionPercent
        val orderCode = "MEM-${(1050..9999).random()}"
        val order = CustomerOrderEntity(
            orderCode = orderCode,
            customerName = SecurityHelper.sanitizeText(customerName, 100),
            customerPhone = SecurityHelper.formatMobileDisplay(customerPhone),
            city = SecurityHelper.sanitizeText(city, 50),
            area = SecurityHelper.sanitizeText(area, 100).ifBlank { city },
            fullAddress = SecurityHelper.sanitizeText(fullAddress, 300),
            paymentMethod = paymentMethod.label,
            itemsJson = lineItems.toJsonString(),
            itemCount = lineItems.sumOf { it.quantity },
            subtotalPkr = subtotal,
            deliveryFeePkr = deliveryFee,
            totalPkr = total,
            commissionPercentSnapshot = commissionSnapshot,
            mughalCoinsEarned = coins,
            status = OrderStatus.PENDING.name,
            dispatchStatus = DispatchStatus.BROADCAST_OPEN.name,
            policyAccepted = true,
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.placeCustomerOrder(order)
            if (currentUserId.isNotBlank()) {
                cloudRepo.syncOrderWithPrivateContact(order)
                cloudRepo.publishStoreOrder(order, commissionSnapshot.toInt())
            }
            if (_soundAlertEnabled.value) {
                BroadcastNotifier.showBroadcastAlert(
                    context = getApplication(),
                    orderCode = orderCode,
                    city = order.city,
                    area = order.area,
                    itemCount = order.itemCount,
                    totalPkr = order.totalPkr
                )
            }
            withContext(Dispatchers.Main) {
                clearCart()
                showMessage("Order $orderCode broadcasted to partners! +$coins Coins earned.")
                onSuccess(order)
            }
        }
    }

    fun submitParchaPhotoOrder(
        customerName: String,
        customerPhone: String,
        city: String,
        area: String,
        fullAddress: String,
        rawText: String,
        photoUri: String?,
        onSuccess: (CustomerOrderEntity) -> Unit
    ) {
        if (!SecurityHelper.isValidPakistaniMobile(customerPhone)) {
            showMessage("Enter valid Pakistani mobile (03xx-xxxxxxx)")
            return
        }
        if (customerName.isBlank()) {
            showMessage("Please enter your name")
            return
        }
        if (photoUri == null && rawText.isBlank()) {
            showMessage("Please attach a Parcha photo or paste your parts list")
            return
        }
        val orderCode = "PRC-${(2000..9999).random()}"
        viewModelScope.launch(Dispatchers.IO) {
            val persistedPhotoUri = photoUri?.let { copyParchaImageToInternalStorage(it) } ?: photoUri
            val order = CustomerOrderEntity(
                orderCode = orderCode,
                customerName = SecurityHelper.sanitizeText(customerName, 100),
                customerPhone = SecurityHelper.formatMobileDisplay(customerPhone),
                city = SecurityHelper.sanitizeText(city, 50),
                area = SecurityHelper.sanitizeText(area, 100).ifBlank { city },
                fullAddress = SecurityHelper.sanitizeText(fullAddress, 300).ifBlank { "$city (Verify on call)" },
                paymentMethod = PaymentMethod.COD.label,
                itemsJson = "[]",
                itemCount = 1,
                subtotalPkr = 0,
                deliveryFeePkr = rules.value.sameCityDeliveryPkr,
                totalPkr = rules.value.sameCityDeliveryPkr,
                mughalCoinsEarned = 25,
                status = OrderStatus.PENDING.name,
                dispatchStatus = DispatchStatus.BROADCAST_OPEN.name,
                commissionPercentSnapshot = rules.value.globalCommissionPercent,
                isParchaOrder = true,
                parchaPhotoUri = persistedPhotoUri,
                parchaRawText = SecurityHelper.sanitizeText(rawText, 500).ifBlank { null },
                policyAccepted = true
            )
            repo.placeCustomerOrder(order)
            if (currentUserId.isNotBlank()) {
                cloudRepo.syncOrderWithPrivateContact(order)
                cloudRepo.publishStoreOrder(order, rules.value.globalCommissionPercent.toInt())
            }
            withContext(Dispatchers.Main) {
                showMessage("Parcha order $orderCode broadcasted for billing & dispatch!")
                onSuccess(order)
            }
        }
    }

    private fun copyParchaImageToInternalStorage(sourceUriString: String): String? {
        return runCatching {
            val sourceUri = Uri.parse(sourceUriString)
            if (sourceUri.scheme == "file") return sourceUriString
            val dir = File(getApplication<Application>().filesDir, "parchas").apply { mkdirs() }
            val dest = File(dir, "parcha_${System.currentTimeMillis()}.jpg")
            getApplication<Application>().contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    // --- Missing Part Request ---
    fun submitMissingPartRequest(queryText: String) {
        if (queryText.isBlank()) return
        val requesterName = when (_currentRole.value) {
            UserRole.PARTNER -> activePartner.value?.shopName ?: "Partner"
            UserRole.STAFF -> activeStaff.value?.name ?: "Staff"
            UserRole.OWNER -> "Owner"
            UserRole.CUSTOMER -> "Customer"
        }
        val req = MissingPartRequestEntity(
            queryText = SecurityHelper.sanitizeText(queryText, 120),
            requestedByRole = _currentRole.value.label,
            requestedByName = SecurityHelper.sanitizeText(requesterName, 100),
            city = SecurityHelper.sanitizeText(_selectedCity.value, 50)
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.submitMissingPartRequest(req)
            if (currentUserId.isNotBlank()) {
                cloudRepo.syncMissingPartRequest(req)
            }
            withContext(Dispatchers.Main) {
                showMessage("Missing part \"${req.queryText}\" reported to Main Mart!")
            }
        }
    }

    // --- Partner Broadcast & Fail-Closed Atomic Fulfillment Actions ---
    fun acceptOrderAsPartner(order: CustomerOrderEntity) {
        val partner = activePartner.value ?: return
        if (!partner.canAcceptOrders || !partner.isActive) {
            showMessage("Accepting orders is disabled for your Partner account")
            return
        }
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google and connect online before claiming orders.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val pct = repo.getRulesOnce().globalCommissionPercent
            val cloudRes = cloudRepo.acceptOrderByPartner(
                orderCode = order.orderCode,
                partnerUid = currentUserId,
                partnerName = partner.shopName
            )
            if (cloudRes.isFailure) {
                val err = cloudRes.exceptionOrNull()?.localizedMessage ?: "Network or permission error"
                withContext(Dispatchers.Main) {
                    showMessage("Claim failed ($err). Order was NOT locked.")
                }
                return@launch
            }
            if (cloudRes.getOrNull() != true) {
                withContext(Dispatchers.Main) {
                    showMessage("Too late — order already claimed by another partner!")
                }
                return@launch
            }
            // Cloud atomic claim succeeded — mirror locally & unlock protected customer phone
            repo.atomicClaimOrderByPartner(order, partner, pct)
            val realPhone = cloudRepo.fetchOrderContactPhone(order.orderCode).getOrNull()
            if (!realPhone.isNullOrBlank()) {
                repo.findOrderByCode(order.orderCode)?.let { local ->
                    repo.updateOrder(local.copy(customerPhone = realPhone))
                }
            }
            withContext(Dispatchers.Main) {
                showMessage("CLAIMED! ${order.orderCode} locked to you. Customer phone unlocked.")
            }
        }
    }

    fun ignoreOrderByPartner(orderCode: String) {
        val partner = activePartner.value ?: return
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before updating alerts.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cloudRes = cloudRepo.ignoreOrderByPartner(orderCode, partner.partnerId)
            if (cloudRes.isFailure) {
                withContext(Dispatchers.Main) {
                    showMessage("Could not ignore $orderCode: ${cloudRes.exceptionOrNull()?.localizedMessage ?: "Offline"}")
                }
                return@launch
            }
            repo.ignoreOrderByPartner(orderCode, partner.partnerId)
            withContext(Dispatchers.Main) {
                showMessage("Hidden $orderCode from your alerts.")
            }
        }
    }

    fun releaseOrderByPartner(orderCode: String) {
        val partner = activePartner.value ?: return
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before releasing orders.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cloudRes = cloudRepo.releaseOrderByPartner(orderCode, currentUserId)
            if (cloudRes.isFailure) {
                withContext(Dispatchers.Main) {
                    showMessage("Release failed: ${cloudRes.exceptionOrNull()?.localizedMessage ?: "Offline"}")
                }
                return@launch
            }
            if (cloudRes.getOrNull() != true) {
                withContext(Dispatchers.Main) {
                    showMessage("Cannot release — order already packed or reassigned.")
                }
                return@launch
            }
            repo.releaseOrderByPartner(orderCode, partner.partnerId)
            if (!isOwnerGoogleAccount()) {
                repo.findOrderByCode(orderCode)?.let { local ->
                    repo.updateOrder(local.copy(customerPhone = "Hidden until accepted"))
                }
            }
            withContext(Dispatchers.Main) {
                showMessage("Released $orderCode back to all partners!")
            }
        }
    }

    fun updatePartnerDeliveryStatus(orderCode: String, nextStatus: DispatchStatus, deliveryNote: String) {
        if (activePartner.value == null) return
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before updating delivery status.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cloudRes = cloudRepo.updatePartnerDeliveryStatus(orderCode, currentUserId, nextStatus, deliveryNote)
            if (cloudRes.isFailure || cloudRes.getOrNull() != true) {
                val err = cloudRes.exceptionOrNull()?.localizedMessage ?: "Invalid status transition or permission denied"
                withContext(Dispatchers.Main) {
                    showMessage("Status update failed: $err")
                }
                return@launch
            }
            repo.updateDeliveryProgress(orderCode, nextStatus, deliveryNote)
            withContext(Dispatchers.Main) {
                showMessage("$orderCode updated to ${nextStatus.label}!")
            }
        }
    }

    fun acceptOrderByMainMart(orderCode: String, martLabel: String = "Main Mughal Mart") {
        touchPrivilegedActivity()
        if (!isOwnerGoogleAccount()) {
            showMessage("Only Owner (${SecurityHelper.OWNER_ADMIN_EMAIL}) can claim fallback orders.")
            return
        }
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before claiming fallback orders.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cloudRes = cloudRepo.acceptOrderByMainMart(orderCode, martLabel)
            if (cloudRes.isFailure) {
                val err = cloudRes.exceptionOrNull()?.localizedMessage ?: "Network or permission error"
                withContext(Dispatchers.Main) {
                    showMessage("Main Mart claim failed ($err). Order was NOT locked.")
                }
                return@launch
            }
            if (cloudRes.getOrNull() != true) {
                withContext(Dispatchers.Main) {
                    showMessage("$orderCode already claimed by a partner!")
                }
                return@launch
            }
            repo.acceptOrderByMainMart(orderCode, martLabel)
            val realPhone = cloudRepo.fetchOrderContactPhone(orderCode).getOrNull()
            if (!realPhone.isNullOrBlank()) {
                repo.findOrderByCode(orderCode)?.let { local ->
                    repo.updateOrder(local.copy(customerPhone = realPhone))
                }
            }
            withContext(Dispatchers.Main) {
                showMessage("$orderCode locked to Main Mughal Mart!")
            }
        }
    }

    fun updateMartDeliveryStatus(orderCode: String, nextStatus: DispatchStatus, deliveryNote: String) {
        touchPrivilegedActivity()
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before updating delivery status.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cloudRes = cloudRepo.updateMartDeliveryStatus(orderCode, nextStatus, deliveryNote)
            if (cloudRes.isFailure || cloudRes.getOrNull() != true) {
                val err = cloudRes.exceptionOrNull()?.localizedMessage ?: "Invalid transition or permission denied"
                withContext(Dispatchers.Main) {
                    showMessage("Main Mart update failed: $err")
                }
                return@launch
            }
            repo.updateDeliveryProgress(orderCode, nextStatus, deliveryNote)
            withContext(Dispatchers.Main) {
                showMessage("$orderCode updated to ${nextStatus.label}!")
            }
        }
    }

    fun markOrderDelivered(orderCode: String) {
        if (currentUserId.isBlank()) {
            showMessage("Sign in with Google before marking delivered.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.findOrderByCode(orderCode)
            val isMart = existing?.martDispatchedBy != null && existing.acceptedByPartnerId == null
            val cloudRes = if (isMart || isOwnerGoogleAccount()) {
                cloudRepo.updateMartDeliveryStatus(orderCode, DispatchStatus.DELIVERED, "Delivered")
            } else {
                cloudRepo.updatePartnerDeliveryStatus(orderCode, currentUserId, DispatchStatus.DELIVERED, "Delivered")
            }
            if (cloudRes.isFailure || cloudRes.getOrNull() != true) {
                withContext(Dispatchers.Main) {
                    showMessage("Could not mark delivered: advance order to Out for Delivery first.")
                }
                return@launch
            }
            repo.markOrderDelivered(orderCode)
            withContext(Dispatchers.Main) {
                showMessage("Order $orderCode marked Delivered!")
            }
        }
    }

    // --- Staff POS Counter & pos_sale_balances Ledger ---
    fun recordPosSaleBalance(
        customerName: String,
        customerPhone: String,
        totalPkr: Int,
        paidPkr: Int,
        note: String
    ) {
        val staffName = activeStaff.value?.name ?: "POS Staff"
        if (customerName.isBlank() || totalPkr <= 0) {
            showMessage("Enter customer name and valid PKR total.")
            return
        }
        val cleanPaid = paidPkr.coerceIn(0, totalPkr)
        val balance = (totalPkr - cleanPaid).coerceAtLeast(0)
        val invoice = "POS-${(1000..9999).random()}"
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertPosSaleBalance(
                PosSaleBalanceEntity(
                    invoiceCode = invoice,
                    customerName = SecurityHelper.sanitizeText(customerName, 80),
                    customerPhone = SecurityHelper.sanitizeText(customerPhone, 20),
                    totalPkr = totalPkr,
                    paidPkr = cleanPaid,
                    balancePkr = balance,
                    note = SecurityHelper.sanitizeText(note, 160),
                    collectedBy = staffName
                )
            )
            withContext(Dispatchers.Main) {
                showMessage("POS $invoice saved (Balance: ${formatPkr(balance)})")
            }
        }
    }

    fun collectPosBalancePayment(entry: PosSaleBalanceEntity, amountPkr: Int) {
        if (amountPkr <= 0 || amountPkr > entry.balancePkr) {
            showMessage("Enter amount between Rs. 1 and ${formatPkr(entry.balancePkr)}")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repo.collectPosBalancePayment(entry.id, amountPkr)
            withContext(Dispatchers.Main) {
                if (ok) showMessage("Collected ${formatPkr(amountPkr)} on ${entry.invoiceCode}!")
                else showMessage("Could not apply payment (check balance).")
            }
        }
    }

    fun updateRestockDraftQty(componentId: Long, qty: Int) {
        _restockDraft.value = _restockDraft.value.toMutableMap().apply {
            if (qty <= 0) remove(componentId) else put(componentId, qty)
        }
    }

    fun parseWholesaleListToRestock(rawText: String): ParsedListResult {
        val result = ListParser.parseRawText(rawText, approvedComponents.value, catalogIndex.value)
        if (result.matched.isNotEmpty()) {
            val map = _restockDraft.value.toMutableMap()
            result.matched.forEach {
                map[it.componentId] = (map[it.componentId] ?: 0) + it.quantity
            }
            _restockDraft.value = map
            showMessage("Added ${result.matched.size} part(s) to bulk restock sheet")
        } else {
            showMessage("No matching parts found in wholesale text")
        }
        return result
    }

    fun repeatLastRestockOrder() {
        val partner = activePartner.value ?: return
        val last = restocks.value.firstOrNull { it.partnerId == partner.partnerId }
        if (last == null) {
            showMessage("No previous restock order found for ${partner.shopName}")
            return
        }
        val items = last.itemsJson.parseOrderLineItems()
        val map = mutableMapOf<Long, Int>()
        items.forEach {
            if (it.componentId > 0L) map[it.componentId] = it.quantity
        }
        _restockDraft.value = map
        showMessage("Loaded ${items.size} items from ${last.restockCode}!")
    }

    fun submitPartnerRestockOrder() {
        val partner = activePartner.value ?: return
        if (!partner.canBookRestock) {
            showMessage("Restock booking is disabled for your account")
            return
        }
        val byId = allComponents.value.associateBy { it.id }
        val lineItems = _restockDraft.value.entries.mapNotNull { (id, qty) ->
            val comp = byId[id] ?: return@mapNotNull null
            if (qty <= 0) null else OrderLineItem(
                componentId = comp.id,
                partNumber = comp.partNumber,
                packageType = comp.packageType,
                qualityTag = comp.qualityTag,
                unitPricePkr = comp.pricePkr,
                quantity = qty
            )
        }
        if (lineItems.isEmpty()) {
            showMessage("Enter quantity for at least 1 item to book restock")
            return
        }
        val subtotal = lineItems.sumOf { it.lineTotalPkr }
        val discountPct = rules.value.partnerWholesaleDiscountPercent
        val discountAmt = subtotal * (discountPct / 100.0)
        val total = (subtotal - discountAmt).toInt().coerceAtLeast(1)
        val code = "RST-${(9010..9999).random()}"

        val restock = RestockOrderEntity(
            restockCode = code,
            partnerId = partner.partnerId,
            partnerShopName = partner.shopName,
            partnerCity = partner.city,
            partnerPhone = partner.phone,
            itemsJson = lineItems.toJsonString(),
            subtotalPkr = subtotal,
            discountPercent = discountPct,
            discountAmountPkr = discountAmt,
            totalPkr = total,
            status = RestockStatus.PENDING.name
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.placeRestockOrder(restock)
            if (currentUserId.isNotBlank()) {
                cloudRepo.submitPartnerRestockOrder(restock)
            }
            withContext(Dispatchers.Main) {
                _restockDraft.value = emptyMap()
                showMessage("B2B restock $code sent to Mughal Mart (${discountPct}% wholesale off)!")
            }
        }
    }

    private fun copyComponentPhotoToInternalStorage(sourceUriString: String): String? {
        return runCatching {
            val sourceUri = Uri.parse(sourceUriString)
            if (sourceUri.scheme == "file") return sourceUriString
            val dir = File(getApplication<Application>().filesDir, "parts").apply { mkdirs() }
            val dest = File(dir, "part_${System.currentTimeMillis()}.jpg")
            getApplication<Application>().contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    // --- Catalog Add / Edit / Anti-Duplicate ---
    fun submitNewComponent(
        partNumber: String,
        title: String,
        category: String,
        packageType: String,
        specs: String,
        equivalentPart: String,
        qualityTag: String,
        pricePkr: Int,
        stockQty: Int,
        keywords: String,
        isPartnerSubmission: Boolean,
        submittedByLabel: String,
        onResult: (Boolean, String) -> Unit,
        photoUri: String? = null
    ) {
        val cleanPart = SecurityHelper.sanitizeText(partNumber, 60)
        if (cleanPart.isEmpty()) {
            onResult(false, "Part Number is required")
            return
        }
        val normalizedKey = SecurityHelper.normalizePartKey(cleanPart)
        // Always check ALL components (APPROVED, PENDING, and REJECTED) so duplicates of pending items are blocked.
        val duplicate = allComponents.value.firstOrNull {
            it.normalizedKey == normalizedKey || SecurityHelper.normalizePartKey(it.partNumber) == normalizedKey
        }
        if (duplicate != null) {
            val statusHint = if (duplicate.approvalStatus == ApprovalStatus.PENDING.name) " (Pending Approval)" else ""
            onResult(false, "DUPLICATE BLOCKED: \"${duplicate.partNumber}\" already exists in catalog$statusHint!")
            return
        }
        if (!isPartnerSubmission) touchPrivilegedActivity()
        viewModelScope.launch(Dispatchers.IO) {
            val persistedPhoto = photoUri?.takeIf { it.isNotBlank() }?.let {
                copyComponentPhotoToInternalStorage(it) ?: ""
            } ?: ""
            val entity = ComponentEntity(
                partNumber = cleanPart.uppercase(),
                normalizedKey = normalizedKey,
                title = SecurityHelper.sanitizeText(title, 120).ifBlank { cleanPart.uppercase() },
                category = SecurityHelper.sanitizeText(category, 60).ifBlank { MartConstants.CATEGORIES.first() },
                packageType = SecurityHelper.sanitizeText(packageType, 40).ifBlank { "Standard" },
                specs = SecurityHelper.sanitizeText(specs, 200).ifBlank { "Standard Spec" },
                equivalentPart = SecurityHelper.sanitizeText(equivalentPart, 120).ifBlank { "-" },
                qualityTag = SecurityHelper.sanitizeText(qualityTag, 40).ifBlank { MartConstants.QUALITY_TAGS.first() },
                pricePkr = pricePkr.coerceIn(1, 10_000_000),
                inStock = true,
                stockQty = stockQty.coerceIn(1, 1_000_000),
                keywords = SecurityHelper.sanitizeText(keywords, 250),
                approvalStatus = if (isPartnerSubmission) ApprovalStatus.PENDING.name else ApprovalStatus.APPROVED.name,
                submittedBy = SecurityHelper.sanitizeText(submittedByLabel, 100).ifBlank { "Mart User" },
                photoUri = persistedPhoto
            )
            repo.insertComponent(entity)
            if (currentUserId.isNotBlank()) {
                cloudRepo.syncCatalogItem(entity, approveImmediately = !isPartnerSubmission)
            }
            withContext(Dispatchers.Main) {
                val msg = if (isPartnerSubmission) {
                    "Submitted for Pending Owner Approval!"
                } else {
                    "Added ${entity.partNumber} to live catalog!"
                }
                showMessage(msg)
                onResult(true, msg)
            }
        }
    }

    // --- Staff & Owner Order / Restock Management ---
    fun dispatchByMainMart(orderCode: String, dispatchedBy: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repo.markOrderMartDispatched(orderCode, dispatchedBy)
            withContext(Dispatchers.Main) {
                if (ok) {
                    showMessage("$orderCode dispatched by Main Mart!")
                } else {
                    showMessage("$orderCode is already locked or dispatched!")
                }
            }
        }
    }

    fun billParchaOrder(order: CustomerOrderEntity, amountPkr: Int) {
        val updated = order.copy(
            subtotalPkr = amountPkr,
            totalPkr = amountPkr + order.deliveryFeePkr,
            mughalCoinsEarned = ((amountPkr / 100) * rules.value.mughalCoinsPer100Pkr).coerceAtLeast(10)
        )
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateOrder(updated)
            withContext(Dispatchers.Main) {
                showMessage("Billed ${order.orderCode} for ${formatPkr(updated.totalPkr)}")
            }
        }
    }

    fun updateRestockStatusAndTracking(
        order: RestockOrderEntity,
        status: RestockStatus,
        courier: String,
        biltee: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanCourier = courier.trim()
            val cleanBiltee = biltee.trim()
            repo.updateRestockOrder(
                order.copy(
                    status = status.name,
                    courierName = cleanCourier,
                    bilteeTracking = cleanBiltee,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            if (currentUserId.isNotBlank()) {
                cloudRepo.updatePartnerRestockOrder(order.restockCode, status, cleanCourier, cleanBiltee)
            }
            withContext(Dispatchers.Main) {
                showMessage("Updated ${order.restockCode} to ${status.label}")
            }
        }
    }

    // --- Owner Exclusive Catalog Controls (Synced Immediately to Firestore) ---
    fun updateComponentPrice(id: Long, pricePkr: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateComponentPrice(id, pricePkr)
            val updated = allComponents.value.firstOrNull { it.id == id }?.copy(pricePkr = pricePkr.coerceAtLeast(1))
            if (updated != null && currentUserId.isNotBlank()) {
                cloudRepo.syncCatalogItemUpdate(updated)
            }
            withContext(Dispatchers.Main) { showMessage("Updated rate to ${formatPkr(pricePkr)} & synced online") }
        }
    }

    fun toggleComponentStock(component: ComponentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextStock = !component.inStock
            repo.updateComponentStock(component.id, nextStock)
            if (currentUserId.isNotBlank()) {
                cloudRepo.syncCatalogItemUpdate(component.copy(inStock = nextStock))
            }
        }
    }

    fun updateComponentPhoto(component: ComponentEntity, rawPhotoUri: String) {
        touchPrivilegedActivity()
        viewModelScope.launch(Dispatchers.IO) {
            val persisted = copyComponentPhotoToInternalStorage(rawPhotoUri) ?: return@launch
            repo.updateComponentPhoto(component.id, persisted)
            withContext(Dispatchers.Main) {
                showMessage("Updated real photo for ${component.partNumber}")
            }
        }
    }

    fun approveComponent(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateComponentApproval(id, ApprovalStatus.APPROVED)
            val item = allComponents.value.firstOrNull { it.id == id }?.copy(approvalStatus = ApprovalStatus.APPROVED.name)
            if (item != null && currentUserId.isNotBlank()) {
                cloudRepo.syncCatalogItemUpdate(item)
            }
            withContext(Dispatchers.Main) { showMessage("Approved & published to live catalog!") }
        }
    }

    fun rejectComponent(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateComponentApproval(id, ApprovalStatus.REJECTED)
            val item = allComponents.value.firstOrNull { it.id == id }?.copy(approvalStatus = ApprovalStatus.REJECTED.name)
            if (item != null && currentUserId.isNotBlank()) {
                cloudRepo.syncCatalogItemUpdate(item)
            }
            withContext(Dispatchers.Main) { showMessage("Submission rejected") }
        }
    }

    fun deleteComponentOwnerOnly(component: ComponentEntity) {
        if (_currentRole.value != UserRole.OWNER) {
            showMessage("HARD LOCK: Only Owner can delete catalog items!")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteComponent(component.id)
            if (currentUserId.isNotBlank()) {
                cloudRepo.deleteCatalogItem(component)
            }
            withContext(Dispatchers.Main) { showMessage("Deleted ${component.partNumber} & removed online") }
        }
    }

    fun applyCategoryBulkPercent(category: String, percent: Double) {
        if (percent == 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            repo.applyCategoryPercent(category, percent)
            withContext(Dispatchers.Main) {
                val sign = if (percent > 0) "+" else ""
                showMessage("Applied $sign$percent% to $category!")
            }
        }
    }

    fun importCatalogText(raw: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = runCatching { BackupManager.parseCatalogImport(raw) }.getOrNull()
            if (parsed.isNullOrEmpty()) {
                withContext(Dispatchers.Main) { showMessage("Import failed: invalid JSON/CSV format") }
                return@launch
            }
            val existingKeys = allComponents.value.map { it.normalizedKey }.toSet()
            val fresh = parsed.filter { it.normalizedKey !in existingKeys }
            repo.insertComponents(fresh)
            withContext(Dispatchers.Main) {
                showMessage("Imported ${fresh.size} new part(s) (${parsed.size - fresh.size} duplicates skipped)")
            }
        }
    }

    fun saveStaffMember(staff: StaffEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveStaff(staff)
            withContext(Dispatchers.Main) { showMessage("Saved staff account ${staff.staffId}") }
        }
    }

    fun deleteStaffMember(staffId: String) {
        if (_currentRole.value != UserRole.OWNER) {
            showMessage("HARD LOCK: Only Owner can delete staff accounts!")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteStaff(staffId)
            if (_activeStaffId.value == staffId) {
                _activeStaffId.value = null
                _isStaffAuthenticated.value = false
            }
            withContext(Dispatchers.Main) { showMessage("Deleted staff account $staffId") }
        }
    }

    fun savePartnerAccount(partner: PartnerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val clean = partner.copy(canAddItems = false)
            repo.savePartner(clean)
            if (currentUserId.isNotBlank()) {
                cloudRepo.upsertPartnerAccount(clean)
            }
            withContext(Dispatchers.Main) { showMessage("Saved partner ${clean.shopName} & synced online") }
        }
    }

    fun deletePartnerAccount(partnerId: String) {
        if (_currentRole.value != UserRole.OWNER) {
            showMessage("HARD LOCK: Only Owner can delete partner hubs!")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.deletePartner(partnerId)
            if (currentUserId.isNotBlank()) {
                cloudRepo.deletePartnerAccount(partnerId)
            }
            if (_activePartnerId.value == partnerId) {
                _activePartnerId.value = null
                _isPartnerAuthenticated.value = false
            }
            withContext(Dispatchers.Main) { showMessage("Deleted partner hub $partnerId") }
        }
    }

    fun saveBusinessRules(rules: BusinessRulesEntity) {
        touchPrivilegedActivity()
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveBusinessRules(rules)
            if (currentUserId.isNotBlank()) {
                cloudRepo.updateStoreConfig(
                    commissionPercent = rules.globalCommissionPercent.toInt().coerceIn(0, 100),
                    fallbackTimeoutMinutes = rules.fallbackTimeoutMinutes.coerceIn(1, 240)
                )
            }
            withContext(Dispatchers.Main) { showMessage("Business rules & commission saved!") }
        }
    }

    fun resolveMissingRequest(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.resolveMissingPartRequest(id, true)
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) { repo.buildFullBackupJson() }

    suspend fun exportCatalogCsv(): String = withContext(Dispatchers.IO) {
        BackupManager.exportCatalogCsv(allComponents.value)
    }

    fun exportMasterCatalogToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val items = allComponents.value
                val resolver = getApplication<Application>().contentResolver
                resolver.openOutputStream(uri)?.use { out ->
                    BackupManager.exportMasterCatalogJsonToStream(items, out)
                } ?: error("Unable to open destination file")
            }
            withContext(Dispatchers.Main) {
                result.onSuccess { count ->
                    showMessage("Exported $count Master Catalog items to JSON!")
                }.onFailure { err ->
                    showMessage("Export failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun exportCatalogCsvToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val items = allComponents.value
                val resolver = getApplication<Application>().contentResolver
                resolver.openOutputStream(uri)?.use { out ->
                    BackupManager.exportCatalogCsvToStream(items, out)
                } ?: error("Unable to open destination file")
            }
            withContext(Dispatchers.Main) {
                result.onSuccess { count ->
                    showMessage("Exported $count components to CSV!")
                }.onFailure { err ->
                    showMessage("CSV export failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun importCatalogFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val resolver = getApplication<Application>().contentResolver
                val parsed = resolver.openInputStream(uri)?.use { input ->
                    BackupManager.parseCatalogImportFromStream(input)
                } ?: error("Unable to read selected file")
                if (parsed.isEmpty()) error("No valid catalog items found in file")
                val existingKeys = allComponents.value.map { it.normalizedKey }.toHashSet()
                val fresh = parsed.filter { it.normalizedKey !in existingKeys }
                if (fresh.isNotEmpty()) {
                    fresh.chunked(1000).forEach { chunk -> repo.insertComponents(chunk) }
                }
                fresh.size to (parsed.size - fresh.size)
            }
            withContext(Dispatchers.Main) {
                result.onSuccess { (added, skipped) ->
                    showMessage("Imported $added new part(s) ($skipped duplicates skipped)")
                }.onFailure { err ->
                    showMessage("Import failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun exportFullBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val resolver = getApplication<Application>().contentResolver
                resolver.openOutputStream(uri)?.use { out ->
                    repo.buildFullBackupJsonToStream(out)
                } ?: error("Unable to open destination file")
            }
            withContext(Dispatchers.Main) {
                result.onSuccess {
                    showMessage("Full system backup saved to JSON file!")
                }.onFailure { err ->
                    showMessage("Backup export failed: ${err.localizedMessage}")
                }
            }
        }
    }

    fun restoreFullBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val resolver = getApplication<Application>().contentResolver
                resolver.openInputStream(uri)?.use { input ->
                    repo.restoreFullBackupFromStream(input).getOrThrow()
                } ?: error("Unable to read backup file")
            }
            withContext(Dispatchers.Main) {
                result.onSuccess { showMessage(it) }
                    .onFailure { showMessage("Restore failed: ${it.localizedMessage}") }
            }
        }
    }

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = repo.restoreFullBackupJson(jsonText)
            withContext(Dispatchers.Main) {
                result.onSuccess { showMessage(it) }
                    .onFailure { showMessage("Restore failed: ${it.localizedMessage}") }
            }
        }
    }

    private fun playOrderChime() {
        viewModelScope.launch(Dispatchers.Default) {
            var tg: ToneGenerator? = null
            try {
                tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                delay(320L)
            } catch (_: Exception) {
                // Ignore audio hardware failures on restricted devices
            } finally {
                runCatching { tg?.release() }
            }
        }
    }
}
