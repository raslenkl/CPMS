package com.example.cpms.screens.login

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.airbnb.lottie.compose.*
import com.example.cpms.R
import com.example.cpms.ui.theme.Tapestry
import com.example.cpms.ui.theme.Titanone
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
    var isLoading by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.login_animation))
    var isReversed by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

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

    // Theme colors
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val errorColor = MaterialTheme.colorScheme.error

    var subtitleVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(500)
        subtitleVisible = true
    }

    // Shake animation for errors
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                // ✨ SEAMLESS GRADIENT - covers entire screen
                Brush.verticalGradient(
                    colors = listOf(primaryColor, secondaryColor)
                )
            )
    ) {
        // White background (top section) - now with z-index
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(315.dp)
                .background(surfaceColor)
                .align(Alignment.TopCenter)
                .zIndex(1f)
        )

        // CPMS Title + Subtitle - highest z-index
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
                color = primaryColor
            )

            AnimatedVisibility(
                visible = subtitleVisible,
                enter = fadeIn(animationSpec = tween(1000)) + slideInVertically(initialOffsetY = { 20 })
            ) {
                Text(
                    text = "Construction Project Management System",
                    fontSize = 10.sp,
                    fontFamily = Tapestry,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Lottie animation & SEAMLESS wave - COMPLETELY REDESIGNED
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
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

            // ✨ NEW APPROACH: Wave that PERFECTLY blends
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .align(Alignment.BottomCenter)
                    .zIndex(3f)
            ) {
                val width = size.width
                val height = size.height

                val path = Path().apply {
                    // Start from TOP edge (no gap!)
                    moveTo(0f, 0f)
                    lineTo(width, 0f)

                    // Right edge down
                    lineTo(width, height * 0.1f)

                    // Create smooth wave across
                    cubicTo(
                        width * 0.85f, height * 0.5f,
                        width * 0.6f, height * 0.9f,
                        width * 0.4f, height * 0.75f
                    )
                    cubicTo(
                        width * 0.2f, height * 0.6f,
                        width * 0.2f, height * 0.3f,
                        0f, height * 0.5f
                    )

                    // Fill to bottom and complete
                    lineTo(0f, height)
                    lineTo(width, height)
                    lineTo(width, height * 0f)

                    close()
                }

                // Use the EXACT gradient from background
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryColor,
                            secondaryColor
                        ),
                        startY = 0f,
                        endY = size.height * 3f // Extend gradient further
                    ),
                    style = Fill
                )
            }
        }

        // LOGIN FORM - positioned perfectly below wave
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(top = 400.dp) // Increased from 380dp
                .offset(x = shakeOffset)
                .zIndex(4f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "LOGIN",
                fontFamily = Titanone,
                fontSize = 50.sp,
                color = onPrimaryColor
            )

            Spacer(modifier = Modifier.height(24.dp))

            val usernameScale = remember { mutableStateOf(1f) }
            val passwordScale = remember { mutableStateOf(1f) }

            // Username field
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                placeholder = { Text("Enter Username / Email") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = primaryColor
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocusRequester.requestFocus() }
                ),
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer(
                        scaleX = usernameScale.value,
                        scaleY = usernameScale.value
                    )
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
                    unfocusedContainerColor = surfaceColor,
                    focusedContainerColor = surfaceColor,
                    focusedBorderColor = primaryColor,
                    focusedLeadingIconColor = primaryColor
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Password field
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text("Enter Password") },
                visualTransformation = if (showPassword)
                    VisualTransformation.None
                else
                    PasswordVisualTransformation(),
                leadingIcon = {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = primaryColor
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword)
                                Icons.Default.VisibilityOff
                            else
                                Icons.Default.Visibility,
                            contentDescription = if (showPassword)
                                "Hide password"
                            else
                                "Show password",
                            tint = primaryColor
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
                    .graphicsLayer(
                        scaleX = passwordScale.value,
                        scaleY = passwordScale.value
                    )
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
                    unfocusedContainerColor = surfaceColor,
                    focusedContainerColor = surfaceColor,
                    focusedBorderColor = primaryColor,
                    focusedLeadingIconColor = primaryColor
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Forgot password link
            Text(
                text = "Forgot password?",
                color = onPrimaryColor,
                fontSize = 16.sp,
                modifier = Modifier.clickable(enabled = !isLoading) {
                    showForgotDialog = true
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Login button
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = primaryColor,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        "Login",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.Default.ArrowForward, contentDescription = null)
                }
            }

            // Error message
            if (showError && errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = errorColor.copy(alpha = 0.1f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = errorMessage,
                        color = errorColor,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Forgot Password Dialog
        if (showForgotDialog) {
            AlertDialog(
                onDismissRequest = { showForgotDialog = false },
                title = {
                    Text(
                        "Reset Password",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = resetEmail,
                            onValueChange = { resetEmail = it },
                            label = { Text("Enter your email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryColor,
                                focusedLabelColor = primaryColor
                            )
                        )
                        if (resetError.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                resetError,
                                color = errorColor,
                                fontSize = 14.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (resetEmail.isBlank()) {
                                resetError = "Email cannot be empty"
                                return@TextButton
                            }
                            FirebaseAuth.getInstance().sendPasswordResetEmail(resetEmail)
                                .addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        showForgotDialog = false
                                        showResetSuccess = true
                                        resetError = ""
                                    } else {
                                        resetError = task.exception?.message ?: "Error sending email"
                                    }
                                }
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = primaryColor
                        )
                    ) {
                        Text("Send Reset Link", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showForgotDialog = false },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Cancel")
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp)
            )
        }

        // Success Dialog
        if (showResetSuccess) {
            AlertDialog(
                onDismissRequest = { showResetSuccess = false },
                title = {
                    Text(
                        "Check Your Email",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Text(
                        "Password reset link sent to $resetEmail",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { showResetSuccess = false },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = primaryColor
                        )
                    ) {
                        Text("OK", fontWeight = FontWeight.Bold)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    MaterialTheme {
        LoginScreen(
            onLoginClick = { _, _ ->
                // no-op for preview
            },
            onForgotPassword = {
                // no-op for preview
            }
        )
    }
}
