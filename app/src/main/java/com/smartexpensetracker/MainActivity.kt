@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.smartexpensetracker

import android.Manifest
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.widget.RemoteViews
import android.database.Cursor
import android.provider.Telephony
import android.os.Bundle
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import androidx.core.content.edit
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Navy = Color(0xFFFFF8F0) // Very light pale-orange app background
private val Panel = Color(0xFFFFFFFF) // Clean white cards
private val Purple = Color(0xFFE85D32) // Warm orange accent
private val Green = Color(0xFF159B68) // Accessible income green
private val Coral = Color(0xFFE45555) // Accessible expense red
private val Muted = Color(0xFF777B8A)
private val Ink = Color(0xFF202235) // Primary text

// Body/UI font used by existing composables. Keep this system-font fallback so
// the project does not require separate Poppins font resources to compile.
private val Poppins = FontFamily.SansSerif


// Cormorant Garamond typography used throughout Pennywise.
// Add these lowercase-named font files to app/src/main/res/font/:
// cormorant_regular.ttf, cormorant_medium.ttf, cormorant_semibold.ttf
// The app remains fully offline; fonts are bundled in the APK.
private val LuxurySerif = FontFamily(
    Font(R.font.cormorant_regular, FontWeight.Normal),
    Font(R.font.cormorant_medium, FontWeight.Medium),
    Font(R.font.cormorant_semibold, FontWeight.SemiBold)
)

// Premium serif typography used consistently across every Pennywise screen and component.
private object PennywiseTypography {
    val pageTitle = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 30.sp,
        fontWeight = FontWeight.Medium, lineHeight = 36.sp
    )
    val sectionTitle = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 21.sp,
        fontWeight = FontWeight.Medium, lineHeight = 27.sp
    )
    val merchantName = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold, lineHeight = 20.sp
    )
    val secondary = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 12.sp,
        fontWeight = FontWeight.Normal, lineHeight = 16.sp
    )
    val amount = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 17.sp,
        fontWeight = FontWeight.Medium, lineHeight = 22.sp
    )
    val category = androidx.compose.ui.text.TextStyle(
        fontFamily = LuxurySerif, fontSize = 13.sp,
        fontWeight = FontWeight.Normal, lineHeight = 17.sp
    )
}


