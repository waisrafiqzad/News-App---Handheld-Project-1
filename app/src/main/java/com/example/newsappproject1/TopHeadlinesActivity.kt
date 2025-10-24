package com.example.newsappproject1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.newsappproject1.ui.theme.NewsAppProject1Theme
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import kotlinx.coroutines.launch
import kotlin.math.ceil

class TopHeadlinesActivity : ComponentActivity() {

    private val newsApiManager = NewsApiManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NewsAppProject1Theme {
                TopHeadlinesScreen(newsApiManager = newsApiManager)
            }
        }
    }
}

//  Composable Screen
@Composable
fun TopHeadlinesScreen(newsApiManager: NewsApiManager) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var articles by remember { mutableStateOf(emptyList<Article>()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var totalPages by remember { mutableStateOf(1) }

    var selectedCategory by remember { mutableStateOf("General") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf(1) }

    val pageSize = 20

    LaunchedEffect(selectedCategory, currentPage) {
        if (currentPage == 1) {
            totalPages = 1
        }
        fetchHeadlines(newsApiManager, selectedCategory, currentPage, context) { state ->
            articles = state.articles
            isLoading = state.isLoading
            errorMessage = state.errorMessage

            val maxResults = 100

            val calculatedTotalPages = ceil(state.totalResults.coerceAtMost(maxResults) / pageSize.toDouble()).toInt()

            if (state.articles.isNotEmpty()) {
                totalPages = calculatedTotalPages
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE8F5E9))
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Top Headlines",
            color = Color(0xFF1B5E20),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        // Category Filter Row
        val categories = listOf("General", "Business", "Technology", "Sports", "Health", "Science", "Entertainment")

        Row(
            modifier = Modifier.fillMaxWidth(0.9f).padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center
        )
        {
            OutlinedButton(
                onClick = { dropdownExpanded = true },
                modifier = Modifier.fillMaxWidth(0.9f).padding(bottom = 16.dp),
                enabled = !isLoading
            ) {
                Text("Category: $selectedCategory")
                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Dropdown")
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false }
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category) },
                        onClick = {
                            selectedCategory = category
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color(0xFF1B5E20))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading headlines...")
                }
            }

            errorMessage != null -> {
                Text(
                    text = errorMessage ?: "Unknown error",
                    color = Color.Red,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(32.dp)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(articles, key = { it.url }) { article ->
                        ArticleCard(article = article) { url ->
                            browserOpenUrl(context, url)
                        }
                    }
                }
            }
        }


//  Paging Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (currentPage > 1) {
                        currentPage--
                    }
                },
                enabled = currentPage > 1 && !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Previous Page", modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Previous")
            }

            Text(
                "Page $currentPage of $totalPages",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Button(
                onClick = {
                    currentPage++
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C))
            ) {
                Text("Next")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Filled.ArrowForward, contentDescription = "Next Page", modifier = Modifier.size(20.dp))
            }
        }
    }
}

private suspend fun fetchHeadlines(
    newsApiManager: NewsApiManager,
    category: String,
    page: Int,
    context: Context,
    onResult: (FetchState) -> Unit
) {
    onResult(FetchState(isLoading = true))

    val apiKey = NEWS_API_KEY
    if (apiKey.isBlank()) {
        onResult(FetchState(errorMessage = "FATAL: API key missing. Please configure local.properties."))
        return
    }

    try {
        val response = newsApiManager.getTopHeadlines(
            country = "us",
            category = category,
            page = page,
            apiKey = apiKey
        )

        if (response.status == "ok" && response.articles.isNotEmpty()) {
            onResult(FetchState(articles = response.articles,
                totalResults = response.totalResults))
        } else {
            onResult(FetchState(errorMessage = "No top headlines found for $category."))
        }
    } catch (e: Exception) {
        Log.e("TopHeadlines", "Failed to fetch headlines", e)
        Toast.makeText(context, "Network error: ${e.message}", Toast.LENGTH_LONG).show()
        onResult(FetchState(errorMessage = e.message))
    }
}

data class FetchState(
    val articles: List<Article> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val totalResults: Int = 0
)

@Composable
fun ArticleCard(article: Article, onClick: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(article.url) },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {

            val imageUrl = article.urlToImage
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = article.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B5E20),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.sourceName ?: "Unknown Source",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.description ?: "",
                    color = Color.DarkGray,
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun browserOpenUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open article link.", Toast.LENGTH_SHORT).show()
        Log.e("TopHeadlinesActivity", "Failed to open URL: $url", e)
    }
}
