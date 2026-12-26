package com.iamlay.folio.core.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.iamlay.folio.core.localization.L10n

enum class AppAppearance(val rawValue: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    val displayName: String
        get() = when (this) {
            SYSTEM -> L10n.tr("跟随系统")
            DARK -> L10n.tr("黑橡暗夜")
            LIGHT -> L10n.tr("缟白手账")
        }

    companion object {
        fun fromRaw(raw: String?): AppAppearance =
            entries.firstOrNull { it.rawValue == raw } ?: SYSTEM
    }
}

object FolioAppearanceManager {
    private const val PREF_NAME = "folio_preferences"
    private const val STORAGE_KEY = "folio.appAppearance.v1"

    private var prefs: SharedPreferences? = null

    var selectedAppearance by mutableStateOf(AppAppearance.SYSTEM)
        private set

    fun init(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs = sp
        selectedAppearance = AppAppearance.fromRaw(sp.getString(STORAGE_KEY, AppAppearance.SYSTEM.rawValue))
    }

    fun updateAppearance(appearance: AppAppearance) {
        selectedAppearance = appearance
        prefs?.edit()?.putString(STORAGE_KEY, appearance.rawValue)?.apply()
    }

    fun isDarkTheme(systemIsDark: Boolean): Boolean = when (selectedAppearance) {
        AppAppearance.SYSTEM -> systemIsDark
        AppAppearance.DARK -> true
        AppAppearance.LIGHT -> false
    }
}

/**
 * Unified neutral semantic palette for Foliot's dual appearances:
 * - Dark: Ebony Dark (黑橡暗夜 · #202F39 family)
 * - Light: Warm Silk Stationery (缟白手账 · #FCFBF7 / #F2ECDE + #202F39 ink)
 */
@Immutable
data class FolioThemePalette(
    val isLight: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val sheetBackground: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val border: Color,
    val dashedBorder: Color,
    val primaryButtonBg: Color,
    val primaryButtonFg: Color,
    val selectedPillBg: Color,
    val selectedPillFg: Color,
    val pocketShellTop: Color,
    val pocketShellBottom: Color,
    val pocketLipTop: Color,
    val pocketLipBottom: Color,
    val pocketBorder: Color,
    val pocketLipHairline: Color,
    val pocketShadow: Color,
    val overlayScrim: Color,
    val chromePillFill: Color,
    val chromePillBorder: Color,
    val accentBlue: Color,
    val accentMint: Color,
    val accentGold: Color,
    val accentCrimson: Color,
    val accentDestructive: Color
) {
    companion object {
        fun resolve(isDark: Boolean): FolioThemePalette = if (isDark) EbonyDark else SilkLight

        val EbonyDark = FolioThemePalette(
            isLight = false,
            canvasTop = Color(0.063f, 0.082f, 0.110f),
            canvasBottom = Color(0.035f, 0.047f, 0.067f),
            sheetBackground = Color(0.055f, 0.071f, 0.094f),
            primaryText = Color(0.957f, 0.969f, 0.976f),
            secondaryText = Color(0.863f, 0.910f, 0.933f, 0.62f),
            tertiaryText = Color(0.863f, 0.910f, 0.933f, 0.42f),
            surface = Color(0.855f, 0.914f, 0.824f, 0.06f),
            surfaceStrong = Color(0.855f, 0.914f, 0.824f, 0.11f),
            border = Color(0.855f, 0.914f, 0.824f, 0.13f),
            dashedBorder = Color(0.855f, 0.914f, 0.824f, 0.18f),
            primaryButtonBg = Color(0.957f, 0.969f, 0.976f),
            primaryButtonFg = Color(0.063f, 0.082f, 0.110f),
            selectedPillBg = Color(0.957f, 0.969f, 0.976f),
            selectedPillFg = Color(0.063f, 0.082f, 0.110f),
            pocketShellTop = Color(0.855f, 0.914f, 0.824f, 0.065f),
            pocketShellBottom = Color(0.855f, 0.914f, 0.824f, 0.025f),
            pocketLipTop = Color(0.125f, 0.184f, 0.224f, 0.96f),
            pocketLipBottom = Color(0.086f, 0.129f, 0.161f, 0.98f),
            pocketBorder = Color(0.855f, 0.914f, 0.824f, 0.15f),
            pocketLipHairline = Color(0.855f, 0.914f, 0.824f, 0.20f),
            pocketShadow = Color(0f, 0f, 0f, 0.32f),
            overlayScrim = Color(0f, 0f, 0f, 0.46f),
            chromePillFill = Color(0.125f, 0.184f, 0.224f, 0.72f),
            chromePillBorder = Color(0.855f, 0.914f, 0.824f, 0.22f),
            accentBlue = Color(0.48f, 0.78f, 1.0f),
            accentMint = Color(0.48f, 0.88f, 0.72f),
            accentGold = Color(0.96f, 0.78f, 0.45f),
            accentCrimson = Color(0.94f, 0.48f, 0.48f),
            accentDestructive = Color(1.0f, 0.42f, 0.40f)
        )

        val SilkLight = FolioThemePalette(
            isLight = true,
            canvasTop = Color(0.988f, 0.984f, 0.969f),
            canvasBottom = Color(0.965f, 0.945f, 0.910f),
            sheetBackground = Color(0.976f, 0.965f, 0.941f),
            primaryText = Color(0.125f, 0.184f, 0.224f),
            secondaryText = Color(0.125f, 0.184f, 0.224f, 0.60f),
            tertiaryText = Color(0.125f, 0.184f, 0.224f, 0.42f),
            surface = Color(0.125f, 0.184f, 0.224f, 0.05f),
            surfaceStrong = Color(0.125f, 0.184f, 0.224f, 0.095f),
            border = Color(0.125f, 0.184f, 0.224f, 0.10f),
            dashedBorder = Color(0.125f, 0.184f, 0.224f, 0.20f),
            primaryButtonBg = Color(0.125f, 0.184f, 0.224f),
            primaryButtonFg = Color(0.988f, 0.984f, 0.969f),
            selectedPillBg = Color(0.125f, 0.184f, 0.224f),
            selectedPillFg = Color(0.988f, 0.984f, 0.969f),
            pocketShellTop = Color(0.937f, 0.914f, 0.863f),
            pocketShellBottom = Color(0.914f, 0.882f, 0.824f),
            pocketLipTop = Color(0.980f, 0.969f, 0.937f),
            pocketLipBottom = Color(0.949f, 0.925f, 0.871f),
            pocketBorder = Color(0.125f, 0.184f, 0.224f, 0.11f),
            pocketLipHairline = Color(1f, 1f, 1f, 0.88f),
            pocketShadow = Color(0.125f, 0.184f, 0.224f, 0.09f),
            overlayScrim = Color(0.125f, 0.184f, 0.224f, 0.20f),
            chromePillFill = Color(0.988f, 0.984f, 0.969f, 0.88f),
            chromePillBorder = Color(0.125f, 0.184f, 0.224f, 0.14f),
            accentBlue = Color(0.004f, 0.337f, 0.592f),
            accentMint = Color(0.173f, 0.490f, 0.396f),
            accentGold = Color(0.690f, 0.357f, 0.141f),
            accentCrimson = Color(0.720f, 0.220f, 0.240f),
            accentDestructive = Color(0.82f, 0.23f, 0.22f)
        )
    }
}

val LocalFolioPalette = compositionLocalOf { FolioThemePalette.EbonyDark }

@Composable
fun folioPalette(): FolioThemePalette = LocalFolioPalette.current
