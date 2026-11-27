package com.zeni.app.backup

import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.TransactionType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

class BackupValidationException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Strict reader/writer for Zeni's manual backup format.
 *
 * The JSON is built and parsed element by element instead of via reflection so every
 * known field is validated explicitly. Unknown fields are ignored, but any known field
 * that is missing, malformed, out of range or contradictory rejects the whole backup.
 */
object BackupJson {

    private val allowedPaymentMethods: Set<String> = PaymentMethod.entries
        .flatMap { listOf(it.label, it.name) }
        .toSet()

    fun serialize(backup: ZeniBackup): String {
        val openingBalance: JsonElement = backup.preferences.openingBalancePaise
            ?.let { JsonPrimitive(it) }
            ?: JsonNull
        return JsonObject(
            mapOf(
                "formatVersion" to JsonPrimitive(backup.formatVersion),
                "exportedAtMillis" to JsonPrimitive(backup.exportedAtMillis),
                "preferences" to JsonObject(mapOf("openingBalancePaise" to openingBalance)),
                "categories" to JsonArray(backup.data.categories.map(::categoryJson)),
                "budgets" to JsonArray(backup.data.budgets.map(::budgetJson)),
                "transactions" to JsonArray(backup.data.transactions.map(::transactionJson)),
            ),
        ).toString()
    }

    fun parse(rawJson: String): ZeniBackup {
        if (rawJson.isBlank()) {
            throw BackupValidationException("Backup file is empty.")
        }

        val root = try {
            Json.parseToJsonElement(rawJson)
        } catch (error: SerializationException) {
            throw BackupValidationException("Backup file is corrupted or not valid JSON.", error)
        }

        require(root is JsonObject) {
            throw BackupValidationException("Backup file must contain a JSON object.")
        }

        val formatVersion = root.requireInt("formatVersion")
        if (formatVersion != BACKUP_FORMAT_VERSION) {
            throw BackupValidationException(
                "Unsupported backup version $formatVersion. Zeni supports version $BACKUP_FORMAT_VERSION only.",
            )
        }

        val exportedAtMillis = root.requireLong("exportedAtMillis")
        require(exportedAtMillis >= 0) {
            throw BackupValidationException("Export timestamp must not be negative.")
        }

        val preferencesObject = root.requireObject("preferences")
        val openingBalancePaise = preferencesObject.requireNullableLong(
            name = "openingBalancePaise",
            path = "preferences.openingBalancePaise",
        )
        require(openingBalancePaise == null || openingBalancePaise >= 0) {
            throw BackupValidationException("Opening balance must not be negative.")
        }

        val categories = parseCategories(root.requireArray("categories"))
        val budgets = parseBudgets(root.requireArray("budgets"))
        val transactions = parseTransactions(root.requireArray("transactions"))

        validateDuplicates(categories, budgets, transactions)
        validateReferences(categories, budgets, transactions)

        return ZeniBackup(
            formatVersion = formatVersion,
            exportedAtMillis = exportedAtMillis,
            preferences = BackupPreferences(openingBalancePaise),
            data = BackupData(categories, budgets, transactions),
        )
    }

    private fun categoryJson(category: BackupCategory) = JsonObject(
        mapOf(
            "id" to JsonPrimitive(category.id),
            "name" to JsonPrimitive(category.name),
            "icon" to JsonPrimitive(category.icon),
            "type" to JsonPrimitive(category.type.name),
            "isDefault" to JsonPrimitive(category.isDefault),
            "isArchived" to JsonPrimitive(category.isArchived),
        ),
    )

    private fun budgetJson(budget: BackupBudget) = JsonObject(
        mapOf(
            "id" to JsonPrimitive(budget.id),
            "categoryId" to JsonPrimitive(budget.categoryId),
            "amount" to JsonPrimitive(budget.amount),
            "month" to JsonPrimitive(budget.month),
            "year" to JsonPrimitive(budget.year),
        ),
    )

