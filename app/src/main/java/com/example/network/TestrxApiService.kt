package com.example.network

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface TestrxApiService {
    @GET("testrx_api.php")
    suspend fun listServerFiles(
        @Query("action") action: String = "list_server_files",
        @Query("path") path: String
    ): ServerFilesResponse

    @FormUrlEncoded
    @POST("testrx_api.php")
    suspend fun getServerFile(
        @Field("action") action: String = "get_server_file",
        @Field("filename") filename: String
    ): FileContentResponse

    @FormUrlEncoded
    @POST("testrx_api.php")
    suspend fun uploadPublic(
        @Field("action") action: String = "upload_public",
        @Field("type") type: String,
        @Field("ext") ext: String,
        @Field("content") content: String
    ): SimpleApiResponse

    @FormUrlEncoded
    @POST("testrx_api.php")
    suspend fun uploadCustom(
        @Field("action") action: String = "upload_custom",
        @Field("path") path: String,
        @Field("filename") filename: String,
        @Field("ext") ext: String,
        @Field("content") content: String
    ): SimpleApiResponse
}
