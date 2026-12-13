package com.example.smartattendance.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.RetrofitClient
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.ui.theme.Accent600
import com.example.smartattendance.ui.theme.Brand600
import com.example.smartattendance.ui.theme.Brand800
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onLoginSuccess: (String, String) -> Unit) {
    var email        by remember { mutableStateOf("") }
    var password     by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("student") }
    var isLoading    by remember { mutableStateOf(false) }
    var errorMsg     by remember { mutableStateOf<String?>(null) }
    val repository   = androidx.hilt.navigation.compose.hiltViewModel<RepositoryViewModel>().repository

    // Entrance animation
    val cardSlide = remember { Animatable(80f) }
    val cardAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { cardSlide.animateTo(0f, tween(500, easing = EaseOutCubic)) }
        launch { cardAlpha.animateTo(1f, tween(500)) }
    }

    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Brand800, Brand600, Accent600))
            )
    ) {
        // Header region
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.35f),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector        = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint               = Color.White,
                    modifier           = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Smart Attendance",
                    style      = MaterialTheme.typography.headlineSmall,
                    color      = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Mark attendance with QR code",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // Card region
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.65f)
                .offset(y = cardSlide.value.dp)
                .alpha(cardAlpha.value),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Welcome back",
                    style      = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Sign in to continue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(24.dp))

                // Role selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("student", "teacher").forEach { role ->
                        val selected = selectedRole == role
                        Surface(
                            modifier  = Modifier
                                .weight(1f)
                                .padding(4.dp),
                            shape     = RoundedCornerShape(10.dp),
                            color     = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            onClick   = {
                                selectedRole = role
                                email = if (role == "student") "student@college.edu" else "teacher@college.edu"
                                password = "1234"
                                errorMsg = null
                            }
                        ) {
                            Text(
                                text      = role.replaceFirstChar { it.uppercase() },
                                modifier  = Modifier.padding(vertical = 10.dp),
                                textAlign = TextAlign.Center,
                                style     = MaterialTheme.typography.labelLarge,
                                color     = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Email
                OutlinedTextField(
                    value         = email,
                    onValueChange = { email = it; errorMsg = null },
                    label         = { Text("Email / Roll Number") },
                    leadingIcon   = { Icon(Icons.Default.Person, null) },
                    singleLine    = true,
                    modifier      = Modifier.fillMaxWidth(),
                    shape         = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )

                Spacer(Modifier.height(14.dp))

                // Password
                OutlinedTextField(
                    value         = password,
                    onValueChange = { password = it; errorMsg = null },
                    label         = { Text("Password") },
                    leadingIcon   = { Icon(Icons.Default.Lock, null) },
                    trailingIcon  = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None
                                           else PasswordVisualTransformation(),
                    singleLine  = true,
                    modifier    = Modifier.fillMaxWidth(),
                    shape       = RoundedCornerShape(14.dp),
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick  = {
                        if (email.isBlank() || password.isBlank()) {
                            errorMsg = "Please fill in all fields."
                            return@Button
                        }
                        coroutineScope.launch {
                            isLoading = true
                            when (val result = repository.login(email.trim(), password)) {
                                is ApiResult.Success -> {
                                    val user = result.data.user
                                    RetrofitClient.authToken = result.data.token
                                    isLoading = false
                                    onLoginSuccess(user.role.lowercase(), user.id.toString())
                                }
                                is ApiResult.Error -> {
                                    isLoading = false
                                    errorMsg = result.message
                                }
                            }
                        }
                    },
                    enabled  = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape    = RoundedCornerShape(14.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Sign In", style = MaterialTheme.typography.titleSmall)
                    }
                }

                Spacer(Modifier.height(20.dp))

                HorizontalDivider()

                Spacer(Modifier.height(12.dp))

                Text(
                    "Demo credentials:\n" +
                    "Student: student@college.edu / 1234\n" +
                    "Teacher: teacher@college.edu / 1234",
                    style     = MaterialTheme.typography.bodySmall,
                    color     = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
