package com.example.mama_translater.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.mama_translater.app.AppContainer
import com.example.mama_translater.core.model.TranslationDirection
import com.example.mama_translater.feature.conversation.ConversationScreen
import com.example.mama_translater.feature.conversation.ConversationViewModel
import com.example.mama_translater.feature.home.HomeScreen
import com.example.mama_translater.feature.home.HomeViewModel
import com.example.mama_translater.feature.settings.SettingsScreen
import com.example.mama_translater.feature.settings.SettingsViewModel

object Destinations {
    const val HOME = "home"
    const val CONVERSATION = "conversation/{direction}"
    const val SETTINGS = "settings"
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
                onNavigateToConversation = { direction ->
                    navController.navigate("conversation/${direction.name}")
                },
                onNavigateToSettings = {
                    navController.navigate(Destinations.SETTINGS)
                }
            )
        }

        composable(
            route = Destinations.CONVERSATION,
            arguments = listOf(navArgument("direction") { type = NavType.StringType })
        ) { backStackEntry ->
            val directionName = backStackEntry.arguments?.getString("direction")
            val direction = try {
                if (directionName != null) TranslationDirection.valueOf(directionName)
                else TranslationDirection.CHINESE_TO_GERMAN
            } catch (e: IllegalArgumentException) {
                TranslationDirection.CHINESE_TO_GERMAN
            }
            
            val conversationViewModel: ConversationViewModel = viewModel(
                factory = ConversationViewModel.provideFactory(direction, container.conversationUseCase)
            )
            ConversationScreen(
                viewModel = conversationViewModel,
                onNavigateBack = { navController.popBackStack() }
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
    }
}
