package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudSyncRepository
import com.example.data.UserRole
import com.example.ui.AppViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.MartTopHeader
import com.example.ui.components.QuickAddComponentSheet
import com.example.ui.components.RealLoginDialog
import com.example.ui.customer.AccountTabScreen
import com.example.ui.customer.CartTabScreen
import com.example.ui.customer.CategoriesTabScreen
import com.example.ui.customer.CustomerOrdersTabScreen
import com.example.ui.customer.CustomerStorefrontScreen
import com.example.ui.owner.OwnerControlRoomScreen
import com.example.ui.partner.PartnerPortalScreen
import com.example.ui.staff.StaffPanelScreen
import com.example.ui.theme.BykeaGreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MutedGray
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SoftMintSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class CustomerTab(val label: String, val icon: ImageVector, val testTag: String) {
    HOME("Home", Icons.Rounded.Home, "nav_tab_home"),
    CATEGORIES("Categories", Icons.Rounded.GridView, "nav_tab_categories"),
    CART("Cart", Icons.Rounded.ShoppingCart, "nav_tab_cart"),
    ORDERS("Orders", Icons.Rounded.ReceiptLong, "nav_tab_orders"),
    ACCOUNT("Account", Icons.Rounded.Person, "nav_tab_account")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MughalMartRootGate()
            }
        }
    }
}

// Mandatory Google Sign-In enabled for live cloud sync and zero-trust security.
private const val REQUIRE_GOOGLE_SIGN_IN = true

@Composable
private fun MughalMartRootGate() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (REQUIRE_GOOGLE_SIGN_IN && user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val sessionKey = user?.uid ?: "preview_guest"
        key(sessionKey) {
            val vm: AppViewModel = viewModel(
                key = sessionKey,
                factory = viewModelFactory {
                    initializer {
                        val app = this[APPLICATION_KEY] as Application
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AppViewModel(
                            application = app,
                            cloudRepo = CloudSyncRepository(db),
                            currentUserId = user?.uid.orEmpty(),
                            currentUserName = user?.displayName ?: user?.email?.substringBefore("@") ?: "Preview Mode",
                            currentUserEmail = user?.email.orEmpty()
                        )
                    }
                }
            )
            MughalElectronicMartApp(
                vm = vm,
                userEmail = user?.email.orEmpty().ifBlank { "Preview Mode (Sign-In Paused)" },
                userName = user?.displayName ?: user?.email?.substringBefore("@") ?: "Preview User",
                isSignedIn = user != null
            )
        }
    }
}

