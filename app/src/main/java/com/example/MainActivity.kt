package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminTab
import com.example.ui.AdminUiState
import com.example.ui.AdminViewModel
import com.example.ui.components.FloatingToastBanner
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockGateScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.TicketsScreen
import com.example.ui.screens.UsersScreen
import com.example.ui.theme.PrintSetuAdminTheme
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {
    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            // Re-arm biometric lock whenever app goes to background
            val lifecycleOwner = LocalLifecycleOwner.current
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        viewModel.lockIfEnabled()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Auto-dismiss floating toast
            LaunchedEffect(state.toast?.id) {
                if (state.toast != null) {
                    delay(2800)
                    viewModel.clearToast()
                }
            }

            PrintSetuAdminTheme(themeMode = state.themeMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when {
                        state.isInitializing -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        !state.isConnected -> {
                            LoginScreen(
                                initialConfig = state.connection,
                                isConnecting = state.isConnecting,
                                errorMessage = state.connectError,
                                themeMode = state.themeMode,
                                onToggleTheme = {
                                    val next = when (state.themeMode) {
                                        ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                        ThemeMode.LIGHT -> ThemeMode.DARK
                                        ThemeMode.DARK -> ThemeMode.SYSTEM
                                    }
                                    viewModel.setThemeMode(next)
                                },
                                onConnect = viewModel::connect
                            )
                        }

                        state.isLocked -> {
                            LockGateScreen(
                                onUnlocked = viewModel::onUnlocked,
                                onLogout = viewModel::logout
                            )
                        }

                        else -> {
                            AdminConsoleShell(
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }

                    FloatingToastBanner(
                        toast = state.toast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 64.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminConsoleShell(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val ext = PrintSetuTheme.colors
    var showSettings by remember { mutableStateOf(false) }

    val pendingPayCount = remember(state.payments) {
        state.payments.count { it.status.equals("PENDING", ignoreCase = true) }
    }
    val openTicketCount = remember(state.tickets) {
        state.tickets.count { it.status.equals("OPEN", ignoreCase = true) }
    }

    if (state.activeTab != AdminTab.HOME) {
        BackHandler { viewModel.selectTab(AdminTab.HOME) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(R.drawable.printsetu_icon),
                                    contentDescription = stringResource(R.string.cd_app_logo),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "PrintSetu Admin",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = state.activeTab.label + " • v13.0",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.syncAll(silentOnSuccess = false) },
                                enabled = !state.isSyncing,
                                modifier = Modifier.testTag("sync_button")
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.cd_sync),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = ext.cardBorder)
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = ext.cardBorder)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AdminTab.entries.forEach { tab ->
                                val selected = state.activeTab == tab
                                val badgeCount = when (tab) {
                                    AdminTab.PAYMENTS -> pendingPayCount
                                    AdminTab.TICKETS -> openTicketCount
                                    else -> 0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        TabIconWithBadge(
                                            icon = tabIcon(tab, selected),
                                            badgeCount = badgeCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .safeDrawingPadding()
                    ) {
                        Spacer(Modifier.weight(0.15f))
                        AdminTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            val badgeCount = when (tab) {
                                AdminTab.PAYMENTS -> pendingPayCount
                                AdminTab.TICKETS -> openTicketCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        icon = tabIcon(tab, selected),
                                        badgeCount = badgeCount
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    VerticalDivider(color = ext.cardBorder)
                }

                PullToRefreshBox(
                    isRefreshing = state.isSyncing,
                    onRefresh = { viewModel.syncAll(silentOnSuccess = false) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                            Crossfade(targetState = state.activeTab, label = "tab_crossfade") { tab ->
                                when (tab) {
                                    AdminTab.HOME -> HomeScreen(
                                        state = state,
                                        onNavigateTab = viewModel::selectTab,
                                        onToggleMaintenance = {
                                            viewModel.setMaintenance(!state.maintenance.active)
                                        },
                                        onToggleFreeMode = viewModel::toggleFreeMode,
                                        onToggleOtp = {
                                            viewModel.setGlobalOtpPolicy(!state.otpPolicy.gmailOtpRequired)
                                        }
                                    )
                                    AdminTab.USERS -> UsersScreen(
                                        state = state,
                                        onAddUser = viewModel::addUser,
                                        onAddCredits = viewModel::addCredits,
                                        onRenewDays = viewModel::renewDays,
                                        onToggleBlock = viewModel::toggleBlockUser,
                                        onResetPc = viewModel::resetUserPc,
                                        onForceLogout = viewModel::forceLogoutUser,
                                        onUpdateCustom = viewModel::updateUserCustom,
                                        onNotify = { viewModel.showToast(it) }
                                    )
                                    AdminTab.PAYMENTS -> PaymentsScreen(
                                        state = state,
                                        onHandlePayment = viewModel::handlePayment
                                    )
                                    AdminTab.CONTROL -> ControlScreen(
                                        state = state,
                                        onSaveMinRecharge = viewModel::saveMinRecharge,
                                        onSetGlobalOtp = viewModel::setGlobalOtpPolicy,
                                        onSetMaintenance = viewModel::setMaintenance,
                                        onPushUpdate = viewModel::pushUpdate,
                                        onClearUpdate = viewModel::clearUpdate,
                                        onPushBroadcast = viewModel::pushBroadcast,
                                        onClearBroadcast = viewModel::clearBroadcast
                                    )
                                    AdminTab.TICKETS -> TicketsScreen(
                                        state = state,
                                        onResolveTicket = viewModel::resolveTicket
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            state = state,
            onDismiss = { showSettings = false },
            onThemeChange = viewModel::setThemeMode,
            onBiometricChange = viewModel::setBiometricLockEnabled,
            onSaveSigningSecret = viewModel::saveCustomSigningSecret,
            onLogout = viewModel::logout
        )
    }
}

@Composable
private fun TabIconWithBadge(icon: ImageVector, badgeCount: Int) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}

private fun tabIcon(tab: AdminTab, selected: Boolean): ImageVector = when (tab) {
    AdminTab.HOME -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AdminTab.USERS -> if (selected) Icons.Rounded.Group else Icons.Outlined.Group
    AdminTab.PAYMENTS -> if (selected) Icons.Rounded.CreditCard else Icons.Outlined.CreditCard
    AdminTab.CONTROL -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
    AdminTab.TICKETS -> if (selected) Icons.Rounded.SupportAgent else Icons.Outlined.SupportAgent
}
