package com.duebook.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.composeunstyled.DialogHost
import com.composeunstyled.ModalBottomSheetHost
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.ThemeMode
import com.duebook.app.model.UserProfile
import com.duebook.app.ui.components.DueBookNotificationHost
import com.duebook.app.ui.components.DueBookNotifier
import com.duebook.app.ui.screens.HomeScreen
import com.duebook.app.ui.screens.LedgerDetailScreen
import com.duebook.app.ui.screens.ProfileScreen
import com.duebook.app.ui.theme.DueBookMotion
import com.duebook.app.ui.theme.DueBookTheme
import com.duebook.app.ui.viewmodel.HomeViewModel
import com.duebook.app.ui.viewmodel.LedgerDetailViewModel
import com.duebook.app.ui.viewmodel.ProfileViewModel
import com.duebook.app.util.ShareImageGenerator

const val ROUTE_HOME = "home"
const val ROUTE_PROFILE = "profile"
const val ROUTE_LEDGER_DETAIL = "ledger/{ledgerId}"

@Composable
fun DueBookApp() {
    val context = LocalContext.current
    val repository = remember(context) {
        DueBookRepository.getInstance(context.applicationContext)
    }

    val profile by repository.observeProfile().collectAsStateWithLifecycle(
        initialValue = UserProfile()
    )

    // Automatically retry any pending Google Drive backup whenever the app comes to foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, repository) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                repository.flushPendingBackupIfNeeded()
                ShareImageGenerator.cleanupExpired(context.applicationContext)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val useDarkTheme = when (profile.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                HomeViewModel(DueBookRepository.getInstance(app))
            }
        }
    )

    val notifier = DueBookNotifier.shared

    DueBookTheme(darkTheme = useDarkTheme) {
        DialogHost {
            ModalBottomSheetHost {
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        enterTransition = {
                            slideInHorizontally(animationSpec = DueBookMotion.NavSlideSpec) { width -> width / 4 } +
                                fadeIn(animationSpec = DueBookMotion.NavFadeSpec)
                        },
                        exitTransition = {
                            slideOutHorizontally(animationSpec = DueBookMotion.NavSlideSpec) { width -> -width / 6 } +
                                fadeOut(animationSpec = DueBookMotion.NavFadeSpec)
                        },
                        popEnterTransition = {
                            slideInHorizontally(animationSpec = DueBookMotion.NavSlideSpec) { width -> -width / 6 } +
                                fadeIn(animationSpec = DueBookMotion.NavFadeSpec)
                        },
                        popExitTransition = {
                            slideOutHorizontally(animationSpec = DueBookMotion.NavSlideSpec) { width -> width / 4 } +
                                fadeOut(animationSpec = DueBookMotion.NavFadeSpec)
                        }
                    ) {
                        composable(route = ROUTE_HOME) {
                            HomeScreen(
                                viewModel = homeViewModel,
                                googleDisplayName = profile.googleName,
                                googleEmail = profile.googleEmail,
                                googlePhotoUrl = profile.googlePhotoUrl,
                                onOpenLedger = { ledgerId ->
                                    navController.navigate("ledger/$ledgerId") {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenProfile = {
                                    navController.navigate(ROUTE_PROFILE) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(route = ROUTE_PROFILE) {
                            val profileViewModel: ProfileViewModel = viewModel(
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        ProfileViewModel(DueBookRepository.getInstance(app))
                                    }
                                }
                            )
                            ProfileScreen(
                                viewModel = profileViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_LEDGER_DETAIL,
                            arguments = listOf(navArgument("ledgerId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val ledgerId = backStackEntry.arguments?.getString("ledgerId").orEmpty()
                            val detailViewModel: LedgerDetailViewModel = viewModel(
                                key = "ledger_$ledgerId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        LedgerDetailViewModel(DueBookRepository.getInstance(app), ledgerId)
                                    }
                                }
                            )
                            LedgerDetailScreen(
                                viewModel = detailViewModel,
                                sharedByName = profile.displayName.ifBlank { profile.googleName },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    DueBookNotificationHost(
                        notifier = notifier,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }
}
