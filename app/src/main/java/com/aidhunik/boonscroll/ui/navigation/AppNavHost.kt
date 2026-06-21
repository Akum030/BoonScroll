package com.aidhunik.boonscroll.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aidhunik.boonscroll.ui.screen.feed.FeedScreen
import com.aidhunik.boonscroll.ui.screen.home.HomeScreen
import com.aidhunik.boonscroll.ui.screen.topic.TopicScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(route = Screen.Home.route) {
            HomeScreen(
                onExamClick = { exam ->
                    navController.navigate(Screen.Topic.createRoute(exam.id))
                }
            )
        }

        composable(
            route = Screen.Topic.route,
            arguments = listOf(
                navArgument("exam") { type = NavType.StringType }
            )
        ) {
            TopicScreen(
                onBack = { navController.popBackStack() },
                onTopicSelected = { topic, cardType ->
                    navController.navigate(
                        Screen.Feed.createRoute(
                            exam = topic.exam,
                            topic = topic.id,
                            cardType = cardType.name
                        )
                    )
                }
            )
        }

        composable(
            route = Screen.Feed.route,
            arguments = listOf(
                navArgument("exam") { type = NavType.StringType },
                navArgument("topic") { type = NavType.StringType },
                navArgument("cardType") { type = NavType.StringType }
            )
        ) {
            FeedScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
