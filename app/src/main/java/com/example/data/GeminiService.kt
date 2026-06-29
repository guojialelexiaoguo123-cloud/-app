package com.example.data

import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

// Moshi-compatible request/response classes for Gemini REST API
data class Part(val text: String? = null)
data class Content(val parts: List<Part>)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)
data class GeminiRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

data class Candidate(val content: Content)
data class GeminiResponse(val candidates: List<Candidate>?)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun getAiCategorizationAndTags(title: String, content: String): Pair<String, String>? {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return null

        val prompt = """
            分析以下 Markdown 笔记，提取 1-3 个英文或中文关键词（用英文逗号分隔，不要带空格，也不要带#号），并根据内容自动分类到以下五个类别之一：
            "工作"、"学习"、"生活"、"灵感"、"备忘"。
            
            文档标题: $title
            文档内容: $content
            
            你必须且只能返回一个 JSON 格式，如下所示，严禁返回任何其他解释性文本：
            {
              "category": "类别名称",
              "tags": "标签1,标签2"
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.2f)
        )

        return try {
            val response = service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            
            // Basic extraction
            val categoryRegex = "\"category\"\\s*:\\s*\"([^\"]+)\"".toRegex()
            val tagsRegex = "\"tags\"\\s*:\\s*\"([^\"]+)\"".toRegex()
            
            val category = categoryRegex.find(jsonText)?.groups?.get(1)?.value ?: "未分类"
            val tags = tagsRegex.find(jsonText)?.groups?.get(1)?.value ?: ""
            
            Pair(category, tags)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
