package com.example.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ServerFileDto(
    val name: String,
    val path: String,
    val type: String, // "dir" or "file"
    val size: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class ServerFilesResponse(
    val status: String,
    val data: List<ServerFileDto> = emptyList(),
    val msg: String? = null
)

@JsonClass(generateAdapter = true)
data class FileContentResponse(
    val status: String,
    val content: String? = null,
    val msg: String? = null
)

@JsonClass(generateAdapter = true)
data class SimpleApiResponse(
    val status: String,
    val msg: String
)
