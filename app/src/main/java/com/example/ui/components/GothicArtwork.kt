package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.CommodityType
import com.example.model.ResourceType
import com.example.model.TerrainType

/**
 * Shared Candlelit Tavern Catan color palettes, card gradients, and crisp handcrafted vector
 * landscape painters for base + expansion hexes, harbor medallions, hand cards, and modals.
 * Tuned for moody twilight low-glare tabletop play with unmistakable terrain separation.
 */
fun gothicResourceAccent(resource: ResourceType): Color = when (resource) {
    ResourceType.LUMBER -> Color(0xFF3A8A54)
    ResourceType.BRICK -> Color(0xFFC25B3C)
    ResourceType.WOOL -> Color(0xFF82B34B)
    ResourceType.GRAIN -> Color(0xFFD1A43E)
    ResourceType.ORE -> Color(0xFF899BB0)
}

fun gothicCommodityAccent(commodity: CommodityType): Color = when (commodity) {
    CommodityType.CLOTH -> Color(0xFFC99640)
    CommodityType.COIN -> Color(0xFF69A4CC)
    CommodityType.PAPER -> Color(0xFF4BA884)
}

fun gothicTerrainAccent(terrain: TerrainType): Color = when (terrain) {
    TerrainType.FOREST -> gothicResourceAccent(ResourceType.LUMBER)
    TerrainType.HILLS -> gothicResourceAccent(ResourceType.BRICK)
    TerrainType.PASTURE -> gothicResourceAccent(ResourceType.WOOL)
    TerrainType.FIELDS -> gothicResourceAccent(ResourceType.GRAIN)
    TerrainType.MOUNTAINS -> gothicResourceAccent(ResourceType.ORE)
    TerrainType.DESERT -> Color(0xFFB59B70)
    TerrainType.GOLD -> Color(0xFFD9AE43)
    TerrainType.LAKE -> Color(0xFF4395B5)
    TerrainType.SEA -> Color(0xFF4D799E)
}

/**
 * Candlelit Tavern Catan twilight hex gradient palettes (top-lit -> mid -> shadow):
 * low-glare dark-tabletop luminance with clear hue separation across all 9 biomes.
 */
fun classicTerrainGradientColors(terrain: TerrainType): List<Color> = when (terrain) {
    TerrainType.FOREST -> listOf(Color(0xFF1C4529), Color(0xFF12301C), Color(0xFF0B1F12))
    TerrainType.HILLS -> listOf(Color(0xFF7D3420), Color(0xFF5E2314), Color(0xFF3E150B))
    TerrainType.PASTURE -> listOf(Color(0xFF4C6B28), Color(0xFF364F1B), Color(0xFF223411))
    TerrainType.FIELDS -> listOf(Color(0xFF916B1C), Color(0xFF6E4E12), Color(0xFF4A330A))
    TerrainType.MOUNTAINS -> listOf(Color(0xFF4A5566), Color(0xFF343D4B), Color(0xFF212732))
    TerrainType.DESERT -> listOf(Color(0xFF7D6748), Color(0xFF604D34), Color(0xFF423422))
    TerrainType.GOLD -> listOf(Color(0xFF96701B), Color(0xFF705011), Color(0xFF4A3309))
    TerrainType.LAKE -> listOf(Color(0xFF1B5670), Color(0xFF123D52), Color(0xFF0B2838))
    TerrainType.SEA -> listOf(Color(0xFF12263C), Color(0xFF0B1A2B), Color(0xFF07111E))
}

/**
 * Smoked-lacquer Candlelit Tavern card face brushes framed by the dark obsidian UI.
 */
fun classicResourceCardBrush(resource: ResourceType): Brush = when (resource) {
    ResourceType.LUMBER -> Brush.verticalGradient(
        listOf(Color(0xFF1A4227), Color(0xFF102B19), Color(0xFF0A1B10))
    )
    ResourceType.BRICK -> Brush.verticalGradient(
        listOf(Color(0xFF6E2A18), Color(0xFF4B1B0F), Color(0xFF2B0E08))
    )
    ResourceType.WOOL -> Brush.verticalGradient(
        listOf(Color(0xFF3C571E), Color(0xFF283C13), Color(0xFF17240B))
    )
    ResourceType.GRAIN -> Brush.verticalGradient(
        listOf(Color(0xFF7A5915), Color(0xFF543C0D), Color(0xFF302207))
    )
    ResourceType.ORE -> Brush.verticalGradient(
        listOf(Color(0xFF3A4454), Color(0xFF262D38), Color(0xFF161A22))
    )
}

fun classicCommodityCardBrush(commodity: CommodityType): Brush = when (commodity) {
    CommodityType.CLOTH -> Brush.verticalGradient(
        listOf(Color(0xFF5E202E), Color(0xFF3D131D), Color(0xFF210A10))
    )
    CommodityType.COIN -> Brush.verticalGradient(
        listOf(Color(0xFF1B3B59), Color(0xFF11273D), Color(0xFF0A1726))
    )
    CommodityType.PAPER -> Brush.verticalGradient(
        listOf(Color(0xFF164737), Color(0xFF0E3025), Color(0xFF081C16))
    )
}

fun classicGoldBannerBrush(): Brush = Brush.horizontalGradient(
    listOf(Color(0xFF1F170A), Color(0xFF3D2D0E), Color(0xFF1F170A))
)

fun classicLakeBannerBrush(): Brush = Brush.horizontalGradient(
    listOf(Color(0xFF0A1B24), Color(0xFF123345), Color(0xFF0A1B24))
)

/**
 * Draws handcrafted vector-painted Candlelit Tavern Catan terrain artwork inside a clipped hex tile,
 * framed around the outer ring so the smoked-bronze center token stays razor-sharp at every zoom.
 */
