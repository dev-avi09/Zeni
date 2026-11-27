package com.zeni.app.data.local.converter

import androidx.room.TypeConverter
import com.zeni.app.domain.model.TransactionType

class Converters {

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name
}
