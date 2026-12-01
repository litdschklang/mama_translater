package com.example.mama_translater.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mama_translater.app.AppContainer
import com.example.mama_translater.feature.conversation.ConversationScreen
import com.example.mama_translater.feature.conversation.ConversationViewModel
import com.example.mama_translater.feature.history.HistoryDetailScreen
import com.example.mama_translater.feature.history.HistoryDetailViewModel
import com.example.mama_translater.feature.history.HistoryListScreen
import com.example.mama_translater.feature.history.HistoryViewModel
import com.example.mama_translater.feature.home.HomeScreen
import com.example.mama_translater.feature.home.HomeViewModel
import com.example.mama_translater.feature.settings.SettingsScreen
import com.example.mama_translater.feature.settings.SettingsViewModel

object Destinations {
    const val HOME = "home"
    const val CONVERSATION = "conversation"
    const val SETTINGS = "settings"
    const val HISTORY_LIST = "history_list"
    const val HISTORY_DETAIL = "history_detail/{sessionId}"
    
    fun historyDetail(sessionId: String) = "history_detail/$sessionId"
}

@Composable
fun MamaTranslateNavGraph(
    navController: NavHostController,
    container: AppContainer
) {
    NavHost(
        navController = navController,
        startDestination = Destinations.HOME
    ) {
        composable(Destinations.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.provideFactory(container.settingsRepository)
            )
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToConversation = {
                    navController.navigate(Destinations.CONVERSATION)
                },
                onNavigateToSettings = {
                    navController.navigate(Destinations.SETTINGS)
                }
            )
        }

        composable(Destinations.CONVERSATION) {
            val conversationViewModel: ConversationViewModel = viewModel(
                factory = ConversationViewModel.provideFactory(
                    container.settingsRepository,
                    container.historyRepository,
                    container.listenToSpeechUseCase,
                    container.translateTextUseCase,
                    container.speakTextUseCase
                )
            )
            ConversationScreen(
                viewModel = conversationViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHistory = { navController.navigate(Destinations.HISTORY_LIST) }
            )
        }

        composable(Destinations.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.provideFactory(container.settingsRepository)
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Destinations.HISTORY_LIST) {
            val historyViewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.provideFactory(container.historyRepository)
            )
            HistoryListScreen(
                viewModel = historyViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToDetail = { sessionId ->
                    navController.navigate(Destinations.historyDetail(sessionId))
                },
                textSize = container.settingsRepository.conversationTextSize
            )
        }

        composable(
            route = Destinations.HISTORY_DETAIL,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: ""
            val detailViewModel: HistoryDetailViewModel = viewModel(
                factory = HistoryDetailViewModel.provideFactory(
                    container.historyRepository,
                    container.speakTextUseCase,
                    sessionId
                )
            )
            HistoryDetailScreen(
                viewModel = detailViewModel,
                onNavigateBack = { navController.popBackStack() },
                textSize = container.settingsRepository.conversationTextSize
            )
        }
    }
}