fun DrawScope.drawClassicCatanTerrainArt(
    terrain: TerrainType,
    cx: Float,
    cy: Float,
    hexSeed: Int
) {
    val mirror = if (hexSeed % 2 == 1) -1f else 1f
    when (terrain) {
        TerrainType.FOREST -> {
            // Subtle twilight mossy floor dapple
            drawCircle(
                color = Color(0xFF255936).copy(alpha = 0.28f),
                radius = 38f,
                center = Offset(cx - 10f * mirror, cy - 12f)
            )
            // Perimeter cluster of classic layered evergreen pines framing the center token
            val trees = listOf(
                Triple(-27f * mirror, -24f, 11.5f),
                Triple(25f * mirror, -26f, 10.5f),
                Triple(-34f * mirror, 4f, 11.0f),
                Triple(33f * mirror, 6f, 11.8f),
                Triple(-19f * mirror, 30f, 10.5f),
                Triple(22f * mirror, 29f, 10.8f),
                Triple(0f, -36f, 9.8f)
            )
            trees.forEach { (dx, dy, s) ->
                val tx = cx + dx
                val ty = cy + dy
                // Ground shadow
                drawOval(
                    color = Color(0xFF06150B).copy(alpha = 0.62f),
                    topLeft = Offset(tx - s * 0.72f, ty + s * 0.42f),
                    size = Size(s * 1.44f, s * 0.42f)
                )
                // Trunk
                drawRect(
                    color = Color(0xFF3B2616),
                    topLeft = Offset(tx - s * 0.14f, ty + s * 0.30f),
                    size = Size(s * 0.28f, s * 0.36f)
                )
                // Lower pine bough
                val lower = Path().apply {
                    moveTo(tx, ty - s * 0.26f)
                    lineTo(tx - s * 0.74f, ty + s * 0.46f)
                    lineTo(tx + s * 0.74f, ty + s * 0.46f)
                    close()
                }
                drawPath(lower, color = Color(0xFF0D2D17))
                // Upper twilight pine canopy
                val upper = Path().apply {
                    moveTo(tx, ty - s * 0.84f)
                    lineTo(tx - s * 0.56f, ty + s * 0.08f)
                    lineTo(tx + s * 0.56f, ty + s * 0.08f)
                    close()
                }
                drawPath(upper, color = Color(0xFF235E36))
                // Soft warm-lit left pine rim highlight
                drawLine(
                    color = Color(0xFF4A8A5E).copy(alpha = 0.58f),
                    start = Offset(tx, ty - s * 0.80f),
                    end = Offset(tx - s * 0.44f, ty + s * 0.04f),
                    strokeWidth = 1.1f,
                    cap = StrokeCap.Round
                )
            }
        }

        TerrainType.HILLS -> {
            // Rolling burnt rust-terracotta clay hills across upper and lower flanks
            val backRidge = Path().apply {
                moveTo(cx - 60f, cy - 12f)
                quadraticTo(cx - 26f * mirror, cy - 42f, cx + 6f * mirror, cy - 22f)
                quadraticTo(cx + 34f * mirror, cy - 40f, cx + 60f, cy - 10f)
                lineTo(cx + 60f, cy + 8f)
                lineTo(cx - 60f, cy + 8f)
                close()
            }
            drawPath(backRidge, color = Color(0xFF8F3E27).copy(alpha = 0.45f))

            val lowerRidge = Path().apply {
                moveTo(cx - 60f, cy + 28f)
                quadraticTo(cx - 22f * mirror, cy + 8f, cx + 10f * mirror, cy + 26f)
                quadraticTo(cx + 34f * mirror, cy + 12f, cx + 60f, cy + 30f)
                lineTo(cx + 60f, cy + 62f)
                lineTo(cx - 60f, cy + 62f)
                close()
            }
            drawPath(lowerRidge, color = Color(0xFF4A190C).copy(alpha = 0.65f))

            // Terraced clay ridge highlight strokes
            listOf(
                Triple(-42f, -24f, 22f),
                Triple(18f, -28f, 24f),
                Triple(-34f, 26f, 26f),
                Triple(14f, 28f, 24f)
            ).forEach { (sx, sy, w) ->
                val ridge = Path().apply {
                    moveTo(cx + sx * mirror, cy + sy)
                    quadraticTo(cx + (sx + w * 0.5f) * mirror, cy + sy - 7.5f, cx + (sx + w) * mirror, cy + sy)
                }
                drawPath(
                    ridge,
                    color = Color(0xFFBA6548).copy(alpha = 0.48f),
                    style = Stroke(width = 1.5f, cap = StrokeCap.Round)
                )
            }
            // Matte kiln-fired clay bricks on flanks for unmistakable Brick read
            listOf(-33f * mirror to -8f, 30f * mirror to -10f, -26f * mirror to 34f, 26f * mirror to 32f).forEach { (bx, by) ->
                drawRoundRect(
                    color = Color(0xFF331007).copy(alpha = 0.72f),
                    topLeft = Offset(cx + bx - 6.5f, cy + by - 3.2f),
                    size = Size(13f, 6.4f),
                    cornerRadius = CornerRadius(1.4f, 1.4f)
                )
                drawRoundRect(
                    color = Color(0xFFA84D33).copy(alpha = 0.85f),
                    topLeft = Offset(cx + bx - 5.8f, cy + by - 2.6f),
                    size = Size(11.6f, 5.2f),
                    cornerRadius = CornerRadius(1.2f, 1.2f)
                )
            }
        }

        TerrainType.PASTURE -> {
            // Dusk moss-olive rolling meadow contours
            val upperMeadow = Path().apply {
                moveTo(cx - 60f, cy - 16f)
                quadraticTo(cx - 16f * mirror, cy - 38f, cx + 20f * mirror, cy - 22f)
                quadraticTo(cx + 42f * mirror, cy - 30f, cx + 60f, cy - 14f)
                lineTo(cx + 60f, cy + 4f)
                lineTo(cx - 60f, cy + 4f)
                close()
            }
            drawPath(upperMeadow, color = Color(0xFF5D8032).copy(alpha = 0.42f))

            val lowerMeadow = Path().apply {
                moveTo(cx - 60f, cy + 22f)
                quadraticTo(cx, cy + 6f, cx + 60f, cy + 24f)
                lineTo(cx + 60f, cy + 60f)
                lineTo(cx - 60f, cy + 60f)
                close()
            }
            drawPath(lowerMeadow, color = Color(0xFF233810).copy(alpha = 0.50f))

            // Warm cream-ivory grazing sheep silhouettes dotted around the meadow rim
            val sheepSpots = listOf(
                Offset(cx - 28f * mirror, cy - 24f),
                Offset(cx + 27f * mirror, cy - 20f),
                Offset(cx - 32f * mirror, cy + 12f),
                Offset(cx + 30f * mirror, cy + 14f),
                Offset(cx + 18f * mirror, cy + 34f)
            )
            sheepSpots.forEach { pos ->
                // Soft meadow shadow
                drawOval(
                    color = Color(0xFF172609).copy(alpha = 0.56f),
                    topLeft = Offset(pos.x - 6.2f, pos.y + 2.4f),
                    size = Size(12.4f, 3.6f)
                )
                // Warm candlelit wool body (toned down from glaring white)
                drawCircle(color = Color(0xFFD8CEBC), radius = 3.6f, center = Offset(pos.x - 2.2f, pos.y))
                drawCircle(color = Color(0xFFD8CEBC), radius = 4.0f, center = Offset(pos.x + 1.4f, pos.y - 0.8f))
                drawCircle(color = Color(0xFFC2B7A3), radius = 3.3f, center = Offset(pos.x + 4.0f, pos.y + 0.5f))
                // Dark sheep face
                drawCircle(color = Color(0xFF1E1918), radius = 2.0f, center = Offset(pos.x - 5.4f, pos.y - 0.6f))
            }
        }

        TerrainType.FIELDS -> {
            // Burnished harvest-ochre wheat field furrows sweeping gently across the hex
            for (i in -4..4) {
                val fy = cy + i * 11.5f
                val furrow = Path().apply {
                    moveTo(cx - 58f, fy + 4f * mirror)
                    quadraticTo(cx, fy - 4.5f * mirror, cx + 58f, fy + 4f * mirror)
                }
                drawPath(
                    furrow,
                    color = if (i % 2 == 0) Color(0xFFB88D32).copy(alpha = 0.42f) else Color(0xFF523708).copy(alpha = 0.45f),
                    style = Stroke(width = if (i % 2 == 0) 2.1f else 1.8f, cap = StrokeCap.Round)
                )
            }
            // Candlelit golden-straw wheat-ear tufts along the outer flanks
            listOf(
                Offset(cx - 32f * mirror, cy - 22f),
                Offset(cx + 30f * mirror, cy - 22f),
                Offset(cx - 35f * mirror, cy + 8f),
                Offset(cx + 34f * mirror, cy + 10f),
                Offset(cx - 20f * mirror, cy + 32f),
                Offset(cx + 22f * mirror, cy + 31f)
            ).forEach { stalk ->
                drawLine(
                    color = Color(0xFF473007).copy(alpha = 0.78f),
                    start = Offset(stalk.x, stalk.y + 6.5f),
                    end = Offset(stalk.x, stalk.y - 6.5f),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round
                )
                drawOval(
                    color = Color(0xFFD1A94D).copy(alpha = 0.86f),
                    topLeft = Offset(stalk.x - 3.6f, stalk.y - 5.8f),
                    size = Size(3.2f, 5.4f)
                )
                drawOval(
                    color = Color(0xFFD1A94D).copy(alpha = 0.86f),
                    topLeft = Offset(stalk.x + 0.5f, stalk.y - 3.6f),
                    size = Size(3.2f, 5.4f)
                )
            }
        }

        TerrainType.MOUNTAINS -> {
            // Charcoal alpine granite peaks with cool moonlit pewter snow caps framing the center
            val peaks = listOf(
                Triple(-24f * mirror, -12f, 24f),
                Triple(24f * mirror, -10f, 22f),
                Triple(0f, -24f, 22f),
                Triple(-28f * mirror, 24f, 20f),
                Triple(28f * mirror, 26f, 19f)
            )
            peaks.forEach { (px, py, size) ->
                val mx = cx + px
                val my = cy + py
                // Moonlit left mountain facet
                val leftFace = Path().apply {
                    moveTo(mx, my - size * 0.92f)
                    lineTo(mx - size * 0.88f, my + size * 0.65f)
                    lineTo(mx, my + size * 0.65f)
                    close()
                }
                // Shaded right mountain facet
                val rightFace = Path().apply {
                    moveTo(mx, my - size * 0.92f)
                    lineTo(mx, my + size * 0.65f)
                    lineTo(mx + size * 0.88f, my + size * 0.65f)
                    close()
                }
                drawPath(leftFace, color = Color(0xFF5E6B7E))
                drawPath(rightFace, color = Color(0xFF28303D))
                // Toned moonlit-pewter snow cap (no harsh white glare)
                val snowCap = Path().apply {
                    moveTo(mx, my - size * 0.92f)
                    lineTo(mx - size * 0.34f, my - size * 0.30f)
                    lineTo(mx - size * 0.08f, my - size * 0.40f)
                    lineTo(mx + size * 0.12f, my - size * 0.24f)
                    lineTo(mx + size * 0.34f, my - size * 0.30f)
                    close()
                }
                drawPath(snowCap, color = Color(0xFFA9B6C6).copy(alpha = 0.88f))
                // Subtle ridge outline
                drawLine(
                    color = Color(0xFF151A22).copy(alpha = 0.65f),
                    start = Offset(mx, my - size * 0.92f),
                    end = Offset(mx + size * 0.88f, my + size * 0.65f),
                    strokeWidth = 1.1f
                )
            }
        }

        TerrainType.DESERT -> {
            // Layered gouache wind-sculpted tavern-sand dunes with sunlit crests & deep umber slip-faces
            val mesaRidge = Path().apply {
                moveTo(cx - 58f, cy - 28f)
                lineTo(cx - 32f * mirror, cy - 42f)
                lineTo(cx - 8f * mirror, cy - 38f)
                lineTo(cx + 12f * mirror, cy - 46f)
                lineTo(cx + 38f * mirror, cy - 34f)
                lineTo(cx + 58f, cy - 24f)
                lineTo(cx + 58f, cy - 10f)
                lineTo(cx - 58f, cy - 10f)
                close()
            }
            drawPath(mesaRidge, color = Color(0xFF5A452D).copy(alpha = 0.52f))

            val upperDune = Path().apply {
                moveTo(cx - 62f, cy - 10f)
                quadraticTo(cx - 20f * mirror, cy - 36f, cx + 14f * mirror, cy - 16f)
                quadraticTo(cx + 38f * mirror, cy - 26f, cx + 62f, cy - 8f)
                lineTo(cx + 62f, cy + 12f)
                lineTo(cx - 62f, cy + 12f)
                close()
            }
            drawPath(upperDune, color = Color(0xFF8C724F).copy(alpha = 0.56f))

            // Warm candlelit dune ridge highlight
            val upperCrest = Path().apply {
                moveTo(cx - 54f, cy - 14f)
                quadraticTo(cx - 20f * mirror, cy - 35f, cx + 14f * mirror, cy - 16f)
                quadraticTo(cx + 36f * mirror, cy - 25f, cx + 54f, cy - 10f)
            }
            drawPath(
                upperCrest,
                color = Color(0xFFC4A778).copy(alpha = 0.45f),
                style = Stroke(width = 2.0f, cap = StrokeCap.Round)
            )

            val lowerDune = Path().apply {
                moveTo(cx - 62f, cy + 16f)
                quadraticTo(cx - 14f * mirror, cy - 2f, cx + 24f * mirror, cy + 16f)
                quadraticTo(cx + 44f * mirror, cy + 24f, cx + 62f, cy + 14f)
                lineTo(cx + 62f, cy + 62f)
                lineTo(cx - 62f, cy + 62f)
                close()
            }
            drawPath(lowerDune, color = Color(0xFF43321F).copy(alpha = 0.64f))

            // Wind-carved sand ripple lines across the twilight dunes
            listOf(-26f, 2f, 28f, 40f).forEachIndexed { idx, ry ->
                val ripple = Path().apply {
                    moveTo(cx - 46f, cy + ry)
                    quadraticTo(cx - 12f * mirror, cy + ry - 7.5f, cx + 18f * mirror, cy + ry + 3f)
                    quadraticTo(cx + 38f * mirror, cy + ry + 6.5f, cx + 48f, cy + ry - 2f)
                }
                drawPath(
                    ripple,
                    color = Color(0xFFB59B72).copy(alpha = if (idx % 2 == 0) 0.38f else 0.28f),
                    style = Stroke(width = if (idx == 1) 1.5f else 1.2f, cap = StrokeCap.Round)
                )
            }

            // Tiny desert stones & dry scrub tufts tucked near the outer rim
            listOf(
                Triple(-34f * mirror, -24f, 3.0f),
                Triple(32f * mirror, -20f, 2.4f),
                Triple(-30f * mirror, 26f, 2.8f),
                Triple(28f * mirror, 24f, 2.2f)
            ).forEach { (sx, sy, sr) ->
                drawCircle(color = Color(0xFF2B2014).copy(alpha = 0.65f), radius = sr + 0.8f, center = Offset(cx + sx + 0.8f, cy + sy + 1.0f))
                drawCircle(color = Color(0xFF7B6343).copy(alpha = 0.72f), radius = sr, center = Offset(cx + sx, cy + sy))
            }
        }

        TerrainType.GOLD -> {
            // Terraced ochre & burnished-gold canyon ledges flanking the placer river
            val upperBank = Path().apply {
                moveTo(cx - 60f, cy - 36f)
                quadraticTo(cx - 10f * mirror, cy - 50f, cx + 52f, cy - 26f)
                lineTo(cx + 60f, cy - 6f)
                lineTo(cx - 60f, cy - 12f)
                close()
            }
            drawPath(upperBank, color = Color(0xFF5C431C).copy(alpha = 0.50f))
            val lowerBank = Path().apply {
                moveTo(cx - 60f, cy + 20f)
                quadraticTo(cx + 12f * mirror, cy + 8f, cx + 60f, cy + 28f)
                lineTo(cx + 60f, cy + 60f)
                lineTo(cx - 60f, cy + 60f)
                close()
            }
            drawPath(lowerBank, color = Color(0xFF3E2B10).copy(alpha = 0.56f))

            // Winding twilight teal-slate river curving through burnished-gold gravel bars
            val river = Path().apply {
                moveTo(cx - 44f * mirror, cy - 42f)
                cubicTo(
                    cx - 12f * mirror, cy - 22f,
                    cx + 38f * mirror, cy - 18f,
                    cx + 32f * mirror, cy + 4f
                )
                cubicTo(
                    cx + 26f * mirror, cy + 26f,
                    cx - 32f * mirror, cy + 24f,
                    cx - 38f * mirror, cy + 48f
                )
            }
            drawPath(river, color = Color(0xFF2B2012).copy(alpha = 0.72f), style = Stroke(width = 16.5f, cap = StrokeCap.Round))
            drawPath(river, color = Color(0xFF103E50).copy(alpha = 0.90f), style = Stroke(width = 12.2f, cap = StrokeCap.Round))
            drawPath(river, color = Color(0xFF2B7591).copy(alpha = 0.84f), style = Stroke(width = 6.8f, cap = StrokeCap.Round))
            drawPath(river, color = Color(0xFF91C9DE).copy(alpha = 0.55f), style = Stroke(width = 1.7f, cap = StrokeCap.Round))

            // Warm candlelight gold nugget glints & ore facets along the riverbanks
            listOf(
                Offset(cx - 28f * mirror, cy - 22f),
                Offset(cx + 26f * mirror, cy - 24f),
                Offset(cx - 34f * mirror, cy + 10f),
                Offset(cx + 32f * mirror, cy + 16f),
                Offset(cx + 18f * mirror, cy + 34f),
                Offset(cx - 16f * mirror, cy + 36f)
            ).forEach { g ->
                drawCircle(color = Color(0x44F2C55C), radius = 5.6f, center = g)
                drawCircle(color = Color(0xFFEBC86C), radius = 2.7f, center = g)
                drawLine(Color(0xFFF7E4A6).copy(alpha = 0.85f), Offset(g.x - 4.8f, g.y), Offset(g.x + 4.8f, g.y), strokeWidth = 1.0f, cap = StrokeCap.Round)
                drawLine(Color(0xFFF7E4A6).copy(alpha = 0.85f), Offset(g.x, g.y - 4.8f), Offset(g.x, g.y + 4.8f), strokeWidth = 1.0f, cap = StrokeCap.Round)
            }
        }

        TerrainType.LAKE -> {
            // Layered alpine lake depth rings + dark shoreline boulders around outer hex perimeter
            drawCircle(
                color = Color(0xFF0A2433).copy(alpha = 0.55f),
                radius = 45f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF2E6B85).copy(alpha = 0.34f),
                radius = 40f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4f)
            )
            drawCircle(
                color = Color(0xFF6DA6BF).copy(alpha = 0.36f),
                radius = 32f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
            // Small dark mossy shoreline stones tucked at the hex rim
            listOf(-38f to -24f, 36f to -22f, -40f to 22f, 38f to 24f, 0f to -46f, 4f to 46f).forEach { (rx, ry) ->
                drawCircle(color = Color(0xFF1A2229).copy(alpha = 0.72f), radius = 5.4f, center = Offset(cx + rx, cy + ry))
                drawCircle(color = Color(0xFF4F606B).copy(alpha = 0.52f), radius = 3.2f, center = Offset(cx + rx - 1.0f, cy + ry - 1.0f))
            }
            listOf(-26f to -28f, 24f to -26f, -28f to 26f, 26f to 28f).forEach { (wx, wy) ->
                val wave = Path().apply {
                    moveTo(cx + wx - 11f, cy + wy)
                    quadraticTo(cx + wx - 5.5f, cy + wy - 3.2f, cx + wx, cy + wy)
                    quadraticTo(cx + wx + 5.5f, cy + wy - 3.2f, cx + wx + 11f, cy + wy)
                }
                drawPath(wave, color = Color(0xFF8CC0D6).copy(alpha = 0.44f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
            }
        }

        TerrainType.SEA -> {
            // Layered twilight ocean swells with faint moonlit foam highlights
            listOf(-18f to -18f, 16f to -8f, -12f to 16f, 18f to 22f).forEach { (wx, wy) ->
                val wave = Path().apply {
                    moveTo(cx + wx - 15f, cy + wy)
                    quadraticTo(cx + wx - 7.5f, cy + wy - 3.8f, cx + wx, cy + wy)
                    quadraticTo(cx + wx + 7.5f, cy + wy - 3.8f, cx + wx + 15f, cy + wy)
                }
                drawPath(wave, color = Color(0xFF3E6C8F).copy(alpha = 0.28f), style = Stroke(width = 1.5f, cap = StrokeCap.Round))
                drawPath(wave, color = Color(0xFF8CB4D4).copy(alpha = 0.16f), style = Stroke(width = 0.8f, cap = StrokeCap.Round))
            }
        }
    }
}

/**
 * Draws clean layered twilight storm mist inside an uncharted Seafarers Fog hex.
 */
fun DrawScope.drawClassicCatanFogArt(
    cx: Float,
    cy: Float,
    hexSeed: Int
) {
    val mirror = if (hexSeed % 2 == 1) -1f else 1f
    val clouds = listOf(
        Triple(-26f * mirror, -24f, 19f),
        Triple(24f * mirror, -20f, 17f),
        Triple(-30f * mirror, 16f, 18f),
        Triple(26f * mirror, 20f, 20f),
        Triple(0f, -34f, 16f),
        Triple(4f * mirror, 34f, 17f)
    )
    clouds.forEach { (dx, dy, r) ->
        drawCircle(
            color = Color(0xFF5C6F87).copy(alpha = 0.22f),
            radius = r,
            center = Offset(cx + dx, cy + dy)
        )
        drawCircle(
            color = Color(0xFF8EA1B8).copy(alpha = 0.14f),
            radius = r * 0.62f,
            center = Offset(cx + dx - 3f, cy + dy - 3f)
        )
    }
}

/**
 * Draws a crisp, instantly recognizable gothic-engraved classic Catan resource silhouette
 * centered at (cx, cy) within the given radius.
 */
fun DrawScope.drawGothicResourceSilhouette(
    resource: ResourceType,
    cx: Float,
    cy: Float,
    radius: Float,
    accentColor: Color = gothicResourceAccent(resource),
    outlineColor: Color = Color(0xFF0A080E)
) {
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.2f)
    when (resource) {
        ResourceType.LUMBER -> {
            // Iconic gothic two-tier evergreen pine tree + trunk
            val trunkW = r * 0.28f
            val trunkH = r * 0.42f
            drawRoundRect(
                color = Color(0xFF8B6242),
                topLeft = Offset(cx - trunkW / 2f, cy + r * 0.34f),
                size = Size(trunkW, trunkH),
                cornerRadius = CornerRadius(r * 0.08f, r * 0.08f)
            )
            val lower = Path().apply {
                moveTo(cx, cy - r * 0.28f)
                lineTo(cx - r * 0.72f, cy + r * 0.44f)
                lineTo(cx + r * 0.72f, cy + r * 0.44f)
                close()
            }
            drawPath(lower, color = outlineColor, style = Stroke(width = strokeW * 1.3f, join = StrokeJoin.Round))
            drawPath(lower, color = accentColor)
            drawPath(lower, color = Color(0xFFE7F6EC).copy(alpha = 0.72f), style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))

            val upper = Path().apply {
                moveTo(cx, cy - r * 0.84f)
                lineTo(cx - r * 0.56f, cy + r * 0.02f)
                lineTo(cx + r * 0.56f, cy + r * 0.02f)
                close()
            }
            drawPath(upper, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(upper, color = Color(0xFF5DC483))
            drawPath(upper, color = Color(0xFFF0FAF3).copy(alpha = 0.82f), style = Stroke(width = strokeW * 0.55f, join = StrokeJoin.Round))
        }

        ResourceType.BRICK -> {
            // Iconic staggered 3-brick kiln stack with dark mortar lines
            val bw = r * 0.74f
            val bh = r * 0.42f
            val cr = CornerRadius(r * 0.10f, r * 0.10f)
            val bricks = listOf(
                Triple(cx - bw - r * 0.05f, cy + r * 0.06f, Color(0xFFC44D34)),
                Triple(cx + r * 0.05f, cy + r * 0.06f, Color(0xFFA93C27)),
                Triple(cx - bw / 2f, cy - bh - r * 0.03f, accentColor)
            )
            bricks.forEach { (bx, by, fill) ->
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(bx - strokeW * 0.5f, by - strokeW * 0.5f),
                    size = Size(bw + strokeW, bh + strokeW),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(bx, by),
                    size = Size(bw, bh),
                    cornerRadius = cr
                )
                drawLine(
                    color = Color(0xFFF9D7C8).copy(alpha = 0.85f),
                    start = Offset(bx + bw * 0.16f, by + bh * 0.25f),
                    end = Offset(bx + bw * 0.84f, by + bh * 0.25f),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.5f),
                    cap = StrokeCap.Round
                )
            }
        }

        ResourceType.WOOL -> {
            // Iconic highland sheep silhouette on sage pasture turf
            drawOval(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(cx - r * 0.74f, cy + r * 0.34f),
                size = Size(r * 1.48f, r * 0.42f)
            )
            // Legs
            drawLine(
                color = Color(0xFF1F1A24),
                start = Offset(cx - r * 0.26f, cy + r * 0.18f),
                end = Offset(cx - r * 0.28f, cy + r * 0.62f),
                strokeWidth = (r * 0.18f).coerceIn(1.1f, 2.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF1F1A24),
                start = Offset(cx + r * 0.32f, cy + r * 0.18f),
                end = Offset(cx + r * 0.34f, cy + r * 0.62f),
                strokeWidth = (r * 0.18f).coerceIn(1.1f, 2.6f),
                cap = StrokeCap.Round
            )
            // Fleecy wool clouds (bone-ivory with obsidian shadow rim)
            val puffs = listOf(
                Triple(cx - r * 0.22f, cy - r * 0.04f, r * 0.36f),
                Triple(cx + r * 0.14f, cy - r * 0.18f, r * 0.40f),
                Triple(cx + r * 0.42f, cy + r * 0.02f, r * 0.31f),
                Triple(cx + r * 0.04f, cy + r * 0.14f, r * 0.34f)
            )
            puffs.forEach { (px, py, pr) ->
                drawCircle(color = outlineColor, radius = pr + strokeW * 0.7f, center = Offset(px, py))
            }
            puffs.forEach { (px, py, pr) ->
                drawCircle(color = Color(0xFFF2EAE0), radius = pr, center = Offset(px, py))
            }
            // Dark sheep head & ear facing left
            drawOval(
                color = Color(0xFF1E1A24),
                topLeft = Offset(cx - r * 0.76f, cy - r * 0.22f),
                size = Size(r * 0.48f, r * 0.38f)
            )
            drawOval(
                color = Color(0xFFD6CEC2).copy(alpha = 0.65f),
                topLeft = Offset(cx - r * 0.76f, cy - r * 0.22f),
                size = Size(r * 0.48f, r * 0.38f),
                style = Stroke(width = strokeW * 0.5f)
            )
            drawCircle(
                color = Color(0xFFF2EAE0),
                radius = (r * 0.07f).coerceAtLeast(0.7f),
                center = Offset(cx - r * 0.56f, cy - r * 0.08f)
            )
        }

        ResourceType.GRAIN -> {
            // Iconic classic Catan wheat stalk with angled harvest kernels
            drawLine(
                color = outlineColor,
                start = Offset(cx, cy + r * 0.80f),
                end = Offset(cx, cy - r * 0.78f),
                strokeWidth = (r * 0.28f).coerceIn(1.5f, 3.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFBE698),
                start = Offset(cx, cy + r * 0.78f),
                end = Offset(cx, cy - r * 0.74f),
                strokeWidth = (r * 0.14f).coerceIn(0.9f, 2.0f),
                cap = StrokeCap.Round
            )
            val kernels = listOf(
                Triple(cx - r * 0.28f, cy - r * 0.36f, -32f),
                Triple(cx + r * 0.28f, cy - r * 0.36f, 32f),
                Triple(cx - r * 0.32f, cy + r * 0.08f, -34f),
                Triple(cx + r * 0.32f, cy + r * 0.08f, 34f),
                Triple(cx - r * 0.26f, cy + r * 0.46f, -32f),
                Triple(cx + r * 0.26f, cy + r * 0.46f, 32f)
            )
            val kw = r * 0.36f
            val kh = r * 0.52f
            kernels.forEachIndexed { idx, (kx, ky, deg) ->
                rotate(degrees = deg, pivot = Offset(kx, ky)) {
                    drawOval(
                        color = outlineColor,
                        topLeft = Offset(kx - kw / 2f - strokeW * 0.45f, ky - kh / 2f - strokeW * 0.45f),
                        size = Size(kw + strokeW * 0.9f, kh + strokeW * 0.9f)
                    )
                    drawOval(
                        color = if (idx % 2 == 0) accentColor else Color(0xFFD9A334),
                        topLeft = Offset(kx - kw / 2f, ky - kh / 2f),
                        size = Size(kw, kh)
                    )
                    drawOval(
                        color = Color(0xFFFFF3C2).copy(alpha = 0.8f),
                        topLeft = Offset(kx - kw / 2f, ky - kh / 2f),
                        size = Size(kw, kh),
                        style = Stroke(width = strokeW * 0.45f)
                    )
                }
            }
        }

        ResourceType.ORE -> {
            // Iconic craggy twin gothic mountain peaks with moonlit snow/ore facets
            val leftPeak = Path().apply {
                moveTo(cx - r * 0.80f, cy + r * 0.64f)
                lineTo(cx - r * 0.20f, cy - r * 0.66f)
                lineTo(cx + r * 0.40f, cy + r * 0.64f)
                close()
            }
            val rightPeak = Path().apply {
                moveTo(cx - r * 0.14f, cy + r * 0.64f)
                lineTo(cx + r * 0.36f, cy - r * 0.42f)
                lineTo(cx + r * 0.84f, cy + r * 0.64f)
                close()
            }
            drawPath(rightPeak, color = outlineColor, style = Stroke(width = strokeW * 1.25f, join = StrokeJoin.Round))
            drawPath(rightPeak, color = Color(0xFF6B7990))
            drawPath(leftPeak, color = outlineColor, style = Stroke(width = strokeW * 1.25f, join = StrokeJoin.Round))
            drawPath(leftPeak, color = accentColor)

            // Sunlit/moonlit silver-ivory crest caps
            val leftCap = Path().apply {
                moveTo(cx - r * 0.20f, cy - r * 0.66f)
                lineTo(cx - r * 0.44f, cy - r * 0.12f)
                lineTo(cx - r * 0.16f, cy - r * 0.22f)
                lineTo(cx + r * 0.05f, cy - r * 0.10f)
                close()
            }
            drawPath(leftCap, color = Color(0xFFF2F5FA))
            val rightCap = Path().apply {
                moveTo(cx + r * 0.36f, cy - r * 0.42f)
                lineTo(cx + r * 0.18f, cy - r * 0.02f)
                lineTo(cx + r * 0.54f, cy - r * 0.02f)
                close()
            }
            drawPath(rightCap, color = Color(0xFFDCE4F0))
            drawPath(leftPeak, color = Color(0xFFE6ECF5).copy(alpha = 0.72f), style = Stroke(width = strokeW * 0.5f, join = StrokeJoin.Round))
            drawPath(rightPeak, color = Color(0xFFD2DCEB).copy(alpha = 0.65f), style = Stroke(width = strokeW * 0.5f, join = StrokeJoin.Round))
        }
    }
}

