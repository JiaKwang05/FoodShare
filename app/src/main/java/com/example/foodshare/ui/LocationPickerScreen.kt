package com.example.foodshare.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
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
    var hasLocationPermission by remember { mutableStateOf(false) }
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

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            hasLocationPermission = true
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
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back") 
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
                                    val addresses = geocoder.getFromLocation(selectedLatLng.latitude, selectedLatLng.longitude, 1)
                                    val addressText = addresses?.firstOrNull()?.getAddressLine(0) ?: "${selectedLatLng.latitude},${selectedLatLng.longitude}"
                                    navController.previousBackStackEntry?.savedStateHandle?.set(LOCATION_RESULT_KEY, addressText)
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
                        Icon(Icons.Default.Check, contentDescription = "Confirm")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (hasLocationPermission) {
                LocationMapWithSearch(context, markerState, cameraPositionState, placesClient)
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text("Location permission is required.")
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

    LaunchedEffect(fusedLocationClient) {
        try {
            val location = fusedLocationClient.lastLocation.await()
            if (location != null) {
                val userLatLng = LatLng(location.latitude, location.longitude)
                cameraPositionState.position = CameraPosition.fromLatLngZoom(userLatLng, 15f)
                markerState.position = userLatLng
            }
        } catch (e: Exception) { Log.e("LocationMap", "Failed to get last location: ${e.message}") }
    }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = cameraPositionState,
            onMapClick = { latLng -> markerState.position = latLng }
        ) {
            Marker(state = markerState, title = "Pickup Location", draggable = true)
        }

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(modifier = Modifier.fillMaxWidth(), shadowElevation = 4.dp) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        coroutineScope.launch {
                            try {
                                if (it.isNotBlank()) {
                                    val request = FindAutocompletePredictionsRequest.builder().setQuery(it).build()
                                    val response = placesClient.findAutocompletePredictions(request).await()
                                    predictions = response.autocompletePredictions
                                } else {
                                    predictions = emptyList()
                                }
                            } catch (e: Exception) {
                                Log.e("LocationPicker", "Autocomplete prediction failed: ${e.message}")
                                predictions = emptyList()
                            }
                        }
                    },
                    label = { Text("Search Address") },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
            }

            if (predictions.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp)
                ) {
                    items(predictions) { prediction ->
                        val predictionText = prediction.getFullText(null).toString()
                        Text(
                            text = predictionText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clickable {
                                    val placeFields = listOf(Place.Field.LAT_LNG, Place.Field.ADDRESS)
                                    val request = FetchPlaceRequest.builder(prediction.placeId, placeFields).build()
                                    coroutineScope.launch {
                                        try {
                                            val response = placesClient.fetchPlace(request).await()
                                            val place = response.place
                                            place.latLng?.let {
                                                cameraPositionState.position = CameraPosition.fromLatLngZoom(it, 15f)
                                                markerState.position = it
                                            }
                                            searchQuery = place.address ?: predictionText
                                            predictions = emptyList()
                                        } catch (e: Exception) {
                                            Log.e("LocationPicker", "Fetch place failed: ${e.message}")
                                        }
                                    }
                                }
                        )
                        Divider()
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
                            cameraPositionState.position = CameraPosition.fromLatLngZoom(userLatLng, 15f)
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
            Icon(Icons.Default.MyLocation, contentDescription = "Center on My Location")
        }
    }
}