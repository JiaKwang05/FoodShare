package com.example.foodshare

import android.Manifest
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.foodshare.data.ChatMessage
import com.example.foodshare.data.FoodPost
import com.example.foodshare.data.InMemoryChatRepository
import com.example.foodshare.ui.ChatScreen
import com.example.foodshare.ui.EditPostScreen
import com.example.foodshare.ui.FoodPostCard
import com.example.foodshare.ui.LOCATION_RESULT_KEY
import com.example.foodshare.ui.LocationPickerScreen
import com.example.foodshare.ui.PostDetailsScreen
import com.example.foodshare.ui.ProfileScreen
import com.example.foodshare.ui.theme.FoodShareTheme
import com.example.foodshare.viewmodel.PostViewModel
import com.example.foodshare.utils.NotificationHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.maps.android.compose.* 
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object Destinations {
    const val LOGIN_SCREEN = "login"
    const val SIGNUP_SCREEN = "signup"
    const val HOME_SCREEN = "home"
    const val POST_FOOD_SCREEN = "post_food"
    const val PROFILE_SCREEN = "profile"
    const val POST_DETAILS_SCREEN = "post_details/{postId}"
    const val LOCATION_PICKER_SCREEN = "location_picker"
    const val CHAT_SCREEN = "chat/{conversationId}/{foodName}/{otherUserName}"
    const val EDIT_POST_SCREEN = "edit_post/{postId}"
    const val CONVERSATIONS_SCREEN = "conversations"
}

val foodCategories = listOf(
    "All", "Cooked Meal", "Bakery", "Fruits", "Vegetables", 
    "Dairy", "Meat", "Seafood", "Canned Goods", "Dry Goods", 
    "Snacks", "Desserts", "Beverages", "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createNotificationChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        setContent { FoodShareTheme { AppNavigation() } }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val currentUser = remember { mutableStateOf(Firebase.auth.currentUser) }
    LaunchedEffect(Unit) { Firebase.auth.addAuthStateListener { auth -> currentUser.value = auth.currentUser } }
    NavHost(navController = navController, startDestination = if (currentUser.value != null) Destinations.HOME_SCREEN else Destinations.LOGIN_SCREEN) {
        composable(Destinations.LOGIN_SCREEN) { LoginScreen(navController) }
        composable(Destinations.SIGNUP_SCREEN) { SignUpScreen(navController) }
        composable(Destinations.HOME_SCREEN) { HomeScreen(navController) }
        composable(Destinations.POST_FOOD_SCREEN) { PostScreen(navController) }
        composable(Destinations.PROFILE_SCREEN) { ProfileScreen(navController) }
        composable(route = Destinations.POST_DETAILS_SCREEN, arguments = listOf(navArgument("postId") { type = NavType.StringType })) { PostDetailsScreen(navController, it.arguments?.getString("postId")) }
        composable(Destinations.LOCATION_PICKER_SCREEN) { LocationPickerScreen(navController) }
        composable(route = Destinations.CHAT_SCREEN, arguments = listOf(navArgument("conversationId") { type = NavType.StringType }, navArgument("foodName") { type = NavType.StringType }, navArgument("otherUserName") { type = NavType.StringType; defaultValue = "User" })) { backStackEntry -> ChatScreen(navController, backStackEntry.arguments?.getString("conversationId") ?: "", backStackEntry.arguments?.getString("foodName") ?: "", backStackEntry.arguments?.getString("otherUserName") ?: "User") }
        composable(route = Destinations.EDIT_POST_SCREEN, arguments = listOf(navArgument("postId") { type = NavType.StringType })) { backStackEntry -> EditPostScreen(navController, backStackEntry.arguments?.getString("postId") ?: "") }
        composable(Destinations.CONVERSATIONS_SCREEN) { ConversationsScreen(navController) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var isLoading by remember { mutableStateOf(false) }; val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary)) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Restaurant, "Logo", modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.height(16.dp)); Text("FoodShare", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.height(48.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(16.dp)); OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(24.dp)); Button(onClick = { if (email.isNotBlank() && password.isNotBlank()) { isLoading = true; Firebase.auth.signInWithEmailAndPassword(email.trim(), password.trim()).addOnCompleteListener { isLoading = false; if (it.isSuccessful) navController.navigate(Destinations.HOME_SCREEN) { popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true } } } } }, modifier = Modifier.fillMaxWidth().height(50.dp), enabled = !isLoading) { if (isLoading) CircularProgressIndicator(Modifier.size(24.dp)) else Text("Login") }
                    TextButton(onClick = { navController.navigate(Destinations.SIGNUP_SCREEN) }) { Text("Create New Account", color = MaterialTheme.colorScheme.primary) }
                }
            }
            Spacer(Modifier.height(24.dp)); OutlinedButton(onClick = { createTestAccount(context, navController) }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)) { Text("Create & Use Test Account") }
        }
    }
}