    private fun transactionJson(transaction: BackupTransaction) = JsonObject(
        mapOf(
            "id" to JsonPrimitive(transaction.id),
            "amount" to JsonPrimitive(transaction.amount),
            "type" to JsonPrimitive(transaction.type.name),
            "categoryId" to JsonPrimitive(transaction.categoryId),
            "description" to JsonPrimitive(transaction.description),
            "date" to JsonPrimitive(transaction.date),
            "paymentMethod" to JsonPrimitive(transaction.paymentMethod),
            "createdAt" to JsonPrimitive(transaction.createdAt),
            "updatedAt" to JsonPrimitive(transaction.updatedAt),
        ),
    )

    private fun parseCategories(array: JsonArray): List<BackupCategory> =
        array.mapIndexed { index, element ->
            val path = "categories[$index]"
            val obj = element.asObject(path)
            val category = BackupCategory(
                id = obj.requirePositiveId("id", path),
                name = obj.requireNonBlankString("name", path),
                icon = obj.requireNonBlankString("icon", path),
                type = obj.requireTransactionType("type", path),
                isDefault = obj.requireBoolean("isDefault", path),
                isArchived = obj.requireBoolean("isArchived", path),
            )
            category
        }

    private fun parseBudgets(array: JsonArray): List<BackupBudget> =
        array.mapIndexed { index, element ->
            val path = "budgets[$index]"
            val obj = element.asObject(path)
            val budget = BackupBudget(
                id = obj.requirePositiveId("id", path),
                categoryId = obj.requirePositiveId("categoryId", path),
                amount = obj.requireLong("amount", path),
                month = obj.requireInt("month", path),
                year = obj.requireInt("year", path),
            )
            require(budget.amount >= 0) {
                throw BackupValidationException("Budget ${budget.id} has a negative amount.")
            }
            require(budget.month in 1..12) {
                throw BackupValidationException("Budget ${budget.id} has an invalid month: ${budget.month}.")
            }
            require(budget.year > 0) {
                throw BackupValidationException("Budget ${budget.id} has an invalid year: ${budget.year}.")
            }
            budget
        }

    private fun parseTransactions(array: JsonArray): List<BackupTransaction> =
        array.mapIndexed { index, element ->
            val path = "transactions[$index]"
            val obj = element.asObject(path)
            val transaction = BackupTransaction(
                id = obj.requirePositiveId("id", path),
                amount = obj.requireLong("amount", path),
                type = obj.requireTransactionType("type", path),
                categoryId = obj.requirePositiveId("categoryId", path),
                description = obj.requireNonBlankString("description", path),
                date = obj.requireLong("date", path),
                paymentMethod = obj.requireString("paymentMethod", path),
                createdAt = obj.requireLong("createdAt", path),
                updatedAt = obj.requireLong("updatedAt", path),
            )
            require(transaction.amount > 0) {
                throw BackupValidationException(
                    "Transaction ${transaction.id} must have an amount greater than zero.",
                )
            }
            require(transaction.date >= 0) {
                throw BackupValidationException("Transaction ${transaction.id} has an invalid date.")
            }
            require(transaction.createdAt >= 0 && transaction.updatedAt >= 0) {
                throw BackupValidationException("Transaction ${transaction.id} has invalid timestamps.")
            }
            require(transaction.paymentMethod in allowedPaymentMethods) {
                throw BackupValidationException(
                    "Transaction ${transaction.id} has an invalid payment method: ${transaction.paymentMethod}.",
                )
            }
            transaction
        }

    private fun validateDuplicates(
        categories: List<BackupCategory>,
        budgets: List<BackupBudget>,
        transactions: List<BackupTransaction>,
    ) {
        requireUniqueIds(categories.map { it.id }, "category")
        requireUniqueIds(budgets.map { it.id }, "budget")
        requireUniqueIds(transactions.map { it.id }, "transaction")

        val categoryNames = HashSet<Pair<String, TransactionType>>()
        categories.forEach { category ->
            require(categoryNames.add(category.name to category.type)) {
                throw BackupValidationException(
                    "Duplicate category name for type ${category.type}: ${category.name}.",
                )
            }
        }

        val budgetPeriods = HashSet<Triple<Long, Int, Int>>()
        budgets.forEach { budget ->
            require(budgetPeriods.add(Triple(budget.categoryId, budget.month, budget.year))) {
                throw BackupValidationException(
                    "Duplicate budget for category ${budget.categoryId} in ${budget.month}/${budget.year}.",
                )
            }
        }
    }

