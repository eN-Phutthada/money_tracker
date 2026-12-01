package com.phutthada.moneytracker.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.phutthada.moneytracker.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val spaceGroteskGoogleFont = GoogleFont("Space Grotesk")
private val promptGoogleFont = GoogleFont("Prompt")
private val shareTechMonoGoogleFont = GoogleFont("Share Tech Mono")

val SpaceGroteskFontFamily = FontFamily(
    Font(googleFont = spaceGroteskGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = spaceGroteskGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = spaceGroteskGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = spaceGroteskGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

/**
 * Thai modern banking loopless sans-serif (Prompt by Cadson Demak).
 */
val PromptFontFamily = FontFamily(
    Font(googleFont = promptGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = promptGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = promptGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = promptGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

/**
 * Technical monospace font for balances, metrics, dates, and segmented readouts.
 */
val ShareTechMonoFontFamily = FontFamily(
    Font(googleFont = shareTechMonoGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = shareTechMonoGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

object NothingTypographyHelper {
    private val thaiRegex = Regex("[\\u0E00-\\u0E7F]")

    fun hasThai(text: String): Boolean = thaiRegex.containsMatchIn(text)

    /**
     * Prevents Thai tone marks / above-below vowels from overlapping or clipping.
     */
    fun safeLetterSpacing(text: String, desiredSpacing: TextUnit): TextUnit {
        if (text.isEmpty()) return desiredSpacing
        return if (hasThai(text)) 0.15.sp else desiredSpacing
    }

    fun adaptiveBodyFamily(text: String): FontFamily =
        if (hasThai(text)) PromptFontFamily else SpaceGroteskFontFamily

    fun monoStyle(
        fontSize: TextUnit = 13.sp,
        fontWeight: FontWeight = FontWeight.Bold,
        letterSpacing: TextUnit = 0.sp,
    ): TextStyle = TextStyle(
        fontFamily = ShareTechMonoFontFamily,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
    )

    fun groteskStyle(
        text: String = "",
        fontSize: TextUnit = 13.sp,
        fontWeight: FontWeight = FontWeight.SemiBold,
        letterSpacing: TextUnit = 0.2.sp,
    ): TextStyle = TextStyle(
        fontFamily = adaptiveBodyFamily(text),
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = safeLetterSpacing(text, letterSpacing),
    )
}

val NothingTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.0).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.5.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.2.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.2.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 1.2.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)