private val categories = listOf(
    "Food & Dining", "Shopping", "Transportation", "Bills & Utilities",
    "Entertainment", "Healthcare", "Education", "Groceries", "Rent",
    "Travel", "Investments", "Transfers", "Cash Withdrawal", "Income", "Other"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = ExpenseDatabase.get(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Purple,
                    onPrimary = Color.White,
                    secondary = Green,
                    background = Navy,
                    onBackground = Ink,
                    surface = Panel,
                    onSurface = Ink,
                    surfaceVariant = Color.White,
                    onSurfaceVariant = Muted,
                    error = Coral
                ),
                typography = Typography(
                    displayLarge = Typography().displayLarge.copy(fontFamily = LuxurySerif),
                    displayMedium = Typography().displayMedium.copy(fontFamily = LuxurySerif),
                    displaySmall = Typography().displaySmall.copy(fontFamily = LuxurySerif),
                    headlineLarge = Typography().headlineLarge.copy(fontFamily = LuxurySerif),
                    headlineMedium = Typography().headlineMedium.copy(fontFamily = LuxurySerif),
                    headlineSmall = Typography().headlineSmall.copy(fontFamily = LuxurySerif),
                    titleLarge = Typography().titleLarge.copy(fontFamily = LuxurySerif),
                    titleMedium = Typography().titleMedium.copy(fontFamily = LuxurySerif),
                    titleSmall = Typography().titleSmall.copy(fontFamily = LuxurySerif),
                    bodyLarge = Typography().bodyLarge.copy(fontFamily = LuxurySerif),
                    bodyMedium = Typography().bodyMedium.copy(fontFamily = LuxurySerif),
                    bodySmall = Typography().bodySmall.copy(fontFamily = LuxurySerif),
                    labelLarge = Typography().labelLarge.copy(fontFamily = LuxurySerif),
                    labelMedium = Typography().labelMedium.copy(fontFamily = LuxurySerif),
                    labelSmall = Typography().labelSmall.copy(fontFamily = LuxurySerif)
                )
            ) {
                TrackerApp(database, this)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerApp(db: ExpenseDatabase, activity: ComponentActivity) {
    val dao = db.expenseDao()
    val budgetDao = db.budgetDao()
    val recurringDao = db.recurringDao()
    val transactions by dao.observeExpenses().collectAsState(initial = emptyList())
    val budgets by budgetDao.observeBudgets().collectAsState(initial = emptyList())
    val recurring by recurringDao.observeRecurring().collectAsState(initial = emptyList())
    val income = transactions.filter { it.transactionType == "INCOME" }.sumOf { it.amount }
    val expensesTotal = transactions.filter { it.transactionType == "EXPENSE" }.sumOf { it.amount }
    val scope = rememberCoroutineScope()

    var page by remember { mutableStateOf("Home") }
    var showEditor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Other") }
    var transactionType by remember { mutableStateOf("EXPENSE") }
    var rememberMerchantRule by remember { mutableStateOf(false) }
    var applyCategoryToAll by remember { mutableStateOf(false) }
    var originalMerchantForRule by remember { mutableStateOf("") }
    var originalCategoryForRule by remember { mutableStateOf("Other") }
    var originalBankForRule by remember { mutableStateOf("") }
    var originalAccountForRule by remember { mutableStateOf("") }
    var originalSenderForRule by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var budgetAmount by remember { mutableStateOf("") }
    var budgetCategory by remember { mutableStateOf("Overall") }
    var recurringTitle by remember { mutableStateOf("") }
    var recurringAmount by remember { mutableStateOf("") }
    var detectedSms by remember { mutableStateOf<List<ExpenseEntity>>(emptyList()) }
    var showSmsReview by remember { mutableStateOf(false) }
    var smsScanning by remember { mutableStateOf(false) }
    var showScanDaysDialog by remember { mutableStateOf(false) }
    var selectedScanDays by remember { mutableIntStateOf(7) }
    var smsEnabled by remember {
        mutableStateOf(activity.getSharedPreferences("settings", 0).getBoolean("sms_tracking", false))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(activity, "Notifications are disabled. You can enable them in Android Settings.", Toast.LENGTH_LONG).show()
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.RECEIVE_SMS] == true &&
                results[Manifest.permission.READ_SMS] == true
        smsEnabled = granted
        activity.getSharedPreferences("settings", 0).edit {
            putBoolean("sms_tracking", granted)
        }
        Toast.makeText(activity, if (granted) "SMS tracking enabled" else "SMS permissions denied", Toast.LENGTH_LONG).show()
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun openAdd() {
        editingId = null
        amountText = ""
        merchantText = ""
        category = "Other"
        transactionType = "EXPENSE"
        rememberMerchantRule = false
        applyCategoryToAll = false
        originalMerchantForRule = ""
        originalCategoryForRule = "Other"
        originalBankForRule = ""
        originalAccountForRule = ""
        originalSenderForRule = ""
        showEditor = true
    }

    fun startSmsScan(days: Int) {
        scope.launch {
            smsScanning = true
            try {
                val existingHashes = transactions.mapNotNull {
                    it.smsHash.takeIf(String::isNotBlank)
                }.toSet()

                detectedSms = scanRecentSms(
                    activity = activity,
                    existingHashes = existingHashes,
                    lookbackDays = days,
                    reprocessExisting = false
                )
                showSmsReview = true

                if (detectedSms.isEmpty()) {
                    Toast.makeText(
                        activity,
                        "No new eligible debit or credit SMS found in the last $days days",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (_: SecurityException) {
                Toast.makeText(activity, "SMS permission is required", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(activity, "SMS scan failed: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            } finally {
                smsScanning = false
            }
        }
    }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .background(Color(0xFFFFF1E6), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFF1DCCB), RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Home", "Transactions", "Analytics", "Budgets").forEach { destination ->
                        val icon = when (destination) {
                            "Home"         -> Icons.Default.Home
                            "Transactions" -> Icons.AutoMirrored.Filled.ReceiptLong
                            "Analytics"    -> Icons.Default.BarChart
                            else           -> Icons.Default.AccountBalanceWallet
                        }
                        val selected = page == destination
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 7.dp, horizontal = 5.dp)
                                .background(
                                    color = if (selected) Color(0xFFE85D32) else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { page = destination },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = destination,
                                tint = if (selected) Color.White else Color(0xFF806F63),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(scaffoldPadding).padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            when (page) {
                "Home" -> DashboardPage(
                    transactions, income, expensesTotal, budgets,
                    onNavigate = { page = it },
                    onRefreshSms = {
                        if (!smsEnabled) {
                            Toast.makeText(activity, "Enable SMS permission first", Toast.LENGTH_LONG).show()
                        } else {
                            showScanDaysDialog = true
                        }
                    },
                    onEdit = { item ->
                        editingId = item.id
                        amountText = item.amount.toString()
                        merchantText = item.merchant
                        category = item.category
                        transactionType = item.transactionType
                        originalMerchantForRule = item.merchant
                        originalCategoryForRule = item.category
                        originalBankForRule = item.bankName
                        originalAccountForRule = item.accountReference
                        originalSenderForRule = item.smsSender
                        rememberMerchantRule = item.smsHash.isNotBlank() && !item.manuallyAdded
                        applyCategoryToAll = false
                        showEditor = true
                    }
                )
                "Transactions" -> TransactionsPage(
                    transactions, search, context = activity, onSearch = { search = it },
                    onDelete = { id -> scope.launch { dao.delete(id) } },
                    onDeleteAll = {
                        scope.launch {
                            dao.deleteAll()
                            search = ""
                            Toast.makeText(activity, "All transactions deleted", Toast.LENGTH_LONG).show()
                        }
                    },
                    onEdit = { item ->
                        editingId = item.id
                        amountText = item.amount.toString()
                        merchantText = item.merchant
                        category = item.category
                        transactionType = item.transactionType
                        originalMerchantForRule = item.merchant
                        originalCategoryForRule = item.category
                        originalBankForRule = item.bankName
                        originalAccountForRule = item.accountReference
                        originalSenderForRule = item.smsSender
                        rememberMerchantRule = item.smsHash.isNotBlank() && !item.manuallyAdded
                        applyCategoryToAll = false
                        showEditor = true
                    }
                )
                "Analytics" -> AnalyticsPage(transactions, income, expensesTotal)
                "Budgets" -> BudgetsPage(
                    budgets, transactions, budgetAmount, { budgetAmount = it },
                    budgetCategory, { budgetCategory = it },
                    onSave = {
                        val value = budgetAmount.toDoubleOrNull()
                        if (value != null && value > 0) scope.launch {
                            val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                            budgetDao.insert(BudgetEntity(category = budgetCategory, amount = value, monthKey = month))
                            budgetAmount = ""
                        }
                    },
                    onDelete = { id -> scope.launch { budgetDao.delete(id) } }
                )
                "Categories" -> CategoriesPage(transactions)
                "Merchants" -> MerchantsPage(transactions)
                "Recurring" -> RecurringPage(
                    recurring, recurringTitle, { recurringTitle = it },
                    recurringAmount, { recurringAmount = it },
                    onSave = {
                        val value = recurringAmount.toDoubleOrNull()
                        if (value != null && value > 0 && recurringTitle.isNotBlank()) scope.launch {
                            recurringDao.insert(
                                RecurringEntity(
                                    title = recurringTitle.trim(),
                                    amount = value,
                                    category = SmsParser.classify(recurringTitle, ""),
                                    frequency = "Monthly"
                                )
                            )
                            recurringTitle = ""
                            recurringAmount = ""
                        }
                    },
                    onDelete = { id -> scope.launch { recurringDao.delete(id) } }
                )
                "SMS Import" -> SmsPage(
                    enabled = smsEnabled,
                    onScan = {
                        if (!smsEnabled) {
                            Toast.makeText(activity, "Enable SMS permission first", Toast.LENGTH_LONG).show()
                        } else {
                            showScanDaysDialog = true
                        }
                    },
                    onToggle = {
                        if (!smsEnabled) {
                            smsPermissionLauncher.launch(
                                arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                            )
                        } else {
                            smsEnabled = false
                            activity.getSharedPreferences("settings", 0).edit {
                                putBoolean("sms_tracking", false)
                            }
                        }
                    })
                "Settings" -> SettingsPage(
                    smsEnabled,
                    onSms = { page = "SMS Import" },
                    onCsv = { exportCsv(activity, transactions) }
                )
                else -> DashboardPage(
                    transactions, income, expensesTotal, budgets,
                    onNavigate = { page = it },
                    onRefreshSms = {},
                    onEdit = { item ->
                        editingId = item.id
                        amountText = item.amount.toString()
                        merchantText = item.merchant
                        category = item.category
                        transactionType = item.transactionType
                        originalMerchantForRule = item.merchant
                        originalCategoryForRule = item.category
                        originalBankForRule = item.bankName
                        originalAccountForRule = item.accountReference
                        originalSenderForRule = item.smsSender
                        rememberMerchantRule = item.smsHash.isNotBlank() && !item.manuallyAdded
                        applyCategoryToAll = false
                        showEditor = true
                    }
                )
            }
        }
    }

    if (showScanDaysDialog) {
        AlertDialog(
            onDismissRequest = { showScanDaysDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFFFFF8F0),
            title = { Text("Scan SMS history") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose how many previous days to recheck in your SMS inbox.")
                    listOf(1, 3, 7, 15, 30, 90).forEach { days ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedScanDays == days,
                                onClick = { selectedScanDays = days }
                            )
                            Text(
                                text = "Last $days ${if (days == 1) "day" else "days"}",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val days = selectedScanDays
                    showScanDaysDialog = false
                    startSmsScan(days)
                }) { Text("Scan") }
            },
            dismissButton = {
                TextButton(onClick = { showScanDaysDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSmsReview) {
        AlertDialog(
            onDismissRequest = { showSmsReview = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFFFFF8F0),
            title = { Text("Review detected transactions (${detectedSms.size})") },
            text = {
                if (detectedSms.isEmpty()) {
                    Text("No new eligible debit or credit transactions were found in the selected period.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        items(detectedSms, key = { it.smsHash }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.merchant, color = Ink, fontWeight = FontWeight.SemiBold)
                                    Text("${item.category} · ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(item.transactionDate))}", color = Muted, fontSize = 12.sp)
                                }
                                Text((if (item.transactionType == "INCOME") "+₹" else "−₹") + money(item.amount), color = if (item.transactionType == "INCOME") Green else Coral, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = Muted.copy(alpha = 0.2f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = detectedSms.isNotEmpty(), onClick = {
                    scope.launch {
                        var saved = 0
                        detectedSms.forEach { item ->
                            val result = dao.insert(item)
                            if (result != -1L) saved++
                        }
                        detectedSms = emptyList()
                        showSmsReview = false
                        Toast.makeText(activity, "$saved transactions added", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Add All") }
            },
            dismissButton = {
                TextButton(onClick = { showSmsReview = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color(0xFFFFF8F0),
            titleContentColor = Color(0xFF0B1F3A),
            textContentColor = Color(0xFF202235),
            title = {
                Text(
                    text = if (editingId == null) "Add transaction" else "Edit transaction",
                    fontFamily = LuxurySerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF0B1F3A)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            disabledContainerColor = Color.White,
                            focusedBorderColor = Color(0xFFE85D32),
                            unfocusedBorderColor = Color(0xFFF0CDB4),
                            focusedLabelColor = Color(0xFFE85D32),
                            unfocusedLabelColor = Color(0xFF7A8495),
                            focusedTextColor = Color(0xFF182338),
                            unfocusedTextColor = Color(0xFF182338),
                            cursorColor = Color(0xFFE85D32)
                        )
                    )
                    OutlinedTextField(
                        value = merchantText,
                        onValueChange = { merchantText = it },
                        label = { Text("Merchant / receiver") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            disabledContainerColor = Color.White,
                            focusedBorderColor = Color(0xFFE85D32),
                            unfocusedBorderColor = Color(0xFFF0CDB4),
                            focusedLabelColor = Color(0xFFE85D32),
                            unfocusedLabelColor = Color(0xFF7A8495),
                            focusedTextColor = Color(0xFF182338),
                            unfocusedTextColor = Color(0xFF182338),
                            cursorColor = Color(0xFFE85D32)
                        )
                    )
                    if (editingId != null && originalSenderForRule.isNotBlank() && originalMerchantForRule.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF2E8)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Checkbox(
                                checked = rememberMerchantRule,
                                onCheckedChange = { rememberMerchantRule = it }
                            )
                            Text("Remember merchant for matching SMS", color = Ink, fontFamily = LuxurySerif, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = transactionType == "EXPENSE",
                            onClick = { transactionType = "EXPENSE" },
                            label = {
                                Text(
                                    "Expense",
                                    fontFamily = LuxurySerif,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (transactionType == "EXPENSE") Color.White else Color(0xFF0B1F3A)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE85D32),
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF0B1F3A)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = transactionType == "EXPENSE",
                                borderColor = Color(0xFFF0CDB4),
                                selectedBorderColor = Color(0xFFE85D32)
                            )
                        )
                        FilterChip(
                            selected = transactionType == "INCOME",
                            onClick = { transactionType = "INCOME" },
                            label = {
                                Text(
                                    "Income",
                                    fontFamily = LuxurySerif,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (transactionType == "INCOME") Color.White else Color(0xFF0B1F3A)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFE85D32),
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF0B1F3A)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = transactionType == "INCOME",
                                borderColor = Color(0xFFF0CDB4),
                                selectedBorderColor = Color(0xFFE85D32)
                            )
                        )
                    }
                    var expanded by remember { mutableStateOf(false) }
                    var categoryInput by remember { mutableStateOf(category) }
                    val categoryFocusRequester = remember { FocusRequester() }
                    val categoryKeyboardController = LocalSoftwareKeyboardController.current
                    val paleViolet = Color(0xFFFFF1E6)
                    val selectedViolet = Color(0xFFFFE5D2)
                    val violetAccent = Color(0xFFE85D32)

                    // The category input itself is searchable; no separate search bar is shown.
                    LaunchedEffect(showEditor, editingId) {
                        categoryInput = category
                    }

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        // The field and its trailing X share the menu anchor. Never toggle
                        // the menu closed from an anchor click; only outside dismissal closes it.
                        onExpandedChange = {
                            expanded = true
                        }
                    ) {
                        OutlinedTextField(
                            value = categoryInput,
                            onValueChange = { typed ->
                                categoryInput = typed
                                expanded = true
                            },
                            label = {
                                Text(
                                    "Category",
                                    fontFamily = LuxurySerif,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(
                                    type = MenuAnchorType.PrimaryEditable,
                                    enabled = true
                                )
                                .focusRequester(categoryFocusRequester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) expanded = true
                                },
                            shape = RoundedCornerShape(10.dp),
                            trailingIcon = {
                                if (expanded) {
                                    // Show a clear button while the category dropdown is open.
                                    IconButton(
                                        onClick = {
                                            categoryInput = ""
                                            category = ""
                                            // Keep the dropdown open; blank query displays all categories.
                                            expanded = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear category",
                                            tint = Muted
                                        )
                                    }
                                } else {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = false)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                disabledContainerColor = Color.White,
                                focusedBorderColor = violetAccent,
                                unfocusedBorderColor = Color(0xFFD8D1EA),
                                focusedLabelColor = violetAccent,
                                unfocusedLabelColor = Muted,
                                focusedTextColor = Ink,
                                unfocusedTextColor = Ink,
                                cursorColor = violetAccent
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = LuxurySerif,
                                fontSize = 13.sp,
                                color = Ink
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = androidx.compose.ui.text.input.ImeAction.Search
                            )
                        )

                        // Empty search text means show every available category.
                        val filteredCategories = if (categoryInput.isBlank()) {
                            categories
                        } else {
                            categories.filter {
                                it.contains(categoryInput.trim(), ignoreCase = true)
                            }
                        }

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier
                                .exposedDropdownSize(matchTextFieldWidth = true)
                                .clip(RoundedCornerShape(12.dp))
                                .background(paleViolet)
                                .heightIn(max = 300.dp)
                                .padding(5.dp)
                        ) {
                            filteredCategories.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (category.equals(option, ignoreCase = true))
                                                selectedViolet else Color.Transparent
                                        )
                                        .clickable {
                                            category = option
                                            categoryInput = option
                                            expanded = false
                                            categoryKeyboardController?.hide()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = option,
                                        fontFamily = LuxurySerif,
                                        fontWeight = if (category.equals(option, ignoreCase = true))
                                            FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = Ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (category.equals(option, ignoreCase = true)) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = violetAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            val typedCategory = categoryInput.trim()
                            if (typedCategory.isNotEmpty() &&
                                categories.none { it.equals(typedCategory, ignoreCase = true) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(0xFFFFE9D8))
                                        .clickable {
                                            category = typedCategory
                                            categoryInput = typedCategory
                                            expanded = false
                                            categoryKeyboardController?.hide()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add category",
                                        tint = violetAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = "Add '$typedCategory'",
                                        fontFamily = LuxurySerif,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = violetAccent
                                    )
                                }
                            }
                        }
                    }
                    if (editingId != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF2E8)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Checkbox(
                                checked = applyCategoryToAll,
                                onCheckedChange = { applyCategoryToAll = it }
                            )
                            Text(
                                "Apply category only to this receiver",
                                color = Ink,
                                fontFamily = LuxurySerif,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsedAmount = amountText.toDoubleOrNull()
                    if (parsedAmount != null && parsedAmount > 0 && merchantText.isNotBlank()) {
                        scope.launch {
                            if (editingId == null) {
                                dao.insert(
                                    ExpenseEntity(
                                        amount = parsedAmount,
                                        merchant = merchantText.trim(),
                                        receiver = merchantText.trim(),
                                        category = category,
                                        transactionType = transactionType,
                                        manuallyAdded = true
                                    )
                                )
                            } else {
                                val old = dao.getById(editingId!!)
                                if (old != null) {
                                    dao.update(
                                        old.copy(
                                            amount = parsedAmount,
                                            merchant = merchantText.trim(),
                                            receiver = merchantText.trim(),
                                            category = category,
                                            transactionType = transactionType
                                        )
                                    )
                                }
                            }
                            if (applyCategoryToAll && editingId != null) {
                                // Apply the selected category only to transactions from this same receiver/merchant.
                                val editedTransaction = dao.getById(editingId!!)
                                val targetReceiver = (editedTransaction?.receiver?.takeIf { it.isNotBlank() }
                                    ?: editedTransaction?.merchant.orEmpty()).trim()

                                if (targetReceiver.isNotBlank()) {
                                    transactions.forEach { transaction ->
                                        val transactionReceiver = (transaction.receiver.takeIf { it.isNotBlank() }
                                            ?: transaction.merchant).trim()
                                        if (transactionReceiver.equals(targetReceiver, ignoreCase = true) &&
                                            transaction.category != category
                                        ) {
                                            dao.update(transaction.copy(category = category))
                                        }
                                    }
                                }
                            }
                            if (rememberMerchantRule && originalMerchantForRule.isNotBlank()) {
                                saveMerchantLearningRule(
                                    activity = activity,
                                    bankName = originalBankForRule,
                                    accountReference = originalAccountForRule,
                                    smsSender = originalSenderForRule,
                                    originalDescriptor = originalMerchantForRule,
                                    learnedMerchant = merchantText.trim(),
                                    learnedCategory = category
                                )
                                Toast.makeText(activity, "Merchant learning rule saved", Toast.LENGTH_SHORT).show()
                            }
                            showEditor = false
                            editingId = null
                        }
                    } else {
                        Toast.makeText(activity, "Enter a valid amount and merchant", Toast.LENGTH_SHORT).show()
                    }
                }, shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                    Text("Save", fontFamily = LuxurySerif, fontWeight = FontWeight.SemiBold, color = Color(0xFFE85D32))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditor = false },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Cancel", fontFamily = LuxurySerif, fontWeight = FontWeight.Medium, color = Color(0xFF806F63))
                }
            }
        )
    }
}

@Composable
private fun DashboardPage(
    items: List<ExpenseEntity>,
    income: Double,
    total: Double,
    budgets: List<BudgetEntity>,
    onNavigate: (String) -> Unit,
    onRefreshSms: () -> Unit,
    onEdit: (ExpenseEntity) -> Unit
) {
    // Dashboard spending is scoped to the current calendar month.
    val monthStart = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.DAY_OF_MONTH, 1)
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val monthStartMillis = monthStart.timeInMillis
    val nextMonthStartMillis = (monthStart.clone() as java.util.Calendar).apply {
        add(java.util.Calendar.MONTH, 1)
    }.timeInMillis
    val monthTransactions = items.filter {
        it.transactionDate >= monthStartMillis && it.transactionDate < nextMonthStartMillis
    }
    val monthIncome = monthTransactions
        .filter { it.transactionType.equals("INCOME", ignoreCase = true) }
        .sumOf { it.amount }
    val monthSpent = monthTransactions
        .filter { it.transactionType.equals("EXPENSE", ignoreCase = true) }
        .sumOf { it.amount }
    val monthNetFlow = monthIncome - monthSpent
    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Good day 👋", color = Muted, fontFamily = LuxurySerif, fontSize = 13.sp)
                    Text(
                        "Your finances",
                        color = Ink,
                        fontFamily = LuxurySerif,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(
                    onClick = onRefreshSms,
                    enabled = true,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0xFFEDE7FF), RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh SMS transactions",
                        tint = Purple
                    )
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        "TOTAL SPENT THIS MONTH",
                        color = Muted,
                        fontFamily = LuxurySerif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        "₹${money(monthSpent)}",
                        color = Coral,
                        fontFamily = LuxurySerif,
                        fontSize = 38.sp,
                        lineHeight = 44.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(monthLabel, color = Muted, fontFamily = LuxurySerif, fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SummaryMetric("Income", monthIncome, Green)
                        SummaryMetric("Transactions", monthTransactions.size.toDouble(), Ink, isCount = true)
                        SummaryMetric("Net flow", monthNetFlow, if (monthNetFlow >= 0) Green else Coral)
                    }
                }
            }
        }
        item { SectionTitle("Spending trend") }
        item { TrendBars(monthTransactions) }
        item { SectionTitle("Budget progress") }
        if (budgets.isEmpty()) item { Text("No budgets yet. Open Budgets to create one.", color = Muted) }
        items(budgets.take(4)) { budget ->
            val spent = monthTransactions.filter {
                it.transactionType.equals("EXPENSE", ignoreCase = true) &&
                        (budget.category == "Overall" || it.category == budget.category)
            }.sumOf { it.amount }
            BudgetProgress(budget.category, spent, budget.amount)
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Sms, contentDescription = null, tint = Purple)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Auto-detect expenses from SMS", color = Ink, fontWeight = FontWeight.Bold)
                            Text(
                                "Scan bank and UPI messages from a selected date range",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Button(onClick = { onNavigate("SMS Import") }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Scan SMS & Detect Expenses")
                    }
                }
            }
        }
        item { SectionTitle("Recent transactions") }
        items(items.sortedByDescending { it.transactionDate }.take(5)) { transaction ->
            TransactionRow(transaction, onClick = { onEdit(transaction) })
        }
    }
}


