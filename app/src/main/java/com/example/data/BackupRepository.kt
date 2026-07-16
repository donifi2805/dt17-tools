package com.example.data

import kotlinx.coroutines.flow.Flow

class BackupRepository(private val backupDao: BackupDao) {
    val allBackups: Flow<List<BackupEntity>> = backupDao.getAllBackups()

    suspend fun insert(backup: BackupEntity) {
        backupDao.insertBackup(backup)
    }

    suspend fun delete(id: Long) {
        backupDao.deleteBackup(id)
    }

    suspend fun deleteByName(name: String) {
        backupDao.deleteBackupByName(name)
    }
}
