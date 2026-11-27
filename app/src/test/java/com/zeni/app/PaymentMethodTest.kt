package com.zeni.app

import com.zeni.app.backup.BACKUP_FORMAT_VERSION
import com.zeni.app.backup.BackupCategory
import com.zeni.app.backup.BackupData
import com.zeni.app.backup.BackupJson
import com.zeni.app.backup.BackupPreferences
import com.zeni.app.backup.BackupTransaction
import com.zeni.app.backup.ZeniBackup
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.TransactionType
import org.junit.Test
import kotlin.test.assertEquals

class PaymentMethodTest {

    @Test
    fun fromResolvesDisplayLabelsAndEnumNamesCaseInsensitively() {
        assertEquals(PaymentMethod.CASH, PaymentMethod.from("Cash"))
        assertEquals(PaymentMethod.CASH, PaymentMethod.from("cash"))
        assertEquals(PaymentMethod.UPI, PaymentMethod.from("UPI"))
        assertEquals(PaymentMethod.UPI, PaymentMethod.from("upi"))
        assertEquals(PaymentMethod.CARD, PaymentMethod.from("Card"))
        assertEquals(PaymentMethod.CARD, PaymentMethod.from("CARD"))
        assertEquals(PaymentMethod.BANK_TRANSFER, PaymentMethod.from("Bank Transfer"))
        assertEquals(PaymentMethod.BANK_TRANSFER, PaymentMethod.from("BANK_TRANSFER"))
        assertEquals(PaymentMethod.BANK_TRANSFER, PaymentMethod.from("bank_transfer"))
        assertEquals(PaymentMethod.OTHER, PaymentMethod.from("Other"))
        assertEquals(PaymentMethod.OTHER, PaymentMethod.from("OTHER"))
    }

    @Test
    fun everyPaymentMethodRoundTripsThroughLabelAndName() {
        PaymentMethod.entries.forEach { method ->
            assertEquals(method, PaymentMethod.from(method.label))
            assertEquals(method, PaymentMethod.from(method.name))
        }
    }

    @Test
    fun unknownPaymentMethodFallsBackToOther() {
        assertEquals(PaymentMethod.OTHER, PaymentMethod.from(""))
        assertEquals(PaymentMethod.OTHER, PaymentMethod.from("Crypto"))
        assertEquals(PaymentMethod.OTHER, PaymentMethod.from("  "))
    }

    @Test
    fun enumNamePaymentMethodInBackupIsNotDowngradedOnLoad() {
        val backup = ZeniBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAtMillis = 1_700_000_000_000L,
            preferences = BackupPreferences(null),
            data = BackupData(
                categories = listOf(
                    BackupCategory(
                        id = 1L,
                        name = "Salary",
                        icon = "wallet",
                        type = TransactionType.INCOME,
                        isDefault = true,
                        isArchived = false,
                    ),
                ),
                budgets = emptyList(),
                transactions = listOf(
                    BackupTransaction(
                        id = 2L,
                        amount = 1_000L,
                        type = TransactionType.INCOME,
                        categoryId = 1L,
                        description = "Salary",
                        date = 1_000L,
                        paymentMethod = PaymentMethod.BANK_TRANSFER.name,
                        createdAt = 1_000L,
                        updatedAt = 1_000L,
                    ),
                ),
            ),
        )

        val parsed = BackupJson.parse(BackupJson.serialize(backup))

        assertEquals(
            PaymentMethod.BANK_TRANSFER,
            PaymentMethod.from(parsed.data.transactions.single().paymentMethod),
        )
    }
}
