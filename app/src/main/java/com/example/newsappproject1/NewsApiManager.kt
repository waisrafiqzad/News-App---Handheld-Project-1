package com.example.newsappproject1

import android.util.Log
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
//import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject

open class NewsApiManager {
    val okHttpClient: OkHttpClient

    init {
        val builder = OkHttpClient.Builder()
        val loggingInterceptor = HttpLoggingInterceptor()
        loggingInterceptor.level = HttpLoggingInterceptor.Level.BODY
        builder.addInterceptor(loggingInterceptor)

        okHttpClient = builder.build()
    }

    open suspend fun getSources(category: String, apiKey: String): List<Source> = withContext(Dispatchers.IO) {
        val language = "en"

        val url = if (category == "All") {
            "https://newsapi.org/v2/top-headlines/sources?language=$language&apiKey=$apiKey"
        } else {
            "https://newsapi.org/v2/top-headlines/sources?category=$category&language=$language&apiKey=$apiKey"
        }

        Log.d("NewsApiManager", "Requesting URL: $url")

        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        try {
            val response: Response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && !responseBody.isNullOrEmpty()) {
                val sources = mutableListOf<Source>()
                val json = JSONObject(responseBody)

                if (json.getString("status") != "ok") {
                    Log.e(
                        "NewsApiManger",
                        "API Status Error: ${json.optString("message", "Unknown API error")}"
                    )
                    return@withContext emptyList()
                }

                val sourcesArray = json.getJSONArray("sources")

                for (i in 0 until sourcesArray.length()) {
                    val currentSource = sourcesArray.getJSONObject(i)
                    val id = currentSource.getString("id")
                    val name = currentSource.getString("name")
                    val description = currentSource.getString("description")
                    val sourceCategory = currentSource.optString("category", "general")

                    val source = Source(
                        id = id,
                        name = name,
                        description = description,
                        category = sourceCategory,
                    )
                    sources.add(source)

                }
                return@withContext sources
            } else {
                Log.e("NewsApiManager", "Network Failure: Code ${response.code}")
                return@withContext listOf()
            }
        } catch (e: Exception) {
            Log.e("NewsApiManger", "Network Execution Failed", e)
            return@withContext listOf()
        }
    }

    open suspend fun searchArticles(query: String, sourceIds: String, apiKey:String): List<Article> = withContext(Dispatchers.IO) {
        val baseurl = "https://newsapi.org/v2/everything?q=$query&language=en&sortBy=publishedAt&pageSize=40"
        val url = if (sourceIds.isNotBlank()) {
            "$baseurl&sources=$sourceIds&apiKey=$apiKey"
        } else {
            "$baseurl&apiKey=$apiKey"
        }

        Log.d("NewsApiManager", "Requesting Articles URL: $url")

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            val response: Response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && !responseBody.isNullOrEmpty()) {
                val articles = mutableListOf<Article>()
                val json = JSONObject(responseBody)

                if (json.getString("status") != "ok") {
                    Log.e(
                        "NewsApiManger",
                        "Articles API Status Error: ${json.optString("message", "Unknown API error")}"
                    )
                    return@withContext emptyList()
                }

                val articlesArray = json.getJSONArray("articles")

                for (i in 0 until articlesArray.length()) {
                    val currentArticle = articlesArray.getJSONObject(i)

                    // Simple check to skip articles without a title or URL
                    if (currentArticle.isNull("title") || currentArticle.isNull("url")) continue

                    val source = currentArticle.getJSONObject("source")

                    articles.add(Article(
                        title = currentArticle.getString("title"),
                        description = currentArticle.optString("description"),
                        url = currentArticle.getString("url"),
                        urlToImage = currentArticle.optString("urlToImage"),
                        sourceName = source.optString("name"),
                        publishedAt = currentArticle.optString("publishedAt")
                    ))
                }
                return@withContext articles
            } else {
                // Handle API error response bodies (often JSON containing a message)
                Log.e("NewsApiManager", "Articles Network Failure: Code ${response.code}. Body: ${response.body?.string()}")
                return@withContext listOf()
            }
        } catch (e: Exception) {
            Log.e("NewsApiManger", "Articles Network Execution Failed", e)
            return@withContext listOf()
        }
    }

    open suspend fun getTopHeadlines(
        country: String,
        category: String,
        page: Int,
        apiKey: String
    ): ArticlesResponse = withContext(Dispatchers.IO) {
        val pageSize = 20
        val url = "https://newsapi.org/v2/top-headlines?country=$country&category=$category&page=$page&pageSize=$pageSize&apiKey=$apiKey"

        Log.d("NewsApiManager", "Requesting Headlines URL: $url")

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            val response: Response = okHttpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && !responseBody.isNullOrEmpty()) {
                val json = JSONObject(responseBody)
                val status = json.getString("status")

                if (status != "ok") {
                    Log.e("NewsApiManger", "Headlines API Status Error: ${json.optString("message", "Unknown API error")}")
                    return@withContext ArticlesResponse(status = status, totalResults = 0, articles = emptyList())
                }

                val totalResults = json.optInt("totalResults", 0)
                val articles = mutableListOf<Article>()
                val articlesArray = json.getJSONArray("articles")

                for (i in 0 until articlesArray.length()) {
                    val currentArticle = articlesArray.getJSONObject(i)
                    if (currentArticle.isNull("title") || currentArticle.isNull("url")) continue

                    val source = currentArticle.getJSONObject("source")

                    articles.add(Article(
                        title = currentArticle.getString("title"),
                        description = currentArticle.optString("description"),
                        url = currentArticle.getString("url"),
                        urlToImage = currentArticle.optString("urlToImage"),
                        sourceName = source.optString("name"),
                        publishedAt = currentArticle.optString("publishedAt")
                    ))
                }

                return@withContext ArticlesResponse(status = status, totalResults = totalResults, articles = articles)

            } else {
                Log.e("NewsApiManager", "Headlines Network Failure: Code ${response.code}. Body: ${response.body?.string()}")
                return@withContext ArticlesResponse(status = "error", totalResults = 0, articles = emptyList())
            }
        } catch (e: Exception) {
            Log.e("NewsApiManger", "Headlines Network Execution Failed", e)
            return@withContext ArticlesResponse(status = "error", totalResults = 0, articles = emptyList())
        }
    }
}
