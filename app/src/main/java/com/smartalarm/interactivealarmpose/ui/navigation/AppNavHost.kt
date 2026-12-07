package com.smartalarm.interactivealarmpose.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.ui.screens.addalarm.AddAlarmRoute
import com.smartalarm.interactivealarmpose.ui.screens.addalarm.AddAlarmViewModel
import com.smartalarm.interactivealarmpose.ui.screens.home.HomeRoute
import com.smartalarm.interactivealarmpose.ui.screens.home.HomeViewModel
import com.smartalarm.interactivealarmpose.ui.screens.research.ResearchScreen
import com.smartalarm.interactivealarmpose.ui.screens.splash.SmartAlarmSplash

private const val SPLASH_ROUTE = "splash"
private const val ONBOARDING_ROUTE = "onboarding"
private const val HOME_ROUTE = "home"
private const val ADD_ALARM_ROUTE = "add_alarm"
private const val EDIT_ALARM_ROUTE = "edit_alarm/{alarmId}"
private const val RESEARCH_ROUTE = "research"

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
) {
    val application = LocalContext.current.applicationContext as SmartAlarmApplication
    val repository = application.alarmRepository

    NavHost(navController = navController, startDestination = SPLASH_ROUTE) {
        composable(SPLASH_ROUTE) {
            SmartAlarmSplash(
                onSplashComplete = {
                    navController.navigate(ONBOARDING_ROUTE) {
                        popUpTo(SPLASH_ROUTE) { inclusive = true }
                    }
                }
            )
        }
        composable(ONBOARDING_ROUTE) {
            com.smartalarm.interactivealarmpose.ui.screens.onboarding.OnboardingRoute(
                onGetStarted = {
                    navController.navigate(HOME_ROUTE) {
                        popUpTo(ONBOARDING_ROUTE) { inclusive = true }
                    }
                }
            )
        }
        composable(HOME_ROUTE) {
            val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repository, application.alarmScheduler, application.alarmPermissionManager, application.fullScreenIntentPermissionManager))
            HomeRoute(
                onAddAlarmClick = { navController.navigate(ADD_ALARM_ROUTE) },
                onEditAlarmClick = { navController.navigate("edit_alarm/$it") },
                onResearchClick = { navController.navigate(RESEARCH_ROUTE) },
                viewModel = homeViewModel,
            )
        }
        composable(ADD_ALARM_ROUTE) { backStackEntry ->
            val addViewModel: AddAlarmViewModel = viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = AddAlarmViewModel.Factory(repository, application.alarmScheduler, null),
            )
            AddAlarmRoute(
                onNavigateBack = { navController.popBackStack() },
                viewModel = addViewModel,
            )
        }
        composable(
            route = EDIT_ALARM_ROUTE,
            arguments = listOf(navArgument("alarmId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val alarmId = requireNotNull(backStackEntry.arguments?.getLong("alarmId"))
            val editViewModel: AddAlarmViewModel = viewModel(
                viewModelStoreOwner = backStackEntry,
                factory = AddAlarmViewModel.Factory(repository, application.alarmScheduler, alarmId),
            )
            AddAlarmRoute(
                onNavigateBack = { navController.popBackStack() },
                viewModel = editViewModel,
            )
        }
        composable(RESEARCH_ROUTE) {
            ResearchScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}


