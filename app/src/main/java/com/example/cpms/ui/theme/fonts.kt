package com.example.cpms.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.cpms.R

// === PRIMARY FONT SYSTEM (Modern & Professional) ===

// Inter - Main UI font (body text, buttons, forms)
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),      // 400
    Font(R.font.inter_medium, FontWeight.Medium),       // 500
    Font(R.font.inter_semibold, FontWeight.SemiBold),   // 600
    Font(R.font.inter_bold, FontWeight.Bold)            // 700
)

// Outfit - Display font (headings, titles)
val Outfit = FontFamily(
    Font(R.font.outfit_medium, FontWeight.Medium),      // 500
    Font(R.font.outfit_semibold, FontWeight.SemiBold),  // 600
    Font(R.font.outfit_bold, FontWeight.Bold)           // 700
)

// JetBrains Mono - Monospace (optional, for numbers/dates/IDs)
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrainsmono_regular, FontWeight.Normal),  // 400
    Font(R.font.jetbrainsmono_medium, FontWeight.Medium)    // 500
)

// === LEGACY FONTS (Keep for backward compatibility if needed) ===
// You can remove these if you're not using them anymore

val ProtestRiot = FontFamily(
    Font(R.font.protestriot, FontWeight.Normal),
)

val Philosopher = FontFamily(
    Font(R.font.philospherregular, FontWeight.Normal),
    Font(R.font.philospherbold, FontWeight.Bold),
    Font(R.font.philospheritalic, FontWeight.Light)
)

val Roboto = FontFamily(
    Font(R.font.robotobold, FontWeight.Bold)
)

val BebasNeue = FontFamily(
    Font(R.font.bebasneue, FontWeight.Normal)
)

val Tapestry = FontFamily(
    Font(R.font.tapestry, FontWeight.Normal)
)

val Titanone = FontFamily(
    Font(R.font.titanone, FontWeight.Normal)
)