private fun createTestAccount(context: Context, navController: NavController) {
    val email = "test@foodshare.com"; val pass = "123456"
    Firebase.auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
        if (task.isSuccessful) {
            val user = task.result.user
            if (user != null) {
                Firebase.firestore.collection("users").document(user.uid).set(hashMapOf("name" to "Test User", "email" to email, "createdAt" to System.currentTimeMillis()))
                    .addOnSuccessListener { Firebase.auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { if (it.isSuccessful) navController.navigate(Destinations.HOME_SCREEN) { popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true } } } }
            }
        } else if (task.exception?.message?.contains("already in use") == true) {
            Firebase.auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { if (it.isSuccessful) navController.navigate(Destinations.HOME_SCREEN) { popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true } } }
        }
    }
}

@Composable
fun SignUpScreen(navController: NavController) {
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }; val context = LocalContext.current
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary)) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Create Account", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.height(32.dp))
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(16.dp)); OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(16.dp)); OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(16.dp)); OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Confirm Password") }, leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                    Spacer(Modifier.height(24.dp)); Button(onClick = {
                        if (password == confirmPassword && email.isNotBlank()) {
                            isLoading = true
                            Firebase.auth.createUserWithEmailAndPassword(email.trim(), password.trim()).addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    val user = task.result.user
                                    if (user != null) {
                                        Firebase.firestore.collection("users").document(user.uid).set(hashMapOf("name" to name.trim(), "email" to email.trim(), "createdAt" to System.currentTimeMillis()))
                                            .addOnSuccessListener { navController.navigate(Destinations.HOME_SCREEN) { popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true } } }
                                    }
                                } else { isLoading = false; Toast.makeText(context, "Sign up failed", Toast.LENGTH_LONG).show() }
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth().height(50.dp), enabled = !isLoading) { if (isLoading) CircularProgressIndicator(Modifier.size(24.dp)) else Text("Create Account") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, postViewModel: PostViewModel = viewModel()) {
    var isMapView by remember { mutableStateOf(false) }
    val posts by postViewModel.posts.collectAsState()
    val isLoading by postViewModel.isLoading.collectAsState()
    var selectedCategoryFilter by remember { mutableStateOf(foodCategories[0]) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val placesClient = remember { Places.createClient(context) }
    var searchQuery by remember { mutableStateOf("") }
    var predictions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    val coroutineScope = rememberCoroutineScope()
    val cameraPositionState = rememberCameraPositionState()
    val sessionToken = remember { AutocompleteSessionToken.newInstance() }

    val filteredPosts = remember(posts, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") posts else posts.filter { it.category == selectedCategoryFilter }
    }

    LaunchedEffect(Unit) { postViewModel.fetchAllPosts() }

    fun onPlaceSelected(prediction: AutocompletePrediction) {
        val placeFields = listOf(Place.Field.LAT_LNG, Place.Field.NAME)
        val request = FetchPlaceRequest.builder(prediction.placeId, placeFields).setSessionToken(sessionToken).build()
        placesClient.fetchPlace(request).addOnSuccessListener { response ->
            val place = response.place
            place.latLng?.let { latLng -> coroutineScope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 15f)) } }
            searchQuery = place.name ?: ""
            predictions = emptyList()
        }
    }

    fun performSearch() {
        if (searchQuery.isBlank()) { predictions = emptyList(); return }
        val request = FindAutocompletePredictionsRequest.builder().setSessionToken(sessionToken).setQuery(searchQuery).build()
        placesClient.findAutocompletePredictions(request)
            .addOnSuccessListener { response -> 
                predictions = response.autocompletePredictions 
                // Navigate to the first result automatically if searching
                predictions.firstOrNull()?.let { onPlaceSelected(it) }
            }
            .addOnFailureListener { e -> Log.e("HomeScreen", "Autocomplete failed", e) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column { Text("FoodShare", fontWeight = FontWeight.Bold); if (selectedCategoryFilter != "All") Text(selectedCategoryFilter, style = MaterialTheme.typography.labelMedium) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = MaterialTheme.colorScheme.onPrimary, actionIconContentColor = MaterialTheme.colorScheme.onPrimary),
                actions = {
                    IconButton(onClick = { navController.navigate(Destinations.CONVERSATIONS_SCREEN) }) { Icon(Icons.Default.Message, "Messages") }
                    Box {
                        IconButton(onClick = { showFilterMenu = true }) { Icon(Icons.Default.FilterList, "Filter") }
                        DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                            foodCategories.forEach { cat -> DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCategoryFilter = cat; showFilterMenu = false }) }
                        }
                    }
                    IconButton(onClick = { isMapView = !isMapView }) { Icon(if (isMapView) Icons.Default.List else Icons.Default.Map, "Toggle View") }
                    IconButton(onClick = { navController.navigate(Destinations.PROFILE_SCREEN) }) { Icon(Icons.Default.Person, "Profile") }
                    IconButton(onClick = { Firebase.auth.signOut(); navController.navigate(Destinations.LOGIN_SCREEN) { popUpTo(Destinations.HOME_SCREEN) { inclusive = true } } }) { Icon(Icons.Default.Logout, "Logout") }
                }
            )
        },
        floatingActionButton = { if (!isMapView) FloatingActionButton(onClick = { navController.navigate(Destinations.POST_FOOD_SCREEN) }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Icon(Icons.Default.Add, "Add") } }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isMapView) MapScreen(posts = filteredPosts, navController = navController, cameraPositionState = cameraPositionState)
            else {
                if (isLoading) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                else LazyColumn(contentPadding = PaddingValues(top = 80.dp, start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(filteredPosts) { post -> FoodPostCard(post = post, onClick = { navController.navigate("post_details/${post.id}") }) }
                }
            }
            PlaceSearchBar(
                query = searchQuery, 
                onQueryChange = { 
                    searchQuery = it
                    if (it.isEmpty()) predictions = emptyList()
                }, 
                onSearch = ::performSearch,
                predictions = predictions, 
                onPredictionClick = ::onPlaceSelected, 
                modifier = Modifier.padding(16.dp).align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
fun PlaceSearchBar(
    query: String, 
    onQueryChange: (String) -> Unit, 
    onSearch: () -> Unit,
    predictions: List<AutocompletePrediction>, 
    onPredictionClick: (AutocompletePrediction) -> Unit, 
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = CircleShape, shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
            OutlinedTextField(
                value = query, 
                onValueChange = onQueryChange, 
                modifier = Modifier.fillMaxWidth(), 
                placeholder = { Text("Search places...") }, 
                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.padding(start = 8.dp)) }, 
                trailingIcon = { 
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                        IconButton(onClick = { 
                            onSearch()
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }, 
                singleLine = true, 
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onSearch()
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
            Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), elevation = CardDefaults.cardElevation(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(predictions) { pred ->
                        ListItem(headlineContent = { Text(pred.getFullText(null).toString(), style = MaterialTheme.typography.bodyMedium) }, modifier = Modifier.clickable { onPredictionClick(pred); focusManager.clearFocus() })
                        Divider()
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun MapScreen(posts: List<FoodPost>, modifier: Modifier = Modifier, navController: NavController, cameraPositionState: CameraPositionState) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val fused = remember { LocationServices.getFusedLocationProviderClient(context) }
    var hasLoc by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasLoc = it }
    LaunchedEffect(Unit) { if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) hasLoc = true else launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(modifier = Modifier.fillMaxSize(), cameraPositionState = cameraPositionState) {
            posts.forEach { post ->
                var latLng by remember { mutableStateOf<LatLng?>(null) }
                LaunchedEffect(post.pickupLocation) {
                    try {
                        val p = post.pickupLocation.split(",")
                        if (p.size == 2) { val lat = p[0].toDoubleOrNull(); val lng = p[1].toDoubleOrNull(); if (lat != null && lng != null) latLng = LatLng(lat, lng) }
                        else {
                            @Suppress("DEPRECATION")
                            val addresses = Geocoder(context).getFromLocationName(post.pickupLocation, 1)
                            addresses?.firstOrNull()?.let { latLng = LatLng(it.latitude, it.longitude) }
                        }
                    } catch (e: Exception) { Log.e("MapScreen", "Parsing error", e) }
                }
                latLng?.let { pos -> MarkerInfoWindowContent(state = rememberMarkerState(position = pos), onInfoWindowClick = { navController.navigate("post_details/${post.id}") }) { Card(Modifier.padding(8.dp)) { Column(Modifier.padding(16.dp)) { Text(post.foodName, fontWeight = FontWeight.Bold); Text("Qty: ${post.quantity}"); Text(post.pickupLocation, style = MaterialTheme.typography.bodySmall) } } } }
            }
        }
        FloatingActionButton(onClick = { scope.launch { fused.lastLocation.await()?.let { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f)) } } }, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) { Icon(Icons.Default.MyLocation, "Loc") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostScreen(navController: NavController, postViewModel: PostViewModel = viewModel()) {
    val context = LocalContext.current
    var foodName by rememberSaveable { mutableStateOf("") }; var quantity by rememberSaveable { mutableStateOf("") }; var description by rememberSaveable { mutableStateOf("") }
    val categories = foodCategories.filter { it != "All" }; var selectedCategory by rememberSaveable { mutableStateOf(categories[0]) }; var expanded by rememberSaveable { mutableStateOf(false) }
    var expiryDate by rememberSaveable { mutableStateOf("DD/MM/YYYY") }; var expiryTime by rememberSaveable { mutableStateOf("HH:MM") }
    var pickupLocation by rememberSaveable { mutableStateOf("") }; var isSaving by rememberSaveable { mutableStateOf(false) }; val scope = rememberCoroutineScope(); val currentUser = Firebase.auth.currentUser
    
    val datePickerDialog = DatePickerDialog(context, { _, y, m, d -> expiryDate = "$d/${m+1}/$y" }, Calendar.getInstance().get(Calendar.YEAR), Calendar.getInstance().get(Calendar.MONTH), Calendar.getInstance().get(Calendar.DAY_OF_MONTH))
    val timePickerDialog = TimePickerDialog(context, { _, h, m -> expiryTime = String.format("%02d:%02d", h, m) }, 12, 0, true)

    val locResult = navController.currentBackStackEntry?.savedStateHandle?.getLiveData<String>(LOCATION_RESULT_KEY)
    LaunchedEffect(locResult) { locResult?.observeForever { pickupLocation = it } }
    
    Scaffold(topBar = { TopAppBar(title = { Text("Share Food") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Default.ArrowBack, "Back") } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary, titleContentColor = MaterialTheme.colorScheme.onPrimary, navigationIconContentColor = MaterialTheme.colorScheme.onPrimary)) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            OutlinedTextField(foodName, { foodName = it }, label = { Text("Food Name") }, leadingIcon = { Icon(Icons.Default.Restaurant, null) }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
            Spacer(Modifier.height(16.dp)); OutlinedTextField(quantity, { quantity = it }, label = { Text("Quantity") }, leadingIcon = { Icon(Icons.Default.Scale, null) }, modifier = Modifier.fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
            Spacer(Modifier.height(16.dp))
            ExposedDropdownMenuBox(expanded, { expanded = it }) {
                OutlinedTextField(selectedCategory, {}, label = { Text("Category") }, readOnly = true, leadingIcon = { Icon(Icons.Default.Category, null) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
                ExposedDropdownMenu(expanded, { expanded = false }) { categories.forEach { cat -> DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCategory = cat; expanded = false }) } }
            }
            Spacer(Modifier.height(16.dp)); OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth().height(100.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.Black, unfocusedTextColor = Color.Black))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { datePickerDialog.show() }, Modifier.weight(1f)) { Icon(Icons.Default.CalendarToday, null); Spacer(Modifier.width(8.dp)); Text(expiryDate) }
                OutlinedButton(onClick = { timePickerDialog.show() }, Modifier.weight(1f)) { Icon(Icons.Default.AccessTime, null); Spacer(Modifier.width(8.dp)); Text(expiryTime) }
            }
            Spacer(Modifier.height(16.dp)); OutlinedButton(onClick = { navController.navigate(Destinations.LOCATION_PICKER_SCREEN) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.LocationOn, null); Spacer(Modifier.width(8.dp)); Text(if (pickupLocation.isBlank()) "Select Pickup Location" else pickupLocation) }
            Spacer(Modifier.height(24.dp)); Button(onClick = {
                if (currentUser != null && foodName.isNotBlank()) {
                    isSaving = true
                    scope.launch {
                        val userDoc = Firebase.firestore.collection("users").document(currentUser.uid).get().await()
                        val name = userDoc.getString("name") ?: "User"
                        postViewModel.addPost(FoodPost(userId = currentUser.uid, userName = name, foodName = foodName, quantity = quantity, description = description, expiryTime = "$expiryDate $expiryTime", pickupLocation = pickupLocation, category = selectedCategory, status = "Available"))
                        navController.popBackStack()
                    }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp), enabled = !isSaving) { if (isSaving) CircularProgressIndicator() else Text("Share Food") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(navController: NavController) {
    val currentUser = Firebase.auth.currentUser; var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }; var isLoading by remember { mutableStateOf(true) }
    LaunchedEffect(currentUser) { if (currentUser != null) { conversations = InMemoryChatRepository.getConversations(currentUser.uid).map { Conversation(it.conversationId, it.otherUserId, it.otherUserName, it.lastMessage, it.lastTimestamp, it.foodName) }; isLoading = false } }
    Scaffold(topBar = { TopAppBar(title = { Text("Messages") }, navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Default.ArrowBack, "Back") } }) }) { padding ->
        if (isLoading) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else LazyColumn(Modifier.fillMaxSize().padding(padding)) { items(conversations) { conv -> Card(Modifier.fillMaxWidth().padding(16.dp).clickable { navController.navigate("chat/${conv.conversationId}/${URLEncoder.encode(conv.foodName, "UTF-8")}/${URLEncoder.encode(conv.otherUserName, "UTF-8")}") }) { Row(Modifier.padding(16.dp)) { Column { Text(conv.otherUserName, fontWeight = FontWeight.Bold); Text(conv.foodName, style = MaterialTheme.typography.labelSmall); Text(conv.lastMessage, color = Color.Gray, maxLines = 1) } } } } }
    }
}

data class Conversation(val conversationId: String, val otherUserId: String, val otherUserName: String, val lastMessage: String, val lastMessageTime: Long, val foodName: String)
