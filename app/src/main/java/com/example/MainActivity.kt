package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLanguage
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.model.UserProfile
import com.example.data.remote.AdminRepository
import com.example.data.remote.AiVerificationRepository
import com.example.data.remote.AuctionRepository
import com.example.data.remote.DemoInMemoryRepository
import com.example.data.remote.DemoPersona
import com.example.ui.account.MyAccountScreen
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.OnboardingScreen
import com.example.ui.chat.ChatRootScreen
import com.example.ui.components.DemoRoleSwitcherBar
import com.example.ui.components.LanguageToggleChip
import com.example.ui.market.MarketplaceScreen
import com.example.ui.notifications.NotificationsScreen
import com.example.ui.theme.AuctionMarketTheme
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.StatusDanger
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AuctionMarketTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot()
                }
            }
        }
    }
}

private enum class MainTab { MARKET, CHATS, ALERTS, ACCOUNT, ADMIN }

private data class NavItemSpec(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var globalLanguage by remember { mutableStateOf(AppLanguage.EN) }
    var isDemoMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (isDemoMode) {
        DemoShell(
            initialLanguage = globalLanguage,
            onLanguageChanged = { globalLanguage = it },
            onExitDemo = { isDemoMode = false }
        )
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                language = globalLanguage,
                onToggleLanguage = {
                    globalLanguage = if (globalLanguage == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onEnterDemoMode = {
                    isDemoMode = true
                }
            )
        } else {
            key(user.uid) {
                AuthenticatedShell(
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty(),
                    initialLanguage = globalLanguage,
                    onLanguageChanged = { globalLanguage = it },
                    onEnterDemoMode = { isDemoMode = true }
                )
            }
        }
    }
}

@Composable
fun DemoShell(
    initialLanguage: AppLanguage,
    onLanguageChanged: (AppLanguage) -> Unit,
    onExitDemo: () -> Unit
) {
    val demoRepo = remember { DemoInMemoryRepository() }
    val activePersona by demoRepo.activePersona.collectAsStateWithLifecycle()

    val mainViewModel: MainViewModel = viewModel(
        key = "demo_main_vm",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repo = demoRepo,
                    aiRepo = AiVerificationRepository(),
                    initialUserId = DemoPersona.COMPANY.uid,
                    isDemoMode = true
                )
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "demo_admin_vm",
        factory = viewModelFactory {
            initializer {
                AdminViewModel(adminRepo = demoRepo)
            }
        }
    )

    LaunchedEffect(initialLanguage) {
        mainViewModel.setLanguage(initialLanguage)
    }

    AuctionAppShell(
        mainViewModel = mainViewModel,
        adminViewModel = adminViewModel,
        userEmail = "demo@auctionmarket.cm",
        userDisplayName = "Demo Client",
        onLanguageChanged = onLanguageChanged,
        activeDemoPersona = activePersona,
        onSelectDemoPersona = { persona -> mainViewModel.switchDemoPersona(persona) },
        onEnterDemoMode = null,
        onExitDemo = onExitDemo
    )
}

