package com.example.foodshare.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Locale

const val LOCATION_RESULT_KEY = "selected_location"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerScreen(navController: NavController) {
    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val markerState = rememberMarkerState()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(3.1390, 101.6869), 10f) // Default to KL
    }
    val coroutineScope = rememberCoroutineScope()
    var isNavigating by remember { mutableStateOf(false) }

    val placesClient = remember { Places.createClient(context) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasLocationPermission = granted }
    )

    // Skill R9.1: Request permissions in context.
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select Location") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (!isNavigating) {
                                isNavigating = true
                                navController.popBackStack()
                            }
                        },
                        enabled = !isNavigating
                    ) {
                        // Skill R6.2: Descriptive content descriptions
                        Icon(Icons.Default.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isNavigating) return@IconButton
                            coroutineScope.launch {
                                try {
                                    val selectedLatLng = markerState.position
                                    val geocoder = Geocoder(context, Locale.getDefault())
                                    @Suppress("DEPRECATION")
                                    val addresses = geocoder.getFromLocation(
                                        selectedLatLng.latitude,
                                        selectedLatLng.longitude,
                                        1
                                    )
                                    val addressText = addresses?.firstOrNull()?.getAddressLine(0)
                                        ?: "${selectedLatLng.latitude},${selectedLatLng.longitude}"
                                    navController.previousBackStackEntry?.savedStateHandle?.set(
                                        LOCATION_RESULT_KEY,
                                        addressText
                                    )
                                    if (!isNavigating) {
                                        isNavigating = true
                                        navController.popBackStack()
                                    }
                                } catch (e: Exception) {
                                    Log.e("LocationPicker", "Failed to get address: ${e.message}")
                                    if (!isNavigating) {
                                        isNavigating = true
                                        navController.popBackStack()
                                    }
                                }
                            }
                        },
                        enabled = !isNavigating
                    ) {
                        // Skill R6.2: Descriptive content descriptions
                        Icon(Icons.Default.Check, contentDescription = "Confirm selection")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (hasLocationPermission) {
                LocationMapWithSearch(context, markerState, cameraPositionState, placesClient)
            } else {
                // Skill R9.2: Explain why the permission is needed (Rationale UI)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp), // Skill R3.2: Grid margins
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Location Access Required",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "FoodShare needs access to your location to help you find and select a precise pickup spot for food sharing.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                    Button(onClick = { launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                        Text("Grant Permission")
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun LocationMapWithSearch(
    context: Context,
    markerState: com.google.maps.android.compose.MarkerState,
    cameraPositionState: com.google.maps.android.compose.CameraPositionState,
    placesClient: PlacesClient
) {
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var searchQuery by remember { mutableStateOf("") }
    var predictions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()
    val sessionToken = remember { AutocompleteSessionToken.newInstance() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(fusedLocationClient) {
        try {
            val location = fusedLocationClient.lastLocation.await()
            if (location != null) {
                val userLatLng = LatLng(location.latitude, location.longitude)
                cameraPositionState.position = CameraPosition.fromLatLngZoom(userLatLng, 15f)
                markerState.position = userLatLng
            }
        } catch (e: Exception) {
            Log.e("LocationMap", "Failed to get last location: ${e.message}")
        }
    }

    fun onPlaceSelected(prediction: AutocompletePrediction) {
        val placeFields = listOf(Place.Field.LAT_LNG, Place.Field.ADDRESS)
        val request = FetchPlaceRequest.builder(prediction.placeId, placeFields)
            .setSessionToken(sessionToken)
            .build()
        placesClient.fetchPlace(request)
            .addOnSuccessListener { response ->
                val place = response.place
                place.latLng?.let {
                    coroutineScope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(it, 15f)
                        )
                        markerState.position = it
                    }
                }
                searchQuery = place.address ?: prediction.getFullText(null).toString()
                predictions = emptyList()
            }
            .addOnFailureListener { e ->
                Log.e("LocationPicker", "Fetch place failed: ${e.message}")
            }
    }

    fun performSearch() {
        if (searchQuery.isNotBlank()) {
            val request = FindAutocompletePredictionsRequest.builder()
                .setSessionToken(sessionToken)
                .setQuery(searchQuery)
                .build()
            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response ->
                    predictions = response.autocompletePredictions
                    // Auto-navigate to first result if available
                    predictions.firstOrNull()?.let { onPlaceSelected(it) }
                }
                .addOnFailureListener { e ->
                    Log.e("LocationPicker", "Autocomplete failed: ${e.message}")
                }
        } else {
            predictions = emptyList()
        }
    }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = cameraPositionState,
            onMapClick = { latLng -> markerState.position = latLng }
        ) {
            Marker(state = markerState, title = "Pickup Location", draggable = true)
        }

        // Search UI Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { query ->
                        searchQuery = query
                        if (query.isEmpty()) {
                            predictions = emptyList()
                        }
                    },
                    placeholder = { Text("Search address...") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { 
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    predictions = emptyList()
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search query")
                                }
                            }
                            IconButton(onClick = {
                                performSearch()
                                focusManager.clearFocus()
                            }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        performSearch()
                        focusManager.clearFocus()
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
            }

            if (predictions.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    elevation = CardDefaults.cardElevation(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(predictions) { prediction ->
                            ListItem(
                                headlineContent = {
                                    Text(
                                        prediction.getFullText(null).toString(),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                modifier = Modifier.clickable {
                                    onPlaceSelected(prediction)
                                    focusManager.clearFocus()
                                }
                            )
                            Divider()
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                coroutineScope.launch {
                    try {
                        val location = fusedLocationClient.lastLocation.await()
                        location?.let {
                            val userLatLng = LatLng(it.latitude, it.longitude)
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    userLatLng,
                                    15f
                                )
                            )
                            markerState.position = userLatLng
                        }
                    } catch (e: Exception) {
                        Log.e("LocationPicker", "Failed to get current location: ${e.message}")
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            // Skill R6.2: Descriptive content descriptions
            Icon(Icons.Default.MyLocation, contentDescription = "Center map on my location")
        }
    }
}
