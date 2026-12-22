package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val backgroundArgb: Long,
    val isTransparent: Boolean,
    val layerCount: Int,
    val thumbnailPath: String?,
    val documentPath: String,
    val createdAt: Long,
    val updatedAt: Long,
)
