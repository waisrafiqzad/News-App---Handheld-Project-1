package com.example.newsappproject1

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.rememberAsyncImagePainter
import com.example.newsappproject1.NewsApiManager
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.newsappproject1.ui.theme.NewsAppProject1Theme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

private const val PREFS_NAME = "MapsPrefs"
private const val PREF_KEY_LAT = "selected_lat"
private const val PREF_KEY_LNG = "selected_lng"
private const val PREF_KEY_NAME = "selected_name"

class MapsActivity : ComponentActivity() {

    private lateinit var mapView: MapView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mapView = MapView(this)
        mapView.onCreate(savedInstanceState)

        setContent {
            NewsAppProject1Theme {
                // Pass the coroutine scope explicitly for use in the setupMapClickHandler
                MapsScreen(mapView = mapView,rememberCoroutineScope())
            }
        }
    }

    // mapView lifecycle forwarding

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        mapView.onPause()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onDestroy() {
        mapView.onDestroy()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }
}

@Composable
fun MapsScreen(mapView: MapView, activityScope: CoroutineScope) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var articles by remember { mutableStateOf<List<Article>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var showArticles by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentSearchTerm by remember { mutableStateOf<String?>("location") } // Displayed search term

    var savedMarkerPosition by remember { mutableStateOf<LatLng?>(null) }
    var savedName by remember { mutableStateOf<String?>(null) }

    // restore saved location if present
    LaunchedEffect(Unit) {
        val lat = prefs.getString(PREF_KEY_LAT, null)?.toDoubleOrNull()
        val lng = prefs.getString(PREF_KEY_LNG, null)?.toDoubleOrNull()
        val name = prefs.getString(PREF_KEY_NAME, null)
        if (lat != null && lng != null) {
            savedMarkerPosition = LatLng(lat, lng)
            currentSearchTerm = name // Set initial search term for display
        }
        savedName = name
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        // Compose wrapper for MapView
        Box(
            modifier = Modifier
                .fillMaxSize()
                //.fillMaxWidth()
                //.height(400.dp)
        ) {
            AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize()) { mv ->
                mv.getMapAsync { gMap ->
                    setupMapClickHandler(
                        context = context,
                        gMap = gMap,
                        startMarker = savedMarkerPosition,
                        startName = savedName,
                        scope = activityScope,
                        onNewSelection = { latLng, placeName ->
                            prefs.edit().putString(PREF_KEY_LAT, latLng.latitude.toString())
                                .putString(PREF_KEY_LNG, latLng.longitude.toString())
                                .putString(PREF_KEY_NAME, placeName)
                                .apply()
                            showArticles = true
                        },
                        onFetchStart = { loading -> isLoading = loading },
                        onArticlesFetched = { articles = it },
                        onError = { errorMessage = it },
                        onSearchTermUpdate = { placeName ->
                            currentSearchTerm = placeName
                        showArticles = true }
                    )
                    gMap.uiSettings.isZoomGesturesEnabled = true
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                FloatingActionButton(onClick = {
                    mapView.getMapAsync { gMap ->
                        gMap.animateCamera(CameraUpdateFactory.zoomIn())
                    }
                }) {
                    Text("+", fontSize = 32.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                FloatingActionButton(onClick = {
                    mapView.getMapAsync { gMap ->
                        gMap.animateCamera(CameraUpdateFactory.zoomOut())
                    }
                }) {
                    Text("-", fontSize = 32.sp)
                }
            }

            if (showArticles) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                        .padding(8.dp)
                ) {
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                    if (articles.isNotEmpty()) {
                        Text(
                            text = "Results from ${currentSearchTerm ?: "selected location"}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                    }

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(articles) { article ->
                            ArticleListItem(article) { internalOpenUrl(context, article.url) }
                        }
                    }
                }
            }

        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        errorMessage?.let { Text(text = "Error: $it", color = MaterialTheme.colorScheme.error) }

        // Show search term used (if any)
        val term = currentSearchTerm
        Text(
            text = if (!term.isNullOrEmpty() && articles.isNotEmpty()) "Results for $term"
            else "Long-press on the map to select a location and fetch local news.",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Articles list (overlay area)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(articles) { article ->
                ArticleListItem(article) {
                    internalOpenUrl(context, article.url)
                }
            }
        }
    }
}

private fun setupMapClickHandler(
    context: Context,
    gMap: GoogleMap,
    startMarker: LatLng?,
    startName: String?,
    scope: CoroutineScope,
    onNewSelection: (LatLng, String) -> Unit,
    onFetchStart: (Boolean) -> Unit,
    onArticlesFetched: (List<Article>) -> Unit,
    onError: (String?) -> Unit,
    onSearchTermUpdate: (String) -> Unit
) {
    try {
        val initialZoom = 2.0f
        val initialLatLng = startMarker ?: LatLng(20.0, 0.0)
        gMap.moveCamera(
            CameraUpdateFactory.newLatLngZoom(
                initialLatLng,
                if (startMarker != null) 6f else initialZoom
            )
        )

        // Keep a reference to the currently active marker
        var currentMarker = startMarker?.let { latLng ->
            val label = startName ?: "Saved Location"
            onSearchTermUpdate(label)
            gMap.addMarker(MarkerOptions().position(latLng).title(label))
        }

        // Handle long-presses on the map
        gMap.setOnMapLongClickListener { latLng ->
            // If a marker already exists, remove it instead of clearing the entire map
            currentMarker?.remove()

            // Add a new marker
            currentMarker = gMap.addMarker(MarkerOptions().position(latLng).title("Locating..."))
            gMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 8f))

            // Fetch news and update UI
            scope.launch(Dispatchers.Main) {
                onFetchStart(true)
                onError(null)
                onArticlesFetched(emptyList())

                try {
                    // Reverse geocode to get place name
                    val placeName = withContext(Dispatchers.IO) {
                        reverseGeocodePreferRegion(context, latLng.latitude, latLng.longitude)
                    }

                    // Update marker title with the proper name
                    currentMarker?.title = placeName
                    currentMarker?.showInfoWindow()

                    onSearchTermUpdate(placeName)

                    // Fetch news articles for this location
                    val api = NewsApiManager()
                    val fetched = withContext(Dispatchers.IO) {
                        api.searchArticles(query = placeName, sourceIds = "", apiKey = NEWS_API_KEY)
                    }

                    onArticlesFetched(fetched)
                    onNewSelection(latLng, placeName)

                } catch (e: IOException) {
                    Log.e("MapsActivity", "Reverse geocode IO error", e)
                    onError("Network or Geocoder issue: ${e.message}")
                    onArticlesFetched(emptyList())

                } catch (e: Exception) {
                    Log.e("MapsActivity", "Search or general error", e)
                    onError("Failed to fetch articles: ${e.message}")
                    onArticlesFetched(emptyList())
                } finally {
                    onFetchStart(false)
                }
            }
        }
    } catch (e: Exception) {
        Log.e("MapsActivity", "Map setup failed", e)
        onError(e.message)
    }
}


