package com.example.campusfindit.navigation

sealed class Screen {
    object Splash : Screen()
    object Login : Screen()
    object SignUp : Screen()
    object Main : Screen()
}

enum class BottomTab(val title: String) {
    HOME("Home"),
    BROWSE("Browse"),
    REPORT("Report"),
    MY_ITEMS("My Items"),
    PROFILE("Profile")
}
