// screens/WelcomeScreen.kt
package com.example.cpms.screens.login

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.navigation.Screen
import com.example.cpms.ui.theme.CPMSTheme
import com.example.cpms.ui.theme.Philosopher
import com.example.cpms.ui.theme.Tapestry

@Composable
fun WelcomeScreen(navController: NavController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF664FA3), Color(0xFF4A148C))
                )
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            val screenWidth = maxWidth

            // Responsive sizing based on screen dimensions
            val topIconSize = minOf(screenHeight * 0.10f, screenWidth * 0.18f)
            val titleFontSize = (screenHeight * 0.045f).value.sp
            val subtitleFontSize = (screenHeight * 0.017f).value.sp
            val cardIconSize = (screenHeight * 0.065f)
            val cardTitleFontSize = (screenHeight * 0.028f).value.sp
            val cardSubtitleFontSize = (screenHeight * 0.015f).value.sp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(screenHeight * 0.04f))

                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(topIconSize)
                )

                Spacer(Modifier.height(screenHeight * 0.02f))

                Text(
                    "CPMS",
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Philosopher,
                    color = Color.White
                )

                Text(
                    "Construction Project Management System",
                    fontSize = 10.sp,
                    fontFamily = Tapestry,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(Modifier.height(screenHeight * 0.04f))

                // Cards Section - Three equal-sized cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val cards = listOf(
                        Triple("Create Company", "Register your construction company", Icons.Default.BusinessCenter),
                        Triple("Login", "Already have an account? Login here", Icons.Default.Login),
                        Triple("Request to Join", "Submit details and choose a company", Icons.Default.PersonAdd)
                    )
                    val routes = listOf(Screen.CompanySetup.route, Screen.Login.route, "join_company")

                    cards.forEachIndexed { index, (title, subtitle, icon) ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable {
                                    navController.navigate(routes[index])
                                },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = Color(0xFF4A148C),
                                    modifier = Modifier.size(cardIconSize)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    title,
                                    fontSize = cardTitleFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4A148C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    subtitle,
                                    fontSize = cardSubtitleFontSize,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .fillMaxWidth(),
                                    lineHeight = (cardSubtitleFontSize.value * 1.3f).sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun WelcomeScreenPreview() {
    CPMSTheme {
        WelcomeScreen(navController = NavController(LocalContext.current))
    }
}
