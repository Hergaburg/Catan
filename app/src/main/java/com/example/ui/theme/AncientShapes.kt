package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Architectural chamfered obsidian & antique-bronze tabletop shapes paired with
 * pitch-obsidian surfaces, warm bronze rules, and candlelit amber accent rims.
 */
object AncientShapes {
    /** Sharp micro chamfer for port tags, legend swatches, and compact stat markers. */
    val Micro: Shape = CutCornerShape(3.dp)

    /** Beveled stone chamfer for compact HUD controls, zoom buttons, dice rows, and steppers. */
    val Small: Shape = CutCornerShape(5.dp)

    /** Forged metal chamfer for interactive slabs, option buttons, player cards, and resource tablets. */
    val Button: Shape = CutCornerShape(7.dp)

    /** Tavern slate chamfer for setup panels, dice log, VP chart, tooltips, and banners. */
    val Panel: Shape = CutCornerShape(9.dp)

    /** Heavy obsidian slab chamfer for modals, dice basin, award plaques, and hero crest banner. */
    val Modal: Shape = CutCornerShape(12.dp)
}

// Candlelit Tavern Obsidian & Antique Bronze Surface Scale
val ObsidianMatteDeep = Color(0xFF0C0A10)      // Recessed pitch-obsidian slab & modal header
val ObsidianMattePanel = Color(0xFF141118)     // Primary smoked charcoal-obsidian folio
val ObsidianMatteRaised = Color(0xFF1E1924)    // Raised dark obsidian interactive control
val ObsidianMatteSelected = Color(0xFF281F18)  // Warm smoked-walnut selected obsidian slab

val BronzeHairlineDim = Color(0xFF332B24)      // Subtle smoked-bronze divider line
val BronzeHairline = Color(0xFF54473A)         // Standard 1dp antique bronze rule
val BronzeHairlineBright = Color(0xFFB58640)   // Candlelit antique bronze rim for modals & focal frames
val BronzeGoldTrim = Color(0xFFD49D4A)         // Candlelit antique gold trim & glyph accent

/**
 * Applies a chamfered obsidian stone surface with an antique bronze hairline border.
 */
fun Modifier.obsidianSlab(
    shape: Shape = AncientShapes.Button,
    backgroundColor: Color = ObsidianMatteRaised,
    borderColor: Color = BronzeHairline,
    borderWidth: Dp = 1.dp
): Modifier = this
    .clip(shape)
    .background(backgroundColor)
    .border(width = borderWidth, color = borderColor, shape = shape)
