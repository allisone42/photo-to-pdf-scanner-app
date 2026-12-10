package com.photopdf.converter.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.photopdf.converter.ui.editor.EditorRoute
import com.photopdf.converter.ui.home.HomeRoute
import com.photopdf.converter.ui.navigation.EditorDestination
import com.photopdf.converter.ui.navigation.HomeDestination

@Composable
fun PhotoPdfApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeDestination) {
        composable<HomeDestination> {
            HomeRoute(
                onOpenEditor = { pageId, isNewPage ->
                    navController.navigate(EditorDestination(pageId, isNewPage))
                },
            )
        }
        composable<EditorDestination> {
            EditorRoute(
                onFinished = { navController.popBackStack<EditorDestination>(inclusive = true) },
            )
        }
    }
}
