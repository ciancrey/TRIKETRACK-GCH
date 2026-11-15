package com.batstate.triketrack.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val ROLE = "role"
    const val LOGIN = "login"
    const val PASSENGER = "passenger"
    const val RIDER = "rider"
}

enum class Tab(val route: String, val label: String) {
    HOME("home", "Home"),
    HISTORY("history", "History"),
    PROFILE("profile", "Profile")
}