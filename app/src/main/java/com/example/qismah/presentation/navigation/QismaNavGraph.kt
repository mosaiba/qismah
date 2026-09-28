package com.example.qismah.presentation.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.qismah.R
import com.example.qismah.presentation.auth.LoginScreen
import com.example.qismah.presentation.auth.SignupScreen
import com.example.qismah.presentation.expenses.add.AddExpenseScreen
import com.example.qismah.presentation.friends.FriendsScreen
import com.example.qismah.presentation.groups.create.CreateGroupScreen
import com.example.qismah.presentation.groups.details.GroupDetailsScreen
import com.example.qismah.presentation.groups.list.GroupsScreen
import com.example.qismah.presentation.notifications.NotificationsScreen
import com.example.qismah.presentation.notifications.NotificationsViewModel
import com.example.qismah.presentation.profile.EditProfileScreen
import com.example.qismah.presentation.settings.SettingsScreen

private data class Tab(val route: String, val icon: ImageVector, val labelRes: Int)

private val MAIN_TABS = listOf(
    Tab(Routes.GROUPS, Icons.Filled.Group, R.string.groups),
    Tab(Routes.FRIENDS, Icons.Filled.People, R.string.friends),
    Tab(Routes.NOTIFICATIONS, Icons.Filled.Notifications, R.string.notifications),
    Tab(Routes.SETTINGS, Icons.Filled.Settings, R.string.settings)
)

private val TAB_ROUTES = MAIN_TABS.map { it.route }.toSet()

/**
 * مخطط التنقل: شريط سفلي (مجموعات/أصدقاء/نشاط) للتبويبات،
 * وشاشات التفاصيل فوقها بدون الشريط. الجذر يبدّل مخططي
 * المصادقة والرئيسية حسب sessionState.
 */
@Composable
fun QismaNavGraph(
    startLoggedIn: Boolean,
    startGroupId: String = "",
    startTab: Int = 0,
    modifier: Modifier = Modifier
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in TAB_ROUTES
    val notifVm: NotificationsViewModel = hiltViewModel()
    val unread by notifVm.unreadCount.collectAsStateWithLifecycle()

    // Deep link from a push (money/mention): jump straight into the group,
    // optionally onto a specific tab (mention -> chat tab).
    androidx.compose.runtime.LaunchedEffect(startLoggedIn, startGroupId, startTab) {
        if (startLoggedIn && startGroupId.isNotBlank()) {
            nav.navigate(Routes.groupDetails(startGroupId, startTab)) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                val haptic = LocalHapticFeedback.current
                NavigationBar {
                    MAIN_TABS.forEach { tab ->
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (tab.route == Routes.NOTIFICATIONS && unread > 0) {
                                    androidx.compose.material3.BadgedBox(
                                        badge = { Badge { Text("$unread") } }
                                    ) {
                                        Icon(tab.icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors()
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = if (startLoggedIn) Routes.GROUPS else Routes.LOGIN,
            modifier = Modifier.padding(padding),
            // انتقالات ناعمة بين كل الشاشات (انزلاق + تلاشي).
            enterTransition = {
                slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))
            },
            exitTransition = {
                slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(300))
            },
            popEnterTransition = {
                slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(300))
            },
            popExitTransition = {
                slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(300))
            }
        ) {
            composable(Routes.LOGIN) {
                LoginScreen(onSignupClick = { nav.navigate(Routes.SIGNUP) })
            }
            composable(Routes.SIGNUP) {
                SignupScreen(onLoginClick = { nav.popBackStack() })
            }
            composable(Routes.GROUPS) {
                GroupsScreen(
                    onCreateGroup = { nav.navigate(Routes.CREATE_GROUP) },
                    onGroupClick = { id -> nav.navigate(Routes.groupDetails(id)) }
                )
            }
            composable(Routes.FRIENDS) {
                FriendsScreen(onBack = { nav.popBackStack() }, showBack = false)
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    onGroupClick = { id -> nav.navigate(Routes.groupDetails(id)) },
                    vm = notifVm
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onEditProfile = { nav.navigate(Routes.EDIT_PROFILE) }
                )
            }
            composable(Routes.EDIT_PROFILE) {
                EditProfileScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.CREATE_GROUP) {
                CreateGroupScreen(
                    onBack = { nav.popBackStack() },
                    onCreated = { id ->
                        nav.popBackStack()
                        nav.navigate(Routes.groupDetails(id))
                    }
                )
            }
            composable(
                route = "${Routes.GROUP_DETAILS}/{${Routes.ARG_GROUP_ID}}?${Routes.ARG_TAB}={${Routes.ARG_TAB}}",
                arguments = listOf(
                    navArgument(Routes.ARG_GROUP_ID) { type = NavType.StringType },
                    navArgument(Routes.ARG_TAB) {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { entry ->
                GroupDetailsScreen(
                    onBack = { nav.popBackStack() },
                    onAddExpense = { id -> nav.navigate(Routes.addExpense(id)) },
                    onEditExpense = { gid, eid -> nav.navigate(Routes.editExpense(gid, eid)) },
                    initialTab = entry.arguments?.getInt(Routes.ARG_TAB) ?: 0
                )
            }
            composable(
                route = "${Routes.ADD_EXPENSE}/{${Routes.ARG_GROUP_ID}}",
                arguments = listOf(
                    navArgument(Routes.ARG_GROUP_ID) { type = NavType.StringType }
                )
            ) {
                AddExpenseScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
            composable(
                route = "${Routes.EDIT_EXPENSE}/{${Routes.ARG_GROUP_ID}}/{${Routes.ARG_EXPENSE_ID}}",
                arguments = listOf(
                    navArgument(Routes.ARG_GROUP_ID) { type = NavType.StringType },
                    navArgument(Routes.ARG_EXPENSE_ID) { type = NavType.StringType }
                )
            ) {
                AddExpenseScreen(
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() }
                )
            }
        }
    }
}
