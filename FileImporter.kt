package com.shazim.stockmanagement.data

import android.content.Context
import android.net.Uri
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.BufferedReader
import java.io.InputStreamReader

object FileImporter {

    fun importFromUri(context: Context, uri: Uri, fileName: String): List<StockItem> {
        val lower = fileName.lowercase()
        return if (lower.endsWith(".xlsx") || lower.endsWith(".xlsm")) {
            importExcel(context, uri)
        } else {
            importCsv(context, uri)
        }
    }

    private fun importCsv(context: Context, uri: Uri): List<StockItem> {
        val items = mutableListOf<StockItem>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).useLines { lines ->
                lines.forEach { line ->
                    val cols = line.split(",")
                    if (cols.size >= 6) {
                        val article = cols[1].trim()
                        val raw = article.replace("-", "")
                        if (raw.length == 7 && raw.all { it.isDigit() }) {
                            val cat = cols[2].trim()
                            val price = cols[3].trim().toDoubleOrNull() ?: 0.0
                            val sys = cols[4].trim().toIntOrNull() ?: 0
                            val phy = cols[5].trim().toIntOrNull() ?: 0
                            items.add(StockItem(raw, article, cat, price, sys, phy))
                        }
                    }
                }
            }
        }
        return items
    }

    private fun importExcel(context: Context, uri: Uri): List<StockItem> {
        val items = mutableListOf<StockItem>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val workbook = WorkbookFactory.create(stream)
            val sheet = workbook.getSheet("Stock Taking") ?: workbook.getSheetAt(0)
            for (row in sheet) {
                val article = row.getCell(1)?.toString()?.trim() ?: continue
                val raw = article.replace("-", "")
                if (raw.length == 7 && raw.all { it.isDigit() }) {
                    val cat = row.getCell(2)?.toString()?.trim() ?: ""
                    val price = row.getCell(3)?.numericCellValue ?: 0.0
                    val sys = row.getCell(4)?.numericCellValue?.toInt() ?: 0
                    val phy = row.getCell(5)?.numericCellValue?.toInt() ?: 0
                    items.add(StockItem(raw, article, cat, price, sys, phy))
                }
            }
            workbook.close()
        }
        return items
    }
}
