package io.github.aadhithianm.taskbuddy.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private val DisplayLargeSize = 32.sp
private val DisplayLargeLineHeight = 40.sp
private val DisplayLargeSpacing = (-0.25).sp
private val DisplayMediumSize = 28.sp
private val DisplayMediumLineHeight = 36.sp
private val DisplaySmallSize = 24.sp
private val DisplaySmallLineHeight = 32.sp
private val HeadlineLargeSize = 22.sp
private val HeadlineLargeLineHeight = 28.sp
private val HeadlineMediumSize = 20.sp
private val HeadlineMediumLineHeight = 26.sp
private val HeadlineSmallSize = 18.sp
private val HeadlineSmallLineHeight = 24.sp
private val TitleLargeSize = 18.sp
private val TitleLargeLineHeight = 24.sp
private val TitleMediumSize = 16.sp
private val TitleMediumLineHeight = 22.sp
private val TitleSmallSize = 14.sp
private val TitleSmallLineHeight = 20.sp
private val BodyLargeSize = 16.sp
private val BodyLargeLineHeight = 24.sp
private val BodyMediumSize = 14.sp
private val BodyMediumLineHeight = 20.sp
private val BodySmallSize = 12.sp
private val BodySmallLineHeight = 16.sp
private val LabelLargeSize = 14.sp
private val LabelLargeLineHeight = 20.sp
private val LabelMediumSize = 12.sp
private val LabelMediumLineHeight = 16.sp
private val LabelSmallSize = 11.sp
private val LabelSmallLineHeight = 14.sp

private val TightTracking = 0.1.sp
private val BodyLargeTracking = 0.15.sp
private val BodyMediumTracking = 0.2.sp
private val BodySmallTracking = 0.25.sp
private val LabelTracking = 0.3.sp

fun taskBuddyTypography(fontFamily: FontFamily = FontFamily.SansSerif): Typography = Typography(
    displayLarge = style(fontFamily, FontWeight.Bold, DisplayLargeSize, DisplayLargeLineHeight, DisplayLargeSpacing),
    displayMedium = style(fontFamily, FontWeight.Bold, DisplayMediumSize, DisplayMediumLineHeight),
    displaySmall = style(fontFamily, FontWeight.SemiBold, DisplaySmallSize, DisplaySmallLineHeight),
    headlineLarge = style(fontFamily, FontWeight.SemiBold, HeadlineLargeSize, HeadlineLargeLineHeight),
    headlineMedium = style(fontFamily, FontWeight.SemiBold, HeadlineMediumSize, HeadlineMediumLineHeight),
    headlineSmall = style(fontFamily, FontWeight.SemiBold, HeadlineSmallSize, HeadlineSmallLineHeight),
    titleLarge = style(fontFamily, FontWeight.SemiBold, TitleLargeSize, TitleLargeLineHeight),
    titleMedium = style(fontFamily, FontWeight.Medium, TitleMediumSize, TitleMediumLineHeight, TightTracking),
    titleSmall = style(fontFamily, FontWeight.Medium, TitleSmallSize, TitleSmallLineHeight, TightTracking),
    bodyLarge = style(fontFamily, FontWeight.Normal, BodyLargeSize, BodyLargeLineHeight, BodyLargeTracking),
    bodyMedium = style(fontFamily, FontWeight.Normal, BodyMediumSize, BodyMediumLineHeight, BodyMediumTracking),
    bodySmall = style(fontFamily, FontWeight.Normal, BodySmallSize, BodySmallLineHeight, BodySmallTracking),
    labelLarge = style(fontFamily, FontWeight.SemiBold, LabelLargeSize, LabelLargeLineHeight, TightTracking),
    labelMedium = style(fontFamily, FontWeight.Medium, LabelMediumSize, LabelMediumLineHeight, LabelTracking),
    labelSmall = style(fontFamily, FontWeight.Medium, LabelSmallSize, LabelSmallLineHeight, LabelTracking),
)

private fun style(
    fontFamily: FontFamily,
    weight: FontWeight,
    size: TextUnit,
    lineHeight: TextUnit,
    letterSpacing: TextUnit = TextUnit.Unspecified,
): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = letterSpacing,
)
