package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.logic.GameViewModel
import com.example.game.model.PuzzleType
import com.example.game.model.UiScreen
import com.example.ui.screens.EndingScreen
import com.example.ui.screens.GameplayHud
import com.example.ui.screens.IntroCutsceneOverlay
import com.example.ui.screens.InventoryModal
import com.example.ui.screens.LoadingScreenOverlay
import com.example.ui.screens.PauseModal
import com.example.ui.screens.PuzzleModalRouter
import com.example.ui.screens.SettingsModal
import com.example.ui.screens.TitleScreenOverlay
import com.example.ui.theme.AbandonedHouseTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()
    private var glView: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            AbandonedHouseTheme {
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val lang = settings.language

                BackHandler(enabled = hud.screen == UiScreen.PLAYING) {
                    when {
                        hud.activePuzzle != PuzzleType.NONE -> viewModel.closeActivePuzzle()
                        hud.showInventory -> viewModel.toggleInventory()
                        hud.showSettings -> viewModel.openSettings(false)
                        else -> viewModel.togglePause()
                    }
                }

                BackHandler(enabled = hud.screen == UiScreen.TITLE && hud.showSettings) {
                    viewModel.openSettings(false)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Real OpenGL ES 3.0 3D World Surface
                    if (hud.screen != UiScreen.ENDING) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                GLSurfaceView(ctx).apply {
                                    setEGLContextClientVersion(3)
                                    preserveEGLContextOnPause = true
                                    setRenderer(viewModel.renderer)
                                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                                    glView = this
                                }
                            }
                        )
                    }

                    when (hud.screen) {
                        UiScreen.TITLE -> {
                            TitleScreenOverlay(
                                hud = hud,
                                lang = lang,
                                onNewGame = viewModel::onNewGame,
                                onContinue = viewModel::onContinueGame,
                                onOpenSettings = { viewModel.openSettings(true) },
                                onToggleLanguage = viewModel::toggleLanguage,
                                onExit = { finish() }
                            )
                        }
                        UiScreen.LOADING -> {
                            LoadingScreenOverlay(hud = hud, lang = lang)
                        }
                        UiScreen.INTRO_CUTSCENE -> {
                            IntroCutsceneOverlay(
                                hud = hud,
                                lang = lang,
                                onSkip = viewModel::skipIntro
                            )
                        }
                        UiScreen.PLAYING -> {
                            GameplayHud(
                                hud = hud,
                                lang = lang,
                                onJoystickMove = viewModel::setJoystick,
                                onCameraLook = viewModel::addCameraLook,
                                onSprintChange = viewModel::setSprinting,
                                onToggleCrouch = viewModel::toggleCrouch,
                                onToggleFlashlight = viewModel::toggleFlashlight,
                                onInteract = viewModel::interact,
                                onExitHiding = viewModel::exitHiding,
                                onToggleInventory = viewModel::toggleInventory,
                                onTogglePause = viewModel::togglePause
                            )

                            if (hud.showInventory) {
                                InventoryModal(
                                    hud = hud,
                                    lang = lang,
                                    onUseBattery = viewModel::useBatteryItem,
                                    onClose = viewModel::toggleInventory
                                )
                            }

                            if (hud.activePuzzle != PuzzleType.NONE) {
                                PuzzleModalRouter(
                                    puzzleType = hud.activePuzzle,
                                    lang = lang,
                                    hasMedallion = hud.inventory.any { it.id == "silver_medallion" },
                                    hasPhotoSolved = hud.solvedPuzzles.contains(PuzzleType.PHOTO_ASSEMBLY),
                                    onSubmitPadlock = viewModel::submitPadlockCode,
                                    onSolvePhoto = viewModel::solvePhotoAssembly,
                                    onSolveGenerator = viewModel::solveGeneratorPuzzle,
                                    onSubmitSymbols = viewModel::submitSymbolSequence,
                                    onChooseEnding = viewModel::chooseFinalEnding,
                                    onDismiss = viewModel::closeActivePuzzle
                                )
                            }

                            if (hud.showPauseMenu && !hud.showSettings) {
                                PauseModal(
                                    lang = lang,
                                    onResume = viewModel::togglePause,
                                    onSettings = { viewModel.openSettings(true) },
                                    onSaveQuit = viewModel::saveAndReturnToTitle
                                )
                            }
                        }
                        UiScreen.ENDING -> {
                            hud.ending?.let { end ->
                                EndingScreen(
                                    ending = end,
                                    lang = lang,
                                    onPlayAgain = viewModel::onNewGame,
                                    onBackToTitle = viewModel::saveAndReturnToTitle
                                )
                            }
                        }
                    }

                    if (hud.showSettings) {
                        SettingsModal(
                            settings = settings,
                            onUpdate = viewModel::updateSettings,
                            onClose = { viewModel.openSettings(false) }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        viewModel.startGyroListenerIfNeeded()
        hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        viewModel.stopGyroListener()
    }

    private fun hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.insetsController?.let { ctrl ->
                ctrl.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                ctrl.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                )
        }
    }
}