    private fun validateReferences(
        categories: List<BackupCategory>,
        budgets: List<BackupBudget>,
        transactions: List<BackupTransaction>,
    ) {
        val categoryById = categories.associateBy { it.id }

        budgets.forEach { budget ->
            require(budget.categoryId in categoryById) {
                throw BackupValidationException(
                    "Budget ${budget.id} references missing category ${budget.categoryId}.",
                )
            }
        }

        transactions.forEach { transaction ->
            val category = categoryById[transaction.categoryId]
                ?: throw BackupValidationException(
                    "Transaction ${transaction.id} references missing category ${transaction.categoryId}.",
                )
            require(category.type == transaction.type) {
                throw BackupValidationException(
                    "Transaction ${transaction.id} type does not match category ${category.id}.",
                )
            }
        }
    }

    private fun requireUniqueIds(ids: List<Long>, label: String) {
        val seen = HashSet<Long>()
        ids.forEach { id ->
            require(seen.add(id)) {
                throw BackupValidationException("Duplicate $label identifier: $id.")
            }
        }
    }

    private fun JsonElement.asObject(path: String): JsonObject =
        this as? JsonObject ?: throw BackupValidationException("$path must be a JSON object.")

    private fun JsonObject.requireField(name: String, path: String = name): JsonElement =
        this[name] ?: throw BackupValidationException("Missing required field: $path.")

    private fun JsonObject.requireObject(name: String, path: String = name): JsonObject =
        requireField(name, path).asObject(path)

    private fun JsonObject.requireArray(name: String, path: String = name): JsonArray =
        requireField(name, path) as? JsonArray
            ?: throw BackupValidationException("$path must be an array.")

    private fun JsonObject.requireString(name: String, path: String = name): String {
        val primitive = requireField(name, path) as? JsonPrimitive
            ?: throw BackupValidationException("$path must be a string.")
        require(primitive.isString) {
            throw BackupValidationException("$path must be a string.")
        }
        return primitive.content
    }

    private fun JsonObject.requireNonBlankString(name: String, path: String = name): String {
        val value = requireString(name, path)
        require(value.isNotBlank()) {
            throw BackupValidationException("$path must not be blank.")
        }
        return value
    }

    private fun JsonObject.requireInt(name: String, path: String = name): Int {
        val primitive = requireField(name, path).asNumber(path)
        return primitive.intOrNull
            ?: throw BackupValidationException("$path must be a whole number.")
    }

    private fun JsonObject.requireLong(name: String, path: String = name): Long {
        val primitive = requireField(name, path).asNumber(path)
        return primitive.longOrNull
            ?: throw BackupValidationException("$path must be a whole number.")
    }

    private fun JsonObject.requireNullableLong(name: String, path: String = name): Long? {
        val element = requireField(name, path)
        if (element is JsonNull) return null
        return element.asNumber(path).longOrNull
            ?: throw BackupValidationException("$path must be a whole number or null.")
    }

    private fun JsonObject.requireBoolean(name: String, path: String = name): Boolean {
        val primitive = requireField(name, path) as? JsonPrimitive
            ?: throw BackupValidationException("$path must be true or false.")
        require(!primitive.isString) {
            throw BackupValidationException("$path must be true or false.")
        }
        return primitive.booleanOrNull
            ?: throw BackupValidationException("$path must be true or false.")
    }

    private fun JsonObject.requirePositiveId(name: String, path: String = name): Long {
        val id = requireLong(name, path)
        require(id > 0) {
            throw BackupValidationException("$path must be a positive identifier.")
        }
        return id
    }

    private fun JsonObject.requireTransactionType(name: String, path: String = name): TransactionType {
        val value = requireString(name, path)
        return runCatching { TransactionType.valueOf(value) }.getOrNull()
            ?: throw BackupValidationException("$path has an invalid transaction type: $value.")
    }

    private fun JsonElement.asNumber(path: String): JsonPrimitive {
        val primitive = this as? JsonPrimitive
            ?: throw BackupValidationException("$path must be a number.")
        require(!primitive.isString) {
            throw BackupValidationException("$path must be a number.")
        }
        return primitive
    }
}
