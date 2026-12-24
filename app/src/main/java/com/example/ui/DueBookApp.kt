package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.DueBookRepository
import com.example.model.ThemeMode
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LedgerDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.DueBookTheme
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LedgerDetailViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_HOME = "home"
const val ROUTE_PROFILE = "profile"
const val ROUTE_LEDGER_DETAIL = "ledger/{ledgerId}"

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun DueBookApp(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val repository = remember(context) {
        DueBookRepository.getInstance(
            context = context.applicationContext,
            databaseId = context.getString(R.string.firestore_database_id)
        )
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val profile by repository.observeProfile().collectAsStateWithLifecycle(
        initialValue = com.example.model.UserProfile()
    )

    // Trigger one background full sync only when transitioning to a signed-in user session
    var lastSyncedUid by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid != null && uid != lastSyncedUid) {
            lastSyncedUid = uid
            repository.triggerBackgroundFullSync()
        } else if (uid == null) {
            lastSyncedUid = null
        }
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
                val repo = DueBookRepository.getInstance(
                    app,
                    app.getString(R.string.firestore_database_id)
                )
                HomeViewModel(repo)
            }
        }
    )

    DueBookTheme(darkTheme = useDarkTheme) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME
        ) {
            composable(route = ROUTE_HOME) {
                HomeScreen(
                    viewModel = homeViewModel,
                    googleDisplayName = currentUser?.displayName.orEmpty(),
                    googleEmail = currentUser?.email.orEmpty(),
                    googlePhotoUrl = currentUser?.photoUrl?.toString(),
                    onOpenLedger = { ledgerId ->
                        navController.navigate("ledger/$ledgerId")
                    },
                    onOpenProfile = {
                        navController.navigate(ROUTE_PROFILE)
                    }
                )
            }

            composable(route = ROUTE_PROFILE) {
                val profileViewModel: ProfileViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val repo = DueBookRepository.getInstance(
                                app,
                                app.getString(R.string.firestore_database_id)
                            )
                            ProfileViewModel(repo)
                        }
                    }
                )
                ProfileScreen(
                    viewModel = profileViewModel,
                    googleDisplayName = currentUser?.displayName.orEmpty(),
                    googleEmail = currentUser?.email.orEmpty(),
                    googlePhotoUrl = currentUser?.photoUrl?.toString(),
                    isSignedIn = currentUser != null,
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
                            val repo = DueBookRepository.getInstance(
                                app,
                                app.getString(R.string.firestore_database_id)
                            )
                            LedgerDetailViewModel(repo, ledgerId)
                        }
                    }
                )
                LedgerDetailScreen(
                    viewModel = detailViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
