package com.tunport.vpn.ui.settings

import com.tunport.vpn.ui.components.FoldSafeBasicAlertDialog
import com.tunport.vpn.ui.components.tabletReadableColumn
import com.tunport.vpn.BuildConfig
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Outbound
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.tunport.vpn.LoginActivity
import com.tunport.vpn.MainApplication
import com.tunport.vpn.NotificationPreferences
import com.tunport.vpn.ui.account.AccountViewModel
import com.tunport.vpn.ui.components.InfoIconWithOverlay
import com.tunport.vpn.ui.components.SupportContact
import com.tunport.vpn.ui.components.openSupportUri
import com.tunport.vpn.ui.components.URSwitch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import com.tunport.vpn.ui.components.URTextInputLabel
import com.tunport.vpn.ui.components.bouncyClick
import com.tunport.vpn.ui.components.entrance
import com.tunport.vpn.ui.components.URTextInput
import com.tunport.vpn.ui.components.URDialog
import com.tunport.vpn.ui.components.URInlineErrorText


import com.tunport.vpn.ui.theme.TopBarTitleTextStyle
import com.tunport.vpn.ui.theme.TunPortTheme
import com.tunport.vpn.R
import com.tunport.vpn.ShownPlan
import com.tunport.vpn.ui.components.ShownPlanName
import com.tunport.vpn.ui.components.LoginMode
import com.tunport.vpn.ui.components.PlanAccountNameLine
import com.bringyour.sdk.Sdk
import com.tunport.vpn.TAG
import com.tunport.vpn.ui.Route
import com.tunport.vpn.ui.components.ButtonStyle
import com.tunport.vpn.ui.components.URButton
import com.tunport.vpn.ui.shared.models.ProvideControlMode
import com.tunport.vpn.ui.shared.models.provideIndicatorDotColor
import com.tunport.vpn.ui.shared.models.provideIndicatorRingColor
import com.tunport.vpn.ui.shared.models.ProvidePowerMode
import com.tunport.vpn.ui.shared.viewmodels.OverlayViewModel
import com.tunport.vpn.ui.shared.viewmodels.Plan
import com.tunport.vpn.ui.shared.viewmodels.PlanViewModel
import com.tunport.vpn.ui.shared.viewmodels.SubscriptionBalanceViewModel
import com.tunport.vpn.ui.upgrade.SubscriptionManageLine
import com.tunport.vpn.ui.wallet.BittensorKeyScreenRequests
import com.tunport.vpn.ui.wallet.BittensorKeySignOut
import com.tunport.vpn.ui.wallet.EarningsViewModel
import com.tunport.vpn.ui.wallet.SeekerSignOutcome
import com.tunport.vpn.ui.wallet.SeekerVerifyNotice
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult
import com.solana.mobilewalletadapter.clientlib.successPayload
import com.solana.publickey.SolanaPublicKey
import kotlinx.coroutines.launch
import java.util.Date
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tunport.vpn.TAG
import com.tunport.vpn.ui.components.ProvideCellPicker
import com.tunport.vpn.ui.components.ProvideControlModePicker
import com.tunport.vpn.ui.components.ProvidePowerModePicker
import com.tunport.vpn.location.MockLocationStatus
import com.tunport.vpn.location.MockLocationTarget
import com.tunport.vpn.ui.connect.providerlocations.MockLocationViewModel
import com.tunport.vpn.ui.login.SeedphraseDisplayScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.tunport.vpn.ui.theme.AppTheme
import com.tunport.vpn.ui.theme.ThemeMode
import com.tunport.vpn.ui.theme.ThemePreferences
import com.tunport.vpn.ui.theme.currentThemeMode

