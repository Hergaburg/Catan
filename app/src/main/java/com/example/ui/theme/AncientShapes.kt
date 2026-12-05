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
 * Architectural chamfered obsidian & wrought-iron gothic tabletop shapes paired with
 * pitch-obsidian surfaces, tarnished iron rules, and blood-crimson accent rims.
 */
object AncientShapes {
    /** Sharp micro chamfer for port tags, legend swatches, and compact stat markers. */
    val Micro: Shape = CutCornerShape(3.dp)

    /** Beveled stone chamfer for compact HUD controls, zoom buttons, dice rows, and steppers. */
    val Small: Shape = CutCornerShape(5.dp)

    /** Forged iron chamfer for interactive slabs, option buttons, player cards, and resource tablets. */
    val Button: Shape = CutCornerShape(7.dp)

    /** Cathedral stone chamfer for setup panels, dice log, VP chart, tooltips, and banners. */
    val Panel: Shape = CutCornerShape(9.dp)

    /** Heavy obsidian slab chamfer for modals, dice basin, award plaques, and hero crest banner. */
    val Modal: Shape = CutCornerShape(12.dp)
}

// Gothic Obsidian Stone & Forged Iron Surface Scale
val ObsidianMatteDeep = Color(0xFF0C0A10)      // Recessed pitch-obsidian slab & modal header
val ObsidianMattePanel = Color(0xFF141118)     // Primary smoked charcoal-obsidian folio
val ObsidianMatteRaised = Color(0xFF1E1924)    // Raised wrought-iron interactive control
val ObsidianMatteSelected = Color(0xFF30141D)  // Deep blood-crimson selected obsidian slab

val BronzeHairlineDim = Color(0xFF2D2736)      // Subtle cold-iron divider line
val BronzeHairline = Color(0xFF4B4055)         // Standard 1dp tarnished iron rule
val BronzeHairlineBright = Color(0xFFA82B3A)   // Blood-crimson rim for modals & active focal frames
val BronzeGoldTrim = Color(0xFFD49D4A)         // Candlelit antique gold trim & glyph accent

/**
 * Applies a chamfered obsidian stone surface with a tarnished iron or crimson hairline border.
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
