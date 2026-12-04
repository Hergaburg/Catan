package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AncientGlyph
import com.example.ui.theme.Amber300
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a crisp, single-weight etched bronze vector glyph on a 24x24 architectural grid.
 * Designed specifically for minimal matte obsidian & burnished bronze UI with zero system emojis.
 */
@Composable
fun AncientGlyphIcon(
    glyph: AncientGlyph,
    modifier: Modifier = Modifier,
    tint: Color = Amber300,
    size: Dp = 15.dp,
    strokeWidth: Dp = 1.45.dp,
    contentDescription: String? = null
) {
    val semanticsModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier.size(size)) {
        val u = this.size.minDimension / 24f
        val sw = strokeWidth.toPx().coerceAtLeast(1.1f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Square, join = StrokeJoin.Miter)
        val fineStroke = Stroke(width = sw * 0.8f, cap = StrokeCap.Square, join = StrokeJoin.Miter)

        when (glyph) {
            AncientGlyph.ALMANAC -> drawAlmanac(u, tint, stroke, fineStroke)
            AncientGlyph.DICE -> drawDice(u, tint, stroke)
            AncientGlyph.TEMPLE -> drawTemple(u, tint, stroke)
            AncientGlyph.HEX_GRID -> drawHexGrid(u, tint, stroke, fineStroke)
            AncientGlyph.TOKEN_NUMBER -> drawTokenNumber(u, tint, stroke)
            AncientGlyph.HARBOR_PORT -> drawHarborPort(u, tint, stroke, fineStroke)
            AncientGlyph.BALANCE_SCALES -> drawBalanceScales(u, tint, stroke, fineStroke)
            AncientGlyph.SOUND_ON -> drawSound(u, tint, stroke, muted = false)
            AncientGlyph.SOUND_OFF -> drawSound(u, tint, stroke, muted = true)
            AncientGlyph.TROPHY -> drawTrophy(u, tint, stroke)
            AncientGlyph.SCROLL -> drawScroll(u, tint, stroke, fineStroke)
            AncientGlyph.MENU -> drawMenu(u, tint, stroke)
            AncientGlyph.CARDS -> drawCards(u, tint, stroke, fineStroke)
            AncientGlyph.ROAD -> drawRoad(u, tint, stroke, fineStroke)
            AncientGlyph.SETTLEMENT -> drawSettlement(u, tint, stroke)
            AncientGlyph.CITY -> drawCity(u, tint, stroke, fineStroke)
            AncientGlyph.SWORD -> drawSword(u, tint, stroke)
            AncientGlyph.ROBBER -> drawRobber(u, tint, stroke)
            AncientGlyph.FLAME -> drawFlame(u, tint, stroke)
            AncientGlyph.END_TURN -> drawEndTurn(u, tint, stroke)
            AncientGlyph.UNDO -> drawUndo(u, tint, stroke)
            AncientGlyph.BANK_TRADE -> drawBankTrade(u, tint, stroke, fineStroke)
            AncientGlyph.PLAYER_TRADE -> drawPlayerTrade(u, tint, stroke)
            AncientGlyph.WHEAT_PLENTY -> drawWheatPlenty(u, tint, stroke, fineStroke)
            AncientGlyph.CROWN -> drawCrown(u, tint, stroke)
            AncientGlyph.RESTART -> drawRestart(u, tint, stroke)
            AncientGlyph.ISLAND -> drawIsland(u, tint, stroke, fineStroke)
            AncientGlyph.CLOSE -> drawClose(u, tint, stroke)
            AncientGlyph.PLUS -> drawPlus(u, tint, stroke)
            AncientGlyph.MINUS -> drawMinus(u, tint, stroke)
            AncientGlyph.CHEVRON_UP -> drawChevron(u, tint, stroke, up = true)
            AncientGlyph.CHEVRON_DOWN -> drawChevron(u, tint, stroke, up = false)
            AncientGlyph.SHIP -> drawShip(u, tint, stroke, fineStroke)
            AncientGlyph.PIRATE -> drawPirate(u, tint, stroke, fineStroke)
            AncientGlyph.GOLD_COIN -> drawGoldCoin(u, tint, stroke, fineStroke)
            AncientGlyph.SHIELD -> drawShield(u, tint, stroke, fineStroke)
            AncientGlyph.HELMET -> drawHelmet(u, tint, stroke, fineStroke)
            AncientGlyph.BARBARIAN -> drawBarbarian(u, tint, stroke, fineStroke)
            AncientGlyph.CITY_WALL -> drawCityWall(u, tint, stroke, fineStroke)
            AncientGlyph.CLOTH -> drawCloth(u, tint, stroke, fineStroke)
            AncientGlyph.PAPER -> drawPaper(u, tint, stroke, fineStroke)
            AncientGlyph.METROPOLIS -> drawMetropolis(u, tint, stroke, fineStroke)
            AncientGlyph.COMPASS -> drawCompass(u, tint, stroke, fineStroke)
            AncientGlyph.SCIENCE_GEAR -> drawScienceGear(u, tint, stroke, fineStroke)
            AncientGlyph.POLITICS_PILLAR -> drawPoliticsPillar(u, tint, stroke, fineStroke)
            AncientGlyph.TRADE_SHIP -> drawTradeShip(u, tint, stroke, fineStroke)
            AncientGlyph.FISH -> drawFish(u, tint, stroke, fineStroke)
            AncientGlyph.OLD_BOOT -> drawOldBoot(u, tint, stroke, fineStroke)
            AncientGlyph.EVENT_CARD -> drawEventCard(u, tint, stroke, fineStroke)
            AncientGlyph.EARTHQUAKE -> drawEarthquake(u, tint, stroke, fineStroke)
            AncientGlyph.WRENCH -> drawWrench(u, tint, stroke, fineStroke)
        }
    }
}

