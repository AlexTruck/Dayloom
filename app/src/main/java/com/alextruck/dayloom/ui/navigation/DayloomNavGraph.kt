package com.alextruck.dayloom.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alextruck.dayloom.R
import com.alextruck.dayloom.domain.model.ReflectivePrompt
import com.alextruck.dayloom.ui.create.ThreadCreationPage
import com.alextruck.dayloom.ui.echo.EchoPage
import com.alextruck.dayloom.ui.echo.EchoViewModel
import com.alextruck.dayloom.ui.home.HomePage
import com.alextruck.dayloom.ui.home.HomeViewModel
import com.alextruck.dayloom.ui.settings.SettingsPage
import com.alextruck.dayloom.ui.weave.WeaveDetailPage
import com.alextruck.dayloom.ui.weave.WeaveViewModel
import com.alextruck.dayloom.util.LanguageManager

private object Routes {
    const val HOME = LanguageManager.HOME_ROUTE
    const val SETTINGS = "settings"
    const val ARG_PROMPT = "prompt"
    const val CREATE = "create?$ARG_PROMPT={$ARG_PROMPT}"
    const val WEAVE = "weave/{${WeaveViewModel.ARG_DATE}}"
    const val ECHO = "echo/{${EchoViewModel.ARG_THREAD_ID}}"

    fun create(prompt: ReflectivePrompt) = "create?$ARG_PROMPT=${prompt.name}"
    fun weave(date: String) = "weave/$date"
    fun echo(threadId: Long) = "echo/$threadId"
}

@Composable
fun DayloomNavGraph() {
    val context = LocalContext.current
    val startDestination = remember { LanguageManager.consumeLastRoute(context) }
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)

    LaunchedEffect(startDestination) {
        if (startDestination != Routes.HOME) {
            navController.navigate(startDestination) { launchSingleTop = true }
        }
    }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomePage(
                viewModel = homeViewModel,
                onNavigateToCreate = { prompt -> navController.navigate(Routes.create(prompt)) },
                onNavigateToWeave = { date -> navController.navigate(Routes.weave(date)) },
                onNavigateToEcho = { threadId -> navController.navigate(Routes.echo(threadId)) },
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(
            route = Routes.CREATE,
            arguments = listOf(navArgument(Routes.ARG_PROMPT) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStackEntry ->
            val promptKey = backStackEntry.arguments?.getString(Routes.ARG_PROMPT)
            val prompt = stringResource(
                ReflectivePrompt.fromKey(promptKey)?.textRes ?: R.string.default_prompt
            )
            ThreadCreationPage(
                prompt = prompt,
                onSaveThread = { type, content, promptQuestion ->
                    homeViewModel.addThread(type, content, promptQuestion)
                    navController.popBackStack()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.WEAVE,
            arguments = listOf(navArgument(WeaveViewModel.ARG_DATE) { type = NavType.StringType })
        ) {
            val viewModel: WeaveViewModel = viewModel(factory = WeaveViewModel.Factory)
            val state by viewModel.uiState.collectAsState()
            WeaveDetailPage(
                weave = state.weave,
                isLoading = state.isLoading,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.ECHO,
            arguments = listOf(navArgument(EchoViewModel.ARG_THREAD_ID) { type = NavType.LongType })
        ) {
            val viewModel: EchoViewModel = viewModel(factory = EchoViewModel.Factory)
            val state by viewModel.uiState.collectAsState()
            EchoPage(
                thread = state.thread,
                isLoading = state.isLoading,
                onSaveReflection = { reflection ->
                    viewModel.saveReflection(reflection) { navController.popBackStack() }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsPage(
                onLanguageSelected = { tag -> LanguageManager.setLanguage(context, tag, Routes.SETTINGS) },
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
