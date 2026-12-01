package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.InvoiceData
import com.example.model.InvoiceLanguage
import com.example.model.LineItem
import com.example.model.PrinterWidth
import com.example.printer.BluetoothPrinterManager
import com.example.printer.ConnectionState
import com.example.printer.EscPosHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePrinterScreen(
    printerManager: BluetoothPrinterManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val connectionState by printerManager.connectionState.collectAsState()

    // Invoice state
    var selectedWidth by remember { mutableStateOf(PrinterWidth.MM58) }
    var storeName by remember { mutableStateOf("COFFEE & CO.") }
    var storeTagline by remember { mutableStateOf("Artisanal Roastery & Cafe") }
    var storePhone by remember { mutableStateOf("+1 (555) 019-2834") }
    var invoiceNo by remember { mutableStateOf("INV-1042") }
    var invoiceDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    }
    var customerName by remember { mutableStateOf("Alex Morgan") }
    var taxRate by remember { mutableDoubleStateOf(8.0) }
    var footerMsg by remember { mutableStateOf("Thank you for your visit!") }
    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var showTagline by remember { mutableStateOf(true) }
    var showPhone by remember { mutableStateOf(true) }
    var showCustomer by remember { mutableStateOf(true) }
    var showTaxSection by remember { mutableStateOf(true) }
    var showFooterSection by remember { mutableStateOf(true) }
    var dividerChar by remember { mutableStateOf('-') }
    var invoiceLanguage by remember { mutableStateOf(InvoiceLanguage.ENGLISH) }

    var items by remember {
        mutableStateOf(
            listOf(
                LineItem(UUID.randomUUID().toString(), "Caramel Macchiato", 2, 4.75),
                LineItem(UUID.randomUUID().toString(), "Almond Croissant", 1, 3.85),
                LineItem(UUID.randomUUID().toString(), "Avocado Toast", 1, 8.50)
            )
        )
    }

    // Modal dialog states
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showPrintSuccessDialog by remember { mutableStateOf(false) }

    // Photo picker for logo
    val pickLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    logoBitmap = bmp
                    Toast.makeText(context, "Logo attached to invoice", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Could not load image: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Permission launcher for Android 12+
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showDeviceDialog = true
        } else {
            Toast.makeText(context, "Bluetooth permission needed to connect to printers", Toast.LENGTH_LONG).show()
        }
    }

    // Enable bluetooth launcher
    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (printerManager.isBluetoothEnabled) {
            showDeviceDialog = true
        } else {
            Toast.makeText(context, "Bluetooth was not enabled", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestPrinterConnection() {
        if (!printerManager.isBluetoothSupported) {
            Toast.makeText(context, "Bluetooth not supported on this device/emulator", Toast.LENGTH_SHORT).show()
            showDeviceDialog = true
            return
        }
        if (!printerManager.isBluetoothEnabled) {
            enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                return
            }
        }
        showDeviceDialog = true
    }

    val currentInvoice = remember(
        storeName, storeTagline, storePhone, invoiceNo, invoiceDate,
        customerName, items, taxRate, footerMsg, logoBitmap,
        showTagline, showPhone, showCustomer, showTaxSection, showFooterSection, dividerChar, invoiceLanguage
    ) {
        InvoiceData(
            storeName = storeName,
            storeTagline = storeTagline,
            storePhone = storePhone,
            invoiceNo = invoiceNo,
            date = invoiceDate,
            customerName = customerName,
            items = items,
            taxRatePercent = taxRate,
            footerMessage = footerMsg,
            logoBitmap = logoBitmap,
            showStoreTagline = showTagline,
            showStorePhone = showPhone,
            showCustomerName = showCustomer,
            showTax = showTaxSection,
            showFooter = showFooterSection,
            dividerChar = dividerChar,
            invoiceLanguage = invoiceLanguage
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Invoice Printer", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = "ESC/POS Thermal Receipt Generator",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(onClick = {
                        val now = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        invoiceDate = now
                        storeName = "مقهى البن الاصيل"
                        storeTagline = "أجود أنواع القهوة والمخبوزات"
                        storePhone = "+966 50 123 4567"
                        customerName = "محمد أحمد"
                        invoiceLanguage = InvoiceLanguage.ARABIC
                        items = listOf(
                            LineItem(UUID.randomUUID().toString(), "قهوة تركية دابل", 2, 15.00),
                            LineItem(UUID.randomUUID().toString(), "كرواسون زبدة طازج", 1, 12.00),
                            LineItem(UUID.randomUUID().toString(), "كيكة الشوكولاتة", 1, 25.00)
                        )
                        Toast.makeText(context, "تم تحميل عينة الفاتورة العربية", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("عربي")
                    }

                    TextButton(onClick = {
                        // Quick sample reset
                        val now = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        invoiceDate = now
                        val num = (1000..9999).random()
                        invoiceNo = "INV-$num"
                        items = listOf(
                            LineItem(UUID.randomUUID().toString(), "Cappuccino Large", 2, 4.25),
                            LineItem(UUID.randomUUID().toString(), "Chocolate Brownie", 1, 3.50),
                            LineItem(UUID.randomUUID().toString(), "Espresso Shot", 1, 2.50)
                        )
                        Toast.makeText(context, "Sample invoice generated", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("Sample")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Total Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            EscPosHelper.formatCurrency(currentInvoice.grandTotal),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val text = EscPosHelper.buildReceiptText(currentInvoice, selectedWidth)
                                clipboardManager.setText(AnnotatedString(text))
                                Toast.makeText(context, "Receipt copied to clipboard", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val fullText = "$storeName $storeTagline $storePhone $customerName $footerMsg ${items.joinToString(" ") { it.name }}"
                                    val hasArabic = fullText.any { it.code in 0x0600..0x06FF }

                                    val bytes = if (hasArabic) {
                                        // ESC @ Initialize printer before bitmap (WSP-i350 needs clean state)
                                        val initBytes = byteArrayOf(0x1B, 0x40)
                                        val bmp = EscPosHelper.renderReceiptBitmap(currentInvoice, selectedWidth)
                                        val rasterBytes = EscPosHelper.convertBitmapToRaster(bmp, selectedWidth.mm)
                                        // Extra line feeds after bitmap to ensure paper advances cleanly
                                        val feedBytes = byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A, 0x0A)
                                        initBytes + rasterBytes + feedBytes
                                    } else {
                                        EscPosHelper.buildEscPosBytes(currentInvoice, selectedWidth)
                                    }

                                    if (connectionState is ConnectionState.Connected) {
                                        val result = printerManager.printBytes(bytes)
                                        if (result.isSuccess) {
                                            Toast.makeText(context, "Receipt sent to printer!", Toast.LENGTH_SHORT).show()
                                            showPrintSuccessDialog = true
                                        } else {
                                            Toast.makeText(context, "Print error: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        }
                                    } else {
                                        // Virtual / Emulator print confirmation
                                        showPrintSuccessDialog = true
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Print Receipt", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            // 1. Connection Status Card
            item {
                PrinterStatusCard(
                    connectionState = connectionState,
                    onConnectClick = { requestPrinterConnection() },
                    onDisconnectClick = { printerManager.disconnect() }
                )
            }

            // 2. Paper Width Selector Tab
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "Paper Roll Width",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        TabRow(
                            selectedTabIndex = if (selectedWidth == PrinterWidth.MM58) 0 else 1,
                            containerColor = Color.Transparent
                        ) {
                            Tab(
                                selected = selectedWidth == PrinterWidth.MM58,
                                onClick = { selectedWidth = PrinterWidth.MM58 },
                                text = { Text("58mm (32 chars)") }
                            )
                            Tab(
                                selected = selectedWidth == PrinterWidth.MM80,
                                onClick = { selectedWidth = PrinterWidth.MM80 },
                                text = { Text("80mm (48 chars)") }
                            )
                        }
                    }
                }
            }

            // 3. Shop & Logo Card
            item {
                StoreInfoCard(
                    storeName = storeName,
                    onStoreNameChange = { storeName = it },
                    storeTagline = storeTagline,
                    onStoreTaglineChange = { storeTagline = it },
                    storePhone = storePhone,
                    onStorePhoneChange = { storePhone = it },
                    logoBitmap = logoBitmap,
                    onUploadLogoClick = {
                        pickLogoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemoveLogoClick = { logoBitmap = null }
                )
            }

            // 4. Invoice Details Card
            item {
                InvoiceDetailsCard(
                    invoiceNo = invoiceNo,
                    onInvoiceNoChange = { invoiceNo = it },
                    onNextInvoiceClick = {
                        val numeric = invoiceNo.filter { it.isDigit() }.toIntOrNull() ?: 1000
                        invoiceNo = "INV-${numeric + 1}"
                    },
                    invoiceDate = invoiceDate,
                    onDateChange = { invoiceDate = it },
                    onSetToday = {
                        invoiceDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    },
                    customerName = customerName,
                    onCustomerNameChange = { customerName = it }
                )
            }

            // 5. Line Items Card
            item {
                LineItemsCard(
                    items = items,
                    onItemQuantityChange = { item, newQty ->
                        items = if (newQty <= 0) {
                            items.filter { it.id != item.id }
                        } else {
                            items.map { if (it.id == item.id) it.copy(quantity = newQty) else it }
                        }
                    },
                    onItemDelete = { item ->
                        items = items.filter { it.id != item.id }
                    },
                    onAddItemClick = { showAddItemDialog = true },
                    taxRate = taxRate,
                    onTaxRateChange = { taxRate = it }
                )
            }

            // 6. Invoice Designer & Layout Card
            item {
                InvoiceDesignerCard(
                    invoiceLanguage = invoiceLanguage,
                    onInvoiceLanguageChange = { invoiceLanguage = it },
                    showTagline = showTagline,
                    onShowTaglineChange = { showTagline = it },
                    showPhone = showPhone,
                    onShowPhoneChange = { showPhone = it },
                    showCustomer = showCustomer,
                    onShowCustomerChange = { showCustomer = it },
                    showTaxSection = showTaxSection,
                    onShowTaxSectionChange = { showTaxSection = it },
                    showFooterSection = showFooterSection,
                    onShowFooterSectionChange = { showFooterSection = it },
                    dividerChar = dividerChar,
                    onDividerCharChange = { dividerChar = it },
                    footerMsg = footerMsg,
                    onFooterMsgChange = { footerMsg = it }
                )
            }

            // 7. Realistic Thermal Receipt Preview
            item {
                Text(
                    "Thermal Receipt Preview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                ThermalReceiptView(
                    invoice = currentInvoice,
                    width = selectedWidth,
                    onShareClick = {
                        val text = EscPosHelper.buildReceiptText(currentInvoice, selectedWidth)
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, text)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Invoice"))
                    }
                )
            }
        }
    }

    // Dialog: Select Bluetooth Printer
    if (showDeviceDialog) {
        PrinterSelectionDialog(
            printerManager = printerManager,
            onDeviceSelected = { device ->
                showDeviceDialog = false
                scope.launch {
                    printerManager.connectToDevice(device)
                }
            },
            onDismiss = { showDeviceDialog = false }
        )
    }

    // Dialog: Add Item
    if (showAddItemDialog) {
        AddItemDialog(
            onAddItem = { newItem ->
                items = items + newItem
                showAddItemDialog = false
            },
            onDismiss = { showAddItemDialog = false }
        )
    }

    // Dialog: Print Success
    if (showPrintSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showPrintSuccessDialog = false },
            icon = { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Print Command Completed") },
            text = {
                Text(
                    if (connectionState is ConnectionState.Connected) {
                        "ESC/POS byte stream successfully transmitted to your Bluetooth printer!"
                    } else {
                        "Print preview verified successfully!\n\nTo print on thermal paper, pair your Bluetooth POS printer in Android Settings and tap 'Select Printer'."
                    }
                )
            },
            confirmButton = {
                Button(onClick = { showPrintSuccessDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun PrinterStatusCard(
    connectionState: ConnectionState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = when (connectionState) {
                is ConnectionState.Connected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                is ConnectionState.Connecting -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            color = when (connectionState) {
                                is ConnectionState.Connected -> MaterialTheme.colorScheme.primary
                                is ConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (connectionState) {
                            is ConnectionState.Connected -> Icons.Default.BluetoothConnected
                            else -> Icons.Default.Bluetooth
                        },
                        contentDescription = null,
                        tint = when (connectionState) {
                            is ConnectionState.Connected -> MaterialTheme.colorScheme.onPrimary
                            is ConnectionState.Connecting -> MaterialTheme.colorScheme.onTertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Column {
                    val title = when (connectionState) {
                        is ConnectionState.Connected -> connectionState.deviceName
                        is ConnectionState.Connecting -> "Connecting to ${connectionState.deviceName}..."
                        is ConnectionState.Error -> "Connection Error"
                        ConnectionState.Disconnected -> "No Printer Connected"
                    }
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    val sub = when (connectionState) {
                        is ConnectionState.Connected -> "Ready for hardware printing"
                        is ConnectionState.Connecting -> "Establishing RFCOMM SPP socket"
                        is ConnectionState.Error -> connectionState.message
                        ConnectionState.Disconnected -> "Thermal preview mode active"
                    }
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (connectionState is ConnectionState.Connected) {
                OutlinedButton(onClick = onDisconnectClick) {
                    Text("Disconnect")
                }
            } else {
                Button(
                    onClick = onConnectClick,
                    enabled = connectionState !is ConnectionState.Connecting
                ) {
                    if (connectionState is ConnectionState.Connecting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Connect")
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreInfoCard(
    storeName: String,
    onStoreNameChange: (String) -> Unit,
    storeTagline: String,
    onStoreTaglineChange: (String) -> Unit,
    storePhone: String,
    onStorePhoneChange: (String) -> Unit,
    logoBitmap: Bitmap?,
    onUploadLogoClick: () -> Unit,
    onRemoveLogoClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Store Branding & Logo", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            // Logo preview and picker
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Shop Logo",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = onUploadLogoClick) {
                        Text(if (logoBitmap != null) "Change Logo" else "Upload Logo")
                    }
                    if (logoBitmap != null) {
                        TextButton(onClick = onRemoveLogoClick) {
                            Text("Remove Logo", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = storeName,
                onValueChange = onStoreNameChange,
                label = { Text("Store Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = storeTagline,
                    onValueChange = onStoreTaglineChange,
                    label = { Text("Tagline / Category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = storePhone,
                    onValueChange = onStorePhoneChange,
                    label = { Text("Phone / Contact") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InvoiceDetailsCard(
    invoiceNo: String,
    onInvoiceNoChange: (String) -> Unit,
    onNextInvoiceClick: () -> Unit,
    invoiceDate: String,
    onDateChange: (String) -> Unit,
    onSetToday: () -> Unit,
    customerName: String,
    onCustomerNameChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Invoice Details", fontWeight = FontWeight.Bold, fontSize = 15.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = invoiceNo,
                    onValueChange = onInvoiceNoChange,
                    label = { Text("Invoice #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = onNextInvoiceClick) {
                    Text("+1 Next")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = invoiceDate,
                    onValueChange = onDateChange,
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = onSetToday) {
                    Text("Today")
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = onCustomerNameChange,
                label = { Text("Customer Name (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineItemsCard(
    items: List<LineItem>,
    onItemQuantityChange: (LineItem, Int) -> Unit,
    onItemDelete: (LineItem) -> Unit,
    onAddItemClick: () -> Unit,
    taxRate: Double,
    onTaxRateChange: (Double) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Invoice Items (${items.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Button(
                    onClick = onAddItemClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Item")
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No items added yet.\nTap 'Add Item' to insert line items.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(
                                        "${EscPosHelper.formatCurrency(item.unitPrice)} each",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onItemQuantityChange(item, item.quantity - 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        "${item.quantity}",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    IconButton(
                                        onClick = { onItemQuantityChange(item, item.quantity + 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                                    }

                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        EscPosHelper.formatCurrency(item.total),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(64.dp),
                                        textAlign = TextAlign.End
                                    )

                                    IconButton(
                                        onClick = { onItemDelete(item) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Tax Rate Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Tax Rate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.0, 5.0, 8.0, 10.0, 15.0).forEach { rate ->
                        FilterChip(
                            selected = taxRate == rate,
                            onClick = { onTaxRateChange(rate) },
                            label = { Text("${rate.toInt()}%") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThermalReceiptView(
    invoice: InvoiceData,
    width: PrinterWidth,
    onShareClick: () -> Unit
) {
    val receiptText = remember(invoice, width) {
        EscPosHelper.buildReceiptText(invoice, width)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(4.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF9F6)),
        border = BorderStroke(1.dp, Color(0xFFE2E0D8))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Serrated zig-zag top edge
            SerratedEdge(isTop = true)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (invoice.logoBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = invoice.logoBitmap.asImageBitmap(),
                        contentDescription = "Receipt Logo",
                        modifier = Modifier
                            .height(50.dp)
                            .padding(bottom = 8.dp)
                    )
                }

                Text(
                    text = receiptText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (width == PrinterWidth.MM58) 11.5.sp else 10.5.sp,
                    lineHeight = 16.sp,
                    color = Color(0xFF1E1E1E),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onShareClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share Digital Invoice")
                }
            }

            // Serrated zig-zag bottom edge
            SerratedEdge(isTop = false)
        }
    }
}

@Composable
private fun SerratedEdge(isTop: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val toothWidth = 14f
        val toothHeight = size.height
        val path = Path()

        if (isTop) {
            path.moveTo(0f, toothHeight)
            var x = 0f
            var up = true
            while (x < size.width) {
                x += toothWidth / 2
                val y = if (up) 0f else toothHeight
                path.lineTo(x, y)
                up = !up
            }
            path.lineTo(size.width, toothHeight)
            path.close()
        } else {
            path.moveTo(0f, 0f)
            var x = 0f
            var down = true
            while (x < size.width) {
                x += toothWidth / 2
                val y = if (down) toothHeight else 0f
                path.lineTo(x, y)
                down = !down
            }
            path.lineTo(size.width, 0f)
            path.close()
        }

        drawPath(path = path, color = Color(0xFFE2E0D8))
    }
}

@Composable
private fun PrinterSelectionDialog(
    printerManager: BluetoothPrinterManager,
    onDeviceSelected: (BluetoothDevice) -> Unit,
    onDismiss: () -> Unit
) {
    val pairedDevices = remember { printerManager.getPairedDevices() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Bluetooth, contentDescription = null) },
        title = { Text("Select Bluetooth Printer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Choose a paired thermal printer. To add a new printer, pair it in Android Bluetooth Settings first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (pairedDevices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No paired Bluetooth devices found.\nMake sure your printer is turned on and paired.",
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(pairedDevices) { device ->
                            @SuppressLint("MissingPermission")
                            val name = try { device.name ?: "Unknown Device" } catch (_: Exception) { "Device" }
                            OutlinedCard(
                                onClick = { onDeviceSelected(device) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(device.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddItemDialog(
    onAddItem: (LineItem) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableIntStateOf(1) }
    var priceText by remember { mutableStateOf("") }

    val presets = listOf(
        "Espresso" to 3.50,
        "Latte" to 4.50,
        "Croissant" to 3.80,
        "Sandwich" to 7.50,
        "Bagel" to 4.00,
        "Tea" to 3.00
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Invoice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Quick presets
                Text("Quick Presets:", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { (presetName, presetPrice) ->
                        OutlinedButton(
                            onClick = {
                                name = presetName
                                priceText = String.format(Locale.US, "%.2f", presetPrice)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(presetName, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Unit Price ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    ) {
                        IconButton(onClick = { if (qty > 1) qty-- }) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease")
                        }
                        Text("$qty", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                        IconButton(onClick = { qty++ }) {
                            Icon(Icons.Default.Add, contentDescription = "Increase")
                        }
                    }
                }

                val price = priceText.toDoubleOrNull() ?: 0.0
                Text(
                    "Item Subtotal: ${EscPosHelper.formatCurrency(price * qty)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        onAddItem(
                            LineItem(
                                id = UUID.randomUUID().toString(),
                                name = name.trim(),
                                quantity = qty,
                                unitPrice = price
                            )
                        )
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Add to Invoice")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun InvoiceDesignerCard(
    invoiceLanguage: InvoiceLanguage,
    onInvoiceLanguageChange: (InvoiceLanguage) -> Unit,
    showTagline: Boolean,
    onShowTaglineChange: (Boolean) -> Unit,
    showPhone: Boolean,
    onShowPhoneChange: (Boolean) -> Unit,
    showCustomer: Boolean,
    onShowCustomerChange: (Boolean) -> Unit,
    showTaxSection: Boolean,
    onShowTaxSectionChange: (Boolean) -> Unit,
    showFooterSection: Boolean,
    onShowFooterSectionChange: (Boolean) -> Unit,
    dividerChar: Char,
    onDividerCharChange: (Char) -> Unit,
    footerMsg: String,
    onFooterMsgChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Receipt Design & Layout Customizer", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
            
            Text("Invoice Language:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InvoiceLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = invoiceLanguage == lang,
                        onClick = { onInvoiceLanguageChange(lang) },
                        label = { Text(lang.label) }
                    )
                }
            }

            HorizontalDivider()

            Text("Toggle Sections:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Store Tagline")
                androidx.compose.material3.Switch(checked = showTagline, onCheckedChange = onShowTaglineChange)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Phone Number")
                androidx.compose.material3.Switch(checked = showPhone, onCheckedChange = onShowPhoneChange)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Customer Name")
                androidx.compose.material3.Switch(checked = showCustomer, onCheckedChange = onShowCustomerChange)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Tax Breakdown")
                androidx.compose.material3.Switch(checked = showTaxSection, onCheckedChange = onShowTaxSectionChange)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Footer Note")
                androidx.compose.material3.Switch(checked = showFooterSection, onCheckedChange = onShowFooterSectionChange)
            }

            HorizontalDivider()

            Text("Divider Line Style:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf('-', '=', '*').forEach { char ->
                    FilterChip(
                        selected = dividerChar == char,
                        onClick = { onDividerCharChange(char) },
                        label = { Text("'$char'") }
                    )
                }
            }

            if (showFooterSection) {
                OutlinedTextField(
                    value = footerMsg,
                    onValueChange = onFooterMsgChange,
                    label = { Text("Footer / Thank You Message") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }
}

