package com.vibecoding.simplechat

import android.util.Log
import androidx.lifecycle.ViewModel
import io.socket.client.Ack
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.net.URISyntaxException

// Data Models
data class UserStatus(
    val nickname: String,
    val isOnline: Boolean,
    val lastActiveAt: String,
)

data class ChatMessage(
    val id: String,
    val sender: String,
    val receiver: String,
    val text: String,
    val timestamp: String,
)

class ChatViewModel : ViewModel() {

    companion object {
        private const val TAG = "ChatViewModel"
        // --- Server URL ---
        // Change this to your live Render.com URL when deploying (e.g. "https://your-app.onrender.com")
        // "http://10.0.2.2:3000" refers to localhost of the host machine from the Android Emulator.
        private const val SERVER_URL = "https://vibecoded-simple-chat-server.onrender.com/"
    }

    private var socket: Socket? = null

    // --- State Variables ---
    private val _connectionState = MutableStateFlow("Disconnected")
    val connectionState: StateFlow<String> = _connectionState

    private val _isRegistered = MutableStateFlow(value = false)
    val isRegistered: StateFlow<Boolean> = _isRegistered

    private val _registeredUsers = MutableStateFlow<List<UserStatus>>(emptyList())
    val registeredUsers: StateFlow<List<UserStatus>> = _registeredUsers

    private val _activeChatPartner = MutableStateFlow<String?>(null)
    val activeChatPartner: StateFlow<String?> = _activeChatPartner

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    var currentNickname: String = ""
        private set

    private var currentConversationId: String? = null

    init {
        setupSocket()
    }

    private fun setupSocket() {
        try {
            val opts = IO.Options()
            opts.forceNew = true
            opts.reconnection = true
            
            socket = IO.socket(SERVER_URL, opts)

            socket?.on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "Socket Connected")
                _connectionState.value = "Connected"
                
                // Auto-register if nickname was already set (in case of reconnect)
                if (currentNickname.isNotEmpty()) {
                    registerNickname(currentNickname)
                }
            }

            socket?.on(Socket.EVENT_CONNECT_ERROR) { args ->
                Log.e(TAG, "Socket Connection Error: ${args.getOrNull(0)}")
                _connectionState.value = "Connection Error"
            }

            socket?.on(Socket.EVENT_DISCONNECT) {
                Log.d(TAG, "Socket Disconnected")
                _connectionState.value = "Disconnected"
            }

            // Real-time Event: Updated list of registered users and online status
            socket?.on("users_list") { args ->
                val jsonArray = args[0] as JSONArray
                val userList = mutableListOf<UserStatus>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val nickname = obj.getString("nickname")
                    
                    // Don't show ourself in the contact list
                    if (!nickname.equals(currentNickname, ignoreCase = true)) {
                        userList.add(
                            UserStatus(
                                nickname = nickname,
                                isOnline = obj.getBoolean("isOnline"),
                                lastActiveAt = obj.getString("lastActiveAt"),
                            )
                        )
                    }
                }
                _registeredUsers.value = userList.sortedByDescending { it.isOnline }
            }

            // Real-time Event: Incoming private message
            socket?.on("receive_direct_message") { args ->
                val data = args[0] as JSONObject
                val sender = data.getString("sender")
                
                // Append message if it belongs to current active chat with this sender
                if (sender.equals(_activeChatPartner.value, ignoreCase = true)) {
                    val incoming = parseChatMessage(data)
                    _messages.value += incoming
                }
            }

            // Real-time Event: Confirmation of message sent successfully
            socket?.on("message_sent_acknowledgement") { args ->
                val data = args[0] as JSONObject
                val recipient = data.getString("receiver")
                
                // Append message if we are currently looking at the chat with this recipient
                if (recipient.equals(_activeChatPartner.value, ignoreCase = true)) {
                    val ackMsg = parseChatMessage(data)
                    _messages.value += ackMsg
                }
            }

        } catch (e: URISyntaxException) {
            Log.e(TAG, "Invalid server URL", e)
        }
    }

    // Connect socket explicitly
    fun connect() {
        if (socket?.connected() == false) {
            _connectionState.value = "Connecting..."
            socket?.connect()
        }
    }

    // Register nickname on the server
    fun registerNickname(nickname: String) {
        if (nickname.isBlank()) return
        
        currentNickname = nickname.trim().lowercase()
        connect() // Ensure socket is connected

        socket?.emit("register_nickname", currentNickname, Ack { args ->
            val response = args[0] as JSONObject
            val success = response.getBoolean("success")
            if (success) {
                _isRegistered.value = true
                Log.d(TAG, "Registered successfully as $currentNickname")
            } else {
                Log.e(TAG, "Registration failed: ${response.optString("error")}")
            }
        })
    }

    // Open direct chat with another user
    fun openChat(partnerNickname: String) {
        _activeChatPartner.value = partnerNickname
        _messages.value = emptyList() // clear display temporarily

        val payload = JSONObject().apply {
            put("sender", currentNickname)
            put("receiver", partnerNickname)
        }

        socket?.emit("get_chat_history", payload, Ack { args ->
            val response = args[0] as JSONObject
            if (response.getBoolean("success")) {
                currentConversationId = response.getString("conversationId")
                val history = response.getJSONArray("history")
                val list = mutableListOf<ChatMessage>()
                for (i in 0 until history.length()) {
                    list.add(parseChatMessage(history.getJSONObject(i)))
                }
                _messages.value = list
                Log.d(TAG, "Loaded ${list.size} messages for conversation $currentConversationId")
            }
        })
    }

    // Close direct chat and return to user list
    fun closeChat() {
        _activeChatPartner.value = null
        currentConversationId = null
        _messages.value = emptyList()
    }

    // Send direct message to the active partner
    fun sendMessage(text: String) {
        val partner = _activeChatPartner.value ?: return
        val convId = currentConversationId ?: return
        if (text.isBlank()) return

        val payload = JSONObject().apply {
            put("conversationId", convId)
            put("sender", currentNickname)
            put("receiver", partner)
            put("text", text.trim())
        }

        socket?.emit("send_direct_message", payload)
    }

    // Helper: parse chat message from socket JSON payload
    private fun parseChatMessage(obj: JSONObject): ChatMessage {
        return ChatMessage(
            id = obj.getString("id"),
            sender = obj.getString("sender"),
            receiver = obj.getString("receiver"),
            text = obj.getString("text"),
            timestamp = obj.getString("timestamp")
        )
    }

    override fun onCleared() {
        super.onCleared()
        socket?.disconnect()
        socket?.off()
    }
}
