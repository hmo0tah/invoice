package com.example.printer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import com.example.model.InvoiceData
import com.example.model.InvoiceLanguage
import com.example.model.PrinterWidth
import java.io.ByteArrayOutputStream
import java.util.Locale

object EscPosHelper {

    fun formatCurrency(amount: Double): String {
        return String.format(Locale.US, "$%.2f", amount)
    }

    /** Returns true if the text contains any Arabic Unicode characters. */
    fun containsArabic(text: String): Boolean = text.any { it in '\u0600'..'\u06FF' }

    fun center(text: String, width: Int): String {
        val trimmed = text.take(width)
        val pad = (width - trimmed.length).coerceAtLeast(0)
        val leftPad = pad / 2
        val rightPad = pad - leftPad
        return " ".repeat(leftPad) + trimmed + " ".repeat(rightPad)
    }

    fun left(text: String, width: Int): String {
        return text.take(width).padEnd(width, ' ')
    }

    fun right(text: String, width: Int): String {
        return text.take(width).padStart(width, ' ')
    }

    fun divider(width: Int, char: Char = '-'): String {
        return char.toString().repeat(width)
    }

    /**
     * Builds plain text string representation of the receipt (for UI Preview & Sharing)
     */
    fun buildReceiptText(invoice: InvoiceData, width: PrinterWidth): String {
        val totalChars = width.chars
        val sb = StringBuilder()
        val divChar = invoice.dividerChar
        val isArabic = invoice.invoiceLanguage == InvoiceLanguage.ARABIC

        // For Arabic receipts, text columns align to the right (RTL reading order)
        val alignText: (String, Int) -> String = if (isArabic) { text, width -> right(text, width) } else { text, width -> left(text, width) }

        val invLabel = if (isArabic) "فاتورة: " else "Invoice: "
        val dateLabel = if (isArabic) "التاريخ : " else "Date   : "
        val clientLabel = if (isArabic) "العميل : " else "Client : "
        val itemHeader = if (isArabic) "الصنف" else "ITEM"
        val qtyHeader = if (isArabic) "الكمية" else "QTY"
        val priceHeader = if (isArabic) "السعر" else "PRICE"
        val subtotalLabel = if (isArabic) "المجموع الفرعي:" else "Subtotal:"
        val totalLabel = if (isArabic) "الإجمالي المستحق:" else "TOTAL DUE:"
        val noItemsText = if (isArabic) "(لا توجد أصناف)" else "(No items added)"

        // Header
        sb.append(center(invoice.storeName.uppercase(), totalChars)).append("\n")
        if (invoice.showStoreTagline && invoice.storeTagline.isNotBlank()) {
            sb.append(center(invoice.storeTagline, totalChars)).append("\n")
        }
        if (invoice.showStorePhone && invoice.storePhone.isNotBlank()) {
            sb.append(center(invoice.storePhone, totalChars)).append("\n")
        }
        sb.append(divider(totalChars, '=')).append("\n")

        // Invoice Meta
        sb.append(alignText("$invLabel${invoice.invoiceNo}", totalChars)).append("\n")
        sb.append(alignText("$dateLabel${invoice.date}", totalChars)).append("\n")
        if (invoice.showCustomerName && invoice.customerName.isNotBlank()) {
            sb.append(alignText("$clientLabel${invoice.customerName}", totalChars)).append("\n")
        }
        sb.append(divider(totalChars, divChar)).append("\n")

        // Table Column Sizing
        val priceWidth = 9
        val qtyWidth = 5
        val itemWidth = (totalChars - priceWidth - qtyWidth).coerceAtLeast(8)

        sb.append(alignText(itemHeader, itemWidth))
            .append(center(qtyHeader, qtyWidth))
            .append(right(priceHeader, priceWidth))
            .append("\n")
        sb.append(divider(totalChars, divChar)).append("\n")

        if (invoice.items.isEmpty()) {
            sb.append(center(noItemsText, totalChars)).append("\n")
        } else {
            for (item in invoice.items) {
                val itemName = if (item.name.length > itemWidth) {
                    item.name.take(itemWidth - 1) + "…"
                } else {
                    item.name
                }
                sb.append(alignText(itemName, itemWidth))
                    .append(center(item.quantity.toString(), qtyWidth))
                    .append(right(formatCurrency(item.total), priceWidth))
                    .append("\n")
            }
        }

        sb.append(divider(totalChars, divChar)).append("\n")

        // Subtotal & Tax
        val labelWidth = totalChars - 10
        sb.append(alignText(subtotalLabel, labelWidth))
            .append(right(formatCurrency(invoice.subtotal), 10))
            .append("\n")

        if (invoice.showTax && invoice.taxRatePercent > 0) {
            val taxLabel = if (isArabic) {
                String.format(Locale.US, "الضريبة (%.1f%%):", invoice.taxRatePercent)
            } else {
                String.format(Locale.US, "Tax (%.1f%%):", invoice.taxRatePercent)
            }
            sb.append(alignText(taxLabel, labelWidth))
                .append(right(formatCurrency(invoice.taxAmount), 10))
                .append("\n")
        }

        sb.append(divider(totalChars, '=')).append("\n")

        // Grand Total
        sb.append(alignText(totalLabel, labelWidth))
            .append(right(formatCurrency(invoice.grandTotal), 10))
            .append("\n")
        sb.append(divider(totalChars, '=')).append("\n")

        // Footer
        if (invoice.showFooter && invoice.footerMessage.isNotBlank()) {
            sb.append("\n").append(center(invoice.footerMessage, totalChars)).append("\n")
        }

        return sb.toString()
    }