@Composable
private fun SummaryMetric(
    label: String,
    value: Double,
    color: Color,
    isCount: Boolean = false
) {
    Column {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(
            if (isCount) value.toInt().toString() else "₹${money(value)}",
            color = color,
            fontFamily = LuxurySerif,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp
        )
    }
}


@Composable
private fun FilteredSpendingDashboard(
    totalSpent: Double,
    totalIncome: Double,
    transactionCount: Int,
    expenseCount: Int,
    isCurrentMonth: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 3.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF171A20),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL SPENT",
                    fontFamily = LuxurySerif,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    color = Color(0xFFD5D5D5)
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF2A2D32)
                ) {
                    Text(
                        text = if (isCurrentMonth) "THIS MONTH" else "FILTERED LIST",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontFamily = LuxurySerif,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        color = Color(0xFFFFB36B)
                    )
                }
            }

            Text(
                text = "₹${money(totalSpent)}",
                fontFamily = LuxurySerif,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )

            Text(
                text = "$expenseCount expense${if (expenseCount == 1) "" else "s"} · $transactionCount transaction${if (transactionCount == 1) "" else "s"} in filtered list",
                fontFamily = LuxurySerif,
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFFB9BDC5)
            )

            Divider(color = Color(0xFF3A3D43), thickness = 0.8.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Income",
                        fontFamily = LuxurySerif,
                        fontSize = 10.sp,
                        color = Color(0xFFB9BDC5)
                    )
                    Text(
                        "+₹${money(totalIncome)}",
                        fontFamily = LuxurySerif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF55D6A0)
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Transactions",
                        fontFamily = LuxurySerif,
                        fontSize = 10.sp,
                        color = Color(0xFFB9BDC5)
                    )
                    Text(
                        transactionCount.toString(),
                        fontFamily = LuxurySerif,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionsPage(
    items: List<ExpenseEntity>,
    search: String,
    context: Context,
    onSearch: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onDeleteAll: () -> Unit,
    onEdit: (ExpenseEntity) -> Unit
) {
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(search.isNotEmpty()) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var quickCategory by remember { mutableStateOf("All") }
    var filterCategory by remember { mutableStateOf("All") }
    var filterType by remember { mutableStateOf("All") }
    var filterFromDate by remember { mutableStateOf<Long?>(null) }
    var filterToDate by remember { mutableStateOf<Long?>(null) }
    var datePickerTarget by remember { mutableStateOf<String?>(null) }

    // Use the same category source as the Add/Edit Transaction dropdown.
    // Also include categories already present on transactions so custom categories
    // entered through that dropdown remain available as quick filters.
    val quickFilters = remember(items) {
        val transactionCategories = items
            .map { it.category.trim() }
            .filter { it.isNotEmpty() }
        (listOf("All") + categories + transactionCategories)
            .distinctBy { it.lowercase(Locale.getDefault()) }
    }

    val filtered: List<ExpenseEntity> = items
        .filter { txn ->
            val query = search.trim()
            query.isEmpty() ||
                    txn.merchant.contains(query, ignoreCase = true) ||
                    txn.receiver.contains(query, ignoreCase = true) ||
                    txn.category.contains(query, ignoreCase = true) ||
                    txn.bankName.contains(query, ignoreCase = true) ||
                    txn.transactionType.contains(query, ignoreCase = true) ||
                    txn.paymentMethod.contains(query, ignoreCase = true) ||
                    money(txn.amount).contains(query, ignoreCase = true)
        }
        .filter { txn ->
            quickCategory == "All" || txn.category.equals(quickCategory, ignoreCase = true)
        }
        .filter { txn -> filterCategory == "All" || txn.category.equals(filterCategory, true) }
        .filter { txn -> filterType == "All" || txn.transactionType.equals(filterType, true) }
        .filter { txn ->
            val from = filterFromDate
            val to = filterToDate
            (from == null || txn.transactionDate >= from) &&
                    (to == null || txn.transactionDate < to + 86_400_000L)
        }
        .sortedByDescending { it.transactionDate }

    // With the default "All" view and no other filters, show the current
    // calendar month's totals. As soon as the user applies any filter, calculate
    // the dashboard from the exact filtered transaction list instead.
    val isDefaultAllView = quickCategory == "All" &&
            filterCategory == "All" &&
            filterType == "All" &&
            search.isBlank() &&
            filterFromDate == null &&
            filterToDate == null

    val monthStartMillis = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val nextMonthStartMillis = remember(monthStartMillis) {
        java.util.Calendar.getInstance().apply {
            timeInMillis = monthStartMillis
            add(java.util.Calendar.MONTH, 1)
        }.timeInMillis
    }
    val currentMonthTransactions = items.filter { txn ->
        txn.transactionDate >= monthStartMillis && txn.transactionDate < nextMonthStartMillis
    }
    val dashboardTransactions = if (isDefaultAllView) currentMonthTransactions else filtered

    val filteredExpenseTotal = dashboardTransactions
        .filter { it.transactionType.equals("EXPENSE", ignoreCase = true) }
        .sumOf { it.amount }
    val filteredIncomeTotal = dashboardTransactions
        .filter { it.transactionType.equals("INCOME", ignoreCase = true) }
        .sumOf { it.amount }
    val filteredExpenseCount = dashboardTransactions.count {
        it.transactionType.equals("EXPENSE", ignoreCase = true)
    }
    val filteredTransactionCount = dashboardTransactions.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            // Warm pale-orange canvas for the Finora-inspired Transactions screen.
            .background(Navy),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
    ) {
        item(key = "title_row") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (selectionMode) "${selectedIds.size} selected" else "Transactions",
                        fontFamily = LuxurySerif,
                        fontSize = 29.sp,
                        lineHeight = 35.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF171717)
                    )
                    if (!selectionMode) {
                        Text(
                            "Track your money activity",
                            fontFamily = LuxurySerif,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF777777)
                        )
                    }
                }
                if (selectionMode) {
                    TextButton(onClick = {
                        selectionMode = false
                        selectedIds = emptySet()
                    }) { Text("Cancel", fontFamily = LuxurySerif, color = Color(0xFFE94B35)) }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { showSearch = !showSearch; if (!showSearch) onSearch("") },
                            shape = RoundedCornerShape(12.dp), color = Color.White
                        ) {
                            Icon(
                                Icons.Default.Search, contentDescription = "Search transactions",
                                tint = Color(0xFF222222), modifier = Modifier.padding(10.dp).size(19.dp)
                            )
                        }
                        Surface(
                            onClick = { showFilterSheet = true },
                            shape = RoundedCornerShape(12.dp), color = Color.White
                        ) {
                            Icon(
                                Icons.Default.FilterList, contentDescription = "Filter transactions",
                                tint = Color(0xFF222222), modifier = Modifier.padding(10.dp).size(19.dp)
                            )
                        }
                        Box {
                            Surface(
                                onClick = { showMoreMenu = true },
                                shape = RoundedCornerShape(12.dp), color = Color.White
                            ) {
                                Icon(
                                    Icons.Default.MoreVert, contentDescription = "More actions",
                                    tint = Color(0xFF555555), modifier = Modifier.padding(10.dp).size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                modifier = Modifier
                                    .background(Color(0xFFFFF8F0), RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFFF0DCCB), RoundedCornerShape(12.dp))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Test notification", fontFamily = LuxurySerif, fontSize = 14.sp) },
                                    leadingIcon = { Icon(Icons.Default.NotificationsActive, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val now = System.currentTimeMillis()
                                        val testItem = ExpenseEntity(
                                            amount = 2700.0, merchant = "Test Salary", receiver = "Salary credit",
                                            category = "Income", transactionType = "INCOME", paymentMethod = "NEFT",
                                            bankName = "TEST BANK", transactionDate = now,
                                            smsHash = "test_notification_$now", notes = "Test notification", manuallyAdded = true
                                        )
                                        showTransactionNotification(context, testItem)
                                    }
                                )
                                DropdownMenuItem(
                                    enabled = items.isNotEmpty(),
                                    text = { Text("Delete all transactions", fontFamily = LuxurySerif, fontSize = 14.sp, color = Color(0xFFD94848)) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFD94848)) },
                                    onClick = { showMoreMenu = false; showDeleteAllDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Select transactions", fontFamily = LuxurySerif, fontSize = 14.sp) },
                                    leadingIcon = { Icon(Icons.Default.CheckCircleOutline, contentDescription = null) },
                                    onClick = { showMoreMenu = false; selectionMode = true }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!selectionMode) {
            item(key = "filtered_spending_dashboard") {
                FilteredSpendingDashboard(
                    totalSpent = filteredExpenseTotal,
                    totalIncome = filteredIncomeTotal,
                    transactionCount = filteredTransactionCount,
                    expenseCount = filteredExpenseCount,
                    isCurrentMonth = isDefaultAllView
                )
            }
        }

        item(key = "quick_filters") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 13.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickFilters.forEach { filter ->
                    val selected = quickCategory == filter
                    Surface(
                        onClick = { quickCategory = filter },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) Color(0xFFE94B35) else Color.White
                    ) {
                        Text(
                            filter,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                            fontFamily = LuxurySerif,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else Color(0xFF353535),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showSearch || search.isNotEmpty()) {
            item(key = "search_row") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        .height(43.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color.White).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF777777), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (search.isEmpty()) Text("Search transactions", color = Color(0xFF929292), fontFamily = LuxurySerif, fontSize = 13.sp)
                        BasicTextField(
                            value = search, onValueChange = onSearch, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color(0xFF202020), fontFamily = LuxurySerif, fontSize = 13.sp, fontWeight = FontWeight.Normal
                            ), modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { onSearch("") }, modifier = Modifier.size(25.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Color(0xFF777777), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        if (selectionMode) {
            item(key = "bulk_row") {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = {
                        selectedIds = if (selectedIds.size == filtered.size) emptySet() else filtered.map { it.id }.toSet()
                    }) { Text(if (selectedIds.size == filtered.size) "Deselect all" else "Select all", fontFamily = LuxurySerif) }
                    TextButton(enabled = selectedIds.isNotEmpty(), onClick = { showBulkDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFD94848))
                        Text("Delete selected", fontFamily = LuxurySerif, color = Color(0xFFD94848))
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty_state") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 55.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = Color(0xFFB0ADA5), modifier = Modifier.size(38.dp))
                    Text("No transactions found", color = Color(0xFF333333), fontFamily = LuxurySerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Try changing your search or filters", color = Color(0xFF888888), fontFamily = LuxurySerif, fontSize = 12.sp)
                }
            }
        } else {
            val grouped = filtered.groupBy { txn ->
                SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date(txn.transactionDate))
            }
            grouped.forEach { (_, dayItems) ->
                val dayStart = java.util.Calendar.getInstance().apply {
                    timeInMillis = dayItems.first().transactionDate
                    set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                }
                val today = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
                }
                val yesterday = (today.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }
                val dateTitle = when (dayStart.timeInMillis) {
                    today.timeInMillis -> "Today"
                    yesterday.timeInMillis -> "Yesterday"
                    else -> SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(dayItems.first().transactionDate))
                }
                val dayNet = dayItems.sumOf { if (it.transactionType == "INCOME") it.amount else -it.amount }
                item(key = "header_$dateTitle") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 11.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(dateTitle, fontFamily = LuxurySerif, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF242424))
                        Spacer(Modifier.weight(1f))
                        Text(
                            (if (dayNet >= 0) "+ " else "− ") + "₹${money(kotlin.math.abs(dayNet))}",
                            fontFamily = LuxurySerif, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                            color = if (dayNet > 0) Color(0xFF14845A) else Color(0xFF777777)
                        )
                    }
                }
                dayItems.forEachIndexed { index, txn ->
                    item(key = "transaction_${txn.id}") {
                        // Each transaction is its own white card, separated from the warm screen background.
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFF1EAE3)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = txn.id in selectedIds,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + txn.id else selectedIds - txn.id
                                        }
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    TransactionRow(
                                        txn,
                                        inGroupedCard = true,
                                        onClick = {
                                            if (selectionMode) {
                                                selectedIds = if (txn.id in selectedIds) selectedIds - txn.id else selectedIds + txn.id
                                            } else onEdit(txn)
                                        },
                                        onLongClick = {
                                            if (!selectionMode) {
                                                selectionMode = true
                                                selectedIds = selectedIds + txn.id
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFFFFF8F0),
            title = { Text("Delete all transactions?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAllDialog = false
                    onDeleteAll()
                    selectionMode = false
                    selectedIds = emptySet()
                }) { Text("Delete all", color = Coral) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBulkDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color(0xFFFFF8F0),
            title = { Text("Delete selected transactions?") },
            text = { Text("Delete ${selectedIds.size} selected transaction(s)?") },
            confirmButton = {
                TextButton(onClick = {
                    selectedIds.toList().forEach(onDelete)
                    selectedIds = emptySet()
                    selectionMode = false
                    showBulkDeleteDialog = false
                }) { Text("Delete", color = Coral) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFilterSheet) {
        // Render Filter Transactions as a centered standard dialog (not a bottom sheet).
        // Dialog stays compact and does not expand when the user swipes.
        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        val filterPopupHeight = (screenHeightDp * 0.70f).coerceAtMost(620.dp)
        Dialog(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .height(filterPopupHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF8F0))
                    .padding(top = 16.dp)
            ) {
                var categoryMenuExpanded by remember { mutableStateOf(false) }
                var filterCategorySearch by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp)
                ) {
                    // Scrollable filter controls stay within the available sheet height.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Filter transactions",
                            fontFamily = LuxurySerif,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )

                        Text(
                            text = "Transaction type",
                            fontFamily = LuxurySerif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "INCOME", "EXPENSE").forEach { type ->
                                val selected = filterType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = { filterType = type },
                                    label = {
                                        Text(
                                            text = if (type == "All") "All" else type.lowercase().replaceFirstChar { ch -> ch.uppercase() },
                                            fontFamily = LuxurySerif,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFE85D32),
                                        selectedLabelColor = Color.White,
                                        containerColor = Color.White,
                                        labelColor = Ink
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color(0xFFF0CDB4),
                                        selectedBorderColor = Color(0xFFE85D32)
                                    )
                                )
                            }
                        }

                        Text(
                            text = "Date range",
                            fontFamily = LuxurySerif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            listOf("From date" to filterFromDate, "To date" to filterToDate).forEach { (label, selectedDate) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    // Date label stays outside the input field for a cleaner form layout.
                                    Text(
                                        text = label,
                                        fontFamily = LuxurySerif,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Ink
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFF0CDB4), RoundedCornerShape(10.dp))
                                            .clickable {
                                                datePickerTarget = if (label == "From date") "from" else "to"
                                            }
                                            .padding(horizontal = 12.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            selectedDate?.let { formatFilterDate(it) } ?: "Select date",
                                            fontFamily = LuxurySerif,
                                            fontSize = 13.sp,
                                            color = Ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            Icons.Default.CalendarMonth,
                                            contentDescription = "Choose $label",
                                            tint = Color(0xFFE85D32),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Category",
                            fontFamily = LuxurySerif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink
                        )

                        ExposedDropdownMenuBox(
                            expanded = categoryMenuExpanded,
                            onExpandedChange = {
                                categoryMenuExpanded = it
                                if (it) filterCategorySearch = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = if (categoryMenuExpanded) filterCategorySearch else filterCategory,
                                onValueChange = { typed ->
                                    filterCategorySearch = typed
                                    categoryMenuExpanded = true
                                },
                                readOnly = false,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true),
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    disabledContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFFE85D32),
                                    unfocusedBorderColor = Color(0xFFF0CDB4),
                                    focusedTextColor = Ink,
                                    unfocusedTextColor = Ink
                                ),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontFamily = LuxurySerif,
                                    fontSize = 14.sp
                                )
                            )

                            ExposedDropdownMenu(
                                expanded = categoryMenuExpanded,
                                onDismissRequest = { categoryMenuExpanded = false },
                                modifier = Modifier
                                    .heightIn(max = 280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFFF1E6))
                                    .padding(6.dp)
                            ) {
                                val matchingCategories = (listOf("All") + categories).distinct().filter {
                                    it.contains(filterCategorySearch, ignoreCase = true)
                                }
                                matchingCategories.forEach { cat ->
                                    val selected = filterCategory == cat
                                    DropdownMenuItem(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (selected) Color(0xFFFFE2CC)
                                                else Color.Transparent
                                            ),
                                        text = {
                                            Text(
                                                text = cat,
                                                fontFamily = LuxurySerif,
                                                fontSize = 14.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = Ink
                                            )
                                        },
                                        onClick = {
                                            filterCategory = cat
                                            filterCategorySearch = ""
                                            categoryMenuExpanded = false
                                        },
                                        trailingIcon = if (selected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFFE85D32)) }
                                        } else null,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                    } // End of scrollable filter controls

                    // Keep Reset and Apply visible at the bottom of the sheet.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                filterCategory = "All"
                                filterType = "All"
                                filterFromDate = null
                                filterToDate = null
                                quickCategory = "All"
                                showFilterSheet = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Reset", fontFamily = LuxurySerif, color = Color(0xFFE85D32), fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showFilterSheet = false },
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE85D32))
                        ) {
                            Text("Apply", fontFamily = LuxurySerif, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    val filterDateToastContext = androidx.compose.ui.platform.LocalContext.current

    datePickerTarget?.let { target ->
        val initialDate = if (target == "from") filterFromDate else filterToDate
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDate)
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { picked ->
                        // Compare calendar days in UTC (the date picker stores UTC day millis).
                        val todayUtc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.timeInMillis

                        when (target) {
                            "from" -> {
                                when {
                                    picked > todayUtc -> Toast.makeText(
                                        filterDateToastContext,
                                        "From date cannot be in the future",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    filterToDate != null && picked >= filterToDate!! -> Toast.makeText(
                                        filterDateToastContext,
                                        "From date must be earlier than To date",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    else -> {
                                        filterFromDate = picked
                                        datePickerTarget = null
                                    }
                                }
                            }
                            "to" -> {
                                if (filterFromDate != null && picked <= filterFromDate!!) {
                                    Toast.makeText(
                                        filterDateToastContext,
                                        "To date must be later than From date",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    filterToDate = picked
                                    datePickerTarget = null
                                }
                            }
                        }
                    } ?: run { datePickerTarget = null }
                }, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("OK", fontFamily = LuxurySerif, color = Color(0xFFE85D32), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { datePickerTarget = null },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Cancel", fontFamily = LuxurySerif, color = Muted)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = Color(0xFFFFF8F0),
                    selectedDayContainerColor = Color(0xFFE85D32),
                    selectedDayContentColor = Color.White,
                    todayDateBorderColor = Color(0xFFE85D32)
                )
            )
        }
    }
}

