package com.example.grama

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.grama.ui.route.RouteScreen
import com.example.grama.ui.theme.GRAMATheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var auth: FirebaseAuth
    @Inject lateinit var messaging: FirebaseMessaging

    private var userId by mutableStateOf("")
    private var authError by mutableStateOf<String?>(null)
    private val routeId = BuildConfig.ROUTE_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        signInAnonymouslyIfNeeded()
        messaging.subscribeToTopic("route_$routeId")
        setContent {
            GRAMATheme {
                RouteScreen(
                    viewModel = hiltViewModel(),
                    routeId = routeId,
                    userId = userId,
                    userName = "Ravi",
                    authReady = userId.isNotBlank(),
                    authMessage = authError
                )
            }
        }
    }

    private fun signInAnonymouslyIfNeeded() {
        auth.currentUser?.let { user ->
            userId = user.uid
            return
        }
        auth.signInAnonymously()
            .addOnSuccessListener { result ->
                result.user?.uid?.let {
                    userId = it
                    authError = null
                }
            }
            .addOnFailureListener { error ->
                authError = error.toAuthStatusMessage()
            }
    }

    private fun Throwable.toAuthStatusMessage(): String {
        val authCode = (this as? FirebaseAuthException)?.errorCode
        return when (authCode) {
            "ERROR_CONFIGURATION_NOT_FOUND" ->
                "Anonymous sign-in is not enabled for this Firebase project. In Firebase Console, open Authentication > Sign-in method and enable Anonymous."
            else -> "Unable to sign in anonymously: ${localizedMessage ?: message ?: "Unknown Firebase error"}"
        }
    }
}
