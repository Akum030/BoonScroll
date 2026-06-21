package com.aidhunik.boonscroll.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")

    object Topic : Screen("topic/{exam}") {
        fun createRoute(exam: String) = "topic/$exam"
    }

    object Feed : Screen("feed/{exam}/{topic}/{cardType}") {
        fun createRoute(exam: String, topic: String, cardType: String) =
            "feed/$exam/$topic/$cardType"
    }
}
