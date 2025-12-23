// screens/JoinCompanyScreen.kt
package com.example.cpms.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.utils.ImageUtils
import com.example.cpms.utils.NotificationHelper.sendPushNotification
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinCompanyScreen(navController: NavController) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var selectedCompany by remember { mutableStateOf<String?>(null) }
    var selectedCompanyName by remember { mutableStateOf<String?>("") }
    var profilePhotoBase64 by remember { mutableStateOf<String?>(null) }

    var companies by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }

    var showInfoDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Image picker for profile photo
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val base64 = ImageUtils.uriToBase64(context, it)
            profilePhotoBase64 = base64
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        try {
            val snapshot = FirebaseFirestore.getInstance()
                .collection("companies")
                .get()
                .await()

            if (snapshot.isEmpty) {
                error = "No companies available yet"
            } else {
                companies = snapshot.documents.mapNotNull { doc ->
                    doc.getString("name")?.let { doc.id to it }
                }
            }
        } catch (e: Exception) {
            error = "Failed to load companies: ${e.message}"
        } finally {
            loading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF4A148C))
            .padding(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Request to Join Company",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4A148C)
                    )

                    Spacer(Modifier.height(24.dp))

                    if (loading) {
                        CircularProgressIndicator(color = Color(0xFF4A148C))
                        Spacer(Modifier.height(16.dp))
                        Text("Loading companies...", color = Color.Gray)
                    } else {
                        // Profile Photo Section
                        Text(
                            "Profile Photo *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Spacer(Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF5F5F5))
                                .border(2.dp, Color(0xFF4A148C), CircleShape)
                                .clickable { imagePicker.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            if (profilePhotoBase64 != null) {
                                val bitmap = remember(profilePhotoBase64) {
                                    ImageUtils.base64ToBitmap(profilePhotoBase64!!)
                                }
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Default.AddAPhoto,
                                        contentDescription = "Add Photo",
                                        tint = Color(0xFF4A148C),
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Tap to add photo",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it.trim() },
                            label = { Text("First Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it.trim() },
                            label = { Text("Last Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = contact,
                            onValueChange = { contact = it.trim() },
                            label = { Text("Contact Number *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(Icons.Default.Phone, contentDescription = null)
                            }
                        )

                        Spacer(Modifier.height(16.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it.trim().lowercase() },
                            label = { Text("Email *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null)
                            }
                        )

                        Spacer(Modifier.height(16.dp))

                        var expanded by remember { mutableStateOf(false) }

                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedCompanyName ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Company *") },
                                placeholder = { Text("Select a company") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = {
                                    Icon(Icons.Default.Business, contentDescription = null)
                                }
                            )

                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                if (companies.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No companies available") },
                                        onClick = {}
                                    )
                                } else {
                                    companies.forEach { (id, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name) },
                                            onClick = {
                                                selectedCompany = id
                                                selectedCompanyName = name
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (error.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(error, color = Color.Red, fontSize = 14.sp)
                        }

                        if (success) {
                            Spacer(Modifier.height(16.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        "Request sent successfully!\nWaiting for owner approval.",
                                        color = Color(0xFF2E7D32),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(32.dp))

                        Button(
                            onClick = {
                                error = ""

                                // Validation
                                when {
                                    firstName.isBlank() -> error = "First name is required"
                                    lastName.isBlank() -> error = "Last name is required"
                                    contact.isBlank() -> error = "Contact number is required"
                                    email.isBlank() -> error = "Email is required"
                                    selectedCompany == null -> error = "Please select a company"
                                    profilePhotoBase64 == null -> error = "Profile photo is required"
                                    else -> {
                                        submitting = true

                                        val db = FirebaseFirestore.getInstance()

                                        // Check if email is already in use
                                        db.collection("users")
                                            .whereEqualTo("email", email)
                                            .get()
                                            .addOnSuccessListener { userSnapshot ->
                                                if (!userSnapshot.isEmpty) {
                                                    error = "This email is already registered"
                                                    submitting = false
                                                    return@addOnSuccessListener
                                                }

                                                // Check if there's already a pending request with this email
                                                db.collection("join_requests")
                                                    .whereEqualTo("email", email)
                                                    .whereEqualTo("status", "pending")
                                                    .get()
                                                    .addOnSuccessListener { requestSnapshot ->
                                                        if (!requestSnapshot.isEmpty) {
                                                            error = "You already have a pending request with this email"
                                                            submitting = false
                                                            return@addOnSuccessListener
                                                        }

                                                        // All checks passed, create the request
                                                        val requestData = hashMapOf<String, Any>(
                                                            "firstName" to firstName,
                                                            "lastName" to lastName,
                                                            "contact" to contact,
                                                            "email" to email,
                                                            "companyId" to selectedCompany!!,
                                                            "profilePhoto" to profilePhotoBase64!!,
                                                            "status" to "pending",
                                                            "requestedAt" to Timestamp.now()
                                                        )

                                                        db.collection("join_requests")
                                                            .add(requestData)
                                                            .addOnSuccessListener { requestDoc ->
                                                                // Get ownerId
                                                                db.collection("companies")
                                                                    .document(selectedCompany!!)
                                                                    .get()
                                                                    .addOnSuccessListener { companyDoc ->
                                                                        val ownerUid = companyDoc.getString("ownerId")
                                                                        if (ownerUid == null) {
                                                                            error = "Company has no owner"
                                                                            submitting = false
                                                                            return@addOnSuccessListener
                                                                        }

                                                                        // Send notification to owner
                                                                        val notificationData = hashMapOf<String, Any>(
                                                                            "userId" to ownerUid,
                                                                            "title" to "New Join Request",
                                                                            "body" to "$firstName $lastName wants to join your company",
                                                                            "type" to "join_request",
                                                                            "requestId" to requestDoc.id,
                                                                            "requestData" to requestData,
                                                                            "read" to false,
                                                                            "createdAt" to Timestamp.now()
                                                                        )

                                                                        db.collection("notifications")
                                                                            .add(notificationData)
                                                                            .addOnSuccessListener {
                                                                                success = true
                                                                                submitting = false

                                                                                // Send push notification to owner
                                                                                CoroutineScope(Dispatchers.IO).launch {
                                                                                    try {
                                                                                        sendPushNotification(
                                                                                            userId = ownerUid,
                                                                                            title = "New Join Request",
                                                                                            body = "$firstName $lastName wants to join your company",
                                                                                            type = "join_request",
                                                                                            projectId = null,
                                                                                            taskId = null
                                                                                        )
                                                                                    } catch (e: Exception) {
                                                                                        println("Error sending push notification: ${e.message}")
                                                                                    }
                                                                                }
                                                                            }
                                                                            .addOnFailureListener { e ->
                                                                                error = "Request sent, but notification failed: ${e.message}"
                                                                                submitting = false
                                                                            }
                                                                    }
                                                                    .addOnFailureListener {
                                                                        error = "Failed to send notification"
                                                                        submitting = false
                                                                    }
                                                            }
                                                            .addOnFailureListener { e ->
                                                                error = "Failed to send request: ${e.message}"
                                                                submitting = false
                                                            }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        error = "Failed to check existing requests: ${e.message}"
                                                        submitting = false
                                                    }
                                            }
                                            .addOnFailureListener { e ->
                                                error = "Failed to verify email: ${e.message}"
                                                submitting = false
                                            }
                                    }
                                }
                            },
                            enabled = !loading && !submitting && !success,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A148C))
                        ) {
                            if (submitting) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Text("Submit Request", fontSize = 18.sp, color = Color.White)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        TextButton(onClick = { navController.popBackStack() }) {
                            Text("Cancel", color = Color(0xFF4A148C))
                        }
                    }
                }
            }

            // FLOATING INFO BUTTON
            IconButton(
                onClick = { showInfoDialog = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 20.dp, y = (-28).dp)
                    .size(56.dp)
                    .shadow(12.dp, CircleShape)
                    .background(Color(0xFFA361FF), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "How it works",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }

    // INFO DIALOG
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("How it works", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "1. Upload your profile photo\n" +
                            "2. Fill in all required information\n" +
                            "3. Select the company you want to join\n" +
                            "4. Submit your request\n\n" +
                            "The company owner will review your request and approve or reject it.\n\n" +
                            "Once approved, you will receive an email with your login credentials.",
                    lineHeight = 24.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Got it", color = Color(0xFF4A148C))
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}