private fun formatFilterDate(dateMillis: Long): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }.format(Date(dateMillis))
}

@Composable
private fun TransactionRow(
    item: ExpenseEntity,
    inGroupedCard: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val isIncome = item.transactionType == "INCOME"
    val categoryLower = item.category.lowercase(Locale.getDefault())
    val accent = when {
        isIncome -> Color(0xFF258A55)
        "food" in categoryLower || "dining" in categoryLower -> Color(0xFFE66A3C)
        "transport" in categoryLower || "travel" in categoryLower -> Color(0xFF3979C8)
        "shopping" in categoryLower -> Color(0xFF8063C9)
        "bill" in categoryLower || "utility" in categoryLower -> Color(0xFF398AAB)
        "health" in categoryLower -> Color(0xFFD65C72)
        else -> Color(0xFF6D78A0)
    }
    val icon = when {
        isIncome -> Icons.Default.AccountBalanceWallet
        "food" in categoryLower || "dining" in categoryLower -> Icons.Default.Restaurant
        "transport" in categoryLower || "travel" in categoryLower -> Icons.Default.DirectionsCar
        "shopping" in categoryLower -> Icons.Default.ShoppingBag
        "bill" in categoryLower || "utility" in categoryLower -> Icons.Default.ReceiptLong
        "health" in categoryLower -> Icons.Default.MedicalServices
        else -> Icons.AutoMirrored.Filled.ReceiptLong
    }
    val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(item.transactionDate))
    val merchant = item.receiver.ifBlank { item.merchant.ifBlank { item.bankName.ifBlank { "Transaction" } } }
    val detail = buildString {
        append(timeLabel)
        if (item.category.isNotBlank()) append("  ·  ").append(item.category)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.12f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = item.category, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                merchant,
                fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold, color = Color(0xFF171717),
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                detail,
                fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.Normal, color = Color(0xFF858585),
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Text(
            text = (if (isIncome) "+ " else "− ") + "₹${money(item.amount)}",
            fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            color = if (isIncome) Green else Coral,
            maxLines = 1
        )
    }
}
@Composable
private fun AnalyticsPage(items: List<ExpenseEntity>, income: Double, total: Double) {
    var selectedTab by remember { mutableStateOf("By Categories") }
    var selectedType by remember { mutableStateOf("EXPENSE") }
    var selectedPeriod by remember { mutableStateOf("Current Month") }
    var periodMenu by remember { mutableStateOf(false) }

    val now = remember { System.currentTimeMillis() }
    val calendar = remember(now) { java.util.Calendar.getInstance().apply { timeInMillis = now } }
    val periodStart = remember(selectedPeriod, now) {
        java.util.Calendar.getInstance().apply {
            timeInMillis = now
            when (selectedPeriod) {
                "Current Month" -> { set(java.util.Calendar.DAY_OF_MONTH, 1) }
                "Last Month" -> { add(java.util.Calendar.MONTH, -1); set(java.util.Calendar.DAY_OF_MONTH, 1) }
                "This Week" -> { set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek) }
                "Last 30 Days" -> { add(java.util.Calendar.DAY_OF_YEAR, -30) }
                "All Time" -> { timeInMillis = 0L }
            }
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val filtered = remember(items, periodStart, selectedPeriod, now) {
        items.filter { it.transactionDate >= periodStart && (selectedPeriod != "Last Month" || it.transactionDate < java.util.Calendar.getInstance().apply { timeInMillis = now; set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis) }
            .sortedByDescending { it.transactionDate }
    }
    val visibleItems = filtered.filter { it.transactionType.equals(selectedType, true) }
    val visibleTotal = visibleItems.sumOf { it.amount }
    val categoryTotals = visibleItems.groupBy { it.category.ifBlank { "Other" } }
        .mapValues { (_, rows) -> rows.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }
    val palette = listOf(
        Color(0xFFE85D32), Color(0xFF159B68), Color(0xFF3986C8),
        Color(0xFF8B6CCB), Color(0xFFE0A13A), Color(0xFFCA6680), Color(0xFF5C9C9A)
    )
    val periodIncome = filtered.filter { it.transactionType == "INCOME" }.sumOf { it.amount }
    val periodExpense = filtered.filter { it.transactionType == "EXPENSE" }.sumOf { it.amount }
    val net = periodIncome - periodExpense

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
    ) {
        item {
            Text("Analytics", color = Ink, fontFamily = LuxurySerif, fontSize = 30.sp, fontWeight = FontWeight.Medium)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("By Categories", "Dynamics", "Net Income").forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        modifier = Modifier.weight(1f).height(38.dp).clickable { selectedTab = tab },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) Color(0xFFE85D32) else Color.White
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(tab, color = if (selected) Color.White else Color(0xFF6F625B), fontFamily = Poppins, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Box {
                    Surface(
                        onClick = { periodMenu = true },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(selectedPeriod, color = Ink, fontFamily = Poppins, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ExpandMore, null, tint = Ink, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = periodMenu,
                        onDismissRequest = { periodMenu = false },
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        containerColor = Color.White,
                        tonalElevation = 2.dp
                    ) {
                        listOf("Current Month", "Last Month", "This Week", "Last 30 Days", "All Time").forEach { period ->
                            val isSelected = selectedPeriod == period
                            DropdownMenuItem(
                                modifier = Modifier
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isSelected) Color(0xFFFFF1E6) else Color.Transparent),
                                text = {
                                    Text(
                                        text = period,
                                        fontFamily = Poppins,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFFE85D32) else Ink
                                    )
                                },
                                onClick = {
                                    selectedPeriod = period
                                    periodMenu = false
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("EXPENSE" to "Expenses", "INCOME" to "Income").forEach { (type, label) ->
                        val selected = selectedType == type
                        Surface(
                            modifier = Modifier.clickable { selectedType = type },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) Color(0xFFE85D32) else Color.White
                        ) {
                            Text(label, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp), color = if (selected) Color.White else Color(0xFF6F625B), fontFamily = Poppins, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            "By Categories" -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (selectedType == "EXPENSE") "Total Expenses" else "Total Income", color = Muted, fontFamily = Poppins, fontSize = 12.sp)
                            Text("₹${money(visibleTotal)}", color = Ink, fontFamily = LuxurySerif, fontSize = 34.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(10.dp))
                            if (categoryTotals.isEmpty() || visibleTotal <= 0.0) {
                                Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                                    Text("No ${if (selectedType == "EXPENSE") "expenses" else "income"} in this period", color = Muted, fontFamily = Poppins, fontSize = 12.sp)
                                }
                            } else {
                                PennywiseDonutChart(values = categoryTotals.map { it.second }, colors = categoryTotals.indices.map { palette[it % palette.size] })
                            }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("Category breakdown", color = Ink, fontFamily = LuxurySerif, fontSize = 20.sp, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                            if (categoryTotals.isEmpty()) {
                                Text("Your category details will appear here.", color = Muted, fontFamily = Poppins, fontSize = 12.sp, modifier = Modifier.padding(vertical = 14.dp))
                            }
                            categoryTotals.forEachIndexed { index, (name, amount) ->
                                val percent = if (visibleTotal > 0) amount / visibleTotal * 100.0 else 0.0
                                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(palette[index % palette.size].copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                        Icon(analyticsCategoryIcon(name), null, tint = palette[index % palette.size], modifier = Modifier.size(19.dp))
                                    }
                                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(name, color = Ink, fontFamily = Poppins, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Spacer(Modifier.width(7.dp))
                                            Text("${percent.toInt()}%", color = Muted, fontFamily = Poppins, fontSize = 11.sp)
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        val targetProgress = (percent / 100.0).toFloat().coerceIn(0f, 1f)
                                        val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                                            targetValue = targetProgress,
                                            animationSpec = androidx.compose.animation.core.tween(
                                                durationMillis = 850,
                                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                                            ),
                                            label = "categoryProgress-$index"
                                        )
                                        LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)), color = palette[index % palette.size], trackColor = Color(0xFFF4EEE9))
                                    }
                                    Text("₹${money(amount)}", color = Ink, fontFamily = LuxurySerif, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 10.dp))
                                }
                                if (index != categoryTotals.lastIndex) HorizontalDivider(color = Color(0xFFF3ECE6))
                            }
                        }
                    }
                }
                item { Text("Recent transactions", color = Ink, fontFamily = LuxurySerif, fontSize = 20.sp) }
                if (visibleItems.isEmpty()) item { EmptyAnalyticsCard("No transactions found for this period.") }
                items(visibleItems.take(5), key = { "analytics-${it.id}" }) { txn ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(horizontal = 14.dp)) { TransactionRow(txn, onClick = {}) }
                    }
                }
            }
            "Dynamics" -> {
                item { AnalyticsSummaryCard("Income", periodIncome, "Expenses", periodExpense, "Net cash flow", net) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Spending dynamics", color = Ink, fontFamily = LuxurySerif, fontSize = 20.sp)
                            Text("Daily ${if (selectedType == "EXPENSE") "expenses" else "income"}", color = Muted, fontFamily = Poppins, fontSize = 11.sp)
                            Spacer(Modifier.height(18.dp))
                            AnalyticsTrendChart(visibleItems)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Top categories", color = Ink, fontFamily = LuxurySerif, fontSize = 20.sp)
                            categoryTotals.take(5).forEachIndexed { index, entry ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.first, color = Ink, fontFamily = Poppins, fontSize = 12.sp)
                                    Text("₹${money(entry.second)}", color = Ink, fontFamily = LuxurySerif, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF29221E)), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Text("NET INCOME", color = Color(0xFFFFC6A5), fontFamily = Poppins, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                            Text("₹${money(net)}", color = Color.White, fontFamily = LuxurySerif, fontSize = 36.sp, fontWeight = FontWeight.Medium)
                            Text(if (net >= 0) "You're saving more than you're spending." else "Your expenses are higher than your income.", color = Color(0xFFE7DAD1), fontFamily = Poppins, fontSize = 11.sp)
                        }
                    }
                }
                item { AnalyticsSummaryCard("Total income", periodIncome, "Total expenses", periodExpense, "Savings rate", if (periodIncome > 0) net / periodIncome * 100.0 else 0.0, isRate = true) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Cash flow", color = Ink, fontFamily = LuxurySerif, fontSize = 20.sp)
                            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) { Text("Income", color = Muted, fontFamily = Poppins, fontSize = 11.sp); Text("₹${money(periodIncome)}", color = Green, fontFamily = LuxurySerif, fontSize = 18.sp) }
                                Column(Modifier.weight(1f)) { Text("Expenses", color = Muted, fontFamily = Poppins, fontSize = 11.sp); Text("₹${money(periodExpense)}", color = Coral, fontFamily = LuxurySerif, fontSize = 18.sp) }
                            }
                            Spacer(Modifier.height(14.dp))
                            val expenseRatio = if (periodIncome > 0) (periodExpense / periodIncome).toFloat().coerceIn(0f, 1f) else 0f
                            val animatedExpenseRatio by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = expenseRatio,
                                animationSpec = androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                                label = "expenseIncomeRatio"
                            )
                            LinearProgressIndicator(progress = { animatedExpenseRatio }, modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)), color = Coral, trackColor = Color(0xFFE5F2EB))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PennywiseDonutChart(values: List<Double>, colors: List<Color>) {
    val chartProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 1100,
            easing = androidx.compose.animation.core.FastOutSlowInEasing
        ),
        label = "donutChartReveal"
    )
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = 28.dp.toPx()
            val total = values.sum().coerceAtLeast(0.01)
            var angle = -90f
            values.forEachIndexed { index, value ->
                val sweep = (value / total * 360.0).toFloat().coerceAtLeast(0f) * chartProgress
                drawArc(color = colors[index], startAngle = angle + 2.5f, sweepAngle = (sweep - 5f).coerceAtLeast(0f), useCenter = false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Butt))
                angle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CATEGORIES", color = Muted, fontFamily = Poppins, fontSize = 9.sp, letterSpacing = 1.sp)
            Text("${values.size}", color = Ink, fontFamily = LuxurySerif, fontSize = 30.sp)
            Text("tracked", color = Muted, fontFamily = Poppins, fontSize = 10.sp)
        }
    }
}

