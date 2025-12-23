// screens/CompanySettingsScreen.kt
package com.example.cpms.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class StaffMemberInfo(
    val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val contact: String = "",
    val profilePhoto: String? = null,
    val joinedAt: Timestamp? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySettingsScreen(navController: NavController) {
    var companyName by remember { mutableStateOf("") }
    var companyId by remember { mutableStateOf("") }
    var staffMembers by remember { mutableStateOf<List<StaffMemberInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var isEditingName by remember { mutableStateOf(false) }
    var editedCompanyName by remember { mutableStateOf("") }

    var showRemoveMemberDialog by remember { mutableStateOf(false) }
    var memberToRemove by remember { mutableStateOf<StaffMemberInfo?>(null) }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    val db = FirebaseFirestore.getInstance()

    LaunchedEffect(currentUid) {
        if (currentUid == null) {
            loading = false
            return@LaunchedEffect
        }

        try {
            // Get user's company
            val userDoc = db.collection("users").document(currentUid).get().await()
            companyId = userDoc.getString("companyId") ?: return@LaunchedEffect

            // Get company details
            val companyDoc = db.collection("companies").document(companyId).get().await()
            companyName = companyDoc.getString("name") ?: ""
            editedCompanyName = companyName

            // Get all staff members
            val membersSnapshot = db.collection("companies")
                .document(companyId)
                .collection("members")
                .whereEqualTo("role", "staff")
                .get()
                .await()

            staffMembers = membersSnapshot.documents.mapNotNull { memberDoc ->
                val staffUid = memberDoc.id
                val userDocSnapshot = db.collection("users").document(staffUid).get().await()

                if (userDocSnapshot.exists()) {
                    StaffMemberInfo(
                        uid = staffUid,
                        firstName = userDocSnapshot.getString("firstName") ?: "",
                        lastName = userDocSnapshot.getString("lastName") ?: "",
                        email = userDocSnapshot.getString("email") ?: "",
                        contact = userDocSnapshot.getString("contact") ?: "",
                        profilePhoto = userDocSnapshot.getString("profilePhoto"),
                        joinedAt = memberDoc.getTimestamp("joinedAt")
                    )
                } else null
            }.sortedBy { it.firstName }

        } catch (e: Exception) {
            errorMessage = "Failed to load company data: ${e.message}"
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = DashboardBackground,
        topBar = {
            TopAppBar(
                title = { Text("Company Settings", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF4A148C)
                )
            )
        }
    ) { padding ->
        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4A148C))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Company Name Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Company Name",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (!isEditingName) {
                                    IconButton(onClick = { isEditingName = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            if (isEditingName) {
                                OutlinedTextField(
                                    value = editedCompanyName,
                                    onValueChange = { editedCompanyName = it },
                                    label = { Text("Company Name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedLabelColor = Color(0xFF9C27B0),
                                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                    )
                                )

                                Spacer(Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            isEditingName = false
                                            editedCompanyName = companyName
                                            errorMessage = ""
                                            successMessage = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Cancel", color = Color.White)
                                    }

                                    Button(
                                        onClick = {
                                            if (editedCompanyName.isBlank()) {
                                                errorMessage = "Company name cannot be empty"
                                                return@Button
                                            }

                                            saving = true
                                            errorMessage = ""
                                            successMessage = ""

                                            scope.launch {
                                                try {
                                                    db.collection("companies")
                                                        .document(companyId)
                                                        .update("name", editedCompanyName.trim())
                                                        .await()

                                                    companyName = editedCompanyName.trim()
                                                    successMessage = "Company name updated!"
                                                    saving = false

                                                    kotlinx.coroutines.delay(1500)
                                                    isEditingName = false
                                                    successMessage = ""
                                                } catch (e: Exception) {
                                                    errorMessage = "Failed to update: ${e.message}"
                                                    saving = false
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = !saving,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4A148C)
                                        )
                                    ) {
                                        if (saving) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text("Save")
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    companyName,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            if (errorMessage.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(errorMessage, color = Color.Red, fontSize = 14.sp)
                            }

                            if (successMessage.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(successMessage, color = Color(0xFF4CAF50), fontSize = 14.sp)
                            }
                        }
                    }
                }

                // Staff Members Section
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Staff Members",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Surface(
                                    color = Color(0xFF9C27B0),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        staffMembers.size.toString(),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Staff Members List
                if (staffMembers.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.People,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.3f),
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    "No staff members yet",
                                    fontSize = 16.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                } else {
                    items(staffMembers) { member ->
                        StaffMemberCard(
                            member = member,
                            onRemove = {
                                memberToRemove = member
                                showRemoveMemberDialog = true
                            }
                        )
                    }
                }

                // Bottom spacing
                item {
                    Spacer(Modifier.height(80.dp))
                }
            }
        }
    }

    // Remove Member Confirmation Dialog
    if (showRemoveMemberDialog && memberToRemove != null) {
        AlertDialog(
            onDismissRequest = { showRemoveMemberDialog = false },
            title = { Text("Remove Staff Member", color = Color.Red) },
            text = {
                Text(
                    "Are you sure you want to remove ${memberToRemove!!.firstName} ${memberToRemove!!.lastName} from the company? This will delete their account.",
                    color = Color.White
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                // Remove from company members
                                db.collection("companies")
                                    .document(companyId)
                                    .collection("members")
                                    .document(memberToRemove!!.uid)
                                    .delete()
                                    .await()

                                // Delete user account data
                                db.collection("users")
                                    .document(memberToRemove!!.uid)
                                    .delete()
                                    .await()

                                // Update local list
                                staffMembers = staffMembers.filter { it.uid != memberToRemove!!.uid }

                                showRemoveMemberDialog = false
                                memberToRemove = null
                            } catch (e: Exception) {
                                errorMessage = "Failed to remove member: ${e.message}"
                                showRemoveMemberDialog = false
                            }
                        }
                    }
                ) {
                    Text("Remove", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveMemberDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
            containerColor = DarkSurface
        )
    }
}

@Composable
fun StaffMemberCard(
    member: StaffMemberInfo,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Profile Photo
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF9C27B0).copy(alpha = 0.2f))
                    .border(2.dp, Color(0xFF9C27B0), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (member.profilePhoto != null) {
                    val bitmap = remember(member.profilePhoto) {
                        ImageUtils.base64ToBitmap(member.profilePhoto)
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Profile",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            // Member Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${member.firstName} ${member.lastName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    member.email,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                if (member.contact.isNotEmpty()) {
                    Text(
                        "📞 ${member.contact}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // Remove Button
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.RemoveCircle,
                    contentDescription = "Remove",
                    tint = Color.Red
                )
            }
        }
    }
}