@Composable
fun MughalElectronicMartApp(
    vm: AppViewModel,
    userEmail: String,
    userName: String,
    isSignedIn: Boolean = true
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentRole by vm.currentRole.collectAsStateWithLifecycle()
    val selectedCity by vm.selectedCity.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val allComponents by vm.allComponents.collectAsStateWithLifecycle()
    val approvedComponents by vm.approvedComponents.collectAsStateWithLifecycle()
    val catalogIndex by vm.catalogIndex.collectAsStateWithLifecycle()
    val lastSearchLatencyMs by vm.lastSearchLatencyMs.collectAsStateWithLifecycle()
    val pendingComponents by vm.pendingComponents.collectAsStateWithLifecycle()
    val partners by vm.partners.collectAsStateWithLifecycle()
    val staffList by vm.staffList.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val posBalances by vm.posSaleBalances.collectAsStateWithLifecycle()
    val restocks by vm.restocks.collectAsStateWithLifecycle()
    val missingRequests by vm.missingRequests.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val isOwnerSetupRequired by vm.isOwnerSetupRequired.collectAsStateWithLifecycle()
    val activePartner by vm.activePartner.collectAsStateWithLifecycle()
    val activeStaff by vm.activeStaff.collectAsStateWithLifecycle()
    val isOwnerUnlocked by vm.isOwnerUnlocked.collectAsStateWithLifecycle()
    val isPartnerUnlocked by vm.isPartnerAuthenticated.collectAsStateWithLifecycle()
    val isStaffUnlocked by vm.isStaffAuthenticated.collectAsStateWithLifecycle()
    val pendingLoginRole by vm.pendingLoginRole.collectAsStateWithLifecycle()
    val cartMap by vm.cart.collectAsStateWithLifecycle()
    val cartEntries by vm.cartEntries.collectAsStateWithLifecycle()
    val cartSubtotal by vm.cartSubtotalPkr.collectAsStateWithLifecycle()
    val cartCount by vm.cartItemCount.collectAsStateWithLifecycle()
    val restockDraft by vm.restockDraft.collectAsStateWithLifecycle()
    val soundAlertEnabled by vm.soundAlertEnabled.collectAsStateWithLifecycle()
    val cloudSyncedCount by vm.cloudSyncedCount.collectAsStateWithLifecycle()
    val isCloudSyncing by vm.isCloudSyncing.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCityPicker by remember { mutableStateOf(false) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var customerTab by remember { mutableStateOf(CustomerTab.HOME) }
    var openCheckoutOnHome by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        val m = message
        if (!m.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(m, duration = SnackbarDuration.Short)
            }
            vm.clearMessage()
        }
    }

    // Back button navigates cleanly from secondary portals or secondary customer tabs back to Home
    if (currentRole != UserRole.CUSTOMER) {
        BackHandler {
            vm.quickSwitchRole(UserRole.CUSTOMER)
        }
    } else if (customerTab != CustomerTab.HOME) {
        BackHandler {
            customerTab = CustomerTab.HOME
        }
    }

    val activePartnerCities = remember(partners) {
        partners.filter { it.isActive }.map { it.city }.toSet()
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = BykeaGreen,
                    contentColor = CrispWhite
                )
            }
        },
        topBar = {
            MartTopHeader(
                selectedCity = selectedCity,
                currentRole = currentRole,
                mughalCoins = rules.totalCustomerMughalCoins,
                isOwnerUnlocked = isOwnerUnlocked,
                isPartnerUnlocked = isPartnerUnlocked,
                isStaffUnlocked = isStaffUnlocked,
                onCityClick = { showCityPicker = true },
                onLoginClick = { vm.openLoginDialog(UserRole.OWNER) },
                onLogoutClick = vm::logoutCurrentRole,
                onRoleQuickSwitch = { role -> vm.quickSwitchRole(role) }
            )
        },
        bottomBar = {
            if (currentRole == UserRole.CUSTOMER) {
                NavigationBar(
                    containerColor = CrispWhite,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    CustomerTab.entries.forEach { tab ->
                        val selected = customerTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { customerTab = tab },
                            icon = {
                                if (tab == CustomerTab.CART && cartCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = BykeaGreen,
                                                contentColor = CrispWhite
                                            ) {
                                                Text(if (cartCount > 99) "99+" else "$cartCount")
                                            }
                                        }
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DeepEmerald,
                                selectedTextColor = DeepEmerald,
                                indicatorColor = SoftMintSurface,
                                unselectedIconColor = MutedGray,
                                unselectedTextColor = MutedGray
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRole) {
                UserRole.CUSTOMER -> when (customerTab) {
                    CustomerTab.HOME -> CustomerStorefrontScreen(
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        searchResults = searchResults,
                        totalCatalogCount = catalogIndex?.items?.size ?: allComponents.size,
                        searchLatencyMs = lastSearchLatencyMs,
                        cartMap = cartMap,
                        cartEntries = cartEntries,
                        cartSubtotalPkr = cartSubtotal,
                        cartItemCount = cartCount,
                        selectedCity = selectedCity,
                        rules = rules,
                        activePartnerCities = activePartnerCities,
                        onSearchChange = vm::setSearchQuery,
                        onCategoryChange = vm::setSelectedCategory,
                        onAddToCart = { vm.addToCart(it, 1) },
                        onSetCartQty = vm::setCartQty,
                        onClearCart = vm::clearCart,
                        onMissingPartSubmit = vm::submitMissingPartRequest,
                        onPasteListImport = vm::importWhatsAppTextToCart,
                        onSubmitParchaOrder = vm::submitParchaPhotoOrder,
                        onPlaceOrder = vm::placeCustomerOrder,
                        onCityChange = vm::setCity,
                        onOpenQuickAdd = { showQuickAdd = true },
                        onOpenCategoriesTab = { customerTab = CustomerTab.CATEGORIES },
                        externalOpenCheckout = openCheckoutOnHome,
                        onExternalCheckoutConsumed = { openCheckoutOnHome = false }
                    )

                    CustomerTab.CATEGORIES -> CategoriesTabScreen(
                        components = approvedComponents,
                        onSelectCategory = { cat ->
                            vm.setSelectedCategory(cat)
                            vm.setSearchQuery("")
                            customerTab = CustomerTab.HOME
                        },
                        onOpenQuickAdd = { showQuickAdd = true }
                    )

                    CustomerTab.CART -> CartTabScreen(
                        cartEntries = cartEntries,
                        subtotalPkr = cartSubtotal,
                        rules = rules,
                        onQtyChange = vm::setCartQty,
                        onClearCart = vm::clearCart,
                        onOpenCheckout = {
                            openCheckoutOnHome = true
                            customerTab = CustomerTab.HOME
                        },
                        onBrowseHome = { customerTab = CustomerTab.HOME }
                    )

                    CustomerTab.ORDERS -> CustomerOrdersTabScreen(
                        orders = orders,
                        onOpenParcha = { customerTab = CustomerTab.HOME }
                    )

                    CustomerTab.ACCOUNT -> AccountTabScreen(
                        userEmail = userEmail,
                        userName = userName,
                        cloudSyncedCount = cloudSyncedCount,
                        isCloudSyncing = isCloudSyncing,
                        mughalCoins = rules.totalCustomerMughalCoins,
                        isOwnerUnlocked = isOwnerUnlocked,
                        isPartnerUnlocked = isPartnerUnlocked,
                        isStaffUnlocked = isStaffUnlocked,
                        onOpenQuickAdd = { showQuickAdd = true },
                        onSubmitMissingPart = vm::submitMissingPartRequest,
                        onSyncNow = vm::syncNow,
                        onOpenPortal = { role -> vm.quickSwitchRole(role) },
                        onLockAllPortals = { vm.lockAllPortals() },
                        onSignOutGoogle = {
                            vm.lockAllPortals("Signing out safely...")
                            signOutGoogle(credentialManager, scope)
                        },
                        isSignedIn = isSignedIn,
                        onSignInGoogle = {
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Signed in! Live cloud sync active.",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                onAuthError = { err ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(err, duration = SnackbarDuration.Long)
                                    }
                                },
                                scope = scope
                            )
                        }
                    )
                }

                UserRole.PARTNER -> PartnerPortalScreen(
                    activePartner = activePartner,
                    allPartners = partners,
                    orders = orders,
                    allComponents = allComponents,
                    catalogIndex = catalogIndex,
                    restockDraft = restockDraft,
                    restocks = restocks,
                    rules = rules,
                    soundAlertEnabled = soundAlertEnabled,
                    onToggleSound = vm::toggleSoundAlert,
                    onLogout = vm::logoutCurrentRole,
                    onAcceptOrder = vm::acceptOrderAsPartner,
                    onIgnoreOrder = vm::ignoreOrderByPartner,
                    onReleaseOrder = vm::releaseOrderByPartner,
                    onUpdateDeliveryStatus = vm::updatePartnerDeliveryStatus,
                    onMarkDelivered = vm::markOrderDelivered,
                    onRestockQtyChange = vm::updateRestockDraftQty,
                    onParseWholesaleList = vm::parseWholesaleListToRestock,
                    onRepeatLastRestock = vm::repeatLastRestockOrder,
                    onSubmitRestock = vm::submitPartnerRestockOrder,
                    onSubmitNewComponent = { part, title, cat, pkg, specs, eq, qual, price, qty, kw, cb ->
                        vm.submitNewComponent(
                            partNumber = part,
                            title = title,
                            category = cat,
                            packageType = pkg,
                            specs = specs,
                            equivalentPart = eq,
                            qualityTag = qual,
                            pricePkr = price,
                            stockQty = qty,
                            keywords = kw,
                            isPartnerSubmission = true,
                            submittedByLabel = "${activePartner?.shopName ?: "Partner"} (${activePartner?.city ?: ""})",
                            onResult = cb
                        )
                    }
                )

                UserRole.STAFF -> StaffPanelScreen(
                    activeStaff = activeStaff,
                    allStaff = staffList,
                    orders = orders,
                    restocks = restocks,
                    components = allComponents,
                    catalogIndex = catalogIndex,
                    posBalances = posBalances,
                    onLogout = vm::logoutCurrentRole,
                    onDispatchByMart = vm::dispatchByMainMart,
                    onUpdateMartStatus = vm::updateMartDeliveryStatus,
                    onMarkDelivered = vm::markOrderDelivered,
                    onBillParcha = vm::billParchaOrder,
                    onRecordPosSale = vm::recordPosSaleBalance,
                    onCollectPosPayment = vm::collectPosBalancePayment,
                    onUpdateRestock = vm::updateRestockStatusAndTracking,
                    onAddComponentNoDelete = { part, title, cat, pkg, specs, qual, price, cb ->
                        vm.submitNewComponent(
                            partNumber = part,
                            title = title,
                            category = cat,
                            packageType = pkg,
                            specs = specs.ifBlank { "Standard" },
                            equivalentPart = "-",
                            qualityTag = qual,
                            pricePkr = price,
                            stockQty = 50,
                            keywords = "",
                            isPartnerSubmission = false,
                            submittedByLabel = activeStaff?.name ?: "Staff",
                            onResult = cb
                        )
                    },
                    onUpdateRate = vm::updateComponentPrice
                )

                UserRole.OWNER -> OwnerControlRoomScreen(
                    components = allComponents,
                    pendingComponents = pendingComponents,
                    orders = orders,
                    restocks = restocks,
                    partners = partners,
                    staffList = staffList,
                    missingRequests = missingRequests,
                    rules = rules,
                    onDispatchByMart = vm::dispatchByMainMart,
                    onAcceptByMainMart = { code -> vm.acceptOrderByMainMart(code, "Main Mughal Mart") },
                    onUpdateMartStatus = vm::updateMartDeliveryStatus,
                    onMarkDelivered = vm::markOrderDelivered,
                    onUpdateRestock = vm::updateRestockStatusAndTracking,
                    onUpdatePrice = vm::updateComponentPrice,
                    onToggleStock = vm::toggleComponentStock,
                    onUpdatePhoto = vm::updateComponentPhoto,
                    onDeleteComponent = vm::deleteComponentOwnerOnly,
                    onApproveComponent = vm::approveComponent,
                    onRejectComponent = vm::rejectComponent,
                    onBulkCategoryPercent = vm::applyCategoryBulkPercent,
                    onAddComponentOwner = { part, title, cat, pkg, specs, eq, qual, price, qty, kw, cb ->
                        vm.submitNewComponent(
                            partNumber = part,
                            title = title,
                            category = cat,
                            packageType = pkg,
                            specs = specs,
                            equivalentPart = eq,
                            qualityTag = qual,
                            pricePkr = price,
                            stockQty = qty,
                            keywords = kw,
                            isPartnerSubmission = false,
                            submittedByLabel = "Owner Main Mart",
                            onResult = cb
                        )
                    },
                    onImportCatalogFromUri = vm::importCatalogFromUri,
                    onExportCatalogCsvToUri = vm::exportCatalogCsvToUri,
                    onExportMasterJsonToUri = vm::exportMasterCatalogToUri,
                    catalogIndex = catalogIndex,
                    onSaveStaff = vm::saveStaffMember,
                    onDeleteStaff = vm::deleteStaffMember,
                    onSavePartner = vm::savePartnerAccount,
                    onDeletePartner = vm::deletePartnerAccount,
                    onSaveRules = vm::saveBusinessRules,
                    onResolveMissing = vm::resolveMissingRequest,
                    onExportBackupToUri = vm::exportFullBackupToUri,
                    onRestoreBackupFromUri = vm::restoreFullBackupFromUri
                )
            }
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCity = selectedCity,
            onSelect = vm::setCity,
            onDismiss = { showCityPicker = false }
        )
    }

    pendingLoginRole?.let { targetRole ->
        RealLoginDialog(
            initialRole = targetRole,
            isOwnerSetupRequired = isOwnerSetupRequired,
            currentUserEmail = userEmail,
            onLogin = vm::loginWithCredentials,
            onDismiss = vm::dismissLoginDialog
        )
    }

    if (showQuickAdd) {
        val requiresApproval = currentRole == UserRole.CUSTOMER || currentRole == UserRole.PARTNER
        val submittedBy = when (currentRole) {
            UserRole.OWNER -> "Owner Main Mart"
            UserRole.STAFF -> activeStaff?.name ?: "Staff"
            UserRole.PARTNER -> "${activePartner?.shopName ?: "Partner"} (${activePartner?.city ?: ""})"
            UserRole.CUSTOMER -> userName.ifBlank { "Customer" }
        }
        QuickAddComponentSheet(
            existingCatalog = allComponents,
            requiresApproval = requiresApproval,
            submittedByLabel = submittedBy,
            onSubmit = { part, title, cat, pkg, specs, eq, qual, price, qty, kw, photoUri, cb ->
                vm.submitNewComponent(
                    partNumber = part,
                    title = title,
                    category = cat,
                    packageType = pkg,
                    specs = specs,
                    equivalentPart = eq,
                    qualityTag = qual,
                    pricePkr = price,
                    stockQty = qty,
                    keywords = kw,
                    isPartnerSubmission = requiresApproval,
                    submittedByLabel = submittedBy,
                    onResult = cb,
                    photoUri = photoUri
                )
            },
            onDismiss = { showQuickAdd = false }
        )
    }
}