    /**
     * Builds raw ESC/POS command byte stream for Bluetooth transmission
     */
    fun buildEscPosBytes(invoice: InvoiceData, width: PrinterWidth): ByteArray {
        val stream = ByteArrayOutputStream()

        // 1. ESC @ (Initialize printer)
        stream.write(byteArrayOf(0x1B, 0x40))

        // Select code page 437 (US/ASCII) — Woosim WSP-i350 does NOT support UTF-8 text.
        // ESC t 0 = Code page 437
        stream.write(byteArrayOf(0x1B, 0x74, 0x00))

        // 2. Print Logo if attached
        invoice.logoBitmap?.let { logo ->
            val logoBytes = convertBitmapToRaster(logo, width.mm)
            stream.write(logoBytes)
            stream.write(byteArrayOf(0x0A)) // Line feed
        }

        // 3. Store Name (Centered, Double Height/Width if supported, Bold)
        // ESC a 1 (Center alignment)
        stream.write(byteArrayOf(0x1B, 0x61, 0x01))
        // ESC E 1 (Bold ON)
        stream.write(byteArrayOf(0x1B, 0x45, 0x01))
        // GS ! 0x11 (Double height & width)
        stream.write(byteArrayOf(0x1D, 0x21, 0x11))
        stream.write("${invoice.storeName}\n".toByteArray(Charsets.ISO_8859_1))

        // Reset text size to normal: GS ! 0x00
        stream.write(byteArrayOf(0x1D, 0x21, 0x00))
        // Bold OFF: ESC E 0
        stream.write(byteArrayOf(0x1B, 0x45, 0x00))

        // Store tagline & phone
        if (invoice.showStoreTagline && invoice.storeTagline.isNotBlank()) {
            stream.write("${invoice.storeTagline}\n".toByteArray(Charsets.ISO_8859_1))
        }
        if (invoice.showStorePhone && invoice.storePhone.isNotBlank()) {
            stream.write("${invoice.storePhone}\n".toByteArray(Charsets.ISO_8859_1))
        }

        // Reset alignment to Left: ESC a 0
        stream.write(byteArrayOf(0x1B, 0x61, 0x00))

        // 4. Receipt Body text generated via buildReceiptText
        // Encode in ISO-8859-1 (single-byte, compatible with ESC/POS code page 437/850 for basic Latin).
        // Arabic text is NOT printed via this path — it uses the bitmap path in InvoicePrinterScreen.
        val fullText = buildReceiptText(invoice, width)
        val textBytes = fullText.toByteArray(Charsets.ISO_8859_1)
        stream.write(textBytes)

        // 5. Feed 4 lines to clear physical cutter position
        stream.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A))

        // 6. GS V 0 (Paper Cut)
        stream.write(byteArrayOf(0x1D, 0x56, 0x00))

        return stream.toByteArray()
    }

    /**
     * Converts a Bitmap into ESC/POS monochrome raster format (GS v 0)
     */
    fun convertBitmapToRaster(source: Bitmap, printerWidthMm: Int): ByteArray {
        val targetWidth = if (printerWidthMm == 80) 512 else 384
        val aspect = source.height.toFloat() / source.width.toFloat().coerceAtLeast(1f)
        val targetHeight = (targetWidth * aspect).toInt().coerceIn(1, 240)

        val scaled = Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
        val widthBytes = (targetWidth + 7) / 8

        val output = ByteArrayOutputStream()
        // Center alignment: ESC a 1
        output.write(byteArrayOf(0x1B, 0x61, 0x01))

        // GS v 0 m xL xH yL yH
        val xL = (widthBytes % 256).toByte()
        val xH = (widthBytes / 256).toByte()
        val yL = (targetHeight % 256).toByte()
        val yH = (targetHeight / 256).toByte()

        output.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00, xL, xH, yL, yH))

        for (y in 0 until targetHeight) {
            for (xByte in 0 until widthBytes) {
                var byteVal = 0
                for (b in 0 until 8) {
                    val x = xByte * 8 + b
                    if (x < targetWidth) {
                        val pixel = scaled.getPixel(x, y)
                        val r = Color.red(pixel)
                        val g = Color.green(pixel)
                        val bVal = Color.blue(pixel)
                        // Luminance formula
                        val luminance = (0.299 * r + 0.587 * g + 0.114 * bVal).toInt()
                        if (luminance < 128) {
                            byteVal = byteVal or (1 shl (7 - b))
                        }
                    }
                }
                output.write(byteVal)
            }
        }

        // Reset alignment to left: ESC a 0
        output.write(byteArrayOf(0x1B, 0x61, 0x00))
        return output.toByteArray()
    }

    /**
     * Renders entire invoice text into a high-resolution monochrome bitmap (Perfect for Arabic, Persian, Emojis, and Logos)
     */
    fun renderReceiptBitmap(invoice: InvoiceData, width: PrinterWidth): Bitmap {
        val text = buildReceiptText(invoice, width)
        val targetWidth = if (width.mm == 80) 512 else 384
        val isArabic = invoice.invoiceLanguage == InvoiceLanguage.ARABIC || containsArabic(text)

        val textPaint = android.text.TextPaint().apply {
            isAntiAlias = true
            textSize = 20f
            color = Color.BLACK
            // Use DEFAULT for Arabic so the system can fall back to fonts with Arabic glyphs.
            // MONOSPACE often lacks Arabic characters, causing tofu boxes / weird symbols.
            typeface = if (isArabic) Typeface.DEFAULT else Typeface.MONOSPACE
        }

        val layoutAlignment = if (isArabic) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val textDirection = if (isArabic) android.text.TextDirectionHeuristics.RTL else android.text.TextDirectionHeuristics.ANYRTL_LTR

        val staticLayout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, textPaint, targetWidth)
                .setAlignment(layoutAlignment)
                .setTextDirection(textDirection)
                .setLineSpacing(0f, 1.2f)
                .setIncludePad(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(
                text,
                textPaint,
                targetWidth,
                layoutAlignment,
                1.2f,
                0f,
                true
            )
        }

        val height = staticLayout.height + 60
        val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        var topOffset = 10f
        invoice.logoBitmap?.let { logo ->
            val logoAspect = logo.height.toFloat() / logo.width.toFloat().coerceAtLeast(1f)
            val logoH = (targetWidth * 0.5f * logoAspect).toInt().coerceIn(20, 200)
            val scaledLogo = Bitmap.createScaledBitmap(logo, (targetWidth * 0.5f).toInt(), logoH, true)
            val leftPos = (targetWidth - scaledLogo.width) / 2f
            canvas.drawBitmap(scaledLogo, leftPos, topOffset, null)
            topOffset += logoH + 15f
        }

        canvas.save()
        canvas.translate(0f, topOffset)
        staticLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }
}
