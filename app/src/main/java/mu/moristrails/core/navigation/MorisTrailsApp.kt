package mu.moristrails.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import mu.moristrails.feature.admin.presentation.AdminDashboardRoute
import mu.moristrails.feature.admin.presentation.TrailEditorRoute
import mu.moristrails.feature.auth.presentation.ForgotPasswordRoute
import mu.moristrails.feature.auth.presentation.LoginRoute
import mu.moristrails.feature.auth.presentation.RegisterRoute
import mu.moristrails.feature.calendar.presentation.HikeCalendarRoute
import mu.moristrails.feature.chatbot.presentation.ChatbotRoute
import mu.moristrails.feature.explore.presentation.ExploreRoute
import mu.moristrails.feature.favorites.presentation.FavoritesRoute
import mu.moristrails.feature.gallery.presentation.CameraRoute
import mu.moristrails.feature.gallery.presentation.GalleryRoute
import mu.moristrails.feature.hikes.presentation.CompletedHikeDetailsRoute
import mu.moristrails.feature.hikes.presentation.CompletedHikesRoute
import mu.moristrails.feature.hikes.presentation.HikeTrackingRoute
import mu.moristrails.feature.home.presentation.HomeRoute
import mu.moristrails.feature.map.presentation.MapRoute
import mu.moristrails.feature.onboarding.presentation.OnboardingRoute
import mu.moristrails.feature.profile.presentation.ProfileRoute
import mu.moristrails.feature.settings.presentation.SettingsRoute
import mu.moristrails.feature.splash.presentation.SplashRoute
import mu.moristrails.feature.trails.presentation.TrailDetailsRoute

