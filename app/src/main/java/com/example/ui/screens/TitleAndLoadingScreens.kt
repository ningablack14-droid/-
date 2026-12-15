package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.AppLanguage
import com.example.game.model.GameHudState
import com.example.game.model.Localization
import com.example.ui.theme.AgedPlaster
import com.example.ui.theme.BloodCrimson
import com.example.ui.theme.CharcoalMist
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.LanternGold
import com.example.ui.theme.MoonlightSlate
import com.example.ui.theme.ObsidianVoid

@Composable
fun TitleScreenOverlay(
    hud: GameHudState,
    lang: AppLanguage,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLanguage: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        ObsidianVoid.copy(alpha = 0.88f),
                        ObsidianVoid.copy(alpha = 0.42f),
                        ObsidianVoid.copy(alpha = 0.72f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Menu Action Stack
            Column(
                modifier = Modifier
                    .widthIn(min = 240.dp, max = 320.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                MenuActionButton(
                    text = Localization.ui("new_game", lang),
                    icon = Icons.Filled.PlayArrow,
                    primary = true,
                    tag = "start_game_button",
                    onClick = onNewGame
                )
                Spacer(Modifier.height(10.dp))
                MenuActionButton(
                    text = Localization.ui("continue_game", lang),
                    icon = Icons.Filled.Replay,
                    enabled = hud.hasSaveFile,
                    tag = "continue_game_button",
                    onClick = onContinue
                )
                Spacer(Modifier.height(10.dp))
                MenuActionButton(
                    text = Localization.ui("settings", lang),
                    icon = Icons.Filled.Settings,
                    tag = "settings_button",
                    onClick = onOpenSettings
                )
                Spacer(Modifier.height(10.dp))
                MenuActionButton(
                    text = Localization.ui("language", lang),
                    icon = Icons.Filled.Language,
                    tag = "language_button",
                    onClick = onToggleLanguage
                )
                Spacer(Modifier.height(10.dp))
                MenuActionButton(
                    text = Localization.ui("exit", lang),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    danger = true,
                    tag = "exit_button",
                    onClick = onExit
                )
            }

            // Right: Atmospheric Title & Headphone Spatial Audio Badge
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 32.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = Localization.ui("game_title_ar", lang),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                    color = LanternGold,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Localization.ui("game_title_en", lang),
                    style = MaterialTheme.typography.headlineLarge,
                    color = AgedPlaster.copy(alpha = 0.85f),
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = CharcoalMist.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MoonlightSlate.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = "Headphones",
                            tint = if (hud.headphonesConnected) EmberAmber else MoonlightSlate,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (hud.headphonesConnected)
                                Localization.ui("headphones_active", lang)
                            else
                                Localization.ui("headphones_hint", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedPlaster
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    text: String,
    icon: ImageVector,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    tag: String,
    onClick: () -> Unit
) {
    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(tag),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmberAmber,
                contentColor = ObsidianVoid
            )
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag(tag),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                when {
                    !enabled -> MoonlightSlate.copy(alpha = 0.18f)
                    danger -> BloodCrimson.copy(alpha = 0.7f)
                    else -> MoonlightSlate.copy(alpha = 0.45f)
                }
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CharcoalMist.copy(alpha = 0.72f),
                contentColor = if (danger) Color(0xFFFF8A8A) else AgedPlaster,
                disabledContentColor = AgedPlaster.copy(alpha = 0.3f)
            )
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LoadingScreenOverlay(hud: GameHudState, lang: AppLanguage) {
    val progress by animateFloatAsState(targetValue = hud.loadingProgress, label = "loadProg")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.94f))
            .safeDrawingPadding()
            .padding(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 540.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = Localization.ui("game_title_ar", lang),
                style = MaterialTheme.typography.displayLarge,
                color = LanternGold
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = Localization.ui("loading", lang),
                style = MaterialTheme.typography.titleMedium,
                color = AgedPlaster
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = EmberAmber,
                trackColor = CharcoalMist
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = hud.loadingTip,
                style = MaterialTheme.typography.bodyMedium,
                color = MoonlightSlate,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun IntroCutsceneOverlay(
    hud: GameHudState,
    lang: AppLanguage,
    onSkip: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top & bottom cinema letterbox bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.TopCenter)
                .background(ObsidianVoid.copy(alpha = 0.88f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(ObsidianVoid.copy(alpha = 0.88f))
        )

        if (hud.introStageText.isNotBlank()) {
            Text(
                text = hud.introStageText,
                style = MaterialTheme.typography.titleMedium,
                color = LanternGold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            )
        }

        if (hud.introCanSkip) {
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("skip_intro_button")
            ) {
                Text(
                    text = Localization.ui("skip", lang) + " >>",
                    style = MaterialTheme.typography.labelLarge,
                    color = AgedPlaster
                )
            }
        }

        hud.activeSubtitle?.let { sub ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .widthIn(max = 640.dp),
                color = ObsidianVoid.copy(alpha = 0.82f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmberAmber.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (lang == AppLanguage.ARABIC) sub.textAr else "${sub.textAr}\n${sub.textEn}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AgedPlaster,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}
