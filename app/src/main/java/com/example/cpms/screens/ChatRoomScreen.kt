// screens/ChatRoomScreen.kt
package com.example.cpms.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.cpms.utils.ImageUtils
import com.example.cpms.viewmodel.ChatViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    navController: NavController,
    chatId: String,
    chatViewModel: ChatViewModel
) {
    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    var selectedImage by remember { mutableStateOf<String?>(null) }
    var typingJob by remember { mutableStateOf<Job?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val base64 = ImageUtils.uriToBase64(context, it)
            selectedImage = base64
        }
    }

    // Load company and start listening
    LaunchedEffect(chatId) {
        chatViewModel.loadCompanyId()
        chatViewModel.listenToMessages(chatId)
        chatViewModel.listenToTypingIndicators(chatId)

        // Get chat name
        val chat = chatViewModel.chatRooms.find { it.id == chatId }
        chatViewModel.currentChatName.value = chat?.name ?: "Chat"
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(chatViewModel.messages.size) {
        if (chatViewModel.messages.isNotEmpty()) {
            delay(100)
            listState.animateScrollToItem(chatViewModel.messages.size - 1)
        }
    }

    // Cleanup on screen exit
    DisposableEffect(Unit) {
        onDispose {
            scope.launch {
                chatViewModel.clearTypingIndicator(chatId)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            chatViewModel.currentChatName.value,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        if (chatViewModel.typingUsers.isNotEmpty()) {
                            Text(
                                "${chatViewModel.typingUsers.first().userName} is typing...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Error message
            if (chatViewModel.errorMessage.value != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            chatViewModel.errorMessage.value ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { chatViewModel.errorMessage.value = null }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chatViewModel.messages, key = { it.id }) { message ->
                    ChatBubble(
                        message = message,
                        isSent = message.senderId == currentUserId,
                        onEdit = { msgId, newText ->
                            scope.launch {
                                chatViewModel.editMessage(msgId, newText)
                            }
                        },
                        onDelete = { msgId ->
                            scope.launch {
                                chatViewModel.deleteMessage(msgId)
                            }
                        },
                        onReact = { msgId, emoji ->
                            scope.launch {
                                chatViewModel.addReaction(msgId, emoji)
                            }
                        }
                    )
                }
            }

            // Image Preview
            if (selectedImage != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bitmap = remember(selectedImage) {
                            selectedImage?.let { ImageUtils.base64ToBitmap(it) }
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Selected Image",
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Photo attached",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { selectedImage = null }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Input Bar
            ChatInputBar(
                message = messageText,
                onMessageChange = {
                    messageText = it

                    // Send typing indicator
                    typingJob?.cancel()
                    typingJob = scope.launch {
                        chatViewModel.sendTypingIndicator(chatId)
                        delay(2000)
                    }
                },
                onSend = {
                    if (messageText.isBlank() && selectedImage == null) return@ChatInputBar

                    scope.launch {
                        chatViewModel.sendMessage(
                            chatId = chatId,
                            text = messageText.trim(),
                            imageBase64 = selectedImage
                        )
                        messageText = ""
                        selectedImage = null
                        typingJob?.cancel()
                    }
                },
                onAttachImage = { imagePicker.launch("image/*") },
                isSending = chatViewModel.isSending.value
            )
        }
    }
}

@Composable
fun ChatInputBar(
    message: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachImage: () -> Unit,
    isSending: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onAttachImage,
            enabled = !isSending
        ) {
            Icon(
                Icons.Default.Image,
                contentDescription = "Attach Image",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        OutlinedTextField(
            value = message,
            onValueChange = onMessageChange,
            placeholder = {
                Text(
                    "Type a message...",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(24.dp),
            enabled = !isSending,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        )

        Spacer(Modifier.width(8.dp))

        IconButton(
            onClick = onSend,
            enabled = !isSending && message.isNotBlank(),
            modifier = Modifier
                .size(48.dp)
                .background(
                    if (isSending) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.tertiary,
                    CircleShape
                )
        ) {
            if (isSending) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatBubble(
    message: com.example.cpms.viewmodel.ChatMessage,
    isSent: Boolean,
    onEdit: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onReact: (String, String) -> Unit
) {
    val bubbleColor = if (isSent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    var showMenu by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReactions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val timeStr = message.sentAt?.toDate()?.let { date ->
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    } ?: ""

    // Get initials for avatar
    val initials = remember(message.senderName) {
        message.senderName
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
            .ifBlank { "?" }
    }

    // Generate consistent color from sender ID
    val avatarColor = remember(message.senderId) {
        val colors = listOf(
            Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF673AB7),
            Color(0xFF3F51B5), Color(0xFF2196F3), Color(0xFF00BCD4),
            Color(0xFF009688), Color(0xFF4CAF50), Color(0xFFFF9800), Color(0xFFFF5722)
        )
        colors[message.senderId.hashCode().mod(colors.size)]
    }

    if (isSent) {
        // Sent messages (right aligned, no avatar)
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { showMenu = true }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .background(bubbleColor, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    MessageContent(message, textColor, timeStr)
                }

                MessageContextMenu(
                    showMenu = showMenu,
                    onDismiss = { showMenu = false },
                    isSent = isSent,
                    onReact = {
                        showMenu = false
                        showReactions = true
                    },
                    onEdit = {
                        showMenu = false
                        showEditDialog = true
                    },
                    onDelete = {
                        showMenu = false
                        showDeleteConfirm = true
                    }
                )
            }

            if (message.reactions.isNotEmpty()) {
                MessageReactions(
                    reactions = message.reactions,
                    onReactionClick = { emoji -> onReact(message.id, emoji) }
                )
            }
        }
    } else {
        // Received messages (left aligned, with avatar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            // Profile Picture with INITIALS ONLY
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(avatarColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            ) {
                // Sender name
                Text(
                    message.senderName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = avatarColor,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { showMenu = true }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .background(bubbleColor, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        MessageContent(message, textColor, timeStr)
                    }

                    MessageContextMenu(
                        showMenu = showMenu,
                        onDismiss = { showMenu = false },
                        isSent = isSent,
                        onReact = {
                            showMenu = false
                            showReactions = true
                        },
                        onEdit = {
                            showMenu = false
                            showEditDialog = true
                        },
                        onDelete = {
                            showMenu = false
                            showDeleteConfirm = true
                        }
                    )
                }

                if (message.reactions.isNotEmpty()) {
                    MessageReactions(
                        reactions = message.reactions,
                        onReactionClick = { emoji -> onReact(message.id, emoji) }
                    )
                }
            }
        }
    }

    // Dialogs
    EditMessageDialog(
        show = showEditDialog,
        initialText = message.text,
        onDismiss = { showEditDialog = false },
        onConfirm = { newText ->
            onEdit(message.id, newText)
            showEditDialog = false
        }
    )

    DeleteConfirmDialog(
        show = showDeleteConfirm,
        onDismiss = { showDeleteConfirm = false },
        onConfirm = {
            onDelete(message.id)
            showDeleteConfirm = false
        }
    )

    ReactionPickerDialog(
        show = showReactions,
        onDismiss = { showReactions = false },
        onReactionSelected = { emoji ->
            onReact(message.id, emoji)
            showReactions = false
        }
    )
}

@Composable
private fun MessageContent(
    message: com.example.cpms.viewmodel.ChatMessage,
    textColor: Color,
    timeStr: String
) {
    // Image
    if (message.imageBase64 != null) {
        val bitmap = remember(message.imageBase64) {
            ImageUtils.base64ToBitmap(message.imageBase64)
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Message Image",
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            if (message.text.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Text
    if (message.text.isNotBlank()) {
        Text(
            message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor
        )
    }

    // Time and edited indicator
    Row(
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (message.edited) {
            Text(
                "edited",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.5f),
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            timeStr,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun MessageContextMenu(
    showMenu: Boolean,
    onDismiss: () -> Unit,
    isSent: Boolean,
    onReact: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = showMenu,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("React") },
            onClick = onReact,
            leadingIcon = { Icon(Icons.Default.EmojiEmotions, contentDescription = null) }
        )
        if (isSent) {
            DropdownMenuItem(
                text = { Text("Edit") },
                onClick = onEdit,
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
            )
            DropdownMenuItem(
                text = { Text("Delete") },
                onClick = onDelete,
                leadingIcon = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
    }
}

@Composable
private fun MessageReactions(
    reactions: Map<String, List<String>>,
    onReactionClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        reactions.forEach { (emoji, users) ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clickable { onReactionClick(emoji) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(emoji, style = MaterialTheme.typography.bodyMedium)
                    if (users.size > 1) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            users.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditMessageDialog(
    show: Boolean,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    if (!show) return

    var editText by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Message") },
        text = {
            OutlinedTextField(
                value = editText,
                onValueChange = { editText = it },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (editText.isNotBlank()) onConfirm(editText) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
private fun DeleteConfirmDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (!show) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Message") },
        text = { Text("Are you sure you want to delete this message?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
private fun ReactionPickerDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onReactionSelected: (String) -> Unit
) {
    if (!show) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("React to message") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("👍", "❤️", "😂", "😮", "😢", "🎉").forEach { emoji ->
                    Text(
                        emoji,
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.clickable { onReactionSelected(emoji) }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}