package com.example.newsappproject1

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import com.example.newsappproject1.ui.theme.NewsAppProject1Theme
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.newsappproject1.SourcesActivity
import com.example.newsappproject1.MapsActivity
import com.example.newsappproject1.MainSearchActivity
import com.example.newsappproject1.TopHeadlinesActivity
class SourcesActivity : ComponentActivity() {
    private val newsApiManager = NewsApiManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val searchTerm = intent.getStringExtra("SEARCH_TERM") ?: ""
        setContent {
            NewsAppProject1Theme {
                SourcesScreen(
                    initialSearchTerm = searchTerm,
                    newsApiManager = newsApiManager
                )
            }
        }
    }
}

@Composable
fun SourcesScreen(initialSearchTerm: String, newsApiManager: NewsApiManager) {
    val context = LocalContext.current
    val newsAPIKey = NEWS_API_KEY
    val categories = listOf("All", "Technology", "Business", "Sports", "Health", "Science")

    var currentSources by remember { mutableStateOf(emptyList<Source>()) }
    var selectedSources by remember { mutableStateOf(setOf<String>()) }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSearchTerm) {
        if (newsAPIKey.isBlank()) {
            errorMessage = "Missing News API Key"
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null
        selectedSources = emptySet()

        try {
            val fetchedSources = newsApiManager.getSources(
                category = selectedCategory,
                apiKey = newsAPIKey
            )
            currentSources = fetchedSources

        } catch (e: Exception) {
            Log.e("SourcesActivity", "API call failed for sources", e)
            errorMessage = "Error loading sources: ${e.message}"
            currentSources = emptyList()
        } finally {
            isLoading = false
        }
    }

    val filteredSources = if (initialSearchTerm.isNotBlank()) {
        currentSources.filter {
            it.name.contains(initialSearchTerm, ignoreCase = true) ||
                    it.description.contains(initialSearchTerm, ignoreCase = true)
        }
    } else {
        currentSources
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE0F7FA))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,

        ) {
        Text(
            text = "Search Term: \"$initialSearchTerm\"",
            color = Color.Red,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Select Sources",
            color = Color(0xFF6A1B9A),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Row(  //Sources Category Dropdown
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

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.padding(24.dp))
        } else if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                modifier = Modifier.padding(24.dp)
            )
        } else if (filteredSources.isEmpty()) {
            Text(
                text = "No Sources Match your Search",
                color = Color.Gray,
                modifier = Modifier.padding(24.dp)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredSources, key = { it.id }) { source ->
                val isSelected = selectedSources.contains(source.id)
                SourceItem(
                    source = source,
                    isSelected = isSelected,
                    onSourceClicked = { clickedSourceId ->
                        if (!isLoading) {
                            selectedSources = if (isSelected) {
                                selectedSources - clickedSourceId
                            } else {
                                selectedSources + clickedSourceId
                            }
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Button(
                onClick = { navigateToResults(context, initialSearchTerm, selectedSources.toList()) },
                enabled = selectedSources.isNotEmpty() && !isLoading,
                modifier = Modifier.weight(1f).height(50.dp).padding(end = 8.dp)
            ) {
                Text("View Articles (${selectedSources.size})")
            }

            OutlinedButton(
                onClick = { navigateToResults(context, initialSearchTerm, emptyList()) },
                enabled = !isLoading,
                modifier = Modifier.weight(1f).height(50.dp).padding(start = 8.dp)
            ) {
                Text("Skip Source Selection")
            }
        }
    }
}

@Composable
fun SourceItem(source: Source, isSelected: Boolean, onSourceClicked: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSourceClicked(source.id) },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFC8E6C9) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically)
        {
            Text(
                text = source.name,
                color = Color(0xFF388E3C),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = source.description,
                color = Color.Gray,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

fun navigateToResults(context: Context, searchTerm: String, sources: List<String>) {
    val intent = Intent(context, ResultsActivity::class.java).apply {
        putExtra(SEARCH_TERM_KEY, searchTerm)
        putStringArrayListExtra("SOURCE_IDS_KEY", ArrayList(sources))
    }
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
fun SourcesScreenPreview() {
    val dummyManager = object : NewsApiManager() {
        override suspend fun getSources(category: String, apiKey: String): List<Source> {
            return emptyList()
        }
    }
    NewsAppProject1Theme {
        SourcesScreen("Technology", newsApiManager = dummyManager)
    }
}