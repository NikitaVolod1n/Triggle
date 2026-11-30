package com.example.triangularchess.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kursach.R
import com.example.kursach.screens.RulesOverlay

private enum class ExpandedMenu {
    NONE,
    LOCAL,
    ONLINE
}

@Composable
fun StartScreen(
    onModeSelected: (Int) -> Unit,
    onCreateOnlineGame: () -> Unit = {},
    onJoinOnlineGame: () -> Unit = {}
) {
    val gradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF1E293B)
            )
        )
    }

    val modes = remember { listOf(2, 3, 4) }
    var expandedMenu by remember { mutableStateOf(ExpandedMenu.NONE) }
    var showRules by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 })
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                Text(
                    text = stringResource(R.string.welcome_name),
                    fontSize = 32.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.choose_mode),
                    fontSize = 18.sp,
                    color = Color(0xFFCBD5E1)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 1. Играть на устройстве
                MainMenuButton(
                    text = stringResource(R.string.play_local),
                    isActive = expandedMenu == ExpandedMenu.LOCAL,
                    onClick = {
                        expandedMenu = if (expandedMenu == ExpandedMenu.LOCAL) {
                            ExpandedMenu.NONE
                        } else {
                            ExpandedMenu.LOCAL
                        }
                    }
                )

                AnimatedVisibility(
                    visible = expandedMenu == ExpandedMenu.LOCAL,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        modes.forEach { players ->
                            SubMenuButton(
                                text = "$players игрока",
                                onClick = { onModeSelected(players) }
                            )
                        }
                    }
                }

                // 2. Играть по сети
                MainMenuButton(
                    text = stringResource(R.string.play_online),
                    isActive = expandedMenu == ExpandedMenu.ONLINE,
                    onClick = {
                        expandedMenu = if (expandedMenu == ExpandedMenu.ONLINE) {
                            ExpandedMenu.NONE
                        } else {
                            ExpandedMenu.ONLINE
                        }
                    }
                )

                AnimatedVisibility(
                    visible = expandedMenu == ExpandedMenu.ONLINE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        SubMenuButton(
                            text = stringResource(R.string.create_game),
                            onClick = onCreateOnlineGame
                        )
                        SubMenuButton(
                            text = stringResource(R.string.join_game),
                            onClick = onJoinOnlineGame
                        )
                    }
                }
            }
        }
        }

        TextButton(
            onClick = { showRules = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Правила игры",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp
            )
        }

        if (showRules) {
            RulesOverlay(onDismiss = { showRules = false })
        }
    }
}

@Composable
private fun MainMenuButton(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isActive) Color(0xFF1D4ED8) else Color(0xFF2563EB),
            contentColor = Color.White
        )
    ) {
        Text(
            text = text,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SubMenuButton(
    text: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0xFF1E293B),
            contentColor = Color.White
        )
    ) {
        Text(
            text = text,
            fontSize = 16.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StartScreenPreview() {
    MaterialTheme {
        StartScreen(onModeSelected = {})
    }
}
