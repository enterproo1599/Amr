package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RoadAxis
import com.example.domain.TeamChatMessage
import com.example.ui.theme.LocalAlRifVisualConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreTeamChatTab(
    messages: List<TeamChatMessage>,
    roads: List<RoadAxis>,
    telegramGroupUrl: String,
    isAr: Boolean,
    onSendMessage: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    var messageDraft by remember { mutableStateOf("") }
    var selectedRoadTag by remember { mutableStateOf("") }
    var telegramError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = visualConfig.cardBorder(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isAr) "الربط مع مجموعة تليجرام المكتب" else "Office Telegram Group",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = if (telegramGroupUrl.isBlank()) {
                                if (isAr) "لم يقم مدير النظام بتعيين رابط مجموعة تليجرام بعد (من تبويب الإعدادات)." else "Admin has not configured a Telegram group link yet."
                            } else {
                                telegramGroupUrl
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (telegramGroupUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val safeUrl = if (telegramGroupUrl.startsWith("http", ignoreCase = true)) {
                                            telegramGroupUrl
                                        } else {
                                            "https://$telegramGroupUrl"
                                        }
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                    }.onFailure {
                                        telegramError = if (isAr) "تعذر فتح رابط تليجرام على هذا الجهاز" else "Unable to open Telegram URL"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_telegram_group_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isAr) "فتح مجموعة تليجرام مباشرة" else "Open Telegram Group")
                            }
                        }
                        if (telegramError != null) {
                            Text(telegramError!!, color = semantic.rejectedFg, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isAr) "غرفة محادثات مكتب د/ حسن مهدي وفريق الموقع (${messages.size})" else "Site & Office Team Chat (${messages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (messages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = visualConfig.cardBorder(),
                    ) {
                        Text(
                            text = if (isAr) "لا توجد رسائل بعد — اكتب أول رسالة لتنسيق استلامات اليوم." else "No messages yet — send the first update.",
                            modifier = Modifier.padding(14.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = visualConfig.cardBorder(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${msg.senderName} • ${msg.senderRole}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = SimpleDateFormat("HH:mm", Locale.US).format(Date(msg.createdAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (msg.roadCode.isNotBlank()) {
                                Surface(
                                    color = semantic.infoBg,
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = msg.roadCode,
                                        color = semantic.infoFg,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = visualConfig.cardBorder(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedRoadTag.isBlank(),
                        onClick = { selectedRoadTag = "" },
                        label = { Text(if (isAr) "عام" else "General") },
                    )
                    roads.take(3).forEach { r ->
                        FilterChip(
                            selected = selectedRoadTag == r.code,
                            onClick = { selectedRoadTag = r.code },
                            label = { Text(r.code) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it },
                        placeholder = { Text(if (isAr) "اكتب رسالة لفريق العمل..." else "Write message to team...") },
                        maxLines = 3,
                        modifier = Modifier.weight(1f).testTag("team_chat_input"),
                    )
                    Button(
                        onClick = {
                            if (messageDraft.isNotBlank()) {
                                onSendMessage(messageDraft.trim(), selectedRoadTag)
                                messageDraft = ""
                            }
                        },
                        enabled = messageDraft.isNotBlank(),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("team_chat_send_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }
}
