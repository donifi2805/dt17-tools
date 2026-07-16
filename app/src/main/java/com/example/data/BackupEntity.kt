package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "backups")
data class BackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val content: String,
    val extension: String, // e.g., ".html" or ".php"
    val timestamp: Long = System.currentTimeMillis(),
    val sizeKb: Double
)
