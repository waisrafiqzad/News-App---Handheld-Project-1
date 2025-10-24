package com.example.newsappproject1

import com.example.newsappproject1.ui.theme.NewsAppProject1Theme

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.newsappproject1.SourcesActivity
import com.example.newsappproject1.MapsActivity
import com.example.newsappproject1.TopHeadlinesActivity

class MainSearchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NewsAppProject1Theme {
                MainHomeScreen()
            }
        }
    }
}

@Composable
fun MainHomeScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE) }
    var searchTerm by remember {
        val initialValue = prefs.getString(SEARCH_TERM_KEY, "") ?: ""
        mutableStateOf(initialValue)
    }

    LaunchedEffect(Unit) {
        searchTerm = prefs.getString(SEARCH_TERM_KEY, "") ?: ""
    }

    LaunchedEffect(searchTerm) {
        prefs.edit().putString(SEARCH_TERM_KEY, searchTerm).apply()
    }

    val isSearchEnabled = searchTerm.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3E5F5))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,

        ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xFF6A1B9A))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,

            ) {
            Text(
                text = "ANDROID NEWS!",
                color = Color.Red,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(70.dp))

        OutlinedTextField(
            value = searchTerm,
            onValueChange = { newText -> searchTerm = newText },
            label = { Text("Search") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(70.dp))

        Button(
            onClick = { navigateToSources(context, searchTerm) },
            enabled = isSearchEnabled,
            modifier = Modifier.fillMaxWidth().height(55.dp)
        ) {
            Text(
                text = "Search Articles",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(70.dp))

        Button(
            onClick = { navigateToMaps(context) },
            //enabled = isSearchEnabled,
            modifier = Modifier.fillMaxWidth().height(55.dp)
        ) {
            Text(
                text = "News by Location (View Map)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(70.dp))

        Button(
            onClick = { navigateToTopHeadlines(context) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Top Headlines",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun navigateToSources(context: Context, searchTerm: String) {
    val intent = Intent(context, SourcesActivity::class.java).apply {
        putExtra("SEARCH_TERM", searchTerm)
    }
    context.startActivity(intent)
}

fun navigateToMaps(context: Context) {
    context.startActivity(Intent(context, MapsActivity::class.java))

}
fun navigateToTopHeadlines(context: Context) {
    context.startActivity(Intent(context, TopHeadlinesActivity::class.java))
}

@Preview(showBackground = true)
@Composable
fun MainHomeScreenPreview() {
    NewsAppProject1Theme {
        MainHomeScreen()
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    NewsAppProject1Theme {
        LoginApp ( {})
    }
}