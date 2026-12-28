package com.estebancoloradogonzalez.tension.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.estebancoloradogonzalez.tension.R
import com.estebancoloradogonzalez.tension.ui.cardio.CardioCountdownScreen
import com.estebancoloradogonzalez.tension.ui.catalog.CreateExerciseScreen
import com.estebancoloradogonzalez.tension.ui.catalog.ExerciseDetailScreen
import com.estebancoloradogonzalez.tension.ui.catalog.ExerciseDictionaryScreen
import com.estebancoloradogonzalez.tension.ui.catalog.PlanVersionDetailScreen
import com.estebancoloradogonzalez.tension.ui.catalog.RoutineListScreen
import com.estebancoloradogonzalez.tension.ui.catalog.RoutineVersionListScreen
import com.estebancoloradogonzalez.tension.ui.catalog.TrainingPlanScreen
import com.estebancoloradogonzalez.tension.ui.components.BottomNavigationBar
import com.estebancoloradogonzalez.tension.ui.alerts.AlertCenterScreen
import com.estebancoloradogonzalez.tension.ui.alerts.AlertDetailScreen
import com.estebancoloradogonzalez.tension.ui.history.ExerciseHistoryScreen
import com.estebancoloradogonzalez.tension.ui.history.SessionDetailScreen
import com.estebancoloradogonzalez.tension.ui.history.SessionHistoryScreen
import com.estebancoloradogonzalez.tension.ui.home.HomeScreen
import com.estebancoloradogonzalez.tension.ui.metrics.MetricsScreen
import com.estebancoloradogonzalez.tension.ui.metrics.TrendScreen
import com.estebancoloradogonzalez.tension.ui.metrics.VolumeScreen
import com.estebancoloradogonzalez.tension.ui.onboarding.RegisterProfileScreen
import com.estebancoloradogonzalez.tension.ui.onerm.OneRmScreen
import com.estebancoloradogonzalez.tension.ui.preview.SessionPreviewScreen
import com.estebancoloradogonzalez.tension.ui.profile.ProfileScreen
import com.estebancoloradogonzalez.tension.ui.profile.WeightHistoryScreen
import com.estebancoloradogonzalez.tension.ui.session.ActiveSessionScreen
import com.estebancoloradogonzalez.tension.ui.session.RegisterSetScreen
import com.estebancoloradogonzalez.tension.ui.session.RegisterSetViewModel
import com.estebancoloradogonzalez.tension.ui.session.SessionSummaryScreen
import com.estebancoloradogonzalez.tension.ui.settings.ExportBackupScreen
import com.estebancoloradogonzalez.tension.ui.settings.ImportBackupScreen
import com.estebancoloradogonzalez.tension.ui.settings.SettingsScreen
import com.estebancoloradogonzalez.tension.ui.tree.TreeScreen

