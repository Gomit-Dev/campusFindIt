package com.example.campusfindit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.campusfindit.data.UserProfile
import com.example.campusfindit.data.UserRepository
import com.example.campusfindit.navigation.Screen
import com.example.campusfindit.ui.auth.LoginScreen
import com.example.campusfindit.ui.auth.SignUpScreen
import com.example.campusfindit.ui.main.MainScreen
import com.example.campusfindit.ui.splash.SplashScreen
import com.example.campusfindit.ui.theme.CampusFindItTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CampusFindItTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FindItCampusApp()
                }
            }
        }
    }
}

@Composable
fun FindItCampusApp() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var userProfile by remember { mutableStateOf(UserProfile()) }

    Crossfade(
        targetState = currentScreen,
        animationSpec = tween(durationMillis = 400),
        label = "AppScreenTransition"
    ) { screen ->
        when (screen) {
            is Screen.Splash -> {
                SplashScreen(
                    onSplashFinished = {
                        val firebaseUser = FirebaseAuth.getInstance().currentUser
                        if (firebaseUser != null && firebaseUser.email != null) {
                            UserRepository.fetchUserProfile(firebaseUser.uid, firebaseUser.email!!) { fetchedProfile ->
                                userProfile = fetchedProfile
                                currentScreen = Screen.Main
                            }
                        } else {
                            currentScreen = Screen.Login
                        }
                    }
                )
            }
            is Screen.Login -> {
                LoginScreen(
                    onLoginSuccess = { loggedInProfile ->
                        userProfile = loggedInProfile
                        currentScreen = Screen.Main
                    },
                    onNavigateToSignUp = {
                        currentScreen = Screen.SignUp
                    }
                )
            }
            is Screen.SignUp -> {
                SignUpScreen(
                    onSignUpSuccess = { newProfile ->
                        userProfile = newProfile
                        currentScreen = Screen.Main
                    },
                    onNavigateToLogin = {
                        currentScreen = Screen.Login
                    }
                )
            }
            is Screen.Main -> {
                MainScreen(
                    userProfile = userProfile,
                    onUpdateProfile = { updatedProfile ->
                        userProfile = updatedProfile
                    },
                    onLogout = {
                        FirebaseAuth.getInstance().signOut()
                        currentScreen = Screen.Login
                    }
                )
            }
        }
    }
}
