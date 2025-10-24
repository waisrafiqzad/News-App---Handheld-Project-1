package com.example.newsappproject1

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.newsappproject1.ui.theme.NewsAppProject1Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ResultsActivity : ComponentActivity() {

    private val newsApiManager = NewsApiManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val searchTerm = intent.getStringExtra(SEARCH_TERM_KEY) ?: ""
        val sourceIdsList = intent.getStringArrayListExtra(SOURCE_IDS_KEY) ?: emptyList()

        val sourceIds = sourceIdsList.joinToString(separator = ",")

        setContent {
            NewsAppProject1Theme {
                ResultsScreen(
                    searchTerm = searchTerm,
                    sourceIds = sourceIds,
                    newsApiManager = newsApiManager
                )
            }
        }
    }
}

@Composable
fun ResultsScreen(searchTerm: String, sourceIds: String, newsApiManager: NewsApiManager) {
    val context = LocalContext.current

    var articles by remember { mutableStateOf(emptyList<Article>()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // API key from the global constant
    val newsApiKey = NEWS_API_KEY

    LaunchedEffect(searchTerm, sourceIds) {
        // Simple client-side validation
        if (newsApiKey.isBlank()) {
            errorMessage = "FATAL: API Key is missing. Cannot fetch articles."
            isLoading = false
            return@LaunchedEffect
        }
        if (searchTerm.isBlank()) {
            errorMessage = "No search term provided."
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null

        try {
            val fetchedArticles = newsApiManager.searchArticles(
                query = searchTerm,
                sourceIds = sourceIds,
                apiKey = newsApiKey
            )

            if (fetchedArticles.isNotEmpty()) {
                articles = fetchedArticles
            } else {
                errorMessage = "No articles found for '$searchTerm' with the selected sources."
                articles = emptyList()
            }
        } catch (e: Exception) {
            Log.e("ResultsActivity", "Article API call failed", e)
            errorMessage = "Error loading articles: ${e.message ?: "Unknown network error"}"
            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
        } finally {
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE0F7FA))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {

        // Header Text
        Text(
            text = "Results for: \"$searchTerm\"",
            color = Color(0xFF6A1B9A),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        // Source Status
        val sourceCount = if (sourceIds.isNotBlank()) sourceIds.split(",").size else 0
        val sourceText = if (sourceCount > 0) "Filtered by $sourceCount sources." else "Searching all available sources."

        Text(
            text = sourceText,
            color = Color.Gray,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        when {
            isLoading -> {
                CircularProgressIndicator(modifier = Modifier.padding(48.dp), color = Color(0xFF6A1B9A))
                Text("Loading articles...")
            }
            errorMessage != null -> {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(32.dp)
                )
            }
            articles.isEmpty() && !isLoading -> {
                Text(
                    text = "No articles found. Try a different search term or source selection.",
                    color = Color.DarkGray,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(32.dp)
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(articles, key = { it.url }) { article ->
                        ArticleItem(article = article) { url ->
                            // Open article URL in a browser
                            openUrl(context, url)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleItem(article: Article, onClick: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(article.url) },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (!article.urlToImage.isNullOrEmpty()) {
                AsyncImage(
                    model = article.urlToImage,
                    contentDescription = "Article Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            // Title (Large, Bold)
            Text(
                text = article.title,
                color = Color(0xFF6A1B9A),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Source Name
                Text(
                    text = article.sourceName ?: "Unknown Source",
                    color = Color(0xFF388E3C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = formatDate(article.publishedAt),
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }

            if (article.description != null && article.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = article.description,
                    color = Color.DarkGray,
                    fontSize = 14.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Divider(color = Color(0xFFE0F7FA), thickness = 1.dp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

fun formatDate(isoDate: String): String {
    return try {
        // SimpleDateFormat requires the exact format string for parsing.
        // NewsAPI returns "yyyy-MM-dd'T'HH:mm:ss'Z'" (e.g., 2025-10-20T14:23:00Z)
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())

        parser.timeZone = TimeZone.getTimeZone("UTC")

        val date: Date? = parser.parse(isoDate)

        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

        if (date != null) {
            return formatter.format(date)
        } else {
            return "Date Invalid"
        }
    } catch (e: Exception) {
        Log.e("DateFormatter", "Failed to parse date: $isoDate", e)
        "Date Unknown"
    }
}
fun openUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.e("ResultsActivity", "Failed to open URL: $url", e)
        Toast.makeText(context, "Could not open article link.", Toast.LENGTH_SHORT).show()
    }
}