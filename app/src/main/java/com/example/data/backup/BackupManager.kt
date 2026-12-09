package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.AtelierBackupSnapshot
import com.example.data.local.TailorRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupManager(
    private val context: Context,
    private val repository: TailorRepository
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(AtelierBackupSnapshot::class.java).indent("  ")

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = repository.exportSnapshot()
            val json = adapter.toJson(snapshot)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output stream")
            Unit
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Cannot open input stream")
            val snapshot = adapter.fromJson(json) ?: error("Invalid backup format")
            repository.restoreSnapshot(snapshot)
        }
    }
}
