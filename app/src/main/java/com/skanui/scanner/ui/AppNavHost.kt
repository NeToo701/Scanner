package com.skanui.scanner.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.skanui.scanner.ui.history.HistoryScreen
import com.skanui.scanner.ui.scanner.ScannerScreen
import com.skanui.scanner.ui.settings.SettingsScreen

private object Routes {
    const val SCANNER = "scanner"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private const val DURATION = 320

@Composable
fun AppNavHost() {
    val nav = rememberNavController()

    NavHost(
        navController = nav,
        startDestination = Routes.SCANNER,
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(DURATION)) +
                fadeIn(tween(DURATION))
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                tween(DURATION),
                targetOffset = { it / 4 },
            ) + fadeOut(tween(DURATION))
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(DURATION),
                initialOffset = { it / 4 },
            ) + fadeIn(tween(DURATION))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(DURATION)) +
                fadeOut(tween(DURATION))
        },
    ) {
        composable(Routes.SCANNER) {
            ScannerScreen(
                onOpenHistory = { nav.navigate(Routes.HISTORY) { launchSingleTop = true } },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(onBack = { nav.safePopBack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { nav.safePopBack() })
        }
    }
}

/** Захист від подвійного натискання «Назад», яке могло б закрити сканер. */
private fun NavHostController.safePopBack() {
    if (currentBackStackEntry?.destination?.route != Routes.SCANNER) popBackStack()
}
