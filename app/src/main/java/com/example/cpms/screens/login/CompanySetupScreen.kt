// screens/CompanySetupScreen.kt
package com.example.cpms.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.navigation.Screen
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySetupScreen(navController: NavController) {
    var companyName by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF664FA3), Color(0xFF4A148C))
                )
            )
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Create Your Company",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4A148C)
                )

                Spacer(Modifier.height(24.dp))

                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it.trim() },
                    label = { Text("Company Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it.trim() },
                        label = { Text("First Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    )

                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it.trim() },
                        label = { Text("Last Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim().lowercase() },
                    label = { Text("Email *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password *") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                if (error.isNotEmpty()) {
                    Text(
                        text = error,
                        color = Color.Red,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(Modifier.height(32.dp))

                Button(
                    onClick = {
                        error = ""

                        when {
                            companyName.isBlank() -> error = "Company name required"
                            firstName.isBlank() -> error = "First name required"
                            lastName.isBlank() -> error = "Last name required"
                            email.isBlank() -> error = "Email required"
                            password.isBlank() -> error = "Password required"
                            password.length < 6 -> error = "Password must be 6+ characters"
                            password != confirmPassword -> error = "Passwords do not match"
                            else -> {
                                loading = true

                                FirebaseAuth.getInstance()
                                    .createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            val uid = task.result.user!!.uid
                                            val companyId = FirebaseFirestore.getInstance()
                                                .collection("companies")
                                                .document().id

                                            val db = FirebaseFirestore.getInstance()

                                            val companyData = hashMapOf(
                                                "name" to companyName,
                                                "ownerId" to uid,
                                                "createdAt" to Timestamp.now(),
                                                "status" to "active"
                                            )

                                            db.collection("companies")
                                                .document(companyId)
                                                .set(companyData)
                                                .addOnSuccessListener {

                                                    val userData = hashMapOf(
                                                        "firstName" to firstName,
                                                        "lastName" to lastName,
                                                        "email" to email,
                                                        "role" to "owner",
                                                        "companyId" to companyId,
                                                        "createdAt" to Timestamp.now()
                                                    )
                                                    // 🔹 Create default company chat
                                                    val companyChatData = hashMapOf(
                                                        "name" to "Company Chat",
                                                        "type" to "company",
                                                        "projectId" to null,
                                                        "lastMessage" to "",
                                                        "lastMessageTime" to Timestamp.now(),
                                                        "participants" to listOf(uid)
                                                    )

                                                    db.collection("companies")
                                                        .document(companyId)
                                                        .collection("chats")
                                                        .document("company_chat") // fixed ID
                                                        .set(companyChatData)



                                                    db.collection("users")
                                                        .document(uid)
                                                        .set(userData)
                                                        .addOnSuccessListener {
                                                            Toast.makeText(context, "Company created successfully!", Toast.LENGTH_SHORT).show()
                                                            loading = false

                                                            navController.navigate(Screen.Dashboard.route) {
                                                                popUpTo(0) { inclusive = true }
                                                                launchSingleTop = true
                                                            }
                                                        }
                                                        .addOnFailureListener { e ->
                                                            error = "Failed to save user data: ${e.message}"
                                                            loading = false
                                                        }
                                                }
                                                .addOnFailureListener { e ->
                                                    error = "Failed to create company: ${e.message}"
                                                    loading = false
                                                }
                                        } else {
                                            error = task.exception?.message ?: "Registration failed"
                                            loading = false
                                        }
                                    }
                            }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A148C))
                ) {
                    if (loading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("Create Company", color = Color.White, fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
                    }
                }

                Spacer(Modifier.height(16.dp))

                TextButton(onClick = { navController.popBackStack() }) {
                    Text("Cancel", color = Color(0xFF4A148C))
                }
            }
        }
    }
}