@Composable
fun TensionNavHost(
    mainViewModel: MainViewModel = hiltViewModel(),
) {
    val startDestination by mainViewModel.startDestination.collectAsStateWithLifecycle()

    when (startDestination) {
        StartDestination.LOADING -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = stringResource(R.string.logo_content_description),
                        modifier = Modifier.size(120.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        else -> {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            val showBottomBar = currentRoute != null &&
                currentRoute != NavigationRoutes.REGISTER &&
                !currentRoute.startsWith("active-session") &&
                !currentRoute.startsWith("register-set") &&
                !currentRoute.startsWith("cardio-countdown") &&
                !currentRoute.startsWith("session-summary") &&
                !(currentRoute.startsWith("create-exercise") &&
                    navController.previousBackStackEntry?.destination?.route
                        ?.startsWith("active-session") == true) &&
                !(currentRoute.startsWith("exercise-detail") &&
                    navController.previousBackStackEntry?.destination?.route
                        ?.startsWith("active-session") == true) &&
                !(currentRoute.startsWith("exercise-history") &&
                    navController.previousBackStackEntry?.destination?.route
                        ?.startsWith("session-summary") == true)

            // Tapping the notification of the bicycle returns to its countdown, with the session
            // underneath so that going back leads where it always does (HU-55, CA-55.05).
            val countdownToOpen by mainViewModel.countdownToOpen.collectAsStateWithLifecycle()
            LaunchedEffect(countdownToOpen, currentRoute != null) {
                val sessionId = countdownToOpen ?: return@LaunchedEffect
                if (currentRoute == null) return@LaunchedEffect
                mainViewModel.onCountdownOpenHandled()
                if (currentRoute.startsWith("cardio-countdown")) return@LaunchedEffect
                navController.navigate(NavigationRoutes.activeSessionRoute(sessionId)) {
                    popUpTo(NavigationRoutes.HOME) { inclusive = false }
                }
                navController.navigate(NavigationRoutes.cardioCountdownRoute(sessionId))
            }

            Scaffold(
                bottomBar = {
                    if (showBottomBar) {
                        BottomNavigationBar(navController = navController)
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = if (startDestination == StartDestination.ONBOARDING) {
                        NavigationRoutes.REGISTER
                    } else {
                        NavigationRoutes.HOME
                    },
                    modifier = Modifier.padding(innerPadding),
                ) {
                    composable(NavigationRoutes.REGISTER) {
                        RegisterProfileScreen(
                            onNavigateToHome = {
                                navController.navigate(NavigationRoutes.HOME) {
                                    popUpTo(NavigationRoutes.REGISTER) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(NavigationRoutes.HOME) {
                        HomeScreen(
                            onNavigateToAlerts = {
                                navController.navigate(NavigationRoutes.ALERT_CENTER)
                            },
                            onNavigateToActiveSession = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.activeSessionRoute(sessionId),
                                )
                            },
                            onNavigateToPreview = { routineVersionId, routineName, versionNumber ->
                                navController.navigate(
                                    NavigationRoutes.sessionPreviewRoute(
                                        routineVersionId,
                                        routineName,
                                        versionNumber,
                                    ),
                                )
                            },
                            onNavigateToTree = {
                                navController.navigate(NavigationRoutes.TREE)
                            },
                        )
                    }

                    composable(NavigationRoutes.PROFILE) {
                        ProfileScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToWeightHistory = {
                                navController.navigate(NavigationRoutes.WEIGHT_HISTORY)
                            },
                        )
                    }

                    composable(NavigationRoutes.WEIGHT_HISTORY) {
                        WeightHistoryScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(NavigationRoutes.SETTINGS) {
                        SettingsScreen(
                            onNavigateToProfile = {
                                navController.navigate(NavigationRoutes.PROFILE)
                            },
                            onNavigateToExportBackup = {
                                navController.navigate(NavigationRoutes.EXPORT_BACKUP)
                            },
                            onNavigateToImportBackup = {
                                navController.navigate(NavigationRoutes.IMPORT_BACKUP)
                            },
                        )
                    }

                    // Placeholder destinations for Bottom Navigation tabs
                    composable(NavigationRoutes.EXERCISE_DICTIONARY) {
                        ExerciseDictionaryScreen(
                            onNavigateToExerciseDetail = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseDetailRoute(exerciseId),
                                )
                            },
                            onNavigateToTrainingPlan = {
                                navController.navigate(NavigationRoutes.ROUTINE_LIST) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToCreateExercise = {
                                navController.navigate(NavigationRoutes.createExerciseRoute())
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.CREATE_EXERCISE,
                        arguments = listOf(
                            navArgument("sessionId") {
                                type = NavType.LongType
                                defaultValue = 0L
                            },
                        ),
                    ) {
                        CreateExerciseScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = NavigationRoutes.EXERCISE_DETAIL,
                        arguments = listOf(
                            navArgument("exerciseId") { type = NavType.LongType },
                        ),
                    ) {
                        ExerciseDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExerciseHistory = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseHistoryRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.TRAINING_PLAN) {
                        TrainingPlanScreen(
                            onNavigateToExerciseDictionary = {
                                navController.navigate(NavigationRoutes.EXERCISE_DICTIONARY) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToPlanVersionDetail = { routineVersionId ->
                                navController.navigate(
                                    NavigationRoutes.planVersionDetailRoute(routineVersionId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.ROUTINE_LIST) {
                        RoutineListScreen(
                            onNavigateToExerciseDictionary = {
                                navController.navigate(NavigationRoutes.EXERCISE_DICTIONARY) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToRoutineVersions = { routineId ->
                                navController.navigate(
                                    NavigationRoutes.routineVersionsRoute(routineId),
                                )
                            },
                            onNavigateToPlanVersionDetail = { routineVersionId ->
                                navController.navigate(
                                    NavigationRoutes.planVersionDetailRoute(routineVersionId),
                                )
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.ROUTINE_VERSIONS,
                        arguments = listOf(
                            navArgument("routineId") { type = NavType.LongType },
                        ),
                    ) {
                        RoutineVersionListScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPlanVersionDetail = { routineVersionId ->
                                navController.navigate(
                                    NavigationRoutes.planVersionDetailRoute(routineVersionId),
                                )
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.PLAN_VERSION_DETAIL,
                        arguments = listOf(
                            navArgument("routineVersionId") { type = NavType.LongType },
                        ),
                    ) {
                        PlanVersionDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExerciseDetail = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseDetailRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.EXERCISE_HISTORY,
                        arguments = listOf(
                            navArgument("exerciseId") { type = NavType.LongType },
                        ),
                    ) {
                        ExerciseHistoryScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExerciseDetail = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseDetailRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.SESSION_HISTORY) {
                        SessionHistoryScreen(
                            onNavigateToSessionDetail = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.sessionDetailRoute(sessionId),
                                )
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.SESSION_DETAIL,
                        arguments = listOf(
                            navArgument("sessionId") { type = NavType.LongType },
                        ),
                    ) {
                        SessionDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExerciseHistory = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseHistoryRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.METRICS) {
                        MetricsScreen(
                            onNavigateToOneRm = {
                                navController.navigate(NavigationRoutes.ONE_RM)
                            },
                            onNavigateToVolume = {
                                navController.navigate(NavigationRoutes.MUSCLE_VOLUME)
                            },
                            onNavigateToTrend = {
                                navController.navigate(NavigationRoutes.PROGRESSION_TREND)
                            },
                            onNavigateToExerciseHistory = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseHistoryRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.ONE_RM) {
                        OneRmScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(NavigationRoutes.MUSCLE_VOLUME) {
                        VolumeScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(NavigationRoutes.PROGRESSION_TREND) {
                        TrendScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = NavigationRoutes.ACTIVE_SESSION,
                        arguments = listOf(
                            navArgument("sessionId") { type = NavType.LongType },
                        ),
                    ) { backStackEntry ->
                        val activeSessionId = backStackEntry.arguments?.getLong("sessionId") ?: 0L
                        val setNotice by backStackEntry.savedStateHandle
                            .getStateFlow<String?>(NavigationRoutes.SET_NOTICE_RESULT_KEY, null)
                            .collectAsStateWithLifecycle()
                        ActiveSessionScreen(
                            sessionId = activeSessionId,
                            setNotice = setNotice,
                            onSetNoticeShown = {
                                backStackEntry.savedStateHandle[
                                    NavigationRoutes.SET_NOTICE_RESULT_KEY,
                                ] = null
                            },
                            onNavigateToCreateExercise = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.createExerciseRoute(sessionId),
                                )
                            },
                            onNavigateToRegisterSet = { sessionExerciseId ->
                                navController.navigate(
                                    NavigationRoutes.registerSetRoute(sessionExerciseId),
                                )
                            },
                            onNavigateToCorrectSet = { sessionExerciseId ->
                                navController.navigate(
                                    NavigationRoutes.correctSetRoute(sessionExerciseId),
                                )
                            },
                            onNavigateToExerciseDetail = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseDetailRoute(exerciseId),
                                )
                            },
                            onNavigateToCardio = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.cardioCountdownRoute(sessionId),
                                )
                            },
                            onNavigateToSessionSummary = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.sessionSummaryRoute(sessionId),
                                ) {
                                    popUpTo(NavigationRoutes.HOME) { inclusive = false }
                                }
                            },
                            onNavigateToHome = {
                                navController.navigate(NavigationRoutes.HOME) {
                                    popUpTo(NavigationRoutes.HOME) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.CARDIO_COUNTDOWN,
                        arguments = listOf(
                            navArgument("sessionId") { type = NavType.LongType },
                        ),
                    ) {
                        CardioCountdownScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = NavigationRoutes.REGISTER_SET,
                        arguments = listOf(
                            navArgument("sessionExerciseId") { type = NavType.LongType },
                            navArgument(RegisterSetViewModel.CORRECTION_ARG) {
                                type = NavType.BoolType
                                defaultValue = false
                            },
                        ),
                    ) {
                        RegisterSetScreen(
                            onNavigateBack = { setNotice ->
                                // El aviso en directo vuelve a la sesión como resultado de
                                // navegación (HU-46, CA-46.05).
                                navController.previousBackStackEntry
                                    ?.savedStateHandle
                                    ?.set(NavigationRoutes.SET_NOTICE_RESULT_KEY, setNotice)
                                navController.popBackStack()
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.SESSION_SUMMARY,
                        arguments = listOf(
                            navArgument("sessionId") { type = NavType.LongType },
                        ),
                    ) {
                        SessionSummaryScreen(
                            onNavigateToHome = {
                                navController.navigate(NavigationRoutes.HOME) {
                                    popUpTo(NavigationRoutes.HOME) { inclusive = true }
                                }
                            },
                            onNavigateToExerciseHistory = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseHistoryRoute(exerciseId),
                                )
                            },
                        )
                    }

                    composable(NavigationRoutes.ALERT_CENTER) {
                        AlertCenterScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToAlertDetail = { alertId ->
                                navController.navigate(
                                    NavigationRoutes.alertDetailRoute(alertId),
                                )
                            },
                        )
                    }

                    composable(
                        route = NavigationRoutes.ALERT_DETAIL,
                        arguments = listOf(
                            navArgument("alertId") { type = NavType.LongType },
                        ),
                    ) {
                        AlertDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToExerciseHistory = { exerciseId ->
                                navController.navigate(
                                    NavigationRoutes.exerciseHistoryRoute(exerciseId),
                                )
                            },
                            onNavigateToTrainingPlan = {
                                navController.navigate(NavigationRoutes.TRAINING_PLAN)
                            },
                        )
                    }

                    composable(NavigationRoutes.EXPORT_BACKUP) {
                        ExportBackupScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(NavigationRoutes.IMPORT_BACKUP) {
                        ImportBackupScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToHome = {
                                navController.navigate(NavigationRoutes.HOME) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            },
                        )
                    }

                    composable(NavigationRoutes.TREE) {
                        TreeScreen(
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = NavigationRoutes.SESSION_PREVIEW,
                        arguments = listOf(
                            navArgument("routineVersionId") { type = NavType.LongType },
                            navArgument("routineName") { type = NavType.StringType },
                            navArgument("versionNumber") { type = NavType.IntType },
                        ),
                    ) {
                        SessionPreviewScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToActiveSession = { sessionId ->
                                navController.navigate(
                                    NavigationRoutes.activeSessionRoute(sessionId),
                                ) {
                                    popUpTo(NavigationRoutes.HOME) { inclusive = false }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$title — ${stringResource(R.string.coming_soon)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