@Composable
private fun AnalyticsSummaryCard(label1: String, value1: Double, label2: String, value2: Double, label3: String, value3: Double, isRate: Boolean = false) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(Triple(label1, value1, Green), Triple(label2, value2, Coral), Triple(label3, value3, Purple)).forEach { (label, value, color) ->
                Column(Modifier.weight(1f)) {
                    Text(label, color = Muted, fontFamily = Poppins, fontSize = 10.sp)
                    Text(if (isRate && label == label3) "${String.format(Locale.US, "%.1f", value)}%" else "₹${money(value)}", color = color, fontFamily = LuxurySerif, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTrendChart(items: List<ExpenseEntity>) {
    val days = (6 downTo 0).map { offset ->
        val day = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
        val start = java.util.Calendar.getInstance().apply { timeInMillis = day.timeInMillis; set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
        val end = start + 86_400_000L
        val value = items.filter { it.transactionDate >= start && it.transactionDate < end }.sumOf { it.amount }
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date(start)) to value
    }
    val max = days.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    Row(Modifier.fillMaxWidth().height(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        days.forEach { (label, value) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                val targetBarHeight = (100f * (value / max).toFloat()).coerceAtLeast(if (value > 0) 7f else 3f)
                val animatedBarHeight by androidx.compose.animation.core.animateDpAsState(
                    targetValue = targetBarHeight.dp,
                    animationSpec = androidx.compose.animation.core.tween(850, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                    label = "trendBar-$label"
                )
                Text(if (value > 0) "${(value / 1000).let { String.format(Locale.US, "%.1f", it) }}k" else "–", color = Muted, fontFamily = Poppins, fontSize = 8.sp, maxLines = 1)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth(0.68f).height(animatedBarHeight).clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)).background(if (value > 0) Purple else Color(0xFFF0E9E3)))
                Spacer(Modifier.height(7.dp)); Text(label, color = Muted, fontFamily = Poppins, fontSize = 9.sp)
            }
        }
    }
}

private fun analyticsCategoryIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    val value = category.lowercase(Locale.getDefault())
    return when {
        "food" in value || "dining" in value || "restaurant" in value -> Icons.Default.Restaurant
        "transport" in value || "travel" in value -> Icons.Default.DirectionsCar
        "shop" in value -> Icons.Default.ShoppingBag
        "bill" in value || "utilit" in value || "rent" in value -> Icons.Default.ReceiptLong
        "health" in value || "medical" in value -> Icons.Default.MedicalServices
        "education" in value -> Icons.Default.School
        "income" in value || "salary" in value -> Icons.Default.AccountBalanceWallet
        else -> Icons.AutoMirrored.Filled.ReceiptLong
    }
}

