package com.zeni.app.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeni.app.core.util.CategoryIcons
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.theme.expenseContainer

/** Reusable circular category badge used by the form and the history list. */
@Composable
fun CategoryIcon(
    icon: String,
    type: TransactionType,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (type == TransactionType.INCOME) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.expenseContainer
    }
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = CategoryIcons.glyph(icon),
                fontSize = 20.sp,
                // The adjacent category name already conveys this to screen readers.
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}
