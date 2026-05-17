package com.vibecoding.simplechat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

// Elegant Theme Palette Colors
val PrimaryGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF6366F1), Color(0xFF4F46E5)), // Indigo-Purple Gradient
)
val AccentColor = Color(0xFF10B981) // Emerald Green for online indicator
val NeutralDark = Color(0xFF1E293B) // Dark Slate
val NeutralLight = Color(0xFFF8FAFC) // Ice White
val BubbleMeColor = Color(0xFF6366F1)
val BubbleOtherColor = Color(0xFFE2E8F0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAppScreen(viewModel: ChatViewModel) {
    val isRegistered by viewModel.isRegistered.collectAsState()
    val activeChatPartner by viewModel.activeChatPartner.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = NeutralLight,
    ) {
        if (!isRegistered) {
            LoginScreen { nickname -> viewModel.registerNickname(nickname) }
        } else {
            if (activeChatPartner == null) {
                UsersListScreen(viewModel)
            } else {
                ChatScreen(viewModel, activeChatPartner!!)
            }
        }
    }
}

// 1. Nickname Registration Screen
@Composable
fun LoginScreen(onJoin: (String) -> Unit) {
    var nickname by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(value = false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Glowing App Icon Avatar
        Box(
            modifier = Modifier
                .size(100.dp)
                .shadow(16.dp, CircleShape)
                .background(PrimaryGradient, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "💬",
                fontSize = 46.sp,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "Welcome to SimpleChat",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = NeutralDark
        )
        Text(
            text = "Enter a nickname to instantly chat 1-on-1",
            color = Color.Gray,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 6.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(42.dp))

        OutlinedTextField(
            value = nickname,
            onValueChange = { 
                nickname = it
                isError = false
            },
            label = { Text("Choose your Nickname") },
            placeholder = { Text("e.g. alex, coder99") },
            singleLine = true,
            isError = isError,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF6366F1),
                focusedLabelColor = Color(0xFF6366F1),
                unfocusedBorderColor = Color.LightGray
            )
        )

        if (isError) {
            Text(
                text = "Nickname cannot be blank",
                color = Color.Red,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (nickname.isNotBlank()) {
                    onJoin(nickname)
                } else {
                    isError = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(8.dp, RoundedCornerShape(16.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PrimaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Start Chatting",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// 2. Active Contacts List Screen
@Composable
fun UsersListScreen(viewModel: ChatViewModel) {
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralLight)
    ) {
        // Premium Header with Connection Status
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PrimaryGradient)
                .padding(top = 32.dp, bottom = 20.dp, start = 20.dp, end = 20.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Contacts List",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    
                    // Connection State Badge
                    Surface(
                        color = when (connectionState) {
                            "Connected" -> Color.White.copy(alpha = 0.2f)
                            "Connecting..." -> Color.Yellow.copy(alpha = 0.2f)
                            else -> Color.Red.copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = connectionState,
                            color = when (connectionState) {
                                "Connected" -> Color.White
                                "Connecting..." -> Color.Yellow
                                else -> Color.Red
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Logged in as @${viewModel.currentNickname}",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }
        }

        // Contacts list
        if (registeredUsers.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "🔇",
                        fontSize = 50.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No other users registered yet.",
                        color = Color.Gray,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Wait for others to open the app!",
                        color = Color.Gray.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Direct Messages",
                        fontWeight = FontWeight.Bold,
                        color = NeutralDark.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                items(registeredUsers) { user ->
                    UserContactCard(user) {
                        viewModel.openChat(user.nickname)
                    }
                }
            }
        }
    }
}

// Individual Contact Card Component
@Composable
fun UserContactCard(user: UserStatus, onClick: () -> Unit) {
    val avatarColor = remember(user.nickname) {
        val colors = listOf(
            Color(0xFFEC4899), // Pink
            Color(0xFF3B82F6), // Blue
            Color(0xFF10B981), // Emerald
            Color(0xFFF59E0B), // Amber
            Color(0xFF8B5CF6), // Purple
            Color(0xFFEF4444)  // Red
        )
        val index = abs(user.nickname.hashCode()) % colors.size
        colors[index]
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // User Avatar Box
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .background(avatarColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = user.nickname.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "@${user.nickname}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeutralDark
                )
                Text(
                    text = if (user.isOnline) "Active now" else "Offline (Active ${formatDate(user.lastActiveAt)})",
                    color = if (user.isOnline) AccentColor else Color.Gray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Online Badge indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (user.isOnline) AccentColor else Color.LightGray)
            )
        }
    }
}

// 3. 1-to-1 Chat Conversation Screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel, partner: String) {
    val messages by viewModel.messages.collectAsState()
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    var textInput by remember { mutableStateOf("") }
    
    val listState = rememberLazyListState()

    // Find partner online status
    val isPartnerOnline = remember(registeredUsers, partner) {
        registeredUsers.find { it.nickname == partner }?.isOnline ?: false
    }

    // Scroll to the bottom when list changes
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeutralLight)
    ) {
        // Chat Action Bar Header
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "@$partner",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NeutralDark
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isPartnerOnline) AccentColor else Color.Gray)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPartnerOnline) "Active Now" else "Offline",
                            fontSize = 11.sp,
                            color = if (isPartnerOnline) AccentColor else Color.Gray
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = { viewModel.closeChat() }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = NeutralDark
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.White
            ),
            modifier = Modifier.shadow(4.dp)
        )

        // Bubble Stream Area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { message ->
                val isMe = message.sender.equals(viewModel.currentNickname, ignoreCase = true)
                ChatBubble(message = message, isMe = isMe)
            }
        }

        // Message Input Toolbar
        Surface(
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Type message...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = NeutralLight,
                        unfocusedContainerColor = NeutralLight,
                        disabledContainerColor = NeutralLight,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = false,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendMessage(textInput)
                            textInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .background(PrimaryGradient, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// Elegant chat bubble UI
@Composable
fun ChatBubble(message: ChatMessage, isMe: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isMe) BubbleMeColor else BubbleOtherColor,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 16.dp
            ),
            modifier = Modifier.shadow(1.dp, shape = RoundedCornerShape(16.dp))
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (isMe) Color.White else NeutralDark,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )
        }
        
        // Time Label
        Text(
            text = formatTime(message.timestamp),
            fontSize = 10.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp)
        )
    }
}

// Utility: format UTC Timestamp ISO Strings to clean Local formats
fun formatTime(isoTimestamp: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(isoTimestamp) ?: Date()
        
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        formatter.format(date)
    } catch (_: Exception) {
        try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
            parser.timeZone = TimeZone.getTimeZone("UTC")
            val date = parser.parse(isoTimestamp) ?: Date()
            
            val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
            formatter.format(date)
        } catch (_: Exception) {
            "Just now"
        }
    }
}

fun formatDate(isoTimestamp: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(isoTimestamp) ?: Date()
        
        val formatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        formatter.format(date)
    } catch (_: Exception) {
        "recently"
    }
}
