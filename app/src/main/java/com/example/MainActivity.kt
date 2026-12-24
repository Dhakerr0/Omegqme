package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import com.example.core.configureAppCheck
import com.example.ui.LootPulseMainApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CanvasBase
import com.example.ui.theme.LootPulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            // Defer heavy auth/Firestore/Room tree past the first compositor frame
            // so SurfaceSyncGroup completes wmsSync-VRI[MainActivity] well under 1000ms.
            var firstFrameCommitted by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                withFrameNanos { }
                firstFrameCommitted = true
            }

            if (!firstFrameCommitted) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CanvasBase),
                )
            } else {
                LootPulseTheme {
                    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

                    DisposableEffect(Unit) {
                        val listener = FirebaseAuth.AuthStateListener { auth ->
                            currentUser = auth.currentUser
                        }
                        Firebase.auth.addAuthStateListener(listener)
                        onDispose {
                            Firebase.auth.removeAuthStateListener(listener)
                        }
                    }

                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            },
                        )
                    } else {
                        key(user.uid) {
                            LootPulseMainApp(
                                currentUserId = user.uid,
                                onSignedOut = {
                                    currentUser = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
