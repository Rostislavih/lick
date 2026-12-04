package com.rostis.lick

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.rostis.lick.feature.auth.AuthScreen
import com.rostis.lick.feature.chat.ChatScreen
import com.rostis.lick.feature.chatlist.ChatListScreen
import com.rostis.lick.ui.theme.LickTheme

/** Перед первым вызовом нужен initKoin() (его делают точки входа платформ). */
@Composable
fun App() {
    LickTheme {
        val navController = rememberNavController()
        NavHost(navController = navController, startDestination = AuthRoute) {
            composable<AuthRoute> {
                AuthScreen(onLoggedIn = {
                    navController.navigate(ChatListRoute) { popUpTo<AuthRoute> { inclusive = true } }
                })
            }
            composable<ChatListRoute> {
                ChatListScreen(onChatClick = { chatId -> navController.navigate(ChatRoute(chatId)) })
            }
            composable<ChatRoute> { entry ->
                ChatScreen(chatId = entry.toRoute<ChatRoute>().chatId, onBack = { navController.popBackStack() })
            }
        }
    }
}