@Composable
fun GlyphRow(
    glyph: AncientGlyph,
    tint: Color = Amber300,
    iconSize: Dp = 14.dp,
    spacing: Dp = 5.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        AncientGlyphIcon(glyph = glyph, tint = tint, size = iconSize)
        content()
    }
}

private fun DrawScope.drawAlmanac(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Open carved codex
    val leftPage = Path().apply {
        moveTo(12f * u, 6f * u)
        lineTo(3.5f * u, 4.5f * u)
        lineTo(3.5f * u, 18.5f * u)
        lineTo(12f * u, 20f * u)
        close()
    }
    val rightPage = Path().apply {
        moveTo(12f * u, 6f * u)
        lineTo(20.5f * u, 4.5f * u)
        lineTo(20.5f * u, 18.5f * u)
        lineTo(12f * u, 20f * u)
        close()
    }
    drawPath(leftPage, tint, style = stroke)
    drawPath(rightPage, tint, style = stroke)
    // Inscribed lines
    drawLine(tint, Offset(6f * u, 9.5f * u), Offset(9.5f * u, 10f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(6f * u, 13.5f * u), Offset(9.5f * u, 14f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(14.5f * u, 10f * u), Offset(18f * u, 9.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(14.5f * u, 14f * u), Offset(18f * u, 13.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawDice(u: Float, tint: Color, stroke: Stroke) {
    // Chamfered carved stone die with 5 incised pips
    val p = Path().apply {
        moveTo(6.5f * u, 3.5f * u)
        lineTo(17.5f * u, 3.5f * u)
        lineTo(20.5f * u, 6.5f * u)
        lineTo(20.5f * u, 17.5f * u)
        lineTo(17.5f * u, 20.5f * u)
        lineTo(6.5f * u, 20.5f * u)
        lineTo(3.5f * u, 17.5f * u)
        lineTo(3.5f * u, 6.5f * u)
        close()
    }
    drawPath(p, tint, style = stroke)
    val r = 1.25f * u
    listOf(
        8f to 8f,
        16f to 8f,
        12f to 12f,
        8f to 16f,
        16f to 16f
    ).forEach { (px, py) ->
        drawCircle(tint, radius = r, center = Offset(px * u, py * u))
    }
}

private fun DrawScope.drawTemple(u: Float, tint: Color, stroke: Stroke) {
    // Pediment roof
    val roof = Path().apply {
        moveTo(3f * u, 9f * u)
        lineTo(12f * u, 3.5f * u)
        lineTo(21f * u, 9f * u)
        close()
    }
    drawPath(roof, tint, style = stroke)
    // 3 Doric columns
    drawLine(tint, Offset(6.5f * u, 9.5f * u), Offset(6.5f * u, 18.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(12f * u, 9.5f * u), Offset(12f * u, 18.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(17.5f * u, 9.5f * u), Offset(17.5f * u, 18.5f * u), strokeWidth = stroke.width)
    // Base stylobate
    drawLine(tint, Offset(3f * u, 19.5f * u), Offset(21f * u, 19.5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawHexGrid(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Pointy-top hexagon with inner carved facet
    fun hexPath(r: Float): Path = Path().apply {
        for (i in 0 until 6) {
            val a = (-90.0 + i * 60.0) * PI / 180.0
            val x = 12f * u + (r * cos(a)).toFloat()
            val y = 12f * u + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(hexPath(9f * u), tint, style = stroke)
    drawPath(hexPath(4.2f * u), tint, style = fine)
}

private fun DrawScope.drawTokenNumber(u: Float, tint: Color, stroke: Stroke) {
    // Inscribed octagonal stone token with center Roman-style diamond + pips
    val oct = Path().apply {
        moveTo(8.5f * u, 3.5f * u)
        lineTo(15.5f * u, 3.5f * u)
        lineTo(20.5f * u, 8.5f * u)
        lineTo(20.5f * u, 15.5f * u)
        lineTo(15.5f * u, 20.5f * u)
        lineTo(8.5f * u, 20.5f * u)
        lineTo(3.5f * u, 15.5f * u)
        lineTo(3.5f * u, 8.5f * u)
        close()
    }
    drawPath(oct, tint, style = stroke)
    // Roman numeral VI / token bars
    drawLine(tint, Offset(9.5f * u, 8.5f * u), Offset(9.5f * u, 14f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(14.5f * u, 8.5f * u), Offset(14.5f * u, 14f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(8f * u, 8.5f * u), Offset(16f * u, 8.5f * u), strokeWidth = stroke.width * 0.8f)
    // Probability pips
    drawCircle(tint, radius = 1.05f * u, center = Offset(9f * u, 17f * u))
    drawCircle(tint, radius = 1.05f * u, center = Offset(12f * u, 17f * u))
    drawCircle(tint, radius = 1.05f * u, center = Offset(15f * u, 17f * u))
}

private fun DrawScope.drawHarborPort(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Ancient trade outpost twin stone columns over harbor water chevron
    drawLine(tint, Offset(5f * u, 5.5f * u), Offset(19f * u, 5.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(7.5f * u, 6f * u), Offset(7.5f * u, 14.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(16.5f * u, 6f * u), Offset(16.5f * u, 14.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(4.5f * u, 14.5f * u), Offset(19.5f * u, 14.5f * u), strokeWidth = stroke.width)
    // Geometric wave/quay line beneath
    val wave = Path().apply {
        moveTo(3.5f * u, 19f * u)
        lineTo(7.5f * u, 17.2f * u)
        lineTo(12f * u, 19.2f * u)
        lineTo(16.5f * u, 17.2f * u)
        lineTo(20.5f * u, 19f * u)
    }
    drawPath(wave, tint, style = fine)
}

private fun DrawScope.drawBalanceScales(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Center bronze post & base
    drawLine(tint, Offset(12f * u, 4.5f * u), Offset(12f * u, 19.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(7.5f * u, 19.5f * u), Offset(16.5f * u, 19.5f * u), strokeWidth = stroke.width)
    // Cross beam
    drawLine(tint, Offset(4.5f * u, 7.5f * u), Offset(19.5f * u, 7.5f * u), strokeWidth = stroke.width)
    // Left pan
    val leftPan = Path().apply {
        moveTo(5.5f * u, 7.5f * u)
        lineTo(3.2f * u, 13.5f * u)
        lineTo(7.8f * u, 13.5f * u)
        close()
    }
    // Right pan
    val rightPan = Path().apply {
        moveTo(18.5f * u, 7.5f * u)
        lineTo(16.2f * u, 13.5f * u)
        lineTo(20.8f * u, 13.5f * u)
        close()
    }
    drawPath(leftPan, tint, style = fine)
    drawPath(rightPan, tint, style = fine)
}

private fun DrawScope.drawSound(u: Float, tint: Color, stroke: Stroke, muted: Boolean) {
    val horn = Path().apply {
        moveTo(4f * u, 9.5f * u)
        lineTo(8.5f * u, 9.5f * u)
        lineTo(13.5f * u, 5.5f * u)
        lineTo(13.5f * u, 18.5f * u)
        lineTo(8.5f * u, 14.5f * u)
        lineTo(4f * u, 14.5f * u)
        close()
    }
    drawPath(horn, tint, style = stroke)
    if (muted) {
        drawLine(tint, Offset(16.5f * u, 9f * u), Offset(21f * u, 15f * u), strokeWidth = stroke.width)
        drawLine(tint, Offset(21f * u, 9f * u), Offset(16.5f * u, 15f * u), strokeWidth = stroke.width)
    } else {
        val w1 = Path().apply {
            moveTo(16.5f * u, 9f * u)
            lineTo(18f * u, 12f * u)
            lineTo(16.5f * u, 15f * u)
        }
        val w2 = Path().apply {
            moveTo(19f * u, 6.8f * u)
            lineTo(21.2f * u, 12f * u)
            lineTo(19f * u, 17.2f * u)
        }
        drawPath(w1, tint, style = stroke)
        drawPath(w2, tint, style = stroke)
    }
}

private fun DrawScope.drawTrophy(u: Float, tint: Color, stroke: Stroke) {
    // Ceremonial bronze chalice
    val cup = Path().apply {
        moveTo(6.5f * u, 4.5f * u)
        lineTo(17.5f * u, 4.5f * u)
        lineTo(16f * u, 12.5f * u)
        lineTo(12f * u, 15f * u)
        lineTo(8f * u, 12.5f * u)
        close()
    }
    drawPath(cup, tint, style = stroke)
    // Handles
    val lh = Path().apply {
        moveTo(6.5f * u, 6.5f * u)
        lineTo(3.8f * u, 6.5f * u)
        lineTo(4.6f * u, 10.5f * u)
        lineTo(7.4f * u, 10.5f * u)
    }
    val rh = Path().apply {
        moveTo(17.5f * u, 6.5f * u)
        lineTo(20.2f * u, 6.5f * u)
        lineTo(19.4f * u, 10.5f * u)
        lineTo(16.6f * u, 10.5f * u)
    }
    drawPath(lh, tint, style = stroke)
    drawPath(rh, tint, style = stroke)
    // Stem & plinth
    drawLine(tint, Offset(12f * u, 15f * u), Offset(12f * u, 19.2f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(7.5f * u, 19.5f * u), Offset(16.5f * u, 19.5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawScroll(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Ancient unrolled parchment scroll with end dowels
    drawRect(
        color = tint,
        topLeft = Offset(5.5f * u, 6.5f * u),
        size = Size(13f * u, 11f * u),
        style = stroke
    )
    drawLine(tint, Offset(4f * u, 4.5f * u), Offset(20f * u, 4.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(4f * u, 19.5f * u), Offset(20f * u, 19.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(8.5f * u, 10f * u), Offset(15.5f * u, 10f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(8.5f * u, 13.5f * u), Offset(14f * u, 13.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawMenu(u: Float, tint: Color, stroke: Stroke) {
    drawLine(tint, Offset(4.5f * u, 6.5f * u), Offset(19.5f * u, 6.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(4.5f * u, 12f * u), Offset(19.5f * u, 12f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(4.5f * u, 17.5f * u), Offset(19.5f * u, 17.5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawCards(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Front stone tablet
    drawRect(
        color = tint,
        topLeft = Offset(5f * u, 6.5f * u),
        size = Size(10.5f * u, 13.5f * u),
        style = stroke
    )
    // Rear overlapping tablet
    val back = Path().apply {
        moveTo(9f * u, 6.5f * u)
        lineTo(9f * u, 4f * u)
        lineTo(19f * u, 4f * u)
        lineTo(19f * u, 17f * u)
        lineTo(15.5f * u, 17f * u)
    }
    drawPath(back, tint, style = fine)
}

private fun DrawScope.drawRoad(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Perspective ancient paved causeway
    val leftEdge = Path().apply {
        moveTo(4.5f * u, 20f * u)
        lineTo(9.5f * u, 4f * u)
    }
    val rightEdge = Path().apply {
        moveTo(19.5f * u, 20f * u)
        lineTo(14.5f * u, 4f * u)
    }
    drawPath(leftEdge, tint, style = stroke)
    drawPath(rightEdge, tint, style = stroke)
    // Stone paver slabs across road
    drawLine(tint, Offset(8.5f * u, 8.5f * u), Offset(15.5f * u, 8.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(7.2f * u, 13f * u), Offset(16.8f * u, 13f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(5.8f * u, 17.5f * u), Offset(18.2f * u, 17.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawSettlement(u: Float, tint: Color, stroke: Stroke) {
    // Pediment ancient shrine house
    val house = Path().apply {
        moveTo(4.5f * u, 11f * u)
        lineTo(12f * u, 4.5f * u)
        lineTo(19.5f * u, 11f * u)
        lineTo(19.5f * u, 19.5f * u)
        lineTo(4.5f * u, 19.5f * u)
        close()
    }
    drawPath(house, tint, style = stroke)
    // Doorway
    val door = Path().apply {
        moveTo(10f * u, 19.5f * u)
        lineTo(10f * u, 14f * u)
        lineTo(14f * u, 14f * u)
        lineTo(14f * u, 19.5f * u)
    }
    drawPath(door, tint, style = stroke)
}

private fun DrawScope.drawCity(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Tiered ancient citadel / ziggurat keep
    val keep = Path().apply {
        moveTo(3.5f * u, 19.5f * u)
        lineTo(3.5f * u, 11f * u)
        lineTo(9.5f * u, 11f * u)
        lineTo(9.5f * u, 5f * u)
        lineTo(12.5f * u, 5f * u)
        lineTo(12.5f * u, 7f * u)
        lineTo(15f * u, 7f * u)
        lineTo(15f * u, 5f * u)
        lineTo(18f * u, 5f * u)
        lineTo(18f * u, 11f * u)
        lineTo(20.5f * u, 11f * u)
        lineTo(20.5f * u, 19.5f * u)
        close()
    }
    drawPath(keep, tint, style = stroke)
    drawLine(tint, Offset(7f * u, 14.5f * u), Offset(7f * u, 17f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(13.8f * u, 13.5f * u), Offset(13.8f * u, 19.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawSword(u: Float, tint: Color, stroke: Stroke) {
    // Crossed bronze blades
    drawLine(tint, Offset(5f * u, 19f * u), Offset(19f * u, 5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(19f * u, 19f * u), Offset(5f * u, 5f * u), strokeWidth = stroke.width)
    // Crossguards
    drawLine(tint, Offset(6.5f * u, 14.5f * u), Offset(9.5f * u, 17.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(17.5f * u, 14.5f * u), Offset(14.5f * u, 17.5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawRobber(u: Float, tint: Color, stroke: Stroke) {
    // Tapered obsidian monolith sentinel with diamond eye
    val monolith = Path().apply {
        moveTo(12f * u, 3.5f * u)
        lineTo(17.5f * u, 20f * u)
        lineTo(6.5f * u, 20f * u)
        close()
    }
    drawPath(monolith, tint, style = stroke)
    val eye = Path().apply {
        moveTo(12f * u, 10f * u)
        lineTo(14.2f * u, 12.5f * u)
        lineTo(12f * u, 15f * u)
        lineTo(9.8f * u, 12.5f * u)
        close()
    }
    drawPath(eye, tint, style = stroke)
}

private fun DrawScope.drawFlame(u: Float, tint: Color, stroke: Stroke) {
    // Geometric sacred brazier flame
    val outer = Path().apply {
        moveTo(12f * u, 3.5f * u)
        lineTo(18f * u, 13f * u)
        lineTo(15f * u, 20f * u)
        lineTo(9f * u, 20f * u)
        lineTo(6f * u, 13f * u)
        close()
    }
    drawPath(outer, tint, style = stroke)
    val inner = Path().apply {
        moveTo(12f * u, 10.5f * u)
        lineTo(14.2f * u, 14.8f * u)
        lineTo(12f * u, 18f * u)
        lineTo(9.8f * u, 14.8f * u)
        close()
    }
    drawPath(inner, tint, style = stroke)
}

private fun DrawScope.drawEndTurn(u: Float, tint: Color, stroke: Stroke) {
    // Sharp bronze advance chevron + stop pillar
    val chev = Path().apply {
        moveTo(5.5f * u, 6.5f * u)
        lineTo(13.5f * u, 12f * u)
        lineTo(5.5f * u, 17.5f * u)
        close()
    }
    drawPath(chev, tint, style = stroke)
    drawLine(tint, Offset(17.5f * u, 6f * u), Offset(17.5f * u, 18f * u), strokeWidth = stroke.width * 1.15f)
}

private fun DrawScope.drawUndo(u: Float, tint: Color, stroke: Stroke) {
    val body = Path().apply {
        moveTo(6f * u, 9.5f * u)
        lineTo(14.5f * u, 9.5f * u)
        lineTo(18.5f * u, 13.5f * u)
        lineTo(18.5f * u, 15.5f * u)
        lineTo(14.5f * u, 18.5f * u)
        lineTo(8.5f * u, 18.5f * u)
    }
    drawPath(body, tint, style = stroke)
    val head = Path().apply {
        moveTo(9.5f * u, 5.8f * u)
        lineTo(5.5f * u, 9.5f * u)
        lineTo(9.5f * u, 13.2f * u)
    }
    drawPath(head, tint, style = stroke)
}

private fun DrawScope.drawBankTrade(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Treasury pediment with coin diamond
    drawTemple(u, tint, stroke)
    drawCircle(tint, radius = 1.1f * u, center = Offset(12f * u, 6.8f * u))
    drawLine(tint, Offset(4.5f * u, 17f * u), Offset(19.5f * u, 17f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawPlayerTrade(u: Float, tint: Color, stroke: Stroke) {
    // Opposing bronze exchange arrows
    drawLine(tint, Offset(5f * u, 8.5f * u), Offset(18.5f * u, 8.5f * u), strokeWidth = stroke.width)
    val topHead = Path().apply {
        moveTo(15f * u, 5.2f * u)
        lineTo(18.8f * u, 8.5f * u)
        lineTo(15f * u, 11.8f * u)
    }
    drawPath(topHead, tint, style = stroke)

    drawLine(tint, Offset(19f * u, 15.5f * u), Offset(5.5f * u, 15.5f * u), strokeWidth = stroke.width)
    val botHead = Path().apply {
        moveTo(9f * u, 12.2f * u)
        lineTo(5.2f * u, 15.5f * u)
        lineTo(9f * u, 18.8f * u)
    }
    drawPath(botHead, tint, style = stroke)
}

private fun DrawScope.drawWheatPlenty(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Incised grain stalk with geometric chevron ears
    drawLine(tint, Offset(12f * u, 4.5f * u), Offset(12f * u, 20f * u), strokeWidth = stroke.width)
    listOf(7.5f, 11.5f, 15.5f).forEach { y ->
        drawLine(tint, Offset(12f * u, y * u), Offset(7.5f * u, (y - 2.6f) * u), strokeWidth = fine.width)
        drawLine(tint, Offset(12f * u, y * u), Offset(16.5f * u, (y - 2.6f) * u), strokeWidth = fine.width)
    }
}

private fun DrawScope.drawCrown(u: Float, tint: Color, stroke: Stroke) {
    // Ancient spiked diadem crown
    val crown = Path().apply {
        moveTo(4f * u, 17.5f * u)
        lineTo(4f * u, 8f * u)
        lineTo(8.5f * u, 12f * u)
        lineTo(12f * u, 5.5f * u)
        lineTo(15.5f * u, 12f * u)
        lineTo(20f * u, 8f * u)
        lineTo(20f * u, 17.5f * u)
        close()
    }
    drawPath(crown, tint, style = stroke)
    drawLine(tint, Offset(4f * u, 19.8f * u), Offset(20f * u, 19.8f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawRestart(u: Float, tint: Color, stroke: Stroke) {
    // Octagonal cyclic arrow
    val cycle = Path().apply {
        moveTo(18f * u, 9f * u)
        lineTo(15f * u, 5.5f * u)
        lineTo(9f * u, 5.5f * u)
        lineTo(5.5f * u, 9f * u)
        lineTo(5.5f * u, 15f * u)
        lineTo(9f * u, 18.5f * u)
        lineTo(15f * u, 18.5f * u)
        lineTo(18.5f * u, 15f * u)
    }
    drawPath(cycle, tint, style = stroke)
    val arrow = Path().apply {
        moveTo(14.5f * u, 9.2f * u)
        lineTo(18.5f * u, 9.2f * u)
        lineTo(18.5f * u, 5.2f * u)
    }
    drawPath(arrow, tint, style = stroke)
}

private fun DrawScope.drawIsland(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Mountain peaks rising above baseline
    val peaks = Path().apply {
        moveTo(3.5f * u, 17.5f * u)
        lineTo(9.5f * u, 7f * u)
        lineTo(13.5f * u, 14f * u)
        lineTo(16.2f * u, 10f * u)
        lineTo(20.5f * u, 17.5f * u)
        close()
    }
    drawPath(peaks, tint, style = stroke)
    drawLine(tint, Offset(4.5f * u, 20f * u), Offset(19.5f * u, 20f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawClose(u: Float, tint: Color, stroke: Stroke) {
    drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawPlus(u: Float, tint: Color, stroke: Stroke) {
    drawLine(tint, Offset(12f * u, 5.5f * u), Offset(12f * u, 18.5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(5.5f * u, 12f * u), Offset(18.5f * u, 12f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawMinus(u: Float, tint: Color, stroke: Stroke) {
    drawLine(tint, Offset(5.5f * u, 12f * u), Offset(18.5f * u, 12f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawChevron(u: Float, tint: Color, stroke: Stroke, up: Boolean) {
    val p = Path().apply {
        if (up) {
            moveTo(6.5f * u, 14.5f * u)
            lineTo(12f * u, 9f * u)
            lineTo(17.5f * u, 14.5f * u)
        } else {
            moveTo(6.5f * u, 9.5f * u)
            lineTo(12f * u, 15f * u)
            lineTo(17.5f * u, 9.5f * u)
        }
    }
    drawPath(p, tint, style = stroke)
}

private fun DrawScope.drawShip(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Hull
    val hull = Path().apply {
        moveTo(3.5f * u, 15.5f * u)
        lineTo(20.5f * u, 15.5f * u)
        lineTo(17.5f * u, 19.5f * u)
        lineTo(6.5f * u, 19.5f * u)
        close()
    }
    drawPath(hull, tint, style = stroke)
    // Mast & Triangular Sail
    drawLine(tint, Offset(11.5f * u, 15.5f * u), Offset(11.5f * u, 4.5f * u), strokeWidth = stroke.width)
    val sail = Path().apply {
        moveTo(11.5f * u, 5f * u)
        lineTo(19f * u, 13.5f * u)
        lineTo(11.5f * u, 13.5f * u)
        close()
    }
    drawPath(sail, tint, style = fine)
}

private fun DrawScope.drawPirate(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Dark corsair hull + crossed cutlass mast
    val hull = Path().apply {
        moveTo(3f * u, 15f * u)
        lineTo(21f * u, 15f * u)
        lineTo(18f * u, 19.5f * u)
        lineTo(6f * u, 19.5f * u)
        close()
    }
    drawPath(hull, tint, style = stroke)
    drawLine(tint, Offset(12f * u, 15f * u), Offset(12f * u, 4f * u), strokeWidth = stroke.width)
    val flag = Path().apply {
        moveTo(12f * u, 5f * u)
        lineTo(19.5f * u, 7.5f * u)
        lineTo(12f * u, 10.5f * u)
        close()
    }
    drawPath(flag, tint, style = stroke)
    drawLine(tint, Offset(7f * u, 8f * u), Offset(10f * u, 12.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(10f * u, 8f * u), Offset(7f * u, 12.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawGoldCoin(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    drawCircle(tint, radius = 8.2f * u, center = Offset(12f * u, 12f * u), style = stroke)
    val diamond = Path().apply {
        moveTo(12f * u, 7f * u)
        lineTo(16.5f * u, 12f * u)
        lineTo(12f * u, 17f * u)
        lineTo(7.5f * u, 12f * u)
        close()
    }
    drawPath(diamond, tint, style = fine)
    drawCircle(tint, radius = 1.4f * u, center = Offset(12f * u, 12f * u))
}

private fun DrawScope.drawShield(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val shield = Path().apply {
        moveTo(5.5f * u, 4.5f * u)
        lineTo(18.5f * u, 4.5f * u)
        lineTo(18.5f * u, 13f * u)
        lineTo(12f * u, 20f * u)
        lineTo(5.5f * u, 13f * u)
        close()
    }
    drawPath(shield, tint, style = stroke)
    drawLine(tint, Offset(12f * u, 6.5f * u), Offset(12f * u, 17.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(7.5f * u, 11f * u), Offset(16.5f * u, 11f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawHelmet(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val helm = Path().apply {
        moveTo(6f * u, 11f * u)
        lineTo(9f * u, 5f * u)
        lineTo(15f * u, 5f * u)
        lineTo(18f * u, 11f * u)
        lineTo(17f * u, 19.5f * u)
        lineTo(12f * u, 20.5f * u)
        lineTo(7f * u, 19.5f * u)
        close()
    }
    drawPath(helm, tint, style = stroke)
    // Visor slit
    drawLine(tint, Offset(7.5f * u, 12.5f * u), Offset(16.5f * u, 12.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(12f * u, 12.5f * u), Offset(12f * u, 18.5f * u), strokeWidth = fine.width)
    // Plume crest
    drawLine(tint, Offset(12f * u, 3f * u), Offset(12f * u, 5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawBarbarian(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Longship prow with twin horned dragon crests & battle oar
    val hull = Path().apply {
        moveTo(3f * u, 13.5f * u)
        lineTo(5.5f * u, 18.5f * u)
        lineTo(18.5f * u, 18.5f * u)
        lineTo(21f * u, 13.5f * u)
        lineTo(17.5f * u, 15.5f * u)
        lineTo(6.5f * u, 15.5f * u)
        close()
    }
    drawPath(hull, tint, style = stroke)
    drawLine(tint, Offset(12f * u, 15f * u), Offset(12f * u, 4.5f * u), strokeWidth = stroke.width)
    drawRect(tint, topLeft = Offset(7f * u, 6.5f * u), size = Size(10f * u, 6f * u), style = fine)
    drawLine(tint, Offset(7f * u, 6.5f * u), Offset(17f * u, 12.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawCityWall(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Battlemented fortress rampart
    val wall = Path().apply {
        moveTo(3.5f * u, 19.5f * u)
        lineTo(3.5f * u, 7f * u)
        lineTo(7.5f * u, 7f * u)
        lineTo(7.5f * u, 10f * u)
        lineTo(10f * u, 10f * u)
        lineTo(10f * u, 7f * u)
        lineTo(14f * u, 7f * u)
        lineTo(14f * u, 10f * u)
        lineTo(16.5f * u, 10f * u)
        lineTo(16.5f * u, 7f * u)
        lineTo(20.5f * u, 7f * u)
        lineTo(20.5f * u, 19.5f * u)
        close()
    }
    drawPath(wall, tint, style = stroke)
    drawLine(tint, Offset(4f * u, 14.5f * u), Offset(20f * u, 14.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawCloth(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Woven bolt of silk fabric with diagonal threads
    val bolt = Path().apply {
        moveTo(5f * u, 5.5f * u)
        lineTo(19f * u, 5.5f * u)
        lineTo(17.5f * u, 19f * u)
        lineTo(6.5f * u, 19f * u)
        close()
    }
    drawPath(bolt, tint, style = stroke)
    drawLine(tint, Offset(6.5f * u, 10f * u), Offset(17.8f * u, 10f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(6.8f * u, 14.5f * u), Offset(17.2f * u, 14.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(12f * u, 5.5f * u), Offset(12f * u, 19f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawPaper(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Folded parchment folio sheet
    val page = Path().apply {
        moveTo(6f * u, 4f * u)
        lineTo(14.5f * u, 4f * u)
        lineTo(18.5f * u, 8f * u)
        lineTo(18.5f * u, 20f * u)
        lineTo(6f * u, 20f * u)
        close()
    }
    drawPath(page, tint, style = stroke)
    drawLine(tint, Offset(14.5f * u, 4f * u), Offset(14.5f * u, 8f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(14.5f * u, 8f * u), Offset(18.5f * u, 8f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(8.5f * u, 11.5f * u), Offset(15.5f * u, 11.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(8.5f * u, 15.5f * u), Offset(14f * u, 15.5f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawMetropolis(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Grand three-spire imperial citadel
    val spires = Path().apply {
        moveTo(3.5f * u, 20f * u)
        lineTo(3.5f * u, 10f * u)
        lineTo(6.5f * u, 6.5f * u)
        lineTo(9.5f * u, 10f * u)
        lineTo(9.5f * u, 7f * u)
        lineTo(12f * u, 3.5f * u)
        lineTo(14.5f * u, 7f * u)
        lineTo(14.5f * u, 10f * u)
        lineTo(17.5f * u, 6.5f * u)
        lineTo(20.5f * u, 10f * u)
        lineTo(20.5f * u, 20f * u)
        close()
    }
    drawPath(spires, tint, style = stroke)
    drawLine(tint, Offset(12f * u, 11f * u), Offset(12f * u, 20f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawCompass(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
    val star = Path().apply {
        moveTo(12f * u, 5f * u)
        lineTo(14f * u, 10f * u)
        lineTo(19f * u, 12f * u)
        lineTo(14f * u, 14f * u)
        lineTo(12f * u, 19f * u)
        lineTo(10f * u, 14f * u)
        lineTo(5f * u, 12f * u)
        lineTo(10f * u, 10f * u)
        close()
    }
    drawPath(star, tint, style = fine)
}

private fun DrawScope.drawScienceGear(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Astrolabe / sun-wheel gear
    drawCircle(tint, radius = 5.5f * u, center = Offset(12f * u, 12f * u), style = stroke)
    drawCircle(tint, radius = 2f * u, center = Offset(12f * u, 12f * u), style = fine)
    for (i in 0 until 8) {
        val a = (i * 45.0) * PI / 180.0
        val x1 = 12f * u + (5.5f * u * cos(a)).toFloat()
        val y1 = 12f * u + (5.5f * u * sin(a)).toFloat()
        val x2 = 12f * u + (9f * u * cos(a)).toFloat()
        val y2 = 12f * u + (9f * u * sin(a)).toFloat()
        drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke.width)
    }
}

private fun DrawScope.drawPoliticsPillar(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    // Senate marble column with crown capital
    drawLine(tint, Offset(5f * u, 5f * u), Offset(19f * u, 5f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(7f * u, 7.5f * u), Offset(17f * u, 7.5f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(8.5f * u, 7.5f * u), Offset(8.5f * u, 17f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(12f * u, 7.5f * u), Offset(12f * u, 17f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(15.5f * u, 7.5f * u), Offset(15.5f * u, 17f * u), strokeWidth = stroke.width)
    drawLine(tint, Offset(5f * u, 19.5f * u), Offset(19f * u, 19.5f * u), strokeWidth = stroke.width)
}

private fun DrawScope.drawTradeShip(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    drawShip(u, tint, stroke, fine)
    // Merchant banner pennant
    drawCircle(tint, radius = 1.5f * u, center = Offset(8f * u, 9.5f * u))
}

private fun DrawScope.drawFish(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val body = Path().apply {
        moveTo(19.5f * u, 12f * u)
        cubicTo(16.5f * u, 6.5f * u, 10.5f * u, 6.5f * u, 7.5f * u, 12f * u)
        cubicTo(10.5f * u, 17.5f * u, 16.5f * u, 17.5f * u, 19.5f * u, 12f * u)
        close()
    }
    drawPath(body, tint, style = stroke)
    val tail = Path().apply {
        moveTo(7.5f * u, 12f * u)
        lineTo(4f * u, 8.2f * u)
        lineTo(5.2f * u, 12f * u)
        lineTo(4f * u, 15.8f * u)
        close()
    }
    drawPath(tail, tint, style = stroke)
    drawCircle(tint, radius = 1.2f * u, center = Offset(15.6f * u, 11.1f * u))
    drawLine(tint, Offset(12.2f * u, 9.8f * u), Offset(11.3f * u, 14.2f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawOldBoot(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val boot = Path().apply {
        moveTo(8f * u, 5f * u)
        lineTo(13.5f * u, 5f * u)
        lineTo(13.5f * u, 13f * u)
        lineTo(18.5f * u, 14.5f * u)
        cubicTo(20f * u, 15f * u, 20f * u, 18.5f * u, 18f * u, 18.8f * u)
        lineTo(7f * u, 18.8f * u)
        lineTo(7f * u, 14.5f * u)
        lineTo(8f * u, 13f * u)
        close()
    }
    drawPath(boot, tint, style = stroke)
    drawLine(tint, Offset(7f * u, 17f * u), Offset(19f * u, 17f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(9.5f * u, 8.2f * u), Offset(12f * u, 8.2f * u), strokeWidth = fine.width)
    drawLine(tint, Offset(9.5f * u, 10.6f * u), Offset(12f * u, 10.6f * u), strokeWidth = fine.width)
}

private fun DrawScope.drawEventCard(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val card = Path().apply {
        moveTo(6.5f * u, 4f * u)
        lineTo(17.5f * u, 4f * u)
        lineTo(17.5f * u, 20f * u)
        lineTo(6.5f * u, 20f * u)
        close()
    }
    drawPath(card, tint, style = stroke)
    val star = Path().apply {
        moveTo(12f * u, 7.2f * u)
        lineTo(13.4f * u, 10.6f * u)
        lineTo(16.2f * u, 12f * u)
        lineTo(13.4f * u, 13.4f * u)
        lineTo(12f * u, 16.8f * u)
        lineTo(10.6f * u, 13.4f * u)
        lineTo(7.8f * u, 12f * u)
        lineTo(10.6f * u, 10.6f * u)
        close()
    }
    drawPath(star, tint, style = fine)
}

private fun DrawScope.drawEarthquake(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    val fissure = Path().apply {
        moveTo(4f * u, 16.5f * u)
        lineTo(9.5f * u, 16.5f * u)
        lineTo(11f * u, 19.5f * u)
        lineTo(13f * u, 13.5f * u)
        lineTo(15f * u, 16.5f * u)
        lineTo(20f * u, 16.5f * u)
    }
    drawPath(fissure, tint, style = stroke)
    val bolt = Path().apply {
        moveTo(13.5f * u, 4.5f * u)
        lineTo(9.5f * u, 10.5f * u)
        lineTo(12.5f * u, 10.5f * u)
        lineTo(10.5f * u, 14.5f * u)
    }
    drawPath(bolt, tint, style = fine)
}

private fun DrawScope.drawWrench(u: Float, tint: Color, stroke: Stroke, fine: Stroke) {
    drawLine(tint, Offset(6.5f * u, 17.5f * u), Offset(14.5f * u, 9.5f * u), strokeWidth = stroke.width)
    val head = Path().apply {
        moveTo(13.5f * u, 7.2f * u)
        cubicTo(15.5f * u, 4.8f * u, 19.2f * u, 5.5f * u, 19.2f * u, 8.5f * u)
        lineTo(16.8f * u, 8.5f * u)
        lineTo(16.8f * u, 10.5f * u)
        lineTo(19f * u, 10.5f * u)
        cubicTo(18.5f * u, 12.8f * u, 15.2f * u, 13.2f * u, 13.5f * u, 11.2f * u)
    }
    drawPath(head, tint, style = stroke)
    drawCircle(tint, radius = 1.4f * u, center = Offset(6.5f * u, 17.5f * u), style = fine)
}