/**
 * Draws a crisp, instantly recognizable gothic-engraved Cities & Knights commodity silhouette
 * (Cloth bolt, Sovereign Coin stack, Wax-Sealed Paper scroll).
 */
fun DrawScope.drawGothicCommoditySilhouette(
    commodity: CommodityType,
    cx: Float,
    cy: Float,
    radius: Float,
    accentColor: Color = gothicCommodityAccent(commodity),
    outlineColor: Color = Color(0xFF0A080E)
) {
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.1f)
    when (commodity) {
        CommodityType.CLOTH -> {
            // Draped crimson-velvet & gold-trimmed bolt of cloth
            val drape = Path().apply {
                moveTo(cx - r * 0.56f, cy + r * 0.04f)
                lineTo(cx + r * 0.46f, cy + r * 0.04f)
                lineTo(cx + r * 0.68f, cy + r * 0.66f)
                quadraticTo(cx + r * 0.05f, cy + r * 0.48f, cx - r * 0.44f, cy + r * 0.68f)
                close()
            }
            drawPath(drape, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(drape, color = Color(0xFF9F1E2F))
            drawPath(drape, color = accentColor, style = Stroke(width = strokeW * 0.7f, join = StrokeJoin.Round))

            // Rolled velvet cylinder on top
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(cx - r * 0.68f - strokeW * 0.5f, cy - r * 0.56f - strokeW * 0.5f),
                size = Size(r * 1.36f + strokeW, r * 0.64f + strokeW),
                cornerRadius = CornerRadius(r * 0.30f, r * 0.30f)
            )
            drawRoundRect(
                color = Color(0xFFB8283A),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.56f),
                size = Size(r * 1.36f, r * 0.64f),
                cornerRadius = CornerRadius(r * 0.30f, r * 0.30f)
            )
            // Gold-embroidered trim band & spiral roll end
            drawLine(
                color = accentColor,
                start = Offset(cx - r * 0.24f, cy - r * 0.52f),
                end = Offset(cx - r * 0.24f, cy + r * 0.04f),
                strokeWidth = (r * 0.16f).coerceIn(1.0f, 2.2f)
            )
            drawLine(
                color = accentColor,
                start = Offset(cx + r * 0.26f, cy - r * 0.52f),
                end = Offset(cx + r * 0.26f, cy + r * 0.04f),
                strokeWidth = (r * 0.16f).coerceIn(1.0f, 2.2f)
            )
            drawCircle(
                color = Color(0xFFF2D69B),
                radius = r * 0.22f,
                center = Offset(cx - r * 0.44f, cy - r * 0.24f),
                style = Stroke(width = strokeW * 0.65f)
            )
        }

        CommodityType.COIN -> {
            // Overlapping minted silver & antique-gold sovereign coins
            val backCx = cx + r * 0.22f
            val backCy = cy - r * 0.18f
            val coinR = r * 0.52f
            drawCircle(color = outlineColor, radius = coinR + strokeW * 0.7f, center = Offset(backCx, backCy))
            drawCircle(color = Color(0xFFD6A446), radius = coinR, center = Offset(backCx, backCy))
            drawCircle(color = Color(0xFFFFF0C2), radius = coinR * 0.72f, center = Offset(backCx, backCy), style = Stroke(width = strokeW * 0.5f))

            val frontCx = cx - r * 0.18f
            val frontCy = cy + r * 0.16f
            drawCircle(color = outlineColor, radius = coinR + strokeW * 0.75f, center = Offset(frontCx, frontCy))
            drawCircle(color = accentColor, radius = coinR, center = Offset(frontCx, frontCy))
            drawCircle(color = Color(0xFFECF6FF), radius = coinR * 0.72f, center = Offset(frontCx, frontCy), style = Stroke(width = strokeW * 0.6f))
            // Engraved crown / diamond center mint mark
            val mint = Path().apply {
                moveTo(frontCx, frontCy - coinR * 0.40f)
                lineTo(frontCx + coinR * 0.30f, frontCy)
                lineTo(frontCx, frontCy + coinR * 0.40f)
                lineTo(frontCx - coinR * 0.30f, frontCy)
                close()
            }
            drawPath(mint, color = Color(0xFF102A43))
            drawPath(mint, color = Color(0xFFF5FAFF), style = Stroke(width = strokeW * 0.45f))
        }

        CommodityType.PAPER -> {
            // Rolled bone-ivory parchment scroll with crimson wax seal & ruled ink lines
            val bodyW = r * 1.12f
            val bodyH = r * 1.16f
            val cr = CornerRadius(r * 0.16f, r * 0.16f)
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(cx - bodyW / 2f - strokeW * 0.5f, cy - bodyH / 2f - strokeW * 0.5f),
                size = Size(bodyW + strokeW, bodyH + strokeW),
                cornerRadius = cr
            )
            drawRoundRect(
                color = Color(0xFFEBE0CC),
                topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
                size = Size(bodyW, bodyH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(cx - bodyW / 2f, cy - bodyH / 2f),
                size = Size(bodyW, bodyH),
                cornerRadius = cr,
                style = Stroke(width = strokeW * 0.7f)
            )
            // Scroll roll top & bottom bars
            drawRoundRect(
                color = Color(0xFFCBBBA0),
                topLeft = Offset(cx - bodyW * 0.58f, cy - bodyH * 0.56f),
                size = Size(bodyW * 1.16f, r * 0.26f),
                cornerRadius = CornerRadius(r * 0.12f, r * 0.12f)
            )
            // Ruled manuscript lines
            for (i in -1..1) {
                val ly = cy + i * r * 0.22f - r * 0.04f
                drawLine(
                    color = Color(0xFF2B2430).copy(alpha = 0.72f),
                    start = Offset(cx - bodyW * 0.30f, ly),
                    end = Offset(cx + bodyW * 0.30f, ly),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.4f),
                    cap = StrokeCap.Round
                )
            }
            // Crimson wax seal in lower-right corner
            drawCircle(
                color = Color(0xFFC92C3D),
                radius = r * 0.24f,
                center = Offset(cx + bodyW * 0.24f, cy + bodyH * 0.28f)
            )
            drawCircle(
                color = Color(0xFFF6C2C8),
                radius = r * 0.12f,
                center = Offset(cx + bodyW * 0.24f, cy + bodyH * 0.28f),
                style = Stroke(width = strokeW * 0.4f)
            )
        }
    }
}

