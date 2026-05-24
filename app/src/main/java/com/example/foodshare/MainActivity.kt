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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.foodshare.ui.theme.Green500
import com.example.foodshare.ui.theme.Green700
import com.example.foodshare.ui.theme.Orange500
import com.example.foodshare.ui.theme.Orange600
import com.example.foodshare.viewmodel.PostViewModel
import com.example.foodshare.utils.NotificationHelper
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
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
        
        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
        
        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        
        setContent {
            FoodShareTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val currentUser = remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        Firebase.auth.addAuthStateListener { auth ->
            currentUser.value = auth.currentUser
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (currentUser.value != null) Destinations.HOME_SCREEN else Destinations.LOGIN_SCREEN
    ) {
        composable(Destinations.LOGIN_SCREEN) {
            LoginScreen(navController)
        }
        composable(Destinations.SIGNUP_SCREEN) {
            SignUpScreen(navController)
        }
        composable(Destinations.HOME_SCREEN) {
            HomeScreen(navController)
        }
        composable(Destinations.POST_FOOD_SCREEN) {
            PostScreen(navController)
        }
        composable(Destinations.PROFILE_SCREEN) {
            ProfileScreen(navController)
        }
        composable(
            route = Destinations.POST_DETAILS_SCREEN,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) {
            PostDetailsScreen(navController, it.arguments?.getString("postId"))
        }
        composable(Destinations.LOCATION_PICKER_SCREEN) {
            LocationPickerScreen(navController)
        }
        composable(
            route = Destinations.CHAT_SCREEN,
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("foodName") { type = NavType.StringType },
                navArgument("otherUserName") { 
                    type = NavType.StringType 
                    defaultValue = "User"
                }
            )
        ) { backStackEntry ->
            ChatScreen(
                navController = navController,
                conversationId = backStackEntry.arguments?.getString("conversationId") ?: "",
                foodName = backStackEntry.arguments?.getString("foodName") ?: "",
                initialOtherUserName = backStackEntry.arguments?.getString("otherUserName") ?: "User"
            )
        }
        composable(
            route = Destinations.EDIT_POST_SCREEN,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            EditPostScreen(
                navController = navController,
                postId = backStackEntry.arguments?.getString("postId") ?: ""
            )
        }
        composable(Destinations.CONVERSATIONS_SCREEN) {
            ConversationsScreen(navController)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Icon/Logo Area
            Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = "FoodShare Logo",
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "FoodShare",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            
            Text(
                text = "Share Food, Reduce Waste",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Card containing form
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (email.isNotBlank() && password.isNotBlank()) {
                                isLoading = true
                                Firebase.auth.signInWithEmailAndPassword(email.trim(), password.trim())
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
                                            navController.navigate(Destinations.HOME_SCREEN) {
                                                popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true }
                                            }
                                        } else {
                                            val error = task.exception
                                            val errorMessage = when {
                                                error?.message?.contains("invalid credential") == true ->
                                                    "Invalid email or password"
                                                error?.message?.contains("user not found") == true ->
                                                    "Account not found. Please sign up first."
                                                error?.message?.contains("badly formatted") == true ->
                                                    "Invalid email format"
                                                else ->
                                                    "Login failed: ${error?.message}"
                                            }
                                            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                            Log.e("LoginScreen", "Login error: ${error?.message}")
                                        }
                                    }
                            } else {
                                Toast.makeText(context, "Please enter email and password", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = !isLoading,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Login", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = { navController.navigate(Destinations.SIGNUP_SCREEN) }
                    ) {
                        Text(
                            "Create New Account",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Test Account Section
            OutlinedButton(
                onClick = { createTestAccount(context, navController) },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Create & Use Test Account")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Test: test@foodshare.com / 123456",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
            )
        }
    }
}

