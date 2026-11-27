package com.zeni.app.domain.model

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    CARD("Card"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other"),
    ;

    companion object {
        /**
         * Backups accept both display labels and enum names, so loading an edited
         * transaction must resolve both spellings to avoid silently changing it to OTHER.
         */
        fun from(value: String): PaymentMethod = entries.firstOrNull {
            it.label.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
        } ?: OTHER
    }
}
