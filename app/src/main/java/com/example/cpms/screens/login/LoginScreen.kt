package com.example.cpms.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.example.cpms.R
import com.example.cpms.ui.theme.Tapestry
import com.example.cpms.ui.theme.Titanone
import com.airbnb.lottie.compose.*
import com.example.cpms.ui.theme.CPMSTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginClick: (String, String) -> Unit,
    onForgotPassword: () -> Unit
) {
    var username by remember { mutableStateOf(TextFieldValue()) }
    var password by remember { mutableStateOf(TextFieldValue()) }
    val passwordFocusRequester = remember { FocusRequester() }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var showResetSuccess by remember { mutableStateOf(false) }
    var resetError by remember { mutableStateOf("") }

    // NEW: Loading and error states
    var isLoading by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.login_animation))

    var isReversed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    val CardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF4A148C), Color(0xFF4A148C))
    )

    LaunchedEffect(composition) {
        while (true) {
            val start = if (isReversed) 1f else 0f
            val end = if (isReversed) 0f else 1f

            animate(
                initialValue = start,
                targetValue = end,
                animationSpec = tween(durationMillis = 3000)
            ) { value, _ ->
                progress = value
            }

            isReversed = !isReversed
        }
    }

    val white = Color.White
    val black = Color.Black

    var isUsernameFocused by remember { mutableStateOf(false) }
    var isPasswordFocused by remember { mutableStateOf(false) }

    val usernameBorderColor by animateColorAsState(
        if (isUsernameFocused) Color(0xFF7F39FB) else Color.LightGray, label = ""
    )
    val passwordBorderColor by animateColorAsState(
        if (isPasswordFocused) Color(0xFF7F39FB) else Color.LightGray, label = ""
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF4A148C), Color(0xFF4A148C))
            ))
    ) {
        // WHITE BACKGROUND (top half)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(315.dp)
                .background(white)
                .align(Alignment.TopCenter)
                .zIndex(1f)
        )

        // CPMS + Subtitle
        var subtitleVisible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            delay(500)
            subtitleVisible = true
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 32.dp)
                .zIndex(5f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CPMS",
                fontFamily = Tapestry,
                fontSize = 52.sp,
                fontStyle = FontStyle.Italic,
                color = Color.Black
            )

            AnimatedVisibility(
                visible = subtitleVisible,
                enter = fadeIn(animationSpec = tween(1000)) + slideInVertically(initialOffsetY = { 20 })
            ) {
                Text(
                    text = "Construction Project Management System",
                    fontSize = 10.sp,
                    fontFamily = Tapestry,
                    color = Color.Black.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Lottie animation & wave
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .align(Alignment.TopCenter)
                .zIndex(2f)
                .padding(top = 50.dp)
        ) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = Modifier
                    .size(430.dp)
                    .align(Alignment.Center)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.BottomCenter)
                    .zIndex(3f)
                    .padding(top = 30.dp)
            ) {
                val width = size.width
                val height = size.height

                val path = Path().apply {
                    moveTo(width, height * 0.1f)
                    quadraticBezierTo(
                        width * 0.75f, height * 1.1f,
                        width * 0.4f, height * 0.8f
                    )
                    quadraticBezierTo(
                        width * 0.15f, height * 0.3f,
                        0f, height * 0.5f
                    )
                    lineTo(0f, height)
                    lineTo(width, height)
                    close()
                }

                drawPath(
                    path = path,
                    brush = CardGradient,
                    style = Fill
                )
            }
        }

        // Shake animation
        val shakeOffset by animateDpAsState(
            if (showError) 8.dp else 0.dp,
            animationSpec = keyframes {
                durationMillis = 400
                0.dp at 0
                (-8).dp at 50
                8.dp at 100
                (-8).dp at 150
                8.dp at 200
                (-4).dp at 250
                4.dp at 300
                0.dp at 400
            }, label = ""
        )

        LaunchedEffect(showError) {
            if (showError) {
                delay(3000)
                showError = false
            }
        }

        // LOGIN FORM
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(top = 380.dp)
                .zIndex(4f)
                .offset(x = shakeOffset),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "LOGIN",
                fontFamily = Titanone,
                fontSize = 50.sp,
                color = white
            )

            Spacer(modifier = Modifier.height(24.dp))

            val usernameScale = remember { mutableStateOf(1f) }
            val passwordScale = remember { mutableStateOf(1f) }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                placeholder = { Text("Enter Username / Email") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { passwordFocusRequester.requestFocus() }),
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer(scaleX = usernameScale.value, scaleY = usernameScale.value)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                usernameScale.value = 1.05f
                                tryAwaitRelease()
                                usernameScale.value = 1f
                            }
                        )
                    },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Enter Password") },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password"
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (username.text.isBlank() || password.text.isBlank()) {
                        showError = true
                        errorMessage = "Please enter both email and password"
                    } else {
                        isLoading = true
                        onLoginClick(username.text.trim(), password.text.trim())
                    }
                }),
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer(scaleX = passwordScale.value, scaleY = passwordScale.value)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                passwordScale.value = 1.05f
                                tryAwaitRelease()
                                passwordScale.value = 1f
                            }
                        )
                    },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Forgot password?",
                color = white,
                fontSize = 16.sp,
                modifier = Modifier.clickable(enabled = !isLoading) {
                    showForgotDialog = true
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (username.text.isBlank() || password.text.isBlank()) {
                        showError = true
                        errorMessage = "Please enter both email and password"
                    } else {
                        isLoading = true
                        onLoginClick(username.text.trim(), password.text.trim())
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = white,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text("Login", color = white)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.Default.ArrowForward, contentDescription = null, tint = white)
                }
            }

            if (showError && errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Rest of dialogs remain the same...
        if (showForgotDialog) {
            AlertDialog(
                onDismissRequest = { showForgotDialog = false },
                title = { Text("Reset Password") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = resetEmail,
                            onValueChange = { resetEmail = it },
                            label = { Text("Enter your email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (resetError.isNotEmpty()) {
                            Text(resetError, color = Color.Red, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (resetEmail.isBlank()) {
                            resetError = "Email cannot be empty"
                            return@TextButton
                        }
                        FirebaseAuth.getInstance().sendPasswordResetEmail(resetEmail)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    showForgotDialog = false
                                    showResetSuccess = true
                                } else {
                                    resetError = task.exception?.message ?: "Error sending email"
                                }
                            }
                    }) {
                        Text("Send Reset Link")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForgotDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showResetSuccess) {
            AlertDialog(
                onDismissRequest = { showResetSuccess = false },
                title = { Text("Check Your Email") },
                text = { Text("Password reset link sent to $resetEmail") },
                confirmButton = {
                    TextButton(onClick = { showResetSuccess = false }) {
                        Text("OK")
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun LoginScreenPreview() {
    CPMSTheme {
        LoginScreen(
            onLoginClick = { _, _ -> },
            onForgotPassword = { },
        )
    }
}