@Composable
private fun EmptyAnalyticsCard(message: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Text(message, color = Muted, fontFamily = Poppins, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(18.dp))
    }
}

@Composable
private fun TrendBars(items: List<ExpenseEntity>) {
    val dayGroups = items
        .filter { it.transactionType == "EXPENSE" }
        .groupBy { SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(it.transactionDate)) }
        .entries
        .take(7)
        .toList()
        .reversed()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) {
        if (dayGroups.isEmpty()) {
            Text(
                "Add expenses to see your trend chart.",
                color = Muted,
                modifier = Modifier.padding(18.dp)
            )
        } else {
            val maxValue = dayGroups.maxOfOrNull { entry ->
                entry.value.sumOf { it.amount }
            }?.coerceAtLeast(1.0) ?: 1.0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                dayGroups.forEach { (day, records) ->
                    val value = records.sumOf { it.amount }

                    // Square-root scaling makes smaller amounts visible while retaining
                    // a clear visual distinction. The highest amount always reaches
                    // the chart's maximum bar height.
                    val normalized = (value / maxValue).toFloat().coerceIn(0f, 1f)
                    val targetHeight = if (value <= 0.0) 0f else {
                        (72f * kotlin.math.sqrt(normalized)).coerceIn(8f, 72f)
                    }

                    val animatedHeight by androidx.compose.animation.core.animateDpAsState(
                        targetValue = targetHeight.dp,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = 800,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                        ),
                        label = "expenseBarHeight-$day"
                    )

                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = money(value),
                            color = Muted,
                            fontFamily = LuxurySerif,
                            fontWeight = FontWeight.Normal,
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(5.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(animatedHeight)
                                .background(
                                    Purple,
                                    RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                )
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = day,
                            color = Muted,
                            fontFamily = LuxurySerif,
                            fontWeight = FontWeight.Normal,
                            fontSize = 8.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetsPage(
    budgets: List<BudgetEntity>,
    transactions: List<ExpenseEntity>,
    amount: String,
    onAmount: (String) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Budgets", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = onAmount,
                    label = { Text("Budget amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White,
                        focusedBorderColor = Color(0xFFE85D32),
                        unfocusedBorderColor = Color(0xFFF0CDB4),
                        focusedLabelColor = Color(0xFFE85D32),
                        unfocusedLabelColor = Muted,
                        focusedTextColor = Ink,
                        unfocusedTextColor = Ink,
                        cursorColor = Color(0xFFE85D32)
                    )
                )
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        modifier = Modifier.menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            disabledContainerColor = Color.White,
                            focusedBorderColor = Color(0xFFE85D32),
                            unfocusedBorderColor = Color(0xFFF0CDB4),
                            focusedLabelColor = Color(0xFFE85D32),
                            unfocusedLabelColor = Muted,
                            focusedTextColor = Ink,
                            unfocusedTextColor = Ink,
                            cursorColor = Color(0xFFE85D32)
                        )
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        (listOf("Overall") + categories).forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    onCategory(option)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Create budget") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
            items(budgets) { budget ->
                val spent = transactions.filter {
                    it.transactionType == "EXPENSE" &&
                            (budget.category == "Overall" || it.category == budget.category)
                }.sumOf { it.amount }
                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(budget.category, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onDelete(budget.id) }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete budget", tint = Muted)
                            }
                        }
                        BudgetProgress(budget.category, spent, budget.amount)
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetProgress(category: String, spent: Double, limit: Double) {
    val ratio = if (limit > 0) (spent / limit).toFloat().coerceIn(0f, 1f) else 0f
    val animatedRatio by androidx.compose.animation.core.animateFloatAsState(
        targetValue = ratio,
        animationSpec = androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "budgetProgress-$category"
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Spent ₹${money(spent)}", color = Muted, fontSize = 12.sp)
            Text("Limit ₹${money(limit)}", color = Muted, fontSize = 12.sp)
        }
        LinearProgressIndicator(
            progress = { animatedRatio },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = if (ratio >= 1f) Coral else Purple,
            trackColor = Color(0xFF26324A)
        )
        if (ratio >= 0.8f) {
            Text(if (ratio >= 1f) "$category budget exceeded" else "$category budget reached 80%", color = Coral, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CategoriesPage(items: List<ExpenseEntity>) {
    val totals = items.filter { it.transactionType == "EXPENSE" }
        .groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Categories", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        items(categories) { categoryName ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(categoryName, color = Ink)
                    Text("₹${money(totals[categoryName] ?: 0.0)}", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun MerchantsPage(items: List<ExpenseEntity>) {
    val merchants = items.filter { it.transactionType == "EXPENSE" }
        .groupBy { it.merchant }.mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Merchant groups", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        items(merchants) { (merchant, total) ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(merchant, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("₹${money(total)}", color = Coral)
                }
            }
        }
    }
}

@Composable
private fun RecurringPage(
    items: List<RecurringEntity>,
    name: String,
    onName: (String) -> Unit,
    amount: String,
    onAmount: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Recurring payments", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onName,
                    label = { Text("Subscription / payment") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White,
                        focusedBorderColor = Color(0xFFE85D32),
                        unfocusedBorderColor = Color(0xFFF0CDB4),
                        focusedLabelColor = Color(0xFFE85D32),
                        unfocusedLabelColor = Muted,
                        focusedTextColor = Ink,
                        unfocusedTextColor = Ink,
                        cursorColor = Color(0xFFE85D32)
                    )
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = onAmount,
                    label = { Text("Amount ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White,
                        focusedBorderColor = Color(0xFFE85D32),
                        unfocusedBorderColor = Color(0xFFF0CDB4),
                        focusedLabelColor = Color(0xFFE85D32),
                        unfocusedLabelColor = Muted,
                        focusedTextColor = Ink,
                        unfocusedTextColor = Ink,
                        cursorColor = Color(0xFFE85D32)
                    )
                )
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Add recurring payment") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 80.dp)) {
            items(items) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = Ink)
                            Text("${item.frequency} · ${item.category}", color = Muted, fontSize = 12.sp)
                        }
                        Text("₹${money(item.amount)}", color = Coral)
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmsPage(enabled: Boolean, onScan: () -> Unit, onToggle: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("SMS auto tracking", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Scan bank and UPI SMS from a selected date range. Processing stays on this device.", color = Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (enabled) "SMS permission enabled" else "SMS permission disabled", Modifier.weight(1f), color = if (enabled) Green else Coral, fontWeight = FontWeight.Bold)
                    Switch(checked = enabled, onCheckedChange = { onToggle() })
                }
                Button(onClick = onScan, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Choose Period & Scan SMS")
                }
                Text("Detected transactions are shown for review before they are saved. OTP, promotional, failed and reversed messages are filtered.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingsPage(sms: Boolean, onSms: () -> Unit, onCsv: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Privacy & local data", color = Ink, fontWeight = FontWeight.Bold)
                Text("Expense records are stored in the local app database.", color = Muted)
                OutlinedButton(onClick = onSms, modifier = Modifier.fillMaxWidth()) {
                    Text(if (sms) "Manage SMS tracking" else "Enable SMS tracking")
                }
                Button(onClick = onCsv, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export transactions CSV")
                }
            }
        }
    }
}

