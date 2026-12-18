package com.photopdf.converter.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.photopdf.converter.ui.about.AboutScreen
import com.photopdf.converter.ui.editor.EditorRoute
import com.photopdf.converter.ui.home.HomeRoute
import com.photopdf.converter.ui.navigation.AboutDestination
import com.photopdf.converter.ui.navigation.EditorDestination
import com.photopdf.converter.ui.navigation.HomeDestination
import com.photopdf.converter.ui.navigation.HomeRequest
import com.photopdf.converter.ui.navigation.HomeRequests

@Composable
fun PhotoPdfApp(homeRequests: HomeRequests) {
    val navController = rememberNavController()

    // Requests are carried out by the home screen, so another screen on top of it is closed first.
    // An open editor is left without saving; a page that was just added keeps its automatically detected outline.
    val request = homeRequests.pending
    LaunchedEffect(request) {
        if (request != null) navController.popBackStack<HomeDestination>(inclusive = false)
    }

    NavHost(navController = navController, startDestination = HomeDestination) {
        composable<HomeDestination> {
            HomeRoute(
                request = homeRequests.pending,
                onRequestHandled = homeRequests::markHandled,
                onOpenEditor = { destination -> navController.navigate(destination) },
                onOpenAbout = { navController.navigate(AboutDestination) },
            )
        }
        composable<EditorDestination> {
            EditorRoute(
                onFinished = { takeNextPhoto ->
                    navController.popBackStack<EditorDestination>(inclusive = true)
                    if (takeNextPhoto) homeRequests.send(HomeRequest.TakePhoto)
                },
            )
        }
        composable<AboutDestination> {
            AboutScreen(
                onBack = { navController.popBackStack() },
                onShowTour = { homeRequests.send(HomeRequest.ShowTour) },
            )
        }
    }
}