private data class BottomNavDestination(
    val route: String,
    val baseRoute: String,
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val bottomNavDestinations = listOf(
    BottomNavDestination(AppDestination.HOME, AppDestination.HOME, mu.moristrails.R.string.nav_home, Icons.Rounded.Home),
    BottomNavDestination(AppDestination.EXPLORE, AppDestination.EXPLORE, mu.moristrails.R.string.nav_explore, Icons.Rounded.Explore),
    BottomNavDestination(AppDestination.map(), "map", mu.moristrails.R.string.nav_map, Icons.Rounded.Map),
    BottomNavDestination(AppDestination.FAVORITES, AppDestination.FAVORITES, mu.moristrails.R.string.nav_favorites, Icons.Rounded.Favorite),
    BottomNavDestination(AppDestination.PROFILE, AppDestination.PROFILE, mu.moristrails.R.string.nav_profile, Icons.Rounded.Person)
)

@Composable
fun MorisTrailsApp(
    modifier: Modifier = Modifier
) {

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentBaseRoute = backStackEntry?.destination?.route?.substringBefore('?')?.substringBefore('/')

    val showBottomBar = bottomNavDestinations.any { it.baseRoute == currentBaseRoute }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentBaseRoute == destination.baseRoute,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(AppDestination.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = stringResource(destination.labelRes)) },
                            label = { Text(stringResource(destination.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { scaffoldPadding ->

        NavHost(
            navController = navController,
            startDestination = AppDestination.SPLASH,
            modifier = Modifier.padding(scaffoldPadding)
        ) {

            composable(AppDestination.SPLASH) {
                SplashRoute(
                    onSplashFinished = { destination ->
                        navController.replaceAll(destination)
                    }
                )
            }

            composable(AppDestination.ONBOARDING) {
                OnboardingRoute(
                    onFinished = { navController.replaceAll(AppDestination.LOGIN) }
                )
            }

            composable(AppDestination.LOGIN) {
                LoginRoute(
                    onRegister = { navController.navigate(AppDestination.REGISTER) },
                    onForgot = { navController.navigate(AppDestination.FORGOT_PASSWORD) },
                    onSuccess = { navController.replaceAll(AppDestination.HOME) }
                )
            }

            composable(AppDestination.REGISTER) {
                RegisterRoute(
                    onBack = { navController.popBackStack() },
                    onSuccess = { navController.replaceAll(AppDestination.HOME) }
                )
            }

            composable(AppDestination.FORGOT_PASSWORD) {
                ForgotPasswordRoute(onBack = { navController.popBackStack() })
            }

            composable(AppDestination.HOME) {
                HomeRoute(
                    onLoggedOut = { navController.replaceAll(AppDestination.LOGIN) },
                    onTrailSelected = { trailId -> navController.navigate(AppDestination.trailDetails(trailId)) },
                    onProfile = { navController.navigate(AppDestination.PROFILE) }
                )
            }

            composable(AppDestination.EXPLORE) {
                ExploreRoute(
                    onTrailSelected = { trailId -> navController.navigate(AppDestination.trailDetails(trailId)) }
                )
            }

            composable(
                route = AppDestination.MAP,
                arguments = listOf(navArgument("trailId") {
                    type = NavType.StringType
                    nullable = true
                })
            ) { entry ->
                MapRoute(
                    focusedTrailId = entry.arguments?.getString("trailId"),
                    onTrailSelected = { trailId -> navController.navigate(AppDestination.trailDetails(trailId)) }
                )
            }

            composable(AppDestination.FAVORITES) {
                FavoritesRoute(
                    onTrailSelected = { trailId -> navController.navigate(AppDestination.trailDetails(trailId)) }
                )
            }

            composable(AppDestination.PROFILE) {
                ProfileRoute(
                    onCompletedHikes = { navController.navigate(AppDestination.COMPLETED_HIKES) },
                    onSettings = { navController.navigate(AppDestination.SETTINGS) },
                    onAdmin = { navController.navigate(AppDestination.ADMIN_DASHBOARD) },
                    onGallery = { navController.navigate(AppDestination.GALLERY) },
                    onCalendar = { navController.navigate(AppDestination.calendar()) }
                )
            }

            composable(AppDestination.SETTINGS) {
                SettingsRoute(
                    onBack = { navController.popBackStack() },
                    onSignedOut = { navController.replaceAll(AppDestination.LOGIN) }
                )
            }

            composable(
                route = AppDestination.TRAIL_DETAILS,
                arguments = listOf(navArgument("trailId") { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = "moristrails://trail/{trailId}" })
            ) { entry ->
                val trailId = entry.arguments?.getString("trailId").orEmpty()
                TrailDetailsRoute(
                    trailId = trailId,
                    onBack = { navController.popBackStack() },
                    onStartHike = { id ->
                        navController.navigate(AppDestination.hikeTracking(id, id))
                    },
                    onViewOnMap = { id -> navController.navigate(AppDestination.map(id)) },
                    onPlanHike = { id, name -> navController.navigate(AppDestination.calendar(id, name)) },
                    onAskChatbot = { id -> navController.navigate(AppDestination.chatbot(id)) }
                )
            }

            composable(
                route = AppDestination.HIKE_TRACKING,
                arguments = listOf(
                    navArgument("trailId") { type = NavType.StringType },
                    navArgument("trailName") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                HikeTrackingRoute(
                    trailId = entry.arguments?.getString("trailId").orEmpty(),
                    trailName = entry.arguments?.getString("trailName").orEmpty(),
                    onFinished = { navController.popBackStack() }
                )
            }

            composable(AppDestination.COMPLETED_HIKES) {
                CompletedHikesRoute(
                    onBack = { navController.popBackStack() },
                    onHikeSelected = { hikeId -> navController.navigate(AppDestination.completedHikeDetails(hikeId)) }
                )
            }

            composable(
                route = AppDestination.COMPLETED_HIKE_DETAILS,
                arguments = listOf(navArgument("hikeId") { type = NavType.StringType })
            ) { entry ->
                CompletedHikeDetailsRoute(
                    hikeId = entry.arguments?.getString("hikeId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onAddPhoto = { trailId, trailName, hikeId ->
                        navController.navigate(AppDestination.camera(trailId, trailName, hikeId))
                    }
                )
            }

            composable(AppDestination.ADMIN_DASHBOARD) {
                AdminDashboardRoute(
                    onBack = { navController.popBackStack() },
                    onEditTrail = { trailId -> navController.navigate(AppDestination.adminTrailEditor(trailId)) }
                )
            }

            composable(
                route = AppDestination.ADMIN_TRAIL_EDITOR,
                arguments = listOf(navArgument("trailId") {
                    type = NavType.StringType
                    nullable = true
                })
            ) { entry ->
                TrailEditorRoute(
                    trailId = entry.arguments?.getString("trailId"),
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AppDestination.CALENDAR,
                arguments = listOf(
                    navArgument("trailId") { type = NavType.StringType; nullable = true },
                    navArgument("trailName") { type = NavType.StringType; nullable = true }
                )
            ) { entry ->
                HikeCalendarRoute(
                    trailId = entry.arguments?.getString("trailId"),
                    trailName = entry.arguments?.getString("trailName"),
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppDestination.GALLERY) {
                GalleryRoute(
                    onBack = { navController.popBackStack() },
                    onOpenCamera = { navController.navigate(AppDestination.camera()) },
                    onEditPhoto = { photoId -> navController.navigate(AppDestination.camera(photoId = photoId)) }
                )
            }

            composable(
                route = AppDestination.CAMERA,
                arguments = listOf(
                    navArgument("trailId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("trailName") { type = NavType.StringType; defaultValue = "" },
                    navArgument("hikeId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("photoId") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                CameraRoute(
                    trailId = entry.arguments?.getString("trailId").orEmpty(),
                    trailName = entry.arguments?.getString("trailName").orEmpty(),
                    hikeId = entry.arguments?.getString("hikeId").orEmpty(),
                    editPhotoId = entry.arguments?.getString("photoId").orEmpty(),
                    onDone = { navController.popBackStack() }
                )
            }

            composable(
                route = AppDestination.CHATBOT,
                arguments = listOf(navArgument("trailId") { type = NavType.StringType; nullable = true })
            ) { entry ->
                ChatbotRoute(
                    trailId = entry.arguments?.getString("trailId"),
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

private fun NavHostController.replaceAll(
    route: String
) {

    navigate(
        route
    ) {

        popUpTo(
            graph.id
        ) {
            inclusive = true
        }

        launchSingleTop = true
    }
}