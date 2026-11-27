package com.shazim.stockmanagement

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shazim.stockmanagement.data.*
import com.shazim.stockmanagement.ui.screens.ContinuousScannerScreen
import com.shazim.stockmanagement.ui.screens.SettingsScreen
import com.shazim.stockmanagement.ui.theme.ShazimTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ShazimTheme {
                ShazimApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShazimApp() {
    val context = LocalContext.current
    val db = remember { StockDatabase.get(context) }
    val dao = remember { db.stockDao() }
    val scope = rememberCoroutineScope()

    val stockList by dao.getAllStock().collectAsState(initial = emptyList())
    val scanLogs by dao.getAllLogs().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableStateOf(0) }
    var operatorName by remember { mutableStateOf("Shazim") }
    var soundEnabled by remember { mutableStateOf(true) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var cooldownMs by remember { mutableStateOf(1200L) }
    var lastScanStatus by remember { mutableStateOf("") }
    var importStatus by remember { mutableStateOf("") }

    // Granular Filters for Stock Taking
    var stockSearch by remember { mutableStateOf("") }
    var stockStatusFilter by remember { mutableStateOf("ALL") }
    var stockCategoryFilter by remember { mutableStateOf("ALL") }

    // Granular Filters for Scan Log
    var logStatusFilter by remember { mutableStateOf("ALL") }
    var logSearch by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shazim Stock Management", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Home") })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.QrCodeScanner, null) }, label = { Text("Scan") })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.Inventory, null) }, label = { Text("Stock") })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.History, null) }, label = { Text("Log") })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> {
                    val sysTotal = stockList.sumOf { it.systemStock }
                    val phyTotal = stockList.sumOf { it.physicalStock }
                    val shortQty = stockList.filter { it.difference < 0 }.sumOf { -it.difference }
                    val excessQty = stockList.filter { it.difference > 0 }.sumOf { it.difference }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("System Stock", sysTotal.toString(), Modifier.weight(1f))
                            KpiCard("Physical Stock", phyTotal.toString(), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Gross Shortage", shortQty.toString(), Modifier.weight(1f))
                            KpiCard("Excess Qty", excessQty.toString(), Modifier.weight(1f))
                        }
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Total Scans: ${scanLogs.size}", fontWeight = FontWeight.Bold)
                                Text("Matched: ${scanLogs.count { it.scanStatus == "MATCHED" }} • Manual: ${scanLogs.count { it.scanStatus == "MANUAL_ENTRY" }}")
                                Text("Duplicate: ${scanLogs.count { it.scanStatus == "DUPLICATE" }} • Not Found: ${scanLogs.count { it.scanStatus == "NOT_FOUND" }}")
                            }
                        }
                    }
                }
                1 -> ContinuousScannerScreen(
                    soundEnabled = soundEnabled,
                    vibrationEnabled = vibrationEnabled,
                    cooldownMs = cooldownMs,
                    lastStatusMessage = lastScanStatus,
                    onBarcodeScanned = { barcode ->
                        scope.launch(Dispatchers.IO) {
                            if (barcode.length < 7) {
                                dao.insertLog(ScanLog(fullBarcode = barcode, articleKey = barcode, pairQty = 0, scanStatus = "INVALID", operatorName = operatorName))
                                lastScanStatus = "INVALID: $barcode"
                                return@launch
                            }
                            if (dao.isBarcodeAlreadyScanned(barcode)) {
                                val raw7 = barcode.take(7)
                                dao.insertLog(ScanLog(fullBarcode = barcode, articleKey = "${raw7.take(3)}-${raw7.drop(3)}", pairQty = 0, scanStatus = "DUPLICATE", operatorName = operatorName))
                                lastScanStatus = "DUPLICATE: $barcode"
                                return@launch
                            }
                            val raw7 = barcode.take(7)
                            val item = dao.findByRaw(raw7)
                            if (item == null) {
                                dao.insertLog(ScanLog(fullBarcode = barcode, articleKey = "${raw7.take(3)}-${raw7.drop(3)}", pairQty = 0, scanStatus = "NOT_FOUND", operatorName = operatorName))
                                lastScanStatus = "NOT FOUND: $raw7"
                            } else {
                                dao.incrementPhysical(raw7, 1)
                                dao.insertLog(ScanLog(fullBarcode = barcode, articleKey = item.articleCode, pairQty = 1, scanStatus = "MATCHED", operatorName = operatorName))
                                lastScanStatus = "MATCHED: ${item.articleCode} (+1)"
                            }
                        }
                    },
                    onManualEntry = { article, qty ->
                        scope.launch(Dispatchers.IO) {
                            val raw = article.filter { it.isDigit() }
                            if (raw.length != 7) {
                                lastScanStatus = "INVALID: Enter 7 digits"
                                return@launch
                            }
                            val item = dao.findByRaw(raw)
                            if (item == null) {
                                dao.insertLog(ScanLog(fullBarcode = null, articleKey = raw, pairQty = 0, scanStatus = "NOT_FOUND", operatorName = operatorName))
                                lastScanStatus = "NOT FOUND: $raw"
                            } else {
                                dao.incrementPhysical(raw, qty)
                                dao.insertLog(ScanLog(fullBarcode = null, articleKey = item.articleCode, pairQty = qty, scanStatus = "MANUAL_ENTRY", operatorName = operatorName))
                                lastScanStatus = "MANUAL: ${item.articleCode} (+$qty)"
                            }
                        }
                    }
                )
                2 -> {
                    val categories = listOf("ALL") + stockList.map { it.category }.distinct().filter { it.isNotEmpty() }
                    val filtered = stockList.filter { item ->
                        (stockStatusFilter == "ALL" || item.status == stockStatusFilter) &&
                        (stockCategoryFilter == "ALL" || item.category == stockCategoryFilter) &&
                        (stockSearch.isEmpty() || item.articleCode.contains(stockSearch, true) || item.articleRaw.contains(stockSearch))
                    }
                    Column(modifier = Modifier.padding(12.dp)) {
                        OutlinedTextField(
                            value = stockSearch,
                            onValueChange = { stockSearch = it },
                            label = { Text("Search Article...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            items(listOf("ALL", "SHORT", "EXCESS", "MATCH")) { st ->
                                FilterChip(selected = stockStatusFilter == st, onClick = { stockStatusFilter = st }, label = { Text(st) })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                            items(categories) { cat ->
                                FilterChip(selected = stockCategoryFilter == cat, onClick = { stockCategoryFilter = cat }, label = { Text("Cat: $cat") })
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filtered) { item ->
                                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("${item.articleCode} (Cat ${item.category})", fontWeight = FontWeight.Bold)
                                            Text("Sys: ${item.systemStock} | Phy: ${item.physicalStock} | ৳${item.unitPrice}")
                                        }
                                        Text("${item.status} (${item.difference})", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    val filteredLogs = scanLogs.filter { log ->
                        (logStatusFilter == "ALL" || log.scanStatus == logStatusFilter) &&
                        (logSearch.isEmpty() || log.articleKey.contains(logSearch, true) || log.operatorName.contains(logSearch, true))
                    }
                    Column(modifier = Modifier.padding(12.dp)) {
                        OutlinedTextField(
                            value = logSearch,
                            onValueChange = { logSearch = it },
                            label = { Text("Filter by Article or Operator...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            items(listOf("ALL", "MATCHED", "MANUAL_ENTRY", "DUPLICATE", "NOT_FOUND", "INVALID")) { st ->
                                FilterChip(selected = logStatusFilter == st, onClick = { logStatusFilter = st }, label = { Text(st) })
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredLogs) { log ->
                                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("${log.articleKey} (${log.pairQty} Pair)", fontWeight = FontWeight.Bold)
                                            Text("Op: ${log.operatorName}")
                                        }
                                        Text(log.scanStatus, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> SettingsScreen(
                    operatorName = operatorName,
                    onOperatorChange = { operatorName = it },
                    soundEnabled = soundEnabled,
                    onSoundChange = { soundEnabled = it },
                    vibrationEnabled = vibrationEnabled,
                    onVibrationChange = { vibrationEnabled = it },
                    cooldownMs = cooldownMs,
                    onCooldownChange = { cooldownMs = it },
                    importStatus = importStatus,
                    onImportFile = { uri, name ->
                        scope.launch(Dispatchers.IO) {
                            val items = FileImporter.importFromUri(context, uri, name)
                            if (items.isNotEmpty()) {
                                dao.insertAll(items)
                                withContext(Dispatchers.Main) {
                                    importStatus = "সফলভাবে ${items.size}টি আর্টিকেল ইমপোর্ট হয়েছে ($name)!"
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    importStatus = "ফাইল থেকে কোনো বৈধ আর্টিকেল পাওয়া যায়নি।"
                                }
                            }
                        }
                    },
                    onClearAll = {
                        scope.launch(Dispatchers.IO) {
                            dao.clearStock()
                            dao.clearLogs()
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun KpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        }
    }
}
