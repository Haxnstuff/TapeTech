package com.haxnstuff.redmagicruler

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.data.SettingsRepository
import com.haxnstuff.redmagicruler.model.MeasureMode
import com.haxnstuff.redmagicruler.model.RulerMath
import com.haxnstuff.redmagicruler.ui.DetailedMeasurementScreen
import com.haxnstuff.redmagicruler.ui.PhoneSettingsScreen
import com.haxnstuff.redmagicruler.ui.RulerScreen
import com.haxnstuff.redmagicruler.ui.SettingsScreen
import com.haxnstuff.redmagicruler.ui.theme.RulerTheme
import com.haxnstuff.redmagicruler.ui.theme.resolveRulerColors

private enum class AppScreen {
    RULER,
    SETTINGS,
    PHONE_SETTINGS,
    DETAILED_VIEW
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            window.attributes = attrs
        }

        val repository = SettingsRepository(applicationContext)

        setContent {
            var screenMetrics by remember { mutableStateOf(DisplayCalibrationEngine.readScreenMetrics(this)) }
            var settings by remember { mutableStateOf(repository.load()) }
            var currentScreen by remember { mutableStateOf(AppScreen.RULER) }

            var canvasHeightPx by remember { mutableFloatStateOf(0f) }
            var measureMode by remember { mutableStateOf(MeasureMode.SINGLE_ZERO) }
            var zoomLevel by remember { mutableFloatStateOf(1.0f) }
            var line1Px by remember { mutableFloatStateOf(0f) }
            var line2Px by remember { mutableFloatStateOf(0f) }
            var linesInitialized by remember { mutableStateOf(false) }
            var activeLineIndex by remember { mutableIntStateOf(1) }

            val calibration = remember(
                screenMetrics,
                settings.calibrationSource,
                settings.calibrationScaleFactor,
                settings.phonePreset,
                settings.customPhoneWidthPx,
                settings.customPhoneHeightPx,
                settings.customPhoneDiagonalInches
            ) {
                DisplayCalibrationEngine.computeCalibration(
                    widthPx = screenMetrics.widthPx,
                    heightPx = screenMetrics.heightPx,
                    systemXdpi = screenMetrics.systemXdpi,
                    systemYdpi = screenMetrics.systemYdpi,
                    source = settings.calibrationSource,
                    scaleFactor = settings.calibrationScaleFactor,
                    phonePreset = settings.phonePreset,
                    customWidthPx = settings.customPhoneWidthPx,
                    customHeightPx = settings.customPhoneHeightPx,
                    customDiagonalInches = settings.customPhoneDiagonalInches
                )
            }

            LaunchedEffect(canvasHeightPx, settings.originMode, calibration.pxPerMm) {
                if (canvasHeightPx > 10f) {
                    if (!linesInitialized) {
                        line1Px = RulerMath.mmToPixelY(
                            45.0,
                            canvasHeightPx,
                            calibration.pxPerMm,
                            settings.originMode
                        ).coerceIn(24f, canvasHeightPx - 24f)
                        line2Px = RulerMath.mmToPixelY(
                            95.0,
                            canvasHeightPx,
                            calibration.pxPerMm,
                            settings.originMode
                        ).coerceIn(24f, canvasHeightPx - 24f)
                        linesInitialized = true
                    } else {
                        line1Px = line1Px.coerceIn(0f, canvasHeightPx)
                        line2Px = line2Px.coerceIn(0f, canvasHeightPx)
                    }
                }
            }

            val line1Mm = remember(line1Px, canvasHeightPx, calibration.pxPerMm, settings.originMode) {
                if (canvasHeightPx > 0f) {
                    RulerMath.pixelYToMm(line1Px, canvasHeightPx, calibration.pxPerMm, settings.originMode)
                } else 0.0
            }
            val line2Mm = remember(line2Px, canvasHeightPx, calibration.pxPerMm, settings.originMode) {
                if (canvasHeightPx > 0f) {
                    RulerMath.pixelYToMm(line2Px, canvasHeightPx, calibration.pxPerMm, settings.originMode)
                } else 0.0
            }

            val resolvedColors = remember(
                settings.themeMode,
                settings.customThemeBgArgb,
                settings.customThemeAccentArgb,
                settings.customThemeTickArgb
            ) {
                resolveRulerColors(
                    themeMode = settings.themeMode,
                    customBgArgb = settings.customThemeBgArgb,
                    customAccentArgb = settings.customThemeAccentArgb,
                    customTickArgb = settings.customThemeTickArgb
                )
            }

            LaunchedEffect(resolvedColors.background, resolvedColors.isDark, currentScreen) {
                window.decorView.setBackgroundColor(resolvedColors.background.toArgb())
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                val lightIcons = !resolvedColors.isDark
                controller.isAppearanceLightStatusBars = lightIcons
                controller.isAppearanceLightNavigationBars = lightIcons
            }

            BackHandler(enabled = currentScreen != AppScreen.RULER) {
                currentScreen = when (currentScreen) {
                    AppScreen.PHONE_SETTINGS -> AppScreen.SETTINGS
                    AppScreen.SETTINGS -> AppScreen.RULER
                    AppScreen.DETAILED_VIEW -> AppScreen.RULER
                    AppScreen.RULER -> AppScreen.RULER
                }
            }

            RulerTheme(
                themeMode = settings.themeMode,
                customBgArgb = settings.customThemeBgArgb,
                customAccentArgb = settings.customThemeAccentArgb,
                customTickArgb = settings.customThemeTickArgb
            ) {
                Crossfade(targetState = currentScreen, label = "screen_switch") { screen ->
                    when (screen) {
                        AppScreen.RULER -> {
                            RulerScreen(
                                settings = settings,
                                calibration = calibration,
                                measureMode = measureMode,
                                onMeasureModeChange = { measureMode = it },
                                zoomLevel = zoomLevel,
                                onZoomLevelChange = { zoomLevel = it },
                                line1Px = line1Px,
                                onLine1PxChange = { line1Px = it },
                                line2Px = line2Px,
                                onLine2PxChange = { line2Px = it },
                                activeLineIndex = activeLineIndex,
                                onActiveLineIndexChange = { activeLineIndex = it },
                                onCanvasHeightChange = { canvasHeightPx = it },
                                onUpdateSettings = { updated ->
                                    settings = updated
                                    repository.save(updated)
                                },
                                onOpenSettings = { currentScreen = AppScreen.SETTINGS },
                                onOpenDetailedView = { currentScreen = AppScreen.DETAILED_VIEW }
                            )
                        }

                        AppScreen.SETTINGS -> {
                            SettingsScreen(
                                settings = settings,
                                calibration = calibration,
                                onUpdateSettings = { updated ->
                                    settings = updated
                                    repository.save(updated)
                                },
                                onOpenPhoneSettings = { currentScreen = AppScreen.PHONE_SETTINGS },
                                onBack = { currentScreen = AppScreen.RULER }
                            )
                        }

                        AppScreen.PHONE_SETTINGS -> {
                            PhoneSettingsScreen(
                                settings = settings,
                                onUpdateSettings = { updated ->
                                    settings = updated
                                    repository.save(updated)
                                },
                                onAutoDetectScreenMetrics = {
                                    val fresh = DisplayCalibrationEngine.readScreenMetrics(this@MainActivity)
                                    screenMetrics = fresh
                                    fresh
                                },
                                onBack = { currentScreen = AppScreen.SETTINGS }
                            )
                        }

                        AppScreen.DETAILED_VIEW -> {
                            DetailedMeasurementScreen(
                                settings = settings,
                                calibration = calibration,
                                measureMode = measureMode,
                                line1Mm = line1Mm,
                                line2Mm = line2Mm,
                                line1Px = line1Px,
                                line2Px = line2Px,
                                zoomLevel = zoomLevel,
                                onBack = { currentScreen = AppScreen.RULER }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
