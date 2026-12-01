package com.example.model

import android.graphics.Bitmap

enum class PrinterWidth(val mm: Int, val chars: Int, val label: String) {
    MM58(58, 32, "58mm (Compact)"),
    MM80(80, 48, "80mm (Standard POS)");

    override fun toString(): String = label
}

enum class InvoiceLanguage(val label: String) {
    ENGLISH("English"),
    ARABIC("Arabic (العربية)")
}

data class LineItem(
    val id: String,
    val name: String,
    val quantity: Int = 1,
    val unitPrice: Double = 0.0
) {
    val total: Double
        get() = quantity * unitPrice
}

data class InvoiceData(
    val storeName: String = "COFFEE & CO.",
    val storeTagline: String = "Artisanal Roastery & Cafe",
    val storePhone: String = "+1 (555) 019-2834",
    val invoiceNo: String = "INV-1042",
    val date: String = "",
    val customerName: String = "Alex Morgan",
    val items: List<LineItem> = listOf(
        LineItem("1", "Caramel Macchiato", 2, 4.75),
        LineItem("2", "Almond Croissant", 1, 3.85),
        LineItem("3", "Avocado Sourdough", 1, 9.50)
    ),
    val taxRatePercent: Double = 8.0,
    val footerMessage: String = "Thank you for visiting! Have a wonderful day.",
    val logoBitmap: Bitmap? = null,
    // Invoice Design & Layout Customization Options
    val showStoreTagline: Boolean = true,
    val showStorePhone: Boolean = true,
    val showCustomerName: Boolean = true,
    val showTax: Boolean = true,
    val showFooter: Boolean = true,
    val dividerChar: Char = '-',
    val invoiceLanguage: InvoiceLanguage = InvoiceLanguage.ENGLISH
) {
    val subtotal: Double
        get() = items.sumOf { it.total }

    val taxAmount: Double
        get() = if (showTax) subtotal * (taxRatePercent / 100.0) else 0.0

    val grandTotal: Double
        get() = subtotal + taxAmount
}