/**
 * Draws a crisp gothic-engraved silhouette for special expansion/non-resource hexes
 * (Gold nuggets, Desert dune/arch, Fishing Lake fish).
 */
fun DrawScope.drawGothicTerrainSilhouette(
    terrain: TerrainType,
    cx: Float,
    cy: Float,
    radius: Float,
    outlineColor: Color = Color(0xFF0A080E)
) {
    val res = terrain.resource
    if (res != null) {
        drawGothicResourceSilhouette(res, cx, cy, radius, outlineColor = outlineColor)
        return
    }
    val r = radius
    val strokeW = (r * 0.14f).coerceIn(0.8f, 2.0f)
    when (terrain) {
        TerrainType.GOLD -> {
            // Iconic gleaming 3-bar stacked gold ingots + star glint
            val bars = listOf(
                Triple(cx - r * 0.34f, cy + r * 0.28f, Color(0xFFD49E2A)),
                Triple(cx + r * 0.34f, cy + r * 0.28f, Color(0xFFBC861F)),
                Triple(cx, cy - r * 0.20f, Color(0xFFF7CE54))
            )
            bars.forEach { (bx, by, fill) ->
                val bar = Path().apply {
                    moveTo(bx - r * 0.38f, by + r * 0.22f)
                    lineTo(bx - r * 0.26f, by - r * 0.22f)
                    lineTo(bx + r * 0.26f, by - r * 0.22f)
                    lineTo(bx + r * 0.38f, by + r * 0.22f)
                    close()
                }
                drawPath(bar, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
                drawPath(bar, color = fill)
                drawLine(
                    color = Color(0xFFFFF8D6),
                    start = Offset(bx - r * 0.18f, by - r * 0.10f),
                    end = Offset(bx + r * 0.18f, by - r * 0.10f),
                    strokeWidth = (r * 0.10f).coerceIn(0.6f, 1.4f),
                    cap = StrokeCap.Round
                )
            }
            // Bright 4-point star glint above top bar
            val gx = cx + r * 0.44f
            val gy = cy - r * 0.54f
            val gr = r * 0.26f
            drawLine(Color(0xFFFFF6CC), Offset(gx - gr, gy), Offset(gx + gr, gy), strokeWidth = strokeW * 0.7f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFFF6CC), Offset(gx, gy - gr), Offset(gx, gy + gr), strokeWidth = strokeW * 0.7f, cap = StrokeCap.Round)
        }

        TerrainType.DESERT -> {
            // Iconic classic Catan sunlit desert dune & warm sun disc
            val dune = Path().apply {
                moveTo(cx - r * 0.80f, cy + r * 0.56f)
                quadraticTo(cx - r * 0.16f, cy - r * 0.16f, cx + r * 0.80f, cy + r * 0.56f)
                close()
            }
            drawPath(dune, color = outlineColor, style = Stroke(width = strokeW * 1.2f, join = StrokeJoin.Round))
            drawPath(dune, color = Color(0xFFE0C38E))
            // Warm desert sun disc above dune
            drawCircle(color = outlineColor, radius = r * 0.31f + strokeW * 0.4f, center = Offset(cx + r * 0.22f, cy - r * 0.34f))
            drawCircle(color = Color(0xFFF6CE54), radius = r * 0.30f, center = Offset(cx + r * 0.22f, cy - r * 0.34f))
        }

        TerrainType.LAKE -> {
            // Iconic silver fish silhouette over moonlit ripple
            val fish = Path().apply {
                moveTo(cx - r * 0.56f, cy - r * 0.04f)
                quadraticTo(cx + r * 0.08f, cy - r * 0.54f, cx + r * 0.68f, cy - r * 0.04f)
                quadraticTo(cx + r * 0.08f, cy + r * 0.44f, cx - r * 0.56f, cy - r * 0.04f)
                close()
            }
            val tail = Path().apply {
                moveTo(cx - r * 0.48f, cy - r * 0.04f)
                lineTo(cx - r * 0.86f, cy - r * 0.38f)
                lineTo(cx - r * 0.86f, cy + r * 0.30f)
                close()
            }
            drawPath(tail, color = Color(0xFF7CB4C8))
            drawPath(fish, color = outlineColor, style = Stroke(width = strokeW * 1.15f, join = StrokeJoin.Round))
            drawPath(fish, color = Color(0xFFD6ECF4))
            drawCircle(color = outlineColor, radius = r * 0.09f, center = Offset(cx + r * 0.32f, cy - r * 0.10f))
        }

        else -> Unit
    }
}
