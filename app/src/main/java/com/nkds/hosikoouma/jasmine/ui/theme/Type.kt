package com.nkds.hosikoouma.jasmine.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nkds.hosikoouma.jasmine.R
import com.nkds.hosikoouma.jasmine.core.models.AppFontFamily

// Google Sans
val GoogleSans = FontFamily(
    Font(R.font.gsr, FontWeight.Normal),
    Font(R.font.gsm, FontWeight.Medium),
    Font(R.font.gsb, FontWeight.Bold)
)

// JetBrains Mono Nerd
val JetBrainsMonoNerd = FontFamily(
    Font(R.font.jetbrains_nerd_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_nerd_mono_bold, FontWeight.Bold),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium)
)

// Nunito
val Nunito = FontFamily(
    Font(R.font.nunito_light, FontWeight.Light),
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black)
)

// Unbounded
val Unbounded = FontFamily(
    Font(R.font.unbounded_extra_light, FontWeight.ExtraLight),
    Font(R.font.unbounded_light, FontWeight.Light),
    Font(R.font.unbounded_regular, FontWeight.Normal),
    Font(R.font.unbounded_medium, FontWeight.Medium),
    Font(R.font.unbounded_semi_bold, FontWeight.SemiBold),
    Font(R.font.unbounded_bold, FontWeight.Bold),
    Font(R.font.unbounded_extra_bold, FontWeight.ExtraBold),
    Font(R.font.unbounded_black, FontWeight.Black)
)

fun getTypography(appFont: AppFontFamily): Typography {
    val fontFamily = when(appFont) {
        AppFontFamily.DEFAULT -> FontFamily.Default
        AppFontFamily.GOOGLE_SANS -> GoogleSans
        AppFontFamily.JETBRAINS_MONO -> JetBrainsMonoNerd
        AppFontFamily.NUNITO -> Nunito
        AppFontFamily.UNBOUNDED -> Unbounded
    }
    return getTypography(fontFamily)
}

fun getTypography(fontFamily: FontFamily): Typography {
    return Typography(
        displayLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 57.sp),
        displayMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 45.sp),
        displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 36.sp),
        headlineLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp),
        headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp),
        headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp),
        titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
        titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp)
    )
}

// Default Typography
val Typography = getTypography(FontFamily.Default)