/**
 * Receives new SMS messages while SMS tracking is enabled. The manifest must register
 * this receiver for android.provider.Telephony.SMS_RECEIVED and request RECEIVE_SMS.
 */
class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getBoolean("sms_tracking", false)
        ) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                if (messages.isNullOrEmpty()) return@launch

                // Combine message parts from the same sender into a single SMS body.
                val grouped = messages.groupBy { it.originatingAddress.orEmpty() }
                for ((sender, parts) in grouped) {
                    val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val timestamp = parts.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    val parsed = SmsParser.parse(sender, body) ?: continue

                    val db = ExpenseDatabase.get(context)
                    val expense = ExpenseEntity(
                        amount = parsed.amount,
                        merchant = parsed.merchant,
                        receiver = parsed.receiver,
                        category = parsed.category,
                        transactionType = parsed.type,
                        paymentMethod = "UPI / Bank SMS",
                        bankName = detectBankName(sender, body),
                        accountReference = extractAccountReference(body),
                        transactionReference = extractTransactionReference(body),
                        transactionDate = timestamp,
                        smsSender = parsed.sender,
                        smsHash = parsed.hash,
                        notes = "Automatically detected from SMS",
                        manuallyAdded = false
                    )

                    // Room's existing insert operation should use IGNORE conflict strategy
                    // for the smsHash/unique key to prevent duplicates.
                    val insertedId = db.expenseDao().insert(expense)
                    if (insertedId != -1L) {
                        showTransactionNotification(context, expense)
                    }
                }
            } catch (_: SecurityException) {
                // Permissions may have been revoked after tracking was enabled.
            } catch (_: Exception) {
                // Do not crash the system SMS delivery process.
            } finally {
                pendingResult.finish()
            }
        }
    }
}

private const val TRANSACTION_NOTIFICATION_CHANNEL_ID = "transaction_alerts"
private const val TRANSACTION_NOTIFICATION_CHANNEL_NAME = "Transaction Alerts"