private fun reverseGeocodePreferRegion(context: Context, lat: Double, lng: Double): String {
    return try {
        val geocoder = Geocoder(context, Locale.getDefault())
        val addresses = geocoder.getFromLocation(lat, lng, 1)
        if (!addresses.isNullOrEmpty()) {
            val addr = addresses[0]
            addr.adminArea ?: addr.locality ?: addr.countryName ?: "${lat.format(3)}, ${lng.format(3)}"
        } else "${lat.format(3)}, ${lng.format(3)}"
    } catch (e: IOException) {
        Log.e("MapsActivity", "Geocoder failed", e)
        throw e
    }
}

// small helper to format doubles
private fun Double.format(digits: Int) = "%.${digits}f".format(this)

@Composable
fun ArticleListItem(article: Article, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        article.urlToImage?.let { imageUrl ->
            Image(
                painter = rememberAsyncImagePainter(imageUrl),
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
        Text(text = article.title ?: "(No title)", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = article.sourceName ?: "(Unknown source)",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = article.description ?: "",
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 3
        )
    }
}

fun internalOpenUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (e: Exception) {
        Log.e("MapsActivity", "Failed to open URL: $url", e)
        // Toast is generally safe in a click handler, but for extreme safety:
        (context as? ComponentActivity)?.runOnUiThread {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }
}


