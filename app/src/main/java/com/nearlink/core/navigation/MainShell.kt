package com.nearlink.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearlink.features.security.viewmodel.SecurityViewModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nearlink.features.chat.presentation.screens.ChatListScreen
import com.nearlink.features.nearby.presentation.screens.NearbyScreen
import com.nearlink.features.social.presentation.screens.FeedScreen
import com.nearlink.features.profile.presentation.screens.ProfileScreen
import com.nearlink.features.videocall.presentation.screens.CallHistoryScreen
import com.nearlink.core.ui.theme.nearLink

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home.route, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Nearby.route, "Nearby", Icons.Filled.LocationOn, Icons.Outlined.LocationOn),
    BottomNavItem(Screen.Chats.route, "Chats", Icons.Filled.Chat, Icons.Outlined.Chat),
    BottomNavItem(Screen.Calls.route, "Calls", Icons.Filled.Call, Icons.Outlined.Call),
    BottomNavItem(Screen.Profile.route, "Profile", Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
fun MainShell(
    rootNavController: NavHostController,
    securityUtils: com.nearlink.core.utils.SecurityUtils = hiltViewModel<SecurityViewModel>().securityUtils
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var isAuthenticated by remember { mutableStateOf(!securityUtils.isBiometricAvailable(context)) }

    if (!isAuthenticated) {
        LaunchedEffect(Unit) {
            val activity = context as? androidx.fragment.app.FragmentActivity
            if (activity != null) {
                securityUtils.showBiometricPrompt(
                    activity = activity,
                    title = "Unlock NearLink",
                    subtitle = "Use your biometric to unlock the app",
                    onSuccess = { isAuthenticated = true },
                    onError = { /* Handle error or exit */ }
                )
            } else {
                // If context is not FragmentActivity, skip biometric or handle appropriately
                isAuthenticated = true 
            }
        }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }

    val bottomNavController = rememberNavController()
    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = bottomNavController,
            startDestination = Screen.Home.route,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Screen.Home.route) {
                FeedScreen(
                    onNavigateToCreatePost = { rootNavController.navigate(Screen.CreatePost.route) },
                    onNavigateToPostDetail = { postId -> rootNavController.navigate(Screen.PostDetail.createRoute(postId)) },
                    onNavigateToUserProfile = { uid -> rootNavController.navigate(Screen.UserProfile.createRoute(uid)) }
                )
            }

            composable(Screen.Nearby.route) {
                NearbyScreen(
                    onNavigateToUserDetail = { uid ->
                        rootNavController.navigate(Screen.UserProfile.createRoute(uid))
                    },
                    onNavigateToChat = { uid ->
                        rootNavController.navigate(Screen.ChatDetail.createRoute("temp", uid))
                    },
                    onNavigateToFilter = {
                    },
                    onNavigateToSettings = {
                        rootNavController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.Chats.route) {
                ChatListScreen(
                    onNavigateToChat = { chatId, uid ->
                        rootNavController.navigate(Screen.ChatDetail.createRoute(chatId, uid))
                    },
                    onNavigateToArchived = {
                    }
                )
            }

            composable(Screen.Calls.route) {
                CallHistoryScreen(
                    onNavigateToCall = { uid, isVideo ->
                        val route = if (isVideo) Screen.VideoCall.createRoute("new", uid, true)
                        else Screen.AudioCall.createRoute("new", uid, true)
                        rootNavController.navigate(route)
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onNavigateToEdit = { rootNavController.navigate(Screen.EditProfile.route) },
                    onNavigateToSettings = { rootNavController.navigate(Screen.Settings.route) }
                )
            }
        }

        AnimatedVisibility(
            visible = showBottomBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            NearLinkBottomNavBar(
                navController = bottomNavController,
                items = bottomNavItems,
            )
        }
    }
}

@Composable
fun NearLinkBottomNavBar(
    navController: NavController,
    items: List<BottomNavItem>,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val extColors = MaterialTheme.nearLink

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = extColors.gradientPrimary
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(extColors.bottomNavBackground)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = currentDestination?.hierarchy
                        ?.any { it.route == item.route } == true

                    BottomNavItemView(
                        item = item,
                        isSelected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
private fun BottomNavItemView(
    item: BottomNavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val extColors = MaterialTheme.nearLink
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_item_scale",
    )
    val indicatorHeight by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_indicator_height",
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BadgedBox(
                badge = {
                    if (item.badgeCount > 0) {
                        Badge(
                            containerColor = extColors.gradientAccent.first(),
                        ) {
                            Text(
                                text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                },
            ) {
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    tint = if (isSelected) {
                        extColors.gradientPrimary.first()
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .size(24.dp)
                        .scale(scale),
                )
            }
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 10.sp,
                ),
                color = if (isSelected) {
                    extColors.gradientPrimary.first()
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Box(
                modifier = Modifier
                    .height(indicatorHeight)
                    .size(width = 20.dp, height = indicatorHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(extColors.gradientPrimary)
                    ),
            )
        }
    }
}
