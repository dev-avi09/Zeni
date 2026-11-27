package com.zeni.app

import com.zeni.app.backup.BackupFileStorage
import com.zeni.app.backup.RestorableData
import com.zeni.app.backup.RestorationDestination

class FakeBackupFileStorage : BackupFileStorage {

    val files = mutableMapOf<String, String>()
    var failOnWrite = false
    var failOnRead = false
    var writeCount = 0
        private set
    var readCount = 0
        private set
    var beforeWrite: (suspend () -> Unit)? = null
    var beforeRead: (suspend () -> Unit)? = null

    override suspend fun write(location: String, content: String) {
        writeCount++
        beforeWrite?.invoke()
        if (failOnWrite) throw RuntimeException("The selected location is not writable.")
        files[location] = content
    }

    override suspend fun read(location: String): String {
        readCount++
        beforeRead?.invoke()
        if (failOnRead) throw RuntimeException("The selected file cannot be read.")
        return files[location] ?: throw RuntimeException("The selected file no longer exists.")
    }

    override fun displayName(location: String): String? = location.substringAfterLast('/')
}

class FakeRestorationDestination(
    initialData: RestorableData = RestorableData(emptyList(), emptyList(), emptyList()),
) : RestorationDestination {

    var data: RestorableData = initialData
    var failOnReplace = false
    var beforeReplace: (suspend () -> Unit)? = null
    val replacements = mutableListOf<RestorableData>()

    override suspend fun snapshot(): RestorableData = data.copy()

    override suspend fun replaceAll(data: RestorableData) {
        beforeReplace?.invoke()
        if (failOnReplace) throw RuntimeException("Database is unavailable")
        replacements += data.copy()
        this.data = data.copy()
    }
}
