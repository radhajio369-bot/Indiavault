package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val inrFormatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
private val dateTimeFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
private val shortTimeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
private val dateKeyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

fun formatInr(amount: Double): String = inrFormatter.format(amount)

fun formatUsdt(amount: Double): String = String.format(Locale.US, "%.2f USDT", amount)

fun formatDateTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Just now"
    return dateTimeFormatter.format(date)
}

fun formatShortTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Now"
    return shortTimeFormatter.format(date)
}

fun todayDateKey(): String = dateKeyFormatter.format(Date())

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

fun generateReferralCode(name: String, uid: String): String {
    val prefix = name.uppercase(Locale.US).filter { it in 'A'..'Z' }.take(4).padEnd(3, 'V')
    val suffix = uid.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }.takeLast(4)
    return (prefix + suffix).take(10)
}

/**
 * Generates a deterministic 21x21 QR-style visual matrix with standard finder patterns
 * derived from the wallet address or UPI string when an admin hasn't uploaded a custom QR photo.
 */
fun generateQrMatrix(seed: String, size: Int = 21): Array<BooleanArray> {
    val grid = Array(size) { BooleanArray(size) }

    fun drawFinder(row: Int, col: Int) {
        for (r in 0 until 7) {
            for (c in 0 until 7) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val center = r in 2..4 && c in 2..4
                grid[row + r][col + c] = border || center
            }
        }
    }

    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)

    for (i in 8 until size - 8) {
        grid[6][i] = i % 2 == 0
        grid[i][6] = i % 2 == 0
    }

    val bytes = seed.ifBlank { "indivault-qr" }.toByteArray()
    var hash = 0x5A3C19L
    for (r in 0 until size) {
        for (c in 0 until size) {
            val inTopLeft = r < 8 && c < 8
            val inTopRight = r < 8 && c >= size - 8
            val inBottomLeft = r >= size - 8 && c < 8
            if (inTopLeft || inTopRight || inBottomLeft || r == 6 || c == 6) continue

            val b = bytes[abs(r * size + c) % bytes.size].toLong() and 0xFFL
            hash = (hash * 31L + b + r * 17L + c * 13L) and 0x7FFFFFFFL
            grid[r][c] = (hash % 3L != 0L)
        }
    }
    return grid
}
