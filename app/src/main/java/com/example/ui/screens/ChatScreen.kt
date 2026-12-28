package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.PublicPlayerCard
import com.example.data.UiState
import com.example.ui.components.PsychoAvatar
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoEmptyState
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

private val QuickEmojis = listOf("🔥", "🎯", "🏆", "💀", "👑", "⚡", "GG", "🤝")

@Composable
fun ChatScreen(
    currentUserId: String,
    chatRoomsState: UiState<List<ChatRoom>>,
    directoryState: UiState<List<PublicPlayerCard>>,
    selectedRoomId: String?,
    messagesState: UiState<List<ChatMessage>>,
    onSelectRoom: (String?) -> Unit,
    onStartDirectChat: (PublicPlayerCard) -> Unit,
    onSendMessage: (ChatRoom, String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val rooms = (chatRoomsState as? UiState.Success)?.data.orEmpty()
    val directory = (directoryState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != currentUserId }
    val activeRoom = rooms.firstOrNull { it.id == selectedRoomId }

    if (activeRoom != null) {
        BackHandler { onSelectRoom(null) }
        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        ChatRoomDetailView(
            room = activeRoom,
            currentUserId = currentUserId,
            messages = messages,
            onBack = { onSelectRoom(null) },
            onSend = { text, clear -> onSendMessage(activeRoom, text, clear) },
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("COMMS", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text("Team group channels & private 1:1 direct chat.", style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }

        // Players Online / Start DM
        if (directory.isNotEmpty()) {
            item { PsychoSectionHeader(title = "Players • Tap to Message") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(directory, key = { it.userId }) { player ->
                        PsychoCard(
                            onClick = { onStartDirectChat(player) },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.width(120.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PsychoAvatar(size = 42.dp, online = player.online)
                                Text(
                                    text = player.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PsychoBadge(text = player.roleEnum.label)
                            }
                        }
                    }
                }
            }
        }

        item { PsychoSectionHeader(title = "Active Channels") }
        if (rooms.isEmpty()) {
            item {
                PsychoEmptyState(
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    title = "No Channels Yet",
                    subtitle = "Create a team to unlock Squad Group Chat, or tap any player above for a private DM."
                )
            }
        } else {
            items(rooms, key = { it.id }) { room ->
                PsychoCard(
                    onClick = { onSelectRoom(room.id) },
                    highlighted = room.type == "TEAM",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(VoidBlack, RoundedCornerShape(6.dp))
                                .border(1.dp, PureWhite, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (room.type == "TEAM") Icons.Outlined.Groups else Icons.AutoMirrored.Outlined.Chat,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = room.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                PsychoBadge(text = room.type, inverted = room.type == "TEAM")
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${room.lastSenderName}: ${room.lastMessageText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRoomDetailView(
    room: ChatRoom,
    currentUserId: String,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Room Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidBlack)
                .border(width = 1.dp, color = CrispBorder)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to chats", tint = PureWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(room.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1)
                Text(
                    text = "${room.type} • ${room.memberUids.size} online",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverText
                )
            }
            PsychoBadge(text = "LIVE", inverted = true)
            Spacer(modifier = Modifier.width(6.dp))
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    PsychoEmptyState(
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        title = "Start the Comms",
                        subtitle = "Call your drop zone, strategy, or share emojis with the squad."
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .background(
                                    color = if (isMine) PureWhite else ObsidianCard,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isMine) PureWhite else StrongBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (!isMine) {
                                Text(
                                    text = "${msg.senderName} • ${msg.senderRole}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverText
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) VoidBlack else PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Quick Emoji Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidBlack)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QuickEmojis) { emoji ->
                Surface(
                    onClick = { draft += emoji },
                    shape = RoundedCornerShape(4.dp),
                    color = ObsidianCard,
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrispBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    }
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidBlack)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PsychoTextField(
                value = draft,
                onValueChange = { draft = it },
                label = "Message",
                placeholder = "Type message or tap emoji...",
                modifier = Modifier.weight(1f),
                testTag = "chat_message_input"
            )
            Surface(
                onClick = {
                    val toSend = draft
                    if (toSend.isNotBlank()) {
                        onSend(toSend) { draft = "" }
                    }
                },
                shape = RoundedCornerShape(4.dp),
                color = PureWhite,
                modifier = Modifier.size(48.dp).testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "Send Message",
                        tint = VoidBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