// 创建测试账号的函数
private fun createTestAccount(context: android.content.Context, navController: NavController) {
    val testEmail = "test@foodshare.com"
    val testPassword = "123456"

    Firebase.auth.createUserWithEmailAndPassword(testEmail, testPassword)
        .addOnCompleteListener { task ->
            if (task.isSuccessful) {
                // 保存用户信息到 Firestore
                val user = task.result.user
                if (user != null) {
                    val userData = hashMapOf(
                        "name" to "Test User",
                        "email" to testEmail,
                        "createdAt" to System.currentTimeMillis()
                    )

                    Firebase.firestore.collection("users")
                        .document(user.uid)
                        .set(userData)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Test account created! Auto-login enabled.", Toast.LENGTH_SHORT).show()
                            // 自动登录
                            Firebase.auth.signInWithEmailAndPassword(testEmail, testPassword)
                                .addOnCompleteListener { loginTask ->
                                    if (loginTask.isSuccessful) {
                                        navController.navigate(Destinations.HOME_SCREEN) {
                                            popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true }
                                        }
                                    }
                                }
                        }
                }
            } else {
                // 如果账号已存在，直接登录
                if (task.exception?.message?.contains("already in use") == true) {
                    Firebase.auth.signInWithEmailAndPassword(testEmail, testPassword)
                        .addOnCompleteListener { loginTask ->
                            if (loginTask.isSuccessful) {
                                Toast.makeText(context, "Test account login successful!", Toast.LENGTH_SHORT).show()
                                navController.navigate(Destinations.HOME_SCREEN) {
                                    popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true }
                                }
                            } else {
                                Toast.makeText(context, "Test account exists but login failed", Toast.LENGTH_LONG).show()
                            }
                        }
                } else {
                    Toast.makeText(context, "Failed to create test account: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
}

@Composable
fun SignUpScreen(navController: NavController) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = "Sign Up",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Create Account",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            
            Text(
                text = "Join us to start sharing",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(8.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = "Name") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = "Email") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Password") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Confirm") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            val trimmedEmail = email.trim()
                            val trimmedPassword = password.trim()
                            val trimmedConfirmPassword = confirmPassword.trim()

                            if (trimmedName.isBlank() || trimmedEmail.isBlank() || trimmedPassword.isBlank() || trimmedConfirmPassword.isBlank()) {
                                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
                                Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (trimmedPassword.length < 6) {
                                Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (trimmedPassword != trimmedConfirmPassword) {
                                Toast.makeText(context, "Passwords don't match", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            isLoading = true
                            Firebase.auth.createUserWithEmailAndPassword(trimmedEmail, trimmedPassword)
                                .addOnCompleteListener { task ->
                                    isLoading = false
                                    if (task.isSuccessful) {
                                        val user = task.result.user
                                        if (user != null) {
                                            val userData = hashMapOf(
                                                "name" to trimmedName,
                                                "email" to trimmedEmail,
                                                "createdAt" to System.currentTimeMillis()
                                            )

                                            Firebase.firestore.collection("users")
                                                .document(user.uid)
                                                .set(userData)
                                                .addOnSuccessListener {
                                                    Toast.makeText(context, "Account created successfully!", Toast.LENGTH_SHORT).show()
                                                    navController.navigate(Destinations.HOME_SCREEN) {
                                                        popUpTo(Destinations.LOGIN_SCREEN) { inclusive = true }
                                                    }
                                                }
                                                .addOnFailureListener { e ->
                                                    Toast.makeText(context, "Error saving user data: ${e.message}", Toast.LENGTH_LONG).show()
                                                }
                                        }
                                    } else {
                                        val errorMessage = when {
                                            task.exception?.message?.contains("email address is already") == true ->
                                                "Email already registered. Please login instead."
                                            task.exception?.message?.contains("badly formatted") == true ->
                                                "Invalid email format"
                                            else ->
                                                "Sign up failed: ${task.exception?.message}"
                                        }
                                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                    }
                                }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = !isLoading,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Create Account", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { navController.popBackStack() }
                        ) {
                            Text(
                                "Back to Login",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TextButton(
                            onClick = {
                                name = "Test User"
                                email = "test@foodshare.com"
                                password = "123456"
                                confirmPassword = "123456"
                                Toast.makeText(context, "Test data filled", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(
                                "Use Test Data",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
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
    var selectedCategoryFilter by remember { mutableStateOf(foodCategories[0]) } // Default to "All"
    var showFilterMenu by remember { mutableStateOf(false) }

    val filteredPosts = remember(posts, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") {
            posts
        } else {
            posts.filter { it.category == selectedCategoryFilter }
        }
    }

    LaunchedEffect(Unit) {
        postViewModel.fetchAllPosts()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "FoodShare",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedCategoryFilter != "All") {
                            Text(
                                selectedCategoryFilter,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { navController.navigate(Destinations.CONVERSATIONS_SCREEN) }) {
                        Icon(Icons.Default.Message, contentDescription = "Messages")
                    }
                    Box {
                        IconButton(onClick = { showFilterMenu = true }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filter")
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false }
                        ) {
                            foodCategories.forEach { category ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (category == selectedCategoryFilter) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Text(
                                                category,
                                                fontWeight = if (category == selectedCategoryFilter)
                                                    FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedCategoryFilter = category
                                        showFilterMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { isMapView = !isMapView }) {
                        Icon(
                            imageVector = if (isMapView) Icons.Default.List else Icons.Default.Map,
                            contentDescription = if (isMapView) "List view" else "Map view"
                        )
                    }
                    IconButton(onClick = { navController.navigate(Destinations.PROFILE_SCREEN) }) {
                        Icon(Icons.Default.Person, contentDescription = "Profile")
                    }
                    IconButton(onClick = {
                        Firebase.auth.signOut()
                        navController.navigate(Destinations.LOGIN_SCREEN) {
                            popUpTo(Destinations.HOME_SCREEN) { inclusive = true }
                        }
                    }) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout")
                    }
                }
            )
        },
        floatingActionButton = {
            if (!isMapView) {
                FloatingActionButton(
                    onClick = { navController.navigate(Destinations.POST_FOOD_SCREEN) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Post")
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (isMapView) {
            MapScreen(posts = filteredPosts, modifier = Modifier.padding(padding), navController = navController)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filteredPosts.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Fastfood, contentDescription = "No food", modifier = Modifier.size(64.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(if (selectedCategoryFilter == "All") "No food posts yet" else "No posts in this category")
                            Text("Be the first to share!", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredPosts) { post ->
                            FoodPostCard(post = post, onClick = {
                                navController.navigate("post_details/${post.id}")
                            })
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun MapScreen(posts: List<FoodPost>, modifier: Modifier = Modifier, navController: NavController) {
    val context = LocalContext.current
    val cameraPositionState = rememberCameraPositionState()
    val coroutineScope = rememberCoroutineScope()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var hasLocationPermission by remember { mutableStateOf(false) }
    var hasMovedToLocation by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> 
            hasLocationPermission = granted
            if (granted && !hasMovedToLocation) {
                coroutineScope.launch {
                    try {
                        val location = fusedLocationClient.lastLocation.await()
                        location?.let {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(it.latitude, it.longitude), 
                                    13f
                                ),
                                durationMs = 1000
                            )
                            hasMovedToLocation = true
                        }
                    } catch (e: Exception) {
                        Log.e("MapScreen", "Failed to get location: ${e.message}")
                    }
                }
            }
        }
    )

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            hasLocationPermission = true
            if (!hasMovedToLocation) {
                try {
                    val location = fusedLocationClient.lastLocation.await()
                    location?.let {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(it.latitude, it.longitude), 
                                13f
                            ),
                            durationMs = 1000
                        )
                        hasMovedToLocation = true
                    }
                } catch (e: Exception) {
                    Log.e("MapScreen", "Failed to get initial location: ${e.message}")
                }
            }
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            posts.forEach { post ->
                var latLng by remember { mutableStateOf<LatLng?>(null) }

                LaunchedEffect(post.pickupLocation) {
                    try {
                        val locationParts = post.pickupLocation.split(",")
                        latLng = if (locationParts.size == 2) {
                            val lat = locationParts[0].toDoubleOrNull()
                            val lng = locationParts[1].toDoubleOrNull()
                            if (lat != null && lng != null) LatLng(lat, lng) else null
                        } else {
                            @Suppress("DEPRECATION")
                            val addresses = Geocoder(context).getFromLocationName(post.pickupLocation, 1)
                            addresses?.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
                        }
                    } catch (e: Exception) {
                        Log.e("MapScreen", "Error processing location: ${post.pickupLocation}", e)
                        latLng = null
                    }
                }

                latLng?.let { position ->
                    MarkerInfoWindowContent(
                        state = rememberMarkerState(position = position),
                        onInfoWindowClick = { navController.navigate("post_details/${post.id}") }
                    ) {
                        Card(modifier = Modifier.padding(8.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(post.foodName, fontWeight = FontWeight.Bold)
                                Text("Quantity: ${post.quantity}")
                                Text(post.pickupLocation, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                coroutineScope.launch {
                    if (hasLocationPermission) {
                        try {
                            val location = fusedLocationClient.lastLocation.await()
                            location?.let {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15f))
                            }
                        } catch (e: Exception) {
                            Log.e("MapScreen", "Failed to get current location: ${e.message}")
                        }
                    }
                }
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "My Location")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostScreen(navController: NavController, postViewModel: PostViewModel = viewModel()) {
    val context = LocalContext.current
    var foodName by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    val categories = foodCategories.filter { it != "All" } // Exclude "All" from posting options
    var selectedCategory by rememberSaveable { mutableStateOf(categories[0]) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    // State for the date and time pickers
    val calendar = Calendar.getInstance()
    var expiryDate by rememberSaveable { mutableStateOf("DD/MM/YYYY") }
    var expiryTime by rememberSaveable { mutableStateOf("HH:MM") }

    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            expiryDate = "$dayOfMonth/${month + 1}/$year"
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val timePickerDialog = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            expiryTime = String.format("%02d:%02d", hourOfDay, minute)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    )

    var pickupLocation by rememberSaveable { mutableStateOf("") }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentUser = Firebase.auth.currentUser
    var isNavigating by remember { mutableStateOf(false) }

    val locationResultLauncher =
        navController.currentBackStackEntry?.savedStateHandle?.getLiveData<String>(
            LOCATION_RESULT_KEY
        )
    LaunchedEffect(locationResultLauncher) {
        locationResultLauncher?.observeForever { result ->
            pickupLocation = result
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Share Food", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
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
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Restaurant,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Orange600
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Share Your Food",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Help reduce waste, feed someone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.DarkGray
                    )
                }
            }

            // Form Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {

                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = foodName,
                            onValueChange = { foodName = it },
                            label = { Text("Food Name") },
                            placeholder = { Text("e.g., Pizza, Sandwich, Fruits") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Restaurant,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            shape = MaterialTheme.shapes.medium
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = quantity,
                            onValueChange = { quantity = it },
                            label = { Text("Quantity") },
                            placeholder = { Text("e.g., 5 plates, 2 boxes") },
                            leadingIcon = { Icon(Icons.Default.Scale, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            shape = MaterialTheme.shapes.medium
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedCategory,
                                onValueChange = {},
                                label = { Text("Category") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Category,
                                        contentDescription = null
                                    )
                                },
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black
                                ),
                                shape = MaterialTheme.shapes.medium
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category) },
                                        onClick = {
                                            selectedCategory = category
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description") },
                            placeholder = { Text("Ingredients, allergens, storage info") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            shape = MaterialTheme.shapes.medium
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // Expiry Time Section
                        Text(
                            "Expiry Time",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { datePickerDialog.show() },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(expiryDate)
                            }
                            OutlinedButton(
                                onClick = { timePickerDialog.show() },
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(expiryTime)
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))

                        // Location Section
                        Text(
                            "Pickup Location",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { navController.navigate(Destinations.LOCATION_PICKER_SCREEN) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (pickupLocation.isBlank()) "Select Location" else "Change Location")
                        }
                        if (pickupLocation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Green500.copy(alpha = 0.15f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Place,
                                        contentDescription = null,
                                        tint = Green700
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        pickupLocation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (currentUser == null) {
                            Toast.makeText(context, "Please login first", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        if (foodName.isNotBlank() && quantity.isNotBlank()) {
                            isSaving = true
                            scope.launch {
                                try {
                                    val userDoc = Firebase.firestore.collection("users")
                                        .document(currentUser.uid)
                                        .get()
                                        .await()

                                    val userName = userDoc.getString("name")
                                        ?: currentUser.email!!.split("@")[0]

                                    val finalExpiryTime = "$expiryDate $expiryTime"
                                    val post = FoodPost(
                                        userId = currentUser.uid,
                                        userName = userName,
                                        foodName = foodName,
                                        quantity = quantity,
                                        description = description,
                                        expiryTime = finalExpiryTime,
                                        pickupLocation = pickupLocation,
                                        category = selectedCategory,
                                        status = "Available"
                                    )

                                    postViewModel.addPost(post)

                                    Toast.makeText(
                                        context,
                                        "Food shared successfully!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    navController.popBackStack()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } finally {
                                    isSaving = false
                                }
                            }
                        } else {
                            Toast.makeText(
                                context,
                                "Please fill food name and quantity",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(56.dp),
                    enabled = !isSaving && foodName.isNotBlank() && quantity.isNotBlank(),
                    shape = MaterialTheme.shapes.medium,
                    elevation = ButtonDefaults.buttonElevation(6.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Share Food",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

data class Conversation(
    val conversationId: String = "",
    val otherUserId: String = "",
    val otherUserName: String = "",
    val lastMessage: String = "",
    val lastMessageTime: Long = 0,
    val foodName: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(navController: NavController) {
    val currentUser = Firebase.auth.currentUser
    val db = Firebase.firestore
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    var isNavigating by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableStateOf(0) }

    // Function to load conversations
    fun loadConversations() {
        if (currentUser != null) {
            scope.launch {
                try {
                    // Get conversations from in-memory repository (demo mode)
                    val conversationPreviews = InMemoryChatRepository.getConversations(currentUser.uid)
                    android.util.Log.d("ConversationsScreen", "Found ${conversationPreviews.size} conversations for user ${currentUser.uid}")
                    
                    val conversationList = mutableListOf<Conversation>()
                    
                    for (preview in conversationPreviews) {
                        android.util.Log.d("ConversationsScreen", "Processing conversation: ${preview.conversationId} with user ${preview.otherUserId}")
                        android.util.Log.d("ConversationsScreen", "Other user name: ${preview.otherUserName}, Food: ${preview.foodName}")
                        
                        conversationList.add(
                            Conversation(
                                conversationId = preview.conversationId,
                                otherUserId = preview.otherUserId,
                                otherUserName = preview.otherUserName,
                                lastMessage = preview.lastMessage,
                                lastMessageTime = preview.lastTimestamp,
                                foodName = preview.foodName
                            )
                        )
                    }
                    
                    conversations = conversationList.sortedByDescending { it.lastMessageTime }
                    android.util.Log.d("ConversationsScreen", "Set ${conversations.size} conversations")
                    isLoading = false
                    
                } catch (e: Exception) {
                    // Handle error
                    android.util.Log.e("ConversationsScreen", "Error loading conversations: ${e.message}", e)
                    isLoading = false
                }
            }
        } else {
            isLoading = false
        }
    }

    // Initial load and refresh when returning to screen
    LaunchedEffect(currentUser, refreshTrigger) {
        loadConversations()
    }
    
    // Listen for new messages in real-time
    LaunchedEffect(Unit) {
        InMemoryChatRepository.messages.collect {
            // Trigger refresh when messages change
            refreshTrigger++
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Messages", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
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
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Message,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "No conversations yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(conversations) { conversation ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clickable {
                                val encodedFoodName = URLEncoder.encode(conversation.foodName, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                                val encodedUserName = URLEncoder.encode(conversation.otherUserName, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                                navController.navigate("chat/${conversation.conversationId}/$encodedFoodName/$encodedUserName")
                            },
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    conversation.otherUserName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    conversation.foodName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    conversation.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray,
                                    maxLines = 1
                                )
                            }
                            
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}