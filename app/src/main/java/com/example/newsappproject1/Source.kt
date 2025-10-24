package com.example.newsappproject1
data class Source (
    val id: String,
    val name: String,
    val description: String,
    val category: String
)

data class Article (
    val title: String,
    val description: String?,
    val url: String,
    val urlToImage: String?,
    val sourceName: String?,
    val publishedAt: String
)

data class ArticlesResponse (
    val status: String,
    val totalResults: Int,
    val articles: List<Article>
)

data class SourcesResponse (
    val status: String,
    val sources: List<Source>
)