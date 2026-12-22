package com.kteee.triply.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

// 안드로이드 레거시 폰트 패딩 제거 + line box를 글리프 중앙에 정렬·트림
// → 텍스트 박스 위/아래 슬랙으로 인한 비대칭 정렬 문제 해결
private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)
private val CenteredLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private val baseTypography = Typography()

private fun TextStyle.tight(): TextStyle = copy(
    platformStyle = NoFontPadding,
    lineHeightStyle = CenteredLineHeight,
)

val Typography = Typography(
    displayLarge = baseTypography.displayLarge.tight(),
    displayMedium = baseTypography.displayMedium.tight(),
    displaySmall = baseTypography.displaySmall.tight(),
    headlineLarge = baseTypography.headlineLarge.tight(),
    headlineMedium = baseTypography.headlineMedium.tight(),
    headlineSmall = baseTypography.headlineSmall.tight(),
    titleLarge = baseTypography.titleLarge.tight(),
    titleMedium = baseTypography.titleMedium.tight(),
    titleSmall = baseTypography.titleSmall.tight(),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
        platformStyle = NoFontPadding,
        lineHeightStyle = CenteredLineHeight,
    ),
    bodyMedium = baseTypography.bodyMedium.tight(),
    bodySmall = baseTypography.bodySmall.tight(),
    labelLarge = baseTypography.labelLarge.tight(),
    labelMedium = baseTypography.labelMedium.tight(),
    labelSmall = baseTypography.labelSmall.tight(),
)
