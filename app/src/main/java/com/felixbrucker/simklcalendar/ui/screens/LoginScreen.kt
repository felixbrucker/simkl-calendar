package com.felixbrucker.simklcalendar.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.felixbrucker.simklcalendar.R
import com.felixbrucker.simklcalendar.data.database.entities.UserToken
import com.felixbrucker.simklcalendar.ui.composable.ExpressiveLoadingIndicator
import com.felixbrucker.simklcalendar.ui.theme.ErrorPink
import com.felixbrucker.simklcalendar.ui.theme.OutlineVariant
import com.felixbrucker.simklcalendar.ui.theme.PurpleLight
import com.felixbrucker.simklcalendar.ui.theme.SurfaceContainer
import com.felixbrucker.simklcalendar.ui.theme.SurfaceDark
import com.felixbrucker.simklcalendar.ui.theme.SurfaceGreyDark
import com.felixbrucker.simklcalendar.ui.theme.SurfacePurple
import com.felixbrucker.simklcalendar.ui.theme.TextPrimary
import com.felixbrucker.simklcalendar.ui.theme.TextSubtle
import com.felixbrucker.simklcalendar.ui.viewmodel.LoginViewModel
import androidx.core.net.toUri

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel(),
    onLoginSuccess: () -> Unit,
    onLaunchAuthTab: ((url: String) -> Unit)? = null,
) {
    val token by viewModel.userToken.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val isLoginCompleted by viewModel.isLoginCompleted.collectAsState()
    val showAuthV2UpgradeHint by viewModel.showAuthV2UpgradeHint.collectAsState()
    val isConfigured = viewModel.isRealApiConfigured()

    LoginContent(
        token = token,
        isSyncing = isSyncing,
        isLoginCompleted = isLoginCompleted,
        showAuthV2UpgradeHint = showAuthV2UpgradeHint,
        isConfigured = isConfigured,
        onCreateAuthUrl = { viewModel.createAuthorizationUrl("simklcalendar://auth") },
        onLoginSuccess = onLoginSuccess,
        modifier = modifier,
        onLaunchAuthTab = onLaunchAuthTab
    )
}

@Composable
fun LoginContent(
    token: UserToken?,
    isSyncing: Boolean,
    isLoginCompleted: Boolean,
    showAuthV2UpgradeHint: Boolean,
    isConfigured: Boolean,
    onCreateAuthUrl: () -> String?,
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    onLaunchAuthTab: ((url: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    var oauthError by remember { mutableStateOf<String?>(null) }

    // Redirect to calendar dashboard if already logged in on initial entry,
    // or when the login flow completes and isLoginCompleted is signaled.
    val initialToken = remember { token }
    LaunchedEffect(token, isLoginCompleted) {
        if (initialToken != null || isLoginCompleted) {
            onLoginSuccess()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBars
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SurfaceContainer,
                            SurfaceDark
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // App Logo
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(SurfaceGreyDark)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Simkl Calendar Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "SIMKL CALENDAR",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Track your favorite TV Shows, Anime & Movies",
                    fontSize = 15.sp,
                    color = TextSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                )

                if (showAuthV2UpgradeHint) {
                    AuthV2UpgradeCard()
                }

                // OAuth Options Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
                    border = BorderStroke(1.dp, OutlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Authenticate with Simkl",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        if (isConfigured) {
                            Button(
                                onClick = {
                                    oauthError = null
                                    val authUrl = onCreateAuthUrl()
                                    if (authUrl != null) {
                                        if (onLaunchAuthTab != null) {
                                            onLaunchAuthTab(authUrl)
                                        } else {
                                            val intent = Intent(Intent.ACTION_VIEW, authUrl.toUri())
                                            context.startActivity(intent)
                                        }
                                    } else {
                                        oauthError = "Could not initialize PKCE OAuth flow"
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurpleLight,
                                    contentColor = SurfacePurple
                                ),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !isSyncing
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                Text("Log in with Simkl Account", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            }
                        } else {
                            // Info alert when client credentials are placeholder
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceGreyDark, RoundedCornerShape(8.dp))
                                    .border(BorderStroke(1.dp, OutlineVariant), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = ErrorPink)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Secrets Not Configured",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = ErrorPink
                                    )
                                    Text(
                                        text = "SIMKL_CLIENT_ID is missing from secrets panel.",
                                        fontSize = 12.sp,
                                        color = TextSubtle
                                    )
                                }
                            }
                        }

                        oauthError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Authentication Error: $err",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (isSyncing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveLoadingIndicator(color = PurpleLight, contained = true)
                }
            }
        }
    }
}

@Composable
private fun AuthV2UpgradeCard() {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfacePurple),
        border = BorderStroke(1.dp, PurpleLight),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = PurpleLight,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Auth V2 Upgrade Required",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Simkl has upgraded to Auth V2 authentication. Please log in again to reconnect your account. All your saved watchlist items, custom settings, and watched history have been preserved.",
                    fontSize = 13.sp,
                    color = TextPrimary
                )
            }
        }
    }
}
