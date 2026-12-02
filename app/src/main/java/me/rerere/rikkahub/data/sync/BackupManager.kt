package me.rerere.rikkahub.data.sync

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.migration.SettingsJsonMigrator
import me.rerere.rikkahub.data.db.AppDatabase
import me.rerere.rikkahub.data.db.AppDatabaseFactory
import me.rerere.rikkahub.data.db.SQLiteConfiguration
import me.rerere.rikkahub.data.files.FileFolders
import me.rerere.rikkahub.data.files.MediaCreationFiles
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

private const val MAX_RESTORE_DOWNLOAD = 21L * 1024 * 1024 * 1024

internal suspend fun java.io.InputStream.copyToRestoreFile(file: File) {
    val limit = minOf(MAX_RESTORE_DOWNLOAD, file.parentFile?.usableSpace?.div(2) ?: 0L)
    val context = currentCoroutineContext()
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    file.outputStream().use { output ->
        while (true) {
            context.ensureActive()
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "Backup exceeds restore size or available storage" }
            output.write(buffer, 0, count)
        }
    }
}

/** Shared archive format and restore lifecycle for local, WebDAV and S3 backups. */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsStore: SettingsStore,
    private val json: Json,
) {
    private val restoreMutex = Mutex()
    private val temporaryRoot = File(context.cacheDir, "maroni_backup_private")

    init {
        // This directory contains only transient backup work, never pending restores.
        temporaryRoot.deleteRecursively()
        check(temporaryRoot.isDirectory || temporaryRoot.mkdirs()) { "Cannot create backup workspace" }
    }

    /** Portable encrypted export using bounded-memory authenticated streaming. */
    internal suspend fun createEncryptedBackup(includeDatabase: Boolean, includeFiles: Boolean, password: CharArray): File =
        withContext(Dispatchers.IO) {
            require(password.isNotEmpty()) { "Backup password required" }
            val target = File.createTempFile("maroni_backup_", ".maroni", context.cacheDir)
            try {
                target.outputStream().use { output ->
                    MaroniStreamingBackup.encryptArchive(output, password) { encrypted ->
                        writeBackupArchive(encrypted, includeDatabase, includeFiles)
                    }
                }
                currentCoroutineContext().ensureActive()
                target
            } catch (e: Throwable) {
                target.delete()
                throw e
            }
        }

    /** Authenticate all segments before passing plaintext to the restore pipeline. */
    internal suspend fun stageEncryptedRestore(archive: File, includeDatabase: Boolean, includeFiles: Boolean, password: CharArray) =
        withContext(Dispatchers.IO) {
            val plain = File.createTempFile("maroni_restore_", ".zip", temporaryRoot)
            try {
                val header = ByteArray(15)
                java.io.DataInputStream(archive.inputStream()).use { it.readFully(header) }
                when (header.toString(Charsets.US_ASCII)) {
                    "MARONI-BACKUP-2" -> archive.inputStream().use { input ->
                        FileOutputStream(plain).use { output ->
                            val limit = minOf(MAX_RESTORE_DOWNLOAD, temporaryRoot.usableSpace / 2)
                            val job = currentCoroutineContext()
                            MaroniStreamingBackup.decrypt(input, object : java.io.OutputStream() {
                                private var total = 0L
                                override fun write(value: Int) = write(byteArrayOf(value.toByte()))
                                override fun write(bytes: ByteArray, offset: Int, length: Int) {
                                    job.ensureActive()
                                    total += length
                                    require(total <= limit) { "Decrypted backup exceeds restore limit" }
                                    output.write(bytes, offset, length)
                                }
                            }, password)
                            output.fd.sync()
                        }
                    }
                    "MARONI-BACKUP-1" -> {
                        require(archive.length() <= MAX_ENCRYPTED_BACKUP_BYTES + 128)
                        val bytes = MaroniBackupCipher.decrypt(archive.readBytes(), password)
                        try {
                            FileOutputStream(plain).use { it.write(bytes); it.fd.sync() }
                        } finally { bytes.fill(0) }
                    }
                    else -> error("Unsupported encrypted backup format")
                }
                currentCoroutineContext().ensureActive()
                stageRestore(plain, includeDatabase, includeFiles)
            } finally { plain.delete() }
        }

    suspend fun createBackup(includeDatabase: Boolean, includeFiles: Boolean): File = withContext(Dispatchers.IO) {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val archive = File.createTempFile("backup_${timestamp}_", ".zip", context.cacheDir)
        try {
            FileOutputStream(archive).use { writeBackupArchive(it, includeDatabase, includeFiles) }
            archive
        } catch (e: Throwable) {
            archive.delete()
            throw e
        }
    }

    private suspend fun writeBackupArchive(output: java.io.OutputStream, includeDatabase: Boolean, includeFiles: Boolean) {
        val staging = Files.createTempDirectory(temporaryRoot.toPath(), "backup-").toFile()
        try {
            val settings = settingsStore.awaitLoaded()
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("settings.json"))
                val settingsJson = json.encodeSettings(settings, settingsStore.launchCountFlow.first())
                zip.write(settingsJson.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                if (includeDatabase) {
                    val snapshot = File(staging, SQLiteConfiguration.DATABASE_NAME)
                    createDatabaseSnapshot(snapshot)
                    addFile(zip, snapshot, DatabaseBackup.ARCHIVE_DATABASE)
                }
                if (includeFiles) {
                    for (folder in ATTACHMENT_FOLDERS) {
                        val directory = File(context.filesDir, folder)
                        val files = if (folder in NESTED_ATTACHMENT_FOLDERS) {
                            directory.walkTopDown().asSequence()
                        } else {
                            directory.listFiles().orEmpty().asSequence()
                        }
                        for (file in files.filter { it.isFile }) {
                            currentCoroutineContext().ensureActive()
                            // A media result still being downloaded is incomplete and gets renamed when it finishes.
                            if (folder == FileFolders.MEDIA_CREATION &&
                                file.name.endsWith(MediaCreationFiles.PARTIAL_SUFFIX)
                            ) {
                                continue
                            }
                            val relative = file.relativeTo(directory).invariantSeparatorsPath
                            PendingRestore.resolveInside(directory, relative)
                            addFile(zip, file, "$folder/$relative")
                        }
                    }
                }
            }
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun stageRestore(archive: File, includeDatabase: Boolean, includeFiles: Boolean) =
        withContext(Dispatchers.IO) {
            restoreMutex.withLock {
                val restore = pendingRestore(context)
                val staging = restore.createStagingDirectory()
                try {
                    val payload = File(staging, "payload")
                    val stagedDatabase = File(payload, "database/${SQLiteConfiguration.DATABASE_NAME}")
                    val stagedWal = File(stagedDatabase.path + "-wal")
                    val seen = mutableSetOf<String>()
                    var restoredEntries = 0
                    var restoredBytes = 0L
                    val maxRestoreBytes = minOf(20L * 1024 * 1024 * 1024, staging.usableSpace / 2)
                    val maxEntryBytes = 8L * 1024 * 1024 * 1024
                    var inspectedEntries = 0
                    ZipFile(archive).use { zip ->
                        for (entry in zip.entries()) {
                            require(++inspectedEntries <= 100_000) { "Too many backup entries" }
                            currentCoroutineContext().ensureActive()
                            if (entry.isDirectory) continue
                            val target = when (entry.name) {
                                "settings.json" -> File(staging, "settings.json")
                                DatabaseBackup.ARCHIVE_DATABASE -> if (includeDatabase) stagedDatabase else null
                                DatabaseBackup.WAL -> if (includeDatabase) stagedWal else null
                                DatabaseBackup.SHM -> null // Rebuilt by SQLite; never restore shared-memory state.
                                else -> if (includeFiles && isAttachment(entry.name)) {
                                    PendingRestore.resolveInside(File(payload, "files"), entry.name)
                                } else {
                                    null
                                }
                            } ?: continue
                            require(seen.add(entry.name)) { "Duplicate backup entry: ${entry.name}" }
                            check(target.parentFile!!.isDirectory || target.parentFile!!.mkdirs()) {
                                "Cannot create backup staging directory"
                            }
                            require(entry.size >= 0 && entry.size <= maxEntryBytes) { "Backup entry exceeds size limit" }
                            require(entry.size <= maxRestoreBytes - restoredBytes) { "Backup exceeds restore size limit" }
                            zip.getInputStream(entry).use { input ->
                                FileOutputStream(target).use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    var entryBytes = 0L
                                    while (true) {
                                        currentCoroutineContext().ensureActive()
                                        val count = input.read(buffer)
                                        if (count < 0) break
                                        entryBytes += count
                                        restoredBytes += count
                                        require(entryBytes <= entry.size && restoredBytes <= maxRestoreBytes) { "Backup exceeds declared size" }
                                        output.write(buffer, 0, count)
                                    }
                                    require(entryBytes == entry.size) { "Incomplete backup entry" }
                                    output.fd.sync()
                                }
                            }
                            restoredEntries++
                        }
                    }
                    require(restoredEntries > 0) { "No selected data found in the backup" }
                    require(!stagedWal.exists() || stagedDatabase.exists()) { "Backup WAL has no matching database" }
                    if (stagedDatabase.exists()) {
                        DatabaseBackup.normalize(context, stagedDatabase)
                        // Reject unsupported schemas before publishing; run supported old migrations on the copy.
                        val room = AppDatabaseFactory.create(context, stagedDatabase.absolutePath)
                        try {
                            DatabaseBackup.checkpoint(room.openHelper.writableDatabase)
                        } finally {
                            room.close()
                        }
                        DatabaseBackup.removeSidecars(stagedDatabase)
                    }

                    val settingsFile = File(staging, "settings.json")
                    if (settingsFile.exists()) {
                        val migrated = SettingsJsonMigrator.migrate(settingsFile.readText())
                        val settings = json.decodeFromString<Settings>(migrated)
                        require(!settings.init) { "Backup contains uninitialized settings" }
                        // Persist the migrated value once, including generated IDs, for restart/retry consistency.
                        PendingRestore.writeDurably(
                            settingsFile,
                            json.encodeSettings(settings, json.launchCountOf(migrated))
                        )
                    }
                    currentCoroutineContext().ensureActive()
                    restore.publish(staging)
                } finally {
                    staging.deleteRecursively()
                }
            }
        }

    private fun createDatabaseSnapshot(destination: File) {
        try {
            DatabaseBackup.createSnapshot(database.openHelper.writableDatabase, destination)
        } catch (e: Exception) {
            // 迁移失败、降级安装时 Room 打不开库，应用一碰数据库就崩，只能进安全模式导出。
            // 迁移在事务里，失败会回滚，盘上还是迁移前的完整数据，直接从文件拍快照
            Log.w(TAG, "Room snapshot failed, falling back to the database file", e)
            check(!destination.exists() || destination.delete()) { "Cannot remove partial snapshot" }
            try {
                DatabaseBackup.createFileSnapshot(
                    context,
                    context.getDatabasePath(SQLiteConfiguration.DATABASE_NAME),
                    destination
                )
            } catch (fallback: Exception) {
                e.addSuppressed(fallback)
                throw e
            }
        }
    }

    private fun isAttachment(name: String): Boolean {
        val folder = name.substringBefore('/')
        if (folder !in ATTACHMENT_FOLDERS || '/' !in name) return false
        val relative = name.substringAfter('/')
        require(relative.isNotBlank()) { "Invalid backup attachment: $name" }
        require(folder in NESTED_ATTACHMENT_FOLDERS || '/' !in relative) { "Invalid backup attachment: $name" }
        return true
    }

    private fun addFile(zip: ZipOutputStream, file: File, name: String) {
        zip.putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    companion object {
        private const val TAG = "BackupManager"
        private const val MAX_ENCRYPTED_BACKUP_BYTES = 16L * 1024 * 1024

        private val ATTACHMENT_FOLDERS =
            listOf(FileFolders.UPLOAD, FileFolders.SKILLS, FileFolders.FONTS, FileFolders.MEDIA_CREATION)

        /** Backed up with their subdirectories; the other folders only contain top-level files. */
        private val NESTED_ATTACHMENT_FOLDERS = setOf(FileFolders.SKILLS, FileFolders.MEDIA_CREATION)

        // 启动次数不在 Settings 里，备份文件里仍放在 settings.json 的这个字段，和旧备份保持一致
        private const val LAUNCH_COUNT_KEY = "launchCount"

        private fun Json.encodeSettings(settings: Settings, launchCount: Int): String {
            val fields = encodeToJsonElement(settings).jsonObject + (LAUNCH_COUNT_KEY to JsonPrimitive(launchCount))
            return encodeToString(JsonObject(fields))
        }

        // 更早的备份没有这个字段，按 0 恢复，和它还在 Settings 里时的默认值一致
        private fun Json.launchCountOf(settingsJson: String): Int =
            parseToJsonElement(settingsJson).jsonObject[LAUNCH_COUNT_KEY]?.jsonPrimitive?.intOrNull ?: 0

        private fun pendingRestore(context: Context) = PendingRestore(
            root = File(context.noBackupFilesDir, "backup-restore"),
            databaseFile = context.getDatabasePath(SQLiteConfiguration.DATABASE_NAME),
            filesDir = context.filesDir,
        )

        /** Must finish before Koin, Room, SettingsStore or any background consumers are initialized. */
        suspend fun applyPendingRestore(context: Context, json: Json): Boolean = withContext(Dispatchers.IO) {
            pendingRestore(context).apply { settingsJson ->
                SettingsStore.restoreBeforeInitialization(
                    context = context,
                    settings = json.decodeFromString<Settings>(settingsJson),
                    launchCount = json.launchCountOf(settingsJson),
                )
            }
        }
    }
}