@Composable
fun AuthenticatedShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    initialLanguage: AppLanguage,
    onLanguageChanged: (AppLanguage) -> Unit,
    onEnterDemoMode: () -> Unit
) {
    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    repo = AuctionRepository(db),
                    aiRepo = AiVerificationRepository(),
                    initialUserId = currentUserId,
                    isDemoMode = false
                )
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(AdminRepository(db))
            }
        }
    )

    LaunchedEffect(initialLanguage) {
        mainViewModel.setLanguage(initialLanguage)
    }

    AuctionAppShell(
        mainViewModel = mainViewModel,
        adminViewModel = adminViewModel,
        userEmail = userEmail,
        userDisplayName = userDisplayName,
        onLanguageChanged = onLanguageChanged,
        activeDemoPersona = null,
        onSelectDemoPersona = null,
        onEnterDemoMode = onEnterDemoMode,
        onExitDemo = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuctionAppShell(
    mainViewModel: MainViewModel,
    adminViewModel: AdminViewModel,
    userEmail: String,
    userDisplayName: String,
    onLanguageChanged: (AppLanguage) -> Unit,
    activeDemoPersona: DemoPersona?,
    onSelectDemoPersona: ((DemoPersona) -> Unit)?,
    onEnterDemoMode: (() -> Unit)?,
    onExitDemo: (() -> Unit)?
) {
    val language by mainViewModel.language.collectAsStateWithLifecycle()
    LaunchedEffect(language) { onLanguageChanged(language) }

    val profileState by mainViewModel.myProfileState.collectAsStateWithLifecycle()
    val aiKycState by mainViewModel.aiKycState.collectAsStateWithLifecycle()
    val registryState by mainViewModel.registryState.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.busy.collectAsStateWithLifecycle()
    val banner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val adminMsg by adminViewModel.adminMessage.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.myNotificationsState.collectAsStateWithLifecycle()

    var showDemoKycTour by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner!!)
            mainViewModel.clearBanner()
        }
    }
    LaunchedEffect(adminMsg) {
        if (!adminMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(adminMsg!!)
            adminViewModel.clearAdminMessage()
        }
    }

    when (val pState = profileState) {
        UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(pState.message, color = StatusDanger)
            }
        }
        is UiState.Success -> {
            val profile: UserProfile? = pState.data
            LaunchedEffect(profile?.preferredLanguage) {
                if (profile?.preferredLanguage == "FR") mainViewModel.setLanguage(AppLanguage.FR)
            }

            if (showDemoKycTour) {
                OnboardingScreen(
                    viewModel = mainViewModel,
                    language = language,
                    defaultEmail = userEmail,
                    defaultName = userDisplayName,
                    aiKycState = aiKycState,
                    registryState = registryState,
                    isBusy = isBusy,
                    onEnterDemoMode = null,
                    onBackToDemo = {
                        showDemoKycTour = false
                        mainViewModel.resetOnboardingStates()
                    }
                )
            } else if (profile == null || profile.verificationStatus != "VERIFIED" || !profile.registrationFeePaid) {
                OnboardingScreen(
                    viewModel = mainViewModel,
                    language = language,
                    defaultEmail = userEmail,
                    defaultName = userDisplayName,
                    aiKycState = aiKycState,
                    registryState = registryState,
                    isBusy = isBusy,
                    onEnterDemoMode = onEnterDemoMode,
                    onBackToDemo = null
                )
            } else {
                val strings = remember(language) { stringsFor(language) }
                var selectedTab by remember { mutableStateOf(MainTab.MARKET) }
                var pendingChatId by remember { mutableStateOf<String?>(null) }

                val unreadAlertsCount = remember(notificationsState, profile.userId) {
                    (notificationsState as? UiState.Success)?.data
                        ?.count { profile.userId !in it.readByUids } ?: 0
                }

                val navItems = buildList {
                    add(NavItemSpec(MainTab.MARKET, strings.navMarket, Icons.Default.Storefront))
                    add(NavItemSpec(MainTab.CHATS, strings.navChats, Icons.Default.Chat))
                    add(NavItemSpec(MainTab.ALERTS, strings.navAlerts, Icons.Default.Notifications, unreadAlertsCount))
                    add(NavItemSpec(MainTab.ACCOUNT, strings.navAccount, Icons.Default.Person))
                    if (adminViewModel.isAdmin) {
                        add(NavItemSpec(MainTab.ADMIN, strings.navAdmin, Icons.Default.AdminPanelSettings))
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 680.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            Column {
                                TopAppBar(
                                    title = {
                                        Text(strings.appTitle, color = GoldBright)
                                    },
                                    actions = {
                                        if (onEnterDemoMode != null) {
                                            TextButton(
                                                onClick = onEnterDemoMode,
                                                modifier = Modifier.testTag("topbar_demo_mode_btn")
                                            ) {
                                                Icon(Icons.Default.Explore, null, tint = GoldBright)
                                                Text(" Demo", color = GoldBright)
                                            }
                                        }
                                        LanguageToggleChip(
                                            language = language,
                                            onToggle = mainViewModel::toggleLanguage,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = EmeraldDeep)
                                )
                                if (mainViewModel.isDemoMode && activeDemoPersona != null && onSelectDemoPersona != null && onExitDemo != null) {
                                    DemoRoleSwitcherBar(
                                        strings = strings,
                                        activePersona = activeDemoPersona,
                                        onSelectPersona = { persona ->
                                            onSelectDemoPersona(persona)
                                            if (persona == DemoPersona.ADMIN) {
                                                selectedTab = MainTab.ADMIN
                                            }
                                        },
                                        onOpenKycTour = { showDemoKycTour = true },
                                        onExitDemo = onExitDemo
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    navItems.forEach { item ->
                                        NavigationBarItem(
                                            selected = selectedTab == item.tab,
                                            onClick = { selectedTab = item.tab },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (item.badgeCount > 0) {
                                                            Badge { Text("${item.badgeCount}") }
                                                        }
                                                    }
                                                ) {
                                                    Icon(item.icon, contentDescription = item.label)
                                                }
                                            },
                                            label = { Text(item.label, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            if (useRail) {
                                NavigationRail {
                                    navItems.forEach { item ->
                                        NavigationRailItem(
                                            selected = selectedTab == item.tab,
                                            onClick = { selectedTab = item.tab },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (item.badgeCount > 0) {
                                                            Badge { Text("${item.badgeCount}") }
                                                        }
                                                    }
                                                ) {
                                                    Icon(item.icon, contentDescription = item.label)
                                                }
                                            },
                                            label = { Text(item.label) }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (selectedTab) {
                                    MainTab.MARKET -> MarketplaceScreen(
                                        viewModel = mainViewModel,
                                        profile = profile,
                                        language = language,
                                        onOpenChat = { cid ->
                                            pendingChatId = cid
                                            selectedTab = MainTab.CHATS
                                        }
                                    )
                                    MainTab.CHATS -> ChatRootScreen(
                                        viewModel = mainViewModel,
                                        profile = profile,
                                        language = language,
                                        initialContractChatId = pendingChatId,
                                        onClearInitialChatId = { pendingChatId = null }
                                    )
                                    MainTab.ALERTS -> NotificationsScreen(
                                        viewModel = mainViewModel,
                                        profile = profile,
                                        language = language,
                                        onSelectContract = { cid ->
                                            mainViewModel.selectContract(cid)
                                            selectedTab = MainTab.MARKET
                                        }
                                    )
                                    MainTab.ACCOUNT -> MyAccountScreen(
                                        viewModel = mainViewModel,
                                        profile = profile,
                                        language = language,
                                        onOpenChat = { cid ->
                                            pendingChatId = cid
                                            selectedTab = MainTab.CHATS
                                        },
                                        onOpenKycTour = if (mainViewModel.isDemoMode) {
                                            { showDemoKycTour = true }
                                        } else null,
                                        onExitDemo = onExitDemo
                                    )
                                    MainTab.ADMIN -> if (adminViewModel.isAdmin) {
                                        AdminDashboardScreen(
                                            adminViewModel = adminViewModel,
                                            language = language
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
