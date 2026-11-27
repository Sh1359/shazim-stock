package com.shazim.stockmanagement.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    operatorName: String,
    onOperatorChange: (String) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    cooldownMs: Long,
    onCooldownChange: (Long) -> Unit,
    onImportFile: (Uri, String) -> Unit,
    onClearAll: () -> Unit,
    importStatus: String
) {
    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var fileName = "stock.csv"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) {
                    fileName = cursor.getString(idx)
                }
            }
            onImportFile(uri, fileName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Data Import Card (CSV / XLSM / XLSX)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Import Stock Data (CSV / XLSM / XLSX)", fontWeight = FontWeight.Bold)
                Text(
                    "আপনার Excel (.xlsm / .xlsx) অথবা CSV ফাইল সিলেক্ট করে সরাসরি অ্যাপে স্টক আপলোড করুন।",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = {
                        filePicker.launch(
                            arrayOf(
                                "text/csv",
                                "text/comma-separated-values",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel.sheet.macroEnabled.12",
                                "*/*"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Upload CSV / XLSM File")
                }
                if (importStatus.isNotEmpty()) {
                    Text(importStatus, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Scanner & Operator Settings
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Scanner & Operator Settings", fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = operatorName,
                    onValueChange = onOperatorChange,
                    label = { Text("Active Operator Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scan Beep Sound")
                    Switch(checked = soundEnabled, onCheckedChange = onSoundChange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Scan Vibration")
                    Switch(checked = vibrationEnabled, onCheckedChange = onVibrationChange)
                }

                Text("Continuous Scan Cooldown: ${cooldownMs} ms")
                Slider(
                    value = cooldownMs.toFloat(),
                    onValueChange = { onCooldownChange(it.toLong()) },
                    valueRange = 500f..3000f
                )
            }
        }

        OutlinedButton(
            onClick = onClearAll,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Reset / Clear All Stock & Logs")
        }
    }
}
