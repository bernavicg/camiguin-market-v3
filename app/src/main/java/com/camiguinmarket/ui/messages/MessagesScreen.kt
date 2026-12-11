package com.camiguinmarket.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.Conversation
import com.camiguinmarket.data.MessageStatus
import com.camiguinmarket.data.Sender
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate200
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

@Composable
fun MessagesScreen(
    state: MarketUiState,
    onOpenConversation: (String) -> Unit,
    onCloseConversation: () -> Unit,
    onSend: (String) -> Unit,
) {
    val open = state.selectedConversation
    if (open != null) {
        ConversationThread(
            state = state,
            conversation = open,
            onBack = onCloseConversation,
            onSend = onSend,
        )
    } else {
        ConversationList(state = state, onOpenConversation = onOpenConversation)
    }
}

@Composable
private fun ConversationList(
    state: MarketUiState,
    onOpenConversation: (String) -> Unit,
) {
    if (state.conversations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "💬", style = MaterialTheme.typography.displaySmall)
                Text(
                    text = "No messages yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = "Open a listing and ask the seller a question.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
    ) {
        items(state.conversations, key = { it.id }) { conversation ->
            ConversationRow(
                conversation = conversation,
                accountUid = state.accountUid,
                onClick = { onOpenConversation(conversation.id) },
            )
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    accountUid: String,
    onClick: () -> Unit,
) {
    val unread = conversation.unreadFor(accountUid)
    Surface(
        color = White,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = IslandLagoon, shape = RoundedCornerShape(50)) {
                Text(
                    text = conversation.otherPartyName(accountUid).take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = IslandDeep,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
            ) {
                Text(
                    text = conversation.otherPartyName(accountUid),
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = conversation.listingTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = IslandTeal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = conversation.lastMessage.ifBlank { "No messages yet" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unread > 0) {
                Surface(color = IslandTeal, shape = RoundedCornerShape(50)) {
                    Text(
                        text = unread.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationThread(
    state: MarketUiState,
    conversation: Conversation,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val messages = state.chats[conversation.listingId].orEmpty()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = IslandDeep) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.otherPartyName(state.accountUid),
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                    )
                    Text(
                        text = conversation.listingTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF99F6E4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFF8FAFC)),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(messages, key = { it.id.ifBlank { it.sentAtMillis.toString() } }) { message ->
                MessageBubble(message = message)
            }
        }

        Surface(color = White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    placeholder = { Text("Write a message...") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        onSend(input)
                        input = ""
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text(text = "Send")
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val mine = message.sender == Sender.BUYER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (mine) IslandTeal else White,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(0.8f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mine) White else Slate900,
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mine) Color(0xFFCCFBF1) else Slate500,
                    )
                    if (mine) {
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = statusLabel(message.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.status == MessageStatus.SEEN) {
                                Color(0xFF99F6E4)
                            } else {
                                Color(0xFFCCFBF1)
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun statusLabel(status: MessageStatus): String = when (status) {
    MessageStatus.SENDING -> "Sending"
    MessageStatus.SENT -> "Sent"
    MessageStatus.DELIVERED -> "Delivered"
    MessageStatus.SEEN -> "Seen"
}
