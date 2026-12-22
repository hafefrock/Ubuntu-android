package com.ubuntu.android.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

interface GitHubTermuxApi {
    @Headers("Accept: application/vnd.github+json")
    @GET("repos/termux/termux-app/releases")
    suspend fun getTermuxAppReleases(
        @Query("per_page") perPage: Int = 12
    ): List<GitHubReleaseDto>

    @Headers("Accept: application/vnd.github+json")
    @GET("repos/termux/termux-packages/commits")
    suspend fun getRecentPackageCommits(
        @Query("per_page") perPage: Int = 15
    ): List<GitHubCommitWrapperDto>
}

class TermuxRemoteService {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "UbuntuMobile-Android/1.0")
                .build()
            chain.proceed(request)
        }
        .build()

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val gitHubApi: GitHubTermuxApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubTermuxApi::class.java)

    suspend fun fetchAptPackagesIndex(mirrorBaseUrl: String, architecture: String): String =
        withContext(Dispatchers.IO) {
            val cleanBase = mirrorBaseUrl.trimEnd('/')
            val url = "$cleanBase/dists/stable/main/binary-$architecture/Packages"
            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} saat memuat indeks paket dari $cleanBase")
                }
                val body = response.body?.string()
                    ?: throw IOException("Respons kosong dari mirror $cleanBase")
                if (body.isBlank() || !body.contains("Package:")) {
                    throw IOException("Format indeks paket tidak valid dari $cleanBase")
                }
                body
            }
        }

    suspend fun probeMirror(label: String, baseUrl: String): MirrorCheckResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            val cleanBase = baseUrl.trimEnd('/')
            val request = Request.Builder()
                .url("$cleanBase/dists/stable/Release")
                .head()
                .build()
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - start
                    MirrorCheckResult(
                        label = label,
                        url = cleanBase,
                        isReachable = response.isSuccessful || response.code in 200..399,
                        statusCode = response.code,
                        latencyMs = elapsed
                    )
                }
            } catch (e: Exception) {
                MirrorCheckResult(
                    label = label,
                    url = cleanBase,
                    isReachable = false,
                    statusCode = 0,
                    latencyMs = System.currentTimeMillis() - start,
                    error = e.localizedMessage ?: "Gagal terhubung"
                )
            }
        }

    suspend fun httpGetText(url: String, headersOnly: Boolean = false): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val requestBuilder = Request.Builder().url(url)
            if (headersOnly) {
                requestBuilder.head()
            } else {
                requestBuilder.get()
            }
            okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                val sb = StringBuilder()
                if (headersOnly) {
                    sb.appendLine("HTTP/${response.protocol.name.replace("HTTP_", "")} ${response.code} ${response.message}")
                    response.headers.forEach { (k, v) ->
                        sb.appendLine("$k: $v")
                    }
                } else {
                    val raw = response.body?.string().orEmpty()
                    val maxLen = 8000
                    sb.append(
                        if (raw.length > maxLen) {
                            raw.take(maxLen) + "\n... [dipotong ${raw.length - maxLen} byte]"
                        } else {
                            raw
                        }
                    )
                }
                response.code to sb.toString()
            }
        }
}
