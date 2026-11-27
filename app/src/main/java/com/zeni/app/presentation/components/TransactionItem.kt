package com.zeni.app.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income

@Composable
fun TransactionItem(
    transaction: Transaction,
    category: Category?,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val categoryName = category?.name ?: stringResource(R.string.uncategorised)
    val amountColor = if (isIncome) {
        MaterialTheme.colorScheme.income
    } else {
        MaterialTheme.colorScheme.expense
    }
    val amountPrefix = if (isIncome) "+" else "\u2212"

    ListItem(
        headlineContent = { Text(text = categoryName) },
        supportingContent = {
            Column {
                if (transaction.description.isNotBlank() && transaction.description != categoryName) {
                    Text(text = transaction.description)
                }
                Text(
                    text = Formatters.formatDate(transaction.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        leadingContent = {
            CategoryIcon(
                icon = category?.icon.orEmpty(),
                type = transaction.type,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = amountPrefix + Formatters.formatCurrency(transaction.amount),
                        style = MaterialTheme.typography.titleMedium,
                        color = amountColor,
                        textAlign = TextAlign.End,
                    )
                    Text(
                        text = PaymentMethod.from(transaction.paymentMethod).label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.delete_transaction),
                        )
                    }
                }
            }
        },
        modifier = modifier
            .clickable(onClick = onClick, onClickLabel = stringResource(R.string.edit_transaction))
            .padding(end = 4.dp),
    )
}
