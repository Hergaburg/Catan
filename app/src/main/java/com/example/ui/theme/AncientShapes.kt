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
 * Unified chamfered cut-corner stone slab geometry & minimal matte obsidian surface tokens
 * with crisp hairline bronze borders.
 */
object AncientShapes {
    /** Micro-chamfer for port tags, legend swatches, and compact stat markers. */
    val Micro: Shape = CutCornerShape(3.dp)

    /** Small chamfer for compact HUD controls, zoom buttons, dice rows, and steppers. */
    val Small: Shape = CutCornerShape(5.dp)

    /** Standard chamfer for interactive slabs, option buttons, player cards, and resource tablets. */
    val Button: Shape = CutCornerShape(7.dp)

    /** Architectural chamfer for setup panels, dice log, VP chart, tooltips, and banners. */
    val Panel: Shape = CutCornerShape(10.dp)

    /** Monumental chamfer for modals, dice basin, award plaques, and hero crest tablet. */
    val Modal: Shape = CutCornerShape(12.dp)
}

// Minimal matte obsidian planes & crisp hairline copper border palette
val ObsidianMatteDeep = Color(0xFF0C0A09)      // Recessed obsidian channel
val ObsidianMattePanel = Color(0xFF14100E)     // Primary matte obsidian slab
val ObsidianMatteRaised = Color(0xFF1D1613)    // Interactive raised stone control
val ObsidianMatteSelected = Color(0xFF2B1A13)  // Warm copper-tinted active stone slab

val BronzeHairlineDim = Color(0xFF452C21)      // Subtle dark-copper separator
val BronzeHairline = Color(0xFF8C4E32)         // Standard 1dp hairline forged copper trim
val BronzeHairlineBright = Color(0xFFCC7147)   // Illuminated active copper border
val BronzeGoldTrim = Color(0xFFE3946E)         // Highlighted gleaming copper edge

/**
 * Applies a matte obsidian chamfered stone slab surface with a crisp hairline bronze border.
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
