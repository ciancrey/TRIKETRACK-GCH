package com.batstate.triketrack

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.batstate.triketrack.ui.auth.ChooseRoleScreen
import com.batstate.triketrack.ui.auth.ForgotPasswordScreen
import com.batstate.triketrack.ui.auth.LoginScreen
import com.batstate.triketrack.ui.auth.SignUpScreen
import com.batstate.triketrack.ui.auth.SplashScreen
import com.batstate.triketrack.ui.auth.WelcomeScreen
import com.batstate.triketrack.ui.components.NavTab
import com.batstate.triketrack.ui.nav.Routes
import com.batstate.triketrack.ui.passenger.FindingRiderScreen
import com.batstate.triketrack.ui.passenger.PassengerHistoryScreen
import com.batstate.triketrack.ui.passenger.PassengerHomeScreen
import com.batstate.triketrack.ui.passenger.PassengerProfileScreen
import com.batstate.triketrack.ui.passenger.RequestRideScreen
import com.batstate.triketrack.ui.passenger.RiderOnTheWayScreen
import com.batstate.triketrack.ui.rider.EarningsScreen
import com.batstate.triketrack.ui.rider.PickingUpScreen
import com.batstate.triketrack.ui.rider.RiderHistoryScreen
import com.batstate.triketrack.ui.rider.RiderHomeScreen
import com.batstate.triketrack.ui.rider.RiderProfileScreen
import com.batstate.triketrack.ui.support.HelpFaqScreen
import com.batstate.triketrack.ui.support.PrivacyPolicyScreen
import com.batstate.triketrack.ui.support.PrivacySafetyScreen
import com.batstate.triketrack.ui.support.TermsScreen
import com.batstate.triketrack.ui.theme.LocalThemeController
import com.batstate.triketrack.ui.theme.ThemeController
import com.batstate.triketrack.ui.theme.ThemePrefs
import com.batstate.triketrack.ui.theme.TrikeTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDark by remember { mutableStateOf(ThemePrefs.load(this@MainActivity, systemDark)) }
            val controller = remember(isDark) {
                ThemeController(isDark) { newValue ->
                    isDark = newValue
                    ThemePrefs.save(this@MainActivity, newValue)
                }
            }

            CompositionLocalProvider(LocalThemeController provides controller) {
                TrikeTrackTheme(darkTheme = isDark) {
                    val nav = rememberNavController()

                    val goTab: (NavTab) -> Unit = { tab ->
                        when (tab) {
                            NavTab.Home -> nav.popBackStack(Routes.PASSENGER, false)
                            NavTab.History -> nav.navigate("history") {
                                popUpTo(Routes.PASSENGER)
                                launchSingleTop = true
                            }
                            NavTab.Profile -> nav.navigate("profile") {
                                popUpTo(Routes.PASSENGER)
                                launchSingleTop = true
                            }
                        }
                    }

                    val goRiderTab: (NavTab) -> Unit = { tab ->
                        when (tab) {
                            NavTab.Home -> nav.popBackStack(Routes.RIDER, false)
                            NavTab.History -> nav.navigate("rider_history") {
                                popUpTo(Routes.RIDER)
                                launchSingleTop = true
                            }
                            NavTab.Profile -> nav.navigate("rider_profile") {
                                popUpTo(Routes.RIDER)
                                launchSingleTop = true
                            }
                        }
                    }

                    val slideMs = 380
                    NavHost(
                        navController = nav,
                        startDestination = Routes.SPLASH,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                tween(slideMs, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(slideMs))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                tween(slideMs, easing = FastOutSlowInEasing),
                                targetOffset = { it / 4 }
                            ) + fadeOut(tween(slideMs))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                tween(slideMs, easing = FastOutSlowInEasing),
                                initialOffset = { it / 4 }
                            ) + fadeIn(tween(slideMs))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                tween(slideMs, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(slideMs))
                        }
                    ) {
                        composable(Routes.SPLASH) {
                            SplashScreen(onFinished = { signedInRole ->
                                val target = when (signedInRole) {
                                    "rider" -> Routes.RIDER
                                    "passenger" -> Routes.PASSENGER
                                    else -> Routes.WELCOME
                                }
                                nav.navigate(target) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            })
                        }
                        composable(Routes.WELCOME) {
                            WelcomeScreen(
                                onGetStarted = { nav.navigate(Routes.ROLE) },
                                onHaveAccount = { nav.navigate(Routes.ROLE) }
                            )
                        }
                        composable(Routes.ROLE) {
                            ChooseRoleScreen(onContinue = { role ->
                                nav.navigate("${Routes.LOGIN}/$role")
                            })
                        }
                        composable(
                            route = "${Routes.LOGIN}/{role}",
                            arguments = listOf(navArgument("role") { type = NavType.StringType })
                        ) { entry ->
                            val role = entry.arguments?.getString("role") ?: "passenger"
                            LoginScreen(
                                role = role,
                                onBack = { nav.popBackStack() },
                                onLogin = {
                                    val target = if (role == "rider") Routes.RIDER else Routes.PASSENGER
                                    nav.navigate(target) {
                                        popUpTo(Routes.WELCOME) { inclusive = true }
                                    }
                                },
                                onSignUp = { nav.navigate("signup/$role") },
                                onForgotPassword = { nav.navigate("forgot/$role") }
                            )
                        }
                        composable(
                            route = "signup/{role}",
                            arguments = listOf(navArgument("role") { type = NavType.StringType })
                        ) { entry ->
                            val role = entry.arguments?.getString("role") ?: "passenger"
                            SignUpScreen(
                                role = role,
                                onBack = { nav.popBackStack() },
                                onCreate = {
                                    val target = if (role == "rider") Routes.RIDER else Routes.PASSENGER
                                    nav.navigate(target) {
                                        popUpTo(Routes.WELCOME) { inclusive = true }
                                    }
                                },
                                onLogin = { nav.popBackStack() },
                                onOpenTerms = { nav.navigate("terms") },
                                onOpenPrivacy = { nav.navigate("privacy_policy") }
                            )
                        }
                        composable(
                            route = "forgot/{role}",
                            arguments = listOf(navArgument("role") { type = NavType.StringType })
                        ) { entry ->
                            val role = entry.arguments?.getString("role") ?: "passenger"
                            ForgotPasswordScreen(
                                role = role,
                                onBack = { nav.popBackStack() },
                                onDone = { nav.popBackStack() },
                                onOpenHelp = { nav.navigate("help/$role") }
                            )
                        }

                        // ───── Support & legal pages ─────
                        composable(
                            route = "help/{role}",
                            arguments = listOf(navArgument("role") { type = NavType.StringType })
                        ) { entry ->
                            HelpFaqScreen(
                                role = entry.arguments?.getString("role") ?: "passenger",
                                onBack = { nav.popBackStack() }
                            )
                        }
                        composable(
                            route = "privacy_safety/{role}",
                            arguments = listOf(navArgument("role") { type = NavType.StringType })
                        ) { entry ->
                            PrivacySafetyScreen(
                                role = entry.arguments?.getString("role") ?: "passenger",
                                onBack = { nav.popBackStack() },
                                onOpenTerms = { nav.navigate("terms") },
                                onOpenPrivacyPolicy = { nav.navigate("privacy_policy") }
                            )
                        }
                        composable("terms") {
                            TermsScreen(onBack = { nav.popBackStack() })
                        }
                        composable("privacy_policy") {
                            PrivacyPolicyScreen(onBack = { nav.popBackStack() })
                        }

                        // ───── Passenger ─────
                        composable(Routes.PASSENGER) {
                            PassengerHomeScreen(
                                onRequestRide = { spot ->
                                    nav.navigate(
                                        "request?pickupLat=${spot.lat}" +
                                                "&pickupLng=${spot.lng}" +
                                                "&pickupLabel=${Uri.encode(spot.label)}" +
                                                "&pickupNote=${Uri.encode(spot.addressNote.orEmpty())}"
                                    )
                                },
                                onNavigate = goTab
                            )
                        }
                        composable("history") {
                            PassengerHistoryScreen(onNavigate = goTab)
                        }
                        composable("profile") {
                            PassengerProfileScreen(
                                onNavigate = goTab,
                                onLogout = {
                                    nav.navigate(Routes.WELCOME) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onOpenHelp = { nav.navigate("help/passenger") },
                                onOpenPrivacySafety = { nav.navigate("privacy_safety/passenger") },
                                onOpenTerms = { nav.navigate("terms") },
                                onOpenPrivacyPolicy = { nav.navigate("privacy_policy") }
                            )
                        }
                        composable(
                            route = "request?pickupLat={pickupLat}&pickupLng={pickupLng}&pickupLabel={pickupLabel}&pickupNote={pickupNote}",
                            arguments = listOf(
                                navArgument("pickupLat") { type = NavType.StringType },
                                navArgument("pickupLng") { type = NavType.StringType },
                                navArgument("pickupLabel") { type = NavType.StringType },
                                navArgument("pickupNote") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val pickupLat = checkNotNull(
                                entry.arguments?.getString("pickupLat")?.toDoubleOrNull()
                            )
                            val pickupLng = checkNotNull(
                                entry.arguments?.getString("pickupLng")?.toDoubleOrNull()
                            )
                            val pickupLabel = checkNotNull(entry.arguments?.getString("pickupLabel"))
                            val pickupNote = entry.arguments?.getString("pickupNote")
                            RequestRideScreen(
                                initialPickupLat = pickupLat,
                                initialPickupLng = pickupLng,
                                initialPickupLabel = pickupLabel,
                                initialPickupNote = pickupNote,
                                onBack = { nav.popBackStack() },
                                onRequested = { rideId, pax, heavy, total ->
                                    nav.navigate("finding/$rideId/$pax/$heavy/$total")
                                }
                            )
                        }
                        composable(
                            route = "finding/{rideId}/{pax}/{heavy}/{total}",
                            arguments = listOf(
                                navArgument("rideId") { type = NavType.StringType },
                                navArgument("pax") { type = NavType.IntType },
                                navArgument("heavy") { type = NavType.BoolType },
                                navArgument("total") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val rideId = entry.arguments?.getString("rideId").orEmpty()
                            val pax = entry.arguments?.getInt("pax") ?: 1
                            val heavy = entry.arguments?.getBoolean("heavy") ?: false
                            val total = entry.arguments?.getInt("total") ?: 15
                            FindingRiderScreen(
                                rideId = rideId,
                                passengers = pax,
                                heavyLoad = heavy,
                                total = total,
                                onCancel = { nav.popBackStack(Routes.PASSENGER, false) },
                                onFound = { id ->
                                    nav.navigate("ontheway/$id/$pax/$heavy/$total") {
                                        popUpTo("request") { inclusive = true }
                                    }
                                },
                                onFailed = {
                                    nav.popBackStack(Routes.PASSENGER, false)
                                }
                            )
                        }
                        composable(
                            route = "ontheway/{rideId}/{pax}/{heavy}/{total}",
                            arguments = listOf(
                                navArgument("rideId") { type = NavType.StringType },
                                navArgument("pax") { type = NavType.IntType },
                                navArgument("heavy") { type = NavType.BoolType },
                                navArgument("total") { type = NavType.IntType }
                            )
                        ) { entry ->
                            val rideId = entry.arguments?.getString("rideId").orEmpty()
                            RiderOnTheWayScreen(
                                rideId = rideId,
                                passengers = entry.arguments?.getInt("pax") ?: 2,
                                heavyLoad = entry.arguments?.getBoolean("heavy") ?: true,
                                total = entry.arguments?.getInt("total") ?: 30,
                                onNavigate = goTab,
                                onDone = { nav.popBackStack(Routes.PASSENGER, false) }
                            )
                        }

                        // ───── Rider ─────
                        composable(Routes.RIDER) {
                            RiderHomeScreen(
                                onNavigate = goRiderTab,
                                onAccept = { rideId -> nav.navigate("pickup/$rideId") },
                                onEarnings = { nav.navigate("earnings") }
                            )
                        }
                        composable(
                            route = "pickup/{rideId}",
                            arguments = listOf(navArgument("rideId") { type = NavType.StringType })
                        ) { entry ->
                            val rideId = entry.arguments?.getString("rideId").orEmpty()
                            PickingUpScreen(
                                rideId = rideId,
                                onFinished = { nav.popBackStack(Routes.RIDER, false) }
                            )
                        }
                        composable("earnings") {
                            EarningsScreen(
                                onBack = { nav.popBackStack() },
                                onNavigate = goRiderTab
                            )
                        }
                        composable("rider_history") {
                            RiderHistoryScreen(onNavigate = goRiderTab)
                        }
                        composable("rider_profile") {
                            RiderProfileScreen(
                                onNavigate = goRiderTab,
                                onEarnings = { nav.navigate("earnings") },
                                onLogout = {
                                    nav.navigate(Routes.WELCOME) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onOpenHelp = { nav.navigate("help/rider") },
                                onOpenPrivacySafety = { nav.navigate("privacy_safety/rider") },
                                onOpenTerms = { nav.navigate("terms") },
                                onOpenPrivacyPolicy = { nav.navigate("privacy_policy") }
                            )
                        }
                    }
                }
            }
        }
    }
}