package com.photopdf.converter.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import com.photopdf.converter.R

/**
 * Instrument Sans, the typeface of the icon's "PDF" and of the Pixelentdecker website. It is a variable font;
 * each weight below is an instance of the same file.
 */
private val InstrumentSans = FontFamily(
    instrumentSans(FontWeight.Normal),
    instrumentSans(FontWeight.Medium),
    instrumentSans(FontWeight.SemiBold),
    instrumentSans(FontWeight.Bold),
)

/** The variable font at [weight]: the weight axis has to be set explicitly, the file defaults to regular. */
private fun instrumentSans(weight: FontWeight) = Font(
    resId = R.font.instrument_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Material = Typography()

/** Material's type scale in Instrument Sans. Titles are a little bolder, as in the icon. */
internal val AppTypography = Typography(
    displayLarge = Material.displayLarge.inBrandFont(),
    displayMedium = Material.displayMedium.inBrandFont(),
    displaySmall = Material.displaySmall.inBrandFont(),
    headlineLarge = Material.headlineLarge.inBrandFont(FontWeight.SemiBold).asHeading(),
    headlineMedium = Material.headlineMedium.inBrandFont(FontWeight.SemiBold).asHeading(),
    headlineSmall = Material.headlineSmall.inBrandFont(FontWeight.SemiBold).asHeading(),
    titleLarge = Material.titleLarge.inBrandFont(FontWeight.SemiBold),
    titleMedium = Material.titleMedium.inBrandFont(FontWeight.SemiBold),
    titleSmall = Material.titleSmall.inBrandFont(),
    bodyLarge = Material.bodyLarge.inBrandFont(),
    bodyMedium = Material.bodyMedium.inBrandFont(),
    bodySmall = Material.bodySmall.inBrandFont(),
    labelLarge = Material.labelLarge.inBrandFont(),
    labelMedium = Material.labelMedium.inBrandFont(),
    labelSmall = Material.labelSmall.inBrandFont(),
)

private fun TextStyle.inBrandFont(weight: FontWeight? = fontWeight) =
    copy(fontFamily = InstrumentSans, fontWeight = weight)

/** Lines of a heading are balanced, so no word is left alone on the last line. */
private fun TextStyle.asHeading() = copy(lineBreak = LineBreak.Heading)
