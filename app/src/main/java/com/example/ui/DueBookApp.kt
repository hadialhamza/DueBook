package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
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
import com.example.auth.signOutGoogle
import com.example.data.DueBookRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LedgerDetailScreen
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LedgerDetailViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_HOME = "home"
const val ROUTE_LEDGER_DETAIL = "ledger/{ledgerId}"

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun DueBookApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation immediately */ })
    } else {
        key(user.uid) {
            AuthenticatedDueBookNav(user = user)
        }
    }
}

@Composable
private fun AuthenticatedDueBookNav(user: FirebaseUser) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val homeViewModel: HomeViewModel = viewModel(
        key = "home_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = DueBookRepository.getCloudOnlyFirestore(
                    app.getString(R.string.firestore_database_id)
                )
                HomeViewModel(DueBookRepository(db), user.uid)
            }
        }
    )

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME
    ) {
        composable(route = ROUTE_HOME) {
            HomeScreen(
                viewModel = homeViewModel,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                onOpenLedger = { ledgerId ->
                    navController.navigate("ledger/$ledgerId")
                },
                onSignOut = {
                    signOutGoogle(credentialManager, scope)
                }
            )
        }

        composable(
            route = ROUTE_LEDGER_DETAIL,
            arguments = listOf(navArgument("ledgerId") { type = NavType.StringType })
        ) { backStackEntry ->
            val ledgerId = backStackEntry.arguments?.getString("ledgerId").orEmpty()
            val detailViewModel: LedgerDetailViewModel = viewModel(
                key = "ledger_${user.uid}_$ledgerId",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = DueBookRepository.getCloudOnlyFirestore(
                            app.getString(R.string.firestore_database_id)
                        )
                        LedgerDetailViewModel(DueBookRepository(db), user.uid, ledgerId)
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
