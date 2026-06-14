package com.nearlink.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import com.nearlink.features.auth.presentation.screens.*
import com.nearlink.features.videocall.presentation.screens.VideoCallScreen
import com.nearlink.features.chat.presentation.screens.ChatDetailScreen
import com.nearlink.features.social.presentation.screens.PostDetailScreen
import com.nearlink.features.social.presentation.screens.CreatePostScreen
import com.nearlink.features.profile.presentation.screens.ProfileSetupScreen
import com.nearlink.features.profile.presentation.screens.ProfileScreen
import com.nearlink.features.nearby.presentation.screens.NearbySettingsScreen

private const val NAV_ANIM_DURATION = 300

@Composable
fun NearLinkNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier,
        enterTransition = {
            fadeIn(animationSpec = tween(NAV_ANIM_DURATION)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(NAV_ANIM_DURATION),
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(NAV_ANIM_DURATION)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(NAV_ANIM_DURATION),
                )
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(NAV_ANIM_DURATION)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(NAV_ANIM_DURATION),
                )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(NAV_ANIM_DURATION)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(NAV_ANIM_DURATION),
                )
        },
    ) {
        // ── Splash ────────────────────────────────────────────────────────────
        composable(
            route = Screen.Splash.route,
            enterTransition = { fadeIn(tween(500)) },
            exitTransition = { fadeOut(tween(500)) },
        ) {
            SplashScreen(
                onNavigateToWelcome = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToEmailVerification = {
                    navController.navigate(Screen.EmailVerification.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToProfileSetup = {
                    navController.navigate(Screen.ProfileSetup.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.MainShell.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
            )
        }

        // ── Onboarding ────────────────────────────────────────────────────────
        composable(
            route = Screen.Onboarding.route,
            enterTransition = { fadeIn(tween(600)) },
            exitTransition = {
                fadeOut(tween(400)) + slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start, tween(400)
                )
            },
        ) {
            WelcomeScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
                onNavigateToSignup = {
                    navController.navigate(Screen.Signup.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
            )
        }

        // ── Auth Graph ────────────────────────────────────────────────────────
        navigation(
            startDestination = Screen.Login.route,
            route = NavGraph.AUTH,
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToSignup = { navController.navigate(Screen.Signup.route) },
                    onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) },
                    onNavigateToHome = {
                        navController.navigate(Screen.MainShell.route) {
                            popUpTo(NavGraph.AUTH) { inclusive = true }
                        }
                    },
                    onNavigateToEmailVerification = {
                        navController.navigate(Screen.EmailVerification.route)
                    }
                )
            }

            composable(Screen.Signup.route) {
                SignupScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToLogin = { navController.navigate(Screen.Login.route) },
                    onNavigateToEmailVerification = {
                        navController.navigate(Screen.EmailVerification.route)
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.MainShell.route) {
                            popUpTo(NavGraph.AUTH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.ForgotPassword.route) {
                ForgotPasswordScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable(Screen.EmailVerification.route) {
                EmailVerificationScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.MainShell.route) {
                            popUpTo(NavGraph.AUTH) { inclusive = true }
                        }
                    },
                    onNavigateToWelcome = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(NavGraph.AUTH) { inclusive = true }
                        }
                    }
                )
            }
        }

        // ── Main Shell ────────────────────────────────────────────────────────
        composable(
            route = Screen.MainShell.route,
            enterTransition = {
                fadeIn(tween(400)) + scaleIn(tween(400), initialScale = 0.96f)
            },
            exitTransition = {
                fadeOut(tween(300)) + scaleOut(tween(300), targetScale = 0.96f)
            },
        ) {
            MainShell(rootNavController = navController)
        }

        // ── Chat Detail ───────────────────────────────────────────────────────
        composable(
            route = Screen.ChatDetail.route,
            arguments = listOf(
                navArgument(Screen.ChatDetail.ARG_CHAT_ID) { type = NavType.StringType },
                navArgument(Screen.ChatDetail.ARG_USER_ID) { type = NavType.StringType },
            ),
        ) { backStack ->
            val chatId = backStack.arguments?.getString(Screen.ChatDetail.ARG_CHAT_ID) ?: ""
            val userId = backStack.arguments?.getString(Screen.ChatDetail.ARG_USER_ID) ?: ""
            ChatDetailScreen(
                chatId = chatId,
                otherUserId = userId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMediaViewer = { _, _ -> }
            )
        }

        // ── Video Call ────────────────────────────────────────────────────────
        composable(
            route = Screen.VideoCall.route,
            arguments = listOf(
                navArgument(Screen.VideoCall.ARG_CALL_ID) { type = NavType.StringType },
                navArgument(Screen.VideoCall.ARG_USER_ID) { type = NavType.StringType },
                navArgument(Screen.VideoCall.ARG_IS_OUTGOING) { type = NavType.BoolType },
            )
        ) { backStack ->
            val userId = backStack.arguments?.getString(Screen.VideoCall.ARG_USER_ID) ?: ""
            VideoCallScreen(
                targetUserId = userId,
                callType = com.nearlink.features.videocall.domain.model.CallType.VIDEO,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Social ────────────────────────────────────────────────────────────
        composable(Screen.CreatePost.route) {
            CreatePostScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = Screen.PostDetail.route,
            arguments = listOf(navArgument(Screen.PostDetail.ARG_POST_ID) { type = NavType.StringType })
        ) { backStack ->
            val postId = backStack.arguments?.getString(Screen.PostDetail.ARG_POST_ID) ?: ""
            PostDetailScreen(postId = postId, onNavigateBack = { navController.popBackStack() })
        }

        // ── Profile ───────────────────────────────────────────────────────────
        composable(
            route = Screen.UserProfile.route,
            arguments = listOf(navArgument(Screen.UserProfile.ARG_USER_ID) { type = NavType.StringType })
        ) { backStack ->
            val userId = backStack.arguments?.getString(Screen.UserProfile.ARG_USER_ID) ?: ""
            ProfileScreen(
                userId = userId,
                onNavigateToEdit = { navController.navigate(Screen.EditProfile.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.ProfileSetup.route) {
            ProfileSetupScreen(
                onComplete = {
                    navController.navigate(Screen.MainShell.route) {
                        popUpTo(Screen.ProfileSetup.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            NearbySettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
