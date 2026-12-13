package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.BackupPayload
import com.example.data.CustomerSummary
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.AddTransactionSheet
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.CustomerFormDialog
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.util.BanglaFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ROUTE_HOME = "home"
const val ROUTE_BACKUP = "backup"
const val ROUTE_CUSTOMER_DETAIL = "customer_detail/{customerId}"

@Composable
fun BakirKhataApp(viewModel: LedgerViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val homeUiState by viewModel.homeUiState.collectAsStateWithLifecycle()

    // Shared dialog & sheet states
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var deletingCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingTransactionTarget by remember { mutableStateOf<Pair<CustomerSummary, TransactionType>?>(null) }
    var pendingRestorePayload by remember { mutableStateOf<BackupPayload?>(null) }

    // Expanded layout selection state
    var expandedSelectedTab by remember { mutableStateOf(ROUTE_HOME) }
    var expandedSelectedCustomerId by remember { mutableStateOf<Long?>(null) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

    fun showMessage(resId: Int) {
        val text = context.getString(resId)
        scope.launch {
            snackbarHostState.showSnackbar(
                message = text,
                duration = SnackbarDuration.Short
            )
        }
    }

    // SAF CreateDocument launcher for exporting JSON backup
    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val success = try {
                    val json = viewModel.createBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        } ?: throw IllegalStateException("Unable to open output stream")
                    }
                    true
                } catch (_: Exception) {
                    false
                }
                if (success) {
                    viewModel.markBackupSaved()
                    showMessage(R.string.msg_backup_success)
                } else {
                    showMessage(R.string.msg_backup_error)
                }
            }
        }
    }

    // SAF OpenDocument launcher for restoring JSON backup
    val backupOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val payload = withContext(Dispatchers.IO) {
                    try {
                        val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: return@withContext null
                        viewModel.parseBackupJson(content)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (payload != null) {
                    pendingRestorePayload = payload
                } else {
                    showMessage(R.string.msg_restore_invalid)
                }
            }
        }
    }

    fun openWhatsAppReminder(customer: CustomerSummary) {
        if (customer.totalDue <= 0.001) {
            showMessage(R.string.msg_whatsapp_no_due)
            return
        }
        val normalizedPhone = BanglaFormatters.normalizeBangladeshiPhoneForWhatsApp(customer.phone)
        val message = BanglaFormatters.buildWhatsAppReminderMessage(
            customerName = customer.name,
            dueAmount = customer.totalDue
        )
        val opened = launchWhatsAppIntent(context, normalizedPhone, message)
        if (!opened) {
            showMessage(R.string.msg_whatsapp_unavailable)
        }
    }

    fun openSmsReminder(customer: CustomerSummary) {
        if (customer.totalDue <= 0.001) {
            showMessage(R.string.msg_whatsapp_no_due)
            return
        }
        val dialNumber = BanglaFormatters.normalizePhoneForDialer(customer.phone)
        val message = BanglaFormatters.buildSmsReminderMessage(
            customerName = customer.name,
            dueAmount = customer.totalDue
        )
        val opened = launchSmsIntent(context, dialNumber, message)
        if (!opened) {
            showMessage(R.string.msg_sms_unavailable)
        }
    }

    fun openDialer(customer: CustomerSummary) {
        val dialNumber = BanglaFormatters.normalizePhoneForDialer(customer.phone)
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNumber"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showMessage(R.string.msg_call_unavailable)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            // Tablet / Foldable Expanded Layout: NavigationRail + Canonical List-Detail
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        NavigationRailItem(
                            selected = expandedSelectedTab == ROUTE_HOME,
                            onClick = { expandedSelectedTab = ROUTE_HOME },
                            icon = {
                                Icon(
                                    imageVector = if (expandedSelectedTab == ROUTE_HOME) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                                    contentDescription = stringResource(R.string.nav_home)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_home)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_home_item")
                        )
                        NavigationRailItem(
                            selected = expandedSelectedTab == ROUTE_BACKUP,
                            onClick = { expandedSelectedTab = ROUTE_BACKUP },
                            icon = {
                                Icon(
                                    imageVector = if (expandedSelectedTab == ROUTE_BACKUP) Icons.Filled.Backup else Icons.Outlined.Backup,
                                    contentDescription = stringResource(R.string.nav_backup)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_backup)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_backup_item")
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (expandedSelectedTab == ROUTE_BACKUP) {
                        BackupRestoreScreen(
                            uiState = homeUiState,
                            onCreateBackupClick = {
                                backupCreateLauncher.launch(BanglaFormatters.buildBackupFileName())
                            },
                            onRestoreBackupClick = {
                                backupOpenLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val effectiveSelectedId = expandedSelectedCustomerId
                            ?: homeUiState.customers.firstOrNull()?.id

                        Box(
                            modifier = Modifier
                                .width(400.dp)
                                .fillMaxHeight()
                        ) {
                            HomeScreen(
                                uiState = homeUiState,
                                selectedCustomerId = effectiveSelectedId,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCustomerClick = { expandedSelectedCustomerId = it },
                                onAddCustomerClick = { showAddCustomerDialog = true }
                            )
                        }

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Box(modifier = Modifier.weight(1f)) {
                            if (effectiveSelectedId != null) {
                                val detailFlow = remember(effectiveSelectedId) {
                                    viewModel.observeCustomerDetail(effectiveSelectedId)
                                }
                                val detailState by detailFlow.collectAsStateWithLifecycle(
                                    initialValue = CustomerDetailUiState()
                                )
                                CustomerDetailScreen(
                                    uiState = detailState,
                                    showBackButton = false,
                                    onBackClick = {},
                                    onAddCreditClick = {
                                        detailState.customer?.let {
                                            pendingTransactionTarget = it to TransactionType.CREDIT
                                        }
                                    },
                                    onAddPaymentClick = {
                                        detailState.customer?.let {
                                            pendingTransactionTarget = it to TransactionType.PAYMENT
                                        }
                                    },
                                    onWhatsAppClick = ::openWhatsAppReminder,
                                    onSmsClick = ::openSmsReminder,
                                    onCallClick = ::openDialer,
                                    onEditCustomerClick = { editingCustomer = it },
                                    onDeleteCustomerClick = { deletingCustomer = it },
                                    onDeleteTransactionClick = { deletingTransaction = it }
                                )
                            } else {
                                CustomerDetailScreen(
                                    uiState = CustomerDetailUiState(customer = null, isLoading = false),
                                    showBackButton = false,
                                    onBackClick = {},
                                    onAddCreditClick = {},
                                    onAddPaymentClick = {},
                                    onWhatsAppClick = {},
                                    onSmsClick = {},
                                    onCallClick = {},
                                    onEditCustomerClick = {},
                                    onDeleteCustomerClick = {},
                                    onDeleteTransactionClick = {}
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Mobile / Compact Layout: Bottom NavigationBar + NavHost
            val showBottomBar = currentRoute == ROUTE_HOME || currentRoute == ROUTE_BACKUP

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 4.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_HOME,
                                onClick = {
                                    if (currentRoute != ROUTE_HOME) {
                                        navController.navigate(ROUTE_HOME) {
                                            popUpTo(ROUTE_HOME) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (currentRoute == ROUTE_HOME) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                                        contentDescription = stringResource(R.string.nav_home)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_home),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_home_item")
                            )

                            NavigationBarItem(
                                selected = currentRoute == ROUTE_BACKUP,
                                onClick = {
                                    if (currentRoute != ROUTE_BACKUP) {
                                        navController.navigate(ROUTE_BACKUP) {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (currentRoute == ROUTE_BACKUP) Icons.Filled.Backup else Icons.Outlined.Backup,
                                        contentDescription = stringResource(R.string.nav_backup)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.nav_backup),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_backup_item")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = homeUiState,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onCustomerClick = { customerId ->
                                navController.navigate("customer_detail/$customerId")
                            },
                            onAddCustomerClick = { showAddCustomerDialog = true }
                        )
                    }

                    composable(ROUTE_BACKUP) {
                        BackupRestoreScreen(
                            uiState = homeUiState,
                            onCreateBackupClick = {
                                backupCreateLauncher.launch(BanglaFormatters.buildBackupFileName())
                            },
                            onRestoreBackupClick = {
                                backupOpenLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        )
                    }

                    composable(
                        route = ROUTE_CUSTOMER_DETAIL,
                        arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                    ) { entry ->
                        val customerId = entry.arguments?.getLong("customerId") ?: -1L
                        val detailFlow = remember(customerId) {
                            viewModel.observeCustomerDetail(customerId)
                        }
                        val detailState by detailFlow.collectAsStateWithLifecycle(
                            initialValue = CustomerDetailUiState()
                        )

                        CustomerDetailScreen(
                            uiState = detailState,
                            showBackButton = true,
                            onBackClick = { navController.popBackStack() },
                            onAddCreditClick = {
                                detailState.customer?.let {
                                    pendingTransactionTarget = it to TransactionType.CREDIT
                                }
                            },
                            onAddPaymentClick = {
                                detailState.customer?.let {
                                    pendingTransactionTarget = it to TransactionType.PAYMENT
                                }
                            },
                            onWhatsAppClick = ::openWhatsAppReminder,
                            onSmsClick = ::openSmsReminder,
                            onCallClick = ::openDialer,
                            onEditCustomerClick = { editingCustomer = it },
                            onDeleteCustomerClick = { deletingCustomer = it },
                            onDeleteTransactionClick = { deletingTransaction = it }
                        )
                    }
                }
            }
        }
    }

    // Add Customer Dialog
    if (showAddCustomerDialog) {
        CustomerFormDialog(
            isEdit = false,
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone ->
                showAddCustomerDialog = false
                viewModel.addCustomer(name, phone) { newId ->
                    expandedSelectedCustomerId = newId
                    showMessage(R.string.msg_customer_added)
                }
            }
        )
    }

    // Edit Customer Dialog
    editingCustomer?.let { target ->
        CustomerFormDialog(
            isEdit = true,
            initialName = target.name,
            initialPhone = target.phone,
            onDismiss = { editingCustomer = null },
            onSave = { name, phone ->
                editingCustomer = null
                viewModel.updateCustomer(target.id, name, phone, target.createdAt) {
                    showMessage(R.string.msg_customer_updated)
                }
            }
        )
    }

    // Add Credit / Payment Bottom Sheet
    pendingTransactionTarget?.let { (customer, txType) ->
        AddTransactionSheet(
            customerName = customer.name,
            currentDue = customer.totalDue,
            type = txType,
            onDismiss = { pendingTransactionTarget = null },
            onSave = { amount, dateMillis, note ->
                pendingTransactionTarget = null
                viewModel.addTransaction(
                    customerId = customer.id,
                    type = txType,
                    amount = amount,
                    dateMillis = dateMillis,
                    note = note
                ) {
                    showMessage(
                        if (txType == TransactionType.CREDIT) R.string.msg_credit_added
                        else R.string.msg_payment_added
                    )
                }
            }
        )
    }

    // Confirm Delete Customer Dialog
    deletingCustomer?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_customer_title),
            message = stringResource(R.string.confirm_delete_customer_message, target.name),
            confirmText = stringResource(R.string.action_delete),
            isDestructive = true,
            onDismiss = { deletingCustomer = null },
            onConfirm = {
                deletingCustomer = null
                viewModel.deleteCustomer(target.id) {
                    if (expandedSelectedCustomerId == target.id) {
                        expandedSelectedCustomerId = null
                    }
                    if (currentRoute.startsWith("customer_detail")) {
                        navController.popBackStack()
                    }
                    showMessage(R.string.msg_customer_deleted)
                }
            }
        )
    }

    // Confirm Delete Transaction Dialog
    deletingTransaction?.let { tx ->
        val typeText = stringResource(
            if (tx.transactionType == TransactionType.CREDIT) R.string.detail_credit_button
            else R.string.detail_payment_button
        )
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_delete_tx_title),
            message = stringResource(
                R.string.confirm_delete_tx_message,
                typeText,
                BanglaFormatters.formatTaka(tx.amount)
            ),
            confirmText = stringResource(R.string.action_delete),
            isDestructive = true,
            onDismiss = { deletingTransaction = null },
            onConfirm = {
                deletingTransaction = null
                viewModel.deleteTransaction(tx.id) {
                    showMessage(R.string.msg_tx_deleted)
                }
            }
        )
    }

    // Confirm Restore Backup Dialog
    pendingRestorePayload?.let { payload ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_restore_title),
            message = stringResource(
                R.string.confirm_restore_message,
                BanglaFormatters.formatBanglaInt(payload.customers.size),
                BanglaFormatters.formatBanglaInt(payload.transactions.size)
            ),
            confirmText = stringResource(R.string.action_confirm),
            isDestructive = false,
            onDismiss = { pendingRestorePayload = null },
            onConfirm = {
                pendingRestorePayload = null
                viewModel.restoreBackup(payload) {
                    expandedSelectedCustomerId = null
                    showMessage(R.string.msg_restore_success)
                }
            }
        )
    }
}

private fun launchWhatsAppIntent(
    context: Context,
    normalizedPhone: String,
    message: String
): Boolean {
    val encodedMessage = Uri.encode(message)
    val uriString = if (normalizedPhone.isNotBlank()) {
        "https://wa.me/$normalizedPhone?text=$encodedMessage"
    } else {
        "https://wa.me/?text=$encodedMessage"
    }
    val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
    return try {
        context.startActivity(waIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val fallbackShare = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            context.startActivity(Intent.createChooser(fallbackShare, message))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

private fun launchSmsIntent(
    context: Context,
    phoneNumber: String,
    message: String
): Boolean {
    val smsUri = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
    val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
        putExtra("sms_body", message)
    }
    return try {
        context.startActivity(smsIntent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
