package com.example.campusfindit.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campusfindit.data.UserProfile
import com.example.campusfindit.navigation.BottomTab
import com.example.campusfindit.ui.screens.BrowseScreen
import com.example.campusfindit.ui.screens.ChatScreen
import com.example.campusfindit.ui.screens.HomeScreen
import com.example.campusfindit.ui.screens.MyItemsScreen
import com.example.campusfindit.ui.screens.ProfileScreen
import com.example.campusfindit.ui.screens.ReportScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    userProfile: UserProfile,
    onUpdateProfile: (UserProfile) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(BottomTab.HOME) }
    var isChatActive by remember { mutableStateOf(false) }

    var targetChatUserId by remember { mutableStateOf<String?>(null) }
    var targetChatUserName by remember { mutableStateOf<String?>(null) }
    var targetChatUserPhone by remember { mutableStateOf<String?>(null) }
    var targetChatItemId by remember { mutableStateOf<String?>(null) }
    var targetChatItemTitle by remember { mutableStateOf<String?>(null) }

    fun openChatWithUser(
        userId: String,
        userName: String,
        userPhone: String = "",
        itemId: String = "",
        itemTitle: String = ""
    ) {
        targetChatUserId = userId
        targetChatUserName = userName
        targetChatUserPhone = userPhone
        targetChatItemId = itemId
        targetChatItemTitle = itemTitle
        isChatActive = true
    }

    Scaffold(
        topBar = {
            if (!isChatActive) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = selectedTab.title,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        // Chat Icon replacing Notification Bell in Top App Bar
                        IconButton(onClick = { isChatActive = true }) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(8.dp)
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Open Chat",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                BottomTab.entries.forEach { tab ->
                    val isSelected = !isChatActive && selectedTab == tab
                    val icon = when (tab) {
                        BottomTab.HOME -> Icons.Default.Home
                        BottomTab.BROWSE -> Icons.Default.Search
                        BottomTab.REPORT -> Icons.Default.AddCircle
                        BottomTab.MY_ITEMS -> Icons.AutoMirrored.Filled.List
                        BottomTab.PROFILE -> Icons.Default.Person
                    }

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            isChatActive = false
                            selectedTab = tab
                        },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.title
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isChatActive) PaddingValues(bottom = innerPadding.calculateBottomPadding()) else innerPadding)
        ) {
            if (isChatActive) {
                ChatScreen(
                    userProfile = userProfile,
                    targetUserId = targetChatUserId,
                    targetUserName = targetChatUserName,
                    targetUserPhone = targetChatUserPhone,
                    targetItemId = targetChatItemId,
                    targetItemTitle = targetChatItemTitle,
                    onBackToList = {
                        targetChatUserId = null
                        targetChatUserName = null
                        targetChatUserPhone = null
                        targetChatItemId = null
                        targetChatItemTitle = null
                        isChatActive = false
                    }
                )
            } else {
                when (selectedTab) {
                    BottomTab.HOME -> HomeScreen(
                        userProfile = userProfile,
                        onNavigateToTab = { selectedTab = it },
                        onOpenChat = ::openChatWithUser
                    )
                    BottomTab.BROWSE -> BrowseScreen(
                        onOpenChat = ::openChatWithUser
                    )
                    BottomTab.REPORT -> ReportScreen(userProfile = userProfile)
                    BottomTab.MY_ITEMS -> MyItemsScreen(
                        userProfile = userProfile,
                        onNavigateToReport = { selectedTab = BottomTab.REPORT },
                        onOpenChat = ::openChatWithUser
                    )
                    BottomTab.PROFILE -> ProfileScreen(
                        userProfile = userProfile,
                        onUpdateProfile = onUpdateProfile,
                        onLogout = onLogout
                    )
                }
            }
        }
    }
}