private fun showTransactionNotification(context: Context, item: ExpenseEntity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        android.content.pm.PackageManager.PERMISSION_GRANTED
    ) return

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = android.app.NotificationChannel(
            TRANSACTION_NOTIFICATION_CHANNEL_ID,
            TRANSACTION_NOTIFICATION_CHANNEL_NAME,
            android.app.NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when bank SMS transactions are automatically detected"
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    val isCredit = item.transactionType.equals("INCOME", ignoreCase = true)
    val amountText = (if (isCredit) "+" else "−") + "₹" + money(item.amount)
    val title = if (isCredit) "CREDIT ALERT" else "DEBIT ALERT"
    val message = if (isCredit) "Money received in your account." else "Money spent from your account."
    val transactionName = item.receiver.ifBlank { item.merchant.ifBlank { item.category } }
    val dateText = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(item.transactionDate))
    val timeText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(item.transactionDate))
    val details = "${item.paymentMethod.ifBlank { "Bank SMS" }} · $dateText"
    val amountColor = if (isCredit) android.graphics.Color.rgb(53, 217, 128) else android.graphics.Color.rgb(255, 107, 114)

    // Custom notification views provide the navy alert-card design from the reference.
    val compactView = RemoteViews(context.packageName, R.layout.notification_transaction).apply {
        setTextViewText(R.id.notification_title, title)
        setTextViewText(R.id.notification_message, message)
        setTextViewText(R.id.notification_transaction_name, transactionName)
        setTextViewText(R.id.notification_details, details)
        setTextViewText(R.id.notification_amount, amountText)
        setTextViewText(R.id.notification_time, timeText)
        setTextColor(R.id.notification_amount, amountColor)
        setTextViewText(R.id.notification_symbol, if (isCredit) "↙" else "↗")
        setTextColor(R.id.notification_symbol, amountColor)
    }

    val expandedView = RemoteViews(context.packageName, R.layout.notification_transaction_expanded).apply {
        setTextViewText(R.id.notification_title, title)
        setTextViewText(R.id.notification_message, message)
        setTextViewText(R.id.notification_transaction_name, transactionName)
        setTextViewText(R.id.notification_details, details)
        setTextViewText(R.id.notification_amount, amountText)
        setTextViewText(R.id.notification_time, timeText)
        setTextColor(R.id.notification_amount, amountColor)
        setTextViewText(R.id.notification_symbol, if (isCredit) "↙" else "↗")
        setTextColor(R.id.notification_symbol, amountColor)
    }

    val notification = NotificationCompat.Builder(context, TRANSACTION_NOTIFICATION_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_notify_more)
        .setContentTitle(title)
        .setContentText("$message $transactionName $amountText")
        .setCustomContentView(compactView)
        .setCustomBigContentView(expandedView)
        .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        .setColor(android.graphics.Color.parseColor("#0B1F3A"))
        .setColorized(true)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setAutoCancel(true)
        .build()

    try {
        NotificationManagerCompat.from(context).notify(item.smsHash.hashCode(), notification)
    } catch (_: SecurityException) {
        // Notification permission is optional; transaction has already been saved.
    }
}

private fun scanRecentSms(
    activity: ComponentActivity,
    existingHashes: Set<String>,
    lookbackDays: Int = 7,
    reprocessExisting: Boolean = false
): List<ExpenseEntity> {

    require(lookbackDays > 0) { "lookbackDays must be greater than zero" }

    val cutoff = System.currentTimeMillis() -
            lookbackDays.toLong() * 24L * 60L * 60L * 1000L

    val projection = arrayOf(
        Telephony.Sms.DATE,
        Telephony.Sms.ADDRESS,
        Telephony.Sms.BODY
    )

    val selection = "${Telephony.Sms.DATE} >= ?"
    val selectionArgs = arrayOf(cutoff.toString())

    val detected = mutableListOf<ExpenseEntity>()
    val seenHashes = mutableSetOf<String>()

    val cursor: Cursor? = activity.contentResolver.query(
        Telephony.Sms.Inbox.CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        "${Telephony.Sms.DATE} DESC"
    )

    cursor?.use { c ->
        val dateIndex = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
        val senderIndex = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val bodyIndex = c.getColumnIndexOrThrow(Telephony.Sms.BODY)

        while (c.moveToNext()) {
            val date = c.getLong(dateIndex)
            val sender = c.getString(senderIndex).orEmpty()
            val body = c.getString(bodyIndex).orEmpty()

            // Re-parse each original inbox SMS with the latest SmsParser patterns.
            val parsed = SmsParser.parse(sender, body) ?: continue

            // Deduplicate messages inside this scan session.
            if (!seenHashes.add(parsed.hash)) continue

            // Skip already imported transactions unless reprocessing is requested.
            if (!reprocessExisting && parsed.hash in existingHashes) continue

            val bankName = detectBankName(sender, body)
            val accountReference = extractAccountReference(body)
            val learned = findMerchantLearningRule(
                activity = activity,
                bankName = bankName,
                accountReference = accountReference,
                smsSender = sender,
                originalDescriptor = parsed.merchant
            )

            detected += ExpenseEntity(
                amount = parsed.amount,
                merchant = learned?.first ?: parsed.merchant,
                receiver = learned?.first ?: parsed.receiver,
                category = learned?.second ?: parsed.category,
                transactionType = parsed.type,
                paymentMethod = "UPI / Bank SMS",
                bankName = bankName,
                accountReference = accountReference,
                transactionReference = extractTransactionReference(body),
                transactionDate = date,
                smsSender = parsed.sender,
                smsHash = parsed.hash,
                notes = if (learned != null) "Automatically detected from SMS · merchant rule applied" else "Automatically detected from SMS",
                manuallyAdded = false
            )
        }
    }

    return detected
}

private fun detectBankName(sender: String, body: String): String {
    val text = (sender + " " + body).uppercase(Locale.ROOT)
    return when {
        "ICICI" in text || sender.uppercase(Locale.ROOT).contains("ICIC") -> "ICICI"
        "STATE BANK" in text || " SBI " in " $text " || sender.uppercase(Locale.ROOT).contains("SBI") -> "SBI"
        "HDFC" in text || sender.uppercase(Locale.ROOT).contains("HDFC") -> "HDFC"
        "AXIS" in text || sender.uppercase(Locale.ROOT).contains("AXIS") -> "AXIS"
        "KOTAK" in text || sender.uppercase(Locale.ROOT).contains("KOTAK") -> "KOTAK"
        "CANARA" in text -> "CANARA"
        "BANK OF BARODA" in text || "BOB" in sender.uppercase(Locale.ROOT) -> "BOB"
        else -> "OTHER"
    }
}

private fun extractAccountReference(body: String): String {
    val patterns = listOf(
        Regex("""(?:a/c|acct|account)\s*(?:no\.?|number)?\s*[xX*\s-]*([0-9]{3,6})""", RegexOption.IGNORE_CASE),
        Regex("""(?:ending|xx|x{3,})\s*([0-9]{3,6})""", RegexOption.IGNORE_CASE)
    )
    return patterns.firstNotNullOfOrNull { regex -> regex.find(body)?.groupValues?.get(1) }.orEmpty()
}

private fun extractTransactionReference(body: String): String {
    val patterns = listOf(
        Regex("""(?:UPI|info)\s*[:/ ]\s*([A-Z0-9-]{8,})""", RegexOption.IGNORE_CASE),
        Regex("""(?:ref(?:erence)?(?: no)?|txn id)\s*[:# ]\s*([A-Z0-9-]{6,})""", RegexOption.IGNORE_CASE)
    )
    return patterns.firstNotNullOfOrNull { regex -> regex.find(body)?.groupValues?.get(1) }.orEmpty()
}

private fun merchantRuleKey(bankName: String, accountReference: String, smsSender: String, descriptor: String): String {
    val normalized = listOf(bankName, accountReference, smsSender, descriptor)
        .joinToString("|") { it.trim().uppercase(Locale.ROOT).replace(Regex("\\s+"), " ") }
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(normalized.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    return "merchant_learning_$digest"
}

private fun saveMerchantLearningRule(
    activity: ComponentActivity,
    bankName: String,
    accountReference: String,
    smsSender: String,
    originalDescriptor: String,
    learnedMerchant: String,
    learnedCategory: String
) {
    val exactKey = merchantRuleKey(bankName, accountReference, smsSender, originalDescriptor)
    // Also keep a sender+descriptor fallback so older transactions with missing bank/account
    // metadata can still teach a rule for later messages from the same SMS sender.
    val fallbackKey = merchantRuleKey("", "", smsSender, originalDescriptor)
    val value = "$learnedMerchant\u001F$learnedCategory"
    activity.getSharedPreferences("merchant_learning", 0).edit {
        putString(exactKey, value)
        putString(fallbackKey, value)
    }
}

private fun findMerchantLearningRule(
    activity: ComponentActivity,
    bankName: String,
    accountReference: String,
    smsSender: String,
    originalDescriptor: String
): Pair<String, String>? {
    val prefs = activity.getSharedPreferences("merchant_learning", 0)
    val exactKey = merchantRuleKey(bankName, accountReference, smsSender, originalDescriptor)
    val fallbackKey = merchantRuleKey("", "", smsSender, originalDescriptor)
    val value = prefs.getString(exactKey, null) ?: prefs.getString(fallbackKey, null) ?: return null
    val parts = value.split('\u001F', limit = 2)
    if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
    return parts[0] to parts[1]
}

private fun exportCsv(activity: ComponentActivity, items: List<ExpenseEntity>) {
    try {
        val file = File(activity.cacheDir, "transactions.csv")
        FileWriter(file).use { writer ->
            writer.append("Date,Amount,Merchant,Receiver,Category,Transaction Type,Payment Method,Bank,Notes\n")
            items.forEach { item ->
                val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(item.transactionDate))
                val fields = listOf(
                    date, item.amount.toString(), item.merchant, item.receiver,
                    item.category, item.transactionType, item.paymentMethod,
                    item.bankName, item.notes
                )
                writer.append(fields.joinToString(",") { field ->
                    "\"" + field.replace("\"", "\"\"") + "\""
                }.plus("\n"))
            }
        }
        Toast.makeText(activity, "CSV file created: ${file.name}", Toast.LENGTH_LONG).show()
    } catch (error: Exception) {
        Toast.makeText(activity, "CSV export failed: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Ink,
        fontFamily = LuxurySerif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp
    )
}

private fun money(value: Double): String = String.format(Locale.US, "%,.2f", value)
