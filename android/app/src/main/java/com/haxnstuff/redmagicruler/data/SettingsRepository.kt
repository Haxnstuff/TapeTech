package com.haxnstuff.redmagicruler.data

import android.content.Context
import android.content.SharedPreferences
import com.haxnstuff.redmagicruler.calibration.DisplayCalibrationEngine
import com.haxnstuff.redmagicruler.model.CalibrationSource
import com.haxnstuff.redmagicruler.model.OriginMode
import com.haxnstuff.redmagicruler.model.PanelCorner
import com.haxnstuff.redmagicruler.model.PanelDockSide
import com.haxnstuff.redmagicruler.model.PanelPosition
import com.haxnstuff.redmagicruler.model.PhonePreset
import com.haxnstuff.redmagicruler.model.RulerEdge
import com.haxnstuff.redmagicruler.model.RulerSettings
import com.haxnstuff.redmagicruler.model.ThemeMode
import com.haxnstuff.redmagicruler.model.UnitSystem

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): RulerSettings {
        val unitSystem = enumOrDefault(prefs.getString(KEY_UNIT_SYSTEM, null), UnitSystem.METRIC)
        val themeMode = enumOrDefault(prefs.getString(KEY_THEME_MODE, null), ThemeMode.DARK)
        val rulerEdge = enumOrDefault(prefs.getString(KEY_RULER_EDGE, null), RulerEdge.LEFT)
        val originMode = enumOrDefault(prefs.getString(KEY_ORIGIN_MODE, null), OriginMode.TOP_MARGIN)
        val calibrationSource = enumOrDefault(
            prefs.getString(KEY_CALIBRATION_SOURCE, null),
            CalibrationSource.REDMAGIC_11_PRO
        )
        val scaleFactor = prefs.getFloat(KEY_SCALE_FACTOR, 1.0f).coerceIn(
            DisplayCalibrationEngine.MIN_SCALE_FACTOR,
            DisplayCalibrationEngine.MAX_SCALE_FACTOR
        )
        val hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        val showSecondaryUnits = prefs.getBoolean(KEY_SHOW_SECONDARY_UNITS, false)
        val showZoomDetails = prefs.getBoolean(KEY_SHOW_ZOOM_DETAILS, false)
        val showScaleBadge = prefs.getBoolean(KEY_SHOW_SCALE_BADGE, false)
        val showZoomControls = prefs.getBoolean(KEY_SHOW_ZOOM_CONTROLS, false)
        val showGridLines = prefs.getBoolean(KEY_SHOW_GRID_LINES, false)
        val showBubbleLevel = prefs.getBoolean(KEY_SHOW_BUBBLE_LEVEL, false)
        val holdForDetailsEnabled = prefs.getBoolean(KEY_HOLD_FOR_DETAILS_ENABLED, true)
        val distancePanelPosition = loadPanelPosition(
            cornerKey = KEY_DISTANCE_PANEL_CORNER,
            xKey = KEY_DISTANCE_PANEL_X_FRAC,
            yKey = KEY_DISTANCE_PANEL_Y_FRAC,
            dockKey = KEY_DISTANCE_PANEL_DOCK,
            defaultPosition = PanelPosition.fromCorner(PanelCorner.BOTTOM_RIGHT)
        )
        var zoomPanelPosition = loadPanelPosition(
            cornerKey = KEY_ZOOM_PANEL_CORNER,
            xKey = KEY_ZOOM_PANEL_X_FRAC,
            yKey = KEY_ZOOM_PANEL_Y_FRAC,
            dockKey = KEY_ZOOM_PANEL_DOCK,
            defaultPosition = PanelPosition.docked(
                side = PanelDockSide.LEFT,
                fallbackCorner = PanelCorner.BOTTOM_LEFT
            )
        )
        if (!prefs.getBoolean(KEY_MIGRATED_ZOOM_SIDE_BY_SIDE, false) ||
            !prefs.getBoolean(KEY_MIGRATED_ZOOM_DOCK_V2, false)
        ) {
            val migrationEditor = prefs.edit()
                .putBoolean(KEY_MIGRATED_ZOOM_SIDE_BY_SIDE, true)
                .putBoolean(KEY_MIGRATED_ZOOM_DOCK_V2, true)
            if (distancePanelPosition.snappedCorner == PanelCorner.BOTTOM_RIGHT &&
                (zoomPanelPosition.snappedCorner == PanelCorner.BOTTOM_RIGHT ||
                    zoomPanelPosition.snappedCorner == PanelCorner.BOTTOM_LEFT)
            ) {
                zoomPanelPosition = PanelPosition.docked(
                    side = PanelDockSide.LEFT,
                    fallbackCorner = PanelCorner.BOTTOM_LEFT
                )
                savePanelPosition(
                    migrationEditor,
                    zoomPanelPosition,
                    KEY_ZOOM_PANEL_CORNER,
                    KEY_ZOOM_PANEL_X_FRAC,
                    KEY_ZOOM_PANEL_Y_FRAC,
                    KEY_ZOOM_PANEL_DOCK
                )
            }
            migrationEditor.apply()
        }
        val phonePreset = enumOrDefault(
            prefs.getString(KEY_PHONE_PRESET, null),
            PhonePreset.REDMAGIC
        )
        val customPhoneSizeInput = prefs.getString(KEY_CUSTOM_PHONE_PX_INPUT, "") ?: ""
        val customPhoneDiagonalInput = prefs.getString(KEY_CUSTOM_PHONE_DIAGONAL_INPUT, "") ?: ""
        val customPhoneWidthPx = prefs.getInt(
            KEY_CUSTOM_PHONE_WIDTH_PX,
            DisplayCalibrationEngine.NATIVE_WIDTH_PX
        ).coerceIn(
            DisplayCalibrationEngine.MIN_CUSTOM_WIDTH_PX,
            DisplayCalibrationEngine.MAX_CUSTOM_WIDTH_PX
        )
        val customPhoneHeightPx = prefs.getInt(
            KEY_CUSTOM_PHONE_HEIGHT_PX,
            DisplayCalibrationEngine.NATIVE_HEIGHT_PX
        ).coerceIn(
            DisplayCalibrationEngine.MIN_CUSTOM_HEIGHT_PX,
            DisplayCalibrationEngine.MAX_CUSTOM_HEIGHT_PX
        )
        val customPhoneDiagonalInches = prefs.getFloat(
            KEY_CUSTOM_PHONE_DIAGONAL_INCHES,
            DisplayCalibrationEngine.DIAGONAL_INCHES.toFloat()
        ).toDouble().coerceIn(
            DisplayCalibrationEngine.MIN_CUSTOM_DIAGONAL_INCHES,
            DisplayCalibrationEngine.MAX_CUSTOM_DIAGONAL_INCHES
        )
        val customThemeBgArgb = prefs.getLong(KEY_CUSTOM_THEME_BG, 0xFF000000L)
        val customThemeAccentArgb = prefs.getLong(KEY_CUSTOM_THEME_ACCENT, 0xFF00E5FFL)
        val customThemeTickArgb = prefs.getLong(KEY_CUSTOM_THEME_TICK, 0xFFF4F6FAL)

        return RulerSettings(
            unitSystem = unitSystem,
            themeMode = themeMode,
            rulerEdge = rulerEdge,
            originMode = originMode,
            calibrationSource = calibrationSource,
            calibrationScaleFactor = scaleFactor,
            hapticsEnabled = hapticsEnabled,
            showSecondaryUnits = showSecondaryUnits,
            showZoomDetails = showZoomDetails,
            showScaleBadge = showScaleBadge,
            showZoomControls = showZoomControls,
            showGridLines = showGridLines,
            showBubbleLevel = showBubbleLevel,
            holdForDetailsEnabled = holdForDetailsEnabled,
            distancePanelPosition = distancePanelPosition,
            zoomPanelPosition = zoomPanelPosition,
            phonePreset = phonePreset,
            customPhoneSizeInput = customPhoneSizeInput,
            customPhoneDiagonalInput = customPhoneDiagonalInput,
            customPhoneWidthPx = customPhoneWidthPx,
            customPhoneHeightPx = customPhoneHeightPx,
            customPhoneDiagonalInches = customPhoneDiagonalInches,
            customThemeBgArgb = customThemeBgArgb,
            customThemeAccentArgb = customThemeAccentArgb,
            customThemeTickArgb = customThemeTickArgb
        )
    }

    fun save(settings: RulerSettings) {
        val editor = prefs.edit()
            .putString(KEY_UNIT_SYSTEM, settings.unitSystem.name)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_RULER_EDGE, settings.rulerEdge.name)
            .putString(KEY_ORIGIN_MODE, settings.originMode.name)
            .putString(KEY_CALIBRATION_SOURCE, settings.calibrationSource.name)
            .putFloat(
                KEY_SCALE_FACTOR,
                settings.calibrationScaleFactor.coerceIn(
                    DisplayCalibrationEngine.MIN_SCALE_FACTOR,
                    DisplayCalibrationEngine.MAX_SCALE_FACTOR
                )
            )
            .putBoolean(KEY_HAPTICS_ENABLED, settings.hapticsEnabled)
            .putBoolean(KEY_SHOW_SECONDARY_UNITS, settings.showSecondaryUnits)
            .putBoolean(KEY_SHOW_ZOOM_DETAILS, settings.showZoomDetails)
            .putBoolean(KEY_SHOW_SCALE_BADGE, settings.showScaleBadge)
            .putBoolean(KEY_SHOW_ZOOM_CONTROLS, settings.showZoomControls)
            .putBoolean(KEY_SHOW_GRID_LINES, settings.showGridLines)
            .putBoolean(KEY_SHOW_BUBBLE_LEVEL, settings.showBubbleLevel)
            .putBoolean(KEY_HOLD_FOR_DETAILS_ENABLED, settings.holdForDetailsEnabled)
            .putBoolean(KEY_MIGRATED_ZOOM_SIDE_BY_SIDE, true)
            .putBoolean(KEY_MIGRATED_ZOOM_DOCK_V2, true)
        savePanelPosition(
            editor,
            settings.distancePanelPosition,
            KEY_DISTANCE_PANEL_CORNER,
            KEY_DISTANCE_PANEL_X_FRAC,
            KEY_DISTANCE_PANEL_Y_FRAC,
            KEY_DISTANCE_PANEL_DOCK
        )
        savePanelPosition(
            editor,
            settings.zoomPanelPosition,
            KEY_ZOOM_PANEL_CORNER,
            KEY_ZOOM_PANEL_X_FRAC,
            KEY_ZOOM_PANEL_Y_FRAC,
            KEY_ZOOM_PANEL_DOCK
        )
        editor
            .putString(KEY_PHONE_PRESET, settings.phonePreset.name)
            .putString(KEY_CUSTOM_PHONE_PX_INPUT, settings.customPhoneSizeInput)
            .putString(KEY_CUSTOM_PHONE_DIAGONAL_INPUT, settings.customPhoneDiagonalInput)
            .putInt(
                KEY_CUSTOM_PHONE_WIDTH_PX,
                settings.customPhoneWidthPx.coerceIn(
                    DisplayCalibrationEngine.MIN_CUSTOM_WIDTH_PX,
                    DisplayCalibrationEngine.MAX_CUSTOM_WIDTH_PX
                )
            )
            .putInt(
                KEY_CUSTOM_PHONE_HEIGHT_PX,
                settings.customPhoneHeightPx.coerceIn(
                    DisplayCalibrationEngine.MIN_CUSTOM_HEIGHT_PX,
                    DisplayCalibrationEngine.MAX_CUSTOM_HEIGHT_PX
                )
            )
            .putFloat(
                KEY_CUSTOM_PHONE_DIAGONAL_INCHES,
                settings.customPhoneDiagonalInches.coerceIn(
                    DisplayCalibrationEngine.MIN_CUSTOM_DIAGONAL_INCHES,
                    DisplayCalibrationEngine.MAX_CUSTOM_DIAGONAL_INCHES
                ).toFloat()
            )
            .putLong(KEY_CUSTOM_THEME_BG, settings.customThemeBgArgb)
            .putLong(KEY_CUSTOM_THEME_ACCENT, settings.customThemeAccentArgb)
            .putLong(KEY_CUSTOM_THEME_TICK, settings.customThemeTickArgb)
            .apply()
    }

    private fun loadPanelPosition(
        cornerKey: String,
        xKey: String,
        yKey: String,
        dockKey: String,
        defaultPosition: PanelPosition
    ): PanelPosition {
        val rawCorner = prefs.getString(cornerKey, null)
        val rawDock = prefs.getString(dockKey, null)
        val dockSide = when {
            rawDock == null && rawCorner == null -> defaultPosition.dockedSide
            rawDock == null || rawDock == DOCK_NONE -> null
            else -> runCatching { PanelDockSide.valueOf(rawDock) }.getOrNull()
        }
        if (rawCorner == CORNER_NONE) {
            val xFrac = prefs.getFloat(xKey, defaultPosition.xFraction).coerceIn(0f, 1f)
            val yFrac = prefs.getFloat(yKey, defaultPosition.yFraction).coerceIn(0f, 1f)
            return PanelPosition(
                snappedCorner = null,
                xFraction = xFrac,
                yFraction = yFrac,
                dockedSide = dockSide
            )
        }
        val fallbackCorner = defaultPosition.snappedCorner ?: PanelCorner.BOTTOM_RIGHT
        val corner = enumOrDefault(rawCorner, fallbackCorner)
        return PanelPosition.fromCorner(corner).copy(dockedSide = dockSide)
    }

    private fun savePanelPosition(
        editor: SharedPreferences.Editor,
        pos: PanelPosition,
        cornerKey: String,
        xKey: String,
        yKey: String,
        dockKey: String
    ) {
        editor
            .putString(cornerKey, pos.snappedCorner?.name ?: CORNER_NONE)
            .putFloat(xKey, pos.xFraction.coerceIn(0f, 1f))
            .putFloat(yKey, pos.yFraction.coerceIn(0f, 1f))
            .putString(dockKey, pos.dockedSide?.name ?: DOCK_NONE)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "tapetech_prefs"
        private const val KEY_UNIT_SYSTEM = "unit_system"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_RULER_EDGE = "ruler_edge"
        private const val KEY_ORIGIN_MODE = "origin_mode"
        private const val KEY_CALIBRATION_SOURCE = "calibration_source"
        private const val KEY_SCALE_FACTOR = "calibration_scale_factor"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_SHOW_SECONDARY_UNITS = "show_secondary_units"
        private const val KEY_SHOW_ZOOM_DETAILS = "show_zoom_details"
        private const val KEY_SHOW_SCALE_BADGE = "show_scale_badge"
        private const val KEY_SHOW_ZOOM_CONTROLS = "show_zoom_controls"
        private const val KEY_SHOW_GRID_LINES = "show_grid_lines"
        private const val KEY_SHOW_BUBBLE_LEVEL = "show_bubble_level"
        private const val KEY_HOLD_FOR_DETAILS_ENABLED = "hold_for_details_enabled"
        private const val KEY_DISTANCE_PANEL_CORNER = "distance_panel_corner"
        private const val KEY_DISTANCE_PANEL_X_FRAC = "distance_panel_x_frac"
        private const val KEY_DISTANCE_PANEL_Y_FRAC = "distance_panel_y_frac"
        private const val KEY_DISTANCE_PANEL_DOCK = "distance_panel_dock"
        private const val KEY_ZOOM_PANEL_CORNER = "zoom_panel_corner"
        private const val KEY_ZOOM_PANEL_X_FRAC = "zoom_panel_x_frac"
        private const val KEY_ZOOM_PANEL_Y_FRAC = "zoom_panel_y_frac"
        private const val KEY_ZOOM_PANEL_DOCK = "zoom_panel_dock"
        private const val KEY_MIGRATED_ZOOM_SIDE_BY_SIDE = "migrated_zoom_side_by_side"
        private const val KEY_MIGRATED_ZOOM_DOCK_V2 = "migrated_zoom_dock_v2"
        private const val CORNER_NONE = "NONE"
        private const val DOCK_NONE = "NONE"
        private const val KEY_PHONE_PRESET = "phone_preset"
        private const val KEY_CUSTOM_PHONE_PX_INPUT = "custom_phone_px_input"
        private const val KEY_CUSTOM_PHONE_DIAGONAL_INPUT = "custom_phone_diagonal_input"
        private const val KEY_CUSTOM_PHONE_WIDTH_PX = "custom_phone_width_px"
        private const val KEY_CUSTOM_PHONE_HEIGHT_PX = "custom_phone_height_px"
        private const val KEY_CUSTOM_PHONE_DIAGONAL_INCHES = "custom_phone_diagonal_inches"
        private const val KEY_CUSTOM_THEME_BG = "custom_theme_bg"
        private const val KEY_CUSTOM_THEME_ACCENT = "custom_theme_accent"
        private const val KEY_CUSTOM_THEME_TICK = "custom_theme_tick"
    }
}