/**
 * Stateful root composable for the Settings screen, observing view model states
 * and binding UI callbacks for account management, network modes, permissions,
 * seed phrase verification, and mock location synchronization.
 *
 * @param navController Navigation controller for routing to nested screens and external flows.
 * @param accountViewModel ViewModel managing authenticated user profile and client identity.
 * @param planViewModel ViewModel managing subscription tier and upgrade options.
 * @param settingsViewModel ViewModel managing application configuration and hardware preferences.
 * @param overlayViewModel ViewModel managing global overlay dialogs and sheets.
 * @param activityResultSender Sender for Mobile Wallet Adapter (MWA) activity results.
 * @param earningsViewModel ViewModel managing earnings, rewards, and Seeker token holder status.
 * @param isPro True if the current account holds an active supporter subscription tier.
 * @param currentStore The store of the current subscription, null when there is none.
 * @param planNotices The lines under the plan row (the past-due notice, PaymentPastDueNotice).
 * @param mockLocationViewModel ViewModel managing mock location simulation preferences and status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    accountViewModel: AccountViewModel,
    settingsViewModel: SettingsViewModel,
    overlayViewModel: OverlayViewModel,
    activityResultSender: ActivityResultSender?,
    mockLocationViewModel: MockLocationViewModel = hiltViewModel(),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mockLocationState by mockLocationViewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        mockLocationViewModel.refreshEligibility()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mockLocationViewModel.refreshEligibility()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationsAllowed = settingsViewModel.permissionGranted.collectAsState().value
    val showDeleteAccountDialog = settingsViewModel.showDeleteAccountDialog.collectAsState().value
    val isPresentingAuthCodeDialog = settingsViewModel.isPresentingAuthCodeDialog.collectAsState().value
    val authCode = settingsViewModel.authCode.collectAsState().value

    val networkUser = accountViewModel.networkUser.collectAsState().value
    val authMethods = remember(networkUser) { networkUser?.let { parseAuthMethods(it) } ?: emptyList() }
    val isAddingAuth = settingsViewModel.isAddingAuth.collectAsState().value
    val isRemovingAuth = settingsViewModel.isRemovingAuth.collectAsState().value

    var presentAddAuthSheet by rememberSaveable { mutableStateOf(false) }
    var pendingRemoveMethod by remember { mutableStateOf<String?>(null) }
    var removeAuthError by remember { mutableStateOf<String?>(null) }

    val generatedSeedphrase = settingsViewModel.generatedSeedphrase.collectAsState().value
    val isGeneratingSeedphrase = settingsViewModel.isGeneratingSeedphrase.collectAsState().value
    val isRegeneratingSeedphrase = settingsViewModel.isRegeneratingSeedphrase.collectAsState().value

    var pendingSeedphraseAction by remember { mutableStateOf<SeedphraseAction?>(null) }
    var seedphraseActionError by remember { mutableStateOf<String?>(null) }

    // Close the confirm dialog only once the request actually succeeds (mirrors
    // the remove-sign-in-method dialog, which closes on its onSuccess callback,
    // not eagerly on tap) -- otherwise an async error has nowhere to render,
    // since seedphraseActionError lives inside this dialog's own content.
    LaunchedEffect(generatedSeedphrase) {
        if (generatedSeedphrase != null) {
            pendingSeedphraseAction = null
        }
    }

    val scope = rememberCoroutineScope()

    val solanaUri = Uri.parse("https://ur.io")
    val iconUri = Uri.parse("favicon.ico")
    val identityName = "TunPort"
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val clipboardManager = LocalClipboardManager.current

    var isPresentingRenameDevice by rememberSaveable { mutableStateOf(false) }
    var editingDeviceName by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }

    // the bundled release note in the reader's language, which the version
    // row opens; with none the row stays plain text
    val releaseNotes = settingsViewModel.releaseNotes.collectAsState().value
    val locales = LocalConfiguration.current.locales
    val releaseNote = remember(releaseNotes, locales) {
        releaseNotes?.noteFor((0 until locales.size()).map { locales[it] })
    }
    var isPresentingReleaseNotes by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        settingsViewModel.fetchDeviceInfo()
    }

    SettingsScreen(
        navController,
        clientId = accountViewModel.clientId,
        notificationsAllowed = notificationsAllowed,
        requestAllowNotifications = settingsViewModel.triggerPermissionRequest,
        notificationsPermanentlyDenied = settingsViewModel.notificationsPermanentlyDenied,
        allowProductUpdates = settingsViewModel.allowProductUpdates,
        toggleAllowProductUpdates = settingsViewModel.toggleAllowProductUpdates,
        provideControlMode = settingsViewModel.provideControlMode,
        setProvideControlMode = settingsViewModel.setProvideControlMode,
        deviceName = settingsViewModel.deviceName,
        deviceSpec = settingsViewModel.deviceSpec,
        onEditDeviceName = {
            editingDeviceName = TextFieldValue(settingsViewModel.deviceName)
            isPresentingRenameDevice = true
        },
        networkName = networkUser?.networkName,
        showDeleteAccountDialog = showDeleteAccountDialog,
        setShowDeleteAccountDialog = settingsViewModel.setShowDeleteAccountDialog,
        deleteAccount = settingsViewModel.deleteAccount,
        isDeletingAccount = settingsViewModel.isDeletingAccount.collectAsState().value,
        routeLocal = settingsViewModel.routeLocal.collectAsState().value,
        toggleRouteLocal = settingsViewModel.toggleRouteLocal,
        snackbarHostState = snackbarHostState,
        version = settingsViewModel.version,
        onOpenReleaseNotes = if (releaseNote != null) {
            { isPresentingReleaseNotes = true }
        } else {
            null
        },
        allowProvideCell = settingsViewModel.allowProvideOnCell.collectAsState().value,
        toggleProvideCell = settingsViewModel.toggleAllowProvideOnCell,
        providePowerMode = settingsViewModel.providePowerMode.collectAsState().value,
        setProvidePowerMode = settingsViewModel.setProvidePowerMode,
        authCodeCreate = settingsViewModel.authCodeCreate,
        authCode = authCode,
        isCreatingAuthCode = settingsViewModel.isCreatingAuthCode.collectAsState().value,
        setDisplayAuthCodeDialog = settingsViewModel.setIsPresentingAuthCodeDialog,
        provideIndicatorColor = provideIndicatorDotColor(
            settingsViewModel.provideMode.collectAsState().value,
            settingsViewModel.providePaused.collectAsState().value,
        ),
        provideIndicatorRingColor = provideIndicatorRingColor(
            settingsViewModel.provideMode.collectAsState().value,
            settingsViewModel.providePaused.collectAsState().value,
        ),
        authMethods = authMethods,
        onRemoveAuthMethod = { method -> pendingRemoveMethod = method },
        onAddAuthMethodClick = { presentAddAuthSheet = true },
        hasSeedphrase = authMethods.contains("seedphrase"),
        isGeneratingSeedphrase = isGeneratingSeedphrase,
        isRegeneratingSeedphrase = isRegeneratingSeedphrase,
        onSeedphraseActionClick = { action -> pendingSeedphraseAction = action },
        mockLocationEnabled = mockLocationState.enabled,
        mockLocationSetupComplete = mockLocationState.setupComplete,
        mockLocationStatus = mockLocationState.status,
        mockLocationTarget = mockLocationState.target,
        onToggleMockLocation = {
            val enabled = !mockLocationState.enabled
            mockLocationViewModel.setEnabled(enabled)
            if (mockLocationState.status == MockLocationStatus.ORPHANED || (enabled && !mockLocationState.setupComplete)) {
                navController.navigate(Route.MockLocationGuide)
            }
        },
        onOpenMockLocationGuide = {
            navController.navigate(Route.MockLocationGuide)
        },
    )

    if (isPresentingRenameDevice) {
        val deviceNameUpdated = stringResource(id = R.string.device_name_updated)
        val deviceNameUpdateFailed = stringResource(id = R.string.error_updating_device_name)
        URDialog(
            visible = true,
            onDismiss = { isPresentingRenameDevice = false }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(id = R.string.device_name_label),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppTheme.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                URTextInput(
                    value = editingDeviceName,
                    onValueChange = { editingDeviceName = it },
                    label = null,
                    placeholder = stringResource(id = R.string.device_name_label),
                )
                Spacer(modifier = Modifier.height(16.dp))
                URButton(
                    onClick = {
                        settingsViewModel.updateDeviceName(editingDeviceName.text) { success ->
                            isPresentingRenameDevice = false
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = if (success) deviceNameUpdated else deviceNameUpdateFailed,
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    },
                    enabled = !settingsViewModel.isUpdatingDeviceName
                ) { buttonTextStyle ->
                    Text(stringResource(id = R.string.save), style = buttonTextStyle)
                }
            }
        }
    }

    if (isPresentingAuthCodeDialog) {
        AuthCodeCreateDialog(
            authCode = authCode,
            onDismissRequest = {
                settingsViewModel.setIsPresentingAuthCodeDialog(false)
            },
            copyAuthCode = {
                clipboardManager.setText(AnnotatedString(authCode ?: ""))
                settingsViewModel.setIsPresentingAuthCodeDialog(false)
            }
        )
    }

    AddAuthMethodSheet(
        visible = presentAddAuthSheet,
        onDismiss = { presentAddAuthSheet = false },
        showSsoOptions = BuildConfig.BRINGYOUR_BUNDLE_SSO_GOOGLE,
        activityResultSender = activityResultSender,
        isAddingAuth = isAddingAuth,
        addAuth = settingsViewModel.addAuth,
        onAdded = {
            presentAddAuthSheet = false
            accountViewModel.refreshNetworkUser()
        }
    )

    if (isPresentingReleaseNotes && releaseNotes != null && releaseNote != null) {
        ReleaseNotesSheet(
            notes = releaseNotes,
            note = releaseNote,
            version = displayVersion(settingsViewModel.version),
            onDismiss = { isPresentingReleaseNotes = false },
        )
    }

    URDialog(
        visible = pendingRemoveMethod != null,
        onDismiss = {
            pendingRemoveMethod = null
            removeAuthError = null
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(id = R.string.remove_this_sign_in_method),
                style = MaterialTheme.typography.headlineSmall,
                color = AppTheme.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(
                    id = R.string.are_you_sure_you_want_to_remove,
                    pendingRemoveMethod?.let { methodDisplayName(it) } ?: "",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.textPrimary
            )
            if (removeAuthError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                URInlineErrorText(removeAuthError)
            }
            Spacer(modifier = Modifier.height(16.dp))
            URButton(
                onClick = {
                    val method = pendingRemoveMethod ?: return@URButton
                    removeAuthError = null
                    settingsViewModel.removeAuth(
                        method,
                        {
                            pendingRemoveMethod = null
                            accountViewModel.refreshNetworkUser()
                        },
                        { msg -> removeAuthError = msg }
                    )
                },
                enabled = !isRemovingAuth,
                isProcessing = isRemovingAuth
            ) { buttonTextStyle ->
                Text(stringResource(id = R.string.remove), style = buttonTextStyle)
            }
        }
    }

    URDialog(
        visible = pendingSeedphraseAction != null,
        onDismiss = {
            pendingSeedphraseAction = null
            seedphraseActionError = null
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val isRegenerate = pendingSeedphraseAction == SeedphraseAction.REGENERATE
            Text(
                stringResource(
                    id = if (isRegenerate) R.string.regenerate_seedphrase_title else R.string.generate_a_recovery_seedphrase
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = AppTheme.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(
                    id = if (isRegenerate) {
                        R.string.regenerate_seedphrase_body
                    } else {
                        R.string.a_seedphrase_lets_you_recover_your_account_2
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.textPrimary
            )
            if (seedphraseActionError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                URInlineErrorText(seedphraseActionError)
            }
            Spacer(modifier = Modifier.height(16.dp))
            URButton(
                onClick = {
                    seedphraseActionError = null
                    val onError: (String) -> Unit = { msg -> seedphraseActionError = msg }
                    if (isRegenerate) {
                        settingsViewModel.regenerateSeedphrase(onError)
                    } else {
                        settingsViewModel.generateSeedphrase(onError)
                    }
                },
                enabled = !isGeneratingSeedphrase && !isRegeneratingSeedphrase,
                isProcessing = isGeneratingSeedphrase || isRegeneratingSeedphrase
            ) { buttonTextStyle ->
                Text(stringResource(id = if (isRegenerate) R.string.regenerate else R.string.generate), style = buttonTextStyle)
            }
        }
    }

    if (generatedSeedphrase != null) {
        SeedphraseDisplayScreen(
            seedphrase = generatedSeedphrase,
            onConfirmed = {
                settingsViewModel.dismissSeedphraseDisplay()
                accountViewModel.refreshNetworkUser()
            },
            onBack = {
                settingsViewModel.dismissSeedphraseDisplay()
                accountViewModel.refreshNetworkUser()
            }
        )
    }

}

// the version as the version row shows it, which the release notes repeat.
// The build's short identifier leads it (custom build): TPORT marks this as
// the TunPort build, distinct from any upstream version string.
private fun displayVersion(version: String): String =
    "TPORT " + version.ifEmpty { "0.0.0" }

// stateless presentation half of the settings screen: every value and
// callback is hoisted into the stateful composable above, which is what makes
// the previews at the bottom of this file possible
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    navController: NavController,
    clientId: String,
    notificationsAllowed: Boolean,
    notificationsPermanentlyDenied: Boolean,
    requestAllowNotifications: () -> Unit,
    allowProductUpdates: Boolean,
    toggleAllowProductUpdates: () -> Unit,
    provideControlMode: ProvideControlMode,
    setProvideControlMode: (ProvideControlMode) -> Unit,
    deviceName: String = "",
    deviceSpec: String = "",
    onEditDeviceName: () -> Unit = {},
    networkName: String? = null,
    setShowDeleteAccountDialog: (Boolean) -> Unit = {},
    showDeleteAccountDialog: Boolean,
    deleteAccount: (onSuccess: (signedOutDevice: com.bringyour.sdk.DeviceLocal) -> Unit, onFailure: (DeleteAccountOutcome.Failed) -> Unit) -> Unit,
    isDeletingAccount: Boolean,
    routeLocal: Boolean,
    toggleRouteLocal: () -> Unit,
    snackbarHostState: SnackbarHostState,
    version: String,
    // opens the bundled release notes from the version row; null leaves the
    // row plain text, when the app has no note it can read
    onOpenReleaseNotes: (() -> Unit)? = null,
    allowProvideCell: Boolean,
    toggleProvideCell: () -> Unit,
    providePowerMode: ProvidePowerMode = ProvidePowerMode.DEFAULT,
    setProvidePowerMode: (ProvidePowerMode) -> Unit = {},
    authCodeCreate: () -> Unit,
    authCode: String?,
    isCreatingAuthCode: Boolean,
    setDisplayAuthCodeDialog: (Boolean) -> Unit,
    provideIndicatorColor: Color,
    provideIndicatorRingColor: Color? = null,
    authMethods: List<String>,
    onRemoveAuthMethod: (String) -> Unit,
    onAddAuthMethodClick: () -> Unit,
    hasSeedphrase: Boolean,
    isGeneratingSeedphrase: Boolean,
    isRegeneratingSeedphrase: Boolean,
    onSeedphraseActionClick: (SeedphraseAction) -> Unit,
    mockLocationEnabled: Boolean = false,
    mockLocationSetupComplete: Boolean = false,
    mockLocationStatus: MockLocationStatus = MockLocationStatus.DISABLED,
    mockLocationTarget: MockLocationTarget? = null,
    onToggleMockLocation: () -> Unit = {},
    onOpenMockLocationGuide: () -> Unit = {},
) {

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val application = context.applicationContext as? MainApplication
    // outlives the delete dialog, which closes before the failure snackbar shows
    val deleteAccountScope = rememberCoroutineScope()

    val depinHubStr = "DePIN Hub"
    val depinHubLink = "https://depinhub.io/projects/urnetwork"

    // the app language: "system" follows the device, a tag pins one app-wide
    var languageSheetPresented by rememberSaveable { mutableStateOf(false) }
    var selectedLanguageTag by rememberSaveable { mutableStateOf(currentAppLanguageTag()) }

    // the app's appearance: system light/dark, or one pinned for the app
    var themeSheetPresented by rememberSaveable { mutableStateOf(false) }
    val selectedThemeMode = currentThemeMode()

    // the live notification's own choices (custom build): the live speeds on
    // or off, and what the Live Updates chip reads
    var chipContentSheetPresented by rememberSaveable { mutableStateOf(false) }
    val liveSpeedsEnabled = currentLiveSpeeds()
    val selectedChipContent = currentLiveChipContent()

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(id = R.string.settings),
                        style = TopBarTitleTextStyle
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(id = R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppTheme.bg
                ),
                actions = {},
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .tabletReadableColumn()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(id = R.string.settings), style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(modifier = Modifier.height(64.dp))

            /**
             * Client ID
             */
            URTextInputLabel(
                text = stringResource(id = R.string.client_id),
                modifier = Modifier.entrance(1),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Color(0x1AFFFFFF),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .bouncyClick {
                        clipboardManager.setText(AnnotatedString(clientId))
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,

            ) {
                Text(
                    clientId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textMuted
                )

                Icon(
                    painter = painterResource(id = R.drawable.content_copy),
                    contentDescription = stringResource(id = R.string.copy),
                    tint = AppTheme.textMuted,
                    modifier = Modifier.width(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * Auth code
             */
            URTextInputLabel(
                text = stringResource(id = R.string.account),
                modifier = Modifier.entrance(2),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.auth_code),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                TextButton(onClick = {
                    authCodeCreate()
                    setDisplayAuthCodeDialog(true)
                }) {
                    Text(
                        stringResource(id = R.string.create),
                        color = AppTheme.accentAlt
                    )
                }
            }
            Text(
                stringResource(id = R.string.auth_code_expires),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            Spacer(modifier = Modifier.height(18.dp))

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * Seedphrase
             */
            URTextInputLabel(
                text = stringResource(id = R.string.seedphrase),
                modifier = Modifier.entrance(3),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = if (hasSeedphrase) R.string.regenerate_seedphrase else R.string.generate_seedphrase),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if ((hasSeedphrase && isRegeneratingSeedphrase) || (!hasSeedphrase && isGeneratingSeedphrase)) {
                        CircularProgressIndicator(modifier = Modifier.width(16.dp))
                    } else {
                        TextButton(onClick = {
                            onSeedphraseActionClick(
                                if (hasSeedphrase) SeedphraseAction.REGENERATE else SeedphraseAction.GENERATE
                            )
                        }) {
                            Text(
                                stringResource(id = if (hasSeedphrase) R.string.regenerate else R.string.generate),
                                color = AppTheme.accentAlt
                            )
                        }
                    }
                }
            }
            Text(
                stringResource(id = R.string.a_seedphrase_lets_you_recover_your_account),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * Sign-In Methods
             */
            URTextInputLabel(
                text = stringResource(id = R.string.sign_in_methods),
                modifier = Modifier.entrance(4),
            )

            authMethods.forEach { method ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        methodDisplayName(method),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textPrimary
                    )

                    // removing the last method would permanently lock the
                    // account after logout -- keep at least one way to sign in
                    if (authMethods.size > 1) {
                        TextButton(onClick = { onRemoveAuthMethod(method) }) {
                            Text(
                                stringResource(id = R.string.remove),
                                color = AppTheme.danger
                            )
                        }
                    }
                }
            }

            TextButton(onClick = onAddAuthMethodClick) {
                Text(
                    stringResource(id = R.string.add_sign_in_method),
                    color = AppTheme.accentAlt
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * General
             */
            URTextInputLabel(
                text = stringResource(id = R.string.general),
                modifier = Modifier.entrance(5),
            )

            /**
             * Battery optimization
             */

            // the switch's 48 dp touch target fills the rest
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.ignore_battery_optimizations),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                BatteryOptimizationToggle()

            }

            Row {
                Text(
                    stringResource(
                        id = if (supportsBatteryOptimizationExemption()) {
                            R.string.disable_ignore_battery_settings_hint
                        } else {
                            R.string.battery_optimization_settings_hint
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.textMuted
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * Device name and spec
             */
            URTextInputLabel(
                text = stringResource(id = R.string.device),
                modifier = Modifier.entrance(6),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick { onEditDeviceName() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.device_name_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        deviceName.ifEmpty { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textMuted
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(id = R.string.edit_device_name),
                        tint = AppTheme.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.device_spec_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )
                Spacer(modifier = Modifier.width(16.dp))
                // the spec string can be very long; keep it to one ellipsized line
                Text(
                    deviceSpec.ifEmpty { "—" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            /**
             * Manage devices: the network's devices and hosted proxies, each
             * removable to free a slot of the plan
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.ManageDevices)
                    }
                    .padding(vertical = 6.dp)
                    .testTag("acceptance.settings_manage_devices"),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(id = R.string.manage_devices),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            URTextInputLabel(
                text = stringResource(id = R.string.connections),
                modifier = Modifier.entrance(7),
            )

            ProvideControlModePicker(
                provideControlMode,
                setProvideControlMode,
                provideIndicatorColor,
                provideIndicatorRingColor
            )

            // the switch's 48 dp touch target fills the rest
            Spacer(modifier = Modifier.height(4.dp))

            /**
             * Allow providing on cell networks
             */
            ProvideCellPicker(
                allowProvideCell = allowProvideCell,
                toggleProvideCell = toggleProvideCell
            )

            // the switch's 48 dp touch target fills the rest
            Spacer(modifier = Modifier.height(4.dp))

            /**
             * Providing on battery: keep providing, pause in Battery Saver
             * (the default), or pause until charging
             */
            ProvidePowerModePicker(
                providePowerMode = providePowerMode,
                setProvidePowerMode = setProvidePowerMode
            )

            // the switch's 48 dp touch target fills the rest
            Spacer(modifier = Modifier.height(4.dp))

            /**
             * Kill switch
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(id = R.string.kill_switch),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textPrimary
                    )

                    InfoIconWithOverlay(
                        contentDescription = stringResource(
                            id = R.string.show_kill_switch_exception
                        )
                    ) {
                        Column {
                            Text(
                                stringResource(id = R.string.kill_switch_exception),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTheme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // the tunnel captures ::/0 like 0.0.0.0/0 (VpnRoutes.kt),
                            // so the only public-route exception is SMTP on port 25
                            Text(
                                stringResource(id = R.string.kill_switch_exception_smtp_detail),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.accentAlt
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                stringResource(id = R.string.kill_switch_exception_unrecognized_encrypted),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.accentAlt
                            )
                        }
                    }
                }

                URSwitch(
                    checked = !routeLocal,
                    toggle = {
                        toggleRouteLocal()
                    },
                )
            }

            // no spacer: the two switches' 48 dp touch targets space these rows

            /**
             * Device location sync (the mock location provider setup guide)
             */
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .bouncyClick {
                                onOpenMockLocationGuide()
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(id = R.string.mock_location_settings_row),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.textPrimary
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AppTheme.textMuted
                        )
                    }

                    // ORPHANED is not a togglable state: the test providers are
                    // stuck until TunPort is re-selected in developer options
                    // and cleanup retries itself, so a switch that still reads "on"
                    // would be lying. Every other state stays tappable — an
                    // incomplete setup reaches the guide through this switch.
                    URSwitch(
                        checked = mockLocationEnabled &&
                                mockLocationStatus != MockLocationStatus.ORPHANED,
                        enabled = mockLocationStatus != MockLocationStatus.ORPHANED,
                        toggle = onToggleMockLocation,
                    )
                }

                val statusSubtitle = when {
                    mockLocationStatus == MockLocationStatus.ORPHANED ->
                        stringResource(id = R.string.mock_location_status_stuck)
                    mockLocationStatus == MockLocationStatus.ERROR_TRANSIENT ->
                        stringResource(id = R.string.mock_location_status_retrying)
                    mockLocationEnabled && !mockLocationSetupComplete ->
                        stringResource(id = R.string.mock_location_needs_setup)
                    mockLocationStatus == MockLocationStatus.ACTIVE && mockLocationTarget != null ->
                        stringResource(id = R.string.mock_location_active, mockLocationTarget.label)
                    mockLocationStatus == MockLocationStatus.ELIGIBLE && mockLocationEnabled ->
                        stringResource(id = R.string.mock_location_waiting_for_provider)
                    else -> null
                }

                if (statusSubtitle != null) {
                    // the two failure states are the only red ones; the rest of
                    // the chain is progress, not a problem
                    val statusIsError = mockLocationStatus == MockLocationStatus.ORPHANED ||
                            mockLocationStatus == MockLocationStatus.ERROR_TRANSIENT
                    Text(
                        statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (statusIsError)
                            MaterialTheme.colorScheme.error
                        else
                            AppTheme.textMuted
                    )
                }
            }

            // the switch's 48 dp touch target fills the rest
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.BlockedRegions)
                    }
                    .padding(vertical = 6.dp)
                ,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(id = R.string.blocked_locations),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            /**
             * Proxy mode: the personal VLESS proxy settings, one general
             * option of the app
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.Vless)
                    }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.proxy_mode),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }
            Text(
                stringResource(id = R.string.proxy_mode_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            Spacer(modifier = Modifier.height(32.dp))

            /**
             * Language
             */
            URTextInputLabel(
                text = stringResource(id = R.string.language),
                modifier = Modifier.entrance(8),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick { languageSheetPresented = true }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    languageDisplayName(selectedLanguageTag),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }
            Text(
                stringResource(id = R.string.language_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            if (languageSheetPresented) {
                LanguagePickerSheet(
                    selectedTag = selectedLanguageTag,
                    onSelected = { tag ->
                        selectedLanguageTag = tag
                        applyAppLanguage(tag)
                        languageSheetPresented = false
                    },
                    onDismiss = { languageSheetPresented = false },
                )
            }

            /**
             * Appearance: the light or the dark palette, or the system's own
             * choice followed live. The row shows the current mode's name.
             */
            URTextInputLabel(
                text = stringResource(id = R.string.theme_mode),
                modifier = Modifier.entrance(9),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick { themeSheetPresented = true }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    themeModeDisplayName(selectedThemeMode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }
            Text(
                stringResource(id = R.string.theme_mode_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            if (themeSheetPresented) {
                ThemeModePickerSheet(
                    selected = selectedThemeMode,
                    onSelected = { mode ->
                        ThemePreferences.set(context, mode)
                        themeSheetPresented = false
                    },
                    onDismiss = { themeSheetPresented = false },
                )
            }

            /**
             * Hotspot sharing: share the app's connection with the phones on
             * this phone's hotspot (custom build).
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.Hotspot)
                    }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.hotspot_share),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }
            Text(
                stringResource(id = R.string.hotspot_share_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            // allow notifications
            URTextInputLabel(
                text = stringResource(id = R.string.notifications_label),
                modifier = Modifier.entrance(10),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.receive_notifications),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                URSwitch(
                    checked = notificationsAllowed,
                    enabled = !notificationsAllowed && !notificationsPermanentlyDenied,
                    toggle = {
                        requestAllowNotifications()
                    },
                )
            }

            Text(
                if (notificationsPermanentlyDenied || notificationsAllowed) stringResource(id = R.string.update_notification_settings) else "",
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            /**
             * The live notification (custom build): the tunnel's real speeds
             * in the connected notification, and what the Live Updates chip
             * (the status-bar pill, the Dynamic Island on Android 16) reads.
             * Turning the speeds off is the battery answer -- the
             * notification then stops refreshing on readings entirely.
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(id = R.string.live_speeds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                URSwitch(
                    checked = liveSpeedsEnabled,
                    toggle = {
                        NotificationPreferences.setLiveSpeeds(context, !liveSpeedsEnabled)
                    },
                )
            }

            Text(
                stringResource(id = R.string.live_speeds_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick { chipContentSheetPresented = true }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    liveChipContentDisplayName(selectedChipContent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.textPrimary
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.textMuted
                )
            }
            Text(
                stringResource(id = R.string.live_chip_note),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.textMuted
            )

            if (chipContentSheetPresented) {
                LiveChipContentPickerSheet(
                    selected = selectedChipContent,
                    onSelected = { content ->
                        NotificationPreferences.setChipContent(context, content)
                        chipContentSheetPresented = false
                    },
                    onDismiss = { chipContentSheetPresented = false },
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            /**
            * Version
             */
            URTextInputLabel(
                text = stringResource(id = R.string.developer),
                modifier = Modifier.entrance(11),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.Developer)
                    }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(id = R.string.dev_open_tools),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            /**
             * Version. The label and the version are one row, which opens the
             * bundled release notes (ReleaseNotesSheet) when the app has a note
             * it can read. It is 48 dp tall to touch whether or not it opens
             * anything, so its box stays put when the note loads; the room
             * above and below its text replaces 4 dp of each spacer around it
             */
            val releaseNotesLabel = stringResource(id = R.string.release_notes)
            // the build's hidden signature (custom build): seven taps on the
            // version itself and it shows once — a quiet line only someone
            // looking for it will ever find
            var versionTaps by remember { mutableStateOf(0) }
            var signatureShown by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onOpenReleaseNotes != null) {
                            Modifier.clickable(
                                onClickLabel = releaseNotesLabel,
                                role = Role.Button,
                                onClick = onOpenReleaseNotes,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    URTextInputLabel(
                        text = stringResource(id = R.string.version_info),
                        modifier = Modifier.entrance(12),
                    )
                    Text(
                        displayVersion(version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.textPrimary,
                        modifier = Modifier.clickable {
                            versionTaps += 1
                            if (versionTaps >= 7 && !signatureShown) {
                                signatureShown = true
                            }
                        }
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = signatureShown,
                        enter = androidx.compose.animation.fadeIn() +
                                androidx.compose.animation.expandVertically(),
                    ) {
                        Text(
                            stringResource(id = R.string.hidden_signature),
                            style = MaterialTheme.typography.labelMedium,
                            color = AppTheme.accent,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                if (onOpenReleaseNotes != null) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            /**
             * Protocol
             */
            val uriHandler = LocalUriHandler.current
            Text(
                stringResource(id = R.string.uses_ur_protocol),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.accentAlt,
                modifier = Modifier.clickable {
                    uriHandler.openUri("https://ur.xyz")
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            /**
             * Licenses
             */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClick {
                        navController.navigate(Route.Licenses)
                    }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(id = R.string.licenses),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row{
                URButton(
                    onClick = {
                        setShowDeleteAccountDialog(true)
                    },
                    style = ButtonStyle.WARNING
                ) { buttonTextStyle ->
                    Text(
                        stringResource(id = R.string.delete_account),
                        style = buttonTextStyle
                    )
                }
            }

        }

        if (showDeleteAccountDialog) {
            // scoped to the dialog: closing it discards the entry, so the
            // next open starts empty rather than pre-confirmed
            var deleteConfirmText by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
            val requiresTypedName = DeleteAccountConfirmation.requiresTypedName(networkName)
            val deleteConfirmed = DeleteAccountConfirmation.confirms(networkName, deleteConfirmText.text)
            val deleteAccountFailedText = stringResource(id = R.string.error_deleting_account)
            // the network the dialog deletes, and whether its payout key on this
            // device is unsaved: the phrase can't be recovered once the key goes
            // with the account
            val deletedNetworkId = remember { BittensorKeySignOut.networkId(context) }
            val keyNeedsBackup = remember { BittensorKeySignOut.needsBackup(context, deletedNetworkId) }

            FoldSafeBasicAlertDialog(
                onDismissRequest = {
                    setShowDeleteAccountDialog(false)
                },
            ) {

                Surface(
                    modifier = Modifier
                        .wrapContentWidth()
                        .wrapContentHeight(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = AlertDialogDefaults.TonalElevation
                ) {

                    Column(modifier = Modifier.padding(16.dp)) {

                        Row {
                            Text(
                                stringResource(id = R.string.delete_account),
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row {
                            Text(
                                stringResource(id = R.string.sorry_to_see_you_go),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row {
                            Text(
                                stringResource(id = R.string.are_you_sure_delete_account),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        if (keyNeedsBackup) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Row {
                                Text(
                                    stringResource(id = R.string.bittensor_key_delete_account_message_2),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }

                        if (requiresTypedName) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Row {
                                Text(
                                    stringResource(
                                        id = R.string.delete_account_type_network_name,
                                        networkName ?: ""
                                    ),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            URTextInput(
                                value = deleteConfirmText,
                                onValueChange = { deleteConfirmText = it },
                                label = null,
                                placeholder = networkName ?: "",
                                // network names are lowercase identifiers;
                                // an auto-capitalised or auto-corrected
                                // entry would never match
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done
                                ),
                                enabled = !isDeletingAccount,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (keyNeedsBackup) {
                            URButton(
                                onClick = {
                                    setShowDeleteAccountDialog(false)
                                    BittensorKeyScreenRequests.request()
                                },
                                enabled = !isDeletingAccount,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("acceptance.account.delete.backUpFirst")
                            ) { buttonTextStyle ->
                                Text(
                                    stringResource(id = R.string.bittensor_key_back_up_first),
                                    style = buttonTextStyle
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            URButton(
                                onClick = {
                                    setShowDeleteAccountDialog(false)
                                },
                                style = ButtonStyle.OUTLINE,
                                modifier = Modifier.weight(1f)
                            ) { buttonTextStyle ->
                                Text(
                                    stringResource(id = R.string.cancel),
                                    style = buttonTextStyle
                                )
                            }

                            URButton(
                                onClick = {

                                    deleteAccount(
                                        { signedOutDevice ->
                                            setShowDeleteAccountDialog(false)

                                            // the network is gone, and so is its payout key
                                            // on this device, with its reminder
                                            BittensorKeySignOut.forgetNetwork(context, deletedNetworkId)

                                            // only the deleted account signs out: by the
                                            // server's answer it may be signed out already,
                                            // and the next account signed in
                                            if (application?.logout(signedOutDevice) == true) {
                                                val intent = Intent(context, LoginActivity::class.java)
                                                context.startActivity(intent)

                                                (context as? Activity)?.finish()
                                            }

                                        },
                                        { failed ->
                                            // the account still exists: stay signed in, say why
                                            setShowDeleteAccountDialog(false)
                                            val message = DeleteAccountOutcome.failureMessage(deleteAccountFailedText, failed)
                                            deleteAccountScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = message,
                                                    withDismissAction = true,
                                                    duration = SnackbarDuration.Indefinite
                                                )
                                            }
                                        }
                                    )
                                },
                                style = ButtonStyle.WARNING,
                                enabled = deleteConfirmed && !isDeletingAccount,
                                isProcessing = isDeletingAccount,
                                modifier = Modifier.weight(1f)
                            ) { buttonTextStyle ->
                                Text(
                                    stringResource(id = R.string.delete_account),
                                    style = buttonTextStyle
                                )
                            }
                        }

                    }
                }

            }
        }

    }
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    val navController = rememberNavController()

    TunPortTheme {
        SettingsScreen(
            navController,
            clientId = "0000abc0-1111-0000-a123-000000abc000",
            notificationsAllowed = true,
            notificationsPermanentlyDenied = false,
            requestAllowNotifications = {},
            allowProductUpdates = true,
            toggleAllowProductUpdates = {},
            provideControlMode = ProvideControlMode.AUTO,
            setProvideControlMode = {},
            showDeleteAccountDialog = false,
            setShowDeleteAccountDialog = {},
            deleteAccount = { onSuccess, onFailure -> },
            isDeletingAccount = false,
            routeLocal = false,
            toggleRouteLocal = {},
            snackbarHostState = remember { SnackbarHostState() },
            version = "1.2.3",
            allowProvideCell = true,
            toggleProvideCell = {},
            authCodeCreate = {},
            authCode = null,
            isCreatingAuthCode = false,
            setDisplayAuthCodeDialog = {},
            provideIndicatorColor = AppTheme.success,
            authMethods = listOf("email"),
            onRemoveAuthMethod = {},
            onAddAuthMethodClick = {},
            hasSeedphrase = false,
            isGeneratingSeedphrase = false,
            isRegeneratingSeedphrase = false,
            onSeedphraseActionClick = {},
        )
    }
}

@Composable
fun BatteryOptimizationToggle() {
    val context = LocalContext.current
    var isIgnored by remember { mutableStateOf(false) }

    // Check status when the screen resumes
    // we can't get "allow" or "deny" response when we fire the activity
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                isIgnored = powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // the switch reflects the system state; the app cannot change it itself,
    // so a tap asks for the exemption or opens the system setting
    // (batteryOptimizationAction), and the state is re-read on resume
    URSwitch(
        checked = isIgnored,
        toggle = {
            performBatteryOptimizationAction(context, isIgnored)
        }
    )
}

@Preview
@Composable
private fun SettingsScreenSupporterPreview() {
    val navController = rememberNavController()
    TunPortTheme {
        SettingsScreen(
            navController,
            clientId = "0000abc0-1111-0000-a123-000000abc000",
            notificationsAllowed = true,
            notificationsPermanentlyDenied = false,
            requestAllowNotifications = {},
            allowProductUpdates = true,
            toggleAllowProductUpdates = {},
            provideControlMode = ProvideControlMode.AUTO,
            setProvideControlMode = {},
            showDeleteAccountDialog = false,
            setShowDeleteAccountDialog = {},
            deleteAccount = { onSuccess, onFailure -> },
            isDeletingAccount = false,
            routeLocal = false,
            toggleRouteLocal = {},
            snackbarHostState = remember { SnackbarHostState() },
            version = "1.2.3",
            allowProvideCell = true,
            toggleProvideCell = {},
            authCodeCreate = {},
            authCode = null,
            isCreatingAuthCode = false,
            setDisplayAuthCodeDialog = {},
            provideIndicatorColor = AppTheme.success,
            authMethods = listOf("email"),
            onRemoveAuthMethod = {},
            onAddAuthMethodClick = {},
            hasSeedphrase = false,
            isGeneratingSeedphrase = false,
            isRegeneratingSeedphrase = false,
            onSeedphraseActionClick = {},
        )
    }
}

@Preview
@Composable
private fun SettingsScreenNotificationsDisabledPreview() {
    val navController = rememberNavController()
    TunPortTheme {
        SettingsScreen(
            navController,
            clientId = "0000abc0-1111-0000-a123-000000abc000",
            notificationsAllowed = false,
            notificationsPermanentlyDenied = true,
            requestAllowNotifications = {},
            allowProductUpdates = true,
            toggleAllowProductUpdates = {},
            provideControlMode = ProvideControlMode.AUTO,
            setProvideControlMode = {},
            showDeleteAccountDialog = false,
            setShowDeleteAccountDialog = {},
            deleteAccount = { onSuccess, onFailure -> },
            isDeletingAccount = false,
            routeLocal = false,
            toggleRouteLocal = {},
            snackbarHostState = remember { SnackbarHostState() },
            version = "1.2.3",
            allowProvideCell = true,
            toggleProvideCell = {},
            authCodeCreate = {},
            authCode = null,
            isCreatingAuthCode = false,
            setDisplayAuthCodeDialog = {},
            provideIndicatorColor = AppTheme.success,
            authMethods = listOf("email"),
            onRemoveAuthMethod = {},
            onAddAuthMethodClick = {},
            hasSeedphrase = false,
            isGeneratingSeedphrase = false,
            isRegeneratingSeedphrase = false,
            onSeedphraseActionClick = {},
        )
    }
}

@Preview
@Composable
private fun SettingsScreenNotificationsAllowedPreview() {
    val navController = rememberNavController()
    TunPortTheme {
        SettingsScreen(
            navController,
            clientId = "0000abc0-1111-0000-a123-000000abc000",
            notificationsAllowed = false,
            notificationsPermanentlyDenied = false,
            requestAllowNotifications = {},
            allowProductUpdates = false,
            toggleAllowProductUpdates = {},
            provideControlMode = ProvideControlMode.AUTO,
            setProvideControlMode = {},
            showDeleteAccountDialog = false,
            setShowDeleteAccountDialog = {},
            deleteAccount = { onSuccess, onFailure -> },
            isDeletingAccount = false,
            routeLocal = false,
            toggleRouteLocal = {},
            snackbarHostState = remember { SnackbarHostState() },
            version = "1.2.3",
            allowProvideCell = true,
            toggleProvideCell = {},
            authCodeCreate = {},
            authCode = null,
            isCreatingAuthCode = false,
            setDisplayAuthCodeDialog = {},
            provideIndicatorColor = AppTheme.success,
            authMethods = listOf("email"),
            onRemoveAuthMethod = {},
            onAddAuthMethodClick = {},
            hasSeedphrase = false,
            isGeneratingSeedphrase = false,
            isRegeneratingSeedphrase = false,
            onSeedphraseActionClick = {},
        )
    }
}

@Preview
@Composable
private fun SettingsScreenDeleteAccountDialogPreview() {
    val navController = rememberNavController()
    TunPortTheme {
        SettingsScreen(
            navController,
            clientId = "0000abc0-1111-0000-a123-000000abc000",
            notificationsAllowed = false,
            notificationsPermanentlyDenied = false,
            requestAllowNotifications = {},
            allowProductUpdates = false,
            toggleAllowProductUpdates = {},
            provideControlMode = ProvideControlMode.AUTO,
            setProvideControlMode = {},
            networkName = "ur_network",
            showDeleteAccountDialog = true,
            setShowDeleteAccountDialog = {},
            deleteAccount = { onSuccess, onFailure -> },
            isDeletingAccount = false,
            routeLocal = false,
            toggleRouteLocal = {},
            snackbarHostState = remember { SnackbarHostState() },
            version = "1.2.3",
            allowProvideCell = true,
            toggleProvideCell = {},
            authCodeCreate = {},
            authCode = null,
            isCreatingAuthCode = false,
            setDisplayAuthCodeDialog = {},
            provideIndicatorColor = AppTheme.success,
            authMethods = listOf("email"),
            onRemoveAuthMethod = {},
            onAddAuthMethodClick = {},
            hasSeedphrase = false,
            isGeneratingSeedphrase = false,
            isRegeneratingSeedphrase = false,
            onSeedphraseActionClick = {},
        )
    }
}

private enum class SeedphraseAction { GENERATE, REGENERATE }

