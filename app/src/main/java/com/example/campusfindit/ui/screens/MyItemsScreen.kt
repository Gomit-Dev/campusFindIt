package com.example.campusfindit.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfindit.data.ItemRepository
import com.example.campusfindit.data.ReportedItem
import com.example.campusfindit.data.UserProfile
import com.example.campusfindit.ui.components.FilterTabButton
import com.example.campusfindit.ui.components.ItemDetailModal
import com.example.campusfindit.ui.components.formatTimeAgo
import com.google.firebase.auth.FirebaseAuth

@Composable
fun MyItemsScreen(
    userProfile: UserProfile = UserProfile(),
    onNavigateToReport: () -> Unit = {},
    onNavigateToAiMatch: ((ReportedItem?) -> Unit)? = null,
    onOpenChat: ((userId: String, userName: String, userPhone: String, itemId: String, itemTitle: String) -> Unit)? = null
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val uid = currentUser?.uid ?: ""
    val email = userProfile.email.ifBlank { currentUser?.email ?: "" }

    var userItems by remember { mutableStateOf<List<ReportedItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var selectedStatusFilter by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", "RESOLVED"
    var itemToDelete by remember { mutableStateOf<ReportedItem?>(null) }
    var selectedItemForDetail by remember { mutableStateOf<ReportedItem?>(null) }

    var showAiMatchScreen by remember { mutableStateOf(false) }
    var aiMatchTargetItem by remember { mutableStateOf<ReportedItem?>(null) }

    // Listen to real-time updates for items belonging to current user
    DisposableEffect(uid, email) {
        val registration = ItemRepository.listenToUserItems(uid, email) { items ->
            userItems = items
            isLoading = false
        }
        onDispose {
            registration.remove()
        }
    }

    val filteredItems = remember(userItems, selectedStatusFilter) {
        userItems.filter { item ->
            when (selectedStatusFilter) {
                "ACTIVE" -> item.status.equals("ACTIVE", ignoreCase = true)
                "RESOLVED" -> item.status.equals("RESOLVED", ignoreCase = true)
                else -> true
            }
        }
    }

    // Delete Confirmation Dialog
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "Delete Report?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${itemToDelete!!.title}\"? This action cannot be undone.",
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = itemToDelete?.id ?: ""
                        itemToDelete = null
                        selectedItemForDetail = null
                        if (targetId.isNotBlank()) {
                            ItemRepository.deleteItem(targetId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Item Detail View Dialog
    if (selectedItemForDetail != null) {
        ItemDetailModal(
            item = selectedItemForDetail!!,
            onOpenChat = onOpenChat,
            onDismiss = { selectedItemForDetail = null }
        )
    }

    // AI Match Page or My Items View
    if (showAiMatchScreen) {
        AiMatchScreen(
            userItems = userItems,
            userProfile = userProfile,
            initialSelectedItem = aiMatchTargetItem,
            onDismiss = {
                showAiMatchScreen = false
                aiMatchTargetItem = null
            }
        )
    } else {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "My Reported Items",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "Track, manage, and update items you have reported",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                // Status Filter Switcher Row
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterTabButton(
                            text = "All (${userItems.size})",
                            isSelected = selectedStatusFilter == "ALL",
                            activeColor = MaterialTheme.colorScheme.primary,
                            activeTextColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedStatusFilter = "ALL" }
                        )

                        FilterTabButton(
                            text = "Active (${userItems.count { it.status.equals("ACTIVE", true) }})",
                            isSelected = selectedStatusFilter == "ACTIVE",
                            activeColor = MaterialTheme.colorScheme.secondary,
                            activeTextColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedStatusFilter = "ACTIVE" }
                        )

                        FilterTabButton(
                            text = "Resolved (${userItems.count { it.status.equals("RESOLVED", true) }})",
                            isSelected = selectedStatusFilter == "RESOLVED",
                            activeColor = MaterialTheme.colorScheme.outline,
                            activeTextColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedStatusFilter = "RESOLVED" }
                        )
                    }
                }
            }

            // Main List Area
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading your reported items...",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = "No Items",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = if (userItems.isEmpty()) "No Reported Items" else "No Items in Selected Filter",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (userItems.isEmpty())
                                "You haven't posted any lost or found item reports yet."
                            else "Try selecting another status tab above.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (userItems.isEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onNavigateToReport,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Report Lost or Found Item", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MyReportItemCard(
                            item = item,
                            onClick = { selectedItemForDetail = item },
                            onToggleStatus = {
                                val newStatus = if (item.status.equals("RESOLVED", true)) "ACTIVE" else "RESOLVED"
                                ItemRepository.updateItemStatus(item.id, newStatus)
                            },
                            onDelete = { itemToDelete = item },
                            onRunAiMatch = {
                                if (onNavigateToAiMatch != null) {
                                    onNavigateToAiMatch(item)
                                } else {
                                    aiMatchTargetItem = item
                                    showAiMatchScreen = true
                                }
                            }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }

        // Floating AI Bubble (FAB)
        ExtendedFloatingActionButton(
            onClick = {
                if (onNavigateToAiMatch != null) {
                    onNavigateToAiMatch(userItems.firstOrNull())
                } else {
                    aiMatchTargetItem = userItems.firstOrNull()
                    showAiMatchScreen = true
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Match Assistant",
                    tint = Color.White
                )
            },
            text = {
                Text(
                    text = "AI Match ✨",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        )
    }
}
}

@Composable
fun MyReportItemCard(
    item: ReportedItem,
    onClick: () -> Unit,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit,
    onRunAiMatch: () -> Unit
) {
    val decodedBitmap = remember(item.imageBase64) {
        item.imageBase64?.let { base64Str ->
            try {
                val bytes = android.util.Base64.decode(base64Str, android.util.Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    val isLost = item.type == "LOST"
    val isResolved = item.status.equals("RESOLVED", ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Clickable Details Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick() }
            ) {
                // Header Row: Type Badge + Status Badge + Time Ago
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Type Badge (LOST / FOUND)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isLost) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isLost) "LOST" else "FOUND",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLost) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        // Status Badge (ACTIVE / RESOLVED)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isResolved) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (isResolved) "RESOLVED" else "ACTIVE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isResolved) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Time Ago
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatTimeAgo(item.timestamp),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title
                Text(
                    text = item.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Category & Location Row
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = item.itemType.ifBlank { "General" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = item.location,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Image Preview (if attached)
                if (decodedBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            bitmap = decodedBitmap,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Description Snippet
                Text(
                    text = item.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons Row (AI Match / Mark Resolved / Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // AI Match Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.clickable { onRunAiMatch() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Match",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AI Match ✨",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Toggle Status Button
                    OutlinedButton(
                        onClick = onToggleStatus,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isResolved) Icons.Default.Refresh else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isResolved) "Reopen" else "Resolve",
                            fontSize = 12.sp
                        )
                    }

                    // Delete Trash Button
                    IconButton(
                        onClick = onDelete
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Report",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
